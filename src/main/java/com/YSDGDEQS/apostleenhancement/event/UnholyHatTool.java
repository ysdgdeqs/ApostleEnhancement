//创造模式强制击杀使徒

package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Objects;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class UnholyHatTool {

    private static final String HAT = "goety:unholy_hat";
    private static final String HAT_HALO = "goety:unholy_hat_halo";
    private static final float FRACTION = 0.5F;

    private UnholyHatTool() {
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.isCreative() || !(event.getEntity().level() instanceof ServerLevel server)) {
            return;
        }
        if (!(event.getTarget() instanceof AEApostle apostle) || apostle.isTransitioning()) {
            return;
        }
        if (!holdsUnholyHat(player)) {
            return;
        }
        event.setCanceled(true);
        if (player.isShiftKeyDown()) {
            apostle.forceDeath(server.damageSources().playerAttack(player));
            return;
        }
        float amount = Math.max(1.0F, apostle.getHealth() * FRACTION);
        float left = apostle.getHealth() - amount;
        if (left <= 0.0F) {
            apostle.setHealth(0.0F);
            apostle.die(server.damageSources().playerAttack(player));
        } else {
            apostle.setHealth(left);
        }
    }

    private static boolean holdsUnholyHat(Player player) {
        return isUnholyHat(player.getItemInHand(InteractionHand.MAIN_HAND));
    }

    private static boolean isUnholyHat(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String id = Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(stack.getItem())).toString();
        return id.equals(HAT) || id.equals(HAT_HALO);
    }
}