//启示录的使徒小弟

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.api.entities.ally.IServant;
import com.Polarice3.Goety.utils.ModLootTables;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.goal.AEBowGoal;
import com.YSDGDEQS.apostleenhancement.entity.goal.AECastGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class AEApostleServant extends AEApostle implements OwnableEntity, IServant {

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(AEApostleServant.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_OWNER_ENTITY_ID =
            SynchedEntityData.defineId(AEApostleServant.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STAYING =
            SynchedEntityData.defineId(AEApostleServant.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WANDERING =
            SynchedEntityData.defineId(AEApostleServant.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GUARDING =
            SynchedEntityData.defineId(AEApostleServant.class, EntityDataSerializers.BOOLEAN);

    private static final String OWNER_TAG = "AEOwner";
    private static final String STAYING_TAG = "AEStaying";
    private static final String WANDERING_TAG = "AEWandering";
    private static final String GUARDING_TAG = "AEGuarding";
    private static final String STAY_TAG = "AEStayPos";
    private static final double SEEK_RANGE = 40.0D;
    private static final Map<UUID, Long> DISMISS_WARNED = new HashMap<>();
    private static final int DISMISS_CONFIRM_TICKS = 60;

    private boolean hostile;
    @Nullable
    private BlockPos stayPos;

    public AEApostleServant(EntityType<? extends AEApostle> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_OWNER, Optional.empty());
        this.entityData.define(DATA_OWNER_ENTITY_ID, 0);
        this.entityData.define(DATA_STAYING, false);
        this.entityData.define(DATA_WANDERING, false);
        this.entityData.define(DATA_GUARDING, false);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
    }

    @Override
    public boolean isWandering() {
        return this.entityData.get(DATA_WANDERING);
    }

    @Override
    public void setWandering(boolean wandering) {
        this.entityData.set(DATA_WANDERING, wandering);
        if (wandering) {
            this.entityData.set(DATA_STAYING, false);
            this.entityData.set(DATA_GUARDING, false);
            this.stayPos = null;
        }
    }

    @Override
    public boolean isStaying() {
        return this.entityData.get(DATA_STAYING);
    }

    @Override
    public void setStaying(boolean staying) {
        this.entityData.set(DATA_STAYING, staying);
        if (staying) {
            this.entityData.set(DATA_WANDERING, false);
            this.entityData.set(DATA_GUARDING, false);
            this.stayPos = this.blockPosition();
        } else {
            this.stayPos = null;
        }
    }

    @Override
    public boolean isGuardingArea() {
        return this.entityData.get(DATA_GUARDING);
    }

    public void setGuardingArea(boolean guarding) {
        this.entityData.set(DATA_GUARDING, guarding);
        if (guarding) {
            this.entityData.set(DATA_STAYING, false);
            this.entityData.set(DATA_WANDERING, false);
            this.stayPos = this.blockPosition();
        }
    }

    @Override
    public boolean isFollowing() {
        return !this.isWandering() && !this.isStaying() && !this.isGuardingArea() && !this.isPatrolling();
    }

    @Override
    public boolean canFollow() {
        return true;
    }

    @Override
    public boolean canWander() {
        return true;
    }

    @Override
    public boolean canStay() {
        return true;
    }

    @Override
    public boolean canGuardArea() {
        return true;
    }

    @Override
    public boolean canPatrol() {
        return true;
    }

    @Override
    public boolean canUpdateMove() {
        return true;
    }

    @Override
    public boolean isCommanded() {
        return false;
    }

    @Override
    public void setCommandPosEntity(LivingEntity living) {
    }

    @Override
    public void tryKill(Player player) {
        if (this.getOwner() != player) {
            return;
        }
        long now = this.level().getGameTime();
        Long until = DISMISS_WARNED.get(this.getUUID());
        if (until != null && now <= until) {
            DISMISS_WARNED.remove(this.getUUID());
            this.discard();
            return;
        }
        DISMISS_WARNED.put(this.getUUID(), now + DISMISS_CONFIRM_TICKS);
        player.displayClientMessage(
                Component.translatable("info.goety.servant.tryKill", this.getDisplayName()), true);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER).orElse(null);
    }

    @Nullable
    @Override
    public UUID getOwnerId() {
        return this.getOwnerUUID();
    }

    @Override
    public void setOwnerId(@Nullable UUID uuid) {
        this.setOwnerUUID(uuid);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER, Optional.ofNullable(uuid));
        this.entityData.set(DATA_OWNER_ENTITY_ID, 0);
    }

    @Nullable
    @Override
    public LivingEntity getOwner() {
        UUID uuid = this.getOwnerUUID();
        if (uuid == null) {
            return null;
        }
        if (this.level() instanceof ServerLevel server) {
            return server.getEntity(uuid) instanceof LivingEntity living ? living : null;
        }
        int id = this.entityData.get(DATA_OWNER_ENTITY_ID);
        return id != 0 && this.level().getEntity(id) instanceof LivingEntity living ? living : null;
    }

    @Nullable
    @Override
    public LivingEntity getTrueOwner() {
        return this.getOwner();
    }

    @Override
    public void setTrueOwner(@Nullable LivingEntity owner) {
        this.setOwnerUUID(owner == null ? null : owner.getUUID());
    }

    @Override
    public void setHostile(boolean hostile) {
        this.hostile = hostile;
    }

    @Override
    public boolean isHostile() {
        return this.hostile;
    }

    @Override
    public boolean isPatrolling() {
        return super.isPatrolling();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new ServantTargetGoal(this));
        this.goalSelector.addGoal(2, new AEBowGoal(this, 30.0F));
        this.goalSelector.addGoal(3, new AECastGoal(this));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(5, new ServantWanderGoal(this));
        this.goalSelector.addGoal(6, new StayGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(2, new ServantAggroGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        LivingEntity owner = this.getOwner();
        LivingEntity target = this.getTarget();
        if (owner != null && target != null && isFriendly(target, owner)) {
            this.setTarget(null);
        }
        if (this.tickCount % 20 == 0) {
            this.entityData.set(DATA_OWNER_ENTITY_ID, owner == null ? 0 : owner.getId());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living) {
            LivingEntity owner = this.getOwner();
            if (owner != null && isFriendly(living, owner)) {
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected @NotNull ResourceLocation getDefaultLootTable() {
        return this.isInNether() ? ModLootTables.APOSTLE_HARD : ApostleEnhancement.id("entities/apostle_servant");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID uuid = this.getOwnerUUID();
        if (uuid != null) {
            tag.putUUID(OWNER_TAG, uuid);
        }
        tag.putBoolean(STAYING_TAG, this.isStaying());
        tag.putBoolean(WANDERING_TAG, this.isWandering());
        tag.putBoolean(GUARDING_TAG, this.isGuardingArea());
        if (this.stayPos != null) {
            tag.putLong(STAY_TAG, this.stayPos.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(OWNER_TAG)) {
            this.setOwnerUUID(tag.getUUID(OWNER_TAG));
        }
        this.entityData.set(DATA_STAYING, tag.getBoolean(STAYING_TAG));
        this.entityData.set(DATA_WANDERING, tag.getBoolean(WANDERING_TAG));
        this.entityData.set(DATA_GUARDING, tag.getBoolean(GUARDING_TAG));
        if (tag.contains(STAY_TAG)) {
            this.stayPos = BlockPos.of(tag.getLong(STAY_TAG));
        }
    }

    private static boolean isFriendly(LivingEntity candidate, LivingEntity owner) {
        if (candidate == owner) {
            return true;
        }
        if (candidate instanceof IOwned owned && owned.getTrueOwner() == owner) {
            return true;
        }
        if (candidate instanceof OwnableEntity ownable && owner.getUUID().equals(ownable.getOwnerUUID())) {
            return true;
        }
        return candidate instanceof AEApostleServant servant && owner.equals(servant.getOwner());
    }

    private static LivingEntity pickTarget(LivingEntity owner) {
        LivingEntity target = owner instanceof Mob mob ? mob.getTarget() : null;
        if (target != null && target.isAlive()) {
            return target;
        }
        LivingEntity attacker = owner.getLastHurtByMob();
        if (attacker != null && attacker.isAlive()) {
            return attacker;
        }
        LivingEntity victim = owner.getLastHurtMob();
        if (victim != null && victim.isAlive()) {
            return victim;
        }
        return null;
    }

    private static class ServantTargetGoal extends Goal {

        private final AEApostleServant servant;
        private LivingEntity candidate;

        ServantTargetGoal(AEApostleServant servant) {
            this.servant = servant;
        }

        @Override
        public boolean canUse() {
            LivingEntity current = this.servant.getTarget();
            if (current != null && current.isAlive()) {
                return false;
            }
            LivingEntity owner = this.servant.getOwner();
            if (owner == null) {
                return false;
            }
            LivingEntity picked = pickTarget(owner);
            if (picked == null || isFriendly(picked, owner) || !this.servant.canAttack(picked)) {
                return false;
            }
            if (this.servant.distanceToSqr(picked) > SEEK_RANGE * SEEK_RANGE) {
                return false;
            }
            this.candidate = picked;
            return true;
        }

        @Override
        public void start() {
            this.servant.setTarget(this.candidate);
            this.candidate = null;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity owner = this.servant.getOwner();
            LivingEntity current = this.servant.getTarget();
            return owner != null && current != null && current.isAlive()
                    && !isFriendly(current, owner)
                    && this.servant.distanceToSqr(current) <= SEEK_RANGE * SEEK_RANGE;
        }

        @Override
        public void stop() {
            this.servant.setTarget(null);
        }
    }

    private static class ServantAggroGoal extends Goal {

        private static final double RANGE = 16.0D;

        private final AEApostleServant servant;

        ServantAggroGoal(AEApostleServant servant) {
            this.servant = servant;
        }

        @Override
        public boolean canUse() {
            if (this.servant.isFollowing() || this.servant.getTarget() != null) {
                return false;
            }
            LivingEntity owner = this.servant.getOwner();
            if (owner == null) {
                return false;
            }
            List<Mob> found = this.servant.level().getEntitiesOfClass(Mob.class,
                    this.servant.getBoundingBox().inflate(RANGE),
                    mob -> mob.isAlive() && mob != owner && !isFriendly(mob, owner) && this.servant.canAttack(mob));
            if (found.isEmpty()) {
                return false;
            }
            found.sort(Comparator.comparingDouble(this.servant::distanceToSqr));
            this.servant.setTarget(found.get(0));
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private static class FollowOwnerGoal extends Goal {

        private static final double START_DISTANCE_SQR = 16.0D;
        private static final double STOP_DISTANCE_SQR = 9.0D;

        private final AEApostleServant servant;
        private LivingEntity owner;
        private int recalc;

        FollowOwnerGoal(AEApostleServant servant) {
            this.servant = servant;
        }

        @Override
        public boolean canUse() {
            if (!this.servant.isFollowing() || this.servant.getTarget() != null) {
                return false;
            }
            LivingEntity current = this.servant.getOwner();
            if (current == null || !current.isAlive() || current.level() != this.servant.level()) {
                return false;
            }
            if (this.servant.distanceToSqr(current) < START_DISTANCE_SQR) {
                return false;
            }
            this.owner = current;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.servant.isFollowing() && this.servant.getTarget() == null
                    && this.owner != null && this.owner.isAlive()
                    && this.servant.distanceToSqr(this.owner) > STOP_DISTANCE_SQR;
        }

        @Override
        public void start() {
            this.recalc = 0;
        }

        @Override
        public void tick() {
            if (this.owner == null) {
                return;
            }
            if (--this.recalc <= 0) {
                this.recalc = 10;
                this.servant.getNavigation().moveTo(this.owner, 1.0D);
            }
        }

        @Override
        public void stop() {
            this.servant.getNavigation().stop();
        }
    }

    private static class ServantWanderGoal extends RandomStrollGoal {

        private final AEApostleServant servant;

        ServantWanderGoal(AEApostleServant servant) {
            super(servant, 1.0D);
            this.servant = servant;
        }

        @Override
        public boolean canUse() {
            return this.servant.isWandering() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.servant.isWandering() && super.canContinueToUse();
        }
    }

    private static class StayGoal extends Goal {

        private static final double WALK_BACK_SQR = 9.0D;
        private static final double STOP_SQR = 4.0D;

        private final AEApostleServant servant;

        StayGoal(AEApostleServant servant) {
            this.servant = servant;
        }

        @Override
        public boolean canUse() {
            if (!this.servant.isStaying()) {
                return false;
            }
            BlockPos pos = this.servant.stayPos;
            return pos != null && this.servant.distanceToSqr(Vec3.atCenterOf(pos)) > WALK_BACK_SQR;
        }

        @Override
        public boolean canContinueToUse() {
            BlockPos pos = this.servant.stayPos;
            return this.servant.isStaying() && pos != null
                    && this.servant.distanceToSqr(Vec3.atCenterOf(pos)) > STOP_SQR;
        }

        @Override
        public void tick() {
            BlockPos pos = this.servant.stayPos;
            if (pos != null) {
                this.servant.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            }
        }

        @Override
        public void stop() {
            this.servant.getNavigation().stop();
        }
    }
}