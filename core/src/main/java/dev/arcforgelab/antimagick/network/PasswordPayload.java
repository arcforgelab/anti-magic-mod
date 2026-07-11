package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** mode: 0=set, 1=unlock, 2=clear. */
public record PasswordPayload(BlockPos controller, byte mode, String password) implements CustomPacketPayload {
    public static final Type<PasswordPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "panel_password"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PasswordPayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, PasswordPayload::controller, ByteBufCodecs.BYTE, PasswordPayload::mode, ByteBufCodecs.stringUtf8(64), PasswordPayload::password, PasswordPayload::new);
    @Override public Type<PasswordPayload> type() { return TYPE; }
    public static void handle(PasswordPayload payload, IPayloadContext context) { PanelNetwork.password(context, payload); }
}
