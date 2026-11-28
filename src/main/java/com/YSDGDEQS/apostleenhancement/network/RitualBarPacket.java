package com.YSDGDEQS.apostleenhancement.network;

import com.YSDGDEQS.apostleenhancement.client.ApostleBossBarOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record RitualBarPacket(UUID barId) {
    public static void encode(RitualBarPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.barId);
    }

    public static RitualBarPacket decode(FriendlyByteBuf buffer) {
        return new RitualBarPacket(buffer.readUUID());
    }

    public static void consume(RitualBarPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.enqueueWork(() -> ApostleBossBarOverlay.markRitualBar(packet.barId));
        }
        context.setPacketHandled(true);
    }
}