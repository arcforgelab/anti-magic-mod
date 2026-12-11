package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 0 changes credentials with the current password; 1 resets the owner's local account. */
public record AccountSettingsPayload(BlockPos controller, byte mode, String currentPassword, String newLogin, String newPassword) implements CustomPacketPayload {
    public static final Type<AccountSettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "account_settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AccountSettingsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AccountSettingsPayload::controller,
            ByteBufCodecs.BYTE, AccountSettingsPayload::mode,
            ByteBufCodecs.stringUtf8(64), AccountSettingsPayload::currentPassword,
            ByteBufCodecs.stringUtf8(32), AccountSettingsPayload::newLogin,
            ByteBufCodecs.stringUtf8(64), AccountSettingsPayload::newPassword,
            AccountSettingsPayload::new);
    @Override public Type<AccountSettingsPayload> type() { return TYPE; }
    public static void handle(AccountSettingsPayload payload, IPayloadContext context) { PanelNetwork.accountSettings(context, payload); }
}
