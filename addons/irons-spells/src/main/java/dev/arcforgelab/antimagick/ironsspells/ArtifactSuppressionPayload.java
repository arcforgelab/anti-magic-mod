package dev.arcforgelab.antimagick.ironsspells;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Keeps client-only curio checks consistent with the server-authoritative dome state. */
public record ArtifactSuppressionPayload(boolean suppressed) implements CustomPacketPayload {
    public static final Type<ArtifactSuppressionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AntiMagickIronsSpells.MOD_ID, "artifact_suppression"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactSuppressionPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, ArtifactSuppressionPayload::suppressed,
                    ArtifactSuppressionPayload::new);

    @Override
    public Type<ArtifactSuppressionPayload> type() {
        return TYPE;
    }

    public static void handle(ArtifactSuppressionPayload payload, IPayloadContext context) {
        ArtifactClientState.setSuppressed(payload.suppressed());
    }
}
