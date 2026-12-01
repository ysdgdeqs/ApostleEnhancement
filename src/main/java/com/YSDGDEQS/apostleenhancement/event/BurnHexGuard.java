//灼烧魔印修复

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class BurnHexGuard {

    private static boolean suppressing;
    private static boolean allowed;

    private BurnHexGuard() {
    }

    public static void setSuppressing(boolean value) {
        suppressing = value;
    }

    public static void begin() {
        allowed = true;
    }

    public static void end() {
        allowed = false;
    }

    @SubscribeEvent
    public static void onApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() != GoetyEffects.BURN_HEX.get()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel server)) {
            return;
        }
        List<AEApostle> pyre = server.getEntitiesOfClass(AEApostle.class,
                target.getBoundingBox().inflate(40.0D),
                apostle -> apostle.isAlive() && apostle.getPhase() == AEApostlePhase.PYRE);
        if (pyre.isEmpty()) {
            event.setResult(Event.Result.DENY);
        }
    }
}