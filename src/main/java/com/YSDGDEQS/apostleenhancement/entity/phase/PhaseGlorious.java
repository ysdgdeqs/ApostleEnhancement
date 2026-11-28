//荣耀之名效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.YSDGDEQS.apostleenhancement.compat.AEConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;

public class PhaseGlorious implements PhaseAbility {

    private static final double AURA_HALF = 32.5D;

    private static final int SELF_INTERVAL = 10;
    private static final int SELF_TICKS = 20;

    private static final int SERVANT_INTERVAL = 20;
    private static final int SERVANT_SPEED_TICKS = 40;
    private static final int SERVANT_RESIST_TICKS = 20;
    private static final float SERVANT_HEAL = 3.0F;
    private static final int AURA_INTERVAL = 20;
    private static final int AURA_TICKS = 100;

    @Override
    public void onTick(AEApostle apostle) {
        PhaseSupport.ensureSpeedTwo(apostle);

        int tick = apostle.tickCount;
        if (tick % SELF_INTERVAL == 0) {
            MobEffect resistance = AEConfig.resistanceEnabled()
                    ? MobEffects.DAMAGE_RESISTANCE
                    : GoetyEffects.IRON_HIDE.get();
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(resistance, SELF_TICKS, 1, false, false, false));
        }
        if (tick % SERVANT_INTERVAL == 0) {
            buffServants(apostle);
        }
        if (tick % AURA_INTERVAL == 0) {
            curseInterlopers(apostle);
        }
    }

    private static void buffServants(AEApostle apostle) {
        for (Mob servant : servantsOf(apostle)) {
            servant.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SERVANT_RESIST_TICKS, 0, false, false, false));
            servant.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SERVANT_SPEED_TICKS, 1, false, false, false));
            servant.heal(SERVANT_HEAL);
            purgeHarmful(servant);
        }
    }

    private static void curseInterlopers(AEApostle apostle) {
        for (LivingEntity target : apostle.level().getEntitiesOfClass(LivingEntity.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                e -> e != apostle && e.isAlive() && !PhaseSupport.isOwnedBy(e, apostle))) {
            target.addEffect(new MobEffectInstance(GoetyEffects.SUMMON_DOWN.get(), AURA_TICKS, 0, false, true, true));
            if (PhaseSupport.hasOwner(target)) {
                target.addEffect(new MobEffectInstance(GoetyEffects.SAPPED.get(), AURA_TICKS, 0, false, true, true));
            }
        }
    }

    private static List<Mob> servantsOf(AEApostle apostle) {
        return apostle.level().getEntitiesOfClass(Mob.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                e -> e instanceof IOwned owned && owned.getTrueOwner() == apostle);
    }

    private static void purgeHarmful(Mob servant) {
        List<MobEffect> harmful = new ArrayList<>();
        for (MobEffectInstance instance : servant.getActiveEffects()) {
            if (!instance.getEffect().isBeneficial()) {
                harmful.add(instance.getEffect());
            }
        }
        for (MobEffect effect : harmful) {
            servant.removeEffect(effect);
        }
    }
}