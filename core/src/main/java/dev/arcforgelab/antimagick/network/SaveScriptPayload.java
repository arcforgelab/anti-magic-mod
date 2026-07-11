package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SaveScriptPayload(BlockPos controller, String source) implements CustomPacketPayload {
    public static final Type<SaveScriptPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "save_script"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SaveScriptPayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, SaveScriptPayload::controller, ByteBufCodecs.stringUtf8(4096), SaveScriptPayload::source, SaveScriptPayload::new);
    @Override public Type<SaveScriptPayload> type() { return TYPE; }
    public static void handle(SaveScriptPayload payload, IPayloadContext context) { PanelNetwork.saveScript(context, payload); }
}
