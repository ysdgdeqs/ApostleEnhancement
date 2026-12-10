//牢使徒的法术

package com.YSDGDEQS.apostleenhancement.entity.spell;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public enum AESpellType {

    MONOLITH(0x3A6BFF, 60, 20.0F, 20.0F, 60, 0, true),
    HELLFIRE(0xFF8A2B, 20, 5.0F, 5.0F, 100, 0, true),
    BOAR(0xFF3B30, 40, 15.0F, 15.0F, 50, 0, true),
    INFERNO(0xBFBFBF, 100, 30.0F, 10.0F, 30, 0, true),
    MAGMA(0xFF3BD0, 40, 10.0F, 5.0F, 50, 0, true),
    WITHER(0x2A2A2A, 20, 20.0F, 20.0F, 70, 0, true),
    ARROW_RAIN(0x3BE07A, 20, 30.0F, 15.0F, 60, 200, true),
    CORRUPTION(0xFFFFFF, 20, 30.0F, 7.0F, 60, 140, true);

    private static final float GLORIOUS_COOLDOWN_FACTOR = 0.5F;
    private static final int GLORIOUS_MONOLITH_WEIGHT_FACTOR = 2;
    private static final int RAIN_HEADROOM = 8;

    private final int color;
    private final int warmupTicks;
    private final float defaultCooldownSeconds;
    private final float initialCooldownSeconds;
    private final int weight;
    private final int durationTicks;
    private final boolean enabled;

    public static Vector3f rgb(int color) {
        return new Vector3f(
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F);
    }

    AESpellType(int color, int warmupTicks, float defaultCooldownSeconds,
                float initialCooldownSeconds, int weight, int durationTicks, boolean enabled) {
        this.color = color;
        this.warmupTicks = warmupTicks;
        this.defaultCooldownSeconds = defaultCooldownSeconds;
        this.initialCooldownSeconds = initialCooldownSeconds;
        this.weight = weight;
        this.durationTicks = durationTicks;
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

    public float initialCooldownSeconds(AEApostle apostle) {
        if (this == ARROW_RAIN && apostle != null && apostle.isInNether()) {
            return 0.0F;
        }
        return this.initialCooldownSeconds;
    }

    public int weight() {
        return this.weight;
    }

    public int durationTicks() {
        return this.durationTicks;
    }

    public boolean isAllowed() {
        return this.enabled;
    }

    public boolean canCast(AEApostle apostle) {
        if (!this.isAllowed()) {
            return false;
        }
        if (this == ARROW_RAIN) {
            return hasRainRoom(apostle);
        }
        if (this == CORRUPTION) {
            return hasBeamLine(apostle);
        }
        return true;
    }

    private static boolean hasRainRoom(AEApostle apostle) {
        LivingEntity target = apostle.getTarget();
        if (target == null) {
            return false;
        }
        Level level = apostle.level();
        if (level.isClientSide) {
            return true;
        }
        BlockPos base = target.blockPosition();
        for (int i = 1; i <= RAIN_HEADROOM; i++) {
            if (!level.isEmptyBlock(base.above(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasBeamLine(AEApostle apostle) {
        LivingEntity target = apostle.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (apostle.level().isClientSide) {
            return true;
        }
        return apostle.hasLineOfSight(target);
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

    public static double corruptionDamageFactor(AEApostle apostle) {
        return 1.0D + 0.5D * apostle.getPhase().ordinal();
    }

    public int weightOf(AEApostle apostle) {
        if (!this.canCast(apostle)) {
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