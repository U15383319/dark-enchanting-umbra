package io.github.frqnny.darkenchanting.network;

import io.github.frqnny.darkenchanting.menu.DarkEnchanterMenu;
import io.github.frqnny.darkenchanting.rules.SyncedTableStats;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client: pushes server-gathered surrounding shelf stats to the player's open Dark Enchanter menu.
 */
public record SyncTableStatsPacket(int containerId, SyncedTableStats stats) {

    public static void encode(SyncTableStatsPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.containerId);
        packet.stats.encode(buf);
    }

    public static SyncTableStatsPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        SyncedTableStats stats = SyncedTableStats.decode(buf);
        return new SyncTableStatsPacket(containerId, stats);
    }

    public static void handle(SyncTableStatsPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.handle(packet));
        contextSupplier.get().setPacketHandled(true);
    }

    private static final class ClientHandler {
        private static void handle(SyncTableStatsPacket packet) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null
                    && mc.player.containerMenu instanceof DarkEnchanterMenu menu
                    && menu.containerId == packet.containerId()) {
                menu.setSyncedTableStats(packet.stats());
            }
        }
    }
}
