//黑曜石柱反弹投射物

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.Polarice3.Goety.utils.MobUtil;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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

        double speed = Math.max(motion.length(), 0.2D);
        Vec3 from = projectile.position();
        Vec3 dir;
        if (shooter instanceof LivingEntity living && living.isAlive()) {
            dir = living.getBoundingBox().getCenter().subtract(from);
        } else {
            dir = motion.scale(-1.0D);
        }
        if (dir.lengthSqr() < 1.0E-6D) {
            dir = motion.scale(-1.0D).add(0.0D, 0.5D, 0.0D);
        }
        dir = dir.normalize();

        projectile.setOwner(apostle);
        projectile.setDeltaMovement(dir.scale(speed));
        projectile.hasImpulse = true;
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