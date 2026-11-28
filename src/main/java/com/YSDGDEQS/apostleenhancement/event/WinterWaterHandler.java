//冷酷寒冬下界可以放水效果

package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class WinterWaterHandler {

    private static final double RANGE = 32.5D;

    private WinterWaterHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide || !level.dimensionType().ultraWarm()) {
            return;
        }

        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.WATER_BUCKET)) {
            return;
        }
        if (!hasWinterApostleNearby(level, player)) {
            return;
        }

        BlockPos target = null;
        if (event.getFace() != null) {
            target = event.getPos().relative(event.getFace());
        }
        BlockState targetState = null;
        if (target != null) {
            targetState = level.getBlockState(target);
        }
        if (targetState != null && !targetState.canBeReplaced()) {
            return;
        }

        event.setCanceled(true);
        if (target != null) {
            level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
        }
        if (target != null) {
            level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        if (!player.getAbilities().instabuild) {
            player.setItemInHand(event.getHand(), new ItemStack(Items.BUCKET));
        }
    }

    private static boolean hasWinterApostleNearby(Level level, Player player) {
        return !level.getEntitiesOfClass(AEApostle.class,
                player.getBoundingBox().inflate(RANGE),
                apostle -> apostle.isAlive() && apostle.getPhase() == AEApostlePhase.WINTER).isEmpty();
    }
}