package dev.arcforgelab.antimagick.deeperdarker.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.deeperdarker.AntiMagickDeeperDarker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.kyanite.deeperdarker.content.blocks.OthersidePortalBlock", remap = false)
public abstract class OthersidePortalMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockOthersideTravel(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo callback) {
        if (!level.isClientSide && SuppressionQueries.isProfileActive(entity, AntiMagickDeeperDarker.PORTAL_TRAVEL)) callback.cancel();
    }
}
