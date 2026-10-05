package com.mushokuaddons.guild.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mushokuaddons.guild.adventurer.GuildParty;
import com.mushokuaddons.guild.adventurer.GuildPartyManager;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class PartyCommands {
    public static void register() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, environment) -> {
            var partyCommand = Commands.literal("party")
                    // /party create [name]
                    .then(Commands.literal("create")
                            .executes(ctx -> createParty(ctx, ""))
                            .then(Commands.argument("name", StringArgumentType.greedyString())
                                    .executes(ctx -> createParty(ctx, StringArgumentType.getString(ctx, "name")))))
                    // /party rename <name>
                    .then(Commands.literal("rename")
                            .then(Commands.argument("name", StringArgumentType.greedyString())
                                    .executes(PartyCommands::renameParty)))
                    // /party invite <target>
                    .then(Commands.literal("invite")
                            .then(Commands.argument("target", EntityArgument.player())
                                    .executes(PartyCommands::invitePlayer)))
                    // /party accept
                    .then(Commands.literal("accept")
                            .executes(PartyCommands::acceptInvite))
                    // /party leave
                    .then(Commands.literal("leave")
                            .executes(PartyCommands::leaveParty))
                    // /party info
                    .then(Commands.literal("info")
                            .executes(PartyCommands::partyInfo))
                    // fallback /party
                    .executes(ctx -> {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.mushokuguild.party_help").withStyle(ChatFormatting.GOLD), false);
                        return 1;
                    });

            dispatcher.register(partyCommand);
        });
    }

    private static int createParty(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;

        GuildPartyManager pm = GuildPartyManager.get(player.serverLevel());
        pm.createParty(player, name);
        return 1;
    }

    private static int renameParty(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;

        String newName = StringArgumentType.getString(ctx, "name");
        GuildPartyManager pm = GuildPartyManager.get(player.serverLevel());
        boolean success = pm.renameParty(player, newName);
        return success ? 1 : 0;
    }

    private static int invitePlayer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer leader = ctx.getSource().getPlayer();
        if (leader == null) return 0;

        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        GuildPartyManager pm = GuildPartyManager.get(leader.serverLevel());
        boolean success = pm.invitePlayer(leader, target);
        return success ? 1 : 0;
    }

    private static int acceptInvite(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;

        GuildPartyManager pm = GuildPartyManager.get(player.serverLevel());
        boolean success = pm.acceptInvite(player);
        return success ? 1 : 0;
    }

    private static int leaveParty(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;

        GuildPartyManager pm = GuildPartyManager.get(player.serverLevel());
        pm.leaveParty(player);
        return 1;
    }

    private static int partyInfo(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;

        GuildPartyManager pm = GuildPartyManager.get(player.serverLevel());
        GuildParty party = pm.getPartyByPlayer(player.getUUID());
        if (party == null) {
            ctx.getSource().sendFailure(Component.translatable("dialogue.mushokuguild.party_info_none"));
            return 0;
        }

        ctx.getSource().sendSuccess(() -> Component.literal("§6❖ Отряд: §e" + party.getName() + " §6❖"), false);
        ctx.getSource().sendSuccess(() -> Component.literal("§7Участники (" + party.getMembers().size() + "):"), false);
        for (UUID memberId : party.getMembers()) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(memberId);
            String name = member != null ? member.getGameProfile().getName() : memberId.toString().substring(0, 8);
            boolean isLead = party.isLeader(memberId);
            ctx.getSource().sendSuccess(() -> Component.literal("  " + (isLead ? "§6★ §e" : "§7• §f") + name + (isLead ? " §8(Лидер)" : "")), false);
        }
        return 1;
    }
}
