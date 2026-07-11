package dev.arcforgelab.antimagick.twilightforest.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.twilightforest.AntiMagickTwilightForest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "twilightforest.block.TFPortalBlock", remap = false)
public abstract class TwilightPortalMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockTwilightTravel(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo callback) {
        if (!level.isClientSide && SuppressionQueries.isProfileActive(entity, AntiMagickTwilightForest.PORTAL_TRAVEL)) callback.cancel();
    }
}
