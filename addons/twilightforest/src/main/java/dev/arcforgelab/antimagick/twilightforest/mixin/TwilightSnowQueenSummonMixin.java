package dev.arcforgelab.antimagick.twilightforest.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.twilightforest.AntiMagickTwilightForest;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops only Snow Queen minion creation. */
@Mixin(targets = "twilightforest.entity.boss.SnowQueen", remap = false)
abstract class TwilightSnowQueenSummonMixin {
    @Inject(method = "summonMinionAt", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockSnowQueenSummon(LivingEntity target, CallbackInfo callback) {
        if (SuppressionQueries.isProfileActive((Entity) (Object) this, AntiMagickTwilightForest.SUMMONS)) callback.cancel();
    }
}
