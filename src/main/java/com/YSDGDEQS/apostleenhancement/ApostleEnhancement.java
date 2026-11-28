//mod主类

package com.YSDGDEQS.apostleenhancement;

import com.YSDGDEQS.apostleenhancement.config.AECommonConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.phase.*;
import com.YSDGDEQS.apostleenhancement.network.AENetwork;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(ApostleEnhancement.MOD_ID)
public final class ApostleEnhancement {
    public static final String MOD_ID = "apostleenhancement";

    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String RITUAL_BAR_NAME = "§kShiTu §kShiTuTouXian";

    public ApostleEnhancement(final FMLJavaModLoadingContext context) {
        final IEventBus modBus = context.getModEventBus();
        context.registerConfig(ModConfig.Type.COMMON, AECommonConfig.SPEC);
        AENetwork.register();
        AEEntities.register(modBus);
        modBus.addListener(this::commonSetup);
        LOGGER.info("[{}] mod constructed", MOD_ID);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        PhaseAbilities.register(AEApostlePhase.SCORPION, new PhaseScorpion());
        PhaseAbilities.register(AEApostlePhase.TERRIBLE, new PhaseTerrible());
        PhaseAbilities.register(AEApostlePhase.DARK, new PhaseDark());
        PhaseAbilities.register(AEApostlePhase.PYRE, new PhasePyre());
        PhaseAbilities.register(AEApostlePhase.GLORIOUS, new PhaseGlorious());
        PhaseAbilities.register(AEApostlePhase.WITCH_KING, new PhaseWitchKing());
        PhaseAbilities.register(AEApostlePhase.ABHORRENT, new PhaseAbhorrent());
        PhaseAbilities.register(AEApostlePhase.ATROCIOUS, new PhaseAtrocious());
        PhaseAbilities.register(AEApostlePhase.REBORN, new PhaseReborn());
        PhaseAbilities.register(AEApostlePhase.WINTER, new PhaseWinter());
        LOGGER.info("[{}] common setup done", MOD_ID);
    }

    public static ResourceLocation id(final String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}