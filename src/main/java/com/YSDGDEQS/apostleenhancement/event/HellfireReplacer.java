package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.projectiles.Hellfire;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEHellfire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class HellfireReplacer {

    private HellfireReplacer() {
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof Hellfire hellfire) || entity instanceof AEHellfire) {
            return;
        }
        if (!(hellfire.getOwner() instanceof AEApostle apostle)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel server)) {
            return;
        }

        event.setCanceled(true);

        Vec3 center = new Vec3(hellfire.getX(), hellfire.getY(), hellfire.getZ());
        float extra = hellfire.getExtraDamage();
        AEHellfire replacement = AEHellfire.spawn(server, center, apostle, extra);

        for (Direction direction : Direction.values()) {
            if (direction.getAxis().isHorizontal()) {
                BlockPos neighbor = replacement.blockPosition().relative(direction);
                AEHellfire.spawn(server, Vec3.atCenterOf(neighbor), apostle, extra);
            }
        }
    }
}