//牢使徒的法术

package com.YSDGDEQS.apostleenhancement.entity.spell;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;

public enum AESpellType {

    MONOLITH(0x3A6BFF, 60, 20.0F, 20.0F, 60, true),
    HELLFIRE(0xFF8A2B, 20, 5.0F, 5.0F, 100, true),
    BOAR(0xFF3B30, 40, 15.0F, 15.0F, 50, true),
    INFERNO(0xBFBFBF, 100, 30.0F, 10.0F, 30, true),
    MAGMA(0xFF3BD0, 40, 10.0F, 5.0F, 50, true),
    WITHER(0x2A2A2A, 20, 20.0F, 20.0F, 70, true);

    private static final float GLORIOUS_COOLDOWN_FACTOR = 0.5F;
    private static final int GLORIOUS_MONOLITH_WEIGHT_FACTOR = 2;

    private final int color;
    private final int warmupTicks;
    private final float defaultCooldownSeconds;
    private final float initialCooldownSeconds;
    private final int weight;
    private final boolean enabled;

    AESpellType(int color, int warmupTicks, float defaultCooldownSeconds,
                float initialCooldownSeconds, int weight, boolean enabled) {
        this.color = color;
        this.warmupTicks = warmupTicks;
        this.defaultCooldownSeconds = defaultCooldownSeconds;
        this.initialCooldownSeconds = initialCooldownSeconds;
        this.weight = weight;
        this.enabled = enabled;
    }

    public int color() {
        return this.color;
    }

    public int warmupTicks() {
        return this.warmupTicks;
    }

    public float initialCooldownSeconds() {
        return this.initialCooldownSeconds;
    }

    public int weight() {
        return this.weight;
    }

    public boolean isAllowed() {
        return this.enabled;
    }

    public float defaultCooldown(AEApostle apostle) {
        float base = this.defaultCooldownSeconds;
        if (apostle.getPhase().ordinal() >= AEApostlePhase.GLORIOUS.ordinal()) {
            if (this == MONOLITH || this == BOAR) {
                return base * GLORIOUS_COOLDOWN_FACTOR;
            }
        }
        return base;
    }

    public int weightOf(AEApostle apostle) {
        if (!this.isAllowed()) {
            return 0;
        }
        if (apostle.getPhase() == AEApostlePhase.REBORN) {
            return this == MONOLITH ? this.weight : 0;
        }
        int result = this.weight;
        if (this == MONOLITH && apostle.getPhase().ordinal() >= AEApostlePhase.GLORIOUS.ordinal()) {
            result *= GLORIOUS_MONOLITH_WEIGHT_FACTOR;
        }
        return result;
    }
}