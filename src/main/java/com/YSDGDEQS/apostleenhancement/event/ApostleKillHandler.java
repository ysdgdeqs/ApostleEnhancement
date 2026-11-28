//牢使徒的击杀事件

package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseAbilities;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class ApostleKillHandler {

    private ApostleKillHandler() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof AEApostle apostle)) {
            return;
        }
        PhaseAbilities.of(apostle.getPhase()).onKill(apostle, event.getEntity());
    }
}