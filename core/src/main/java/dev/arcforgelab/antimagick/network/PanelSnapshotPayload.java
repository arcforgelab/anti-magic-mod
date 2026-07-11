package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.PanelClientState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.List;

public record PanelSnapshotPayload(BlockPos controller, String script, String scriptError, boolean passwordSet, boolean authorized, List<RelayMapEntry> relays) implements CustomPacketPayload {
    public static final Type<PanelSnapshotPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "panel_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PanelSnapshotPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PanelSnapshotPayload::controller,
            ByteBufCodecs.stringUtf8(4096), PanelSnapshotPayload::script,
            ByteBufCodecs.stringUtf8(512), PanelSnapshotPayload::scriptError,
            ByteBufCodecs.BOOL, PanelSnapshotPayload::passwordSet,
            ByteBufCodecs.BOOL, PanelSnapshotPayload::authorized,
            RelayMapEntry.STREAM_CODEC.apply(ByteBufCodecs.list(256)), PanelSnapshotPayload::relays,
            PanelSnapshotPayload::new);
    @Override public Type<PanelSnapshotPayload> type() { return TYPE; }
    public static void handle(PanelSnapshotPayload payload, IPayloadContext context) { PanelClientState.accept(payload); }
}
