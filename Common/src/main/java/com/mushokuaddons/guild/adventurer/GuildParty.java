package com.mushokuaddons.guild.adventurer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.mushokuaddons.guild.quest.ActiveGuildQuest;
import org.jetbrains.annotations.Nullable;

public class GuildParty {
    private final UUID id;
    private String name;
    private UUID leaderId;
    private final Set<UUID> members = new HashSet<>();
    @Nullable
    private ActiveGuildQuest activeQuest = null;

    public GuildParty(UUID id, String name, UUID leaderId) {
        this.id = id;
        this.name = name;
        this.leaderId = leaderId;
        this.members.add(leaderId);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(UUID leaderId) {
        this.leaderId = leaderId;
        this.members.add(leaderId);
    }

    public Set<UUID> getMembers() {
        return Collections.unmodifiableSet(members);
    }

    public void addMember(UUID memberId) {
        members.add(memberId);
    }

    public void removeMember(UUID memberId) {
        members.remove(memberId);
    }

    public boolean isMember(UUID playerId) {
        return members.contains(playerId);
    }

    public boolean isLeader(UUID playerId) {
        return leaderId.equals(playerId);
    }

    /**
     * Group Rank Factor:
     * Party rank is determined by the rank of its strongest member!
     * This allows experienced veterans to carry novices for fast progression.
     */
    public AdventurerRank getEffectiveRank(Function<UUID, AdventurerRank> rankLookup) {
        AdventurerRank highest = AdventurerRank.F;
        for (UUID memberId : members) {
            AdventurerRank r = rankLookup.apply(memberId);
            if (r != null && r.ordinal() > highest.ordinal()) {
                highest = r;
            }
        }
        return highest;
    }

    @Nullable
    public ActiveGuildQuest getActiveQuest() {
        return activeQuest;
    }

    public void setActiveQuest(@Nullable ActiveGuildQuest activeQuest) {
        this.activeQuest = activeQuest;
    }

    public boolean hasActiveQuest() {
        return activeQuest != null;
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("name", name);
        tag.putUUID("leader_id", leaderId);

        ListTag list = new ListTag();
        for (UUID memberId : members) {
            list.add(StringTag.valueOf(memberId.toString()));
        }
        tag.put("members", list);

        if (activeQuest != null) {
            tag.put("active_quest", activeQuest.saveToTag());
        }
        return tag;
    }

    public static GuildParty loadFromTag(CompoundTag tag) {
        UUID id = tag.getUUID("id");
        String name = tag.getString("name");
        UUID leaderId = tag.getUUID("leader_id");
        GuildParty party = new GuildParty(id, name, leaderId);

        if (tag.contains("members", Tag.TAG_LIST)) {
            ListTag list = tag.getList("members", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                try {
                    party.members.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        if (tag.contains("active_quest")) {
            party.activeQuest = ActiveGuildQuest.loadFromTag(tag.getCompound("active_quest"));
        }
        return party;
    }
}
