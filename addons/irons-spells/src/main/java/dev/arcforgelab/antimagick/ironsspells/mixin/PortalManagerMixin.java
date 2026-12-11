package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.capabilities.magic.PortalManager;
import io.redspace.ironsspellbooks.entity.spells.portal.PortalEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Denies an existing Iron's portal without destroying it for players outside the dome. */
@Mixin(value = PortalManager.class, remap = false)
abstract class PortalManagerMixin {
    @Inject(method = "canUsePortal(Lio/redspace/ironsspellbooks/entity/spells/portal/PortalEntity;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockPortalTravel(PortalEntity portal, Entity traveler,
            CallbackInfoReturnable<Boolean> callback) {
        if (!traveler.level().isClientSide
                && (SuppressionQueries.isProfileActive(traveler, AntiMagickIronsSpells.PORTAL_TRAVEL)
                || SuppressionQueries.isProfileActive(portal, AntiMagickIronsSpells.PORTAL_TRAVEL))) {
            callback.setReturnValue(false);
        }
    }
}
