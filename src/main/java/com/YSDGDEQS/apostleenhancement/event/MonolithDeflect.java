//黑曜石柱反弹投射物

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.Polarice3.Goety.utils.MobUtil;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class MonolithDeflect {
    private static final String TAG_DEFLECTED = "apostleenhancement:deflected";
    private static final double HIT_INFLATE = 0.5D;
    private static final double SEARCH_INFLATE = 4.0D;
    private static final double NUDGE = 0.4D;
    private static final int CACHE_INTERVAL = 20;
    private static final double TARGET_RANGE = 20.0D;
    private static final double SPEED_MULTIPLIER = 1.8D;
    private static final double MIN_SPEED = 1.8D;
    private static final double MAX_SPEED = 4.0D;
    private static final double ARROW_GRAVITY = 0.05D;
    private static final double FALLBACK_LIFT = 0.35D;
    private static final Map<ServerLevel, List<AbstractObsidianMonolith>> CACHE = new WeakHashMap<>();

    private MonolithDeflect() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }

        if (level.getGameTime() % CACHE_INTERVAL == 0L) {
            refresh(level);
        }
        List<AbstractObsidianMonolith> monoliths = CACHE.get(level);
        if (monoliths == null || monoliths.isEmpty()) {
            return;
        }

        for (AbstractObsidianMonolith monolith : monoliths) {
            if (monolith.isRemoved() || !monolith.isAlive()) {
                continue;
            }
            if (!(monolith.getTrueOwner() instanceof AEApostle apostle)) {
                continue;
            }
            AABB guard = monolith.getBoundingBox().inflate(HIT_INFLATE);
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class,
                    guard.inflate(SEARCH_INFLATE))) {
                tryDeflect(level, apostle, guard, projectile);
            }
        }
    }

    private static void tryDeflect(ServerLevel level, AEApostle apostle, AABB guard, Projectile projectile) {
        if (projectile.isRemoved() || projectile instanceof ShulkerBullet) {
            return;
        }
        if (projectile.getPersistentData().getBoolean(TAG_DEFLECTED)) {
            return;
        }

        Entity owner = projectile.getOwner();
        if (owner == apostle) {
            return;
        }
        if (owner instanceof LivingEntity living && MobUtil.areAllies(apostle, living)) {
            return;
        }

        Vec3 motion = projectile.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-4D) {
            return;
        }
        if (!guard.intersects(projectile.getBoundingBox().expandTowards(motion))) {
            return;
        }

        deflect(level, apostle, projectile, owner, motion);
    }

    private static void deflect(ServerLevel level, AEApostle apostle, Projectile projectile,
                                Entity shooter, Vec3 motion) {
        projectile.getPersistentData().putBoolean(TAG_DEFLECTED, true);

        Vec3 from = projectile.position();
        LivingEntity target = pickTarget(level, apostle, projectile, shooter);
        double speed = Mth.clamp(Math.max(motion.length() * SPEED_MULTIPLIER, MIN_SPEED),
                MIN_SPEED, MAX_SPEED);

        Vec3 velocity;
        if (target != null) {
            velocity = aimVelocity(from, target.getBoundingBox().getCenter(), speed,
                    projectile instanceof AbstractArrow);
        } else {
            velocity = fallbackVelocity(motion, speed);
        }
        Vec3 dir = velocity.normalize();

        projectile.setOwner(apostle);
        projectile.setDeltaMovement(velocity);
        projectile.hasImpulse = true;
        projectile.hurtMarked = true;
        projectile.setPos(from.x + dir.x * NUDGE, from.y + dir.y * NUDGE, from.z + dir.z * NUDGE);

        if (projectile instanceof AbstractArrow arrow) {
            arrow.setOwner(apostle);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }

        level.sendParticles(ParticleTypes.END_ROD, from.x, from.y, from.z,
                8, 0.2D, 0.2D, 0.2D, 0.05D);
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 0.7F);
    }

    private static LivingEntity pickTarget(ServerLevel level, AEApostle apostle,
                                           Projectile projectile, Entity shooter) {
        AABB box = projectile.getBoundingBox().inflate(TARGET_RANGE);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;

        if (shooter instanceof LivingEntity living
                && isValidTarget(apostle, living)
                && living.distanceToSqr(projectile) <= TARGET_RANGE * TARGET_RANGE) {
            best = living;
            bestDist = living.distanceToSqr(projectile);
        }

        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box,
                living -> isValidTarget(apostle, living))) {
            if (candidate == best) {
                continue;
            }
            double dist = candidate.distanceToSqr(projectile);
            if (dist < bestDist) {
                best = candidate;
                bestDist = dist;
            }
        }
        return best;
    }

    private static boolean isValidTarget(AEApostle apostle, LivingEntity living) {
        if (living == apostle || living.isRemoved() || !living.isAlive()) {
            return false;
        }
        if (living instanceof AbstractObsidianMonolith) {
            return false;
        }
        if (living instanceof IOwned owned && owned.getTrueOwner() == apostle) {
            return false;
        }
        if (MobUtil.areAllies(apostle, living)) {
            return false;
        }
        if (living instanceof Player player && (player.isSpectator() || player.isCreative())) {
            return false;
        }
        return living.canBeHitByProjectile();
    }

    private static Vec3 aimVelocity(Vec3 from, Vec3 aim, double speed, boolean arrow) {
        double dx = aim.x - from.x;
        double dy = aim.y - from.y;
        double dz = aim.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        if (horiz < 0.5D) {
            Vec3 dir = aim.subtract(from);
            if (dir.lengthSqr() < 1.0E-6D) {
                return new Vec3(0.0D, speed, 0.0D);
            }
            return dir.normalize().scale(speed);
        }

        double time = horiz / speed;
        double lift = arrow ? 0.5D * ARROW_GRAVITY * time * time : 0.0D;
        return new Vec3(dx / time, (dy + lift) / time, dz / time);
    }

    private static Vec3 fallbackVelocity(Vec3 motion, double speed) {
        Vec3 dir = motion.scale(-1.0D).normalize();
        if (dir.lengthSqr() < 1.0E-6D) {
            dir = new Vec3(0.0D, 1.0D, 0.0D);
        }
        return dir.add(0.0D, FALLBACK_LIFT, 0.0D).normalize().scale(speed);
    }

    private static void refresh(ServerLevel level) {
        List<AbstractObsidianMonolith> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof AbstractObsidianMonolith monolith
                    && monolith.isAlive()
                    && !monolith.isRemoved()
                    && monolith.getTrueOwner() instanceof AEApostle) {
                found.add(monolith);
            }
        }
        CACHE.put(level, found);
    }
}