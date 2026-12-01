//牢使徒的施法

package com.YSDGDEQS.apostleenhancement.entity.goal;

import com.Polarice3.Goety.common.entities.hostile.cultists.SpellCastingCultist;
import com.Polarice3.Goety.init.ModSounds;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellCaster;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AECastGoal extends Goal {

    private static final int WITHER_VOLLEYS = 5;
    private static final int VOLLEY_INTERVAL = 6;
    private static final double MAX_DISTANCE_SQR = 40.0D * 40.0D;
    private static final float INTERRUPT_PENALTY = 1.0F;

    private final AEApostle mob;
    private AESpellType spell;
    private int warmupLeft;
    private int volleysLeft;
    private int volleyTimer;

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
        return this.mob.isAlive()
                && !this.mob.isTransitioning()
                && this.mob.hasLiveTarget()
                && this.spell != null
                && (this.warmupLeft > 0 || this.volleysLeft > 0);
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
        this.mob.setCasting(true);
        this.mob.setSpellType(SpellCastingCultist.SpellType.FIRE);
        this.mob.getNavigation().stop();
        if (instant) {
            this.release(this.mob.getTarget());
        } else {
            this.mob.playSound(ModSounds.APOSTLE_PREPARE_SPELL.get(), 1.0F, 1.0F);
        }
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (this.warmupLeft > 0) {
            this.warmupLeft--;
            if (this.warmupLeft % 3 == 0) {
                this.spawnChargeParticles();
            }
            if (this.warmupLeft == 0) {
                this.release(target);
            }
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
        }
    }

    @Override
    public void stop() {
        this.mob.setCasting(false);
        this.mob.setSpellType(SpellCastingCultist.SpellType.NONE);
        if (this.warmupLeft > 0 && this.spell != null) {
            this.mob.spellPool().delay(this.spell, INTERRUPT_PENALTY);
        }
        this.spell = null;
        this.warmupLeft = 0;
        this.volleysLeft = 0;
        this.volleyTimer = 0;
    }

    private void release(LivingEntity target) {
        if (this.spell == null) {
            return;
        }
        if (target == null || !target.isAlive()) {
            this.volleysLeft = 0;
            return;
        }
        this.mob.spellPool().refresh(this.spell, this.mob);
        AESpellCaster.cast(this.mob, this.spell, target);
        this.mob.playSound(ModSounds.APOSTLE_CAST_SPELL.get(), 1.0F, 1.0F);
    }

    private void spawnChargeParticles() {
        if (this.spell == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 hand = this.mob.getEyePosition()
                .add(this.mob.getLookAngle().scale(0.6D))
                .add(0.0D, -0.2D, 0.0D);
        for (int i = 0; i < 3; i++) {
            double dx = (this.mob.getRandom().nextDouble() - 0.5D) * 0.5D;
            double dy = (this.mob.getRandom().nextDouble() - 0.5D) * 0.5D;
            double dz = (this.mob.getRandom().nextDouble() - 0.5D) * 0.5D;
            level.sendParticles(
                    new DustParticleOptions(new Vector3f(this.spell.color()), 1.2F),
                    hand.x + dx, hand.y + dy, hand.z + dz,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}