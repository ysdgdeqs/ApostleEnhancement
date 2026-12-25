//牢使徒本体

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.Polarice3.Goety.common.entities.hostile.cultists.SpellCastingCultist;
import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.Polarice3.Goety.config.AttributesConfig;
import com.Polarice3.Goety.init.ModSounds;
import com.Polarice3.Goety.utils.ColorUtil;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.Polarice3.Goety.utils.ServerParticleUtil;
import com.YSDGDEQS.apostleenhancement.client.ApostleMusicGate;
import com.YSDGDEQS.apostleenhancement.combat.TrueDamage;
import com.YSDGDEQS.apostleenhancement.compat.AEConfig;
import com.YSDGDEQS.apostleenhancement.entity.goal.AEBowGoal;
import com.YSDGDEQS.apostleenhancement.entity.goal.AECastGoal;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseAbilities;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseSupport;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseWinter;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellPool;
import com.YSDGDEQS.apostleenhancement.event.BurnHexGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AEApostle extends Apostle {

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRANSITION =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BASE_NAME =
            SynchedEntityData.defineId(AEApostle.class, EntityDataSerializers.STRING);

    private boolean suppressEnvTeleport;
    private boolean voidWalking;
    private double voidWalkY = Double.NaN;
    private int groundTick;
    private boolean voidHurtGuard;
    private static final String TAG_PHASE = "AEPhase";
    private static final String TAG_BASE_NAME = "AEBaseName";
    private static final int HEAL_INTERVAL = 5;
    private static final float HEAL_AMOUNT = 0.015625F;
    private static final double PUSH_RADIUS = 3.0D;
    private static final double PUSH_LIFT = 0.25D;
    private static final double PUSH_STRENGTH = 0.8D;
    private static final double TRANSFER_RADIUS = 32.5D;
    private static final float MONOLITH_ABSORB_RATIO = 0.7F;
    private static final float MONOLITH_SELF_REDUCTION = 0.5F;
    private static final double BOW_FORWARD = 0.45D;
    private static final double BOW_SIDE = 0.22D;
    private static final double BOW_HEIGHT = 0.62D;
    private AEApostlePhase abilityPhase;
    private boolean inAiStep;
    private static final double BURN_HEX_CLEAR_RADIUS = 40.0D;
    private static final int BURN_HEX_CLEAR_INTERVAL = 5;
    private int foreignApostleCheckTick = -1;
    private boolean foreignApostleNear;
    private static final double NETHER_ROOF_Y = 128.0D;
    private static final double NETHER_ROOF_FLOOR = 120.0D;
    private static final double ROOF_TELEPORT_SPREAD = 32.0D;
    private static final double ROOF_TELEPORT_DROP = 4.0D;
    private static final double ROOF_TELEPORT_RISE = 16.0D;
    private static final int LOST_SIGHT_TICKS = 20;
    private static final double CANDIDATE_RADIUS = 64.0D;
    private static final int RETRY_INTERVAL = 10;
    private static final double BOW_SLOWDOWN_UNDO = 5.0D;
    private boolean arrowRainCasting;
    private boolean corruptionCasting;
    private int lostSightTicks;
    private int lastTargetId = -1;
    private int regenTimer;
    private LivingEntity transitionTarget;
    private final Map<UUID, TrueDamage.Entry> trueDamageEntries = new HashMap<>();
    private static final String TAG_TRUE_DAMAGE = "AETrueDamage";
    public Map<UUID, TrueDamage.Entry> trueDamageEntries() {
        return this.trueDamageEntries;
    }

    private final AESpellPool spellPool = new AESpellPool();

    public AESpellPool spellPool() {
        return this.spellPool;
    }

    private void refreshTargetSight() {
        if (this.level().isClientSide || !this.isAlive() || this.isTransitioning()) {
            return;
        }
        LivingEntity target = this.getTarget();
        int targetId = target == null ? -1 : target.getId();
        boolean fresh = targetId != this.lastTargetId;
        this.lastTargetId = targetId;

        if (target == null || this.getSensing().hasLineOfSight(target)) {
            this.lostSightTicks = 0;
            return;
        }

        if (fresh) {
            this.lostSightTicks = LOST_SIGHT_TICKS;
        } else if (++this.lostSightTicks < LOST_SIGHT_TICKS) {
            return;
        }
        if (!fresh && this.lostSightTicks % RETRY_INTERVAL != 0) {
            return;
        }

        LivingEntity replacement = this.findVisibleTarget(target);
        if (replacement != null) {
            this.setTarget(replacement);
            this.lastTargetId = replacement.getId();
            this.lostSightTicks = 0;
        }
    }

    private LivingEntity findVisibleTarget(LivingEntity current) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;

        for (Player player : this.level().getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(CANDIDATE_RADIUS),
                EntitySelector.NO_CREATIVE_OR_SPECTATOR)) {
            if (player == current || !player.isAlive() || MobUtil.areAllies(this, player)) {
                continue;
            }
            if (!this.getSensing().hasLineOfSight(player)) {
                continue;
            }
            double distance = this.distanceToSqr(player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }

        if (best != null) {
            return best;
        }

        for (Mob mob : this.level().getEntitiesOfClass(Mob.class,
                this.getBoundingBox().inflate(this.getAttributeValue(Attributes.FOLLOW_RANGE)),
                EntitySelector.LIVING_ENTITY_STILL_ALIVE)) {
            if (mob == current || mob == this || mob.getTarget() != this) {
                continue;
            }
            if (MobUtil.areAllies(this, mob) || !this.getSensing().hasLineOfSight(mob)) {
                continue;
            }
            double distance = this.distanceToSqr(mob);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = mob;
            }
        }
        return best;
    }

    private void clearBurnHex() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(BURN_HEX_CLEAR_RADIUS),
                entity -> entity.hasEffect(GoetyEffects.BURN_HEX.get()));
        for (LivingEntity target : targets) {
            target.removeEffect(GoetyEffects.BURN_HEX.get());
        }
        LivingEntity current = this.getTarget();
        if (current != null) {
            current.removeEffect(GoetyEffects.BURN_HEX.get());
        }
    }

    public AEApostle(EntityType<? extends AEApostle> type, Level level) {
        super(type, level);
        this.regenTimer = 40;
        this.spellPool.reset(this);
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
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F) {
            @Override
            public boolean canUse() {
                return !AEApostle.this.isCasting()
                        && !AEApostle.this.isUsingItem()
                        && super.canUse();
            }
        });
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !AEApostle.this.isCasting()
                        && !AEApostle.this.isUsingItem()
                        && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean hasLiveTarget() {
        LivingEntity target = this.getTarget();
        return target != null && target.isAlive() && !target.isRemoved();
    }

    @Override
    public boolean isNoAi() {
        if (this.level().isClientSide) {
            return ApostleMusicGate.hasApollyon(Minecraft.getInstance());
        }
        return super.isNoAi();
    }

    private boolean hasForeignApostle() {
        if (this.foreignApostleCheckTick == this.tickCount) {
            return this.foreignApostleNear;
        }
        this.foreignApostleCheckTick = this.tickCount;
        this.foreignApostleNear = !this.level().getEntitiesOfClass(Apostle.class,
                this.getBoundingBox().inflate(64.0D),
                apostle -> apostle != this && apostle.isAlive() && !(apostle instanceof AEApostle)).isEmpty();
        return this.foreignApostleNear;
    }

    private void ensureBowEnchantments() {
        ItemStack bow = this.getMainHandItem();
        if (!(bow.getItem() instanceof BowItem)) {
            return;
        }
        if (bow.getEnchantmentLevel(Enchantments.POWER_ARROWS) == 5
                && bow.getEnchantmentLevel(Enchantments.PUNCH_ARROWS) == 2) {
            return;
        }

        ItemStack enchanted = new ItemStack(Items.BOW);
        enchanted.enchant(Enchantments.POWER_ARROWS, 5);
        enchanted.enchant(Enchantments.PUNCH_ARROWS, 2);
        this.setItemSlot(EquipmentSlot.MAINHAND, enchanted);
    }

    @Override
    public void aiStep() {
        this.suppressEnvTeleport = this.getPhase() == AEApostlePhase.PYRE
                && (this.isInWater() || this.isInLava() || this.isInFluidType()
                || this.isInWall() || this.isOnFire());

        BurnHexGuard.setSuppressing(this.getPhase() != AEApostlePhase.PYRE);
        this.inAiStep = true;
        try {
            super.aiStep();
            this.refreshTargetSight();
        } finally {
            this.inAiStep = false;
            BurnHexGuard.setSuppressing(false);
        }

        if (this.getPhase() != AEApostlePhase.PYRE
                && this.tickCount % BURN_HEX_CLEAR_INTERVAL == 0) {
            this.clearBurnHex();
        }

        if (this.isInNether() && this.getY() >= NETHER_ROOF_Y && this.toTeleportPos != null
                && this.toTeleportPos.y < NETHER_ROOF_FLOOR) {
            this.toTeleportPos = null;
            this.toTeleportTime = 0;
        }

        if (this.getPhase() != AEApostlePhase.REBORN
                && this.obsidianInvul > 0
                && this.tickCount % 80 == 0
                && this.getHealth() < this.getMaxHealth()) {
            this.setHealth(Math.min(this.getMaxHealth(), this.getHealth() + 1.0F));
        }

        if (this.getPhase() == AEApostlePhase.PYRE && this.standingInFire()) {
            this.stuckTime = 0;
            this.toTeleportPos = null;
            this.toTeleportTime = 0;
        }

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
            if (this.tickCount % 10 == 0 && !this.isCasting()) {
                AECorruptedBeam.purge(this);
            }
            return;
        }

        if (this.isDeadOrDying()) {
            this.setTarget(null);
            return;
        }

        this.tickVoidWalk();

        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && (!currentTarget.isAlive() || currentTarget.isRemoved())) {
            this.setTarget(null);
        }

        if (this.getTarget() == null && !this.isTransitioning()) {
            if (this.isUsingItem()) {
                this.stopUsingItem();
            }
            if (this.isCasting()) {
                this.setCasting(false);
            }
        }

        if (this.tickCount % 10 == 0 && !this.isCasting()) {
            AECorruptedBeam.purge(this);
        }

        if (this.getBaseName().isEmpty()) {
            this.setBaseName(this.randomName());
        }

        this.ensureBowEnchantments();

        ApostleAura.tick(this);
        if (this.tickCount % 20 == 0) {
            TrueDamage.prune(this);
        }

        this.spellPool.tick();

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
        MonolithRelocator.tick(this);

        for (AEApostlePhase inherited : AEApostlePhase.values()) {
            if (inherited.ordinal() < phase.ordinal()) {
                PhaseAbilities.of(inherited).inheritedTick(this);
            }
        }
    }

    @Override
    public CultistArmPose getArmPose() {
        if (this.isTransitioning() || this.isCasting()) {
            return CultistArmPose.SPELL_AND_WEAPON;
        }
        return super.getArmPose();
    }

    @Override
    public void teleportTowards(Entity target) {
        if (this.isTransitioning()) {
            return;
        }
        super.teleportTowards(target);
    }

    private boolean teleportAboveRoof() {
        if (!(this.level() instanceof ServerLevel server)) {
            return false;
        }
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = this.getX() + (this.getRandom().nextDouble() - 0.5D) * ROOF_TELEPORT_SPREAD * 2.0D;
            double z = this.getZ() + (this.getRandom().nextDouble() - 0.5D) * ROOF_TELEPORT_SPREAD * 2.0D;
            double y = this.getY() + this.getRandom().nextDouble() * ROOF_TELEPORT_RISE - ROOF_TELEPORT_DROP;
            BlockPos origin = BlockPos.containing(x, y, z);
            for (int drop = 0; drop <= 8; drop++) {
                BlockPos ground = origin.below(drop);
                if (ground.getY() < NETHER_ROOF_FLOOR) {
                    break;
                }
                if (!server.getBlockState(ground).isFaceSturdy(server, ground, Direction.UP)) {
                    continue;
                }
                BlockPos feet = ground.above();
                if (!server.getBlockState(feet).isAir() || !server.getBlockState(feet.above()).isAir()) {
                    continue;
                }
                this.teleportTo(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void teleport() {
        if (this.isTransitioning() || this.suppressEnvTeleport) {
            return;
        }
        if (this.isInNether() && this.getY() >= NETHER_ROOF_Y) {
            if (this.teleportAboveRoof()) {
                return;
            }
        }
        super.teleport();
    }

    private void tickVoidWalk() {
        if (this.onGround()) {
            this.voidWalking = false;
            this.setNoGravity(false);
            this.voidWalkY = this.getY();
            this.groundTick = this.tickCount;
            return;
        }
        if (this.getY() > this.level().getMinBuildHeight() + 64.0D) {
            this.voidWalking = false;
            this.setNoGravity(false);
            this.groundTick = this.tickCount;
            return;
        }
        if (!this.voidWalking) {
            if (Double.isNaN(this.voidWalkY)) {
                this.voidWalkY = this.getY();
                this.groundTick = this.tickCount;
            }
            if (this.tickCount - this.groundTick > 40) {
                return;
            }
            if (this.getY() > this.voidWalkY - 2.5D) {
                return;
            }
            if (this.hasSolidBelow(8)) {
                return;
            }
            this.voidWalking = true;
        }
        if (this.hasSolidBelow(2)) {
            this.voidWalking = false;
            this.setNoGravity(false);
            return;
        }

        this.setNoGravity(true);
        this.setPos(this.getX(), this.voidWalkY, this.getZ());
        this.fallDistance = 0.0F;
        this.stuckTime = 0;

        double vx = 0.0D;
        double vz = 0.0D;
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 1.5D) {
                vx = dx / dist * 0.22D;
                vz = dz / dist * 0.22D;
            }
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        this.setDeltaMovement(vx, 0.0D, vz);
    }

    private boolean hasSolidBelow(int blocks) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= blocks; i++) {
            pos.set(this.getX(), this.getY() - i, this.getZ());
            if (!this.level().getBlockState(pos).isAir()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isImmobile() {
        return this.isTransitioning() || super.isImmobile();
    }

    private void tickTransition() {
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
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
        }
        this.pushAway();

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
        List<Entity> targets = this.level().getEntities(this,
                this.getBoundingBox().inflate(PUSH_RADIUS),
                entity -> entity != this
                        && entity.isAlive()
                        && !(entity instanceof Player player && player.isSpectator()));

        for (Entity target : targets) {
            Vec3 delta = target.position().subtract(this.position());
            double length = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            if (length < 1.0E-4D) {
                continue;
            }
            double scale = PUSH_STRENGTH * (1.0D - 0.5D * (length / PUSH_RADIUS));
            double dx = delta.x / length;
            double dz = delta.z / length;

            if (target instanceof LivingEntity living) {
                living.knockback(scale, -dx, -dz);
                living.hurtMarked = true;
                living.hasImpulse = true;
            } else {
                target.setDeltaMovement(target.getDeltaMovement()
                        .add(dx * scale, PUSH_LIFT, dz * scale));
                target.hurtMarked = true;
                target.hasImpulse = true;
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

        LivingEntity kept = this.transitionTarget;
        this.transitionTarget = null;
        if (kept != null && kept.isAlive() && !kept.isRemoved()) {
            this.setTarget(kept);
        }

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
        if (this.getPhase() != AEApostlePhase.REBORN) {
            return;
        }
        if (--this.regenTimer > 0) {
            return;
        }
        int interval = this.isInNether() ? 10 : 20;
        if (!AEConfig.quickerRegen()) {
            interval *= 10;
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
                * (this.getPhase().ordinal() >= AEApostlePhase.BLACK_ANGEL.ordinal() ? 2.0F : 1.0F);
        arrow.shoot(dx, dy, dz, speed, 1.0F);
        this.playSound(ModSounds.APOSTLE_SHOOT.get(), 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(arrow);
    }

    public void faceTarget(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double dy = target.getEyeY() - this.getEyeY();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0D / Math.PI)));

        this.setYRot(yaw);
        this.setXRot(pitch);
        this.yRotO = yaw;
        this.xRotO = pitch;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.setYHeadRot(yaw);
        this.yHeadRotO = yaw;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isTransitioning()) {
            return false;
        }
        if (this.isInNether() && this.obsidianInvul > 0) {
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
                    this.reactToAbsorbedHit(source);
                    return false;
                }
            }
        }

        if (!this.isInNether()) {
            AbstractObsidianMonolith monolith = this.findMonolith();
            if (monolith != null) {
                float reduced = amount * MONOLITH_ABSORB_RATIO;
                monolith.invulnerableTime = 0;
                if (monolith.hurt(source, reduced * MONOLITH_SELF_REDUCTION)) {
                    this.reactToAbsorbedHit(source);
                    return false;
                }
                amount = reduced;
            }
        }

        int savedObsidianInvul = this.obsidianInvul;
        this.obsidianInvul = 0;
        this.voidHurtGuard = source.is(DamageTypes.FELL_OUT_OF_WORLD);
        try {
            return super.hurt(source, amount);
        } finally {
            this.voidHurtGuard = false;
            this.obsidianInvul = savedObsidianInvul;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.voidHurtGuard && reason == RemovalReason.DISCARDED) {
            return;
        }
        super.remove(reason);
    }

    private void reactToAbsorbedHit(DamageSource source) {
        this.level().broadcastDamageEvent(this, source);
        Entity attacker = source.getEntity();
        if (attacker != null) {
            Vec3 dir = attacker.position().subtract(this.position());
            this.knockback(0.4D, dir.x, dir.z);
        }
    }

    private @Nullable AbstractObsidianMonolith findMonolith() {
        if (this.level().isClientSide || this.obsidianInvul <= 0) {
            return null;
        }
        List<AbstractObsidianMonolith> monoliths = this.level().getEntitiesOfClass(
                AbstractObsidianMonolith.class,
                this.getBoundingBox().inflate(TRANSFER_RADIUS),
                monolith -> monolith.isAlive()
                        && !monolith.isRemoved()
                        && monolith.getTrueOwner() == this);
        return monoliths.isEmpty() ? null : monoliths.get(this.getRandom().nextInt(monoliths.size()));
    }

    public void setArrowRainCasting(boolean casting) {
        this.arrowRainCasting = casting;
    }

    public void setCorruptionCasting(boolean casting) {
        this.corruptionCasting = casting;
    }

    @Override
    public void travel(@NotNull Vec3 input) {
        boolean exempt = this.corruptionCasting
                || (this.arrowRainCasting
                && this.getPhase().ordinal() >= AEApostlePhase.BLACK_ANGEL.ordinal());
        if (!this.level().isClientSide && this.isCasting() && exempt) {
            AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(Apostle.SPEED_MODIFIER_CASTING);
            }
        }

        if (this.getPhase().ordinal() >= AEApostlePhase.BLACK_ANGEL.ordinal()
                && this.isUsingItem()
                && this.getUseItem().getItem() instanceof BowItem) {
            super.travel(new Vec3(input.x * BOW_SLOWDOWN_UNDO, input.y, input.z * BOW_SLOWDOWN_UNDO));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void heal(float amount) {
        if (this.inAiStep && this.getPhase() != AEApostlePhase.REBORN && !this.isTransitioning()) {
            return;
        }
        super.heal(amount);
    }

    @Override
    public boolean fireImmune() {
        return this.getPhase().ordinal() >= AEApostlePhase.PYRE.ordinal() || super.fireImmune();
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
        if (this.getPhase().ordinal() < AEApostlePhase.GLORIOUS.ordinal()) {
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
        PhaseWinter.clearJumpSuppression(this);
        super.die(source);
    }

    public void forceDeath(net.minecraft.world.damagesource.DamageSource source) {
        this.setPhase(AEApostlePhase.REBORN);
        this.setHealth(0.0F);
        this.die(source);
    }

    private void beginTransition() {
        this.setHealth(Math.max(1.0F, this.getMaxHealth() * 0.02F));
        this.stopUsingItem();
        this.transitionTarget = this.getTarget();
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
        this.spellPool.save(tag);
        ListTag trueDamageList = new ListTag();
        for (Map.Entry<UUID, TrueDamage.Entry> entry : this.trueDamageEntries.entrySet()) {
            CompoundTag record = new CompoundTag();
            record.putUUID("Target", entry.getKey());
            record.putInt("Stacks", entry.getValue().stacks);
            record.putFloat("Healed", entry.getValue().healed);
            trueDamageList.add(record);
        }
        tag.put(TAG_TRUE_DAMAGE, trueDamageList);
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
        this.spellPool.load(tag);
        this.trueDamageEntries.clear();
        ListTag trueDamageList = tag.getList(TAG_TRUE_DAMAGE, Tag.TAG_COMPOUND);
        for (int i = 0; i < trueDamageList.size(); i++) {
            CompoundTag record = trueDamageList.getCompound(i);
            if (!record.hasUUID("Target")) {
                continue;
            }
            TrueDamage.Entry entry = new TrueDamage.Entry();
            entry.stacks = record.getInt("Stacks");
            entry.healed = record.getFloat("Healed");
            entry.lastSeenTick = this.tickCount;
            this.trueDamageEntries.put(record.getUUID("Target"), entry);
        }
        this.setInvulnerable(false);
    }
}