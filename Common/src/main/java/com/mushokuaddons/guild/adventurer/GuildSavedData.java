package com.mushokuaddons.guild.adventurer;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GuildSavedData extends SavedData {
    private static final String DATA_NAME = "mushokuguild_players";
    private final Map<UUID, PlayerGuildData> playerData = new ConcurrentHashMap<>();

    public static final Factory<GuildSavedData> FACTORY = new Factory<>(
            GuildSavedData::new,
            GuildSavedData::load,
            null
    );

    public static GuildSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public PlayerGuildData getOrCreate(UUID playerId) {
        return playerData.computeIfAbsent(playerId, PlayerGuildData::new);
    }

    public PlayerGuildData get(UUID playerId) {
        return playerData.get(playerId);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (PlayerGuildData data : playerData.values()) {
            CompoundTag pTag = data.saveToTag();
            pTag.putUUID("player_uuid", data.getPlayerId());
            list.add(pTag);
        }
        tag.put("players", list);
        return tag;
    }

    public static GuildSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        GuildSavedData savedData = new GuildSavedData();
        if (tag.contains("players", Tag.TAG_LIST)) {
            ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag pTag = list.getCompound(i);
                if (pTag.hasUUID("player_uuid")) {
                    UUID uuid = pTag.getUUID("player_uuid");
                    PlayerGuildData pData = new PlayerGuildData(uuid);
                    pData.loadFromTag(pTag);
                    savedData.playerData.put(uuid, pData);
                }
            }
        }
        return savedData;
    }
}
