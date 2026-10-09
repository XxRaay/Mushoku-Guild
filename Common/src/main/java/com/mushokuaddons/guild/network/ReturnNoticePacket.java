package com.mushokuaddons.guild.network;

import com.mushokuaddons.guild.block.QuestBoardBlockEntity;
import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import dev.architectury.networking.NetworkManager;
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

import java.util.ArrayList;
import java.util.List;

public record ReturnNoticePacket(BlockPos boardPos, String questId) implements CustomPacketPayload {
    public static final Type<ReturnNoticePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mushokuguild", "return_notice"));

    public static final StreamCodec<ByteBuf, ReturnNoticePacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ReturnNoticePacket::boardPos,
            ByteBufCodecs.STRING_UTF8, ReturnNoticePacket::questId,
            ReturnNoticePacket::new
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
            ItemStack targetStack = null;
            String resolvedQuestId = questId;

            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(ModItems.QUEST_NOTICE.get())) {
                    String qId = QuestNoticeItem.getQuestId(stack);
                    if (qId != null && (resolvedQuestId.isEmpty() || resolvedQuestId.equals(qId))) {
                        targetStack = stack;
                        resolvedQuestId = qId;
                        break;
                    }
                }
            }

            if (targetStack != null && resolvedQuestId != null && !resolvedQuestId.isEmpty()) {
                targetStack.shrink(1);
                boardBe.addQuest(resolvedQuestId);

                GuildQuest quest = QuestPool.getById(resolvedQuestId);
                Component title = quest != null ? quest.getTitleComponent() : Component.literal(resolvedQuestId);
                player.sendSystemMessage(Component.translatable("message.mushokuguild.notice_returned", title).withStyle(net.minecraft.ChatFormatting.YELLOW));
                player.playNotifySound(SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.0f, 1.0f);

                // Live-update board screen
                List<String> questIds = boardBe.getAvailableQuestIds();
                List<OpenQuestBoardPacket.BoardQuestEntry> entries = new ArrayList<>();
                for (String id : questIds) {
                    GuildQuest q = QuestPool.getById(id);
                    if (q != null) {
                        entries.add(new OpenQuestBoardPacket.BoardQuestEntry(
                                q.id(),
                                q.title(),
                                q.rank().getLetter(),
                                q.client(),
                                q.description(),
                                q.getFormattedObjective(),
                                q.targetCount(),
                                q.rewardEmeralds(),
                                q.penaltyEmeralds(),
                                q.timeLimitSeconds()
                        ));
                    }
                }
                NetworkManager.sendToPlayer(player, new OpenQuestBoardPacket(boardPos, entries));
            }
        }
    }
}
