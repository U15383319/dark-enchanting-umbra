package io.github.frqnny.darkenchanting.network;

import io.github.frqnny.darkenchanting.DarkEnchanting;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModPackets {
    // 3: SyncTableStatsPacket added (1.2.0)
    private static final String PROTOCOL_VERSION = "3";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            DarkEnchanting.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void init() {
        int id = 0;
        CHANNEL.messageBuilder(ApplyEnchantmentsPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ApplyEnchantmentsPacket::encode)
                .decoder(ApplyEnchantmentsPacket::decode)
                .consumerMainThread(ApplyEnchantmentsPacket::handle)
                .add();
        CHANNEL.messageBuilder(ApplyRepairPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ApplyRepairPacket::encode)
                .decoder(ApplyRepairPacket::decode)
                .consumerMainThread(ApplyRepairPacket::handle)
                .add();
        CHANNEL.messageBuilder(ApplyInfusionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ApplyInfusionPacket::encode)
                .decoder(ApplyInfusionPacket::decode)
                .consumerMainThread(ApplyInfusionPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncTableStatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncTableStatsPacket::encode)
                .decoder(SyncTableStatsPacket::decode)
                .consumerMainThread(SyncTableStatsPacket::handle)
                .add();
    }
}
