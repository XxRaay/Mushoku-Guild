package com.mushokuaddons.guild.init;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.entity.GuildReceptionistEntity;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(MushokuGuildCommon.MOD_ID, Registries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<GuildReceptionistEntity>> GUILD_RECEPTIONIST = ENTITIES.register("guild_receptionist", () ->
            EntityType.Builder.of(GuildReceptionistEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("guild_receptionist"));

    public static void register() {
        ENTITIES.register();
    }
}
