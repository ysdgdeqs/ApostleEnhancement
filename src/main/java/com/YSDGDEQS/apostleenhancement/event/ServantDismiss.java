//强制使徒坠机

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.config.SpellConfig;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class ServantDismiss {

    private static final long CONFIRM_TICKS = 60L;
    private static final double MAX_DISTANCE_SQR = 36.0D;
    private static final Map<UUID, Long> WARNED = new HashMap<>();

    private ServantDismiss() {
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (SpellConfig.OwnerHitKill.get() != 0) {
            return;
        }
        if (!(event.getTarget() instanceof AEApostleServant servant)) {
            return;
        }
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof DarkWand)) {
            return;
        }
        if (servant.getOwner() != player) {
            return;
        }
        event.setCanceled(true);
        attempt(player, servant);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (SpellConfig.OwnerHitKill.get() != 1) {
            return;
        }
        if (!(event.getTarget() instanceof AEApostleServant servant)) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() && !player.isCrouching()) {
            return;
        }
        if (!(event.getItemStack().getItem() instanceof DarkWand)) {
            return;
        }
        if (servant.getOwner() != player) {
            return;
        }
        event.setCanceled(true);
        if (!event.getLevel().isClientSide()) {
            attempt(player, servant);
        }
    }

    private static void attempt(Player player, AEApostleServant servant) {
        if (player.distanceToSqr(servant) > MAX_DISTANCE_SQR) {
            return;
        }
        long now = player.level().getGameTime();
        Long deadline = WARNED.get(servant.getUUID());
        if (deadline != null && now <= deadline) {
            WARNED.remove(servant.getUUID());
            dismiss(servant);
            return;
        }
        WARNED.put(servant.getUUID(), now + CONFIRM_TICKS);
        player.displayClientMessage(
                Component.translatable("info.goety.servant.tryKill", servant.getDisplayName()), true);
    }

    private static void dismiss(AEApostleServant servant) {
        if (!(servant.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE,
                servant.getX(), servant.getY() + 1.0D, servant.getZ(),
                24, 0.5D, 0.8D, 0.5D, 0.01D);
        level.playSound(null, servant.blockPosition(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 0.6F);
        servant.discard();
        WARNED.remove(servant.getUUID());
    }
}