//十恶不赦效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.api.entities.IOwned;
import com.YSDGDEQS.apostleenhancement.config.AECommonConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;

import java.util.List;

public class PhaseAtrocious implements PhaseAbility {

    private static final int RETARGET_INTERVAL = 20;
    private static final double RETARGET_RANGE = 32.0D;
    private static final double TAKEOVER_RANGE = 64.0D;

    private static final int BETRAY_INTERVAL = 100;
    private static final double BETRAY_RANGE = 32.5D;
    private static final double BETRAY_CHANCE = 0.10D;

    @Override
    public void onTick(AEApostle apostle) {
        PhaseSupport.ensureSpeedTwo(apostle);

        if (apostle.level().isClientSide) {
            return;
        }

        if (apostle.tickCount % RETARGET_INTERVAL == 0) {
            retargetToMaster(apostle);
        }
        if (apostle.tickCount % BETRAY_INTERVAL == 0) {
            betrayServant(apostle);
        }
    }

    @Override
    public void onKill(AEApostle apostle, LivingEntity victim) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        List<Mob> servants = level.getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(TAKEOVER_RANGE),
                mob -> mob.isAlive()
                        && PhaseSupport.ownerOf(mob) == victim
                        && !AECommonConfig.isTakeoverBanned(mob.getType()));

        for (Mob servant : servants) {
            if (servant instanceof IOwned owned) {
                owned.setTrueOwner(apostle);
            } else if (servant instanceof TamableAnimal tame) {
                tame.setOwnerUUID(apostle.getUUID());
            }
            PhaseSupport.resetAggro(servant);
        }
    }

    private static void retargetToMaster(AEApostle apostle) {
        LivingEntity target = apostle.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        LivingEntity master = PhaseSupport.ownerOf(target);
        if (master == null || master == apostle || !master.isAlive()) {
            return;
        }
        if (master.distanceToSqr(apostle) > RETARGET_RANGE * RETARGET_RANGE) {
            return;
        }
        apostle.setTarget(master);
    }

    private static void betrayServant(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getRandom().nextDouble() >= BETRAY_CHANCE) {
            return;
        }

        List<Mob> candidates = level.getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(BETRAY_RANGE),
                mob -> mob.isAlive()
                        && mob.getTarget() == apostle
                        && PhaseSupport.ownerOf(mob) != null
                        && !PhaseSupport.isOwnedBy(mob, apostle));

        if (candidates.isEmpty()) {
            return;
        }

        Mob chosen = candidates.get(level.getRandom().nextInt(candidates.size()));
        LivingEntity master = PhaseSupport.ownerOf(chosen);
        if (master == null || master == apostle) {
            return;
        }

        chosen.setTarget(master);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                chosen.getX(), chosen.getY() + 1.0D, chosen.getZ(),
                6, 0.3D, 0.3D, 0.3D, 0.02D);
    }
}