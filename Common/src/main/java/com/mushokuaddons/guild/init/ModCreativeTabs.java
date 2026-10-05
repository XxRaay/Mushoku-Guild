package com.mushokuaddons.guild.init;

import com.mushokuaddons.guild.MushokuGuildCommon;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(MushokuGuildCommon.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> GUILD_TAB = TABS.register("mushoku_guild", () ->
            CreativeTabRegistry.create(
                    Component.literal("Mushoku Guild"),
                    () -> new ItemStack(ModItems.ADVENTURER_CARD.get())
            ));

    public static void register() {
        TABS.register();
    }
}
