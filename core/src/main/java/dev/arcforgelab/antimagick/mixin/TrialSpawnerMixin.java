package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.block.entity.trialspawner.TrialSpawner")
abstract class TrialSpawnerMixin {
    @Inject(method = "tickServer", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockTrial(ServerLevel level, BlockPos pos, boolean ominous, CallbackInfo callback) {
        if (RitualGuards.blocks(level, pos, CoreProfiles.SUPERNATURAL_SPAWNING)) callback.cancel();
    }
}
