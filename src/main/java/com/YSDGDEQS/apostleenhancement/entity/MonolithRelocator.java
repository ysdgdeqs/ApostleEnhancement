//致敬传奇沙包黑曜石柱

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.common.entities.hostile.servants.ObsidianMonolith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class MonolithRelocator {
    private static final int MIN_DELAY = 40;
    private static final int MAX_DELAY = 100;
    private static final double SEARCH_RADIUS = 64.0D;
    private static final double MAX_TARGET_DISTANCE = 48.0D;
    private static final double LINE_POSITION = 0.4D;

    private static int timer = -1;

    private MonolithRelocator() {
    }

    public static void tick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        if (timer < 0) {
            timer = MIN_DELAY + apostle.getRandom().nextInt(MAX_DELAY - MIN_DELAY + 1);
        }
        if (--timer > 0) {
            return;
        }
        timer = MIN_DELAY + apostle.getRandom().nextInt(MAX_DELAY - MIN_DELAY + 1);

        if (apostle.obsidianInvul <= 0) {
            return;
        }
        LivingEntity target = apostle.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (apostle.distanceToSqr(target) > MAX_TARGET_DISTANCE * MAX_TARGET_DISTANCE) {
            return;
        }

        List<ObsidianMonolith> monoliths = level.getEntitiesOfClass(ObsidianMonolith.class,
                apostle.getBoundingBox().inflate(SEARCH_RADIUS),
                monolith -> monolith.isAlive() && monolith.getTrueOwner() == apostle);
        if (monoliths.isEmpty()) {
            return;
        }

        Vec3 between = apostle.position().lerp(target.position(), LINE_POSITION);
        BlockPos spot = findSpot(level, between);
        if (spot == null) {
            return;
        }

        ObsidianMonolith monolith = monoliths.get(apostle.getRandom().nextInt(monoliths.size()));
        Vec3 from = monolith.position();

        monolith.setDeltaMovement(Vec3.ZERO);
        monolith.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);

        level.sendParticles(ParticleTypes.PORTAL,
                from.x, from.y + 1.0D, from.z, 24, 0.4D, 1.0D, 0.4D, 0.05D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() + 0.5D, 24, 0.4D, 1.0D, 0.4D, 0.02D);
        level.playSound(null, spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.8F);
    }

    private static BlockPos findSpot(ServerLevel level, Vec3 around) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos feet = BlockPos.containing(around.x, around.y + dy, around.z);
            BlockPos below = feet.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()) {
                return feet;
            }
        }
        return null;
    }

    public static void reset() {
        timer = -1;
    }
}