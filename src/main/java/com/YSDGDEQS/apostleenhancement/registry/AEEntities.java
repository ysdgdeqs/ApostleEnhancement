//牢使徒的实体注册

package com.YSDGDEQS.apostleenhancement.registry;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import com.YSDGDEQS.apostleenhancement.entity.AECorruptedBeam;
import com.YSDGDEQS.apostleenhancement.entity.AEFireTornado;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class AEEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ApostleEnhancement.MOD_ID);

    public static final RegistryObject<EntityType<AEApostle>> APOSTLE =
            ENTITY_TYPES.register("apostle",
                    () -> EntityType.Builder.of(AEApostle::new, MobCategory.MONSTER)
                            .sized(0.7F, 2.2F)
                            .clientTrackingRange(10)
                            .build(ApostleEnhancement.id("apostle").toString()));

    public static final RegistryObject<EntityType<AEApostleServant>> APOSTLE_SERVANT =
            ENTITY_TYPES.register("apostle_servant",
                    () -> EntityType.Builder.of(AEApostleServant::new, MobCategory.MONSTER)
                            .sized(0.7F, 2.2F)
                            .clientTrackingRange(10)
                            .build(ApostleEnhancement.id("apostle_servant").toString()));

    public static final RegistryObject<EntityType<AEFireTornado>> FIRE_TORNADO =
            ENTITY_TYPES.register("fire_tornado",
                    () -> EntityType.Builder.of(AEFireTornado::new, MobCategory.MISC)
                            .sized(2.0F, 2.0F)
                            .clientTrackingRange(10)
                            .build(ApostleEnhancement.id("fire_tornado").toString()));

    public static final RegistryObject<EntityType<AECorruptedBeam>> CORRUPTED_BEAM =
            ENTITY_TYPES.register("corrupted_beam",
                    () -> EntityType.Builder.of(AECorruptedBeam::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .build(ApostleEnhancement.id("corrupted_beam").toString()));

    private AEEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(AEEntities::attributes);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(APOSTLE.get(), Apostle.setCustomAttributes().build());
        event.put(APOSTLE_SERVANT.get(), Apostle.setCustomAttributes().build());
    }
}