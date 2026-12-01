//漆黑暗影效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.undead.skeleton.WitherSkeletonServant;
import com.Polarice3.Goety.common.entities.neutral.ZPiglinServant;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

public class PhaseDark implements PhaseAbility {

    private static final double AURA_HALF = 32.5D;
    private static final int AURA_INTERVAL = 20;
    private static final int AURA_TICKS = 100;

    private static final int GLOW_INTERVAL = 40;
    private static final int GLOW_TICKS = 60;

    private static final int CONVERT_INTERVAL = 20;

    private static final String SUBTITLE = "§0黑暗将你吞噬......";

    @Override
    public void onEnter(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        Component text = Component.literal(SUBTITLE);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                apostle.getBoundingBox().inflate(AURA_HALF))) {
            player.displayClientMessage(text, true);
        }
    }

    @Override
    public void onTick(AEApostle apostle) {
        PhaseSupport.ensureSpeedTwo(apostle);

        int tick = apostle.tickCount;
        if (tick % AURA_INTERVAL == 0) {
            PhaseSupport.aura(apostle, AURA_HALF, MobEffects.BLINDNESS, AURA_TICKS, 0);
            if (apostle.isInNether()) {
                PhaseSupport.aura(apostle, AURA_HALF, MobEffects.DARKNESS, AURA_TICKS, 0);
                PhaseSupport.aura(apostle, AURA_HALF, GoetyEffects.NYCTOPHOBIA.get(), AURA_TICKS, 0);
            }
        }
        if (tick % GLOW_INTERVAL == 0) {
            PhaseSupport.selfEffect(apostle, new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0, false, false, false));
        }
        if (tick % CONVERT_INTERVAL == 0) {
            convertPiglins(apostle);
        }
    }

    @Override
    public void inheritedTick(AEApostle apostle) {
        if (apostle.tickCount % CONVERT_INTERVAL == 0) {
            convertPiglins(apostle);
        }
    }

    private static void convertPiglins(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        List<ZPiglinServant> targets = level.getEntitiesOfClass(ZPiglinServant.class,
                apostle.getBoundingBox().inflate(AURA_HALF),
                piglin -> piglin.getTrueOwner() == apostle);
        for (ZPiglinServant old : targets) {
            WitherSkeletonServant servant = ModEntityType.WITHER_SKELETON_SERVANT.get().create(level);
            if (servant == null) {
                continue;
            }
            servant.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
            equip(servant, apostle);
            servant.setTrueOwner(apostle);
            servant.setTarget(old.getTarget());
            level.addFreshEntity(servant);
            old.discard();
        }
    }

    private static void equip(WitherSkeletonServant servant, AEApostle apostle) {
        servant.setItemSlot(EquipmentSlot.HEAD, armor(Items.NETHERITE_HELMET));
        servant.setItemSlot(EquipmentSlot.CHEST, armor(Items.NETHERITE_CHESTPLATE));
        servant.setItemSlot(EquipmentSlot.LEGS, armor(Items.NETHERITE_LEGGINGS));
        servant.setItemSlot(EquipmentSlot.FEET, armor(Items.NETHERITE_BOOTS));

        if (apostle.isInNether()) {
            boolean sword = apostle.getRandom().nextBoolean();
            servant.setItemSlot(EquipmentSlot.MAINHAND, sword ? sword() : bow());
        } else {
            servant.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        }

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            servant.setDropChance(slot, 0.0F);
        }
    }

    private static ItemStack armor(net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        return stack;
    }

    private static ItemStack sword() {
        ItemStack stack = new ItemStack(Items.NETHERITE_SWORD);
        stack.enchant(Enchantments.SHARPNESS, 5);
        stack.enchant(Enchantments.FIRE_ASPECT, 2);
        stack.enchant(Enchantments.KNOCKBACK, 2);
        return stack;
    }

    private static ItemStack bow() {
        ItemStack stack = new ItemStack(Items.BOW);
        stack.enchant(Enchantments.POWER_ARROWS, 5);
        stack.enchant(Enchantments.FLAMING_ARROWS, 1);
        stack.enchant(Enchantments.PUNCH_ARROWS, 2);
        return stack;
    }
}