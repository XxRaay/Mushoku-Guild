package com.mushokuaddons.guild.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncActiveQuestPacket(
        String questId,
        String title,
        String rankLetter,
        String objective,
        int currentProgress,
        int targetCount,
        int timeRemainingTicks,
        int penaltyEmeralds,
        boolean isCompleted,
        boolean isPartyQuest
) implements CustomPacketPayload {
    public static final Type<SyncActiveQuestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mushokuguild", "sync_active_quest"));

    public static final StreamCodec<ByteBuf, SyncActiveQuestPacket> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, val.questId());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.title());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.rankLetter());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.objective());
                ByteBufCodecs.INT.encode(buf, val.currentProgress());
                ByteBufCodecs.INT.encode(buf, val.targetCount());
                ByteBufCodecs.INT.encode(buf, val.timeRemainingTicks());
                ByteBufCodecs.INT.encode(buf, val.penaltyEmeralds());
                ByteBufCodecs.BOOL.encode(buf, val.isCompleted());
                ByteBufCodecs.BOOL.encode(buf, val.isPartyQuest());
            },
            buf -> new SyncActiveQuestPacket(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
