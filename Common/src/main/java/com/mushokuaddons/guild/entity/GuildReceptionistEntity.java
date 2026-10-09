package com.mushokuaddons.guild.entity;

import com.mushokuaddons.dialogue.api.ChoiceAction;
import com.mushokuaddons.dialogue.api.DialogueChoice;
import com.mushokuaddons.dialogue.api.DialogueNode;
import com.mushokuaddons.dialogue.api.DialogueTree;
import com.mushokuaddons.dialogue.api.IDialogueHolder;
import com.mushokuaddons.guild.adventurer.AdventurerRank;
import com.mushokuaddons.guild.adventurer.GuildParty;
import com.mushokuaddons.guild.adventurer.GuildPartyManager;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.item.AdventurerCardItem;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import com.mushokuaddons.guild.quest.ActiveGuildQuest;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GuildReceptionistEntity extends PathfinderMob implements IDialogueHolder {

    public GuildReceptionistEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setCustomName(Component.translatable("entity.mushokuguild.guild_receptionist"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        super.readAdditionalSaveData(compoundTag);
        this.setCustomName(Component.translatable("entity.mushokuguild.guild_receptionist"));
        this.setCustomNameVisible(true);
    }

    @Override
    public Component getCustomName() {
        Component name = super.getCustomName();
        if (name == null || name.getString().contains("Мира") || name.getString().contains("Mira")) {
            return Component.translatable("entity.mushokuguild.guild_receptionist");
        }
        return name;
    }

    @Override
    public Component getName() {
        return Component.translatable("entity.mushokuguild.guild_receptionist");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.mushokuguild.guild_receptionist");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ===================== IMMOVABLE NPC LOGIC =====================
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
        // Do not move when pushed
    }

    @Override
    protected void doPush(Entity entity) {
        // Do not push or be pushed
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.BLOCK;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        // Immune to knockback
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public void setDeltaMovement(Vec3 deltaMovement) {
        super.setDeltaMovement(new Vec3(0, Math.min(0.0, deltaMovement.y), 0));
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        if (type == MoverType.PISTON) {
            return;
        }
        super.move(type, new Vec3(0, Math.min(0.0, movement.y), 0));
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(new Vec3(0, travelVector.y, 0));
    }

    @Nullable
    @Override
    public DialogueTree getDialogueTree(ServerPlayer player) {
        PlayerGuildData guildData = PlayerGuildData.get(player);
        GuildPartyManager partyManager = GuildPartyManager.get(player.serverLevel());
        GuildParty party = partyManager.getPartyByPlayer(player.getUUID());
        AdventurerRank effectiveRank = partyManager.getEffectiveRank(player);

        DialogueTree.Builder treeBuilder = DialogueTree.builder("receptionist_" + player.getUUID());

        if (!guildData.isRegistered()) {
            buildUnregisteredTree(treeBuilder, player, guildData);
        } else {
            buildRegisteredTree(treeBuilder, player, guildData, partyManager, party, effectiveRank);
        }

        buildInfoNodes(treeBuilder);

        return treeBuilder.build();
    }

    private void buildUnregisteredTree(DialogueTree.Builder builder, ServerPlayer player, PlayerGuildData guildData) {
        builder.startNode("welcome_unreg");

        builder.node("welcome_unreg", n -> n
                .speaker(Component.translatable("entity.mushokuguild.guild_receptionist"))
                .text(Component.translatable("dialogue.mushokuguild.welcome_unreg"))
                .choice("register", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.register_choice"))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.registerAdventurer(sp);
                            ItemStack card = AdventurerCardItem.createForPlayer(sp);
                            if (!sp.getInventory().add(card)) {
                                sp.drop(card, false);
                            }
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })))
                .choice("info", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.info_choice"))
                        .action(ChoiceAction.goTo("guild_info")))
                .choice("exit", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.exit_choice"))
                        .action(ChoiceAction.close()))
        );
    }

    private void buildRegisteredTree(DialogueTree.Builder builder, ServerPlayer player, PlayerGuildData guildData,
                                     GuildPartyManager partyManager, @Nullable GuildParty party, AdventurerRank effectiveRank) {
        guildData.updateGatherQuestProgress(player);
        builder.startNode("main_menu");

        builder.node("main_menu", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            String partyInfo = party != null ?
                    Component.translatable("dialogue.mushokuguild.party_badge", party.getName(), effectiveRank.getLetter()).getString() : "";
            n.text(Component.translatable("dialogue.mushokuguild.main_menu", player.getGameProfile().getName(), partyInfo));

            boolean hasParty = party != null;
            boolean isLeader = hasParty && party.isLeader(player.getUUID());
            boolean partyHasQuest = hasParty && party.hasActiveQuest();
            ActiveGuildQuest partyQuest = partyHasQuest ? party.getActiveQuest() : null;
            ActiveGuildQuest individualQuest = guildData.getIndividualQuest();

            // 1. Submit completed quest
            // Case 1A: Group quest is active
            if (partyHasQuest) {
                if (isLeader) {
                    if (partyQuest.isCompleted()) {
                        n.choice("claim_party_quest", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.claim_party_quest", partyQuest.getQuest().getTitleComponent()))
                                .action(ChoiceAction.run((sp, ctx) -> {
                                    boolean success = partyManager.completePartyQuest(sp);
                                    if (success) {
                                        PlayerGuildData.get(sp).syncQuestToClient(sp);
                                        ChoiceAction.close().execute(sp, ctx);
                                    } else {
                                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                                    }
                                })));
                    }
                } else {
                    if (partyQuest.isCompleted()) {
                        String leaderName = "Лидер";
                        ServerPlayer leaderPlayer = player.server.getPlayerList().getPlayer(party.getLeaderId());
                        if (leaderPlayer != null) {
                            leaderName = leaderPlayer.getGameProfile().getName();
                        }
                        final String finalLeaderName = leaderName;
                        n.choice("claim_party_quest_member", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.claim_party_quest_member", partyQuest.getQuest().getTitleComponent()))
                                .condition(sp -> false)
                                .visibleWhenDisabled(true)
                                .disabledTooltip(Component.translatable("tooltip.mushokuguild.claim_party_leader_only", finalLeaderName)));
                    }
                }
            }

            // Case 1B: Individual quest is active and completed
            if (individualQuest != null && individualQuest.isCompleted()) {
                n.choice("claim_individual_quest", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.claim_individual_quest", individualQuest.getQuest().getTitleComponent()))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.completeAndClaimIndividual(sp);
                            ChoiceAction.close().execute(sp, ctx);
                        })));
            }

            // 2. Register new quest from held notice item
            ItemStack noticeStack = findQuestNoticeInHandOrInv(player);
            if (noticeStack != null) {
                String questId = QuestNoticeItem.getQuestId(noticeStack);
                GuildQuest quest = questId != null ? QuestPool.getById(questId) : null;
                if (quest != null) {
                    if (isLeader) {
                        boolean rankAllowed = effectiveRank.canAccept(quest.rank());
                        boolean canAccept = rankAllowed && !partyHasQuest;
                        Component disabledTip;
                        if (!rankAllowed) {
                            disabledTip = Component.translatable("tooltip.mushokuguild.insufficient_party_rank", effectiveRank.getLetter(), getRankRangeStr(effectiveRank));
                        } else if (partyHasQuest) {
                            disabledTip = Component.translatable("tooltip.mushokuguild.party_quest_already_active");
                        } else {
                            disabledTip = Component.empty();
                        }

                        n.choice("register_notice_party", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.register_notice_party", quest.rank().getLetter(), quest.getTitleComponent()))
                                .condition(sp -> canAccept)
                                .visibleWhenDisabled(true)
                                .disabledTooltip(disabledTip)
                                .action(ChoiceAction.run((sp, ctx) -> {
                                    noticeStack.shrink(1);
                                    partyManager.startPartyQuest(sp, quest);
                                    ChoiceAction.close().execute(sp, ctx);
                                })));
                    } else if (hasParty) {
                        boolean rankAllowed = guildData.getRank().canAccept(quest.rank());
                        boolean canAccept = rankAllowed && !partyHasQuest && individualQuest == null;
                        Component disabledTip;
                        if (partyHasQuest) {
                            disabledTip = Component.translatable("tooltip.mushokuguild.party_quest_already_active");
                        } else if (!rankAllowed) {
                            disabledTip = Component.translatable("tooltip.mushokuguild.insufficient_personal_rank", guildData.getRank().getLetter(), getRankRangeStr(guildData.getRank()));
                        } else if (individualQuest != null) {
                            disabledTip = Component.translatable("tooltip.mushokuguild.active_contract_exists");
                        } else {
                            disabledTip = Component.empty();
                        }

                        n.choice("register_notice_individual", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.register_notice_individual", quest.rank().getLetter(), quest.getTitleComponent()))
                                .condition(sp -> canAccept)
                                .visibleWhenDisabled(true)
                                .disabledTooltip(disabledTip)
                                .action(ChoiceAction.run((sp, ctx) -> {
                                    noticeStack.shrink(1);
                                    guildData.startIndividualQuest(sp, quest);
                                    ChoiceAction.close().execute(sp, ctx);
                                })));
                    } else {
                        boolean rankAllowed = guildData.getRank().canAccept(quest.rank());
                        boolean canAccept = rankAllowed && individualQuest == null;
                        Component disabledTip = !rankAllowed ?
                                Component.translatable("tooltip.mushokuguild.insufficient_personal_rank", guildData.getRank().getLetter(), getRankRangeStr(guildData.getRank())) :
                                Component.translatable("tooltip.mushokuguild.active_contract_exists");

                        n.choice("register_notice_individual", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.register_notice_individual", quest.rank().getLetter(), quest.getTitleComponent()))
                                .condition(sp -> canAccept)
                                .visibleWhenDisabled(true)
                                .disabledTooltip(disabledTip)
                                .action(ChoiceAction.run((sp, ctx) -> {
                                    noticeStack.shrink(1);
                                    guildData.startIndividualQuest(sp, quest);
                                    ChoiceAction.close().execute(sp, ctx);
                                })));
                    }
                }
            }

            // 3. Abandon active quest
            if (partyHasQuest && isLeader && !partyQuest.isCompleted()) {
                GuildQuest q = partyQuest.getQuest();
                n.choice("abandon_party_quest", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.abandon_party_quest", q.penaltyEmeralds()))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            partyManager.abandonPartyQuest(sp);
                            ChoiceAction.close().execute(sp, ctx);
                        })));
            }
            if (individualQuest != null && !individualQuest.isCompleted()) {
                GuildQuest q = individualQuest.getQuest();
                n.choice("abandon_individual_quest", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.abandon_individual_quest", q.penaltyEmeralds()))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.abandonIndividualQuest(sp);
                            ChoiceAction.close().execute(sp, ctx);
                        })));
            }

            // 4. Pay disciplinary debt if present
            if (guildData.getPenaltyDebt() > 0) {
                int debt = guildData.getPenaltyDebt();
                int playerEmeralds = player.getInventory().countItem(Items.EMERALD);
                if (playerEmeralds >= debt) {
                    n.choice("pay_debt_full", c -> c
                            .text(Component.translatable("dialogue.mushokuguild.pay_debt_full", debt))
                            .action(ChoiceAction.run((sp, ctx) -> {
                                PlayerGuildData.deductEmeralds(sp, debt);
                                guildData.clearDebt();
                                guildData.save(sp);
                                sp.sendSystemMessage(Component.translatable("message.mushokuguild.debt_cleared", debt));
                                sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                                com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                            })));
                } else if (playerEmeralds > 0) {
                    n.choice("pay_debt_partial", c -> c
                            .text(Component.translatable("dialogue.mushokuguild.pay_debt_partial", playerEmeralds, debt))
                            .action(ChoiceAction.run((sp, ctx) -> {
                                PlayerGuildData.deductEmeralds(sp, playerEmeralds);
                                guildData.reduceDebt(playerEmeralds);
                                guildData.save(sp);
                                sp.sendSystemMessage(Component.translatable("message.mushokuguild.debt_partially_paid", playerEmeralds, guildData.getPenaltyDebt()));
                                sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                                com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                            })));
                } else {
                    n.choice("pay_debt_none", c -> c
                            .text(Component.translatable("dialogue.mushokuguild.pay_debt_full", debt))
                            .condition(sp -> false)
                            .visibleWhenDisabled(true)
                            .disabledTooltip(Component.translatable("dialogue.mushokuguild.pay_debt_need", debt)));
                }
            }

            // 5. Reissue lost card
            if (!hasAdventurerCard(player)) {
                boolean hasFunds = com.mushokuaddons.guild.integration.GuildCurrencyBridge.hasReissueFunds(player, blockPosition(), 5);
                n.choice("reissue_card", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.reissue_card"))
                        .condition(sp -> hasFunds)
                        .visibleWhenDisabled(true)
                        .disabledTooltip(Component.translatable("tooltip.mushokuguild.need_emeralds"))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            com.mushokuaddons.guild.integration.GuildCurrencyBridge.deductReissueFunds(sp, blockPosition(), 5);
                            ItemStack newCard = AdventurerCardItem.createForPlayer(sp);
                            if (!sp.getInventory().add(newCard)) {
                                sp.drop(newCard, false);
                            }
                            sp.sendSystemMessage(Component.translatable("message.mushokuguild.card_reissued"));
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));
            }

            // 6. Currency Exchange (when MushokuCurrency is present)
            if (com.mushokuaddons.guild.integration.GuildCurrencyBridge.isCurrencyModLoaded()) {
                n.choice("exchange_currency", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.exchange_choice"))
                        .action(ChoiceAction.goTo("currency_exchange_menu")));
            }

            // 7. Party options
            n.choice("party_menu", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.party_menu"))
                    .action(ChoiceAction.goTo("party_menu")));

            // 8. Guild Info
            n.choice("info", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.info_choice"))
                    .action(ChoiceAction.goTo("guild_info")));

            // 9. Exit
            n.choice("exit", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.goodbye"))
                    .action(ChoiceAction.close()));
        });

        // Party submenu
        builder.node("party_menu", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            if (party != null) {
                String leaderStr = party.isLeader(player.getUUID()) ?
                        Component.translatable("dialogue.mushokuguild.party_leader_you").getString() :
                        Component.translatable("dialogue.mushokuguild.party_leader_other").getString();
                n.text(Component.translatable("dialogue.mushokuguild.party_info_in", party.getName(), leaderStr, party.getMembers().size()));
            } else {
                n.text(Component.translatable("dialogue.mushokuguild.party_info_none"));
            }

            if (party == null) {
                // Option to create party
                n.choice("create_party", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.create_party"))
                        .action(ChoiceAction.goTo("party_create_input")));

                // Option to accept pending invite
                if (partyManager.getPendingInvite(player.getUUID()) != null) {
                    n.choice("accept_invite", c -> c
                            .text(Component.translatable("dialogue.mushokuguild.accept_invite"))
                            .action(ChoiceAction.run((sp, ctx) -> {
                                partyManager.acceptInvite(sp);
                                com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                            })));
                }
            } else {
                // If leader, can rename and invite
                if (party.isLeader(player.getUUID())) {
                    // Rename party option
                    n.choice("rename_party", c -> c
                            .text(Component.translatable("dialogue.mushokuguild.rename_party"))
                            .action(ChoiceAction.goTo("party_rename_menu")));

                    // List candidates to invite: strictly players who are nearby (standing in/around the guild hall, within 16 blocks of the receptionist)
                    double maxDistSq = 256.0;
                    List<ServerPlayer> candidates = new ArrayList<>(player.serverLevel().getPlayers(p ->
                            p != player && !partyManager.isInParty(p.getUUID()) && p.distanceToSqr(this) <= maxDistSq));
                    candidates.sort((p1, p2) -> Double.compare(p1.distanceToSqr(player), p2.distanceToSqr(player)));

                    if (candidates.isEmpty()) {
                        n.choice("no_candidates", c -> c
                                .text(Component.translatable("dialogue.mushokuguild.invite_no_nearby"))
                                .condition(sp -> false)
                                .visibleWhenDisabled(true)
                                .disabledTooltip(Component.translatable("dialogue.mushokuguild.invite_no_nearby_tip")));
                    } else {
                        for (ServerPlayer candidate : candidates) {
                            UUID pending = partyManager.getPendingInvite(candidate.getUUID());
                            boolean alreadyInvited = pending != null && pending.equals(party.getId());
                            n.choice("invite_" + candidate.getGameProfile().getName(), c -> c
                                    .text(Component.translatable(alreadyInvited ?
                                            "dialogue.mushokuguild.invite_already_sent" :
                                            "dialogue.mushokuguild.invite_candidate", candidate.getGameProfile().getName()))
                                    .condition(sp -> !alreadyInvited)
                                    .visibleWhenDisabled(true)
                                    .action(ChoiceAction.run((sp, ctx) -> {
                                        partyManager.invitePlayer(sp, candidate);
                                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                                    })));
                        }
                    }
                }

                // Leave party
                n.choice("leave_party", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.leave_party"))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            partyManager.leaveParty(sp);
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));
            }

            n.choice("back", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.back"))
                    .action(ChoiceAction.goTo("main_menu")));
        });

        // Party Rename submenu
        builder.node("party_rename_menu", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            n.text(Component.translatable("dialogue.mushokuguild.party_rename_intro"));

            // Option to type custom name
            n.choice("custom_rename", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.party_rename_custom_choice"))
                    .action(ChoiceAction.goTo("party_rename_custom_input")));

            String[] presets = new String[]{
                    "Тупик",
                    "Клыки чёрного волка",
                    "Серебряный рассвет",
                    "Слепящий луч",
                    "Всадники шторма",
                    "Крылья феникса",
                    "Искатели лабиринта",
                    "Северный ветер"
            };

            for (String preset : presets) {
                n.choice("preset_" + Math.abs(preset.hashCode()), c -> c
                        .text(Component.literal("§6❖ §f" + preset))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            partyManager.renameParty(sp, preset);
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));
            }

            // Option to reset name to default leader's name
            String defaultName = "Отряд " + player.getGameProfile().getName();
            n.choice("reset_default_name", c -> c
                    .text(Component.literal("§7❖ " + defaultName))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        partyManager.renameParty(sp, defaultName);
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            n.choice("back_party", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.back"))
                    .action(ChoiceAction.goTo("party_menu")));
        });

        // Party Creation with Custom Name input
        builder.node("party_create_input", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            n.text(Component.translatable("dialogue.mushokuguild.party_create_intro"));
            n.input(Component.translatable("dialogue.mushokuguild.party_name_input_hint"),
                    "Отряд " + player.getGameProfile().getName(), 28);

            n.choice("confirm_create", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.party_create_confirm"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        String name = ctx.input().trim();
                        if (name.isEmpty()) {
                            name = "Отряд " + sp.getGameProfile().getName();
                        }
                        partyManager.createParty(sp, name);
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            n.choice("back_party", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.back"))
                    .action(ChoiceAction.goTo("party_menu")));
        });

        // Party Rename with Custom Name input
        builder.node("party_rename_custom_input", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            n.text(Component.translatable("dialogue.mushokuguild.party_rename_custom_intro"));
            String initial = party != null ? party.getName() : "Отряд " + player.getGameProfile().getName();
            n.input(Component.translatable("dialogue.mushokuguild.party_name_input_hint"), initial, 28);

            n.choice("confirm_rename", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.party_rename_confirm"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        String name = ctx.input().trim();
                        if (!name.isEmpty()) {
                            partyManager.renameParty(sp, name);
                        }
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            n.choice("back_rename", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.back"))
                    .action(ChoiceAction.goTo("party_rename_menu")));
        });

        // Currency Exchange submenu
        builder.node("currency_exchange_menu", n -> {
            n.speaker(Component.translatable("entity.mushokuguild.guild_receptionist"));
            Component localCurrency = com.mushokuaddons.guild.integration.GuildCurrencyBridge.getLocalRegionDisplayName(this);
            n.text(Component.translatable("dialogue.mushokuguild.exchange_menu", localCurrency));

            // Exchange emeralds for local coins
            n.choice("exchange_emeralds", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.exchange_emeralds"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        boolean ok = com.mushokuaddons.guild.integration.GuildCurrencyBridge.exchangeEmeraldsToLocal(sp, blockPosition());
                        if (!ok) {
                            sp.sendSystemMessage(Component.translatable("dialogue.mushokuguild.exchange_no_funds"));
                        }
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            // Exchange foreign currency to local
            n.choice("exchange_to_local", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.exchange_to_local"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        boolean ok = com.mushokuaddons.guild.integration.GuildCurrencyBridge.exchangeForeignToLocal(sp, blockPosition());
                        if (!ok) {
                            sp.sendSystemMessage(Component.translatable("dialogue.mushokuguild.exchange_no_funds"));
                        }
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            // Split large coins
            n.choice("exchange_split", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.exchange_split"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        boolean ok = com.mushokuaddons.guild.integration.GuildCurrencyBridge.splitLocalCoins(sp, blockPosition());
                        if (!ok) {
                            sp.sendSystemMessage(Component.translatable("dialogue.mushokuguild.exchange_no_funds"));
                        }
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            // Fuse small coins
            n.choice("exchange_fuse", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.exchange_fuse"))
                    .action(ChoiceAction.run((sp, ctx) -> {
                        boolean ok = com.mushokuaddons.guild.integration.GuildCurrencyBridge.fuseLocalCoins(sp, blockPosition());
                        if (!ok) {
                            sp.sendSystemMessage(Component.translatable("dialogue.mushokuguild.exchange_no_funds"));
                        }
                        com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                    })));

            // Back
            n.choice("back_main", c -> c
                    .text(Component.translatable("dialogue.mushokuguild.back"))
                    .action(ChoiceAction.goTo("main_menu")));
        });
    }

    private void buildInfoNodes(DialogueTree.Builder builder) {
        builder.node("guild_info", n -> n
                .speaker(Component.translatable("entity.mushokuguild.guild_receptionist"))
                .text(Component.translatable("dialogue.mushokuguild.guide_text"))
                .choice("back", c -> c
                        .text(Component.translatable("dialogue.mushokuguild.back_thanks"))
                        .action(ChoiceAction.close()))
        );
    }

    private static String getRankRangeStr(AdventurerRank rank) {
        int min = Math.max(0, rank.ordinal() - 1);
        int max = Math.min(AdventurerRank.values().length - 1, rank.ordinal() + 1);
        return "[" + AdventurerRank.values()[min].getLetter() + " - " + AdventurerRank.values()[max].getLetter() + "]";
    }

    private static boolean hasAdventurerCard(ServerPlayer player) {
        for (ItemStack item : player.getInventory().items) {
            if (item.is(ModItems.ADVENTURER_CARD.get())) {
                CustomData data = item.get(DataComponents.CUSTOM_DATA);
                if (data != null && data.copyTag().hasUUID(AdventurerCardItem.TAG_BOUND_UUID)) {
                    if (data.copyTag().getUUID(AdventurerCardItem.TAG_BOUND_UUID).equals(player.getUUID())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static ItemStack findQuestNoticeInHandOrInv(ServerPlayer player) {
        if (player.getMainHandItem().is(ModItems.QUEST_NOTICE.get())) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().is(ModItems.QUEST_NOTICE.get())) {
            return player.getOffhandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.QUEST_NOTICE.get())) {
                return stack;
            }
        }
        return null;
    }
}
