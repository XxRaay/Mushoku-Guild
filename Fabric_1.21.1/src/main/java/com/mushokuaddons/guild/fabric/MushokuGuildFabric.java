package com.mushokuaddons.guild.fabric;

import com.mushokuaddons.guild.MushokuGuildCommon;
import net.fabricmc.api.ModInitializer;

public class MushokuGuildFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        MushokuGuildCommon.init();
    }
}
