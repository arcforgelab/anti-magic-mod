package dev.arcforgelab.antimagick.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record RelayMapEntry(BlockPos position, int radius, boolean active, String name, String status, int energy) {
    public RelayMapEntry(BlockPos position, int radius, boolean active) {
        this(position, radius, active, "", active ? "active" : "inactive", 0);
    }
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayMapEntry> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RelayMapEntry::position,
            ByteBufCodecs.VAR_INT, RelayMapEntry::radius,
            ByteBufCodecs.BOOL, RelayMapEntry::active,
            ByteBufCodecs.stringUtf8(64), RelayMapEntry::name,
            ByteBufCodecs.stringUtf8(64), RelayMapEntry::status,
            ByteBufCodecs.VAR_INT, RelayMapEntry::energy,
            RelayMapEntry::new);
}
