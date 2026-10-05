package com.mushokuaddons.guild.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record OpenCardPacket(
        String playerName,
        String rankLetter,
        String rankTitle,
        String effectiveRankLetter,
        String partyName,
        List<String> partyMembers,
        int totalCompleted,
        int totalFailed,
        int completedF,
        int completedE,
        int completedD,
        int completedC,
        int completedB,
        int completedA,
        int completedS,
        int completedSS,
        String manaSignature,
        int penaltyDebt
) implements CustomPacketPayload {
    public static final Type<OpenCardPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mushokuguild", "open_card"));

    public static final StreamCodec<ByteBuf, OpenCardPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.playerName);
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.rankLetter);
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.rankTitle);
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.effectiveRankLetter);
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.partyName);
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, packet.partyMembers);
                ByteBufCodecs.INT.encode(buf, packet.totalCompleted);
                ByteBufCodecs.INT.encode(buf, packet.totalFailed);
                ByteBufCodecs.INT.encode(buf, packet.completedF);
                ByteBufCodecs.INT.encode(buf, packet.completedE);
                ByteBufCodecs.INT.encode(buf, packet.completedD);
                ByteBufCodecs.INT.encode(buf, packet.completedC);
                ByteBufCodecs.INT.encode(buf, packet.completedB);
                ByteBufCodecs.INT.encode(buf, packet.completedA);
                ByteBufCodecs.INT.encode(buf, packet.completedS);
                ByteBufCodecs.INT.encode(buf, packet.completedSS);
                ByteBufCodecs.STRING_UTF8.encode(buf, packet.manaSignature);
                ByteBufCodecs.INT.encode(buf, packet.penaltyDebt);
            },
            buf -> new OpenCardPacket(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.INT.decode(buf)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
