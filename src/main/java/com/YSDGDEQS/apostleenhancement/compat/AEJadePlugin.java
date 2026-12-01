//使徒仆从行为模式的Jade兼容

package com.YSDGDEQS.apostleenhancement.compat;

import com.Polarice3.Goety.compat.jade.ServantModeProvider;
import com.YSDGDEQS.apostleenhancement.entity.AEApostleServant;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class AEJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(ServantModeProvider.INSTANCE, AEApostleServant.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(ServantModeProvider.INSTANCE, AEApostleServant.class);
    }
}