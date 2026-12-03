package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.combat.TrueDamage;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class TrueDamageHooks {

    private TrueDamageHooks() {
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof AEApostle apostle && apostle.isAlive()) {
            TrueDamage.onDamage(apostle, victim, event.getSource());
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        LivingEntity healed = event.getEntity();
        if (healed.level().isClientSide() || !(healed.level() instanceof ServerLevel level)) {
            return;
        }
        List<AEApostle> apostles = level.getEntitiesOfClass(AEApostle.class,
                healed.getBoundingBox().inflate(TrueDamage.ENGAGE_RADIUS),
                LivingEntity::isAlive);
        for (AEApostle apostle : apostles) {
            TrueDamage.onHeal(apostle, healed, event.getAmount());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        List<AEApostle> apostles = level.getEntitiesOfClass(AEApostle.class,
                dead.getBoundingBox().inflate(TrueDamage.ENGAGE_RADIUS),
                LivingEntity::isAlive);
        for (AEApostle apostle : apostles) {
            TrueDamage.forget(apostle, dead.getUUID());
        }
    }
}