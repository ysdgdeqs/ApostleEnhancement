//腐化聚晶吓哭百万牢玩家

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.common.entities.projectiles.CorruptedBeam;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class AECorruptedBeam extends CorruptedBeam {

    private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
            SynchedEntityData.defineId(AECorruptedBeam.class, EntityDataSerializers.INT);

    private static final float BEAM_WIDTH = 0.1F;
    private static final double HAND_FORWARD = 0.0D;
    private static final double HAND_SIDE = -0.5D;
    private static final double HAND_DROP = -0.2D;

    private static final int MAX_LIFETIME = 160;

    private int beamTicks;

    public AECorruptedBeam(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TARGET_ID, -1);
    }

    public void setTargetId(int targetId) {
        this.entityData.set(DATA_TARGET_ID, targetId);
    }

    public int getTargetId() {
        return this.entityData.get(DATA_TARGET_ID);
    }

    @Override
    public Optional<LivingEntity> getOptionalOwner() {
        if (this.level().isClientSide) {
            return Optional.empty();
        }
        return super.getOptionalOwner();
    }

    @Override
    public float getBeamWidth() {
        return BEAM_WIDTH;
    }

    private LivingEntity resolveOwner() {
        LivingEntity owner = this.getOwner();
        if (owner == null) {
            Entity entity = this.level().getEntity(this.getOwnerId());
            if (entity instanceof LivingEntity living) {
                this.setOwner(living);
                owner = living;
            }
        }
        return owner;
    }

    public static Vec3 handPosition(LivingEntity owner) {
        float yaw = owner.yBodyRot;
        double yawRad = yaw * Mth.DEG_TO_RAD;
        double fx = -Mth.sin((float) yawRad);
        double fz = Mth.cos((float) yawRad);
        double rx = -fz;
        double rz = fx;
        return new Vec3(
                owner.getX() + fx * HAND_FORWARD + rx * HAND_SIDE,
                owner.getY() + owner.getEyeHeight() - HAND_DROP,
                owner.getZ() + fz * HAND_FORWARD + rz * HAND_SIDE);
    }

    @Override
    public Vec3 getOffsetVector(LivingEntity owner, float partialTicks) {
        Vec3 base = new Vec3(
                Mth.lerp(partialTicks, owner.xo, owner.getX()),
                Mth.lerp(partialTicks, owner.yo, owner.getY()),
                Mth.lerp(partialTicks, owner.zo, owner.getZ()));

        float yaw = Mth.rotLerp(partialTicks, owner.yBodyRotO, owner.yBodyRot);
        double yawRad = yaw * Mth.DEG_TO_RAD;
        double fx = -Mth.sin((float) yawRad);
        double fz = Mth.cos((float) yawRad);
        double rx = -fz;
        double rz = fx;

        double height = owner.getEyeHeight() - HAND_DROP;
        Vec3 hand = new Vec3(
                base.x + fx * HAND_FORWARD + rx * HAND_SIDE,
                base.y + height,
                base.z + fz * HAND_FORWARD + rz * HAND_SIDE);

        return hand.subtract(base);
    }

    private static @NotNull Vec3 getHand(LivingEntity owner, Vec3 view, Vec3 base) {
        double horizontal = Math.sqrt(view.x * view.x + view.z * view.z);
        double fx = horizontal < 1.0E-4D ? 0.0D : view.x / horizontal;
        double fz = horizontal < 1.0E-4D ? 0.0D : view.z / horizontal;
        double rx = -fz;
        double rz = fx;

        double height = owner.getEyeHeight() - HAND_DROP;
        Vec3 hand = new Vec3(
                base.x + fx * HAND_FORWARD + rx * HAND_SIDE,
                base.y + height,
                base.z + fz * HAND_FORWARD + rz * HAND_SIDE);
        return hand;
    }

    @Override
    public double beamTraceDistance(double distance, float ticks, boolean passesWater) {
        double result = super.beamTraceDistance(distance, ticks, passesWater);
        Entity target = this.level().getEntity(this.getTargetId());
        if (target instanceof LivingEntity living && living.isAlive()) {
            Vec3 from = this.getWorldPosition(ticks);
            double toTarget = from.distanceTo(living.getBoundingBox().getCenter());
            if (toTarget > 0.0D && toTarget < result) {
                result = toTarget;
            }
        }
        return result;
    }

    @Override
    public void updatePositionAndRotation() {
        LivingEntity owner = this.resolveOwner();
        if (owner == null) {
            return;
        }
        Vec3 hand = handPosition(owner);
        this.setPos(hand.x, hand.y, hand.z);
        this.xo = hand.x;
        this.yo = hand.y;
        this.zo = hand.z;

        Entity target = this.level().getEntity(this.getTargetId());
        if (target instanceof LivingEntity living && living.isAlive()) {
            Vec3 aim = living.getBoundingBox().getCenter();
            double dx = aim.x - hand.x;
            double dy = aim.y - hand.y;
            double dz = aim.z - hand.z;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            float pitch = (float) (-(Mth.atan2(dy, horizontal) * (180.0D / Math.PI)));
            this.setYRot(yaw);
            this.setXRot(pitch);
            this.yRotO = yaw;
            this.xRotO = pitch;
        } else {
            this.setYRot(owner.getYRot());
            this.setXRot(owner.getXRot());
            this.yRotO = owner.yRotO;
            this.xRotO = owner.xRotO;
        }
    }

    @Override
    public void tick() {
        this.beamTicks++;

        if (this.level().isClientSide) {
            this.xo = this.getX();
            this.yo = this.getY();
            this.zo = this.getZ();
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
            return;
        }

        LivingEntity owner = this.resolveOwner();
        if (owner == null || !owner.isAlive() || this.beamTicks > MAX_LIFETIME) {
            this.discard();
            return;
        }

        this.updatePositionAndRotation();
    }

    public static void purge(LivingEntity owner) {
        for (AECorruptedBeam beam : owner.level().getEntitiesOfClass(
                AECorruptedBeam.class, owner.getBoundingBox().inflate(48.0D),
                beam -> beam.getOwnerId() == owner.getId() && beam.beamTicks > 20)) {
            beam.discard();
        }
    }
}