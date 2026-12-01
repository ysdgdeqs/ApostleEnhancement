//天气预报使徒t几？

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class WeatherController {

    private static final int SCAN_INTERVAL = 20;
    private static final int WEATHER_LENGTH = 6000;
    private static final Map<ResourceKey<Level>, AEApostlePhase> CACHE = new HashMap<>();

    private WeatherController() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimensionType().hasSkyLight()) {
            return;
        }

        ResourceKey<Level> key = level.dimension();
        if (level.getGameTime() % SCAN_INTERVAL == 0L) {
            AEApostlePhase phase = strongestPresence(level);
            if (phase == null) {
                CACHE.remove(key);
            } else {
                CACHE.put(key, phase);
            }
        }

        AEApostlePhase phase = CACHE.get(key);
        if (phase == null) {
            return;
        }

        boolean storm = phase.ordinal() < AEApostlePhase.PYRE.ordinal();
        if (storm) {
            if (!level.isRaining() || !level.isThundering()) {
                level.setWeatherParameters(0, WEATHER_LENGTH, true, true);
            }
        } else if (level.isRaining() || level.isThundering()) {
            level.setWeatherParameters(WEATHER_LENGTH, 0, false, false);
        }
    }

    private static AEApostlePhase strongestPresence(ServerLevel level) {
        boolean ritual = false;
        AEApostlePhase strongest = null;

        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof AEApostle apostle) {
                if (apostle instanceof AEApostleServant) {
                    continue;
                }
                AEApostlePhase phase = apostle.getPhase();
                if (strongest == null || phase.ordinal() > strongest.ordinal()) {
                    strongest = phase;
                }
            } else if (entity.getType() == ModEntityType.SUMMON_APOSTLE.get()) {
                ritual = true;
            }
        }

        if (strongest == null && ritual) {
            return AEApostlePhase.FAMINE;
        }
        return strongest;
    }
}