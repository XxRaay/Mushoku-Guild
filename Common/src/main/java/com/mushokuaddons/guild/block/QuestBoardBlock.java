package com.mushokuaddons.guild.block;

import com.mojang.serialization.MapCodec;
import com.mushokuaddons.guild.init.ModBlockEntities;
import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import com.mushokuaddons.guild.network.OpenQuestBoardPacket;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class QuestBoardBlock extends BaseEntityBlock {
    public static final MapCodec<QuestBoardBlock> CODEC = simpleCodec(QuestBoardBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    // Slim 2x1 bulletin board collision shapes
    protected static final VoxelShape SHAPE_LOWER_NS = Block.box(3, 0, 7, 13, 16, 10);
    protected static final VoxelShape SHAPE_UPPER_NS = Block.box(1, 0, 7, 15, 12, 10);
    protected static final VoxelShape SHAPE_LOWER_EW = Block.box(7, 0, 3, 10, 16, 13);
    protected static final VoxelShape SHAPE_UPPER_EW = Block.box(7, 0, 1, 10, 12, 15);

    public QuestBoardBlock(Properties properties) {
        super(properties
                .strength(-1.0f, 3600000.0f) // Indestructible in survival, breakable in creative
                .sound(SoundType.WOOD)
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context)) {
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            DoubleBlockHalf half = state.getValue(HALF);
            BlockPos otherPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            if (otherState.is(this) && otherState.getValue(HALF) != half) {
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, otherPos, Block.getId(otherState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && half == DoubleBlockHalf.LOWER == (direction == Direction.UP)) {
            if (!neighborState.is(this) || neighborState.getValue(HALF) == half) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        if (half == DoubleBlockHalf.LOWER && direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        DoubleBlockHalf half = state.getValue(HALF);
        Direction facing = state.getValue(FACING);
        boolean isNS = facing == Direction.NORTH || facing == Direction.SOUTH;
        if (half == DoubleBlockHalf.LOWER) {
            return isNS ? SHAPE_LOWER_NS : SHAPE_LOWER_EW;
        } else {
            return isNS ? SHAPE_UPPER_NS : SHAPE_UPPER_EW;
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new QuestBoardBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return (level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER) ? null :
                createTickerHelper(blockEntityType, ModBlockEntities.QUEST_BOARD.get(), QuestBoardBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(ModItems.QUEST_NOTICE.get())) {
            String questId = QuestNoticeItem.getQuestId(stack);
            if (questId != null) {
                if (!level.isClientSide()) {
                    BlockPos targetPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
                    BlockEntity be = level.getBlockEntity(targetPos);
                    if (be instanceof QuestBoardBlockEntity boardBe) {
                        boardBe.addQuest(questId);
                        stack.shrink(1);
                        level.playSound(null, targetPos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0f, 1.0f);
                        GuildQuest quest = QuestPool.getById(questId);
                        Component qTitle = quest != null ? quest.getTitleComponent() : Component.literal(questId);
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
            BlockPos targetPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            BlockEntity be = level.getBlockEntity(targetPos);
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

                OpenQuestBoardPacket packet = new OpenQuestBoardPacket(targetPos, entries);
                NetworkManager.sendToPlayer(serverPlayer, packet);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
