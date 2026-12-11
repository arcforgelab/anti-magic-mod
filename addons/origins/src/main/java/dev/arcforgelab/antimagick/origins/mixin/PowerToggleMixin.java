package dev.arcforgelab.antimagick.origins.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.origins.OriginsIntegration;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.iafenvoy.origins.network.ServerNetworkHandler", remap = false)
abstract class PowerToggleMixin {
    @Inject(method = "onPowerToggle", at = @At("HEAD"), cancellable = true, require = 1)
    private static void antimagick$toggle(@Coerce Object payload, IPayloadContext context, CallbackInfo ci) {
        if (SuppressionQueries.isProfileActive(context.player(), OriginsIntegration.ACTIVE)) ci.cancel();
    }
}
