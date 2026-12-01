//牢使徒的燃烧龙卷风

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.common.entities.projectiles.AbstractCyclone;
import com.Polarice3.Goety.common.entities.projectiles.FireTornado;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AEFireTornado extends FireTornado {

    public static final float DAMAGE = 64.0F;
    private static final float SIZE = 8.0F;
    private static final int BURN_TICKS = 600;
    private static final double TURN_FACTOR = 0.1D;
    private static final double GRAVITY = 0.03D;
    private static final double MAX_FALL = 0.6D;

    public AEFireTornado(EntityType<? extends AbstractCyclone> type, Level level) {
        super(type, level);
        this.setSize(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.onGround()) {
            Vec3 movement = this.getDeltaMovement();
            double vy = Math.max(movement.y - GRAVITY, -MAX_FALL);
            this.setDeltaMovement(movement.x, vy, movement.z);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return super.canBeCollidedWith();
    }

    @Override
    public void suckInMobs(LivingEntity living) {
        this.hurtMobs(living);
    }

    @Override
    public void hurtMobs(LivingEntity living) {
        living.hurt(ModDamageSource.magicFireBreath(this, this.getTrueOwner()), DAMAGE);
        living.removeEffect(MobEffects.FIRE_RESISTANCE);
        living.setRemainingFireTicks(Math.max(living.getRemainingFireTicks(), BURN_TICKS));
        if (living instanceof Player player) {
            if (player.isBlocking()) {
                player.disableShield(true);
            }
        } else {
            MobUtil.disableShield(living);
        }
    }

    @Override
    public void fakeRemove(double x, double y, double z) {
        AEFireTornado tornado = new AEFireTornado(AEEntities.FIRE_TORNADO.get(), this.level());
        tornado.setOwner(this.getTrueOwner());
        tornado.setTarget(this.getTarget());
        tornado.setLifespan(this.getLifespan());
        tornado.setTotalLife(this.getTotalLife());
        tornado.setSpun(this.getSpun());
        tornado.setPos(this.getX(), this.getY(), this.getZ());

        double length = Math.sqrt(x * x + y * y + z * z);
        if (length > 1.0E-4D) {
            tornado.xPower = x / length * TURN_FACTOR;
            tornado.yPower = Math.min(0.0D, y / length * TURN_FACTOR);
            tornado.zPower = z / length * TURN_FACTOR;
        }

        this.level().addFreshEntity(tornado);
        this.discard();
    }
}