package com.kosmoduck.kosmoera.registry;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.entity.DragonActor;
import com.kosmoduck.kosmoera.entity.HeroEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, KosmoEra.MOD_ID);

    public static final RegistryObject<EntityType<HeroEntity>> HERO = ENTITY_TYPES.register("hero",
            () -> EntityType.Builder.of(HeroEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("hero"));

    public static final RegistryObject<EntityType<DragonActor>> DRAGON = ENTITY_TYPES.register("dragon_actor",
            () -> EntityType.Builder.of(DragonActor::new, MobCategory.MISC)
                    .sized(3.0F, 2.0F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("dragon_actor"));

    private ModEntities() {}

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(HERO.get(), HeroEntity.createAttributes().build());
        event.put(DRAGON.get(), HeroEntity.createAttributes().build());
    }
}
