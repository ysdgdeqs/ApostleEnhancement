package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.util.SummonApostle;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.network.AENetwork;
import com.YSDGDEQS.apostleenhancement.network.RitualBarPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class RitualBarManager {
    public static final int SUMMON_DURATION = 450;

    private static final double TRACK_RADIUS = 64.0D;
    private static final Map<UUID, Ritual> RITUALS = new HashMap<>();

    private RitualBarManager() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity().getType() != ModEntityType.SUMMON_APOSTLE.get()) {
            return;
        }
        SummonApostle summon = (SummonApostle) event.getEntity();
        if (RITUALS.containsKey(summon.getUUID())) {
            return;
        }
        ServerBossEvent bar = new ServerBossEvent(
                Component.literal(ApostleEnhancement.RITUAL_BAR_NAME),
                BossEvent.BossBarColor.RED,
                BossEvent.BossBarOverlay.PROGRESS);
        bar.setDarkenScreen(false);
        bar.setCreateWorldFog(false);
        bar.setProgress(0.0F);
        bar.setVisible(true);
        RITUALS.put(summon.getUUID(), new Ritual(summon, level, bar));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RITUALS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Ritual>> iterator = RITUALS.entrySet().iterator();
        while (iterator.hasNext()) {
            Ritual ritual = iterator.next().getValue();
            SummonApostle summon = ritual.summon;
            if (summon.isRemoved() || !summon.isAlive() || summon.level() != ritual.level) {
                ritual.close();
                iterator.remove();
                continue;
            }
            ritual.age++;
            ritual.bar.setProgress(Mth.clamp(summon.tickCount / (float) SUMMON_DURATION, 0.0F, 1.0F));
            if (ritual.age % 10 == 0) {
                updatePlayers(ritual, ritual.age % 100 == 0);
            }
        }
    }

    private static void updatePlayers(Ritual ritual, boolean resend) {
        SummonApostle summon = ritual.summon;
        for (ServerPlayer player : ritual.level.players()) {
            boolean near = player.distanceToSqr(summon) <= TRACK_RADIUS * TRACK_RADIUS;
            boolean tracked = ritual.bar.getPlayers().contains(player);
            if (near && !tracked) {
                ritual.bar.addPlayer(player);
                sendMarker(player, ritual.bar);
            } else if (!near && tracked) {
                ritual.bar.removePlayer(player);
            } else if (near && resend) {
                sendMarker(player, ritual.bar);
            }
        }
    }

    private static void sendMarker(ServerPlayer player, ServerBossEvent bar) {
        AENetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualBarPacket(bar.getId()));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RITUALS.values().forEach(Ritual::close);
        RITUALS.clear();
    }

    private static final class Ritual {
        private final SummonApostle summon;
        private final ServerLevel level;
        private final ServerBossEvent bar;
        private int age;

        private Ritual(SummonApostle summon, ServerLevel level, ServerBossEvent bar) {
            this.summon = summon;
            this.level = level;
            this.bar = bar;
        }

        private void close() {
            this.bar.setVisible(false);
            this.bar.removeAllPlayers();
        }
    }
}