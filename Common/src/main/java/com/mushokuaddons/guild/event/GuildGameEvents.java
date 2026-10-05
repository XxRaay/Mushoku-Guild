package com.mushokuaddons.guild.event;

import com.mushokuaddons.guild.adventurer.GuildParty;
import com.mushokuaddons.guild.adventurer.GuildPartyManager;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import com.mushokuaddons.guild.quest.QuestObjectiveType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class GuildGameEvents {
    private static int tickCounter = 0;

    public static void register() {
        // Monster kill tracking
        EntityEvent.LIVING_DEATH.register((LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) -> {
            if (source.getEntity() instanceof ServerPlayer killer) {
                ResourceLocation loc = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
                String entityId = loc.toString();

                progressPlayerAndParty(killer, QuestObjectiveType.KILL_ENTITY, entityId, 1);
            }
            return EventResult.pass();
        });

        // Item collection tracking
        PlayerEvent.PICKUP_ITEM_POST.register((Player player, ItemEntity entity, ItemStack stack) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                PlayerGuildData.get(serverPlayer).updateGatherQuestProgress(serverPlayer);
            }
        });

        // Server tick for quest timers, gathering progress, and discipline
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                PlayerGuildData guildData = PlayerGuildData.get(serverPlayer);
                if (guildData.getActiveQuest() != null) {
                    if (guildData.getActiveQuest().getQuest().type() == QuestObjectiveType.GATHER_ITEM && serverPlayer.tickCount % 10 == 0) {
                        guildData.updateGatherQuestProgress(serverPlayer);
                    }

                    if (!guildData.getActiveQuest().isCompleted()) {
                        boolean expired = guildData.getActiveQuest().tick();
                        if (expired) {
                            guildData.failQuest(serverPlayer);
                        } else if (serverPlayer.tickCount % 20 == 0) {
                            guildData.syncQuestToClient(serverPlayer);
                        }
                    }
                }
            }
        });

        // Login sync
        PlayerEvent.PLAYER_JOIN.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                PlayerGuildData guildData = PlayerGuildData.get(serverPlayer);
                guildData.updateGatherQuestProgress(serverPlayer);
                guildData.syncQuestToClient(serverPlayer);
            }
        });
    }

    private static void progressPlayerAndParty(ServerPlayer player, QuestObjectiveType type, String targetId, int amount) {
        GuildPartyManager partyManager = GuildPartyManager.get(player.serverLevel());
        GuildParty party = partyManager.getPartyByPlayer(player.getUUID());

        if (party != null) {
            // Shared progression for the entire party!
            for (UUID memberUuid : party.getMembers()) {
                ServerPlayer member = player.server.getPlayerList().getPlayer(memberUuid);
                if (member != null) {
                    PlayerGuildData.get(member).progressQuest(member, type, targetId, amount);
                }
            }
        } else {
            PlayerGuildData.get(player).progressQuest(player, type, targetId, amount);
        }
    }
}
