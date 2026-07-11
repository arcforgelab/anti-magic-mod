package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CarvedPumpkinBlock.class)
final class CarvedPumpkinBlockMixin {
    @Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockGolem(Level level, BlockPos pos, CallbackInfo callback) {
        if (RitualGuards.blocksRitual(level, pos)) callback.cancel();
    }
}
