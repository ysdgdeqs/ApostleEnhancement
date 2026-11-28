//可怖之物效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class PhaseTerrible implements PhaseAbility {

    private static final double AURA_HALF = 32.5D;
    private static final int AURA_INTERVAL = 20;
    private static final int AURA_TICKS = 100;
    private static final int GLOW_INTERVAL = 40;
    private static final int GLOW_TICKS = 60;

    @Override
    public void onTick(AEApostle apostle) {
        PhaseSupport.ensureSpeedTwo(apostle);

        int tick = apostle.tickCount;
        if (tick % AURA_INTERVAL == 0) {
            PhaseSupport.aura(apostle, AURA_HALF, MobEffects.CONFUSION, AURA_TICKS, 0);
            if (apostle.isInNether()) {
                PhaseSupport.aura(apostle, AURA_HALF, GoetyEffects.CURSED.get(), AURA_TICKS, 0);
            }
        }
        if (tick % GLOW_INTERVAL == 0) {
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0, false, false, false));
        }
    }
}