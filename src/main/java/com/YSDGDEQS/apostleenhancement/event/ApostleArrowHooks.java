//牢使徒箭矢的命中相关

package com.YSDGDEQS.apostleenhancement.event;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.ApostleArrows;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseAbilities;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class ApostleArrowHooks {

    private ApostleArrowHooks() {
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        if (arrow.level().isClientSide()) {
            return;
        }
        if (!(arrow.getOwner() instanceof AEApostle apostle)) {
            return;
        }
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            return;
        }
        if (!(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        double base = arrow.getBaseDamage();
        arrow.setBaseDamage(base * ApostleArrows.prepareImpact(apostle, target));
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!(arrow.getOwner() instanceof AEApostle apostle)) {
            return;
        }
        LivingEntity target = event.getEntity();
        ApostleArrows.afterImpact(apostle, target);

        AEApostlePhase current = apostle.getPhase();
        PhaseAbilities.of(current).onArrowHit(apostle, target);

        for (AEApostlePhase phase : AEApostlePhase.values()) {
            if (phase.ordinal() >= current.ordinal()) {
                break;
            }
            PhaseAbility ability = PhaseAbilities.of(phase);
            if (ability.inheritsArrowHit()) {
                ability.onArrowHit(apostle, target);
            }
        }
    }
}