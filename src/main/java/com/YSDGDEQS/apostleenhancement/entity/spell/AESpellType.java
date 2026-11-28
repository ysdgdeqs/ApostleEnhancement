//牢使徒的法术

package com.YSDGDEQS.apostleenhancement.entity.spell;

import com.YSDGDEQS.apostleenhancement.compat.AEConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.util.RandomSource;

public enum AESpellType {

    MONOLITH(0x3A6BFF, 30, 300, 1, true),
    HELLFIRE(0xFF8A2B, 40, 260, 3, true),
    BOAR(0xFF3B30, 30, 240, 3, true),
    INFERNO(0xBFBFBF, 40, 300, 3, true),
    MAGMA(0xFF3BD0, 30, 260, 3, true),
    WITHER(0x2A2A2A, 40, 240, 3, true);

    private final int color;
    private final int warmupTicks;
    private final int cooldownTicks;
    private final int weight;
    private final boolean enabled;

    AESpellType(int color, int warmupTicks, int cooldownTicks, int weight, boolean enabled) {
        this.color = color;
        this.warmupTicks = warmupTicks;
        this.cooldownTicks = cooldownTicks;
        this.weight = weight;
        this.enabled = enabled;
    }

    public int color() {
        return this.color;
    }

    public int warmupTicks() {
        return this.warmupTicks;
    }

    public int cooldownTicks() {
        return this.cooldownTicks;
    }

    public boolean enabled() {
        return this.enabled;
    }

    public boolean isAllowed() {
        if (!this.enabled) {
            return false;
        }
        return switch (this) {
            case HELLFIRE -> AEConfig.hellCloudEnabled();
            default -> true;
        };
    }

    public static AESpellType roll(AEApostle apostle) {
        if (apostle.getPhase() == AEApostlePhase.REBORN) {
            return MONOLITH;
        }

        int monolithWeight = apostle.getPhase() == AEApostlePhase.GLORIOUS ? 2 : 1;
        int total = monolithWeight;
        for (AESpellType type : values()) {
            if (type != MONOLITH && type.isAllowed()) {
                total += type.weight;
            }
        }

        RandomSource random = apostle.getRandom();
        int roll = random.nextInt(total);
        if (roll < monolithWeight) {
            return MONOLITH;
        }
        roll -= monolithWeight;

        for (AESpellType type : values()) {
            if (type == MONOLITH || !type.isAllowed()) {
                continue;
            }
            if (roll < type.weight) {
                return type;
            }
            roll -= type.weight;
        }
        return MONOLITH;
    }
}