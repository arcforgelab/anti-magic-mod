package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.item.curios.WickedBoneRingItem;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents the Wicked Bone Ring from adding ricochets when only artifacts are suppressed. */
@Mixin(value = WickedBoneRingItem.class, remap = false)
abstract class WickedBoneRingMixin {
    @Inject(method = "handleAbility", at = @At("HEAD"), cancellable = true, remap = false)
    private static void antimagick$blockRicochetArtifact(EntityJoinLevelEvent event, CallbackInfo callback) {
        if (event.getEntity() instanceof AbstractMagicProjectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner != null && !owner.level().isClientSide
                    && SuppressionQueries.isProfileActive(owner, AntiMagickIronsSpells.ARTIFACTS)) {
                callback.cancel();
            }
        }
    }
}
