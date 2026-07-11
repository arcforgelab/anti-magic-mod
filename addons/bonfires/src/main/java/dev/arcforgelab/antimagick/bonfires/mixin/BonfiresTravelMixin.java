package dev.arcforgelab.antimagick.bonfires.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.bonfires.AntiMagickBonfires;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "wehavecookies56.bonfires.packets.server.Travel", remap = false)
public abstract class BonfiresTravelMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockBonfireTravel(IPayloadContext context, CallbackInfo callback) {
        if (context.player() instanceof ServerPlayer player && SuppressionQueries.isProfileActive(player, AntiMagickBonfires.BONFIRE_TRAVEL)) callback.cancel();
    }
}
