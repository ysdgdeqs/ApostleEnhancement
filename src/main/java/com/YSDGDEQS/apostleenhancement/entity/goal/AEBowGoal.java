//牢使徒射箭

package com.YSDGDEQS.apostleenhancement.entity.goal;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;

import java.util.EnumSet;

public class AEBowGoal extends Goal {

    private final AEApostle mob;
    private final float attackRadiusSqr;
    private int attackTime = -1;
    private int seeTime;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private int strafingTime = -1;

    public AEBowGoal(AEApostle mob, float attackRadius) {
        this.mob = mob;
        this.attackRadiusSqr = attackRadius * attackRadius;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.getTarget() != null
                && !this.mob.isCasting()
                && !this.mob.isSettingUpSecond()
                && !this.mob.isTransitioning()
                && this.hasBow();
    }

    @Override
    public boolean canContinueToUse() {
        return (this.canUse() || !this.mob.getNavigation().isDone())
                && this.hasBow()
                && !this.mob.isCasting()
                && !this.mob.isTransitioning();
    }

    @Override
    public void start() {
        super.start();
        this.mob.setAggressive(true);
    }

    @Override
    public void stop() {
        super.stop();
        this.mob.setAggressive(false);
        this.seeTime = 0;
        this.attackTime = -1;
        this.mob.stopUsingItem();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }

        double distanceSqr = this.mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
        boolean canSee = this.mob.getSensing().hasLineOfSight(target);
        boolean wasSeeing = this.seeTime > 0;
        if (canSee != wasSeeing) {
            this.seeTime = 0;
        }
        if (canSee) {
            ++this.seeTime;
        } else {
            --this.seeTime;
        }

        boolean canMove = !this.mob.aboutToShoot();

        if (distanceSqr <= (double) this.attackRadiusSqr && this.seeTime >= 20) {
            this.mob.getNavigation().stop();
            ++this.strafingTime;
        } else {
            if (canMove) {
                this.mob.getNavigation().moveTo(target, 1.0D);
            }
            this.strafingTime = -1;
        }

        if (this.strafingTime >= 20) {
            if (this.mob.getRandom().nextFloat() < 0.3F) {
                this.strafingClockwise = !this.strafingClockwise;
            }
            if (this.mob.getRandom().nextFloat() < 0.3F) {
                this.strafingBackwards = !this.strafingBackwards;
            }
            this.strafingTime = 0;
        }

        if (this.strafingTime > -1) {
            if (distanceSqr > (double) (this.attackRadiusSqr * 0.75F)) {
                this.strafingBackwards = false;
            } else if (distanceSqr < (double) (this.attackRadiusSqr * 0.25F)) {
                this.strafingBackwards = true;
            }
            if (canMove) {
                this.mob.getMoveControl().strafe(this.strafingBackwards ? -0.5F : 0.5F,
                        this.strafingClockwise ? 0.5F : -0.5F);
            }
            this.mob.lookAt(target, 30.0F, 30.0F);
        } else {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (this.mob.isUsingItem()) {
            if (!canSee && this.seeTime < -60) {
                this.mob.stopUsingItem();
            } else if (canSee) {
                int usingTicks = this.mob.getTicksUsingItem();
                if (this.mob.aboutToShoot()) {
                    this.mob.getNavigation().stop();
                    this.mob.getMoveControl().strafe(0.0F, 0.0F);
                }
                if (usingTicks >= 20) {
                    this.mob.stopUsingItem();
                    this.mob.performRangedAttack(target, BowItem.getPowerForTime(usingTicks));
                    this.attackTime = this.fireInterval();
                }
            }
        } else if (this.mob.toTeleportTime <= 0) {
            if (--this.attackTime <= 0 && this.seeTime >= -60) {
                this.mob.startUsingItem(ProjectileUtil.getWeaponHoldingHand(this.mob, item -> item instanceof BowItem));
            }
        }
    }

    private int fireInterval() {
        Difficulty difficulty = this.mob.level().getDifficulty();
        int interval = difficulty != Difficulty.HARD ? 20 : 10;
        if (this.mob.monolithWeakened()) {
            interval = 40;
        } else if (this.mob.isInNether()) {
            interval = 5;
        }
        if (this.mob.getPhase() == AEApostlePhase.BLACK_ANGEL) {
            interval = Math.max(1, interval / 2);
        }
        return interval;
    }

    private boolean hasBow() {
        return this.mob.isHolding(stack -> stack.getItem() instanceof BowItem);
    }
}