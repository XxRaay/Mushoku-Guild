package com.mushokuaddons.guild.adventurer;

import com.mushokuaddons.guild.network.GuildNetworking;
import com.mushokuaddons.guild.network.SyncActiveQuestPacket;
import com.mushokuaddons.guild.quest.ActiveGuildQuest;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestObjectiveType;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerGuildData {
    private static final String NBT_KEY = "mushokuguild_data";
    private static final Map<UUID, PlayerGuildData> CACHE = new ConcurrentHashMap<>();

    private final UUID playerId;
    private boolean registered = false;
    private AdventurerRank rank = AdventurerRank.F;
    private int completedQuests = 0;
    private int failedQuests = 0;
    private final Map<AdventurerRank, Integer> completedByRank = new EnumMap<>(AdventurerRank.class);
    private int penaltyDebt = 0;
    private String manaSignature = "";
    @Nullable
    private ActiveGuildQuest activeQuest = null;

    public PlayerGuildData(UUID playerId) {
        this.playerId = playerId;
        for (AdventurerRank r : AdventurerRank.values()) {
            completedByRank.put(r, 0);
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public static PlayerGuildData get(Player player) {
        if (player.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            return GuildSavedData.get(sl).getOrCreate(player.getUUID());
        }
        return CACHE.computeIfAbsent(player.getUUID(), PlayerGuildData::new);
    }

    public void save(Player player) {
        if (player.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            GuildSavedData.get(sl).setDirty();
        }
    }

    public boolean isRegistered() {
        return registered;
    }

    public AdventurerRank getRank() {
        return rank;
    }

    public void setRank(AdventurerRank rank) {
        this.rank = rank;
    }

    public int getCompletedQuests() {
        return completedQuests;
    }

    public int getFailedQuests() {
        return failedQuests;
    }

    public int getCompletedForRank(AdventurerRank r) {
        return completedByRank.getOrDefault(r, 0);
    }

    public int getPenaltyDebt() {
        return penaltyDebt;
    }

    public String getManaSignature() {
        return manaSignature;
    }

    @Nullable
    public ActiveGuildQuest getActiveQuest() {
        return activeQuest;
    }

    public void clearDebt() {
        this.penaltyDebt = 0;
    }

    public void reduceDebt(int amount) {
        this.penaltyDebt = Math.max(0, this.penaltyDebt - amount);
    }

    public void resetActiveQuest(ServerPlayer player) {
        this.activeQuest = null;
        save(player);
        syncQuestToClient(player);
    }

    public void registerAdventurer(ServerPlayer player) {
        this.registered = true;
        this.rank = AdventurerRank.F;
        this.manaSignature = "MANA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() + "-" + player.getName().getString().hashCode();
        save(player);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.registered"));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    public boolean startQuest(ServerPlayer player, GuildQuest quest) {
        if (this.activeQuest != null && !this.activeQuest.isCompleted()) {
            player.sendSystemMessage(Component.translatable("tooltip.mushokuguild.active_contract_exists").withStyle(ChatFormatting.RED));
            return false;
        }

        this.activeQuest = new ActiveGuildQuest(quest);
        save(player);
        syncQuestToClient(player);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_started", quest.title()).withStyle(ChatFormatting.GREEN));
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }

    public void progressQuest(ServerPlayer player, QuestObjectiveType type, String targetId, int amount) {
        if (activeQuest == null || activeQuest.isCompleted()) return;

        GuildQuest q = activeQuest.getQuest();
        if (q.type() == type && matchesTarget(q.targetId(), targetId)) {
            activeQuest.incrementProgress(amount);
            save(player);
            syncQuestToClient(player);

            if (activeQuest.isCompleted()) {
                player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.title()).withStyle(ChatFormatting.GREEN));
                player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
        }
    }

    private boolean matchesTarget(String expected, String actual) {
        if (expected.equalsIgnoreCase(actual)) return true;
        // Strip namespace if needed
        String expShort = expected.contains(":") ? expected.split(":")[1] : expected;
        String actShort = actual.contains(":") ? actual.split(":")[1] : actual;
        return expShort.equalsIgnoreCase(actShort);
    }

    public boolean completeAndClaim(ServerPlayer player) {
        if (activeQuest == null || !activeQuest.isCompleted()) {
            player.sendSystemMessage(Component.translatable("message.mushokuguild.not_completed_yet").withStyle(ChatFormatting.RED));
            return false;
        }

        GuildQuest q = activeQuest.getQuest();
        // Give rewards
        int reward = q.rewardEmeralds();
        giveEmeralds(player, reward);

        completedQuests++;
        completedByRank.put(q.rank(), completedByRank.getOrDefault(q.rank(), 0) + 1);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed", reward).withStyle(ChatFormatting.GREEN));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);

        // Check rank promotion
        checkRankPromotion(player);

        activeQuest = null;
        save(player);
        syncQuestToClient(player);
        return true;
    }

    public void abandonQuest(ServerPlayer player) {
        if (activeQuest == null) return;
        GuildQuest q = activeQuest.getQuest();
        applyPenalty(player, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_abandon").getString());
        failedQuests++;
        activeQuest = null;
        save(player);
        syncQuestToClient(player);
    }

    public void failQuest(ServerPlayer player) {
        if (activeQuest == null) return;
        GuildQuest q = activeQuest.getQuest();
        applyPenalty(player, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_fail").getString());
        failedQuests++;
        activeQuest = null;
        save(player);
        syncQuestToClient(player);
    }

    private void applyPenalty(ServerPlayer player, int fine, String reason) {
        int paid = deductEmeralds(player, fine);
        int remaining = fine - paid;
        if (remaining > 0) {
            penaltyDebt += remaining;
            player.sendSystemMessage(Component.translatable("message.mushokuguild.penalty_debt", reason, fine, remaining, penaltyDebt).withStyle(ChatFormatting.RED));
        } else {
            player.sendSystemMessage(Component.translatable("message.mushokuguild.penalty_paid", reason, fine).withStyle(ChatFormatting.RED));
        }
        player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 0.9f);
    }

    private void checkRankPromotion(ServerPlayer player) {
        AdventurerRank nextRank = rank.getNext();
        if (nextRank != null) {
            int needed = rank.getRequiredQuestsForPromotion();
            int currentRankCompleted = completedByRank.getOrDefault(rank, 0);
            if (currentRankCompleted >= needed) {
                rank = nextRank;
                player.sendSystemMessage(Component.literal("§6========================================"));
                player.sendSystemMessage(Component.translatable("message.mushokuguild.rank_promoted_title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.translatable("message.mushokuguild.rank_promoted_desc", rank.getFormattedComponent()).withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(Component.literal("§6========================================"));
                player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    public static void giveEmeralds(ServerPlayer player, int count) {
        while (count > 0) {
            int stackAmount = Math.min(count, 64);
            ItemStack emeralds = new ItemStack(Items.EMERALD, stackAmount);
            if (!player.getInventory().add(emeralds)) {
                player.drop(emeralds, false);
            }
            count -= stackAmount;
        }
    }

    public static int deductEmeralds(ServerPlayer player, int count) {
        int deducted = 0;
        for (int i = 0; i < player.getInventory().getContainerSize() && deducted < count; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                int toTake = Math.min(stack.getCount(), count - deducted);
                stack.shrink(toTake);
                deducted += toTake;
            }
        }
        return deducted;
    }

    public void syncQuestToClient(ServerPlayer player) {
        if (activeQuest == null) {
            NetworkManager.sendToPlayer(player, new SyncActiveQuestPacket("", "", "", "", 0, 0, 0, 0, false));
        } else {
            GuildQuest q = activeQuest.getQuest();
            NetworkManager.sendToPlayer(player, new SyncActiveQuestPacket(
                    q.id(),
                    q.title(),
                    q.rank().getLetter(),
                    q.getFormattedObjective(),
                    activeQuest.getCurrentProgress(),
                    q.targetCount(),
                    activeQuest.getTimeRemainingTicks(),
                    q.penaltyEmeralds(),
                    activeQuest.isCompleted()
            ));
        }
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("registered", registered);
        tag.putString("rank", rank.name());
        tag.putInt("completed_quests", completedQuests);
        tag.putInt("failed_quests", failedQuests);
        tag.putInt("penalty_debt", penaltyDebt);
        tag.putString("mana_signature", manaSignature);

        CompoundTag byRankTag = new CompoundTag();
        for (Map.Entry<AdventurerRank, Integer> entry : completedByRank.entrySet()) {
            byRankTag.putInt(entry.getKey().name(), entry.getValue());
        }
        tag.put("completed_by_rank", byRankTag);

        if (activeQuest != null) {
            tag.put("active_quest", activeQuest.saveToTag());
        }
        return tag;
    }

    public void loadFromTag(CompoundTag tag) {
        this.registered = tag.getBoolean("registered");
        this.rank = AdventurerRank.fromString(tag.getString("rank"), AdventurerRank.F);
        this.completedQuests = tag.getInt("completed_quests");
        this.failedQuests = tag.getInt("failed_quests");
        this.penaltyDebt = tag.getInt("penalty_debt");
        this.manaSignature = tag.getString("mana_signature");

        if (tag.contains("completed_by_rank")) {
            CompoundTag byRankTag = tag.getCompound("completed_by_rank");
            for (AdventurerRank r : AdventurerRank.values()) {
                if (byRankTag.contains(r.name())) {
                    completedByRank.put(r, byRankTag.getInt(r.name()));
                }
            }
        }

        if (tag.contains("active_quest")) {
            this.activeQuest = ActiveGuildQuest.loadFromTag(tag.getCompound("active_quest"));
        } else {
            this.activeQuest = null;
        }
    }
}
