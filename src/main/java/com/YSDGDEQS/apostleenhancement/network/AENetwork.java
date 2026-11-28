package com.YSDGDEQS.apostleenhancement.network;

import com.YSDGDEQS.apostleenhancement.ApostleEnhancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AENetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ApostleEnhancement.MOD_ID, "channel"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private static int nextId;

    private AENetwork() {
    }

    public static void register() {
        INSTANCE.registerMessage(nextId++, RitualBarPacket.class,
                RitualBarPacket::encode,
                RitualBarPacket::decode,
                RitualBarPacket::consume);
    }
}