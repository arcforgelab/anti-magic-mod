package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.SlotContext;

/** Stops curio-tick cleansing and teleportation passives without unequipping the item. */
@Mixin(targets = {
        "io.redspace.ironsspellbooks.item.curios.PoisonwardRing",
        "io.redspace.ironsspellbooks.item.curios.FrostwardRing",
        "io.redspace.ironsspellbooks.item.curios.VisibilityRing",
        "io.redspace.ironsspellbooks.item.curios.TeleportationAmuletItem"
}, remap = false)
abstract class CurioTickMixin {
    @Inject(method = "curioTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockCurioTick(SlotContext context, ItemStack stack, CallbackInfo callback) {
        if (!context.entity().level().isClientSide
                && SuppressionQueries.isProfileActive(context.entity(), AntiMagickIronsSpells.ARTIFACTS)) {
            callback.cancel();
        }
    }
}
