//冷酷寒冬客户端效果

package com.YSDGDEQS.apostleenhancement.client;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID, value = Dist.CLIENT)
public final class WinterClient {

    private static final double RANGE = 64.0D;
    private static final double SNOW_SPREAD = 24.0D;
    private static final int SNOW_PER_TICK = 60;
    private static final double SNOW_SPEED = -0.08D;
    private static final int FROST_TICKS = 140;
    private static boolean frostApplied;

    private WinterClient() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }

        if (!hasWinterApostleNearby(minecraft)) {
            releaseFrost(minecraft);
            return;
        }

        spawnSnow(minecraft);
        if (minecraft.player.isCreative() || minecraft.player.isSpectator()) {
            releaseFrost(minecraft);
            return;
        }
        applyFrost(minecraft);
    }

    private static void applyFrost(Minecraft minecraft) {
        if (minecraft.player == null) {
            return;
        }
        frostApplied = true;
        if (minecraft.player.getTicksFrozen() < FROST_TICKS) {
            minecraft.player.setTicksFrozen(FROST_TICKS);
        }
    }

    private static void releaseFrost(Minecraft minecraft) {
        if (!frostApplied) {
            return;
        }
        frostApplied = false;
        if (minecraft.player != null && minecraft.player.getTicksFrozen() <= FROST_TICKS) {
            minecraft.player.setTicksFrozen(0);
        }
    }

    private static boolean hasWinterApostleNearby(Minecraft minecraft) {
        List<AEApostle> apostles = null;
        if (minecraft.level != null) {
            if (minecraft.player != null) {
                apostles = minecraft.level.getEntitiesOfClass(AEApostle.class,
                        minecraft.player.getBoundingBox().inflate(RANGE),
                        apostle -> apostle.isAlive() && apostle.getPhase() == AEApostlePhase.WINTER);
            }
        }
        if (apostles != null) {
            return !apostles.isEmpty();
        }
        return false;
    }

    private static void spawnSnow(Minecraft minecraft) {
        int count = snowCount(minecraft.options.particles().get());
        double px = 0;
        if (minecraft.player != null) {
            px = minecraft.player.getX();
        }
        double py = 0;
        if (minecraft.player != null) {
            py = minecraft.player.getY();
        }
        double pz = 0;
        if (minecraft.player != null) {
            pz = minecraft.player.getZ();
        }

        for (int i = 0; i < count; i++) {
            double x = 0;
            if (minecraft.level != null) {
                x = px + (minecraft.level.random.nextDouble() * 2.0D - 1.0D) * SNOW_SPREAD;
            }
            double y = 0;
            if (minecraft.level != null) {
                y = py + 6.0D + minecraft.level.random.nextDouble() * 8.0D;
            }
            double z = 0;
            if (minecraft.level != null) {
                z = pz + (minecraft.level.random.nextDouble() * 2.0D - 1.0D) * SNOW_SPREAD;
            }

            if (minecraft.level != null) {
                minecraft.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z,
                        0.0D, SNOW_SPEED, 0.0D);
            }
        }
    }

    private static int snowCount(ParticleStatus status) {
        return switch (status) {
            case ALL -> SNOW_PER_TICK;
            case DECREASED -> SNOW_PER_TICK / 2;
            case MINIMAL -> SNOW_PER_TICK / 6;
        };
    }
}