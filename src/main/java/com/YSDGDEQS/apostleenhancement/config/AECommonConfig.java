//牢使徒的通用配置

package com.YSDGDEQS.apostleenhancement.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class AECommonConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TAKEOVER_BLACKLIST;
    public static final ForgeConfigSpec.BooleanValue REPLACE_REVELATION_SERVANTS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("takeover");
        TAKEOVER_BLACKLIST = builder
                .comment("使徒不能夺取的仆从种类")
                .defineListAllowEmpty(List.of("blacklist"), List::of,
                        AECommonConfig::isValidId);
        builder.pop();
        builder.push("compat");
        REPLACE_REVELATION_SERVANTS = builder
                .comment("是否影响《诡厄巫法：启示录》中的使徒仆从")
                .define("replaceRevelationServants", true);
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
            return true;
        }
        ResourceLocation id = EntityType.getKey(type);
        for (String entry : TAKEOVER_BLACKLIST.get()) {
            if (id.equals(ResourceLocation.tryParse(entry))) {
                return false;
            }
        }
        return true;
    }

    public static boolean replaceRevelationServants() {
        return !SPEC.isLoaded() || REPLACE_REVELATION_SERVANTS.get();
    }
}