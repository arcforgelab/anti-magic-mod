package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.AntiMagickClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ScreenFlashPayload() implements CustomPacketPayload {
    public static final Type<ScreenFlashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "containment_flash"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScreenFlashPayload> STREAM_CODEC = StreamCodec.unit(new ScreenFlashPayload());
    @Override public Type<ScreenFlashPayload> type() { return TYPE; }
    public static void handle(ScreenFlashPayload payload, IPayloadContext context) { AntiMagickClient.triggerContainmentFlash(); }
}
