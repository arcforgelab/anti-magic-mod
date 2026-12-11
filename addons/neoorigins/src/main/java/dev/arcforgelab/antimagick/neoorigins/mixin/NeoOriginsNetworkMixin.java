package dev.arcforgelab.antimagick.neoorigins.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.neoorigins.AntiMagickNeoOrigins;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Rejects client requests for NeoOrigins active powers on the game thread. */
@Mixin(targets = "com.cyberday1.neoorigins.network.NeoOriginsNetwork", remap = false)
abstract class NeoOriginsNetworkMixin {
    @Redirect(
            method = {"handleActivatePower", "handleActivatePowerByKey"},
            require = 2,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/handling/IPayloadContext;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"),
            remap = false
    )
    private static CompletableFuture<?> antimagick$blockActivePower(IPayloadContext context, Runnable work) {
        return enqueueIfAllowed(context, work);
    }

    @Redirect(
            method = "handleActivateClassPower",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/handling/IPayloadContext;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"),
            remap = false
    )
    private static CompletableFuture<?> antimagick$blockClassPower(IPayloadContext context, Runnable work) {
        return enqueueIfAllowed(context, work);
    }

    @Redirect(
            method = "handleAirJump",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/handling/IPayloadContext;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"),
            remap = false
    )
    private static CompletableFuture<?> antimagick$blockAirJump(IPayloadContext context, Runnable work) {
        return enqueueIfAllowed(context, work);
    }

    private static CompletableFuture<?> enqueueIfAllowed(IPayloadContext context, Runnable work) {
        return context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)
                    || !SuppressionQueries.isProfileActive(player, AntiMagickNeoOrigins.ACTIVE_POWERS)) work.run();
        });
    }
}
