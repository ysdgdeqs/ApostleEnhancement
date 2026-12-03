//牢使徒的渲染

package com.YSDGDEQS.apostleenhancement.client;

import com.Polarice3.Goety.client.render.ApostleRenderer;
import com.Polarice3.Goety.client.render.CorruptedBeamRenderer;
import com.Polarice3.Goety.client.render.FireTornadoRenderer;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import com.YSDGDEQS.apostleenhancement.entity.AECorruptedBeam;
import com.YSDGDEQS.apostleenhancement.entity.AEFireTornado;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AEApostleRenderers {

    private AEApostleRenderers() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AEEntities.APOSTLE.get(), AEApostleRenderers::createApostle);
        event.registerEntityRenderer(AEEntities.APOSTLE_SERVANT.get(), AEApostleRenderers::createServant);
        event.registerEntityRenderer(AEEntities.FIRE_TORNADO.get(), AEApostleRenderers::createTornado);
        event.registerEntityRenderer(AEEntities.CORRUPTED_BEAM.get(), AEApostleRenderers::createCorruptedBeam);
    }

    @SuppressWarnings("unchecked")
    private static EntityRenderer<AEApostle> createApostle(EntityRendererProvider.Context context) {
        return (EntityRenderer<AEApostle>) (EntityRenderer<?>) new ApostleRenderer(context);
    }

    @SuppressWarnings("unchecked")
    private static EntityRenderer<AEApostleServant> createServant(EntityRendererProvider.Context context) {
        return (EntityRenderer<AEApostleServant>) (EntityRenderer<?>) new ApostleRenderer(context);
    }

    @SuppressWarnings("unchecked")
    private static EntityRenderer<AEFireTornado> createTornado(EntityRendererProvider.Context context) {
        return (EntityRenderer<AEFireTornado>) (EntityRenderer<?>) new FireTornadoRenderer(context);
    }

    @SuppressWarnings("unchecked")
    private static EntityRenderer<AECorruptedBeam> createCorruptedBeam(EntityRendererProvider.Context context) {
        return (EntityRenderer<AECorruptedBeam>) (EntityRenderer<?>) new CorruptedBeamRenderer<>(context);
    }
}