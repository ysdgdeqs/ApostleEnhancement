//女巫之王效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.ApostleArrows;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

public class PhaseWitchKing implements PhaseAbility {

    private static final float CLOUD_RADIUS = 3.0F;
    private static final int CLOUD_TICKS = 200;
    private static final int CLOUD_EFFECT_TICKS = 200;

    @Override
    public void onArrowHit(AEApostle apostle, LivingEntity target) {
        if (!apostle.isInNether() || !(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        MobEffect effect = ApostleArrows.randomNegative(target.getRandom());

        AreaEffectCloud cloud = new AreaEffectCloud(level, target.getX(), target.getY(), target.getZ());
        cloud.setOwner(apostle);
        cloud.setRadius(CLOUD_RADIUS);
        cloud.setDuration(CLOUD_TICKS);
        cloud.setRadiusPerTick(-CLOUD_RADIUS / (float) CLOUD_TICKS);
        cloud.addEffect(new MobEffectInstance(effect, CLOUD_EFFECT_TICKS, 0));
        level.addFreshEntity(cloud);
    }

    @Override
    public boolean inheritsArrowHit() {
        return true;
    }

    public static void trySteal(AEApostle apostle, LivingEntity target) {
        if (apostle.level().isClientSide() || target == apostle || !target.isAlive()) {
            return;
        }
        if (apostle.isTransitioning()) {
            return;
        }
        if (apostle.getPhase().ordinal() < AEApostlePhase.WITCH_KING.ordinal()) {
            return;
        }

        List<MobEffectInstance> beneficial = new ArrayList<>();
        for (MobEffectInstance instance : target.getActiveEffects()) {
            if (instance.getEffect().isBeneficial()) {
                beneficial.add(instance);
            }
        }
        if (beneficial.isEmpty()) {
            return;
        }

        MobEffectInstance stolen = beneficial.get(apostle.getRandom().nextInt(beneficial.size()));
        target.removeEffect(stolen.getEffect());
        apostle.addEffect(new MobEffectInstance(
                stolen.getEffect(),
                stolen.getDuration(),
                stolen.getAmplifier(),
                stolen.isAmbient(),
                stolen.isVisible(),
                stolen.showIcon()));
    }
}