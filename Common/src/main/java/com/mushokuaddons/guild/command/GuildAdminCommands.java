package com.mushokuaddons.guild.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mushokuaddons.guild.adventurer.AdventurerRank;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import com.mushokuaddons.guild.worldgen.GuildStructureBuilder;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Collections;

public class GuildAdminCommands {
    public static void register() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("guild")
                    .requires(source -> source.hasPermission(2))
                    // /guild spawn_hall [pos]
                    .then(Commands.literal("spawn_hall")
                            .executes(ctx -> spawnHall(ctx, false))
                            .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                    .executes(ctx -> spawnHall(ctx, true))))
                    // /guild rank set <targets> <rank>
                    .then(Commands.literal("rank")
                            .then(Commands.literal("set")
                                    .then(Commands.argument("targets", EntityArgument.players())
                                            .then(Commands.argument("rank", StringArgumentType.word())
                                                    .executes(GuildAdminCommands::setRank))))
                            .then(Commands.literal("get")
                                    .executes(ctx -> getRank(ctx, null))
                                    .then(Commands.argument("target", EntityArgument.player())
                                            .executes(ctx -> getRank(ctx, EntityArgument.getPlayer(ctx, "target"))))))
                    // /guild debt clear <targets>
                    .then(Commands.literal("debt")
                            .then(Commands.literal("clear")
                                    .then(Commands.argument("targets", EntityArgument.players())
                                            .executes(GuildAdminCommands::clearDebt))))
                    // /guild quest complete <targets>
                    .then(Commands.literal("quest")
                            .then(Commands.literal("complete")
                                    .then(Commands.argument("targets", EntityArgument.players())
                                            .executes(GuildAdminCommands::completeQuest)))
                            .then(Commands.literal("reset")
                                    .then(Commands.argument("targets", EntityArgument.players())
                                            .executes(GuildAdminCommands::resetQuest))))
            );

            // Direct shortcut command: /spawn_guild_hall [pos]
            dispatcher.register(Commands.literal("spawn_guild_hall")
                    .requires(source -> source.hasPermission(2))
                    .executes(ctx -> spawnHall(ctx, false))
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                            .executes(ctx -> spawnHall(ctx, true))));
        });
    }

    private static int spawnHall(CommandContext<CommandSourceStack> ctx, boolean hasPos) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos;
        if (hasPos) {
            try {
                pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
            } catch (Exception e) {
                pos = BlockPos.containing(source.getPosition());
            }
        } else {
            pos = BlockPos.containing(source.getPosition());
        }
        final BlockPos origin = pos;

        GuildStructureBuilder.placeInWorld(level, origin);
        source.sendSuccess(() -> Component.translatable("command.mushokuguild.spawn_hall_success",
                "[" + origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + "]").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int setRank(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        String rankStr = StringArgumentType.getString(ctx, "rank");
        AdventurerRank rank = AdventurerRank.fromString(rankStr, null);

        if (rank == null) {
            ctx.getSource().sendFailure(Component.literal("§cНеизвестный ранг: " + rankStr + ". Доступны: F, E, D, C, B, A, S, SS"));
            return 0;
        }

        for (ServerPlayer player : players) {
            PlayerGuildData data = PlayerGuildData.get(player);
            data.setRank(rank);
            data.save(player);
            player.sendSystemMessage(Component.translatable("message.mushokuguild.rank_promoted_desc", rank.getFormattedComponent()).withStyle(ChatFormatting.GOLD));
            ctx.getSource().sendSuccess(() -> Component.translatable("command.mushokuguild.rank_set", player.getName().getString(), rank.getFormattedComponent()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    private static int getRank(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        ServerPlayer player = target != null ? target : ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("§cУкажите целевого игрока!"));
            return 0;
        }

        PlayerGuildData data = PlayerGuildData.get(player);
        ctx.getSource().sendSuccess(() -> Component.literal("§6=== Авантюрист: §e" + player.getName().getString() + " §6==="), false);
        ctx.getSource().sendSuccess(() -> Component.literal("§7Ранг: ").append(data.getRank().getFormattedComponent()), false);
        ctx.getSource().sendSuccess(() -> Component.literal("§7Выполнено контрактов: §a" + data.getCompletedQuests() + " §7| Провалено: §c" + data.getFailedQuests()), false);
        ctx.getSource().sendSuccess(() -> Component.literal("§7Задолженность перед гильдией: §c" + data.getPenaltyDebt() + " из."), false);
        return 1;
    }

    private static int clearDebt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : players) {
            PlayerGuildData data = PlayerGuildData.get(player);
            // reset penalty debt via tag/reflection or direct setter
            data.clearDebt();
            data.save(player);
            ctx.getSource().sendSuccess(() -> Component.translatable("command.mushokuguild.debt_cleared", player.getName().getString()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    private static int completeQuest(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : players) {
            PlayerGuildData data = PlayerGuildData.get(player);
            if (data.getActiveQuest() != null) {
                data.getActiveQuest().incrementProgress(9999);
                data.save(player);
                data.syncQuestToClient(player);
                ctx.getSource().sendSuccess(() -> Component.translatable("command.mushokuguild.quest_completed", player.getName().getString()).withStyle(ChatFormatting.GREEN), true);
            }
        }
        return players.size();
    }

    private static int resetQuest(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : players) {
            PlayerGuildData data = PlayerGuildData.get(player);
            data.resetActiveQuest(player);
            ctx.getSource().sendSuccess(() -> Component.translatable("command.mushokuguild.quest_reset", player.getName().getString()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }
}
