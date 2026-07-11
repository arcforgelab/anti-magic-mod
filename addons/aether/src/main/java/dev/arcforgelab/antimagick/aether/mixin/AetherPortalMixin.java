package dev.arcforgelab.antimagick.aether.mixin;

import dev.arcforgelab.antimagick.aether.AntiMagickAether;
import dev.arcforgelab.antimagick.api.SuppressionQueries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.aetherteam.aether.block.portal.AetherPortalBlock", remap = false)
public abstract class AetherPortalMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockAetherTravel(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo callback) {
        if (!level.isClientSide && SuppressionQueries.isProfileActive(entity, AntiMagickAether.PORTAL_TRAVEL)) callback.cancel();
    }
}
