package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.projectiles.Hellfire;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AEHellfire extends Hellfire {

    public AEHellfire(EntityType<? extends Entity> type, Level level) {
        super(type, level);
    }

    public static AEHellfire spawn(ServerLevel level, Vec3 pos, LivingEntity owner, float extraDamage) {
        AEHellfire fire = new AEHellfire(ModEntityType.HELLFIRE.get(), level);
        fire.setOwner(owner);
        fire.setPos(pos.x, pos.y, pos.z);
        fire.setExtraDamage(extraDamage);
        level.addFreshEntity(fire);
        return fire;
    }

    @Override
    public void dealDamageTo(LivingEntity target) {
        if (target.invulnerableTime > 0) {
            target.invulnerableTime = 0;
        }
        super.dealDamageTo(target);
    }
}