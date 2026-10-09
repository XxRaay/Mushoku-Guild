package com.mushokuaddons.guild.worldgen;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class GuildHallPoolElement extends SinglePoolElement {
    private final ThreadLocal<BlockPos> currentCandidatePos = new ThreadLocal<>();

    public GuildHallPoolElement(ResourceLocation templateId) {
        super(Either.left(templateId), net.minecraft.core.Holder.direct(new StructureProcessorList(List.of())), StructureTemplatePool.Projection.RIGID, Optional.empty());
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> getShuffledJigsawBlocks(
            StructureTemplateManager structureTemplateManager, BlockPos blockPos, Rotation rotation, RandomSource randomSource) {
        // Enforce strict limit: at most 1 guild hall per village (within 200 blocks)
        if (GuildStructureTracker.isGuildNearby(blockPos, GuildStructureTracker.VILLAGE_GUILD_RADIUS)) {
            return Collections.emptyList();
        }
        currentCandidatePos.set(blockPos.immutable());
        return super.getShuffledJigsawBlocks(structureTemplateManager, blockPos, rotation, randomSource);
    }

    @Override
    public int getGroundLevelDelta() {
        // Called by JigsawPlacement.Placer right when this piece passes collision and is accepted into the village
        BlockPos candidate = currentCandidatePos.get();
        if (candidate != null) {
            GuildStructureTracker.recordGuild(candidate);
        }
        return super.getGroundLevelDelta();
    }

    @Override
    public StructurePoolElementType<?> getType() {
        // Return vanilla SINGLE type for seamless piece serialization
        return StructurePoolElementType.SINGLE;
    }
}
