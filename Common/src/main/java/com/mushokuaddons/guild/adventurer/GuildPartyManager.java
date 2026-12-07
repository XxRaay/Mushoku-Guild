package com.mushokuaddons.guild.adventurer;

import com.mushokuaddons.guild.entity.GuildReceptionistEntity;
import com.mushokuaddons.guild.quest.ActiveGuildQuest;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestObjectiveType;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GuildPartyManager extends SavedData {
    private static final String DATA_NAME = "mushokuguild_parties";
    private static GuildPartyManager instance;

    private final Map<UUID, GuildParty> parties = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> playerPartyMap = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pendingInvites = new ConcurrentHashMap<>();

    public static GuildPartyManager get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(GuildPartyManager::new, GuildPartyManager::load, null),
                DATA_NAME
        );
    }

    public static GuildPartyManager getInstance() {
        return instance;
    }

    public GuildPartyManager() {
        instance = this;
    }

    @Nullable
    public GuildParty getParty(UUID partyId) {
        return parties.get(partyId);
    }

    @Nullable
    public GuildParty getPartyByPlayer(UUID playerId) {
        UUID partyId = playerPartyMap.get(playerId);
        return partyId != null ? parties.get(partyId) : null;
    }

    public boolean isInParty(UUID playerId) {
        return playerPartyMap.containsKey(playerId);
    }

    public GuildParty createParty(ServerPlayer leader, String name) {
        if (isInParty(leader.getUUID())) {
            leaveParty(leader);
        }

        UUID partyId = UUID.randomUUID();
        String defaultName = GuildReceptionistEntity.getDefaultPartyName(leader);
        GuildParty party = new GuildParty(partyId, name.trim().isEmpty() ? defaultName : name, leader.getUUID());
        parties.put(partyId, party);
        playerPartyMap.put(leader.getUUID(), partyId);
        setDirty();

        leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_created", party.getName()).withStyle(net.minecraft.ChatFormatting.GREEN));
        return party;
    }

    public boolean renameParty(ServerPlayer leader, String newName) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_leader_only").withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }

        String clean = newName.trim();
        if (clean.isEmpty()) return false;
        if (clean.length() > 28) clean = clean.substring(0, 28);

        party.setName(clean);
        setDirty();

        for (UUID memberId : party.getMembers()) {
            ServerPlayer member = leader.server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                member.sendSystemMessage(Component.translatable("message.mushokuguild.party_renamed", clean).withStyle(net.minecraft.ChatFormatting.GREEN));
            }
        }
        return true;
    }

    public boolean invitePlayer(ServerPlayer leader, ServerPlayer target) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_leader_only").withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }

        if (isInParty(target.getUUID())) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_already_in").withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }

        pendingInvites.put(target.getUUID(), party.getId());
        target.sendSystemMessage(Component.translatable("message.mushokuguild.party_invite_received", party.getName()).withStyle(net.minecraft.ChatFormatting.YELLOW));
        leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_invite_sent", target.getGameProfile().getName()).withStyle(net.minecraft.ChatFormatting.GREEN));
        return true;
    }

    public boolean acceptInvite(ServerPlayer target) {
        UUID partyId = pendingInvites.remove(target.getUUID());
        if (partyId == null) {
            target.sendSystemMessage(Component.translatable("message.mushokuguild.party_no_invites").withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }

        GuildParty party = parties.get(partyId);
        if (party == null) {
            target.sendSystemMessage(Component.translatable("message.mushokuguild.party_not_found").withStyle(net.minecraft.ChatFormatting.RED));
            return false;
        }

        party.addMember(target.getUUID());
        playerPartyMap.put(target.getUUID(), partyId);
        setDirty();

        target.sendSystemMessage(Component.translatable("message.mushokuguild.party_joined", party.getName()).withStyle(net.minecraft.ChatFormatting.GREEN));
        return true;
    }

    public void leaveParty(ServerPlayer player) {
        UUID partyId = playerPartyMap.remove(player.getUUID());
        if (partyId == null) return;

        GuildParty party = parties.get(partyId);
        if (party == null) return;

        party.removeMember(player.getUUID());
        if (party.getMembers().isEmpty()) {
            parties.remove(partyId);
        } else if (party.isLeader(player.getUUID())) {
            // Assign next member as leader
            UUID nextLeader = party.getMembers().iterator().next();
            party.setLeaderId(nextLeader);
            if (party.getActiveQuest() != null) {
                party.getActiveQuest().setLeaderId(nextLeader);
            }
        }

        setDirty();
        PlayerGuildData.get(player).syncQuestToClient(player);
        player.sendSystemMessage(Component.translatable("message.mushokuguild.party_left").withStyle(ChatFormatting.GRAY));
    }

    public boolean startPartyQuest(ServerPlayer leader, GuildQuest quest) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_leader_only").withStyle(ChatFormatting.RED));
            return false;
        }

        if (party.hasActiveQuest()) {
            leader.sendSystemMessage(Component.translatable("tooltip.mushokuguild.party_quest_already_active").withStyle(ChatFormatting.RED));
            return false;
        }

        // Cancel any active individual quests of all party members
        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = leader.server.getPlayerList().getPlayer(memberUuid);
            PlayerGuildData memberData = member != null ? PlayerGuildData.get(member) : GuildSavedData.get(leader.serverLevel()).getOrCreate(memberUuid);
            if (memberData.getIndividualQuest() != null) {
                memberData.clearIndividualQuest();
                if (member != null) {
                    memberData.save(member);
                    member.sendSystemMessage(Component.translatable("message.mushokuguild.individual_quest_cancelled_for_party").withStyle(ChatFormatting.YELLOW));
                } else {
                    GuildSavedData.get(leader.serverLevel()).setDirty();
                }
            }
        }

        ActiveGuildQuest partyQuest = new ActiveGuildQuest(quest, true, party.getId(), leader.getUUID());
        party.setActiveQuest(partyQuest);
        setDirty();

        if (quest.type() == QuestObjectiveType.GATHER_ITEM) {
            updatePartyGatherQuestProgress(party, leader.serverLevel());
        }

        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = leader.server.getPlayerList().getPlayer(memberUuid);
            if (member != null) {
                PlayerGuildData.get(member).syncQuestToClient(member);
                member.sendSystemMessage(Component.translatable("message.mushokuguild.party_quest_started", quest.getTitleComponent()).withStyle(ChatFormatting.GOLD));
                member.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }

        return true;
    }

    public boolean completePartyQuest(ServerPlayer leader) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID()) || !party.hasActiveQuest()) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_leader_only").withStyle(ChatFormatting.RED));
            return false;
        }

        ActiveGuildQuest aq = party.getActiveQuest();
        GuildQuest q = aq.getQuest();

        if (q.type() == QuestObjectiveType.GATHER_ITEM) {
            int leaderCount = PlayerGuildData.countInventoryItems(leader, q.targetId());
            if (leaderCount < q.targetCount()) {
                leader.sendSystemMessage(Component.translatable("message.mushokuguild.party_gather_leader_needs_items", q.targetCount(), leaderCount).withStyle(ChatFormatting.RED));
                leader.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 0.9f);
                return false;
            }
            PlayerGuildData.removeInventoryItems(leader, q.targetId(), q.targetCount());
        } else if (!aq.isCompleted()) {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.not_completed_yet").withStyle(ChatFormatting.RED));
            return false;
        }

        // Leader receives reward (with debt deduction if any)
        PlayerGuildData leaderData = PlayerGuildData.get(leader);
        int reward = q.rewardEmeralds();
        int payout = reward;
        int deductedForDebt = 0;

        if (leaderData.getPenaltyDebt() > 0 && reward > 0) {
            int maxGarnish = Math.max(1, (int) Math.round(reward * 0.70));
            deductedForDebt = Math.min(leaderData.getPenaltyDebt(), maxGarnish);
            leaderData.reduceDebt(deductedForDebt);
            payout = reward - deductedForDebt;
        }

        if (payout > 0) {
            com.mushokuaddons.guild.integration.GuildCurrencyBridge.payQuestReward(leader, leader.blockPosition(), payout);
        }

        if (deductedForDebt > 0) {
            if (leaderData.getPenaltyDebt() == 0) {
                leader.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed_debt_cleared", reward, deductedForDebt, payout).withStyle(ChatFormatting.GREEN));
            } else {
                leader.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed_debt_garnished", reward, deductedForDebt, payout, leaderData.getPenaltyDebt()).withStyle(ChatFormatting.YELLOW));
            }
        } else {
            leader.sendSystemMessage(Component.translatable("message.mushokuguild.contract_claimed", reward).withStyle(ChatFormatting.GREEN));
        }
        leader.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);

        party.setActiveQuest(null);
        setDirty();

        // Every party member receives completion progress and promotion check, and HUD is cleared
        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = leader.server.getPlayerList().getPlayer(memberUuid);
            PlayerGuildData memberData = member != null ? PlayerGuildData.get(member) : GuildSavedData.get(leader.serverLevel()).getOrCreate(memberUuid);
            memberData.incrementCompletedQuests(q.rank());
            if (member != null) {
                memberData.checkRankPromotion(member);
                memberData.save(member);
                memberData.syncQuestToClient(member);
                if (!member.getUUID().equals(leader.getUUID())) {
                    member.sendSystemMessage(Component.translatable("message.mushokuguild.party_quest_completed_broadcast", leader.getGameProfile().getName(), q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                    member.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
                }
            } else {
                memberData.checkRankPromotion(null);
                GuildSavedData.get(leader.serverLevel()).setDirty();
            }
        }

        return true;
    }

    public void abandonPartyQuest(ServerPlayer leader) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID()) || !party.hasActiveQuest()) return;

        GuildQuest q = party.getActiveQuest().getQuest();
        PlayerGuildData leaderData = PlayerGuildData.get(leader);
        leaderData.applyPenalty(leader, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_abandon"));
        leaderData.incrementFailedQuests();
        leaderData.save(leader);

        party.setActiveQuest(null);
        setDirty();

        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = leader.server.getPlayerList().getPlayer(memberUuid);
            if (member != null) {
                PlayerGuildData.get(member).syncQuestToClient(member);
                member.sendSystemMessage(Component.translatable("message.mushokuguild.party_quest_abandoned", q.getTitleComponent()).withStyle(ChatFormatting.RED));
            }
        }
    }

    public void failPartyQuest(GuildParty party, ServerLevel level) {
        if (!party.hasActiveQuest()) return;
        GuildQuest q = party.getActiveQuest().getQuest();

        UUID leaderUuid = party.getLeaderId();
        ServerPlayer leader = level.getServer().getPlayerList().getPlayer(leaderUuid);
        if (leader != null) {
            PlayerGuildData leaderData = PlayerGuildData.get(leader);
            leaderData.applyPenalty(leader, q.penaltyEmeralds(), Component.translatable("message.mushokuguild.reason_fail"));
            leaderData.incrementFailedQuests();
            leaderData.save(leader);
        } else {
            PlayerGuildData leaderData = GuildSavedData.get(level).getOrCreate(leaderUuid);
            leaderData.incrementFailedQuests();
            leaderData.addDebt(q.penaltyEmeralds());
            GuildSavedData.get(level).setDirty();
        }

        party.setActiveQuest(null);
        setDirty();

        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = level.getServer().getPlayerList().getPlayer(memberUuid);
            if (member != null) {
                PlayerGuildData.get(member).syncQuestToClient(member);
                member.sendSystemMessage(Component.translatable("message.mushokuguild.party_quest_failed", q.getTitleComponent()).withStyle(ChatFormatting.RED));
                member.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
        }
    }

    public void updatePartyGatherQuestProgress(GuildParty party, ServerLevel level) {
        ActiveGuildQuest aq = party.getActiveQuest();
        if (aq == null || aq.getQuest().type() != QuestObjectiveType.GATHER_ITEM) return;

        GuildQuest q = aq.getQuest();
        int total = 0;
        for (UUID memberUuid : party.getMembers()) {
            ServerPlayer member = level.getServer().getPlayerList().getPlayer(memberUuid);
            if (member != null) {
                total += PlayerGuildData.countInventoryItems(member, q.targetId());
            }
        }

        int newProgress = Math.min(q.targetCount(), total);
        boolean wasCompleted = aq.isCompleted();
        if (aq.getCurrentProgress() != newProgress) {
            aq.setProgress(newProgress);
            setDirty();
            for (UUID memberUuid : party.getMembers()) {
                ServerPlayer member = level.getServer().getPlayerList().getPlayer(memberUuid);
                if (member != null) {
                    PlayerGuildData.get(member).syncQuestToClient(member);
                    if (!wasCompleted && aq.isCompleted()) {
                        member.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                        member.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                    }
                }
            }
        }
    }

    public AdventurerRank getEffectiveRank(ServerPlayer player) {
        GuildParty party = getPartyByPlayer(player.getUUID());
        PlayerGuildData selfData = PlayerGuildData.get(player);
        if (party == null) {
            return selfData.getRank();
        }

        return party.getEffectiveRank(uuid -> {
            ServerPlayer member = player.server.getPlayerList().getPlayer(uuid);
            if (member != null) {
                return PlayerGuildData.get(member).getRank();
            }
            return AdventurerRank.F;
        });
    }

    @Nullable
    public UUID getPendingInvite(UUID playerId) {
        return pendingInvites.get(playerId);
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (GuildParty party : parties.values()) {
            list.add(party.saveToTag());
        }
        tag.put("parties", list);
        return tag;
    }

    public static GuildPartyManager load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        GuildPartyManager manager = new GuildPartyManager();
        if (tag.contains("parties", Tag.TAG_LIST)) {
            ListTag list = tag.getList("parties", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                GuildParty party = GuildParty.loadFromTag(list.getCompound(i));
                manager.parties.put(party.getId(), party);
                for (UUID member : party.getMembers()) {
                    manager.playerPartyMap.put(member, party.getId());
                }
            }
        }
        return manager;
    }
}
