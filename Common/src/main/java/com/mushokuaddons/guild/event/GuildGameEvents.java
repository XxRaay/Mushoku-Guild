package com.mushokuaddons.guild.event;

import com.mushokuaddons.guild.adventurer.GuildParty;
import com.mushokuaddons.guild.adventurer.GuildPartyManager;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import com.mushokuaddons.guild.quest.ActiveGuildQuest;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestObjectiveType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class GuildGameEvents {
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
                GuildParty party = GuildPartyManager.get(serverPlayer.serverLevel()).getPartyByPlayer(serverPlayer.getUUID());
                if (party != null && party.hasActiveQuest()) {
                    GuildPartyManager.get(serverPlayer.serverLevel()).updatePartyGatherQuestProgress(party, serverPlayer.serverLevel());
                } else {
                    PlayerGuildData.get(serverPlayer).updateGatherQuestProgress(serverPlayer);
                }
            }
        });

        // Server tick for quest timers, gathering progress, and discipline
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                PlayerGuildData guildData = PlayerGuildData.get(serverPlayer);
                GuildPartyManager partyManager = GuildPartyManager.get(serverPlayer.serverLevel());
                GuildParty party = partyManager.getPartyByPlayer(serverPlayer.getUUID());

                // 1. Party Quest Ticking
                if (party != null && party.hasActiveQuest()) {
                    boolean isDesignatedTicker = party.isLeader(serverPlayer.getUUID());
                    if (!isDesignatedTicker) {
                        ServerPlayer leaderPlayer = serverPlayer.server.getPlayerList().getPlayer(party.getLeaderId());
                        if (leaderPlayer == null) {
                            // Leader is offline; pick the first online member
                            for (UUID mUuid : party.getMembers()) {
                                ServerPlayer m = serverPlayer.server.getPlayerList().getPlayer(mUuid);
                                if (m != null) {
                                    isDesignatedTicker = m.getUUID().equals(serverPlayer.getUUID());
                                    break;
                                }
                            }
                        }
                    }

                    if (isDesignatedTicker) {
                        ActiveGuildQuest pq = party.getActiveQuest();
                        if (pq.getQuest().type() == QuestObjectiveType.GATHER_ITEM && serverPlayer.tickCount % 10 == 0) {
                            partyManager.updatePartyGatherQuestProgress(party, serverPlayer.serverLevel());
                        }

                        if (!pq.isCompleted()) {
                            boolean expired = pq.tick();
                            if (expired) {
                                partyManager.failPartyQuest(party, serverPlayer.serverLevel());
                            } else if (serverPlayer.tickCount % 20 == 0) {
                                partyManager.setDirty();
                                for (UUID mUuid : party.getMembers()) {
                                    ServerPlayer m = serverPlayer.server.getPlayerList().getPlayer(mUuid);
                                    if (m != null) {
                                        PlayerGuildData.get(m).syncQuestToClient(m);
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Individual Quest Ticking
                ActiveGuildQuest iq = guildData.getIndividualQuest();
                if (iq != null) {
                    if (iq.getQuest().type() == QuestObjectiveType.GATHER_ITEM && serverPlayer.tickCount % 10 == 0) {
                        guildData.updateGatherQuestProgress(serverPlayer);
                    }

                    if (!iq.isCompleted()) {
                        boolean expired = iq.tick();
                        if (expired) {
                            guildData.failIndividualQuest(serverPlayer);
                        } else if (serverPlayer.tickCount % 20 == 0) {
                            guildData.save(serverPlayer);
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
                GuildParty party = GuildPartyManager.get(serverPlayer.serverLevel()).getPartyByPlayer(serverPlayer.getUUID());
                if (party != null && party.hasActiveQuest()) {
                    GuildPartyManager.get(serverPlayer.serverLevel()).updatePartyGatherQuestProgress(party, serverPlayer.serverLevel());
                } else {
                    guildData.updateGatherQuestProgress(serverPlayer);
                }
                guildData.syncQuestToClient(serverPlayer);
            }
        });
    }

    private static void progressPlayerAndParty(ServerPlayer player, QuestObjectiveType type, String targetId, int amount) {
        GuildPartyManager partyManager = GuildPartyManager.get(player.serverLevel());
        GuildParty party = partyManager.getPartyByPlayer(player.getUUID());

        if (party != null && party.hasActiveQuest()) {
            ActiveGuildQuest aq = party.getActiveQuest();
            GuildQuest q = aq.getQuest();
            if (!aq.isCompleted() && q.type() == type && PlayerGuildData.matchesTarget(q.targetId(), targetId)) {
                aq.incrementProgress(amount);
                partyManager.setDirty();
                boolean completed = aq.isCompleted();
                for (UUID memberUuid : party.getMembers()) {
                    ServerPlayer member = player.server.getPlayerList().getPlayer(memberUuid);
                    if (member != null) {
                        PlayerGuildData.get(member).syncQuestToClient(member);
                        if (completed) {
                            member.sendSystemMessage(Component.translatable("message.mushokuguild.contract_completed", q.getTitleComponent()).withStyle(ChatFormatting.GREEN));
                            member.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                        }
                    }
                }
            }
        } else {
            PlayerGuildData.get(player).progressQuest(player, type, targetId, amount);
        }
    }
}
