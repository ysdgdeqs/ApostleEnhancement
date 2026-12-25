//不灭重生效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.Polarice3.Goety.common.entities.hostile.servants.ObsidianMonolith;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.List;
import java.util.UUID;

public class PhaseReborn implements PhaseAbility {

    private static final UUID HEALTH_UUID = UUID.fromString("6d0f2b1a-3c4e-4d8a-9f21-7b1c5e0a3d42");
    private static final String MODIFIER_NAME = "ae_reborn_health";
    private static final String DECAY_KEY = "AERebornDecay";

    private static final double BASE_BONUS = 1.0D;
    private static final double DECAY_STEP = 0.1D;
    private static final int BONUS_STEPS = 10;
    private static final int NEGATIVE_STEPS = 9;
    private static final double FINAL_BONUS = -0.99D;
    private static final double MIN_MULTIPLIER = 0.01D;
    private static final int REGRESS_LIMIT = BONUS_STEPS + NEGATIVE_STEPS + 1; // 20：最大生命值修正达到 -99%
    private static final int CHECK_INTERVAL = 20;
    private static final double MONOLITH_RANGE = 32.0D;

    @Override
    public void onEnter(AEApostle apostle) {
        applyMultiplier(apostle, multiplierOf(apostle));
        apostle.setHealth(apostle.getMaxHealth() * 0.5F);
    }

    @Override
    public void onExit(AEApostle apostle) {
        removeBonus(apostle);
        apostle.setHealth(apostle.getMaxHealth());
    }

    @Override
    public void onTick(AEApostle apostle) {
        PhaseSupport.ensureSpeedTwo(apostle);

        if (apostle.level().isClientSide || apostle.tickCount % CHECK_INTERVAL != 0) {
            return;
        }

        healFromMonoliths(apostle);

        if (apostle.getHealth() >= apostle.getMaxHealth() - 0.5F) {
            regress(apostle);
        }
    }

    private static double multiplierOf(AEApostle apostle) {
        CompoundTag tag = apostle.getPersistentData();
        int decay = tag.getInt(DECAY_KEY);
        double bonus;
        if (decay <= BONUS_STEPS) {
            bonus = BASE_BONUS - DECAY_STEP * decay;
        } else if (decay <= BONUS_STEPS + NEGATIVE_STEPS) {
            bonus = -DECAY_STEP * (decay - BONUS_STEPS);
        } else {
            bonus = FINAL_BONUS;
        }
        return Math.max(MIN_MULTIPLIER, 1.0D + bonus);
    }

    private static void applyMultiplier(AEApostle apostle, double multiplier) {
        AttributeInstance health = apostle.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        health.removeModifier(HEALTH_UUID);
        health.addPermanentModifier(new AttributeModifier(HEALTH_UUID, MODIFIER_NAME, multiplier - 1.0D,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void removeBonus(AEApostle apostle) {
        AttributeInstance health = apostle.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(HEALTH_UUID);
        }
    }

    private static void healFromMonoliths(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        List<ObsidianMonolith> monoliths = level.getEntitiesOfClass(ObsidianMonolith.class,
                apostle.getBoundingBox().inflate(MONOLITH_RANGE),
                monolith -> monolith.isAlive() && monolith.getTrueOwner() == apostle);

        if (!monoliths.isEmpty()) {
            apostle.heal(monoliths.size());
        }
    }

    private static void regress(AEApostle apostle) {
        CompoundTag tag = apostle.getPersistentData();
        int decay = tag.getInt(DECAY_KEY);
        if (decay >= REGRESS_LIMIT) {
            return;
        }
        tag.putInt(DECAY_KEY, decay + 1);

        removeBonus(apostle);
        apostle.setPhase(AEApostlePhase.ATROCIOUS);
        apostle.applyDisplayName();
        apostle.setHealth(apostle.getMaxHealth());
    }
}