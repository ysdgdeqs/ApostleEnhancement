//牢使徒阶段能力接口

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.world.entity.LivingEntity;

public interface PhaseAbility {

    default void onEnter(AEApostle apostle) {
    }

    default void onExit(AEApostle apostle) {
    }

    default void onTick(AEApostle apostle) {
    }

    default void inheritedTick(AEApostle apostle) {
    }

    default void onArrowHit(AEApostle apostle, LivingEntity target) {
    }

    default boolean inheritsArrowHit() {
        return false;
    }

    default void onKill(AEApostle apostle, LivingEntity victim) {
    }
}