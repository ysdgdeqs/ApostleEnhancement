//狗踢的配置读取

package com.YSDGDEQS.apostleenhancement.compat;

import com.Polarice3.Goety.config.MobsConfig;

public final class AEConfig {

    private AEConfig() {
    }

    public static boolean tornadoEnabled() {
        return MobsConfig.ApostleTornado.get();
    }

    public static boolean hellCloudEnabled() {
        return MobsConfig.ApostleHellCloud.get();
    }

    public static boolean quickerRegen() {
        return MobsConfig.ApostleQuickerRegen.get();
    }

    public static boolean resistanceEnabled() {
        return MobsConfig.ApostleResistance.get();
    }
}