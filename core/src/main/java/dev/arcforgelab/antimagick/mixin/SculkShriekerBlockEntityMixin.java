package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SculkShriekerBlockEntity.class)
final class SculkShriekerBlockEntityMixin {
    @Inject(method = "tryRespond", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockWarning(ServerLevel level, CallbackInfo callback) {
        SculkShriekerBlockEntity self = (SculkShriekerBlockEntity) (Object) this;
        if (RitualGuards.blocks(level, self.getBlockPos(), CoreProfiles.SOUL_AND_SCULK)) callback.cancel();
    }
}
