//偷BUFF

package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseWitchKing;
import com.YSDGDEQS.apostleenhancement.registry.AEDamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class BuffStealHooks {

    private BuffStealHooks() {
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        if (event.getSource().is(AEDamageTypes.TRUE_DAMAGE)) {
            return;
        }
        if (event.getSource().getEntity() instanceof AEApostle apostle && apostle.isAlive()) {
            PhaseWitchKing.trySteal(apostle, victim);
        }
    }
}