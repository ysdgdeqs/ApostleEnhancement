//阶段能力的公共工具

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.api.entities.IOwned;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public final class PhaseSupport {

    private PhaseSupport() {
    }

    public static void selfEffect(AEApostle apostle, MobEffectInstance instance) {
        apostle.addEffect(instance, apostle);
    }

    public static void ensureSpeedTwo(AEApostle apostle) {
        MobEffectInstance current = apostle.getEffect(MobEffects.MOVEMENT_SPEED);
        if (current != null && current.getAmplifier() >= 1 && current.isInfiniteDuration()) {
            return;
        }
        if (current != null) {
            apostle.removeEffect(MobEffects.MOVEMENT_SPEED);
        }
        selfEffect(apostle, new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                MobEffectInstance.INFINITE_DURATION, 1, false, true, true));
    }

    public static boolean isOwnedBy(LivingEntity candidate, LivingEntity owner) {
        if (candidate == owner) {
            return true;
        }
        if (candidate instanceof IOwned owned && owned.getTrueOwner() == owner) {
            return true;
        }
        return candidate instanceof OwnableEntity ownable && ownable.getOwner() == owner;
    }

    public static boolean isOwnedBy(LivingEntity candidate, AEApostle apostle) {
        return isOwnedBy(candidate, (LivingEntity) apostle);
    }

    public static boolean hasOwner(LivingEntity entity) {
        if (entity instanceof IOwned owned && owned.getTrueOwner() != null) {
            return true;
        }
        return entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
    }

    public static boolean isImmune(Entity entity) {
        return !(entity instanceof Player player) || (!player.isCreative() && !player.isSpectator());
    }

    public static boolean spares(AEApostle apostle, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            return true;
        }
        if (isOwnedBy(living, (LivingEntity) apostle)) {
            return true;
        }
        if (apostle instanceof AEApostleServant servant) {
            LivingEntity owner = servant.getOwner();
            return owner != null && isOwnedBy(living, owner);
        }
        return false;
    }

    public static void resetAggro(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setLastHurtByPlayer(null);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(null);
            neutral.setRemainingPersistentAngerTime(0);
        }
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    public static LivingEntity ownerOf(LivingEntity entity) {
        if (entity instanceof IOwned owned) {
            LivingEntity trueOwner = owned.getTrueOwner();
            if (trueOwner != null) {
                return trueOwner;
            }
        }
        if (entity instanceof OwnableEntity ownable) {
            UUID id = ownable.getOwnerUUID();
            if (id != null && entity.level() instanceof ServerLevel level) {
                Entity owner = level.getEntity(id);
                if (owner instanceof LivingEntity living) {
                    return living;
                }
            }
        }
        return null;
    }

    public static void aura(AEApostle apostle, double half, MobEffect effect, int duration, int amplifier) {
        for (LivingEntity target : apostle.level().getEntitiesOfClass(LivingEntity.class,
                apostle.getBoundingBox().inflate(half),
                e -> e.isAlive() && !spares(apostle, e) && isImmune(e))) {
            target.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
        }
    }
}