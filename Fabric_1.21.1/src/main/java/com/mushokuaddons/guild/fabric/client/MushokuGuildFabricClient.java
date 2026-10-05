package com.mushokuaddons.guild.fabric.client;

import com.mushokuaddons.guild.client.ModClientSetup;
import net.fabricmc.api.ClientModInitializer;

public class MushokuGuildFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModClientSetup.register();
    }
}
