//牢使徒的光环

package com.YSDGDEQS.apostleenhancement.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

public final class ApostleAura {

    private static final int EMIT_INTERVAL = 4;
    private static final double RADIUS = 1.8D;

    private ApostleAura() {
    }

    public static void tick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel server)) {
            return;
        }
        if (apostle.isTransitioning()) {
            return;
        }
        if (apostle.tickCount % EMIT_INTERVAL != 0) {
            return;
        }

        AEApostlePhase phase = apostle.getPhase();
        emitRing(server, apostle, phase);
        emitSignature(server, apostle, phase);
    }

    private static void emitRing(ServerLevel server, AEApostle apostle, AEApostlePhase phase) {
        int rgb = colorOf(phase);
        DustParticleOptions dust = new DustParticleOptions(
                new Vector3f(((rgb >> 16) & 0xFF) / 255.0F,
                        ((rgb >> 8) & 0xFF) / 255.0F,
                        (rgb & 0xFF) / 255.0F),
                1.1F);

        double angle = apostle.tickCount * 0.22D;
        for (int i = 0; i < 3; i++) {
            double a = angle + i * (Math.PI * 2.0D / 3.0D);
            double x = apostle.getX() + Math.cos(a) * RADIUS;
            double z = apostle.getZ() + Math.sin(a) * RADIUS;
            double y = apostle.getY() + 0.6D + Math.sin(a * 2.0D) * 0.35D;
            server.sendParticles(dust, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void emitSignature(ServerLevel server, AEApostle apostle, AEApostlePhase phase) {
        double x = apostle.getX();
        double y = apostle.getY() + apostle.getBbHeight() * 0.55D;
        double z = apostle.getZ();

        switch (phase) {
            case PYRE -> server.sendParticles(ParticleTypes.FLAME, x, y, z, 3, 0.8D, 0.7D, 0.8D, 0.01D);
            case WINTER -> server.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 4, 1.0D, 0.9D, 1.0D, 0.01D);
            case DARK, ABHORRENT -> server.sendParticles(ParticleTypes.SMOKE, x, y, z, 4, 0.9D, 0.8D, 0.9D, 0.01D);
            case GLORIOUS -> server.sendParticles(ParticleTypes.END_ROD, x, y, z, 2, 0.9D, 1.0D, 0.9D, 0.02D);
            case REBORN -> server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 3, 0.9D, 0.9D, 0.9D, 0.02D);
            case BLACK_ANGEL -> server.sendParticles(ParticleTypes.ASH, x, y, z, 2, 0.9D, 1.0D, 0.9D, 0.01D);
            default -> {
            }
        }
    }

    private static int colorOf(AEApostlePhase phase) {
        return switch (phase) {
            case FAMINE -> 0x8B7355;
            case BLACK_ANGEL -> 0x2E2E3A;
            case SCORPION -> 0x6B8E23;
            case TERRIBLE -> 0x7B2D26;
            case DARK -> 0x1A1A2E;
            case PYRE -> 0xFF5A1F;
            case GLORIOUS -> 0xFFD700;
            case WITCH_KING -> 0x5B2C6F;
            case ABHORRENT -> 0x8C1C13;
            case WINTER -> 0x8FD8FF;
            case ATROCIOUS -> 0x6A0000;
            case REBORN -> 0xFFFFFF;
        };
    }
}