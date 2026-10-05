package com.mushokuaddons.guild;

import com.mushokuaddons.guild.entity.GuildReceptionistEntity;
import com.mushokuaddons.guild.event.GuildGameEvents;
import com.mushokuaddons.guild.init.ModBlockEntities;
import com.mushokuaddons.guild.init.ModBlocks;
import com.mushokuaddons.guild.init.ModCreativeTabs;
import com.mushokuaddons.guild.init.ModEntities;
import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.network.GuildNetworking;
import com.mushokuaddons.guild.worldgen.GuildStructureInjector;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MushokuGuildCommon {
    public static final String MOD_ID = "mushokuguild";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void init() {
        LOGGER.info("Initializing Mushoku Guild Common...");

        ModBlocks.register();
        ModBlockEntities.register();
        ModItems.register();
        ModEntities.register();
        ModCreativeTabs.register();

        EntityAttributeRegistry.register(ModEntities.GUILD_RECEPTIONIST, GuildReceptionistEntity::createAttributes);

        GuildNetworking.register();
        GuildGameEvents.register();
        GuildStructureInjector.register();
        com.mushokuaddons.guild.command.GuildAdminCommands.register();
        com.mushokuaddons.guild.command.PartyCommands.register();

        LOGGER.info("Mushoku Guild Common initialized.");
    }
}
