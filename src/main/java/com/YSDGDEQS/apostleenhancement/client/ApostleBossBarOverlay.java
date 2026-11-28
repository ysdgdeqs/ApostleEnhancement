//使徒的新BOSS血条

package com.YSDGDEQS.apostleenhancement.client;

import com.Polarice3.Goety.client.events.BossBarEvent;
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
    private static final int MAX_TITLE_INDEX = 32;
    private static final String HIDDEN_NAME = "§kShiTu";
    private static final String HIDDEN_TITLE = "§kShiTuTouXian";

    private static final float DROP_DISTANCE = 26.0F;
    private static final float DESCEND_TICKS = 14.0F;
    private static final float UNFOLD_TICKS = 10.0F;
    private static final float FADE_TICKS = 5.0F;
    private static final float TOTAL_TICKS = DESCEND_TICKS + UNFOLD_TICKS;
    private static final float TEXT_DELAY = TOTAL_TICKS - 2.0F;
    private static final float SPIN_DELAY = TOTAL_TICKS;
    private static final float FORGET_TICKS = 600.0F;
    private static final float FILL_SMOOTH_TICKS = 4.0F;

    private static final float DEATH_COLLAPSE_FANCY = 200.0F;
    private static final float DEATH_COLLAPSE_PLAIN = 30.0F;

    private static final float HANDOFF_PROGRESS = 0.995F;
    private static final float HANDOFF_TICKS = 40.0F;
    private static final double HANDOFF_RADIUS = 8.0D;

    private static final Map<UUID, Entrance> ENTRANCES = new HashMap<>();
    private static final Map<UUID, Float> RITUAL_BARS = new HashMap<>();
    private static final Map<UUID, FillState> FILL_STATES = new HashMap<>();
    private static final Map<UUID, Exit> EXITS = new HashMap<>();
    private static final Map<UUID, Blend> FRAME_BLENDS = new HashMap<>();
    private static final Map<UUID, Vec3> RITUAL_ORIGINS = new HashMap<>();
    private static final List<Handoff> HANDOFFS = new ArrayList<>();

    private static String cachedFullName = "";
    private static String cachedName = "";
    private static String cachedTitle = "";

    private static ClientLevel lastLevel;
    private static String ritualName;

    private ApostleBossBarOverlay() {
    }

    public static void markRitualBar(UUID barId) {
        RITUAL_BARS.put(barId, -1.0F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBossBarProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        if (level != lastLevel) {
            lastLevel = level;
            ENTRANCES.clear();
            RITUAL_BARS.clear();
            FILL_STATES.clear();
            EXITS.clear();
            FRAME_BLENDS.clear();
            RITUAL_ORIGINS.clear();
            HANDOFFS.clear();
            cachedFullName = "";
            cachedName = "";
            cachedTitle = "";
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
            if (!MainConfig.SpecialBossBar.get()) {
                return;
            }
            renderApostle(event, minecraft, apostle, now);
            return;
        }

        if (isRitualBar(event.getBossEvent())) {
            if (!MainConfig.SpecialBossBar.get()) {
                return;
            }
            renderRitual(event, minecraft, now);
        }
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
        if (level == null || EXITS.isEmpty()) {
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
            int barY = (int) Mth.lerp(easeInOut(rise), (float) exit.lastY, -(float) FRAME_H);
            renderBar(graphics, barX, barY, 0.0F, 0.0F, 0L, exit.frameV, 0.0F, 0.0F);
        }
    }

    private static boolean isRitualBar(BossEvent bar) {
        if (RITUAL_BARS.containsKey(bar.getId())) {
            return true;
        }
        if (BossBarEvent.BOSS_BARS.containsKey(bar.getId())) {
            return false;
        }
        String name = bar.getName().getString();
        if (name.equals(ApostleEnhancement.RITUAL_BAR_NAME)) {
            return true;
        }
        if (ritualName == null) {
            ritualName = Component.translatable("entity.goety.apostle").getString();
        }
        return name.equals(ritualName);
    }

    private static void prune(float now) {
        ENTRANCES.entrySet().removeIf(entry -> now - entry.getValue().lastSeen > FORGET_TICKS);
        FILL_STATES.entrySet().removeIf(entry -> now - entry.getValue().time > FORGET_TICKS);
        EXITS.entrySet().removeIf(entry -> entry.getValue().riseStart < 0.0F
                && now - entry.getValue().seen > FORGET_TICKS);
        Iterator<Map.Entry<UUID, Float>> rituals = RITUAL_BARS.entrySet().iterator();
        while (rituals.hasNext()) {
            Float seen = rituals.next().getValue();
            if (seen >= 0.0F && now - seen > FORGET_TICKS) {
                rituals.remove();
            }
        }
        RITUAL_ORIGINS.keySet().removeIf(id -> !RITUAL_BARS.containsKey(id));
        HANDOFFS.removeIf(handoff -> now - handoff.time > HANDOFF_TICKS);
        FRAME_BLENDS.entrySet().removeIf(entry -> now - entry.getValue().time > FORGET_TICKS);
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

        int targetY = settled ? event.getY() : entrance.targetY;
        float fromY = Math.min(targetY - DROP_DISTANCE, -(float) FRAME_H);
        int y = settled
                ? targetY
                : (int) Mth.lerp(easeInOut(t / DESCEND_TICKS), fromY, (float) targetY);
        float interiorWidth = Mth.lerp(easeOut((t - DESCEND_TICKS) / UNFOLD_TICKS),
                0.0F, (float) WINDOW_W);
        float textFade = clamp01((fadeAge - TEXT_DELAY) / FADE_TICKS);
        float spinFade = clamp01((fadeAge - SPIN_DELAY) / FADE_TICKS);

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

            exit.lastY = y;
            exit.frameV = frameBlend > 0.5F ? PHASE_TWO_V : 0;
            exit.seen = now;
        }

        float health = smoothFill(key, apostle.getHealth() / apostle.getMaxHealth(), now);
        float normalFraction = apostle.isSmited()
                ? Mth.clamp(1.0F - (float) apostle.getAntiRegen()
                / Math.max(1, apostle.getAntiRegenTotal()), 0.0F, 1.0F)
                : 1.0F;

        renderBar(graphics, x, y, interiorWidth, health, (long) spinTicks, frameBlend,
                spinTicks * SPIN_RADIANS_PER_TICK, SPIN_SCALE * spinFade, normalFraction,
                apostle.hurtTime, apostle.getRandom());

        drawApostleText(graphics, font, x, y, apostle.getDisplayName().getString(),
                (int) (255.0F * textFade));

        if (targetY < minecraft.getWindow().getGuiScaledHeight() / 3) {
            event.setIncrement(12 + font.lineHeight);
        }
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

    private static void markHandoff(UUID barId, float now) {
        Vec3 origin = RITUAL_ORIGINS.remove(barId);
        if (origin == null) {
            return;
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
        Entrance entrance = ENTRANCES.computeIfAbsent(key, k -> new Entrance(now, event.getY()));
        entrance.lastSeen = now;

        if (bar.getProgress() >= HANDOFF_PROGRESS) {
            markHandoff(key, now);
        } else if (((long) now) % 10L == 0L) {
            Entity source = findRitualSource(minecraft);
            if (source != null) {
                RITUAL_ORIGINS.put(key, source.position());
            }
        }

        float elapsed = now - entrance.start;
        float t = Math.min(elapsed, TOTAL_TICKS);
        boolean settled = elapsed >= TOTAL_TICKS;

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

        renderBar(graphics, x, y, interiorWidth, progress, (long) now, 0,
                now * SPIN_RADIANS_PER_TICK, SPIN_SCALE * spinFade);

        int alpha = (int) (255.0F * textFade);
        if (alpha >= 8) {
            int color = (Math.min(alpha, 255) << 24) | TEXT_COLOR;
            int textY = y + TEXT_Y_OFFSET;

            graphics.drawString(font, HIDDEN_NAME,
                    x + NAME_CENTER_X - font.width(HIDDEN_NAME) / 2, textY, color, true);
            graphics.drawString(font, HIDDEN_TITLE,
                    x + TITLE_CENTER_X - font.width(HIDDEN_TITLE) / 2, textY, color, true);
        }

        if (targetY < minecraft.getWindow().getGuiScaledHeight() / 3) {
            event.setIncrement(12 + font.lineHeight);
        }
    }

    private static void renderBar(GuiGraphics graphics, int x, int y, float interiorWidth, float fillPercent,
                                  long scrollTicks, int frameV, float spinRadians, float spinScale) {
        renderBar(graphics, x, y, interiorWidth, fillPercent, scrollTicks,
                frameV == PHASE_TWO_V ? 1.0F : 0.0F, spinRadians, spinScale,
                (float) 1.0, 0, null);
    }

    private static void renderBar(GuiGraphics graphics, int x, int y, float interiorWidth, float fillPercent,
                                  long scrollTicks, float frameBlend, float spinRadians, float spinScale,
                                  float normalFraction, int hurtTime, RandomSource random) {
        int centerX = x + FRAME_W / 2;
        int inner = Math.round(Mth.clamp(interiorWidth, 0.0F, (float) WINDOW_W));
        int total = BORDER_W * 2 + inner;
        int left = centerX - total / 2;
        int windowX = left + BORDER_W;

        if (inner > 0) {
            graphics.enableScissor(windowX, y, windowX + inner, y + FRAME_H);

            int fillWidth = (int) (fillPercent * FILL_W);
            if (fillWidth > 0) {
                long offset;
                if (fillPercent <= 0.25F) {
                    offset = (scrollTicks * 4L) % FILL_TEX_W;
                } else if (fillPercent <= 0.5F) {
                    offset = (scrollTicks * 2L) % FILL_TEX_W;
                } else {
                    offset = scrollTicks % FILL_TEX_W;
                }
                graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                        (int) offset, FILL_V, fillWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);

                if (hurtTime >= 5 && random != null) {
                    int shake = random.nextInt(hurtTime);
                    int crack = random.nextInt(hurtTime);
                    graphics.blit(HURT, windowX, y + FILL_INSET_Y, shake, crack,
                            fillWidth, FILL_H, HURT_TEX_W, HURT_TEX_H);
                }

                if (normalFraction < 1.0F) {
                    int normalWidth = (int) (Mth.clamp(normalFraction, 0.0F, 1.0F) * fillWidth);
                    graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                            (int) offset, SMITE_V, fillWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);
                    if (normalWidth > 0) {
                        graphics.blit(FILL, windowX, y + FILL_INSET_Y,
                                (int) offset, FILL_V, normalWidth, FILL_H, FILL_TEX_W, FILL_TEX_H);
                    }
                }
            }

            graphics.disableScissor();
        }

        drawFrameLayer(graphics, left, windowX, y, inner, 0, 1.0F);
        if (frameBlend > 0.0F) {
            drawFrameLayer(graphics, left, windowX, y, inner, PHASE_TWO_V, frameBlend);
        }

        if (spinScale > 0.0F) {
            drawSpin(graphics, x, y, spinRadians, spinScale, frameBlend > 0.5F ? PHASE_TWO_V : 0);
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

    private static void drawSpin(GuiGraphics graphics, int barX, int barY,
                                 float radians, float scale, int v) {
        float angle = -((radians % Mth.TWO_PI) * Mth.RAD_TO_DEG);

        graphics.pose().pushPose();
        graphics.pose().translate(barX + FRAME_W / 2.0F, barY + FRAME_H / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        graphics.blit(SPIN, -SPIN_TEX_W / 2, -SPIN_TEX_W / 2,
                0, v, SPIN_TEX_W, SPIN_TEX_W, SPIN_TEX_W, SPIN_TEX_H);
        graphics.pose().popPose();
    }

    private static void drawApostleText(GuiGraphics graphics, Font font, int barX, int barY,
                                        String displayName, int alpha) {
        if (alpha < 8) {
            return;
        }
        splitDisplayName(displayName);

        int color = (Math.min(alpha, 255) << 24) | TEXT_COLOR;
        int textY = barY + TEXT_Y_OFFSET;
        boolean hasTitle = !cachedTitle.isEmpty();

        int nameCenter = hasTitle ? barX + NAME_CENTER_X : barX + FRAME_U + FRAME_CONTENT_W / 2;
        int nameMaxWidth = hasTitle ? HALF_TEXT_MAX_W : FRAME_CONTENT_W - 20;
        String trimmedName = trimToWidth(font, cachedName, nameMaxWidth);
        graphics.drawString(font, trimmedName,
                nameCenter - font.width(trimmedName) / 2, textY, color, true);

        if (hasTitle) {
            String trimmedTitle = trimToWidth(font, cachedTitle, HALF_TEXT_MAX_W);
            graphics.drawString(font, trimmedTitle,
                    barX + TITLE_CENTER_X - font.width(trimmedTitle) / 2, textY, color, true);
        }
    }

    private static void splitDisplayName(String fullName) {
        if (fullName.equals(cachedFullName)) {
            return;
        }
        cachedFullName = fullName;
        cachedTitle = findTitleSuffix(fullName);
        cachedName = cachedTitle.isEmpty()
                ? fullName
                : fullName.substring(0, fullName.length() - cachedTitle.length()).trim();
    }

    private static String findTitleSuffix(String fullName) {
        String best = "";
        for (int i = 0; i < MAX_TITLE_INDEX; i++) {
            String key = "title.goety." + i;
            String candidate = Component.translatable(key).getString().trim();
            if (candidate.isEmpty() || candidate.equals(key)) {
                continue;
            }
            if (candidate.length() > best.length() && fullName.endsWith(candidate)) {
                best = candidate;
            }
        }
        return best;
    }

    private static String trimToWidth(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int width = font.width(ellipsis);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (font.width(builder.toString() + text.charAt(i)) + width > maxWidth) {
                break;
            }
            builder.append(text.charAt(i));
        }
        return builder + ellipsis;
    }

    private static float smoothFill(UUID key, float target, float now) {
        FillState state = FILL_STATES.get(key);
        if (state == null) {
            FILL_STATES.put(key, new FillState(target, now));
            return target;
        }
        float delta = now - state.time;
        state.time = now;
        state.value = Mth.approach(state.value, target, delta / FILL_SMOOTH_TICKS);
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
        private final int targetY;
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