package com.mushokuaddons.guild.block;

import com.mojang.serialization.MapCodec;
import com.mushokuaddons.guild.init.ModBlockEntities;
import com.mushokuaddons.guild.network.OpenQuestBoardPacket;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;

public class QuestBoardBlock extends BaseEntityBlock {
    public static final MapCodec<QuestBoardBlock> CODEC = simpleCodec(QuestBoardBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    // A nice slim board shape
    protected static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 13, 16, 16, 16);
    protected static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 0, 16, 16, 3);
    protected static final VoxelShape SHAPE_WEST = Block.box(13, 0, 0, 16, 16, 16);
    protected static final VoxelShape SHAPE_EAST = Block.box(0, 0, 0, 3, 16, 16);

    public QuestBoardBlock(Properties properties) {
        super(properties
                .strength(-1.0f, 3600000.0f) // Indestructible in survival, breakable only in creative!
                .sound(SoundType.WOOD)
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuestBoardBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return level.isClientSide() ? null : createTickerHelper(blockEntityType, ModBlockEntities.QUEST_BOARD.get(), QuestBoardBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(ModItems.QUEST_NOTICE.get())) {
            String questId = QuestNoticeItem.getQuestId(stack);
            if (questId != null) {
                if (!level.isClientSide()) {
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof QuestBoardBlockEntity boardBe) {
                        boardBe.addQuest(questId);
                        stack.shrink(1);
                        level.playSound(null, pos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0f, 1.0f);
                        GuildQuest quest = QuestPool.getById(questId);
                        String qTitle = quest != null ? quest.title() : questId;
                        player.sendSystemMessage(Component.translatable("message.mushokuguild.notice_returned", qTitle).withStyle(ChatFormatting.YELLOW));
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof QuestBoardBlockEntity boardBe) {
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

                OpenQuestBoardPacket packet = new OpenQuestBoardPacket(pos, entries);
                NetworkManager.sendToPlayer(serverPlayer, packet);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
