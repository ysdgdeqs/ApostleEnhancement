//牢使徒的施法快慢刀

package com.YSDGDEQS.apostleenhancement.entity.goal;

import com.Polarice3.Goety.common.entities.hostile.cultists.SpellCastingCultist;
import com.Polarice3.Goety.init.ModSounds;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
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
    private static final double MAX_DISTANCE_SQR = 24.0D * 24.0D;

    private final AEApostle apostle;

    private AESpellType spell = AESpellType.MONOLITH;
    private LivingEntity target;
    private int warmupLeft;
    private int volleysLeft;
    private int volleyTimer;
    private int nextCastTick;

    public AECastGoal(AEApostle apostle) {
        this.apostle = apostle;
    }

    @Override
    public boolean canUse() {
        if (this.apostle.isTransitioning() || this.apostle.isCasting()) {
            return false;
        }
        if (this.apostle.tickCount < this.nextCastTick) {
            return false;
        }

        LivingEntity target = this.apostle.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (this.apostle.distanceToSqr(target) > MAX_DISTANCE_SQR) {
            return false;
        }
        return this.apostle.getSensing().hasLineOfSight(target);
    }

    @Override
    public void start() {
        this.target = this.apostle.getTarget();
        this.spell = AESpellType.roll(this.apostle);
        this.warmupLeft = this.spell.warmupTicks();
        this.volleysLeft = this.spell == AESpellType.WITHER ? WITHER_VOLLEYS : 0;
        this.volleyTimer = 0;

        this.apostle.setCasting(true);
        this.apostle.setSpellType(SpellCastingCultist.SpellType.FIRE);
        this.apostle.getNavigation().stop();
        this.apostle.playSound(ModSounds.APOSTLE_PREPARE_SPELL.get(), 1.5F, 1.0F);
    }

    @Override
    public boolean canContinueToUse() {
        if (this.apostle.isTransitioning()) {
            return false;
        }
        if (this.target == null || !this.target.isAlive()) {
            return false;
        }
        return this.warmupLeft > 0 || this.volleysLeft > 0;
    }

    @Override
    public void tick() {
        if (this.target == null) {
            return;
        }

        this.apostle.getNavigation().stop();
        this.apostle.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        this.emitChargeParticles();

        if (this.warmupLeft > 0) {
            this.warmupLeft--;
            if (this.warmupLeft == 0) {
                AESpellCaster.cast(this.apostle, this.spell, this.target);
                this.apostle.playSound(ModSounds.APOSTLE_CAST_SPELL.get(), 1.0F, 1.0F);
                if (this.spell != AESpellType.WITHER) {
                    this.apostle.setSpellType(SpellCastingCultist.SpellType.NONE);
                }
            }
            return;
        }

        if (this.volleysLeft > 0) {
            this.volleyTimer++;
            if (this.volleyTimer >= VOLLEY_INTERVAL) {
                this.volleyTimer = 0;
                this.volleysLeft--;
                AESpellCaster.castWitherVolley(this.apostle, this.target);
            }
        }
    }

    @Override
    public void stop() {
        boolean finished = this.volleysLeft <= 0;
        this.apostle.setCasting(false);
        this.apostle.setSpellType(SpellCastingCultist.SpellType.NONE);
        this.target = null;
        this.nextCastTick = this.apostle.tickCount + (finished ? this.cooldownTicks() : 40);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private int cooldownTicks() {
        int cooldown = this.spell.cooldownTicks();
        if (this.apostle.getPhase() == AEApostlePhase.GLORIOUS
                && (this.spell == AESpellType.MONOLITH || this.spell == AESpellType.BOAR)) {
            cooldown = Math.max(20, cooldown / 2);
        }
        return cooldown;
    }

    private void emitChargeParticles() {
        if (!(this.apostle.level() instanceof ServerLevel level) || this.apostle.tickCount % 3 != 0) {
            return;
        }

        int color = this.spell.color();
        Vector3f rgb = new Vector3f(
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F);

        Vec3 hand = this.apostle.getEyePosition()
                .add(this.apostle.getLookAngle().scale(0.9D))
                .subtract(0.0D, 0.35D, 0.0D);

        level.sendParticles(new DustParticleOptions(rgb, 1.2F),
                hand.x, hand.y, hand.z, 3, 0.12D, 0.12D, 0.12D, 0.01D);
    }
}