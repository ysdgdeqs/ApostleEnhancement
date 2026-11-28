//使徒法术的命中相关

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.projectiles.Lavaball;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.spell.AESpellCaster;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class SpellProjectileHooks {

    private static final int WITHER_TICKS = 200;
    private static final int WITHER_AMPLIFIER = 1;

    private SpellProjectileHooks() {
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof Lavaball bomb)) {
            return;
        }
        if (bomb.level().isClientSide()) {
            return;
        }
        if (!(bomb.getOwner() instanceof AEApostle)) {
            return;
        }
        if (!AESpellCaster.isMagmaBomb(bomb.getUUID())) {
            return;
        }
        AESpellCaster.onMagmaBombImpact(bomb, event.getRayTraceResult().getLocation());
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof WitherSkull skull)) {
            return;
        }
        if (!(skull.getOwner() instanceof AEApostle apostle)) {
            return;
        }
        event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, WITHER_AMPLIFIER), apostle);
    }
}