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

        leader.sendSystemMessage(Component.literal("§aОтряд '§e" + party.getName() + "§a' успешно основан!"));
        return party;
    }

    public boolean invitePlayer(ServerPlayer leader, ServerPlayer target) {
        GuildParty party = getPartyByPlayer(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.literal("§cТолько лидер отряда может приглашать участников."));
            return false;
        }

        if (isInParty(target.getUUID())) {
            leader.sendSystemMessage(Component.literal("§cЭтот авантюрист уже состоит в отряде."));
            return false;
        }

        pendingInvites.put(target.getUUID(), party.getId());
        target.sendSystemMessage(Component.literal("§eВас пригласили в отряд '§6" + party.getName() + "§e'! Подойдите к регистратору гильдии, чтобы принять приглашение."));
        leader.sendSystemMessage(Component.literal("§aПриглашение отправлено авантюристу §e" + target.getGameProfile().getName()));
        return true;
    }

    public boolean acceptInvite(ServerPlayer target) {
        UUID partyId = pendingInvites.remove(target.getUUID());
        if (partyId == null) {
            target.sendSystemMessage(Component.literal("§cУ вас нет активных приглашений в отряд."));
            return false;
        }

        GuildParty party = parties.get(partyId);
        if (party == null) {
            target.sendSystemMessage(Component.literal("§cОтряд больше не существует."));
            return false;
        }

        party.addMember(target.getUUID());
        playerPartyMap.put(target.getUUID(), partyId);
        setDirty();

        target.sendSystemMessage(Component.literal("§aВы вступили в отряд '§6" + party.getName() + "§a'!"));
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
        player.sendSystemMessage(Component.literal("§7Вы покинули отряд."));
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
