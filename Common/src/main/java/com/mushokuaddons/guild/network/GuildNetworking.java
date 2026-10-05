package com.mushokuaddons.guild.network;

import com.mushokuaddons.guild.client.network.ClientGuildPayloadHandler;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.server.level.ServerPlayer;

public class GuildNetworking {
    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, OpenCardPacket.TYPE, OpenCardPacket.STREAM_CODEC, (packet, context) -> {
            if (Platform.getEnvironment() == Env.CLIENT) {
                context.queue(() -> ClientGuildPayloadHandler.handleOpenCard(packet));
            }
        });

        NetworkManager.registerReceiver(NetworkManager.Side.S2C, OpenQuestBoardPacket.TYPE, OpenQuestBoardPacket.STREAM_CODEC, (packet, context) -> {
            if (Platform.getEnvironment() == Env.CLIENT) {
                context.queue(() -> ClientGuildPayloadHandler.handleOpenBoard(packet));
            }
        });

        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncActiveQuestPacket.TYPE, SyncActiveQuestPacket.STREAM_CODEC, (packet, context) -> {
            if (Platform.getEnvironment() == Env.CLIENT) {
                context.queue(() -> ClientGuildPayloadHandler.handleSyncActiveQuest(packet));
            }
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, TearNoticePacket.TYPE, TearNoticePacket.STREAM_CODEC, (packet, context) -> {
            if (context.getPlayer() instanceof ServerPlayer sp) {
                context.queue(() -> packet.handle(sp));
            }
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ReturnNoticePacket.TYPE, ReturnNoticePacket.STREAM_CODEC, (packet, context) -> {
            if (context.getPlayer() instanceof ServerPlayer sp) {
                context.queue(() -> packet.handle(sp));
            }
        });
    }
}
