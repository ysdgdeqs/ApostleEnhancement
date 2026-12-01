//憎恶本质效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.projectiles.NetherMeteor;
import com.Polarice3.Goety.common.entities.util.LightningTrap;
import com.YSDGDEQS.apostleenhancement.config.AECommonConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

public class PhaseAbhorrent implements PhaseAbility {

    private static final double AURA_HALF = 32.5D;
    private static final int RECHECK_INTERVAL = 10;
    private static final int AURA_INTERVAL = 20;
    private static final int AURA_TICKS = 100;
    private static final int SERVANT_PURGE_INTERVAL = 20;

    private static final int MAX_RESISTANCE_LEVEL = 4;
    private static final int MAX_DAMAGE_BONUS = 10;
    private static final int RESISTANCE_TICKS = 40;

    private static final int TAKEOVER_INTERVAL = 200;
    private static final float TAKEOVER_CHANCE = 0.10F;

    private static final int METEOR_INTERVAL = 100;
    private static final int METEOR_CLEARANCE = 32;
    private static final double METEOR_SPEED = -1.2D;

    private static final int TRAP_INTERVAL = 100;
    private static final float TRAP_CHANCE = 0.25F;
    private static final int TRAP_TICKS_OVERWORLD = 60;
    private static final int TRAP_TICKS_NETHER = 20;

    private static final UUID DAMAGE_UUID = UUID.fromString("6a1d2f70-3c4b-4a51-9d0e-3f2c8b1f4a02");

    @Override
    public void onTick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        int tick = apostle.tickCount;
        if (tick % RECHECK_INTERVAL == 0) {
            applyScaling(apostle, countHaters(level, apostle));
        }
        if (tick % AURA_INTERVAL == 0) {
            PhaseSupport.aura(apostle, AURA_HALF, GoetyEffects.WILD_RAGE.get(), AURA_TICKS, 0);
            PhaseSupport.aura(apostle, AURA_HALF, GoetyEffects.SAPPED.get(), AURA_TICKS, 2);
        }
        if (tick % TAKEOVER_INTERVAL == 0) {
            tryTakeover(apostle, level);
        }
        if (tick % METEOR_INTERVAL == 0) {
            tryMeteor(apostle, level);
        }
        if (tick % TRAP_INTERVAL == 0) {
            tryLightningTrap(apostle, level);
        }
        if (tick % SERVANT_PURGE_INTERVAL == 0) {
            purgeServantRage(level, apostle);
        }
    }

    @Override
    public void inheritedTick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        int tick = apostle.tickCount;
        if (tick % RECHECK_INTERVAL == 0) {
            applyScaling(apostle, countHaters(level, apostle));
        }
        if (tick % METEOR_INTERVAL == 0) {
            tryMeteor(apostle, level);
        }
        if (tick % TRAP_INTERVAL == 0) {
            tryLightningTrap(apostle, level);
        }
    }

    @Override
    public void onEnter(AEApostle apostle) {
        applyScaling(apostle, countHatersNow(apostle));
    }

    @Override
    public void onExit(AEApostle apostle) {
        applyScaling(apostle, 0);
    }

    private static int countHatersNow(AEApostle apostle) {
        if (apostle.level() instanceof ServerLevel level) {
            return countHaters(level, apostle);
        }
        return 0;
    }

    private static int countHaters(ServerLevel level, AEApostle apostle) {
        List<Mob> haters = level.getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                mob -> mob.isAlive() && mob.getTarget() == apostle);
        return haters.size();
    }

    private static void applyScaling(AEApostle apostle, int haters) {
        if (haters > 0) {
            int level = Math.min(haters, MAX_RESISTANCE_LEVEL);
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                    RESISTANCE_TICKS, level - 1, false, false, false));
        }

        AttributeInstance damage = apostle.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.removeModifier(DAMAGE_UUID);
            double bonus = Math.min(haters, MAX_DAMAGE_BONUS);
            if (bonus > 0.0D) {
                damage.addPermanentModifier(new AttributeModifier(DAMAGE_UUID,
                        "ae_abhorrent_damage", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    private static void purgeServantRage(ServerLevel level, AEApostle apostle) {
        for (Mob servant : level.getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                mob -> mob.isAlive() && PhaseSupport.isOwnedBy(mob, apostle))) {
            if (servant.hasEffect(GoetyEffects.WILD_RAGE.get())) {
                servant.removeEffect(GoetyEffects.WILD_RAGE.get());
            }
        }
    }

    private static void tryTakeover(AEApostle apostle, ServerLevel level) {
        List<Mob> candidates = level.getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                mob -> mob.isAlive()
                        && mob.getTarget() == apostle
                        && hasOwner(mob)
                        && !PhaseSupport.isOwnedBy(mob, apostle)
                        && !AECommonConfig.isTakeoverBanned(mob.getType()));

        for (Mob mob : candidates) {
            if (apostle.getRandom().nextFloat() >= TAKEOVER_CHANCE) {
                continue;
            }
            if (mob instanceof IOwned owned) {
                owned.setTrueOwner(apostle);
            } else if (mob instanceof TamableAnimal tamable) {
                tamable.setOwnerUUID(apostle.getUUID());
            } else {
                continue;
            }
            PhaseSupport.resetAggro(mob);
            mob.removeEffect(GoetyEffects.WILD_RAGE.get());
            level.sendParticles(ParticleTypes.HEART,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(),
                    6, 0.3D, 0.3D, 0.3D, 0.02D);
        }
    }

    private static boolean hasOwner(Mob mob) {
        if (mob instanceof IOwned owned && owned.getTrueOwner() != null) {
            return true;
        }
        return mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
    }

    private static void tryMeteor(AEApostle apostle, ServerLevel level) {
        LivingEntity target = apostle.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (apostle.distanceToSqr(target) > AURA_HALF * AURA_HALF) {
            return;
        }
        if (!isSkyClear(level, target.blockPosition())) {
            return;
        }

        NetherMeteor meteor = new NetherMeteor(level,
                target.getX(), target.getY() + METEOR_CLEARANCE, target.getZ(),
                0.0D, METEOR_SPEED, 0.0D);
        meteor.setOwner(apostle);
        meteor.setDangerous(false);
        level.addFreshEntity(meteor);
    }

    private static boolean isSkyClear(ServerLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos pos = origin.mutable();
        for (int i = 1; i <= METEOR_CLEARANCE; i++) {
            pos.setY(origin.getY() + i);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
                return false;
            }
        }
        return true;
    }

    private static void tryLightningTrap(AEApostle apostle, ServerLevel level) {
        LivingEntity target = apostle.getTarget();
        if (target == null || !target.isAlive() || apostle.getRandom().nextFloat() >= TRAP_CHANCE) {
            return;
        }

        LightningTrap trap = new LightningTrap(level, target.getX(), target.getY(), target.getZ());
        trap.setOwner(apostle);
        trap.setDuration(apostle.isInNether() ? TRAP_TICKS_NETHER : TRAP_TICKS_OVERWORLD);
        level.addFreshEntity(trap);
    }
}