//使徒法术的实际执行

package com.YSDGDEQS.apostleenhancement.entity.spell;

import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.MagmaCubeServant;
import com.Polarice3.Goety.common.entities.hostile.servants.Damned;
import com.Polarice3.Goety.common.entities.hostile.servants.Inferno;
import com.Polarice3.Goety.common.entities.hostile.servants.Malghast;
import com.Polarice3.Goety.common.entities.hostile.servants.ObsidianMonolith;
import com.Polarice3.Goety.common.entities.neutral.BurningHoglin;
import com.Polarice3.Goety.common.entities.projectiles.*;
import com.Polarice3.Goety.init.ModSounds;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.AECorruptedBeam;
import com.YSDGDEQS.apostleenhancement.entity.ApostleArrows;
import com.YSDGDEQS.apostleenhancement.entity.phase.PhaseSupport;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AESpellCaster {

    private static final int DAMNED_LIFE = 1200;
    private static final int BOAR_LIFE = 400;
    private static final int INFERNO_LIFE = 1200;
    private static final int MALGHAST_LIFE = 1200;
    private static final int ICE_BOUQUETS = 3;
    private static final int ICE_LIFE = 300;
    private static final int ICE_FROZEN_TICKS = 300;
    private static final float ICE_AREA_RADIUS = 4.0F;
    private static final float ICE_AREA_DAMAGE = 16.0F;
    private static final float ICE_EXTRA_DAMAGE = 8.0F;
    private static final double FROST_RADIUS = 4.0D;
    private static final float FROST_DAMAGE = 50.0F;
    private static final int MAGMA_CUBE_LIFE = 1200;
    private static final double SKULL_POWER_SCALE = 4.0D;
    private static final double SKULL_LAUNCH_SPEED = 1.05D;
    private static final Map<UUID, Boolean> MAGMA_BOMBS = new HashMap<>();
    private static final UUID MONOLITH_HEALTH_UUID = UUID.fromString("6d1f2c48-9b0e-4d6a-9a37-26f0d5c4a1b3");
    private static final double MONOLITH_HEALTH_BASE = 0.30D;
    private static final double MONOLITH_HEALTH_PER_PHASE = 0.15D;
    private static final int RAIN_MAX_HEIGHT = 15;
    private static final double RAIN_SPREAD = 4.0D;
    private static final float RAIN_VELOCITY = 1.0F;
    private static final int RAIN_GREEN = 0x3BE07A;
    private static final float RAIN_DAMAGE = 60.0F;

    private AESpellCaster() {
    }

    public static void cast(AEApostle apostle, AESpellType type, LivingEntity target) {
        switch (type) {
            case MONOLITH -> castMonoliths(apostle);
            case HELLFIRE -> {
                if (apostle.getPhase() == AEApostlePhase.WINTER) {
                    castIceFire(apostle, target);
                } else {
                    castHellfire(apostle, target);
                }
            }
            case BOAR -> castBoar(apostle, target);
            case INFERNO -> castInfernoAndMalghast(apostle, target);
            case MAGMA -> {
                if (apostle.getPhase() == AEApostlePhase.WINTER) {
                    castFrostBomb(apostle, target);
                } else {
                    castMagmaBomb(apostle, target);
                }
            }
            case WITHER -> castWitherVolley(apostle, target);
        }
    }

    private static void castMonoliths(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        int count = 2 + apostle.getRandom().nextInt(3);
        if (apostle.getPhase().ordinal() >= AEApostlePhase.GLORIOUS.ordinal()) {
            count *= 2;
        }

        double baseAngle = apostle.getRandom().nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < count; i++) {
            double angle = baseAngle + Math.PI * 2.0D * i / count;
            double radius = 6.0D + apostle.getRandom().nextDouble() * 10.0D;
            double x = apostle.getX() + Math.cos(angle) * radius;
            double z = apostle.getZ() + Math.sin(angle) * radius;
            BlockPos pos = findGround(level, BlockPos.containing(x, apostle.getY(), z));

            ObsidianMonolith monolith = new ObsidianMonolith(ModEntityType.OBSIDIAN_MONOLITH.get(), level);
            monolith.setPos(x, pos.getY(), z);
            monolith.setTrueOwner(apostle);
            finalizeSummon(level, monolith);
            applyMonolithHealth(apostle, monolith);
            level.addFreshEntity(monolith);
        }
    }

    private static void castHellfire(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        double dx = target.getX() - apostle.getX();
        double dy = target.getY(0.5D) - apostle.getY(0.5D);
        double dz = target.getZ() - apostle.getZ();

        HellBlast blast = new HellBlast(apostle, dx, dy, dz, level);
        blast.setDamage(30.0F);
        blast.setRadius(5.0F);
        blast.setPos(blast.getX(), apostle.getY(0.5D), blast.getZ());
        level.addFreshEntity(blast);
        level.levelEvent(null, 1016, apostle.blockPosition(), 0);

        igniteCross(level, target, apostle);
        summonDamned(apostle, target, apostle.isInNether() ? 3 : 1);
    }

    private static void castIceFire(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        for (int i = 0; i < ICE_BOUQUETS; i++) {
            double angle = Math.PI * 2.0D * i / ICE_BOUQUETS;
            double x = target.getX() + Math.cos(angle) * 1.2D;
            double z = target.getZ() + Math.sin(angle) * 1.2D;

            IceBouquet bouquet = new IceBouquet(level, x, target.getY(), z, apostle);
            bouquet.setExtraDamage(ICE_EXTRA_DAMAGE);
            bouquet.setLifeSpan(ICE_LIFE);
            level.addFreshEntity(bouquet);
        }

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                target.getBoundingBox().inflate(ICE_AREA_RADIUS),
                entity -> entity != apostle && entity.isAlive() && !PhaseSupport.isOwnedBy(entity, apostle))) {
            entity.clearFire();
            entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), ICE_FROZEN_TICKS));
            entity.hurt(apostle.damageSources().freeze(), ICE_AREA_DAMAGE);
        }

        level.sendParticles(ParticleTypes.SNOWFLAKE,
                target.getX(), target.getY() + 0.5D, target.getZ(),
                40, 1.5D, 0.5D, 1.5D, 0.02D);
    }

    private static void igniteCross(ServerLevel level, LivingEntity target, AEApostle apostle) {
        BlockPos center = target.blockPosition();
        int[][] offsets = {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};

        for (int[] offset : offsets) {
            BlockPos pos = findGround(level, center.offset(offset[0], 0, offset[1]));
            Hellfire fire = new Hellfire(level, Vec3.atBottomCenterOf(pos), apostle);
            level.addFreshEntity(fire);
        }
    }

    private static void applyMonolithHealth(AEApostle apostle, ObsidianMonolith monolith) {
        double bonus = monolithHealthBonus(apostle);
        if (bonus <= 0.0D) {
            return;
        }
        var attribute = monolith.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        attribute.addPermanentModifier(new AttributeModifier(MONOLITH_HEALTH_UUID,
                "Apostle monolith health", bonus, AttributeModifier.Operation.MULTIPLY_BASE));
        monolith.setHealth(monolith.getMaxHealth());
    }

    private static double monolithHealthBonus(AEApostle apostle) {
        int phase = apostle.getPhase().ordinal();
        int start = AEApostlePhase.TERRIBLE.ordinal();
        if (phase < start) {
            return 0.0D;
        }
        return MONOLITH_HEALTH_BASE + MONOLITH_HEALTH_PER_PHASE * (phase - start);
    }

    private static BlockPos findGround(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 4; i++) {
            if (!level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())) {
                return pos.above();
            }
            pos = pos.below();
        }
        return pos.above();
    }

    private static void summonDamned(AEApostle apostle, LivingEntity target, int count) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count + apostle.getRandom().nextDouble() * 0.6D;
            double radius = 2.0D + apostle.getRandom().nextDouble() * 2.0D;
            double x = target.getX() + Math.cos(angle) * radius;
            double z = target.getZ() + Math.sin(angle) * radius;

            Damned damned = new Damned(ModEntityType.DAMNED.get(), level);
            damned.setPos(x, target.getY(), z);
            damned.setTrueOwner(apostle);
            damned.setLimitedLife(DAMNED_LIFE);
            finalizeSummon(level, damned);
            level.addFreshEntity(damned);
        }
    }

    //还有谁想被猪拱？
    private static void castBoar(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        int count = apostle.isInNether() ? 3 : 1;
        if (apostle.getPhase() == AEApostlePhase.GLORIOUS) {
            count *= 2;
        }

        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count + apostle.getRandom().nextDouble() * 0.5D;
            double radius = 2.0D + apostle.getRandom().nextDouble() * 1.5D;
            double x = apostle.getX() + Math.cos(angle) * radius;
            double z = apostle.getZ() + Math.sin(angle) * radius;
            BlockPos pos = findGround(level, BlockPos.containing(x, apostle.getY(), z));

            BurningHoglin boar = new BurningHoglin(ModEntityType.BURNING_HOGLIN.get(), level);
            boar.setPos(x, pos.getY(), z);
            boar.setTrueOwner(apostle);
            boar.setLimitedLife(BOAR_LIFE);
            finalizeSummon(level, boar);
            boar.setTarget(target);
            level.addFreshEntity(boar);
        }
    }

    private static void castInfernoAndMalghast(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        boolean nether = apostle.isInNether();
        int infernos = nether ? 3 : 2;
        int malghasts = nether ? 5 : 3;

        for (int i = 0; i < infernos; i++) {
            double angle = Math.PI * 2.0D * i / infernos;
            double radius = 3.0D + apostle.getRandom().nextDouble() * 3.0D;

            if (apostle.getPhase() == AEApostlePhase.WINTER) {
                double x = target.getX() + Math.cos(angle) * radius;
                double z = target.getZ() + Math.sin(angle) * radius;
                IceBouquet bouquet = new IceBouquet(level, x, target.getY(), z, apostle);
                bouquet.setExtraDamage(ICE_EXTRA_DAMAGE);
                bouquet.setLifeSpan(ICE_LIFE);
                level.addFreshEntity(bouquet);
            } else {
                Inferno inferno = new Inferno(ModEntityType.INFERNO.get(), level);
                spawnServant(level, inferno, apostle, angle, radius, INFERNO_LIFE);
                inferno.setUpgraded(true);
                inferno.setTarget(target);
            }
        }

        for (int i = 0; i < malghasts; i++) {
            double angle = Math.PI * 2.0D * i / malghasts + 0.4D;
            double radius = 4.0D + apostle.getRandom().nextDouble() * 3.0D;

            Malghast malghast = new Malghast(ModEntityType.MALGHAST.get(), level);
            spawnServant(level, malghast, apostle, angle, radius, MALGHAST_LIFE);
            malghast.setTarget(target);
        }
    }

    @SuppressWarnings("deprecation")
    private static void finalizeSummon(ServerLevel level, Mob mob) {
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null, null);
    }

    private static void spawnServant(ServerLevel level, Mob servant, AEApostle owner,
                                     double angle, double radius, int lifeTicks) {
        double x = owner.getX() + Math.cos(angle) * radius;
        double z = owner.getZ() + Math.sin(angle) * radius;
        BlockPos pos = findGround(level, BlockPos.containing(x, owner.getY(), z));

        servant.setPos(x, pos.getY(), z);
        if (servant instanceof IOwned owned) {
            owned.setTrueOwner(owner);
            owned.setLimitedLife(lifeTicks);
        }
        finalizeSummon(level, servant);
        level.addFreshEntity(servant);
    }

    private static void castMagmaBomb(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        if (apostle.getPhase() == AEApostlePhase.WINTER) {
            castFrostBomb(apostle, target);
            return;
        }

        Vec3 from = apostle.getEyePosition().subtract(0.0D, 0.3D, 0.0D);
        Lavaball bomb = new Lavaball(level, apostle,
                target.getX() - from.x, target.getY(0.5D) - from.y, target.getZ() - from.z);
        bomb.setPos(from.x, from.y, from.z);
        bomb.setExplosionPower(1);
        bomb.setDangerous(false);
        MAGMA_BOMBS.put(bomb.getUUID(), true);
        level.addFreshEntity(bomb);
    }

    private static void castFrostBomb(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = target.position();
        freezeAt(level, apostle, pos);
        spawnIceBouquets(level, apostle, pos);
    }

    private static void spawnIceBouquets(ServerLevel level, LivingEntity owner, Vec3 pos) {
        for (int i = 0; i < 3; i++) {
            double angle = Math.PI * 2.0D * i / 3 + level.getRandom().nextDouble() * 0.4D;
            double radius = 1.5D + level.getRandom().nextDouble() * 1.5D;

            IceBouquet bouquet = new IceBouquet(level,
                    pos.x + Math.cos(angle) * radius,
                    pos.y,
                    pos.z + Math.sin(angle) * radius,
                    owner);
            bouquet.setExtraDamage(ICE_EXTRA_DAMAGE);
            bouquet.setLifeSpan(ICE_LIFE);
            level.addFreshEntity(bouquet);
        }
    }

    private static void freezeAt(ServerLevel level, LivingEntity owner, Vec3 pos) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 1.0D, pos.z,
                60, FROST_RADIUS * 0.8D, 1.2D, FROST_RADIUS * 0.8D, 0.05D);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(FROST_RADIUS))) {
            if (target == owner) {
                continue;
            }
            if (target instanceof IOwned owned && owned.getTrueOwner() == owner) {
                continue;
            }

            double distance = target.position().distanceTo(pos);
            float applied = (float) (FROST_DAMAGE * (1.0D - distance / FROST_RADIUS));
            if (applied <= 0.5F) {
                continue;
            }
            target.clearFire();
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 200));
            target.hurt(owner.damageSources().freeze(), applied);
        }
    }

    public static boolean isMagmaBomb(UUID id) {
        return MAGMA_BOMBS.containsKey(id);
    }

    public static void onMagmaBombImpact(Lavaball bomb, Vec3 pos) {
        Boolean main = MAGMA_BOMBS.remove(bomb.getUUID());
        if (main == null || !(bomb.level() instanceof ServerLevel level)) {
            return;
        }

        LivingEntity owner = bomb.getOwner() instanceof LivingEntity living ? living : null;
        if (main) {
            explodeAt(level, owner, pos, 4.0D, 30.0F);
            spawnMagmaCubes(level, owner, pos);
            launchSmallBombs(level, owner, pos);
        } else {
            explodeAt(level, owner, pos, 2.5D, 10.0F);
        }
    }

    private static void explodeAt(ServerLevel level, LivingEntity owner, Vec3 pos, double radius, float damage) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        DamageSource source = level.damageSources().explosion(owner, owner);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(radius))) {
            if (target == owner) {
                continue;
            }
            if (target instanceof IOwned owned && owned.getTrueOwner() == owner) {
                continue;
            }
            double distance = target.position().distanceTo(pos);
            float applied = (float) (damage * (1.0D - distance / radius));
            if (applied > 0.5F) {
                target.hurt(source, applied);
            }
        }
    }

    private static void spawnMagmaCubes(ServerLevel level, LivingEntity owner, Vec3 pos) {
        for (int i = 0; i < 3; i++) {
            int size = i < 2 ? 2 : 4;
            double angle = Math.PI * 2.0D * i / 3 + level.getRandom().nextDouble() * 0.5D;
            double radius = 1.0D + level.getRandom().nextDouble() * 1.5D;
            BlockPos ground = findGround(level, BlockPos.containing(
                    pos.x + Math.cos(angle) * radius, pos.y, pos.z + Math.sin(angle) * radius));

            MagmaCubeServant cube = new MagmaCubeServant(ModEntityType.MAGMA_CUBE_SERVANT.get(), level);
            cube.setSize(size, true);
            cube.setPos(pos.x + Math.cos(angle) * radius, ground.getY(), pos.z + Math.sin(angle) * radius);
            if (owner != null) {
                cube.setTrueOwner(owner);
            }
            cube.setLimitedLife(MAGMA_CUBE_LIFE);
            finalizeSummon(level, cube);
            level.addFreshEntity(cube);
        }
    }

    private static void launchSmallBombs(ServerLevel level, LivingEntity owner, Vec3 pos) {
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI * 0.5D * i + level.getRandom().nextDouble() * 0.4D;
            double dx = Math.cos(angle) * 0.6D;
            double dz = Math.sin(angle) * 0.6D;

            Lavaball small = new Lavaball(level, owner, dx, 0.25D, dz);
            small.setPos(pos.x, pos.y + 0.4D, pos.z);
            small.setExplosionPower(1);
            small.setDangerous(false);
            MAGMA_BOMBS.put(small.getUUID(), false);
            level.addFreshEntity(small);
        }
    }

    public static void castWitherVolley(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 origin = apostle.getEyePosition().subtract(0.0D, 0.3D, 0.0D);
        Vec3 aim = target.getEyePosition().subtract(origin).normalize();

        for (int i = -1; i <= 1; i++) {
            WitherSkull skull = new WitherSkull(level, apostle,
                    aim.x + i * 0.06D, aim.y, aim.z + i * 0.06D);
            skull.setDangerous(true);
            skull.xPower *= SKULL_POWER_SCALE;
            skull.yPower *= SKULL_POWER_SCALE;
            skull.zPower *= SKULL_POWER_SCALE;
            skull.setPos(origin.x + i * 0.6D, origin.y, origin.z);
            skull.setDeltaMovement(aim.scale(SKULL_LAUNCH_SPEED));
            level.addFreshEntity(skull);
        }
    }

    public static void castArrowRain(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 aim = target.position();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(aim.x, aim.y + 1.5D, aim.z);
        int climbed = 0;
        while (cursor.getY() < level.getMaxBuildHeight() && level.isEmptyBlock(cursor) && climbed < RAIN_MAX_HEIGHT) {
            cursor.move(0, 1, 0);
            climbed++;
        }
        Vec3 center = cursor.getCenter();

        Vec3 spawn = center.add(
                level.random.nextFloat() * RAIN_SPREAD * 2.0D - RAIN_SPREAD,
                level.random.nextFloat() * 4.0D - 2.0D,
                level.random.nextFloat() * RAIN_SPREAD * 2.0D - RAIN_SPREAD);

        int tries = 0;
        while (tries < 6 && !level.isEmptyBlock(BlockPos.containing(spawn))
                && level.getFluidState(BlockPos.containing(spawn)).isEmpty()) {
            tries++;
            spawn = center.add(
                    level.random.nextFloat() * RAIN_SPREAD * 2.0D - RAIN_SPREAD,
                    level.random.nextFloat() * 4.0D - 2.0D,
                    level.random.nextFloat() * RAIN_SPREAD * 2.0D - RAIN_SPREAD);
        }
        if (!level.isEmptyBlock(BlockPos.containing(spawn)) && level.getFluidState(BlockPos.containing(spawn)).isEmpty()) {
            spawn = center;
        }

        level.sendParticles(new DustParticleOptions(AESpellType.rgb(RAIN_GREEN), 1.0F),
                spawn.x, spawn.y, spawn.z, 1, 0.2D, 0.2D, 0.2D, 0.01D);

        RainArrow arrow = new RainArrow(level, apostle);
        arrow.setPos(spawn.x, spawn.y, spawn.z);

        Vec3 dir = aim.subtract(spawn);
        float randomness = 20.0F + level.random.nextFloat() * 10.0F;
        if (level.random.nextFloat() < 0.25F) {
            randomness = level.random.nextFloat();
        }
        arrow.shoot(dir.x, dir.y, dir.z, RAIN_VELOCITY + 1.5F * level.random.nextFloat(), randomness);

        ApostleArrows.applyEffectsTo(apostle, arrow);
        arrow.setBaseDamage(RAIN_DAMAGE);

        level.addFreshEntity(arrow);
    }

    public static AECorruptedBeam castCorruptionBeam(AEApostle apostle, LivingEntity target) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return null;
        }
        if (target == null || !target.isAlive()) {
            return null;
        }

        apostle.faceTarget(target);

        AECorruptedBeam beam = new AECorruptedBeam(AEEntities.CORRUPTED_BEAM.get(), level);
        beam.setOwner(apostle);
        beam.setPos(apostle.getX(), apostle.getEyeY() - 0.2D, apostle.getZ());
        beam.setYRot(apostle.getYRot());
        beam.setXRot(apostle.getXRot());
        beam.setTargetId(target.getId());
        level.addFreshEntity(beam);

        Vec3 eye = apostle.getEyePosition();
        level.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.5F),
                eye.x, eye.y, eye.z, 24, 0.4D, 0.4D, 0.4D, 0.05D);
        apostle.playSound(ModSounds.CORRUPT_BEAM_START.get(), 2.0F, 1.0F);
        return beam;
    }
}