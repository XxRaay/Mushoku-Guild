package com.mushokuaddons.guild.neoforge;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.client.ModClientSetup;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(MushokuGuildCommon.MOD_ID)
public class MushokuGuildNeoForge {
    public MushokuGuildNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        MushokuGuildCommon.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModClientSetup.register();
        }
    }
}
