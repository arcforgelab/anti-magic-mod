package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.capabilities.magic.PortalManager;
import io.redspace.ironsspellbooks.entity.spells.portal.PortalEntity;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
        if (portal == null || traveler == null || !(traveler.level() instanceof ServerLevel level)) return;
        if (SuppressionQueries.isProfileActive(traveler, AntiMagickIronsSpells.PORTAL_TRAVEL)
                || SuppressionQueries.isProfileActive(portal, AntiMagickIronsSpells.PORTAL_TRAVEL)) {
            callback.setReturnValue(false);
            return;
        }
        // An entrance outside the field must not bypass protection of its destination.
        var data = ((PortalManager) (Object) this).getPortalData(portal);
        if (data == null) return;
        var destination = portal.getUUID().equals(data.portalEntityId1) ? data.globalPos2
                : portal.getUUID().equals(data.portalEntityId2) ? data.globalPos1 : null;
        if (destination == null) return;
        var target = level.getServer().getLevel(destination.dimension());
        if (target != null && DomeNetworkRegistry.profileIdsAt(target, BlockPos.containing(destination.pos()))
                .contains(AntiMagickIronsSpells.PORTAL_TRAVEL)) callback.setReturnValue(false);
    }
}
