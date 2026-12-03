package com.YSDGDEQS.apostleenhancement.registry;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class AEDamageTypes {

    public static final ResourceKey<DamageType> TRUE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, ApostleEnhancement.id("true_damage"));

    private AEDamageTypes() {
    }

    public static DamageSource trueDamage(Level level, Entity attacker) {
        Holder<DamageType> holder = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(TRUE_DAMAGE);
        return new DamageSource(holder, attacker, attacker);
    }
}