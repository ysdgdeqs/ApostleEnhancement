package com.YSDGDEQS.apostleenhancement.combat;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.registry.AEDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;

public final class TrueDamage {

    public static final float BASE_RATIO = 0.01F;
    public static final float RATIO_PER_STACK = 0.01F;
    public static final int MAX_STACKS = 9;
    public static final float HEAL_PER_STACK = 50.0F;
    public static final float MAX_SINGLE_RATIO = 0.02F;
    public static final int COOLDOWN_TICKS = 10;
    public static final double ENGAGE_RADIUS = 64.0D;
    public static final int FORGET_TICKS = 100;

    private TrueDamage() {
    }

    public static final class Entry {
        public float healed;
        public int stacks;
        public int lastHitTick = -1000;
        public int lastSeenTick;
    }

    public static float ratioOf(Entry entry) {
        return BASE_RATIO + RATIO_PER_STACK * Math.min(entry.stacks, MAX_STACKS);
    }

    public static void onDamage(AEApostle apostle, LivingEntity target, DamageSource source) {
        if (target.level().isClientSide() || source.is(AEDamageTypes.TRUE_DAMAGE)) {
            return;
        }
        if (target == apostle || !target.isAlive()) {
            return;
        }
        if (apostle.distanceToSqr(target) > ENGAGE_RADIUS * ENGAGE_RADIUS) {
            return;
        }

        Map<UUID, Entry> entries = apostle.trueDamageEntries();
        Entry entry = entries.computeIfAbsent(target.getUUID(), id -> new Entry());
        entry.lastSeenTick = apostle.tickCount;
        if (apostle.tickCount - entry.lastHitTick < COOLDOWN_TICKS) {
            return;
        }
        entry.lastHitTick = apostle.tickCount;

        float maxHealth = target.getMaxHealth();
        float extra = Math.min(maxHealth * ratioOf(entry), maxHealth * MAX_SINGLE_RATIO);
        if (extra <= 0.0F) {
            return;
        }
        target.hurt(AEDamageTypes.trueDamage(target.level(), apostle), extra);
    }

    public static void onHeal(AEApostle apostle, LivingEntity healed, float amount) {
        if (amount <= 0.0F || healed.level().isClientSide()) {
            return;
        }
        Map<UUID, Entry> entries = apostle.trueDamageEntries();
        Entry entry = entries.get(healed.getUUID());
        if (entry == null && healed != apostle.getTarget()) {
            return;
        }
        if (apostle.distanceToSqr(healed) > ENGAGE_RADIUS * ENGAGE_RADIUS) {
            return;
        }
        if (entry == null) {
            entry = new Entry();
            entries.put(healed.getUUID(), entry);
        }
        entry.lastSeenTick = apostle.tickCount;
        entry.healed += amount;
        while (entry.healed >= HEAL_PER_STACK && entry.stacks < MAX_STACKS) {
            entry.healed -= HEAL_PER_STACK;
            entry.stacks++;
        }
    }

    public static void forget(AEApostle apostle, UUID targetId) {
        apostle.trueDamageEntries().remove(targetId);
    }

    public static void prune(AEApostle apostle) {
        apostle.trueDamageEntries().entrySet()
                .removeIf(entry -> apostle.tickCount - entry.getValue().lastSeenTick > FORGET_TICKS);
    }
}