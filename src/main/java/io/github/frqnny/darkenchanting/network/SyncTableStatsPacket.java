package io.github.frqnny.darkenchanting.network;

import io.github.frqnny.darkenchanting.DarkEnchanting;
import io.github.frqnny.darkenchanting.menu.DarkEnchanterMenu;
import io.github.frqnny.darkenchanting.rules.SyncedTableStats;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: pushes server-gathered surrounding shelf stats to the player's open Dark Enchanter menu.
 */
public record SyncTableStatsPacket(int containerId, SyncedTableStats stats) implements CustomPacketPayload {

    public static final Type<SyncTableStatsPacket> TYPE = new Type<>(DarkEnchanting.id("sync_table_stats"));

    public static final StreamCodec<FriendlyByteBuf, SyncTableStatsPacket> STREAM_CODEC = StreamCodec.of(
            SyncTableStatsPacket::encode,
            SyncTableStatsPacket::decode
    );

    private static void encode(FriendlyByteBuf buf, SyncTableStatsPacket packet) {
        buf.writeVarInt(packet.containerId);
        SyncedTableStats.STREAM_CODEC.encode(buf, packet.stats);
    }

    private static SyncTableStatsPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        SyncedTableStats stats = SyncedTableStats.STREAM_CODEC.decode(buf);
        return new SyncTableStatsPacket(containerId, stats);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncTableStatsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof DarkEnchanterMenu menu && menu.containerId == packet.containerId()) {
                menu.setSyncedTableStats(packet.stats());
            }
        });
    }
}
