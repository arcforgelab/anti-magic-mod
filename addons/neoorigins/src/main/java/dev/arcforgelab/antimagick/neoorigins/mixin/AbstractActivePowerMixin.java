package dev.arcforgelab.antimagick.neoorigins.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.neoorigins.AntiMagickNeoOrigins;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers active powers invoked by server-side code instead of the normal client payload. */
@Mixin(targets = "com.cyberday1.neoorigins.power.builtin.base.AbstractActivePower", remap = false)
abstract class AbstractActivePowerMixin {
    @Inject(
            method = "onActivated(Lnet/minecraft/server/level/ServerPlayer;Lcom/cyberday1/neoorigins/power/builtin/base/AbstractActivePower$Config;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void antimagick$blockServerActivatedPower(ServerPlayer player, Object configuration, CallbackInfo callback) {
        if (SuppressionQueries.isProfileActive(player, AntiMagickNeoOrigins.ACTIVE_POWERS)) {
            callback.cancel();
        }
    }
}
