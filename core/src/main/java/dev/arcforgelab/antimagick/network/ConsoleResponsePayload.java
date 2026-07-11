package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.PanelClientState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConsoleResponsePayload(BlockPos controller, boolean success, List<String> lines) implements CustomPacketPayload {
    private static final int MAX_LINES = 128;
    public static final Type<ConsoleResponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "console_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleResponsePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConsoleResponsePayload::controller,
            ByteBufCodecs.BOOL, ConsoleResponsePayload::success,
            ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(MAX_LINES)), ConsoleResponsePayload::lines,
            ConsoleResponsePayload::new);

    public ConsoleResponsePayload {
        lines = List.copyOf(lines.subList(0, Math.min(lines.size(), MAX_LINES)));
    }

    @Override public Type<ConsoleResponsePayload> type() { return TYPE; }
    public static void handle(ConsoleResponsePayload payload, IPayloadContext context) { PanelClientState.acceptConsoleResponse(payload); }
}
