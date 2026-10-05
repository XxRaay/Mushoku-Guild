package com.mushokuaddons.guild.network;

import com.mushokuaddons.guild.block.QuestBoardBlockEntity;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public record TearNoticePacket(BlockPos boardPos, String questId) implements CustomPacketPayload {
    public static final Type<TearNoticePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mushokuguild", "tear_notice"));

    public static final StreamCodec<ByteBuf, TearNoticePacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TearNoticePacket::boardPos,
            ByteBufCodecs.STRING_UTF8, TearNoticePacket::questId,
            TearNoticePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(ServerPlayer player) {
        if (player.distanceToSqr(boardPos.getX() + 0.5, boardPos.getY() + 0.5, boardPos.getZ() + 0.5) > 64.0) {
            return;
        }

        BlockEntity be = player.level().getBlockEntity(boardPos);
        if (be instanceof QuestBoardBlockEntity boardBe) {
            if (boardBe.getAvailableQuestIds().contains(questId)) {
                boardBe.removeQuest(questId);
                GuildQuest quest = QuestPool.getById(questId);
                if (quest != null) {
                    ItemStack noticeStack = QuestNoticeItem.createForQuest(quest);
                    if (!player.getInventory().add(noticeStack)) {
                        player.drop(noticeStack, false);
                    }
                    player.sendSystemMessage(Component.literal("§eВы сорвали объявление с доски: §6[" + quest.rank().getLetter() + "] " + quest.title() + "§e! Отнесите его регистратору гильдии для официальной регистрации."));
                    player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            }
        }
    }
}
