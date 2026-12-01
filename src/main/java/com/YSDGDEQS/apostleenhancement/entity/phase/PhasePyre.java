//爆燃领主效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.util.FireBlastTrap;
import com.Polarice3.Goety.config.AttributesConfig;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.YSDGDEQS.apostleenhancement.compat.AEConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEFireTornado;
import com.YSDGDEQS.apostleenhancement.event.BurnHexGuard;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PhasePyre implements PhaseAbility {

    private static final double AURA_HALF = 32.5D;
    private static final int AURA_INTERVAL = 20;
    private static final int HEX_TICKS = 20;
    private static final int SELF_INTERVAL = 20;
    private static final int SELF_TICKS = 60;
    private static final int WATER_INTERVAL = 2;
    private static final float TRAP_MIN_RADIUS = 1.0F;
    private static final float TRAP_MAX_BONUS = 3.0F;

    private static final int TORNADO_INTERVAL = 100;
    private static final int TORNADO_CHANCE = 60;
    private static final int TORNADO_WARN_TICKS = 60;
    private static final int TORNADO_LIFE = 1200;
    private static final int FIRE_TICKS = 200;
    private static final int WATER_PARTICLE_INTERVAL = 10;
    private static final int WATER_PARTICLE_RADIUS = 16;
    private static final int WATER_PARTICLE_TRIES = 24;

    private static final String SUBTITLE = "§c海洋为之沸腾......";

    private static final List<PendingTornado> PENDING = new ArrayList<>();

    private static void applyFireImmunity(AEApostle apostle) {
        PhaseSupport.selfEffect(apostle,
                new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIRE_TICKS, 0, false, true, true));
        if (apostle.isOnFire()) {
            apostle.clearFire();
        }
    }

    @Override
    public void onEnter(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        applyFireImmunity(apostle);
        Component text = Component.literal(SUBTITLE);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                apostle.getBoundingBox().inflate(AURA_HALF))) {
            player.displayClientMessage(text, true);
        }
    }

    @Override
    public void onTick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        PhaseSupport.ensureSpeedTwo(apostle);
        applyFireImmunity(apostle);

        int tick = apostle.tickCount;
        if (tick % AURA_INTERVAL == 0) {
            BurnHexGuard.begin();
            try {
                PhaseSupport.aura(apostle, AURA_HALF, GoetyEffects.BURN_HEX.get(), HEX_TICKS, 0);
            } finally {
                BurnHexGuard.end();
            }
        }
        if (tick % SELF_INTERVAL == 0) {
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(GoetyEffects.FIERY_AURA.get(), SELF_TICKS, 0, false, false, false));
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(GoetyEffects.FIRE_TRAIL.get(), SELF_TICKS, 0, false, false, false));
        }
        if (tick % WATER_INTERVAL == 0) {
            boilWater(apostle);
        }
        if (tick % WATER_PARTICLE_INTERVAL == 0) {
            boilingParticles(apostle);
        }
        if (AEConfig.tornadoEnabled()
                && tick % TORNADO_INTERVAL == 0
                && apostle.getRandom().nextInt(100) < TORNADO_CHANCE) {
            scheduleTornado(apostle);
        }
        tickPendingTornadoes(level);
    }

    @Override
    public void onArrowHit(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        float missing = 1.0F - apostle.getHealth() / Math.max(1.0F, apostle.getMaxHealth());
        float radius = TRAP_MIN_RADIUS + TRAP_MAX_BONUS * missing;
        float magic = AttributesConfig.ApostleMagicDamage.get().floatValue();

        FireBlastTrap trap = new FireBlastTrap(level, target.getX(), target.getY(), target.getZ());
        trap.setOwner(apostle);
        trap.setAreaOfEffect(radius);

        if (apostle.isInNether()) {
            trap.setExtraDamage(-magic);
            DamageSource hellfire = ModDamageSource.hellfire(apostle, apostle);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(radius + 1.0D),
                    e -> e != apostle && e.isAlive() && !PhaseSupport.isOwnedBy(e, apostle))) {
                victim.hurt(hellfire, magic);
            }
        } else {
            trap.setExtraDamage(0.0F);
        }
        level.addFreshEntity(trap);
    }

    @Override
    public boolean inheritsArrowHit() {
        return true;
    }

    private static void scheduleTornado(AEApostle apostle) {
        LivingEntity target = apostle.getTarget();
        if (target == null) {
            return;
        }
        ServerLevel level = (ServerLevel) apostle.level();
        BlockPos base = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.blockPosition());
        Vec3 pos = new Vec3(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        PENDING.add(new PendingTornado(level, apostle, pos, level.getGameTime() + TORNADO_WARN_TICKS));
    }

    private static void tickPendingTornadoes(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<PendingTornado> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            PendingTornado pending = iterator.next();
            if (pending.level != level) {
                continue;
            }
            if (pending.owner.isRemoved() || !pending.owner.isAlive() || now - pending.readyAt > 400L) {
                iterator.remove();
                continue;
            }
            if (now < pending.readyAt) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        pending.pos.x, pending.pos.y + 0.4D, pending.pos.z, 6, 0.4D, 0.4D, 0.4D, 0.01D);
                continue;
            }
            spawnTornado(pending);
            iterator.remove();
        }
    }

    private static void spawnTornado(PendingTornado pending) {
        AEFireTornado tornado = new AEFireTornado(AEEntities.FIRE_TORNADO.get(), pending.level);
        tornado.setPos(pending.pos.x, pending.pos.y, pending.pos.z);
        tornado.setOwner(pending.owner);
        tornado.setTarget(pending.owner.getTarget());
        tornado.setTotalLife(TORNADO_LIFE);
        LivingEntity target = pending.owner.getTarget();
        if (target != null) {
            double dx = target.getX() - pending.pos.x;
            double dy = target.getY(0.5D) - pending.pos.y;
            double dz = target.getZ() - pending.pos.z;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length > 1.0E-4D) {
                tornado.xPower = dx / length * 0.1D;
                tornado.yPower = Math.min(0.0D, dy / length * 0.1D);
                tornado.zPower = dz / length * 0.1D;
            }
        }
        pending.level.addFreshEntity(tornado);
    }

    private static void boilWater(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        DamageSource source = apostle.isInNether()
                ? ModDamageSource.hellfire(apostle, apostle)
                : apostle.damageSources().onFire();

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                e -> e != apostle && e.isAlive() && (e.isInWater() || e.isInWaterOrBubble()))) {
            if (!victim.fireImmune()) {
                victim.hurt(source, 2.0F);
            }
            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, -0.06D, 0.0D));
            victim.hurtMarked = true;
            level.sendParticles(ParticleTypes.CURRENT_DOWN,
                    victim.getX(), victim.getY() + 1.2D, victim.getZ(),
                    4, 0.3D, 0.6D, 0.3D, 0.0D);
            level.sendParticles(ParticleTypes.BUBBLE,
                    victim.getX(), victim.getY() + 0.6D, victim.getZ(),
                    4, 0.3D, 0.3D, 0.3D, 0.02D);
        }
    }

    private static void boilingParticles(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos center = apostle.blockPosition();
        for (int i = 0; i < WATER_PARTICLE_TRIES; i++) {
            BlockPos pos = center.offset(
                    level.random.nextInt(WATER_PARTICLE_RADIUS * 2 + 1) - WATER_PARTICLE_RADIUS,
                    level.random.nextInt(5) - 2,
                    level.random.nextInt(WATER_PARTICLE_RADIUS * 2 + 1) - WATER_PARTICLE_RADIUS);
            FluidState fluid = level.getFluidState(pos);
            if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) {
                continue;
            }
            level.sendParticles(ParticleTypes.CURRENT_DOWN,
                    pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    1, 0.2D, 0.1D, 0.2D, 0.0D);
            level.sendParticles(ParticleTypes.BUBBLE,
                    pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D,
                    2, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    private record PendingTornado(ServerLevel level, AEApostle owner, Vec3 pos, long readyAt) {
    }

    @Override
    public void onExit(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel server)) {
            return;
        }
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class,
                apostle.getBoundingBox().inflate(40.0D),
                entity -> entity.hasEffect(GoetyEffects.BURN_HEX.get()));
        for (LivingEntity target : targets) {
            target.removeEffect(GoetyEffects.BURN_HEX.get());
        }
    }
}