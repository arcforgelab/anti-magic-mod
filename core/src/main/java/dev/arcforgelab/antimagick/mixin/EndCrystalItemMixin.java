package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndCrystalItem.class)
final class EndCrystalItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockDragonRitual(UseOnContext context, CallbackInfoReturnable<InteractionResult> callback) {
        if (RitualGuards.blocksRitual(context.getLevel(), context.getClickedPos())) callback.setReturnValue(InteractionResult.FAIL);
    }
}
