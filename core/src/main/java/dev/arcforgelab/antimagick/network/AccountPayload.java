package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.AntiMagick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** mode: 0=create the first account, 1=authenticate an account session. */
public record AccountPayload(BlockPos controller, byte mode, String login, String password) implements CustomPacketPayload {
    public static final Type<AccountPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "controller_account"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AccountPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AccountPayload::controller,
            ByteBufCodecs.BYTE, AccountPayload::mode,
            ByteBufCodecs.stringUtf8(32), AccountPayload::login,
            ByteBufCodecs.stringUtf8(64), AccountPayload::password,
            AccountPayload::new);
    @Override public Type<AccountPayload> type() { return TYPE; }
    public static void handle(AccountPayload payload, IPayloadContext context) { PanelNetwork.account(context, payload); }
}
