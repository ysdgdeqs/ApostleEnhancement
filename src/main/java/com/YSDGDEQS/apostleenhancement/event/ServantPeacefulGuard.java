//和平模式清理仆从

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.api.entities.IOwned;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class ServantPeacefulGuard {

    private static final int CHECK_INTERVAL = 20;

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        if (entity.level().getDifficulty() != Difficulty.PEACEFUL) {
            return;
        }
        if (!(entity instanceof Mob mob) || !isApostleOwned(mob)) {
            return;
        }
        mob.discard();
    }

    private static boolean isApostleOwned(Mob mob) {
        if (mob instanceof IOwned owned && owned.getTrueOwner() instanceof AEApostle) {
            return true;
        }
        return mob instanceof OwnableEntity ownable && ownable.getOwner() instanceof AEApostle;
    }
}