package com.mushokuaddons.guild.init;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.block.QuestBoardBlock;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(MushokuGuildCommon.MOD_ID, Registries.BLOCK);

    public static final RegistrySupplier<QuestBoardBlock> QUEST_BOARD = BLOCKS.register("quest_board", () ->
            new QuestBoardBlock(BlockBehaviour.Properties.of()));

    public static void register() {
        BLOCKS.register();
    }
}
