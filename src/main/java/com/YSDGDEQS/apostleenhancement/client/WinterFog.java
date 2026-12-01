//冷酷寒冬阶段背景色

package com.YSDGDEQS.apostleenhancement.client;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID, value = Dist.CLIENT)
public final class WinterFog {

    private static final double RANGE = 64.0D;
    private static final float BLEND_STEP = 0.02F;
    private static final float SNOW_R = 0.78F;
    private static final float SNOW_G = 0.86F;
    private static final float SNOW_B = 0.98F;

    private static float strength;

    private WinterFog() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean active = minecraft.level != null && minecraft.player != null && hasWinter(minecraft);
        strength = active
                ? Math.min(1.0F, strength + BLEND_STEP)
                : Math.max(0.0F, strength - BLEND_STEP);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (strength <= 0.001F) {
            return;
        }
        event.setRed(Mth.lerp(strength, event.getRed(), SNOW_R));
        event.setGreen(Mth.lerp(strength, event.getGreen(), SNOW_G));
        event.setBlue(Mth.lerp(strength, event.getBlue(), SNOW_B));
    }

    private static boolean hasWinter(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        List<AEApostle> apostles = minecraft.level.getEntitiesOfClass(AEApostle.class,
                minecraft.player.getBoundingBox().inflate(RANGE),
                apostle -> apostle.isAlive() && apostle.getPhase() == AEApostlePhase.WINTER);
        return !apostles.isEmpty();
    }
}