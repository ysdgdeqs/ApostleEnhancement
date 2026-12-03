//牢使徒的箭

package com.YSDGDEQS.apostleenhancement.entity;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.common.entities.projectiles.DeathArrow;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;

public final class ApostleArrows {

    private static final int EFFECT_TICKS = 600;

    private ApostleArrows() {
    }

    public static AbstractArrow create(AEApostle apostle, ItemStack stack, float power) {
        DeathArrow arrow = new ApostleArrow(apostle.level(), apostle);
        arrow.setEffectsFromItem(stack);
        arrow.setEnchantmentEffectsFromEntity(apostle, power);
        arrow.setCritArrow(rollsCrit(apostle));
        applyEffectsTo(apostle, arrow);
        return arrow;
    }

    public static void applyEffectsTo(AEApostle apostle, Arrow arrow) {
        boolean nether = apostle.isInNether();

        for (AEApostlePhase phase : inheritedPhases(apostle.getPhase())) {
            switch (phase) {
                case BLACK_ANGEL -> arrow.setBaseDamage(arrow.getBaseDamage() * 2.0D);
                case TERRIBLE -> arrow.setKnockback(2);
                case PYRE -> {
                    add(arrow, GoetyEffects.FLAMMABLE.get(), EFFECT_TICKS, 0);
                    add(arrow, GoetyEffects.SOUL_BURN.get(), 300, 0);
                    arrow.setRemainingFireTicks(nether ? 200 : 100);
                }
                case WITCH_KING -> add(arrow, randomNegative(apostle.getRandom()), 1200, 0);
                case ATROCIOUS -> add(arrow, GoetyEffects.SAPPED.get(), EFFECT_TICKS, 0);
                default -> {
                }
            }
        }

        switch (apostle.getPhase()) {
            case FAMINE -> add(arrow, MobEffects.HUNGER, EFFECT_TICKS, 0);
            case SCORPION -> add(arrow, GoetyEffects.ACID_VENOM.get(), EFFECT_TICKS, 0);
            case TERRIBLE -> {
                add(arrow, MobEffects.MOVEMENT_SLOWDOWN, 300, 1);
                add(arrow, GoetyEffects.SENSE_LOSS.get(), 300, 0);
            }
            case DARK -> add(arrow, MobEffects.WITHER, EFFECT_TICKS, 0);
            default -> {
            }
        }
    }

    public static double prepareImpact(AEApostle apostle, LivingEntity target) {
        boolean nether = apostle.isInNether();
        double multiplier = 1.0D;

        for (AEApostlePhase phase : inheritedPhases(apostle.getPhase())) {
            switch (phase) {
                case FAMINE -> multiplier += stackDamage(target, MobEffects.HUNGER, nether ? 0.15D : 0.10D);
                case SCORPION -> multiplier += stackDamage(target, MobEffects.POISON, nether ? 0.20D : 0.10D)
                        + stackDamage(target, GoetyEffects.ACID_VENOM.get(), nether ? 0.20D : 0.10D);
                case DARK -> multiplier += stackDamage(target, MobEffects.WITHER, nether ? 0.25D : 0.10D);
                case ATROCIOUS -> multiplier += stackDamage(target, GoetyEffects.SAPPED.get(), nether ? 0.35D : 0.10D);
                case WITCH_KING -> multiplier += witchKingScaling(target, nether);
                case BLACK_ANGEL -> {
                    if (nether) {
                        target.invulnerableTime = 0;
                    }
                }
                case WINTER -> freeze(target, apostle);
                default -> {
                }
            }
        }
        return multiplier;
    }

    public static void afterImpact(AEApostle apostle, LivingEntity target) {
        AEApostlePhase phase = apostle.getPhase();

        famineDrain(apostle, target);

        if (phase == AEApostlePhase.BLACK_ANGEL) {
            breakShield(target);
            if (apostle.isInNether()) {
                add(target, GoetyEffects.ARROWMANTIC.get());
            }
        }

        if (phase == AEApostlePhase.WITCH_KING) {
            apostle.addEffect(new MobEffectInstance(randomBeneficial(apostle.getRandom()), 200, 0), apostle);
        }
    }

    private static List<AEApostlePhase> inheritedPhases(AEApostlePhase current) {
        List<AEApostlePhase> list = new ArrayList<>();
        for (AEApostlePhase phase : AEApostlePhase.values()) {
            if (phase.ordinal() <= current.ordinal()) {
                list.add(phase);
            }
        }
        return list;
    }

    private static boolean rollsCrit(AEApostle apostle) {
        double chance = 0.05D;
        if (apostle.level().getDifficulty() == Difficulty.HARD) {
            chance += 0.25D;
        }
        if (apostle.getHealth() < apostle.getMaxHealth() * 0.5F) {
            chance += 0.25D;
        }
        return apostle.getRandom().nextDouble() < chance;
    }

    private static double stackDamage(LivingEntity target, MobEffect effect, double perLevel) {
        MobEffectInstance instance = target.getEffect(effect);
        if (instance == null) {
            return 0.0D;
        }
        int level = instance.getAmplifier() + 1;
        target.addEffect(new MobEffectInstance(effect, instance.getDuration() + 600,
                Math.min(instance.getAmplifier() + 1, 9), instance.isAmbient(), instance.isVisible(), instance.showIcon()));
        return perLevel * level;
    }

    private static double witchKingScaling(LivingEntity target, boolean nether) {
        List<MobEffectInstance> negatives = new ArrayList<>();
        for (MobEffectInstance instance : target.getActiveEffects()) {
            if (!instance.getEffect().isBeneficial()) {
                negatives.add(instance);
            }
        }

        double bonus = 0.0D;
        for (MobEffectInstance instance : negatives) {
            bonus += 0.30D * (instance.getAmplifier() + 1);
            target.addEffect(new MobEffectInstance(instance.getEffect(), instance.getDuration() + 600,
                    nether ? instance.getAmplifier() + 1 : instance.getAmplifier(),
                    instance.isAmbient(), instance.isVisible(), instance.showIcon()));
        }
        if (nether && !negatives.isEmpty()) {
            add(target, randomNegative(target.getRandom()));
        }
        return bonus;
    }

    private static void famineDrain(AEApostle apostle, LivingEntity target) {
        if (!(target instanceof Player player)) {
            return;
        }
        int food = Math.min(2, player.getFoodData().getFoodLevel());
        player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - food);

        float saturation = Math.min(2.0F, player.getFoodData().getSaturationLevel());
        player.getFoodData().setSaturation(player.getFoodData().getSaturationLevel() - saturation);

        if (apostle.isInNether()) {
            apostle.heal(food + (int) saturation);
        }
    }

    private static void breakShield(LivingEntity target) {
        if (!(target instanceof Player player) || !player.isBlocking()) {
            return;
        }
        ItemStack shield = player.getUseItem();
        if (!shield.is(Items.SHIELD)) {
            return;
        }
        player.getCooldowns().addCooldown(Items.SHIELD, 60);

        int unbreaking = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.UNBREAKING, shield);
        if (unbreaking > 0 && player.getRandom().nextFloat() < 0.10F * unbreaking) {
            return;
        }
        shield.hurtAndBreak(30, player, broken -> broken.broadcastBreakEvent(player.getUsedItemHand()));
    }

    private static void freeze(LivingEntity target, AEApostle apostle) {
        target.setTicksFrozen(target.getTicksFrozen() + 200);
        target.hurt(apostle.damageSources().freeze(), 4.0F);
    }

    private static void add(LivingEntity target, MobEffect effect) {
        target.addEffect(new MobEffectInstance(effect, 600, 0));
    }

    private static void add(Arrow arrow, MobEffect effect, int ticks, int amplifier) {
        arrow.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }

    public static MobEffect randomNegative(RandomSource random) {
        MobEffect[] pool = {
                MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS,
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.HUNGER, MobEffects.BLINDNESS,
                MobEffects.DARKNESS, MobEffects.CONFUSION, MobEffects.LEVITATION,
                MobEffects.DIG_SLOWDOWN, MobEffects.UNLUCK
        };
        return pool[random.nextInt(pool.length)];
    }

    private static MobEffect randomBeneficial(RandomSource random) {
        MobEffect[] pool = {
                MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION,
                MobEffects.DAMAGE_RESISTANCE, MobEffects.ABSORPTION, MobEffects.JUMP,
                MobEffects.NIGHT_VISION, MobEffects.FIRE_RESISTANCE,
                MobEffects.WATER_BREATHING, MobEffects.HEALTH_BOOST
        };
        return pool[random.nextInt(pool.length)];
    }
}