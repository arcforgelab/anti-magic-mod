package dev.arcforgelab.antimagick.neoorigins.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.neoorigins.AntiMagickNeoOrigins;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rejects client requests for NeoOrigins active powers before they are queued on the server. */
@Mixin(targets = "com.cyberday1.neoorigins.network.NeoOriginsNetwork", remap = false)
abstract class NeoOriginsNetworkMixin {
    @Inject(method = "handleActivatePower", at = @At("HEAD"), cancellable = true, remap = false)
    private static void antimagick$blockActivePower(Object payload, IPayloadContext context, CallbackInfo callback) {
        if (isSuppressed(context)) {
            callback.cancel();
        }
    }

    @Inject(method = "handleActivateClassPower", at = @At("HEAD"), cancellable = true, remap = false)
    private static void antimagick$blockClassPower(Object payload, IPayloadContext context, CallbackInfo callback) {
        if (isSuppressed(context)) {
            callback.cancel();
        }
    }

    @Inject(method = "handleAirJump", at = @At("HEAD"), cancellable = true, remap = false)
    private static void antimagick$blockAirJump(Object payload, IPayloadContext context, CallbackInfo callback) {
        if (isSuppressed(context)) {
            callback.cancel();
        }
    }

    private static boolean isSuppressed(IPayloadContext context) {
        return context.player() instanceof ServerPlayer player
                && SuppressionQueries.isProfileActive(player, AntiMagickNeoOrigins.ACTIVE_POWERS);
    }
}
