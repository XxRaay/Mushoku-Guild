package com.mushokuaddons.guild.init;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.item.AdventurerCardItem;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MushokuGuildCommon.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<AdventurerCardItem> ADVENTURER_CARD = ITEMS.register("adventurer_card", () ->
            new AdventurerCardItem(new Item.Properties()));

    public static final RegistrySupplier<QuestNoticeItem> QUEST_NOTICE = ITEMS.register("quest_notice", () ->
            new QuestNoticeItem(new Item.Properties()));

    public static final RegistrySupplier<BlockItem> QUEST_BOARD = ITEMS.register("quest_board", () ->
            new BlockItem(ModBlocks.QUEST_BOARD.get(), new Item.Properties()));

    public static void register() {
        ITEMS.register();
    }
}
