package com.mushokuaddons.guild.worldgen;

import net.minecraft.core.BlockPos;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class GuildStructureTracker {
    public static final double VILLAGE_GUILD_RADIUS = 200.0;
    private static final Set<BlockPos> REGISTERED_GUILDS = Collections.synchronizedSet(new HashSet<>());

    public static boolean isGuildNearby(BlockPos pos, double radius) {
        if (pos == null) return false;
        synchronized (REGISTERED_GUILDS) {
            for (BlockPos existing : REGISTERED_GUILDS) {
                if (existing.closerThan(pos, radius)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void recordGuild(BlockPos pos) {
        if (pos != null) {
            REGISTERED_GUILDS.add(pos.immutable());
        }
    }

    public static void clear() {
        REGISTERED_GUILDS.clear();
    }
}
