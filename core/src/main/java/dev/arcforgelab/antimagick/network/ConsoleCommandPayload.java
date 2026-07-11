package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConsoleCommandPayload(BlockPos controller, String command) implements CustomPacketPayload {
    public static final Type<ConsoleCommandPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "console_command"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleCommandPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConsoleCommandPayload::controller,
            ByteBufCodecs.stringUtf8(256), ConsoleCommandPayload::command,
            ConsoleCommandPayload::new);
    @Override public Type<ConsoleCommandPayload> type() { return TYPE; }
    public static void handle(ConsoleCommandPayload payload, IPayloadContext context) { PanelNetwork.consoleCommand(context, payload); }
}
