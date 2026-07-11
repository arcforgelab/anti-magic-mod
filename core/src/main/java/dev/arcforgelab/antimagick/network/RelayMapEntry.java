package dev.arcforgelab.antimagick.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record RelayMapEntry(BlockPos position, int radius, boolean active) {
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayMapEntry> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RelayMapEntry::position,
            ByteBufCodecs.VAR_INT, RelayMapEntry::radius,
            ByteBufCodecs.BOOL, RelayMapEntry::active,
            RelayMapEntry::new);
}
