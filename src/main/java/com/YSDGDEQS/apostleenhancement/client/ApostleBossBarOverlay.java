//使徒的新BOSS血条

package com.YSDGDEQS.apostleenhancement.client;

import com.Polarice3.Goety.client.events.BossBarEvent;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.util.SummonApostle;
import com.Polarice3.Goety.config.MainConfig;
import com.Polarice3.Goety.config.MobsConfig;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID, value = Dist.CLIENT)
public final class ApostleBossBarOverlay {
    private static final ResourceLocation FRAME = ApostleEnhancement.id("textures/gui/boss_bar.png");
    private static final ResourceLocation FILL =
            ResourceLocation.fromNamespaceAndPath("goety", "textures/gui/boss_bar_1.png");
    private static final ResourceLocation HURT =
            ResourceLocation.fromNamespaceAndPath("goety", "textures/gui/boss_bar_hurt.png");
    private static final ResourceLocation SPIN = ApostleEnhancement.id("textures/gui/boss_bar_spin.png");
    private static final ResourceLocation OBSIDIAN =
            ApostleEnhancement.id("textures/gui/crying_obsidian_bar.png");

    private static final int OBSIDIAN_TEX_W = 200;
    private static final int OBSIDIAN_TEX_H = 32;
    private static final int OBSIDIAN_FRAME_H = 16;
    private static final int OBSIDIAN_PHASE_TWO_V = 16;
    private static final float OBSIDIAN_ALPHA = 0.5F;
    private static final float OBSIDIAN_LINK_TICKS = 10.0F;
    private static final float ORBIT_RADIUS_X = 6.0F;
    private static final float ORBIT_RADIUS_Y = 9.0F;
    private static final float ORBIT_TILT = 0.21F;
    private static final float ORBIT_RAD_PER_TICK = 0.055F;
    private static final float OBSIDIAN_ENTER_TICKS = 6.0F;
    private static final float OBSIDIAN_EXIT_TICKS = 6.0F;
    private static final int FRAME_W = 200;
    private static final int FRAME_H = 16;
    private static final int FRAME_TEX_W = 200;
    private static final int FRAME_TEX_H = 32;
    private static final int FRAME_U = 7;
    private static final int FRAME_CONTENT_W = 186;
    private static final int BORDER_W = 2;
    private static final int WINDOW_W = FRAME_CONTENT_W - BORDER_W * 2;
    private static final int FILL_INSET_Y = 4;
    private static final int FILL_W = 182;
    private static final int FILL_H = 8;
    private static final int FILL_TEX_W = 364;
    private static final int FILL_TEX_H = 64;
    private static final int FILL_SCROLL_RANGE = FILL_TEX_W - FILL_W;
    private static final int HURT_TEX_W = 256;
    private static final int HURT_TEX_H = 256;
    private static final int FILL_V = 0;
    private static final int SMITE_V = 16;
    private static final int PHASE_TWO_V = 16;
    private static final float FRAME_BLEND_TICKS = 15.0F;
    private static final int SPIN_TEX_W = 16;
    private static final int SPIN_TEX_H = 32;
    private static final float SPIN_SCALE = 1.5F;
    private static final float SPIN_RADIANS_PER_TICK = 0.01F;
    private static final float SPIN_DECEL_TICKS = 40.0F;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_Y_OFFSET = -9;
    private static final int NAME_CENTER_X = FRAME_U + FRAME_CONTENT_W / 4;
    private static final int TITLE_CENTER_X = FRAME_U + FRAME_CONTENT_W * 3 / 4;
    private static final int HALF_TEXT_MAX_W = FRAME_CONTENT_W / 2 - 10;
    private static final int BAR_HEIGHT_WITH_TEXT = FRAME_H + 13;
    private static final String[] HIDDEN_PARTS = ApostleEnhancement.RITUAL_BAR_NAME.split(" ", 2);
    private static final String HIDDEN_NAME = HIDDEN_PARTS[0];
    private static final String HIDDEN_TITLE = HIDDEN_PARTS.length > 1 ? HIDDEN_PARTS[1] : "";
    private static final float DROP_DISTANCE = 26.0F;
    private static final float DESCEND_TICKS = 14.0F;
    private static final float UNFOLD_TICKS = 10.0F;
    private static final float FADE_TICKS = 5.0F;
    private static final float TOTAL_TICKS = DESCEND_TICKS + UNFOLD_TICKS;
    private static final float TEXT_DELAY = TOTAL_TICKS - 2.0F;
    private static final float SPIN_DELAY = TOTAL_TICKS;
    private static final float FORGET_TICKS = 600.0F;
    private static final float FILL_SMOOTH_TICKS = 14.0F;
    private static final float FILL_SMOOTH_HEAL_TICKS = 24.0F;
    private static final float DEATH_COLLAPSE_FANCY = 200.0F;
    private static final float DEATH_COLLAPSE_PLAIN = 30.0F;
    private static final float HANDOFF_PROGRESS = 0.995F;
    private static final float HANDOFF_TICKS = 40.0F;
    private static final double HANDOFF_RADIUS = 8.0D;
    private static final long ORIGIN_SAMPLE_INTERVAL = 5L;
    private static final Map<UUID, Entrance> ENTRANCES = new HashMap<>();
    private static final Map<UUID, Float> RITUAL_BARS = new HashMap<>();
    private static final Map<UUID, FillState> FILL_STATES = new HashMap<>();
    private static final Map<UUID, Exit> EXITS = new HashMap<>();
    private static final Map<UUID, Blend> FRAME_BLENDS = new HashMap<>();
    private static final Map<UUID, Vec3> RITUAL_ORIGINS = new HashMap<>();
    private static final List<Handoff> HANDOFFS = new ArrayList<>();
    private static final Map<UUID, HitFlash> HIT_FLASH = new HashMap<>();
    private static final Map<UUID, Float> OBSIDIAN_ENTER = new HashMap<>();
    private static final Map<UUID, Float> OBSIDIAN_EXIT = new HashMap<>();
    private static final Map<UUID, Boolean> OBSIDIAN_LINKED = new HashMap<>();
    private static ClientLevel lastLevel;
    private static int barsOnScreen;

    private static final class HitFlash {
        private float health;
        private float flash;
        private float seen;

        private HitFlash(float health, float flash, float seen) {
            this.health = health;
            this.flash = flash;
            this.seen = seen;
        }
    }

    private static int hitFlash(UUID key, AEApostle apostle, float now) {
        HitFlash data = HIT_FLASH.computeIfAbsent(key,
                k -> new HitFlash(apostle.getHealth(), 0.0F, now));
        if (apostle.getHealth() < data.health - 0.1F) {
            data.flash = now + 5.0F;
        }
        data.health = apostle.getHealth();
        data.seen = now;
        return now < data.flash ? 6 : apostle.hurtTime;
    }

    private ApostleBossBarOverlay() {
    }

    public static void markRitualBar(UUID barId) {
        ClientLevel level = Minecraft.getInstance().level;
        RITUAL_BARS.put(barId, level == null ? 0.0F : level.getGameTime());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBossBarProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        ensureLevel(level);
        barsOnScreen++;

        if (!MainConfig.SpecialBossBar.get()) {
            return;
        }

        UUID barId = event.getBossEvent().getId();
        float now = level.getGameTime() + event.getPartialTick();
        prune(now);

        if (isGhostBar(barId)) {
            event.setCanceled(true);
            return;
        }

        Mob boss = BossBarEvent.BOSS_BARS.get(barId);
        if (boss instanceof AEApostle apostle) {
            renderApostle(event, minecraft, apostle, now);
            return;
        }

        if (isRitualBar(event.getBossEvent())) {
            renderRitual(event, minecraft, now);
        }
    }

    private static void ensureLevel(ClientLevel level) {
        if (level == lastLevel) {
            return;
        }
        lastLevel = level;
        ENTRANCES.clear();
        RITUAL_BARS.clear();
        FILL_STATES.clear();
        EXITS.clear();
        FRAME_BLENDS.clear();
        RITUAL_ORIGINS.clear();
        HANDOFFS.clear();
        HIT_FLASH.clear();
        OBSIDIAN_ENTER.clear();
        OBSIDIAN_EXIT.clear();
        OBSIDIAN_LINKED.clear();
    }

    private static boolean isGhostBar(UUID barId) {
        for (Exit exit : EXITS.values()) {
            if (exit.riseStart >= 0.0F && exit.barId.equals(barId)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onOverlayPost(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        ensureLevel(level);
        int bars = barsOnScreen;
        barsOnScreen = 0;
        if (EXITS.isEmpty()) {
            return;
        }

        float now = level.getGameTime() + event.getPartialTick();
        GuiGraphics graphics = event.getGuiGraphics();
        int barX = minecraft.getWindow().getGuiScaledWidth() / 2 - FRAME_W / 2;

        Iterator<Map.Entry<UUID, Exit>> iterator = EXITS.entrySet().iterator();
        while (iterator.hasNext()) {
            Exit exit = iterator.next().getValue();
            if (exit.riseStart < 0.0F) {
                Entity entity = level.getEntity(exit.entityId);
                boolean gone = entity == null || entity.isRemoved();
                if (!gone) {
                    if (now - exit.seen > FORGET_TICKS) {
                        iterator.remove();
                    }
                    continue;
                }
                exit.riseStart = now;
            }
            float rise = (now - exit.riseStart) / DESCEND_TICKS;
            if (rise >= 1.0F) {
                iterator.remove();
                continue;
            }
            if (bars > 0) {
                continue;
            }
            int barY = (int) Mth.lerp(easeInOut(rise), (float) exit.lastY, -(float) FRAME_H);
            renderBar(graphics, barX, barY, 0.0F, 0.0F, 0L,
                    exit.frameV == PHASE_TWO_V ? 1.0F : 0.0F, 0.0F, SPIN_SCALE, 0.0F, 1.0F, 0, null,
                    0.0F, 0.0F, 0.0F);
        }
    }

    private static boolean isRitualBar(BossEvent bar) {
        if (RITUAL_BARS.containsKey(bar.getId())) {
            return true;
        }
        if (BossBarEvent.BOSS_BARS.containsKey(bar.getId())) {
            return false;
        }
        return bar.getName().getString().equals(ApostleEnhancement.RITUAL_BAR_NAME);
    }

    private static void prune(float now) {
        ENTRANCES.entrySet().removeIf(entry -> now - entry.getValue().lastSeen > FORGET_TICKS);
        FILL_STATES.entrySet().removeIf(entry -> now - entry.getValue().time > FORGET_TICKS);
        EXITS.entrySet().removeIf(entry -> entry.getValue().riseStart >= 0.0F
                ? now - entry.getValue().riseStart > DESCEND_TICKS
                : now - entry.getValue().seen > FORGET_TICKS);
        RITUAL_BARS.entrySet().removeIf(entry -> now - entry.getValue() > FORGET_TICKS);
        RITUAL_ORIGINS.keySet().removeIf(id -> !RITUAL_BARS.containsKey(id));
        HANDOFFS.removeIf(handoff -> now - handoff.time > HANDOFF_TICKS);
        FRAME_BLENDS.entrySet().removeIf(entry -> now - entry.getValue().time > FORGET_TICKS);
        HIT_FLASH.entrySet().removeIf(entry -> now - entry.getValue().seen > FORGET_TICKS);
    }

    private static void renderApostle(CustomizeGuiOverlayEvent.BossEventProgress event,
                                      Minecraft minecraft, AEApostle apostle, float now) {
        event.setCanceled(true);

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = minecraft.font;
        int x = minecraft.getWindow().getGuiScaledWidth() / 2 - FRAME_W / 2;

        UUID key = apostle.getUUID();
        Entrance entrance = ENTRANCES.computeIfAbsent(key, k -> new Entrance(now, event.getY()));
        entrance.lastSeen = now;

        float partialTick = event.getPartialTick();
        float rawAge = apostle.tickCount + partialTick;
        if (!entrance.resolved) {
            entrance.resolved = true;
            Handoff handoff = takeHandoff(apostle, now);
            if (handoff != null) {
                entrance.skipEntrance = true;
                entrance.spinOffset = handoff.time - rawAge;
            }
        }

        float fadeAge = entrance.skipEntrance ? 100.0F : rawAge;
        float t = entrance.skipEntrance ? TOTAL_TICKS : Math.min(rawAge, TOTAL_TICKS);
        boolean settled = entrance.skipEntrance || rawAge >= TOTAL_TICKS;

        if (!settled) {
            entrance.targetY = event.getY();
        }
        int targetY = settled ? event.getY() : entrance.targetY;
        float fromY = Math.min(targetY - DROP_DISTANCE, -(float) FRAME_H);
        int y = settled
                ? targetY
                : (int) Mth.lerp(easeInOut(t / DESCEND_TICKS), fromY, (float) targetY);
        float interiorWidth = Mth.lerp(easeOut((t - DESCEND_TICKS) / UNFOLD_TICKS),
                0.0F, (float) WINDOW_W);
        float textFade = clamp01((fadeAge - TEXT_DELAY) / FADE_TICKS);
        float spinFade = clamp01((fadeAge - SPIN_DELAY) / FADE_TICKS);
        float spinScale = 1.0F;

        float spinTicks = rawAge + entrance.spinOffset;
        float frameBlend = frameBlend(apostle, now);

        if (apostle.isDeadOrDying()) {
            Exit exit = EXITS.computeIfAbsent(key,
                    k -> new Exit(apostle.getId(), event.getBossEvent().getId()));
            if (exit.deathStart < 0.0F) {
                float deathTicks = apostle.deathTime + partialTick;
                exit.deathStart = now - deathTicks;
                exit.spinBase = spinTicks - deathTicks;
            }
            float deathTicks = Math.max(0.0F, now - exit.deathStart);

            float decel = Mth.clamp(deathTicks / SPIN_DECEL_TICKS, 0.0F, 1.0F);
            spinTicks = exit.spinBase + SPIN_DECEL_TICKS * (decel - 0.5F * decel * decel);

            float collapse = clamp01(deathTicks / collapseTicks(apostle));
            interiorWidth *= 1.0F - easeInOut(collapse);
            textFade *= 1.0F - collapse;
            spinFade *= 1.0F - collapse;
            spinScale *= 1.0F - easeInOut(collapse);

            exit.lastY = y;
            exit.frameV = frameBlend > 0.5F ? PHASE_TWO_V : 0;
            exit.seen = now;
        }

        float health = smoothFill(key, apostle.getHealth() / apostle.getMaxHealth(), now);
        float normalFraction = apostle.isSmited()
                ? Mth.clamp(1.0F - (float) apostle.getAntiRegen()
                / Math.max(1, apostle.getAntiRegenTotal()), 0.0F, 1.0F)
                : 1.0F;
        boolean obsidianLinked = apostle.obsidianInvul > 0;
        float obsidianAlpha = 0.0F;
        float obsidianAppear = 0.0F;

        if (obsidianLinked) {
            OBSIDIAN_EXIT.remove(key);
            OBSIDIAN_LINKED.put(key, Boolean.TRUE);
            Float since = OBSIDIAN_ENTER.computeIfAbsent(key, k -> now);
            obsidianAppear = clamp01((now - since) / OBSIDIAN_ENTER_TICKS);
            obsidianAlpha = spinFade;
        } else {
            OBSIDIAN_ENTER.remove(key);
            Float exitStart = OBSIDIAN_EXIT.get(key);
            if (exitStart == null && OBSIDIAN_LINKED.remove(key) != null) {
                exitStart = now;
                OBSIDIAN_EXIT.put(key, exitStart);
            }
            if (exitStart != null) {
                float exitT = clamp01((now - exitStart) / OBSIDIAN_EXIT_TICKS);
                if (exitT >= 1.0F) {
                    OBSIDIAN_EXIT.remove(key);
                } else {
                    obsidianAppear = 1.0F - exitT;
                    obsidianAlpha = (1.0F - exitT) * spinFade;
                }
            }
        }

        boolean clipping = !settled && event.getY() > 12;
        if (clipping) {
            graphics.enableScissor(0, targetY,
                    minecraft.getWindow().getGuiScaledWidth(), targetY + FRAME_H + 2);
        }
        renderBar(graphics, x, y, interiorWidth, health, (long) spinTicks, frameBlend,
                spinTicks * SPIN_RADIANS_PER_TICK, SPIN_SCALE * spinScale, spinFade,
                normalFraction, hitFlash(key, apostle, now), apostle.getRandom(),
                obsidianAlpha, obsidianAppear, now);
        if (clipping) {
            graphics.disableScissor();
        }

        String baseName = apostle.getBaseName();
        if (baseName.isEmpty()) {
            baseName = apostle.getDisplayName().getString();
        }
        String title = Component.translatable("title.goety." + apostle.getPhase().titleId()).getString();
        if (title.equals("title.goety." + apostle.getPhase().titleId())) {
            title = "";
        }
        drawApostleText(graphics, font, x, y, baseName, title, (int) (255.0F * textFade));

        event.setIncrement(BAR_HEIGHT_WITH_TEXT);
    }

    private static float frameBlend(AEApostle apostle, float now) {
        Blend blend = FRAME_BLENDS.computeIfAbsent(apostle.getUUID(), k -> {
            Blend created = new Blend();
            created.value = apostle.isSecondPhase() ? 1.0F : 0.0F;
            created.time = now;
            return created;
        });

        float target = apostle.isSecondPhase() ? 1.0F : 0.0F;
        float delta = Math.max(0.0F, now - blend.time);
        blend.value = Mth.approach(blend.value, target, delta / FRAME_BLEND_TICKS);
        blend.time = now;
        return blend.value;
    }

    private static final class Blend {
        private float value;
        private float time;
    }

    private static float collapseTicks(AEApostle apostle) {
        boolean fancy = MobsConfig.FancierApostleDeath.get()
                || (apostle.isInNether() && MobsConfig.ApostleNetherFancyDeath.get());
        return fancy ? DEATH_COLLAPSE_FANCY : DEATH_COLLAPSE_PLAIN;
    }

    private static Handoff takeHandoff(AEApostle apostle, float now) {
        Iterator<Handoff> iterator = HANDOFFS.iterator();
        while (iterator.hasNext()) {
            Handoff handoff = iterator.next();
            if (now - handoff.time > HANDOFF_TICKS) {
                iterator.remove();
                continue;
            }
            double radiusSqr = HANDOFF_RADIUS * HANDOFF_RADIUS;
            if (apostle.position().distanceToSqr(handoff.x, handoff.y, handoff.z) <= radiusSqr) {
                iterator.remove();
                return handoff;
            }
        }
        return null;
    }

    private static void markHandoff(Minecraft minecraft, UUID barId, float now) {
        Vec3 origin = RITUAL_ORIGINS.remove(barId);
        if (origin == null) {
            Entity source = findRitualSource(minecraft);
            if (source == null) {
                return;
            }
            origin = source.position();
        }
        for (Handoff handoff : HANDOFFS) {
            if (handoff.x == origin.x && handoff.y == origin.y && handoff.z == origin.z
                    && now - handoff.time <= HANDOFF_TICKS) {
                return;
            }
        }
        HANDOFFS.add(new Handoff(origin.x, origin.y, origin.z, now));
    }

    private static Entity findRitualSource(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return null;
        }
        Entity nearest = null;
        double best = Double.MAX_VALUE;
        for (SummonApostle summon : minecraft.level.getEntitiesOfClass(SummonApostle.class,
                minecraft.player.getBoundingBox().inflate(64.0D))) {
            if (summon.getType() != ModEntityType.SUMMON_APOSTLE.get()) {
                continue;
            }
            double distance = summon.distanceToSqr(minecraft.player);
            if (distance < best) {
                best = distance;
                nearest = summon;
            }
        }
        return nearest;
    }

    private static void renderRitual(CustomizeGuiOverlayEvent.BossEventProgress event,
                                     Minecraft minecraft, float now) {
        event.setCanceled(true);

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = minecraft.font;
        BossEvent bar = event.getBossEvent();
        int x = minecraft.getWindow().getGuiScaledWidth() / 2 - FRAME_W / 2;

        UUID key = bar.getId();
        RITUAL_BARS.put(key, now);
        Entrance entrance = ENTRANCES.computeIfAbsent(key, k -> new Entrance(now, event.getY()));
        entrance.lastSeen = now;

        if (bar.getProgress() >= HANDOFF_PROGRESS) {
            markHandoff(minecraft, key, now);
        } else if (((long) now) % ORIGIN_SAMPLE_INTERVAL == 0L) {
            Entity source = findRitualSource(minecraft);
            if (source != null) {
                RITUAL_ORIGINS.put(key, source.position());
            }
        }

        float elapsed = now - entrance.start;
        float t = Math.min(elapsed, TOTAL_TICKS);
        boolean settled = elapsed >= TOTAL_TICKS;

        if (!settled) {
            entrance.targetY = event.getY();
        }
        int targetY = settled ? event.getY() : entrance.targetY;
        float fromY = Math.min(targetY - DROP_DISTANCE, -(float) FRAME_H);
        int y = settled
                ? targetY
                : (int) Mth.lerp(easeInOut(t / DESCEND_TICKS), fromY, (float) targetY);
        float interiorWidth = Mth.lerp(easeOut((t - DESCEND_TICKS) / UNFOLD_TICKS),
                0.0F, (float) WINDOW_W);
        float textFade = clamp01((elapsed - TEXT_DELAY) / FADE_TICKS);
        float spinFade = clamp01((elapsed - SPIN_DELAY) / FADE_TICKS);

        float progress = smoothFill(key, bar.getProgress(), now);

        boolean clipping = !settled && event.getY() > 12;
        if (clipping) {
            graphics.enableScissor(0, targetY,
                    minecraft.getWindow().getGuiScaledWidth(), targetY + FRAME_H + 2);
        }
        renderBar(graphics, x, y, interiorWidth, progress, (long) now, 0.0F,
                now * SPIN_RADIANS_PER_TICK, SPIN_SCALE, spinFade, 1.0F, 0, null,
                0.0F, 0.0F, 0.0F);
        if (clipping) {
            graphics.disableScissor();
        }

        int alpha = (int) (255.0F * textFade);
        if (alpha >= 8) {
            drawApostleText(graphics, font, x, y, HIDDEN_NAME, HIDDEN_TITLE, alpha);
        }

        event.setIncrement(BAR_HEIGHT_WITH_TEXT);
    }

    private static void renderBar(GuiGraphics graphics, int x, int y, float interiorWidth,
                                  float fillPercent, long scrollTicks, float frameBlend,
                                  float spinRadians, float spinScale, float spinAlpha,
                                  float normalFraction, int hurtTime, RandomSource random,
                                  float obsidianAlpha, float obsidianAppear, float orbitTicks) {
        int centerX = x + FRAME_W / 2;
        int inner = Math.round(Mth.clamp(interiorWidth, 0.0F, (float) WINDOW_W));
        int total = BORDER_W * 2 + inner;
        int left = centerX - total / 2;
        int windowX = left + BORDER_W;

        drawObsidianOrbit(graphics, x, y, orbitTicks, obsidianAlpha, obsidianAppear, frameBlend, false);

        if (inner > 0) {
            graphics.enableScissor(windowX, y, windowX + inner, y + FRAME_H);

            int fillWidth = (int) (fillPercent * FILL_W);
            if (fillWidth > 0) {
                long speed = fillPercent <= 0.25F ? 4L : (fillPercent <= 0.5F ? 2L : 1L);
                int offset = (int) ((scrollTicks * speed) % FILL_SCROLL_RANGE);
                graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                        offset, FILL_V, fillWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);

                if (hurtTime >= 5 && random != null) {
                    int shake = random.nextInt(3) - 1;
                    graphics.blit(HURT, windowX + shake, y + FILL_INSET_Y,
                            0, 0, fillWidth, FILL_H, HURT_TEX_W, HURT_TEX_H);
                }

                if (normalFraction < 1.0F) {
                    int normalWidth = (int) (Mth.clamp(normalFraction, 0.0F, 1.0F) * fillWidth);
                    graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                            offset, SMITE_V, fillWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);
                    if (normalWidth > 0) {
                        graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                                offset, FILL_V, normalWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);
                    }
                }
            }

            graphics.disableScissor();
        }

        drawFrameLayer(graphics, left, windowX, y, inner, 0, 1.0F);
        if (frameBlend > 0.0F) {
            drawFrameLayer(graphics, left, windowX, y, inner, PHASE_TWO_V, frameBlend);
        }

        drawObsidianOrbit(graphics, x, y, orbitTicks, obsidianAlpha, obsidianAppear, frameBlend, true);

        if (spinScale > 0.01F && spinAlpha > 0.01F) {
            drawSpin(graphics, x, y, spinRadians, spinScale, spinAlpha,
                    frameBlend > 0.5F ? PHASE_TWO_V : 0);
        }
    }

    private static void drawFrameLayer(GuiGraphics graphics, int left, int windowX, int y,
                                       int inner, int v, float alpha) {
        graphics.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));

        if (inner > 0) {
            graphics.blit(FRAME, windowX, y, FRAME_U + BORDER_W, v,
                    inner, FRAME_H, FRAME_TEX_W, FRAME_TEX_H);
        }
        graphics.blit(FRAME, left, y, FRAME_U, v, BORDER_W, FRAME_H, FRAME_TEX_W, FRAME_TEX_H);
        graphics.blit(FRAME, windowX + inner, y, FRAME_U + FRAME_CONTENT_W - BORDER_W, v,
                BORDER_W, FRAME_H, FRAME_TEX_W, FRAME_TEX_H);

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawObsidianOrbit(GuiGraphics graphics, int barX, int barY,
                                          float orbitTicks, float alpha, float appear,
                                          float frameBlend, boolean front) {
        if (alpha <= 0.01F) {
            return;
        }

        float blend = Mth.clamp(frameBlend, 0.0F, 1.0F);
        if (blend <= 0.001F) {
            blend = 0.0F;
        } else if (blend >= 0.999F) {
            blend = 1.0F;
        }

        float t = Mth.clamp(appear, 0.0F, 1.0F);
        float spread = 1.0F - (1.0F - t) * (1.0F - t);

        float baseAlpha = OBSIDIAN_ALPHA * Mth.clamp(alpha, 0.0F, 1.0F);
        float cosTilt = Mth.cos(ORBIT_TILT);
        float sinTilt = Mth.sin(ORBIT_TILT);
        float centerX = barX + FRAME_W / 2.0F;
        float centerY = barY + FRAME_H / 2.0F;
        int drawX = (int) (centerX - OBSIDIAN_TEX_W / 2.0F);
        int drawY = (int) (centerY - OBSIDIAN_FRAME_H / 2.0F);

        for (int i = 0; i < 2; i++) {
            double angle = orbitTicks * ORBIT_RAD_PER_TICK + i * Math.PI;
            boolean isFront = Math.sin(angle) >= 0.0D;
            if (isFront != front) {
                continue;
            }

            double ellipseX = Math.cos(angle) * ORBIT_RADIUS_X;
            double ellipseY = Math.sin(angle) * ORBIT_RADIUS_Y;
            float offsetX = (float) (ellipseX * cosTilt - ellipseY * sinTilt) * spread;
            float offsetY = (float) (ellipseX * sinTilt + ellipseY * cosTilt) * spread;

            graphics.pose().pushPose();
            graphics.pose().translate(offsetX, offsetY, 0.0F);

            if (blend < 1.0F) {
                graphics.setColor(1.0F, 1.0F, 1.0F, baseAlpha * (1.0F - blend));
                blitObsidian(graphics, drawX, drawY, 0);
            }
            if (blend > 0.0F) {
                graphics.setColor(1.0F, 1.0F, 1.0F, baseAlpha * blend);
                blitObsidian(graphics, drawX, drawY, OBSIDIAN_PHASE_TWO_V);
            }

            graphics.pose().popPose();
        }

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void blitObsidian(GuiGraphics graphics, int x, int y, int v) {
        graphics.blit(OBSIDIAN, x, y, 0, v,
                OBSIDIAN_TEX_W, OBSIDIAN_FRAME_H,
                OBSIDIAN_TEX_W, OBSIDIAN_TEX_H);
    }

    private static void drawSpin(GuiGraphics graphics, int barX, int barY,
                                 float radians, float scale, float alpha, int v) {
        float angle = -((radians % Mth.TWO_PI) * Mth.RAD_TO_DEG);

        graphics.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        graphics.pose().pushPose();
        graphics.pose().translate(barX + FRAME_W / 2.0F, barY + FRAME_H / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        graphics.blit(SPIN, -SPIN_TEX_W / 2, -SPIN_TEX_W / 2,
                0, v, SPIN_TEX_W, SPIN_TEX_W, SPIN_TEX_W, SPIN_TEX_H);
        graphics.pose().popPose();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawApostleText(GuiGraphics graphics, Font font, int barX, int barY,
                                        String name, String title, int alpha) {
        if (alpha < 8) {
            return;
        }

        int color = (Math.min(alpha, 255) << 24) | TEXT_COLOR;
        int textY = barY + TEXT_Y_OFFSET;
        boolean hasTitle = !title.isEmpty();

        int nameCenter = hasTitle ? barX + NAME_CENTER_X : barX + FRAME_U + FRAME_CONTENT_W / 2;
        int nameMaxWidth = hasTitle ? HALF_TEXT_MAX_W : FRAME_CONTENT_W - 20;
        String trimmedName = trimToWidth(font, name, nameMaxWidth);
        graphics.drawString(font, trimmedName,
                nameCenter - font.width(trimmedName) / 2, textY, color, true);

        if (hasTitle) {
            String trimmedTitle = trimToWidth(font, title, HALF_TEXT_MAX_W);
            graphics.drawString(font, trimmedTitle,
                    barX + TITLE_CENTER_X - font.width(trimmedTitle) / 2, textY, color, true);
        }
    }

    private static String trimToWidth(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int limit = maxWidth - font.width(ellipsis);
        if (limit <= 0) {
            return ellipsis;
        }
        StringBuilder builder = new StringBuilder();
        int width = 0;
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            String piece = new String(Character.toChars(codePoint));
            int pieceWidth = font.width(piece);
            if (width + pieceWidth > limit) {
                break;
            }
            builder.append(piece);
            width += pieceWidth;
            index += Character.charCount(codePoint);
        }
        return builder + ellipsis;
    }

    private static float smoothFill(UUID key, float target, float now) {
        FillState state = FILL_STATES.get(key);
        if (state == null) {
            FILL_STATES.put(key, new FillState(target, now));
            return target;
        }
        float dt = now - state.time;
        state.time = now;
        float speed = target < state.value ? FILL_SMOOTH_TICKS : FILL_SMOOTH_HEAL_TICKS;
        float k = Mth.clamp(dt / speed, 0.0F, 1.0F);
        state.value += (target - state.value) * k;
        if (Math.abs(target - state.value) < 0.001F) {
            state.value = target;
        }
        return state.value;
    }

    private static final class FillState {
        private float value;
        private float time;

        private FillState(float value, float time) {
            this.value = value;
            this.time = time;
        }
    }

    private static float clamp01(float value) {
        return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }

    private static float easeOut(float value) {
        float left = 1.0F - clamp01(value);
        return 1.0F - left * left * left;
    }

    private static float easeInOut(float value) {
        float u = clamp01(value);
        return u * u * (3.0F - 2.0F * u);
    }

    private static final class Entrance {
        private final float start;
        private int targetY;
        private float lastSeen;
        private boolean resolved;
        private boolean skipEntrance;
        private float spinOffset;

        private Entrance(float start, int targetY) {
            this.start = start;
            this.targetY = targetY;
        }
    }

    private static final class Exit {
        private final int entityId;
        private final UUID barId;
        private int lastY;
        private int frameV;
        private float seen;
        private float riseStart = -1.0F;
        private float deathStart = -1.0F;
        private float spinBase;

        private Exit(int entityId, UUID barId) {
            this.entityId = entityId;
            this.barId = barId;
        }
    }

    private record Handoff(double x, double y, double z, float time) {
    }
}