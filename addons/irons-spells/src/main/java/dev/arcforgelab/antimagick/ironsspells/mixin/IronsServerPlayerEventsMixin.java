package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.player.ServerPlayerEvents;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents the Emerald Stoneplate Ring from multiplying XP inside the dome. */
@Mixin(value = ServerPlayerEvents.class, remap = false)
abstract class IronsServerPlayerEventsMixin {
    @Inject(method = "onExperienceDroppedEvent", at = @At("HEAD"), cancellable = true, remap = false)
    private static void antimagick$blockExperienceArtifact(LivingExperienceDropEvent event, CallbackInfo callback) {
        Player player = event.getAttackingPlayer();
        if (player != null && !player.level().isClientSide
                && SuppressionQueries.isProfileActive(player, AntiMagickIronsSpells.ARTIFACTS)) {
            callback.cancel();
        }
    }
}
