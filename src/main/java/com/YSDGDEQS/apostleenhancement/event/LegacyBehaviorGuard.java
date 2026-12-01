//下界流星修改

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.projectiles.NetherMeteor;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class LegacyBehaviorGuard {

    private LegacyBehaviorGuard() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof NetherMeteor meteor)) {
            return;
        }
        if (!(meteor.getOwner() instanceof AEApostle apostle)) {
            return;
        }
        if (apostle.getPhase().ordinal() < AEApostlePhase.ABHORRENT.ordinal()) {
            event.setCanceled(true);
        }
    }
}