//牢亚在场时乖乖让出音响
package com.YSDGDEQS.apostleenhancement.client;

import com.Polarice3.Goety.client.events.ClientEvents;
import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.Polarice3.Goety.init.ModSounds;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID, value = Dist.CLIENT)
public final class ApostleMusicGate {

    private static final String NS_GOETY_REV = "goety_revelation";
    private static final String NS_REVELATIONFIX = "revelationfix";
    private static final double SCAN_RADIUS = 96.0D;

    private static boolean tookOver;

    private ApostleMusicGate() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Apostle apollyon = findApollyon(minecraft);
        if (apollyon == null) {
            tookOver = false;
            return;
        }
        if (tookOver) {
            return;
        }
        tookOver = true;
        takeOver(minecraft, apollyon);
    }

    public static boolean hasApollyon(Minecraft minecraft) {
        return findApollyon(minecraft) != null;
    }

    private static Apostle findApollyon(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return null;
        }
        AABB box = minecraft.player.getBoundingBox().inflate(SCAN_RADIUS);
        if (!minecraft.level.getEntitiesOfClass(Apostle.class, box,
                apostle -> EntityType.getKey(apostle.getType()).getNamespace().equals("apollyon_ascension")).isEmpty()) {
            return null;
        }
        List<Apostle> found = minecraft.level.getEntitiesOfClass(Apostle.class, box,
                apostle -> apostle.isAlive()
                        && !(apostle instanceof AEApostle)
                        && isApollyon(apostle));
        return found.isEmpty() ? null : found.get(0);
    }

    private static boolean isApollyon(Apostle apostle) {
        if (EntityType.getKey(apostle.getType()).getNamespace().equals("apollyon_ascension")) {
            return false;
        }
        for (java.lang.reflect.Method method : apostle.getClass().getMethods()) {
            if (!method.getName().equals("allTitlesApostle_1_20_1$isApollyon")
                    || method.getParameterCount() != 0) {
                continue;
            }
            try {
                Object result = method.invoke(apostle);
                if (result instanceof Boolean value && value) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private static void takeOver(Minecraft minecraft, Apostle apollyon) {
        if (ClientEvents.BOSS_MUSIC != null) {
            minecraft.getSoundManager().stop(ClientEvents.BOSS_MUSIC);
            ClientEvents.BOSS_MUSIC = null;
        }
        SoundEvent theme = apollyonTheme(apollyon);
        if (theme != null) {
            ClientEvents.playBossMusic(theme, ModSounds.BOSS_POST.get(), apollyon);
        }
    }

    private static SoundEvent apollyonTheme(Apostle apollyon) {
        if (!apollyon.level().dimensionType().ultraWarm()) {
            SoundEvent theme = sound(NS_GOETY_REV, "apollyon_theme_overworld");
            return theme != null ? theme : sound(NS_REVELATIONFIX, "apollyon_new_theme");
        }
        if (Boolean.FALSE.equals(newBossMusicEnabled())) {
            SoundEvent legacy = sound(NS_GOETY_REV, "apollyon_theme_nether");
            if (legacy != null) {
                return legacy;
            }
        }
        SoundEvent fresh = sound(NS_REVELATIONFIX, "apollyon_new_nether_theme");
        return fresh != null ? fresh : sound(NS_GOETY_REV, "apollyon_theme_nether");
    }

    private static SoundEvent sound(String namespace, String path) {
        return ForgeRegistries.SOUND_EVENTS.getValue(
                ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static Boolean newBossMusicEnabled() {
        java.nio.file.Path file = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
                .resolve("revelationfix").resolve("revelationfix-client.toml");
        if (!java.nio.file.Files.exists(file)) {
            return null;
        }
        try (java.io.BufferedReader reader = java.nio.file.Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("enableNewBossMusic")) {
                    return trimmed.contains("true");
                }
            }
        } catch (java.io.IOException ignored) {
        }
        return null;
    }
}