package dev.arcforgelab.antimagick.network;

import java.util.List;
import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Server measurements for one controller. A zero capacity denotes a legacy snapshot. */
public record PanelTelemetry(int energy, int capacity, int costPerTick, boolean requested,
                             boolean maintenance, boolean formed, String reason, int maxRadius,
                             List<CategoryState> categories) {
    public static final PanelTelemetry EMPTY = new PanelTelemetry(0, 0, 0, false, false, false, "unknown", 1024, List.of());

    public PanelTelemetry {
        Objects.requireNonNull(reason);
        categories = List.copyOf(categories);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, PanelTelemetry> STREAM_CODEC = new StreamCodec<>() {
        @Override public PanelTelemetry decode(RegistryFriendlyByteBuf buffer) {
            return new PanelTelemetry(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                    buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readUtf(64),
                    buffer.readVarInt(), CategoryState.STREAM_CODEC.apply(ByteBufCodecs.list(512)).decode(buffer));
        }
        @Override public void encode(RegistryFriendlyByteBuf buffer, PanelTelemetry value) {
            buffer.writeVarInt(value.energy());
            buffer.writeVarInt(value.capacity());
            buffer.writeVarInt(value.costPerTick());
            buffer.writeBoolean(value.requested());
            buffer.writeBoolean(value.maintenance());
            buffer.writeBoolean(value.formed());
            buffer.writeUtf(value.reason(), 64);
            buffer.writeVarInt(value.maxRadius());
            CategoryState.STREAM_CODEC.apply(ByteBufCodecs.list(512)).encode(buffer, value.categories());
        }
    };

    public record CategoryState(ResourceLocation id, String translationKey, boolean enabled) {
        public CategoryState(ResourceLocation id, boolean enabled) { this(id, id.toLanguageKey("category"), enabled); }
        public static final StreamCodec<RegistryFriendlyByteBuf, CategoryState> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, CategoryState::id,
                ByteBufCodecs.stringUtf8(256), CategoryState::translationKey,
                ByteBufCodecs.BOOL, CategoryState::enabled, CategoryState::new);
    }
}
