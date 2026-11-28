//奴役猪灵

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.Polarice3.Goety.common.entities.neutral.ZPiglinBruteServant;
import com.Polarice3.Goety.utils.MobUtil;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class MonolithServants {
    private static final int SPAWN_INTERVAL = 200;
    private static final int MIN_SPAWN = 2;
    private static final int MAX_SPAWN = 6;
    private static final double RANGE = 16.0D;
    private static final int CAP = 8;
    private static final Enchantment[] AXE_ENCHANTS = {
            Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS,
            Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT, Enchantments.MOB_LOOTING,
            Enchantments.UNBREAKING
    };

    private MonolithServants() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % SPAWN_INTERVAL != 0) {
            return;
        }

        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof AbstractObsidianMonolith monolith)) {
                continue;
            }
            if (monolith.isRemoved() || !(monolith.getTrueOwner() instanceof AEApostle apostle)) {
                continue;
            }
            if (!monolith.isAlive() || monolith.getTarget() == null) {
                continue;
            }
            spawnBrutes(level, monolith, apostle);
            rallyPiglins(level, monolith, apostle);
        }
    }

    private static void spawnBrutes(ServerLevel level, AbstractObsidianMonolith monolith, AEApostle apostle) {
        List<ZPiglinBruteServant> existing = level.getEntitiesOfClass(ZPiglinBruteServant.class,
                monolith.getBoundingBox().inflate(RANGE),
                servant -> servant.isAlive() && servant.getTrueOwner() == apostle);
        if (existing.size() >= CAP) {
            return;
        }

        int count = MIN_SPAWN + level.random.nextInt(MAX_SPAWN - MIN_SPAWN + 1);
        for (int i = 0; i < count; ++i) {
            if (existing.size() >= CAP) {
                return;
            }
            BlockPos pos = findSpot(level, monolith.blockPosition());
            if (pos == null) {
                continue;
            }
            ZPiglinBruteServant brute = new ZPiglinBruteServant(ModEntityType.ZPIGLIN_BRUTE_SERVANT.get(), level);
            brute.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                    level.random.nextFloat() * 360.0F, 0.0F);
            brute.setTrueOwner(apostle);
            brute.setLimitedLife(MobUtil.getSummonLifespan(level));
            equipBrute(brute, level.random);
            brute.setTarget(monolith.getTarget());
            level.addFreshEntity(brute);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, brute.getX(), brute.getY() + 1.0D, brute.getZ(),
                    12, 0.3D, 0.4D, 0.3D, 0.02D);
            existing.add(brute);
        }
    }

    private static void equipBrute(ZPiglinBruteServant brute, RandomSource random) {
        ItemStack axe = new ItemStack(Items.GOLDEN_AXE);

        int rolls = 1 + random.nextInt(2);
        for (int i = 0; i < rolls; ++i) {
            Enchantment enchantment = AXE_ENCHANTS[random.nextInt(AXE_ENCHANTS.length)];
            int level = 1 + random.nextInt(enchantment.getMaxLevel());
            axe.enchant(enchantment, level);
        }

        brute.setItemSlot(EquipmentSlot.MAINHAND, axe);
        brute.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private static void rallyPiglins(ServerLevel level, AbstractObsidianMonolith monolith, AEApostle apostle) {
        List<Mob> nearby = level.getEntitiesOfClass(Mob.class,
                monolith.getBoundingBox().inflate(RANGE),
                mob -> (mob instanceof ZombifiedPiglin || mob instanceof Piglin) && mob.isAlive());
        for (Mob piglin : nearby) {
            if (piglin.getTarget() == null || !piglin.getTarget().isAlive()) {
                piglin.setTarget(apostle.getTarget());
            }
        }
    }

    private static BlockPos findSpot(ServerLevel level, BlockPos center) {
        for (int attempt = 0; attempt < 8; ++attempt) {
            int dx = level.random.nextInt(13) - 6;
            int dz = level.random.nextInt(13) - 6;
            BlockPos base = center.offset(dx, 0, dz);
            for (int dy = 2; dy >= -4; --dy) {
                BlockPos pos = base.offset(0, dy, 0);
                if (!level.getBlockState(pos.below()).isAir()
                        && level.getBlockState(pos).isAir()
                        && level.getBlockState(pos.above()).isAir()) {
                    return pos;
                }
            }
        }
        return null;
    }
}