package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RenameRelayPayload(BlockPos controller, BlockPos relay, String name) implements CustomPacketPayload {
    public static final Type<RenameRelayPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "rename_relay"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RenameRelayPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RenameRelayPayload::controller,
            BlockPos.STREAM_CODEC, RenameRelayPayload::relay,
            ByteBufCodecs.stringUtf8(64), RenameRelayPayload::name,
            RenameRelayPayload::new);
    @Override public Type<RenameRelayPayload> type() { return TYPE; }
    public static void handle(RenameRelayPayload payload, IPayloadContext context) { PanelNetwork.renameRelay(context, payload); }
}
