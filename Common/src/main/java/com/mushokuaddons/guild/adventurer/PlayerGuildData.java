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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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
    private ActiveGuildQuest individualQuest = null;

    @Nullable
    public ActiveGuildQuest getIndividualQuest() {
        return individualQuest;
    }

    public void setIndividualQuest(@Nullable ActiveGuildQuest quest) {
        this.individualQuest = quest;
    }

    public void clearIndividualQuest() {
        this.individualQuest = null;
    }

    @Nullable
    public ActiveGuildQuest getActiveQuest(ServerPlayer player) {
        GuildParty party = GuildPartyManager.get(player.serverLevel()).getPartyByPlayer(player.getUUID());
        if (party != null && party.hasActiveQuest()) {
            return party.getActiveQuest();
        }
        return individualQuest;
    }

    @Nullable
    public ActiveGuildQuest getActiveQuest() {
        return individualQuest;
    }

    public void incrementCompletedQuests(AdventurerRank questRank) {
        this.completedQuests++;
        this.completedByRank.put(questRank, this.completedByRank.getOrDefault(questRank, 0) + 1);
    }

    public void incrementFailedQuests() {
        this.failedQuests++;
    }

    public void clearDebt() {
        this.penaltyDebt = 0;
    }

    public void reduceDebt(int amount) {
        this.penaltyDebt = Math.max(0, this.penaltyDebt - amount);
    }

    public void addDebt(int amount) {
        this.penaltyDebt += amount;
    }

    public void resetActiveQuest(ServerPlayer player) {
        GuildParty party = GuildPartyManager.get(player.serverLevel()).getPartyByPlayer(player.getUUID());
        if (party != null && party.hasActiveQuest()) {
            party.setActiveQuest(null);
            GuildPartyManager.get(player.serverLevel()).setDirty();
            for (UUID mUuid : party.getMembers()) {
                ServerPlayer m = player.server.getPlayerList().getPlayer(mUuid);
                if (m != null) syncQuestToClient(m);
            }
        }
        this.individualQuest = null;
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

    public boolean startIndividualQuest(ServerPlayer player, GuildQuest quest) {
        GuildParty party = GuildPartyManager.get(player.serverLevel()).getPartyByPlayer(player.getUUID());
        if (party != null && party.hasActiveQuest()) {
            player.sendSystemMessage(Component.translatable("tooltip.mushokuguild.party_quest_already_active").withStyle(ChatFormatting.RED));
            return false;
        }

        if (this.individualQuest != null && !this.individualQuest.isCompleted()) {
            player.sendSystemMessage(Component.translatable("tooltip.mushokuguild.active_contract_exists").withStyle(ChatFormatting.RED));
            return false;
        }

        this.individualQuest = new ActiveGuildQuest(quest, false, null, null);
        if (quest.type() == QuestObjectiveType.GATHER_ITEM) {
            updateGatherQuestProgress(player);
        }
        save(player);
        syncQuestToClient(player);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_started", quest.getTitleComponent()).withStyle(ChatFormatting.GREEN));
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }

    public boolean startQuest(ServerPlayer player, GuildQuest quest) {
        return startIndividualQuest(player, quest);
    }

    public static boolean matchesItemTarget(String targetId, ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation loc = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String itemId = loc.toString();
        if (targetId.equalsIgnoreCase(itemId)) return true;
        String path = loc.getPath();
        String targetPath = targetId.contains(":") ? targetId.split(":")[1] : targetId;
        return targetPath.equalsIgnoreCase(path);
    }

    public static int countInventoryItems(Player player, String targetId) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (matchesItemTarget(targetId, stack)) {
                count += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (matchesItemTarget(targetId, stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    public static int removeInventoryItems(Player player, String targetId, int amountNeeded) {
        int removed = 0;
        for (int i = 0; i < player.getInventory().items.size() && removed < amountNeeded; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (matchesItemTarget(targetId, stack)) {
                int toTake = Math.min(stack.getCount(), amountNeeded - removed);
                stack.shrink(toTake);
                removed += toTake;
            }
        }
        for (int i = 0; i < player.getInventory().offhand.size() && removed < amountNeeded; i++) {
            ItemStack stack = player.getInventory().offhand.get(i);
            if (matchesItemTarget(targetId, stack)) {
                int toTake = Math.min(stack.getCount(), amountNeeded - removed);
                stack.shrink(toTake);
                removed += toTake;
            }
        }
        return removed;
    }

    public int getEffectiveGatherCount(ServerPlayer player, String targetId) {
        int count = countInventoryItems(player, targetId);
        GuildPartyManager partyManager = GuildPartyManager.get(player.serverLevel());
        GuildParty party = partyManager.getPartyByPlayer(player.getUUID());
        if (party != null) {
            int total = count;
            for (UUID memberUuid : party.getMembers()) {
                if (!memberUuid.equals(player.getUUID())) {
                    ServerPlayer member = player.server.getPlayerList().getPlayer(memberUuid);
                    if (member != null) {
                        total += countInventoryItems(member, targetId);
                    }
                }
            }
            count = total;
        }
        return count;
    }

    public void updateGatherQuestProgress(ServerPlayer player) {
        ActiveGuildQuest aq = getActiveQuest(player);
        if (aq == null || aq.getQuest().type() != QuestObjectiveType.GATHER_ITEM) return;

        GuildQuest q = aq.getQuest();
        int count;
        if (aq.isPartyQuest()) {
            count = getEffectiveGatherCount(player, q.targetId());
        } else {
            count = countInventoryItems(player, q.targetId());
        }
        int newProgress = Math.min(q.targetCount(), count);

        boolean wasCompleted = aq.isCompleted();
        if (aq.getCurrentProgress() != newProgress) {
            aq.setProgress(newProgress);
            if (aq.isPartyQuest()) {
                GuildParty party = GuildPartyManager.get(player.serverLevel()).getPartyByPlayer(player.getUUID());
                if (party != null) {
                    GuildPartyManager.get(player.serverLevel()).setDirty();
                    for (UUID mUuid : party.getMembers()) {
                        ServerPlayer m = player.server.getPlayerList().getPlayer(mUuid);
                        if (m != null) {
                            PlayerGuildData.get(m).syncQuestToClient(m);
                            if (!wasCompleted && aq.isCompleted()) {
                                m.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                                m.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                            }
                        }
                    }
                }
            } else {
                save(player);
                syncQuestToClient(player);
                if (!wasCompleted && aq.isCompleted()) {
                    player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                    player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            }
        }
    }

    public void progressQuest(ServerPlayer player, QuestObjectiveType type, String targetId, int amount) {
        ActiveGuildQuest aq = getActiveQuest(player);
        if (aq == null || aq.isCompleted()) return;

        GuildQuest q = aq.getQuest();
        if (q.type() == type && matchesTarget(q.targetId(), targetId)) {
            aq.incrementProgress(amount);
            if (aq.isPartyQuest()) {
                GuildParty party = GuildPartyManager.get(player.serverLevel()).getPartyByPlayer(player.getUUID());
                if (party != null) {
                    GuildPartyManager.get(player.serverLevel()).setDirty();
                    for (UUID mUuid : party.getMembers()) {
                        ServerPlayer m = player.server.getPlayerList().getPlayer(mUuid);
                        if (m != null) {
                            PlayerGuildData.get(m).syncQuestToClient(m);
                            if (aq.isCompleted()) {
                                m.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                                m.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                            }
                        }
                    }
                }
            } else {
                save(player);
                syncQuestToClient(player);
                if (aq.isCompleted()) {
                    player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                    player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            }
        }
    }

    public static boolean matchesTarget(String expected, String actual) {
        if (expected.equalsIgnoreCase(actual)) return true;
        String expShort = expected.contains(":") ? expected.split(":")[1] : expected;
        String actShort = actual.contains(":") ? actual.split(":")[1] : actual;
        return expShort.equalsIgnoreCase(actShort);
    }

    public boolean completeAndClaimIndividual(ServerPlayer player) {
        if (individualQuest == null) {
            player.sendSystemMessage(Component.translatable("message.mushokuguild.not_completed_yet").withStyle(ChatFormatting.RED));
            return false;
        }

        GuildQuest q = individualQuest.getQuest();
        if (q.type() == QuestObjectiveType.GATHER_ITEM) {
            int available = countInventoryItems(player, q.targetId());
            if (available < q.targetCount()) {
                player.sendSystemMessage(Component.translatable("message.mushokuguild.gather_not_enough", q.targetCount(), available).withStyle(ChatFormatting.RED));
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 0.9f);
                return false;
            }
            removeInventoryItems(player, q.targetId(), q.targetCount());
        } else if (!individualQuest.isCompleted()) {
            player.sendSystemMessage(Component.translatable("message.mushokuguild.not_completed_yet").withStyle(ChatFormatting.RED));
            return false;
        }

        // Give rewards (garnish 70% towards penalty debt if present)
        int reward = q.rewardEmeralds();
        int payout = reward;
        int deductedForDebt = 0;

        if (penaltyDebt > 0 && reward > 0) {
            int maxGarnish = Math.max(1, (int) Math.round(reward * 0.70));
            deductedForDebt = Math.min(penaltyDebt, maxGarnish);
            reduceDebt(deductedForDebt);
            payout = reward - deductedForDebt;
        }

        if (payout > 0) {
            com.mushokuaddons.guild.integration.GuildCurrencyBridge.payQuestReward(player, player.blockPosition(), payout);
        }

        completedQuests++;
        completedByRank.put(q.rank(), completedByRank.getOrDefault(q.rank(), 0) + 1);

        if (deductedForDebt > 0) {
            if (penaltyDebt == 0) {
                player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed_debt_cleared", reward, deductedForDebt, payout).withStyle(ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed_debt_garnished", reward, deductedForDebt, payout, penaltyDebt).withStyle(ChatFormatting.YELLOW));
            }
        } else {
            player.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed", reward).withStyle(ChatFormatting.GREEN));
        }
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);

        // Check rank promotion
        checkRankPromotion(player);

        individualQuest = null;
        save(player);
        syncQuestToClient(player);
        return true;
    }

    public boolean completeAndClaim(ServerPlayer player) {
        return completeAndClaimIndividual(player);
    }

    public void abandonIndividualQuest(ServerPlayer player) {
        if (individualQuest == null) return;
        GuildQuest q = individualQuest.getQuest();
        applyPenalty(player, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_abandon"));
        failedQuests++;
        individualQuest = null;
        save(player);
        syncQuestToClient(player);
    }

    public void abandonQuest(ServerPlayer player) {
        abandonIndividualQuest(player);
    }

    public void failIndividualQuest(ServerPlayer player) {
        if (individualQuest == null) return;
        GuildQuest q = individualQuest.getQuest();
        applyPenalty(player, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_fail"));
        failedQuests++;
        individualQuest = null;
        save(player);
        syncQuestToClient(player);
    }

    public void failQuest(ServerPlayer player) {
        failIndividualQuest(player);
    }

    public void applyPenalty(ServerPlayer player, int fine, Component reason) {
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

    public void applyPenalty(ServerPlayer player, int fine, String reason) {
        applyPenalty(player, fine, Component.literal(reason));
    }

    public int getPromotionProgress() {
        int total = 0;
        for (AdventurerRank r : AdventurerRank.values()) {
            if (r.ordinal() >= rank.ordinal()) {
                total += completedByRank.getOrDefault(r, 0);
            }
        }
        return total;
    }

    public void checkRankPromotion(@Nullable ServerPlayer player) {
        boolean promoted = false;
        while (rank.getNext() != null) {
            AdventurerRank nextRank = rank.getNext();
            int needed = rank.getRequiredQuestsForPromotion();
            int currentCompleted = getPromotionProgress();
            if (currentCompleted >= needed) {
                AdventurerRank previousRank = this.rank;
                this.rank = nextRank;
                promoted = true;
                if (player != null) {
                    player.sendSystemMessage(Component.literal("§6========================================"));
                    player.sendSystemMessage(Component.translatable("message.mushokuguild.rank_promoted_title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    player.sendSystemMessage(Component.translatable("message.mushokuguild.rank_promoted_desc", previousRank.getFormattedComponent(), this.rank.getFormattedComponent()).withStyle(ChatFormatting.GREEN));
                    player.sendSystemMessage(Component.literal("§6========================================"));
                    player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
                }
            } else {
                break;
            }
        }
        if (promoted && player != null) {
            save(player);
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
        ActiveGuildQuest q = getActiveQuest(player);
        if (q == null) {
            NetworkManager.sendToPlayer(player, new SyncActiveQuestPacket("", "", "", "", 0, 0, 0, 0, false, false));
        } else {
            GuildQuest gq = q.getQuest();
            NetworkManager.sendToPlayer(player, new SyncActiveQuestPacket(
                    gq.id(),
                    gq.title(),
                    gq.rank().getLetter(),
                    gq.getFormattedObjective(),
                    q.getCurrentProgress(),
                    gq.targetCount(),
                    q.getTimeRemainingTicks(),
                    gq.penaltyEmeralds(),
                    q.isCompleted(),
                    q.isPartyQuest()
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

        if (individualQuest != null) {
            tag.put("individual_quest", individualQuest.saveToTag());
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

        if (tag.contains("individual_quest")) {
            this.individualQuest = ActiveGuildQuest.loadFromTag(tag.getCompound("individual_quest"));
        } else if (tag.contains("active_quest")) {
            this.individualQuest = ActiveGuildQuest.loadFromTag(tag.getCompound("active_quest"));
        } else {
            this.individualQuest = null;
        }
    }
}
