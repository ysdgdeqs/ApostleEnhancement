//阶段能力注册表

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;

import java.util.EnumMap;
import java.util.Map;

public final class PhaseAbilities {

    private static final Map<AEApostlePhase, PhaseAbility> ABILITIES = new EnumMap<>(AEApostlePhase.class);
    private static final PhaseAbility EMPTY = new PhaseAbility() {
    };

    private PhaseAbilities() {
    }

    public static void register(AEApostlePhase phase, PhaseAbility ability) {
        ABILITIES.put(phase, ability);
    }

    public static PhaseAbility of(AEApostlePhase phase) {
        return ABILITIES.getOrDefault(phase, EMPTY);
    }
}