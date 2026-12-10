//牢使徒的施法

package com.YSDGDEQS.apostleenhancement.entity.goal;

import com.Polarice3.Goety.common.entities.hostile.cultists.SpellCastingCultist;
import com.Polarice3.Goety.config.SpellConfig;
import com.Polarice3.Goety.init.ModSounds;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.Polarice3.Goety.utils.WandUtil;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AECorruptedBeam;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellCaster;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AECastGoal extends Goal {

    private static final int WITHER_VOLLEYS = 5;
    private static final int VOLLEY_INTERVAL = 6;
    private static final double MAX_DISTANCE_SQR = 40.0D * 40.0D;
    private static final float INTERRUPT_PENALTY = 1.0F;
    private static final int RAIN_ARROWS_PER_TICK = 3;
    private static final double BEAM_HIT_RADIUS = 1.0D;
    private static final double SEGMENT_EPSILON = 1.0E-6D;
    private static final int NETHER_MONOLITH_INTERVAL = 20;

    private final AEApostle mob;
    private AESpellType spell;
    private int warmupLeft;
    private int volleysLeft;
    private int volleyTimer;
    private int durationLeft;
    private AECorruptedBeam beam;

    public AECastGoal(AEApostle mob) {
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        if (!this.mob.isAlive() || this.mob.isTransitioning() || this.mob.isCasting()) {
            return false;
        }
        if (!this.mob.hasLiveTarget()) {
            return false;
        }
        LivingEntity target = this.mob.getTarget();
        if (target != null && this.mob.distanceToSqr(target) > MAX_DISTANCE_SQR) {
            return false;
        }
        if (target != null && !this.mob.hasLineOfSight(target)) {
            return false;
        }
        return this.mob.spellPool().hasAnyAvailable(this.mob);
    }

    @Override
    public boolean canContinueToUse() {
        if (!this.mob.isAlive() || this.mob.isTransitioning() || this.spell == null) {
            return false;
        }
        if (!this.mob.hasLiveTarget()) {
            return false;
        }
        LivingEntity target = this.mob.getTarget();
        if (target != null && this.mob.distanceToSqr(target) > MAX_DISTANCE_SQR) {
            return false;
        }
        return this.warmupLeft > 0 || this.volleysLeft > 0 || this.durationLeft > 0;
    }

    private void spawnSustainParticles(LivingEntity target) {
        if (this.spell == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.mob.tickCount % 2 != 0) {
            return;
        }
        Vector3f color = AESpellType.rgb(this.spell.color());

        if (this.spell == AESpellType.CORRUPTION) {
            Vec3 eye = this.mob.getEyePosition();
            Vec3 dir = new Vec3(target.getX() - eye.x,
                    target.getEyeY() - eye.y,
                    target.getZ() - eye.z).normalize();
            for (int i = 1; i <= 5; i++) {
                Vec3 point = eye.add(dir.scale(i * 1.2D));
                level.sendParticles(new DustParticleOptions(color, 0.8F),
                        point.x, point.y, point.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        } else if (this.spell == AESpellType.ARROW_RAIN) {
            level.sendParticles(new DustParticleOptions(color, 1.0F),
                    target.getX(), target.getY() + 3.0D, target.getZ(),
                    1, 0.8D, 0.0D, 0.8D, 0.0D);
        }
    }

    @Override
    public void start() {
        this.spell = this.mob.spellPool().pick(this.mob);
        if (this.spell == null) {
            return;
        }
        boolean instant = this.mob.isInNether();
        this.warmupLeft = instant ? 0 : this.spell.warmupTicks();
        this.volleysLeft = this.spell == AESpellType.WITHER ? WITHER_VOLLEYS : 0;
        this.volleyTimer = VOLLEY_INTERVAL;
        this.durationLeft = 0;
        this.discardBeam();
        this.mob.setCasting(true);
        this.mob.setSpellType(SpellCastingCultist.SpellType.NONE);
        this.mob.getNavigation().stop();
        if (instant) {
            for (int i = 0; i < 4; i++) {
                this.spawnChargeParticles();
            }
            this.release(this.mob.getTarget());
        } else {
            this.mob.playSound(ModSounds.APOSTLE_PREPARE_SPELL.get(), 1.0F, 1.0F);
        }
    }

    @Override
    public void tick() {
        if (this.mob.tickCount % 2 == 0) {
            this.spawnChargeParticles();
        }
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (this.warmupLeft > 0) {
            this.warmupLeft--;
            if (this.warmupLeft == 0) {
                this.release(target);
            }
            return;
        }

        if (this.durationLeft > 0) {
            this.tickDuration(target);
            return;
        }

        if (this.volleysLeft > 0) {
            this.volleyTimer--;
            if (this.volleyTimer <= 0) {
                this.volleyTimer = VOLLEY_INTERVAL;
                this.volleysLeft--;
                LivingEntity current = this.mob.getTarget();
                if (current != null && current.isAlive()) {
                    AESpellCaster.castWitherVolley(this.mob, current);
                }
            }
            tryNetherMonolith(this.mob.getTarget());
        }
    }

    private void tryNetherMonolith(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!this.mob.isInNether() || this.spell == null || this.spell == AESpellType.MONOLITH) {
            return;
        }
        if (this.mob.tickCount % NETHER_MONOLITH_INTERVAL != 0) {
            return;
        }
        if (this.mob.spellPool().cooldown(AESpellType.MONOLITH) > 0.0F) {
            return;
        }
        if (!AESpellType.MONOLITH.canCast(this.mob)) {
            return;
        }
        AESpellCaster.cast(this.mob, AESpellType.MONOLITH, target);
        this.mob.spellPool().refresh(AESpellType.MONOLITH, this.mob);
    }

    private void tickDuration(LivingEntity target) {
        this.durationLeft--;
        if (this.durationLeft <= 0) {
            this.discardBeam();
            return;
        }

        if (target == null || !target.isAlive()) {
            this.durationLeft = 0;
            this.discardBeam();
            return;
        }

        this.mob.getNavigation().stop();
        this.mob.faceTarget(target);
        spawnSustainParticles(target);
        tryNetherMonolith(target);

        if (this.spell == AESpellType.ARROW_RAIN) {
            int arrows = this.mob.isInNether() ? RAIN_ARROWS_PER_TICK * 2 : RAIN_ARROWS_PER_TICK;
            for (int i = 0; i < arrows; i++) {
                AESpellCaster.castArrowRain(this.mob, target);
            }
        } else if (this.spell == AESpellType.CORRUPTION) {
            if (this.beam != null && this.beam.getTargetId() != target.getId()) {
                this.beam.setTargetId(target.getId());
            }
            this.damageCorruptionBeam(target);
            if (!this.mob.hasLineOfSight(target)) {
                this.durationLeft = 0;
                this.discardBeam();
                return;
            }
            if (this.beam == null || this.beam.isRemoved()) {
                this.discardBeam();
                this.durationLeft = 0;
            }
        }
    }

    @Override
    public void stop() {
        this.discardBeam();
        this.mob.setCasting(false);
        this.mob.setArrowRainCasting(false);
        this.mob.setCorruptionCasting(false);
        this.mob.setSpellType(SpellCastingCultist.SpellType.NONE);
        if (this.warmupLeft > 0 && this.spell != null) {
            this.mob.spellPool().delay(this.spell, INTERRUPT_PENALTY);
        }
        this.spell = null;
        this.warmupLeft = 0;
        this.volleysLeft = 0;
        this.volleyTimer = 0;
        this.durationLeft = 0;
    }

    private void release(LivingEntity target) {
        if (this.spell == null) {
            return;
        }
        if (target == null || !target.isAlive()) {
            this.volleysLeft = 0;
            this.durationLeft = 0;
            return;
        }
        this.mob.spellPool().refresh(this.spell, this.mob);
        if (this.spell == AESpellType.ARROW_RAIN) {
            this.durationLeft = this.spell.durationTicks();
            this.mob.setArrowRainCasting(true);
            this.mob.playSound(ModSounds.APOSTLE_CAST_SPELL.get(), 1.0F, 1.0F);
        } else if (this.spell == AESpellType.CORRUPTION) {
            this.mob.faceTarget(target);
            this.beam = AESpellCaster.castCorruptionBeam(this.mob, target);
            this.durationLeft = this.spell.durationTicks();
            this.mob.setCorruptionCasting(true);
            this.mob.playSound(ModSounds.CORRUPT_BEAM_START.get(), 1.2F, 1.0F);
        } else {
            AESpellCaster.cast(this.mob, this.spell, target);
            this.mob.playSound(ModSounds.APOSTLE_CAST_SPELL.get(), 1.0F, 1.0F);
        }
    }

    private void discardBeam() {
        if (this.beam != null) {
            this.beam.discard();
            this.beam = null;
        }
    }

    private void damageCorruptionBeam(LivingEntity target) {
        if (!(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = AECorruptedBeam.handPosition(this.mob);
        Vec3 to = target.getBoundingBox().getCenter();
        float damage = (float) (SpellConfig.CorruptedBeamDamage.get()
                * WandUtil.damageMultiply()
                * AESpellType.corruptionDamageFactor(this.mob));

        if (target.isAlive() && !MobUtil.areAllies(this.mob, target)) {
            target.invulnerableTime = 0;
            target.hurt(ModDamageSource.indirectSoul(this.mob, this.mob), damage);
        }

        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(from, to).inflate(BEAM_HIT_RADIUS),
                e -> e != this.mob && e != target && e.isAlive()
                        && !MobUtil.areAllies(this.mob, e)
                        && this.mob.hasLineOfSight(e))) {
            if (distanceToSegment(living.getBoundingBox().getCenter(), from, to) <= BEAM_HIT_RADIUS) {
                living.invulnerableTime = 0;
                living.hurt(ModDamageSource.indirectSoul(this.mob, this.mob), damage);
            }
        }
    }

    private static double distanceToSegment(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 segment = end.subtract(start);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < SEGMENT_EPSILON) {
            return point.distanceTo(start);
        }
        double t = Mth.clamp(point.subtract(start).dot(segment) / lengthSqr, 0.0D, 1.0D);
        return point.distanceTo(start.add(segment.scale(t)));
    }

    private void spawnChargeParticles() {
        if (this.spell == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 hand = AECorruptedBeam.handPosition(this.mob);
        for (int i = 0; i < 4; i++) {
            double dx = (this.mob.getRandom().nextDouble() - 0.5D) * 0.35D;
            double dy = (this.mob.getRandom().nextDouble() - 0.5D) * 0.35D;
            double dz = (this.mob.getRandom().nextDouble() - 0.5D) * 0.35D;
            level.sendParticles(
                    new DustParticleOptions(AESpellType.rgb(this.spell.color()), 1.2F),
                    hand.x + dx, hand.y + dy, hand.z + dz,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}