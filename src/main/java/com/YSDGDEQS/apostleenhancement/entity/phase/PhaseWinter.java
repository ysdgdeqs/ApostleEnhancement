//冷酷寒冬效果

package com.YSDGDEQS.apostleenhancement.entity.phase;

import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.*;

public class PhaseWinter implements PhaseAbility {

    private static final int FREEZE_INTERVAL = 40;
    private static final int FREEZE_RADIUS = 32;
    private static final int FREEZE_DEPTH = 8;
    private static final int FREEZE_STEP = 2;
    private static final int FREEZE_MAX_PER_PASS = 8;
    private static final int SNOW_INTERVAL = 20;
    private static final int SNOW_RADIUS = 32;
    private static final int SNOW_TRIES = 48;
    private static final int SNOW_HEIGHT = 8;

    private static final int JUMP_INTERVAL = 20;
    private static final double JUMP_RADIUS = 15.0D;
    private static final UUID JUMP_UUID = UUID.fromString("5c1d7a3e-9f42-4b8a-8d51-2e6c7f0b9a13");
    private static final AttributeModifier JUMP_MODIFIER = new AttributeModifier(JUMP_UUID,
            "ae_winter_jump", -0.9D, AttributeModifier.Operation.MULTIPLY_TOTAL);

    private static final Set<UUID> SLOWED = new HashSet<>();

    @Override
    public void onTick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        if (!apostle.isInNether() && apostle.tickCount % FREEZE_INTERVAL == 0) {
            freezeWater(level, apostle);
        }
        if (apostle.tickCount % JUMP_INTERVAL == 0) {
            suppressJump(level, apostle);
        }
        if (apostle.tickCount % SNOW_INTERVAL == 0) {
            snowfall(level, apostle);
        }
    }

    @Override
    public void inheritedTick(AEApostle apostle) {
        if (!(apostle.level() instanceof ServerLevel level)) {
            return;
        }
        if (apostle.tickCount % JUMP_INTERVAL == 0) {
            suppressJump(level, apostle);
        }
    }

    @Override
    public void onExit(AEApostle apostle) {
        clearJumpSuppression(apostle);
    }

    private static void freezeWater(ServerLevel level, AEApostle apostle) {
        BlockPos center = apostle.blockPosition();
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -FREEZE_RADIUS; dx <= FREEZE_RADIUS; dx += FREEZE_STEP) {
            for (int dz = -FREEZE_RADIUS; dz <= FREEZE_RADIUS; dz += FREEZE_STEP) {
                for (int dy = -FREEZE_DEPTH; dy <= FREEZE_DEPTH; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    FluidState fluid = state.getFluidState();
                    if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
                        candidates.add(pos);
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        Collections.shuffle(candidates, new Random(level.random.nextLong()));
        int changed = 0;
        for (BlockPos pos : candidates) {
            if (changed >= FREEZE_MAX_PER_PASS) {
                break;
            }
            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    3, 0.25D, 0.1D, 0.25D, 0.01D);
            ++changed;
        }
    }

    private static void snowfall(ServerLevel level, AEApostle apostle) {
        RandomSource random = level.getRandom();
        BlockPos origin = apostle.blockPosition();
        int span = SNOW_RADIUS * 2 + 1;

        for (int i = 0; i < SNOW_TRIES; i++) {
            BlockPos pos = origin.offset(
                    random.nextInt(span) - SNOW_RADIUS,
                    random.nextInt(SNOW_HEIGHT * 2 + 1) - SNOW_HEIGHT,
                    random.nextInt(span) - SNOW_RADIUS);
            if (!level.isLoaded(pos)) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.SNOW) || !state.canBeReplaced()) {
                continue;
            }
            if (!level.getFluidState(pos).isEmpty()) {
                continue;
            }

            BlockPos below = pos.below();
            BlockState floor = level.getBlockState(below);
            if (!floor.isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            if (floor.is(Blocks.ICE) || floor.is(Blocks.PACKED_ICE) || floor.is(Blocks.BLUE_ICE)) {
                continue;
            }

            BlockState snow = Blocks.SNOW.defaultBlockState();
            if (snow.canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, snow);
            }
        }
    }

    private static void suppressJump(ServerLevel level, AEApostle apostle) {
        Set<UUID> current = new HashSet<>();
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                apostle.getBoundingBox().inflate(JUMP_RADIUS),
                entity -> entity != apostle
                        && entity.isAlive()
                        && !PhaseSupport.isOwnedBy(entity, apostle)
                        && !PhaseSupport.isImmune(entity));
        for (LivingEntity entity : nearby) {
            AttributeInstance jump = entity.getAttribute(Attributes.JUMP_STRENGTH);
            if (jump == null) {
                continue;
            }
            if (jump.getModifier(JUMP_UUID) == null) {
                jump.addTransientModifier(JUMP_MODIFIER);
            }
            current.add(entity.getUUID());
        }
        for (UUID id : new ArrayList<>(SLOWED)) {
            if (current.contains(id)) {
                continue;
            }
            if (level.getEntity(id) instanceof LivingEntity living) {
                AttributeInstance jump = living.getAttribute(Attributes.JUMP_STRENGTH);
                if (jump != null) {
                    jump.removeModifier(JUMP_UUID);
                }
            }
            SLOWED.remove(id);
        }
        SLOWED.addAll(current);
    }

    public static void clearJumpSuppression(AEApostle apostle) {
        if (apostle.level() instanceof ServerLevel level) {
            for (UUID id : new ArrayList<>(SLOWED)) {
                if (level.getEntity(id) instanceof LivingEntity living) {
                    AttributeInstance jump = living.getAttribute(Attributes.JUMP_STRENGTH);
                    if (jump != null) {
                        jump.removeModifier(JUMP_UUID);
                    }
                }
            }
        }
        SLOWED.clear();
    }
}