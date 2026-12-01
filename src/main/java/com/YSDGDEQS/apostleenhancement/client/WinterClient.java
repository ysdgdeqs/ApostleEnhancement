//冷酷寒冬客户端效果

package com.YSDGDEQS.apostleenhancement.client;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID, value = Dist.CLIENT)
public final class WinterClient {

    private static final double RANGE = 64.0D;
    private static final double SNOW_NEAR_RADIUS = 7.0D;
    private static final double SNOW_FAR_RADIUS = 20.0D;
    private static final int SNOW_NEAR_PER_TICK = 90;
    private static final int SNOW_FAR_PER_TICK = 150;
    private static final double SNOW_SPEED = -0.05D;
    private static final double SNOW_DRIFT = 0.02D;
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
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        List<AEApostle> apostles = minecraft.level.getEntitiesOfClass(AEApostle.class,
                minecraft.player.getBoundingBox().inflate(RANGE),
                apostle -> apostle.isAlive() && apostle.getPhase() == AEApostlePhase.WINTER);
        return !apostles.isEmpty();
    }

    private static void spawnSnow(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        RandomSource random = minecraft.level.random;

        double px = minecraft.player.getX();
        double py = minecraft.player.getY();
        double pz = minecraft.player.getZ();

        int near = scaled(SNOW_NEAR_PER_TICK, status);
        for (int i = 0; i < near; i++) {
            spawnFlake(minecraft, random, px, py, pz, SNOW_NEAR_RADIUS, true);
        }

        int far = scaled(SNOW_FAR_PER_TICK, status);
        for (int i = 0; i < far; i++) {
            spawnFlake(minecraft, random, px, py, pz, SNOW_FAR_RADIUS, false);
        }
    }

    private static void spawnFlake(Minecraft minecraft, RandomSource random, double px, double py, double pz,
                                   double radius, boolean near) {
        if (minecraft.level == null) {
            return;
        }

        double angle = random.nextDouble() * Math.PI * 2.0D;
        double dist = radius * Math.sqrt(random.nextDouble());

        double x = px + Math.cos(angle) * dist;
        double z = pz + Math.sin(angle) * dist;
        double y = near
                ? py + 1.0D + random.nextDouble() * 5.0D
                : py + 4.0D + random.nextDouble() * 10.0D;

        double dx = (random.nextDouble() - 0.5D) * SNOW_DRIFT;
        double dz = (random.nextDouble() - 0.5D) * SNOW_DRIFT;
        double dy = SNOW_SPEED * (0.7D + random.nextDouble() * 0.6D);

        minecraft.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, dx, dy, dz);
    }

    private static int scaled(int base, ParticleStatus status) {
        return switch (status) {
            case ALL -> base;
            case DECREASED -> base / 2;
            case MINIMAL -> Math.max(1, base / 6);
        };
    }
}