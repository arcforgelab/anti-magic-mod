package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DragonEggBlock.class)
abstract class DragonEggBlockMixin {
    @Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockEgg(BlockState state, Level level, BlockPos pos, CallbackInfo callback) {
        if (RitualGuards.blocks(level, pos, CoreProfiles.END_ARTIFACTS)) callback.cancel();
    }
}
