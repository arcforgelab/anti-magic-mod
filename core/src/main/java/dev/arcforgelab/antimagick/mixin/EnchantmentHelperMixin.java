package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
    @Inject(method = "doPostAttackEffects", at = @At("HEAD"), cancellable = true)
    private static void antimagick$blockPassiveEffects(ServerLevel level, Entity victim, DamageSource source, CallbackInfo callback) {
        if (victim instanceof LivingEntity living && !(living instanceof net.minecraft.server.level.ServerPlayer)
                && DomeNetworkRegistry.profileIdsAt(living).contains(CoreProfiles.ENCHANTMENTS)) callback.cancel();
    }
}
