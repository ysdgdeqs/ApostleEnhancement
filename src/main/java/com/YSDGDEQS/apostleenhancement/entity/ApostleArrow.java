//穿过自家小弟

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.entities.projectiles.DeathArrow;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;

public class ApostleArrow extends DeathArrow {

    public ApostleArrow(Level level, LivingEntity owner) {
        super(level, owner);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = this.getOwner();
        if (owner != null) {
            if (target instanceof IOwned owned && owned.getTrueOwner() == owner) {
                return false;
            }
            if (target instanceof OwnableEntity ownable && ownable.getOwner() == owner) {
                return false;
            }
        }
        return super.canHitEntity(target);
    }
}