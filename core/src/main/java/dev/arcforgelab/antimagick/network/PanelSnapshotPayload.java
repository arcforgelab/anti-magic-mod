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

public record PanelSnapshotPayload(BlockPos controller, boolean accountConfigured, boolean authorized, String accountMessage, List<RelayMapEntry> relays, boolean owner, String accountLogin, BlockPos fieldCenter, PanelTelemetry telemetry) implements CustomPacketPayload {
    public PanelSnapshotPayload {
        relays = List.copyOf(relays);
        if (telemetry == null) telemetry = PanelTelemetry.EMPTY;
    }
    public PanelSnapshotPayload(BlockPos controller, boolean accountConfigured, boolean authorized, String accountMessage, List<RelayMapEntry> relays, boolean owner, String accountLogin, BlockPos fieldCenter) {
        this(controller, accountConfigured, authorized, accountMessage, relays, owner, accountLogin, fieldCenter, PanelTelemetry.EMPTY);
    }
    public PanelSnapshotPayload(BlockPos controller, boolean accountConfigured, boolean authorized, String accountMessage, List<RelayMapEntry> relays, boolean owner, String accountLogin) {
        this(controller, accountConfigured, authorized, accountMessage, relays, owner, accountLogin, controller);
    }
    public PanelSnapshotPayload(BlockPos controller, boolean accountConfigured, boolean authorized, String accountMessage, List<RelayMapEntry> relays) {
        this(controller, accountConfigured, authorized, accountMessage, relays, false, "");
    }
    public static final Type<PanelSnapshotPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "panel_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PanelSnapshotPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override public PanelSnapshotPayload decode(RegistryFriendlyByteBuf buffer) {
            return new PanelSnapshotPayload(BlockPos.STREAM_CODEC.decode(buffer), buffer.readBoolean(), buffer.readBoolean(),
                    buffer.readUtf(128), RelayMapEntry.STREAM_CODEC.apply(ByteBufCodecs.list(256)).decode(buffer),
                    buffer.readBoolean(), buffer.readUtf(32), BlockPos.STREAM_CODEC.decode(buffer), PanelTelemetry.STREAM_CODEC.decode(buffer));
        }
        @Override public void encode(RegistryFriendlyByteBuf buffer, PanelSnapshotPayload value) {
            BlockPos.STREAM_CODEC.encode(buffer, value.controller());
            buffer.writeBoolean(value.accountConfigured());
            buffer.writeBoolean(value.authorized());
            buffer.writeUtf(value.accountMessage(), 128);
            RelayMapEntry.STREAM_CODEC.apply(ByteBufCodecs.list(256)).encode(buffer, value.relays());
            buffer.writeBoolean(value.owner());
            buffer.writeUtf(value.accountLogin(), 32);
            BlockPos.STREAM_CODEC.encode(buffer, value.fieldCenter());
            PanelTelemetry.STREAM_CODEC.encode(buffer, value.telemetry());
        }
    };
    @Override public Type<PanelSnapshotPayload> type() { return TYPE; }
    public static void handle(PanelSnapshotPayload payload, IPayloadContext context) { PanelClientState.accept(payload); }
}
