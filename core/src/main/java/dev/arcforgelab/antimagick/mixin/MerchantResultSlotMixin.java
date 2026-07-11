package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantResultSlot.class)
abstract class MerchantResultSlotMixin {
    @Shadow @Final private Player player;

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockEnchantedTrade(int amount, CallbackInfoReturnable<ItemStack> callback) {
        MerchantResultSlot slot = (MerchantResultSlot) (Object) this;
        if (slot.getItem().isEnchanted() && DomeNetworkRegistry.profileIdsAt(player).contains(CoreProfiles.ENCHANTMENTS)) callback.setReturnValue(ItemStack.EMPTY);
    }
}
