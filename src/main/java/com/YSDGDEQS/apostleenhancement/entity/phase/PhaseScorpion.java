//毒蝎之尾箭矢落点药水云

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

public class PhaseScorpion implements PhaseAbility {

    private static final int CLOUD_TICKS = 300;
    private static final float CLOUD_RADIUS = 3.0F;
    private static final int EFFECT_TICKS = 600;

    private static final Vector3f CLOUD_COLOR = new Vector3f(0.35F, 0.75F, 0.15F);

    @Override
    public void onArrowHit(AEApostle apostle, LivingEntity target) {
        if (!apostle.isInNether()) {
            return;
        }
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        AreaEffectCloud cloud = new AreaEffectCloud(level, target.getX(), target.getY(), target.getZ());
        cloud.setOwner(apostle);
        cloud.setRadius(CLOUD_RADIUS);
        cloud.setDuration(CLOUD_TICKS);
        cloud.setRadiusPerTick(-CLOUD_RADIUS / (float) CLOUD_TICKS);
        cloud.setParticle(new DustParticleOptions(CLOUD_COLOR, 1.0F));
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_TICKS, 0));
        cloud.addEffect(new MobEffectInstance(GoetyEffects.ACID_VENOM.get(), EFFECT_TICKS, 0));
        level.addFreshEntity(cloud);
    }
}