package dev.lifesociety.world;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("lifesociety", "resident"));

    public static final EntityType<Resident> RESIDENT = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
            EntityType.Builder.<Resident>of(Resident::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).build(KEY));

    public static void init() {
        FabricDefaultAttributeRegistry.register(RESIDENT, Resident.attributes());
    }
}
