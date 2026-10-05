package com.mushokuaddons.guild.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record OpenQuestBoardPacket(
        BlockPos boardPos,
        List<BoardQuestEntry> quests
) implements CustomPacketPayload {
    public static final Type<OpenQuestBoardPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mushokuguild", "open_quest_board"));

    public static final StreamCodec<ByteBuf, BoardQuestEntry> ENTRY_STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, val.id());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.title());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.rankLetter());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.client());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.description());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.objective());
                ByteBufCodecs.INT.encode(buf, val.targetCount());
                ByteBufCodecs.INT.encode(buf, val.rewardEmeralds());
                ByteBufCodecs.INT.encode(buf, val.penaltyEmeralds());
                ByteBufCodecs.INT.encode(buf, val.timeLimitSeconds());
            },
            buf -> new BoardQuestEntry(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf)
            )
    );

    public static final StreamCodec<ByteBuf, OpenQuestBoardPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenQuestBoardPacket::boardPos,
            ENTRY_STREAM_CODEC.apply(ByteBufCodecs.list()), OpenQuestBoardPacket::quests,
            OpenQuestBoardPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record BoardQuestEntry(
            String id,
            String title,
            String rankLetter,
            String client,
            String description,
            String objective,
            int targetCount,
            int rewardEmeralds,
            int penaltyEmeralds,
            int timeLimitSeconds
    ) {}
}
