//新使徒替换旧使徒

package com.YSDGDEQS.apostleenhancement.event;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import com.YSDGDEQS.apostleenhancement.entity.AEApostle;
import com.YSDGDEQS.apostleenhancement.entity.AEApostlePhase;
import com.YSDGDEQS.apostleenhancement.registry.AEEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApostleEnhancement.MOD_ID)
public final class EntityReplacer {

    private static final String APOLLYON_TAG = "isApollyon";

    private EntityReplacer() {
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof Apostle apostle) || apostle instanceof AEApostle) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel server)) {
            return;
        }

        CompoundTag tag = new CompoundTag();
        apostle.saveWithoutId(tag);

        if (tag.getBoolean(APOLLYON_TAG)) {
            return;
        }

        EntityType<AEApostle> type = AEEntities.APOSTLE.get();
        AEApostle replacement = type.create(server);
        if (replacement == null) {
            return;
        }

        replacement.load(tag);

        Component custom = replacement.getCustomName();
        replacement.setBaseName(custom == null ? "" : stripTitle(custom.getString()));
        replacement.setPhase(AEApostlePhase.FAMINE);
        replacement.applyDisplayName();

        event.setCanceled(true);
        server.addFreshEntity(replacement);
        apostle.discard();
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
}