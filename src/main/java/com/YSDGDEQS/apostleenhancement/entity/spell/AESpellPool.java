//牢使徒的法术池

package com.YSDGDEQS.apostleenhancement.entity.spell;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

public final class AESpellPool {

    private static final float COOLDOWN_PER_TICK = 0.05F;
    private static final float GLOBAL_COOLDOWN_SECONDS = 3.0F;
    private static final String TAG_COOLDOWNS = "AESpellCooldowns";
    private static final String TAG_GLOBAL = "AESpellGlobal";

    private final float[] cooldowns = new float[AESpellType.values().length];
    private float globalCooldown;

    public void reset(AEApostle apostle) {
        for (AESpellType type : AESpellType.values()) {
            this.cooldowns[type.ordinal()] = type.initialCooldownSeconds(apostle);
        }
        this.globalCooldown = 0.0F;
    }

    public void tick() {
        if (this.globalCooldown > 0.0F) {
            this.globalCooldown = Math.max(0.0F, this.globalCooldown - COOLDOWN_PER_TICK);
        }
        for (int i = 0; i < this.cooldowns.length; i++) {
            if (this.cooldowns[i] > 0.0F) {
                this.cooldowns[i] = Math.max(0.0F, this.cooldowns[i] - COOLDOWN_PER_TICK);
            }
        }
    }

    public float cooldown(AESpellType type) {
        return this.cooldowns[type.ordinal()];
    }

    public float globalCooldown() {
        return this.globalCooldown;
    }

    public void refresh(AESpellType type, AEApostle apostle) {
        this.cooldowns[type.ordinal()] = type.defaultCooldown(apostle);
        this.globalCooldown = GLOBAL_COOLDOWN_SECONDS;
    }

    public void delay(AESpellType type, float seconds) {
        this.cooldowns[type.ordinal()] = Math.max(this.cooldowns[type.ordinal()], seconds);
    }

    public boolean hasAnyAvailable(AEApostle apostle) {
        if (this.globalCooldown > 0.0F) {
            return false;
        }
        for (AESpellType type : AESpellType.values()) {
            if (this.cooldowns[type.ordinal()] <= 0.0F && type.canCast(apostle) && type.weightOf(apostle) > 0) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public AESpellType pick(AEApostle apostle) {
        if (this.globalCooldown > 0.0F) {
            return null;
        }
        AESpellType best = null;
        int bestWeight = Integer.MIN_VALUE;
        int ties = 0;

        for (AESpellType type : AESpellType.values()) {
            if (this.cooldowns[type.ordinal()] > 0.0F || !type.canCast(apostle)) {
                continue;
            }
            int weight = type.weightOf(apostle);
            if (weight <= 0) {
                continue;
            }
            if (weight > bestWeight) {
                best = type;
                bestWeight = weight;
                ties = 1;
            } else if (weight == bestWeight) {
                ties++;
                if (apostle.getRandom().nextInt(ties) == 0) {
                    best = type;
                }
            }
        }
        return best;
    }

    public void save(CompoundTag tag) {
        CompoundTag data = new CompoundTag();
        for (AESpellType type : AESpellType.values()) {
            data.putFloat(type.name(), this.cooldowns[type.ordinal()]);
        }
        tag.put(TAG_COOLDOWNS, data);
        tag.putFloat(TAG_GLOBAL, this.globalCooldown);
    }

    public void load(CompoundTag tag) {
        if (tag.contains(TAG_GLOBAL)) {
            this.globalCooldown = tag.getFloat(TAG_GLOBAL);
        }
        CompoundTag data = tag.contains(TAG_COOLDOWNS) ? tag.getCompound(TAG_COOLDOWNS) : new CompoundTag();
        for (AESpellType type : AESpellType.values()) {
            if (data.contains(type.name())) {
                this.cooldowns[type.ordinal()] = data.getFloat(type.name());
            } else {
                this.cooldowns[type.ordinal()] = type.initialCooldownSeconds();
            }
        }
    }
}