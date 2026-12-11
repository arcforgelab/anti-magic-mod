package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.item.curios.FrostwardRing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FrostwardRing.class, remap = false)
abstract class FrostwardRingMixin {
    @Inject(method = "canWalkOnPowderedSnow", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockPowderSnowPassive(ItemStack stack, LivingEntity wearer,
            CallbackInfoReturnable<Boolean> callback) {
        if (!wearer.level().isClientSide
                && SuppressionQueries.isProfileActive(wearer, AntiMagickIronsSpells.ARTIFACTS)) {
            callback.setReturnValue(false);
        }
    }
}
