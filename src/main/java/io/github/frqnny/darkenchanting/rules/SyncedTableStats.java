package io.github.frqnny.darkenchanting.rules;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.HashSet;
import java.util.Set;

/**
 * Mod-independent snapshot of surrounding enchanting table stats gathered on the server and synced to a client's open
 * Dark Enchanter menu. Prevents client/server desyncs for shelf block entities that do not sync their inventory to
 * the client (such as Apothic Enchanting's Filtering Shelf).
 */
public record SyncedTableStats(
        float eterna,
        float quanta,
        float arcana,
        int clues,
        Set<ResourceKey<Enchantment>> blacklist,
        boolean treasure,
        boolean stable) {

    public static final StreamCodec<FriendlyByteBuf, SyncedTableStats> STREAM_CODEC = StreamCodec.of(
            SyncedTableStats::encode,
            SyncedTableStats::decode
    );

    public SyncedTableStats {
        blacklist = Set.copyOf(blacklist);
    }

    private static void encode(FriendlyByteBuf buf, SyncedTableStats stats) {
        buf.writeFloat(stats.eterna);
        buf.writeFloat(stats.quanta);
        buf.writeFloat(stats.arcana);
        buf.writeVarInt(stats.clues);
        buf.writeVarInt(stats.blacklist.size());
        for (ResourceKey<Enchantment> key : stats.blacklist) {
            buf.writeResourceKey(key);
        }
        buf.writeBoolean(stats.treasure);
        buf.writeBoolean(stats.stable);
    }

    private static SyncedTableStats decode(FriendlyByteBuf buf) {
        float eterna = buf.readFloat();
        float quanta = buf.readFloat();
        float arcana = buf.readFloat();
        int clues = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), 1024);
        Set<ResourceKey<Enchantment>> blacklist = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            blacklist.add(buf.readResourceKey(Registries.ENCHANTMENT));
        }
        boolean treasure = buf.readBoolean();
        boolean stable = buf.readBoolean();
        return new SyncedTableStats(eterna, quanta, arcana, clues, blacklist, treasure, stable);
    }
}
