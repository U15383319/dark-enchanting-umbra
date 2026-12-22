package io.github.frqnny.darkenchanting.rules;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/**
 * Mod-independent snapshot of surrounding enchanting table stats gathered on the server and synced to a client's open
 * Dark Enchanter menu (1.20.1 Apotheosis stores Rectification rather than boolean Quantic Stability).
 */
public record SyncedTableStats(
        float eterna,
        float quanta,
        float arcana,
        float rectification,
        int clues,
        Set<ResourceLocation> blacklist,
        boolean treasure) {

    public SyncedTableStats {
        blacklist = Set.copyOf(blacklist);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(this.eterna);
        buf.writeFloat(this.quanta);
        buf.writeFloat(this.arcana);
        buf.writeFloat(this.rectification);
        buf.writeVarInt(this.clues);
        buf.writeVarInt(this.blacklist.size());
        for (ResourceLocation id : this.blacklist) {
            buf.writeResourceLocation(id);
        }
        buf.writeBoolean(this.treasure);
    }

    public static SyncedTableStats decode(FriendlyByteBuf buf) {
        float eterna = buf.readFloat();
        float quanta = buf.readFloat();
        float arcana = buf.readFloat();
        float rectification = buf.readFloat();
        int clues = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), 1024);
        Set<ResourceLocation> blacklist = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            blacklist.add(buf.readResourceLocation());
        }
        boolean treasure = buf.readBoolean();
        return new SyncedTableStats(eterna, quanta, arcana, rectification, clues, blacklist, treasure);
    }
}
