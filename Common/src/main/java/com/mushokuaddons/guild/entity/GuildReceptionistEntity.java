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
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class GuildReceptionistEntity extends PathfinderMob implements IDialogueHolder {

    public GuildReceptionistEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setCustomName(Component.literal("Мира (Регистратор Гильдии)"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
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
                .speaker("Мира (Регистратор Гильдии)")
                .text("Приветствую в Гильдии Искателей Приключений! Желаете зарегистрироваться в реестре авантюристов? Для создания нерушимой связи вам понадобится оставить каплю крови и связать карту со своей маной.")
                .choice("register", c -> c
                        .text("Зарегистрироваться как авантюрист (оставить каплю крови)")
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.registerAdventurer(sp);
                            ItemStack card = AdventurerCardItem.createForPlayer(sp);
                            if (!sp.getInventory().add(card)) {
                                sp.drop(card, false);
                            }
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })))
                .choice("info", c -> c
                        .text("Расскажите о гильдии и системе рангов")
                        .action(ChoiceAction.goTo("guild_info")))
                .choice("exit", c -> c
                        .text("Я просто осматриваюсь. До встречи.")
                        .action(ChoiceAction.close()))
        );
    }

    private void buildRegisteredTree(DialogueTree.Builder builder, ServerPlayer player, PlayerGuildData guildData,
                                     GuildPartyManager partyManager, @Nullable GuildParty party, AdventurerRank effectiveRank) {
        builder.startNode("main_menu");

        builder.node("main_menu", n -> {
            n.speaker("Мира (Регистратор Гильдии)");
            String partyInfo = party != null ? " [Отряд: §6" + party.getName() + "§f, Ранг отряда: §e" + effectiveRank.getLetter() + "§f]" : "";
            n.text("Рада видеть вас, авантюрист " + player.getGameProfile().getName() + "!" + partyInfo + " Чем могу помочь сегодня?");

            // 1. Submit completed quest
            if (guildData.getActiveQuest() != null && guildData.getActiveQuest().isCompleted()) {
                n.choice("claim_quest", c -> c
                        .text("§a✔ Сдать выполненный контракт: '" + guildData.getActiveQuest().getQuest().title() + "'")
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.completeAndClaim(sp);
                            ChoiceAction.close().execute(sp, ctx);
                        })));
            }

            // 2. Register new quest from held notice item
            ItemStack noticeStack = findQuestNoticeInHandOrInv(player);
            if (noticeStack != null) {
                String questId = QuestNoticeItem.getQuestId(noticeStack);
                GuildQuest quest = questId != null ? QuestPool.getById(questId) : null;
                if (quest != null) {
                    boolean canAccept = effectiveRank.canAccept(quest.rank());
                    n.choice("register_notice", c -> c
                            .text("Зарегистрировать контракт: §6[" + quest.rank().getLetter() + "] " + quest.title())
                            .condition(sp -> canAccept && guildData.getActiveQuest() == null)
                            .visibleWhenDisabled(true)
                            .disabledTooltip(Component.literal(canAccept ? "§cУ вас уже есть активный контракт!" : "§cНедостаточный ранг! Допустимы: " + getRankRangeStr(effectiveRank)))
                            .action(ChoiceAction.run((sp, ctx) -> {
                                noticeStack.shrink(1);
                                guildData.startQuest(sp, quest);
                                ChoiceAction.close().execute(sp, ctx);
                            })));
                }
            }

            // 3. Abandon active quest
            if (guildData.getActiveQuest() != null && !guildData.getActiveQuest().isCompleted()) {
                GuildQuest q = guildData.getActiveQuest().getQuest();
                n.choice("abandon_quest", c -> c
                        .text("§cОтказаться от текущего контракта (Штраф: " + q.penaltyEmeralds() + " изумрудов)")
                        .action(ChoiceAction.run((sp, ctx) -> {
                            guildData.abandonQuest(sp);
                            ChoiceAction.close().execute(sp, ctx);
                        })));
            }

            // 4. Reissue lost card
            if (!hasAdventurerCard(player)) {
                boolean hasEmeralds = player.getInventory().countItem(Items.EMERALD) >= 5;
                n.choice("reissue_card", c -> c
                        .text("Восстановить утерянную карту авантюриста (Цена: 5 изумрудов)")
                        .condition(sp -> hasEmeralds)
                        .visibleWhenDisabled(true)
                        .disabledTooltip(Component.literal("§cТребуется 5 изумрудов!"))
                        .action(ChoiceAction.run((sp, ctx) -> {
                            PlayerGuildData.deductEmeralds(sp, 5);
                            ItemStack newCard = AdventurerCardItem.createForPlayer(sp);
                            if (!sp.getInventory().add(newCard)) {
                                sp.drop(newCard, false);
                            }
                            sp.sendSystemMessage(Component.literal("§aКарта авантюриста успешно восстановлена!"));
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));
            }

            // 5. Party options
            n.choice("party_menu", c -> c
                    .text("Управление отрядом авантюристов")
                    .action(ChoiceAction.goTo("party_menu")));

            // 6. Guild Info
            n.choice("info", c -> c
                    .text("Справочник гильдии (ранги и дисциплина)")
                    .action(ChoiceAction.goTo("guild_info")));

            // 7. Exit
            n.choice("exit", c -> c
                    .text("До встречи.")
                    .action(ChoiceAction.close()));
        });

        // Party submenu
        builder.node("party_menu", n -> {
            n.speaker("Мира (Регистратор Гильдии)");
            n.text(party != null ?
                    "Вы состоите в отряде '§6" + party.getName() + "§f' (Лидер: " + (party.isLeader(player.getUUID()) ? "§aВы" : "§eДругой авантюрист") + "§f). Участников: " + party.getMembers().size() + "." :
                    "Вы не состоите в отряде. В гильдии искателей приключений объединение в отряд позволяет выполнять контракты вместе!");

            if (party == null) {
                // Option to create party
                n.choice("create_party", c -> c
                        .text("Создать новый отряд")
                        .action(ChoiceAction.run((sp, ctx) -> {
                            partyManager.createParty(sp, "Отряд " + sp.getGameProfile().getName());
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));

                // Option to accept pending invite
                if (partyManager.getPendingInvite(player.getUUID()) != null) {
                    n.choice("accept_invite", c -> c
                            .text("§a✔ Принять приглашение в отряд")
                            .action(ChoiceAction.run((sp, ctx) -> {
                                partyManager.acceptInvite(sp);
                                com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                            })));
                }
            } else {
                // If leader, can invite nearby players
                if (party.isLeader(player.getUUID())) {
                    List<ServerPlayer> nearbyPlayers = player.serverLevel().getPlayers(p ->
                            p != player && p.distanceToSqr(player) <= 100.0 && !partyManager.isInParty(p.getUUID()));

                    for (ServerPlayer candidate : nearbyPlayers) {
                        n.choice("invite_" + candidate.getGameProfile().getName(), c -> c
                                .text("Пригласить в отряд: §e" + candidate.getGameProfile().getName())
                                .action(ChoiceAction.run((sp, ctx) -> {
                                    partyManager.invitePlayer(sp, candidate);
                                    com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                                })));
                    }
                }

                // Leave party
                n.choice("leave_party", c -> c
                        .text("§cПокинуть отряд")
                        .action(ChoiceAction.run((sp, ctx) -> {
                            partyManager.leaveParty(sp);
                            com.mushokuaddons.dialogue.manager.DialogueManager.openDialogue(sp, getDialogueTree(sp), this);
                        })));
            }

            n.choice("back", c -> c
                    .text("Назад")
                    .action(ChoiceAction.goTo("main_menu")));
        });
    }

    private void buildInfoNodes(DialogueTree.Builder builder) {
        builder.node("guild_info", n -> n
                .speaker("Мира (Регистратор Гильдии)")
                .text("Иерархия рангов Гильдии:\n" +
                        "§7• Ранг F: Новички (сбор трав, помощь по деревне)\n" +
                        "§2• Ранг E-D: Истребление слабой фауны и сбор сырья\n" +
                        "§5• Ранг C-B: Опытные ветераны, средние монстры\n" +
                        "§b• Ранг A: Элита, опасные твари, картография, глубокие рейды\n" +
                        "§c• Ранг S и SS: Легенды, лабиринты, бедствия национального масштаба.\n\n" +
                        "Правило контрактов: вы можете брать задания своего ранга, на один ранг ниже или выше. Ранг отряда равен рангу сильнейшего бойца!")
                .choice("back", c -> c
                        .text("Понятно, спасибо.")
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
