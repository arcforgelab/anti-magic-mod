package dev.arcforgelab.antimagick.origins.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.origins.OriginsIntegration;
import java.util.concurrent.CompletableFuture;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "io.github.apace100.apoli.networking.ModPacketsC2S", remap = false)
abstract class LegacyPowerMixin {
    @Redirect(method = "onUseActivePowers", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/network/handling/IPayloadContext;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<?> antimagick$active(IPayloadContext context, Runnable action) {
        return context.enqueueWork(() -> {
            if (!SuppressionQueries.isProfileActive(context.player(), OriginsIntegration.ACTIVE)) action.run();
        });
    }
}
