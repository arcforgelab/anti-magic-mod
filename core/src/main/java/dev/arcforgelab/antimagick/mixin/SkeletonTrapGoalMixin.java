package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.entity.animal.horse.SkeletonTrapGoal")
abstract class SkeletonTrapGoalMixin {
    @Shadow @Final private SkeletonHorse horse;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockTrap(CallbackInfo callback) {
        if (DomeNetworkRegistry.profileIdsAt(horse).contains(CoreProfiles.WORLD_TRANSMUTATIONS)) callback.cancel();
    }
}
