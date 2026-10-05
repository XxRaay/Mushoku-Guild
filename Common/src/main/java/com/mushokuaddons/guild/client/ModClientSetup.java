package com.mushokuaddons.guild.client;

import com.mushokuaddons.guild.client.hud.QuestTrackerHud;
import com.mushokuaddons.guild.client.render.GuildReceptionistRenderer;
import com.mushokuaddons.guild.init.ModEntities;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModClientSetup {
    public static void register() {
        // Register HUD rendering on left of screen
        ClientGuiEvent.RENDER_HUD.register((graphics, tickDelta) -> {
            QuestTrackerHud.render(graphics);
        });

        // Client tick for timer countdowns
        ClientTickEvent.CLIENT_POST.register(mc -> {
            QuestTrackerHud.clientTick();
        });

        // Register Entity Renderer
        EntityRendererRegistry.register(ModEntities.GUILD_RECEPTIONIST, GuildReceptionistRenderer::new);
    }
}
