//牢使徒本体

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.Polarice3.Goety.common.entities.hostile.cultists.SpellCastingCultist;
import com.Polarice3.Goety.config.AttributesConfig;
import com.Polarice3.Goety.init.ModSounds;
import com.Polarice3.Goety.utils.ColorUtil;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.Polarice3.Goety.utils.ServerParticleUtil;
import com.YSDGDEQS.apostleenhancement.compat.AEConfig;
import com.YSDGDEQS.apostleenhancement.entity.goal.AEBowGoal;
import com.YSDGDEQS.apostleenhancement.entity.goal.AECastGoal;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseAbilities;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseSupport;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class AEApostle extends Apostle {

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRANSITION =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BASE_NAME =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.STRING);

    private boolean suppressEnvTeleport;

    private static final String TAG_PHASE = "AEPhase";
    private static final String TAG_BASE_NAME = "AEBaseName";
    private static final int HEAL_INTERVAL = 5;
    private static final float HEAL_AMOUNT = 0.015625F;
    private static final double PUSH_RADIUS = 3.0D;
    private static final double TRANSFER_RADIUS = 32.5D;
    private static final double BOW_FORWARD = 0.45D;
    private static final double BOW_SIDE = 0.22D;
    private static final double BOW_HEIGHT = 0.62D;
    private AEApostlePhase abilityPhase;

    private int regenTimer;

    public AEApostle(EntityType<? extends AEApostle> type, Level level) {
        super(type, level);
        this.regenTimer = 40;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_TRANSITION, 0);
        this.entityData.define(DATA_BASE_NAME, "");
    }

    public AEApostlePhase getPhase() {
        return AEApostlePhase.byIndex(this.entityData.get(DATA_PHASE));
    }

    public void setPhase(AEApostlePhase phase) {
        this.entityData.set(DATA_PHASE, phase.index());
    }

    public boolean isTransitioning() {
        return this.entityData.get(DATA_TRANSITION) > 0;
    }

    private void setTransition(boolean value) {
        this.entityData.set(DATA_TRANSITION, value ? 1 : 0);
    }

    public String getBaseName() {
        return this.entityData.get(DATA_BASE_NAME);
    }

    public void setBaseName(String name) {
        this.entityData.set(DATA_BASE_NAME, name);
        this.applyDisplayName();
    }

    public void applyDisplayName() {
        String base = this.getBaseName();
        if (base.isEmpty()) {
            return;
        }
        String title = this.getPhase().title().getString().trim();
        this.setCustomName(Component.literal(title.isEmpty() ? base : base + " " + title));
        this.setTitleNumber(this.getPhase().titleId());
    }

    private String randomName() {
        return Component.translatable("name.goety.apostle." + this.getRandom().nextInt(18)).getString();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new AEBowGoal(this, 30.0F));
        this.goalSelector.addGoal(3, new AECastGoal(this));
        this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        this.suppressEnvTeleport = this.getPhase() == AEApostlePhase.PYRE
                && (this.isInWater() || this.isInLava() || this.isInFluidType()
                || this.isInWall() || this.isOnFire());

        super.aiStep();

        if (this.getPhase() == AEApostlePhase.PYRE && this.standingInFire()) {
            this.stuckTime = 0;
            this.toTeleportPos = null;
            this.toTeleportTime = 0;
        }

        this.suppressEnvTeleport = false;

        if (this.level().isClientSide) {
            if (this.isTransitioning()) {
                for (int i = 0; i < 40; i++) {
                    double dx = this.getRandom().nextGaussian() * 0.2D;
                    double dy = this.getRandom().nextGaussian() * 0.2D;
                    double dz = this.getRandom().nextGaussian() * 0.2D;
                    this.level().addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE,
                            this.getX(), this.getY() + 0.5D, this.getZ(), dx, dy, dz);
                }
            }
            return;
        }

        if (this.isDeadOrDying()) {
            this.setTarget(null);
            return;
        }

        if (this.getBaseName().isEmpty()) {
            this.setBaseName(this.randomName());
        }

        ApostleAura.tick(this);

        if (this.getPhase().ordinal() >= AEApostlePhase.TERRIBLE.ordinal()) {
            PhaseSupport.ensureSpeedTwo(this);
        }

        if (this.isTransitioning()) {
            this.tickTransition();
            return;
        }

        if (this.isAlive()) {
            this.tickRegen();
        }

        AEApostlePhase phase = this.getPhase();
        if (phase != this.abilityPhase) {
            if (this.abilityPhase != null) {
                PhaseAbilities.of(this.abilityPhase).onExit(this);
            }
            this.abilityPhase = phase;
            PhaseAbilities.of(phase).onEnter(this);
        }
        PhaseAbilities.of(phase).onTick(this);

        if (phase != AEApostlePhase.PYRE) {
            this.suppressNetherBurnHex();
        }
    }

    @Override
    protected void teleport() {
        if (this.suppressEnvTeleport) {
            return;
        }
        super.teleport();
    }

    private void suppressNetherBurnHex() {
        if (!this.isInNether() || this.getPhase() == AEApostlePhase.PYRE) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.hasEffect(GoetyEffects.BURN_HEX.get())) {
            target.removeEffect(GoetyEffects.BURN_HEX.get());
        }
    }

    @Override
    public boolean isImmobile() {
        return this.isTransitioning() || super.isImmobile();
    }

    @Override
    public CultistArmPose getArmPose() {
        if (this.isTransitioning()) {
            return CultistArmPose.SPELL_AND_WEAPON;
        }
        return super.getArmPose();
    }

    private void tickTransition() {
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.setTarget(null);
        this.setInvulnerable(true);

        this.antiRegen = 0;
        this.antiRegenTotal = 0;
        this.toTeleportTime = 0;
        this.toTeleportPos = null;
        this.setFiring(false);
        this.stopUsingItem();

        this.emitTransitionParticles();

        if (this.tickCount % HEAL_INTERVAL == 0) {
            this.heal(this.getMaxHealth() * HEAL_AMOUNT);
            this.pushAway();
        }

        boolean reborning = this.getPhase().next().isLast();
        float stopAt = reborning ? this.getMaxHealth() * 0.5F : this.getMaxHealth();
        if (this.getHealth() >= stopAt) {
            this.finishTransition();
        }
    }

    private void emitTransitionParticles() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        ServerParticleUtil.windParticle(server, ColorUtil.BLACK, 2.0F, 1.5F, this.getId(), this.position());
        ServerParticleUtil.windParticle(server, ColorUtil.BLACK, 4.0F, 0.5F, this.getId(), this.position());
    }

    private void pushAway() {
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(PUSH_RADIUS),
                entity -> entity != this && entity.isAlive())) {
            if (!MobUtil.areAllies(this, entity)) {
                this.barrier(entity, this);
            }
        }
    }

    private void burst() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        for (int i = 0; i < 60; ++i) {
            float radius = this.random.nextFloat() * 4.0F;
            float angle = this.random.nextFloat() * ((float) Math.PI * 2.0F);
            double dx = Mth.cos(angle) * radius;
            double dy = 0.01D + this.random.nextDouble() * 0.5D;
            double dz = Mth.sin(angle) * radius;
            server.sendParticles(ParticleTypes.FLAME,
                    this.getX() + dx * 0.1D, this.getY() + 0.3D, this.getZ() + dz * 0.1D,
                    0, dx, dy, dz, 0.25F);
        }
    }

    private void finishTransition() {
        this.setTransition(false);
        this.setInvulnerable(false);

        AEApostlePhase phase = this.getPhase();
        if (phase.isLast()) {
            return;
        }

        AEApostlePhase next = phase.next();
        this.setPhase(next);
        this.applyDisplayName();
        this.setHealth(next.isLast() ? this.getMaxHealth() * 0.5F : this.getMaxHealth());
        this.burst();
    }

    private void tickRegen() {
        if (--this.regenTimer > 0) {
            return;
        }

        int interval = this.isInNether() ? 20 : 40;
        if (!AEConfig.quickerRegen()) {
            interval *= 10;
        }
        if (this.getPhase() == AEApostlePhase.REBORN) {
            interval /= 2;
        }
        this.regenTimer = interval;
        this.heal(this.getMaxHealth() * 0.01F);
    }

    @Override
    public boolean isSecondPhase() {
        return this.getPhase().isLast();
    }

    @Override
    public Vec3 getShootIndicatorStart(float partialTicks) {
        double x = Mth.lerp(partialTicks, this.xo, this.getX());
        double y = Mth.lerp(partialTicks, this.yo, this.getY());
        double z = Mth.lerp(partialTicks, this.zo, this.getZ());

        float yaw = (float) Math.toRadians(Mth.rotLerp(partialTicks, this.yBodyRotO, this.yBodyRot));
        double forwardX = -Mth.sin(yaw);
        double forwardZ = Mth.cos(yaw);
        double rightX = -forwardZ;
        double rightZ = forwardX;

        return new Vec3(
                x + forwardX * BOW_FORWARD + rightX * BOW_SIDE,
                y + this.getBbHeight() * BOW_HEIGHT,
                z + forwardZ * BOW_FORWARD + rightZ * BOW_SIDE);
    }

    @Override
    public AbstractArrow getArrow(ItemStack stack, float power) {
        return ApostleArrows.create(this, stack, power);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        ItemStack stack = this.getProjectile(this.getItemInHand(
                ProjectileUtil.getWeaponHoldingHand(this, item -> item instanceof BowItem)));
        AbstractArrow arrow = this.getArrow(stack, distanceFactor * AttributesConfig.ApostleBowDamage.get());
        if (this.getMainHandItem().getItem() instanceof BowItem bow) {
            arrow = bow.customArrow(arrow);
        }
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5D) - this.getY(0.5D);
        double dz = target.getZ() - this.getZ();
        float speed = (this.isInNether() ? 3.2F : 2.4F)
                * (this.getPhase() == AEApostlePhase.BLACK_ANGEL ? 2.0F : 1.0F);
        arrow.shoot(dx, dy, dz, speed, 1.0F);
        this.playSound(ModSounds.APOSTLE_SHOOT.get(), 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(arrow);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isTransitioning()) {
            return false;
        }
        if (this.getPhase() == AEApostlePhase.PYRE
                && source.getEntity() == null
                && (source.is(DamageTypeTags.IS_FIRE) || ModDamageSource.hellfireAttacks(source))) {
            return false;
        }
        if (this.canTransferDamage(source, amount)) {
            List<Mob> servants = this.transferCandidates();
            while (!servants.isEmpty()) {
                Mob servant = servants.remove(this.getRandom().nextInt(servants.size()));
                servant.invulnerableTime = 0;
                if (servant.hurt(source, amount)) {
                    this.invulnerableTime = 20;
                    return false;
                }
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean fireImmune() {
        return this.getPhase() == AEApostlePhase.PYRE || super.fireImmune();
    }

    private boolean standingInFire() {
        return this.isOnFire()
                || this.isInLava()
                || this.level().getBlockStates(this.getBoundingBox().inflate(0.5D))
                .anyMatch(state -> state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE));
    }

    private boolean canTransferDamage(DamageSource source, float amount) {
        if (this.level().isClientSide || amount <= 0.0F) {
            return false;
        }
        if (this.getPhase() != AEApostlePhase.GLORIOUS) {
            return false;
        }
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            return false;
        }
        return this.invulnerableTime <= 0;
    }

    private @NotNull List<Mob> transferCandidates() {
        return this.level().getEntitiesOfClass(Mob.class,
                this.getBoundingBox().inflate(TRANSFER_RADIUS),
                entity -> entity.isAlive()
                        && !entity.isRemoved()
                        && !entity.isInvulnerable()
                        && entity.getType() != ModEntityType.OBSIDIAN_MONOLITH.get()
                        && entity instanceof IOwned owned
                        && owned.getTrueOwner() == this);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide && !this.getPhase().isLast()) {
            this.beginTransition();
            return;
        }
        super.die(source);
    }

    private void beginTransition() {
        this.setHealth(Math.max(1.0F, this.getMaxHealth() * 0.02F));
        this.stopUsingItem();
        this.setTarget(null);
        this.getNavigation().stop();
        this.antiRegen = 0;
        this.antiRegenTotal = 0;
        this.toTeleportTime = 0;
        this.toTeleportPos = null;
        this.setFiring(false);
        this.setCasting(false);
        this.setSpellType(SpellCastingCultist.SpellType.NONE);
        this.resetHitTime();
        this.resetCoolDown();
        this.setSpellCycle(0);
        this.setTransition(true);
        this.setInvulnerable(true);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_PHASE, this.getPhase().index());
        tag.putString(TAG_BASE_NAME, this.getBaseName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_PHASE)) {
            this.setPhase(AEApostlePhase.byIndex(tag.getInt(TAG_PHASE)));
        }
        if (tag.contains(TAG_BASE_NAME)) {
            this.setBaseName(tag.getString(TAG_BASE_NAME));
        }
        this.setInvulnerable(false);
    }
}