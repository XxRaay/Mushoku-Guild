package com.mushokuaddons.guild.init;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.block.QuestBoardBlockEntity;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(MushokuGuildCommon.MOD_ID, Registries.BLOCK_ENTITY_TYPE);

    public static final RegistrySupplier<BlockEntityType<QuestBoardBlockEntity>> QUEST_BOARD = BLOCK_ENTITIES.register("quest_board", () ->
            BlockEntityType.Builder.of(QuestBoardBlockEntity::new, ModBlocks.QUEST_BOARD.get()).build(null));

    public static void register() {
        BLOCK_ENTITIES.register();
    }
}
