//新使徒替换旧使徒

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.config.AECommonConfig;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class EntityReplacer {

    private static final String APOLLYON_TAG = "isApollyon";
    private static final String OWNER_TAG = "Owner";
    private static final String REVELATION_SERVANT_ID = "revelationfix:apostle_servant";
    private static final long SWAP_DELAY = 2L;
    private static final Set<String> PROTECTED_ENTITY_IDS = Set.of(
            "apollyon_ascension:final_apollyon",
            "apollyon_ascension:terminal_apostle"
    );
    private static final String PROTECTED_NAMESPACE = "apollyon_ascension";
    private static final String APOLLYON_API_METHOD = "allTitlesApostle_1_20_1$isApollyon";
    private static final ResourceLocation TERMINAL_APOSTLE_ID =
            ResourceLocation.fromNamespaceAndPath("apollyon_ascension", "terminal_apostle");
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private EntityReplacer() {
    }

    private static boolean isApollyonBranded(Entity entity) {
        for (Method method : entity.getClass().getMethods()) {
            if (!method.getName().equals(APOLLYON_API_METHOD) || method.getParameterCount() != 0) {
                continue;
            }
            try {
                Object result = method.invoke(entity);
                return result instanceof Boolean value && value;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private static boolean isApollyonEndArena(ServerLevel server) {
        return server.dimension() == Level.END
                && ForgeRegistries.ENTITY_TYPES.getValue(TERMINAL_APOSTLE_ID) != null;
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof Apostle) || entity instanceof AEApostle) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel server)) {
            return;
        }
        if (isProtected(entity)) {
            return;
        }
        if (isApollyonBranded(entity)) {
            return;
        }
        if (isApollyonEndArena(server)) {
            return;
        }
        boolean servant = isRevelationServant(entity);
        if (servant && !AECommonConfig.replaceRevelationServants()) {
            return;
        }
        if (servant) {
            PENDING.put(entity.getUUID(),
                    new Pending(server.dimension(), server.getGameTime() + SWAP_DELAY));
            return;
        }
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        if (tag.getBoolean(APOLLYON_TAG)) {
            return;
        }
        event.setCanceled(true);
        replace(entity, server, tag, false);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }
        if (!(event.level instanceof ServerLevel server)) {
            return;
        }
        long now = server.getGameTime();
        Iterator<Map.Entry<UUID, Pending>> iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Pending> entry = iterator.next();
            Pending pending = entry.getValue();
            if (!pending.dimension().equals(server.dimension()) || now < pending.dueTick()) {
                continue;
            }
            iterator.remove();
            Entity entity = server.getEntity(entry.getKey());
            if (!(entity instanceof Apostle) || entity instanceof AEApostle || entity.isRemoved()) {
                continue;
            }
            if (isApollyonBranded(entity)) {
                continue;
            }
            if (isApollyonEndArena(server)) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            entity.saveWithoutId(tag);
            if (tag.getBoolean(APOLLYON_TAG)) {
                continue;
            }
            replace(entity, server, tag, true);
        }
    }

    private static boolean isProtected(Entity entity) {
        ResourceLocation id = EntityType.getKey(entity.getType());
        return PROTECTED_ENTITY_IDS.contains(id.toString())
                || id.getNamespace().equals(PROTECTED_NAMESPACE)
                || id.getNamespace().equals("goety_revelation_apotheosis");
    }

    private static void replace(Entity entity, ServerLevel server, CompoundTag tag, boolean servant) {
        UUID owner = servant && tag.contains(OWNER_TAG)
                ? NbtUtils.loadUUID(Objects.requireNonNull(tag.get(OWNER_TAG)))
                : null;
        EntityType<? extends AEApostle> type = servant
                ? AEEntities.APOSTLE_SERVANT.get()
                : AEEntities.APOSTLE.get();
        AEApostle replacement = type.create(server);
        if (replacement == null) {
            return;
        }
        replacement.moveTo(entity.getX(), entity.getY(), entity.getZ(),
                entity.getYRot(), entity.getXRot());
        replacement.setYHeadRot(entity.getYHeadRot());
        Component custom = entity.getCustomName();
        replacement.setBaseName(custom == null ? "" : stripTitle(custom.getString()));
        replacement.setPhase(AEApostlePhase.FAMINE);
        replacement.setTitleNumber(AEApostlePhase.FAMINE.titleId());
        replacement.applyDisplayName();
        if (replacement instanceof AEApostleServant summon) {
            summon.setOwnerUUID(owner);
        }
        server.addFreshEntity(replacement);
        replacement.setHealth(replacement.getMaxHealth());
        entity.discard();
    }

    private static boolean isRevelationServant(Entity entity) {
        return EntityType.getKey(entity.getType()).toString().equals(REVELATION_SERVANT_ID);
    }

    private static String stripTitle(String fullName) {
        String name = fullName;
        for (AEApostlePhase phase : AEApostlePhase.values()) {
            String title = phase.title().getString().trim();
            if (!title.isEmpty() && name.endsWith(title)) {
                name = name.substring(0, name.length() - title.length()).trim();
                break;
            }
        }
        return name;
    }

    private record Pending(ResourceKey<Level> dimension, long dueTick) {
    }
}