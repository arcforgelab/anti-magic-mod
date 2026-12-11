package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes Iron's own passive handlers treat curios as inactive inside an artifact dome. */
@Mixin(value = CurioBaseItem.class, remap = false)
abstract class CurioBaseItemMixin {
    @Inject(method = "isEquippedBy", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$hideEquippedCurio(LivingEntity entity, CallbackInfoReturnable<Boolean> callback) {
        if (entity != null && ((!entity.level().isClientSide
                && SuppressionQueries.isProfileActive(entity, AntiMagickIronsSpells.ARTIFACTS))
                || (entity.level().isClientSide && dev.arcforgelab.antimagick.ironsspells.ArtifactClientState.isSuppressed()))) {
            callback.setReturnValue(false);
        }
    }
}
