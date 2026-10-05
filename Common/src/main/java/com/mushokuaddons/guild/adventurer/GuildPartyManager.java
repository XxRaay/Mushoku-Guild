package com.mushokuaddons.guild.adventurer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
        GuildParty party = new GuildParty(partyId, name.trim().isEmpty() ? "Отряд " + leader.getGameProfile().getName() : name, leader.getUUID());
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
        }

        setDirty();
        player.sendSystemMessage(Component.translatable("message.mushokuguild.party_left").withStyle(net.minecraft.ChatFormatting.GRAY));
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
