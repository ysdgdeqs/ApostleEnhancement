//牢使徒的通用配置

package com.YSDGDEQS.apostleenhancement.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class AECommonConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TAKEOVER_BLACKLIST;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("takeover");
        TAKEOVER_BLACKLIST = builder
                .comment("使徒不能夺取的仆从种类")
                .defineListAllowEmpty(List.of("blacklist"), List::of,
                        AECommonConfig::isValidId);
        builder.pop();
        SPEC = builder.build();
    }

    private AECommonConfig() {
    }

    private static boolean isValidId(Object value) {
        return value instanceof String id && ResourceLocation.tryParse(id) != null;
    }

    public static boolean isTakeoverBanned(EntityType<?> type) {
        if (!SPEC.isLoaded()) {
            return false;
        }
        ResourceLocation id = EntityType.getKey(type);
        for (String entry : TAKEOVER_BLACKLIST.get()) {
            if (id.equals(ResourceLocation.tryParse(entry))) {
                return true;
            }
        }
        return false;
    }
}