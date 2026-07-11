package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.compat.RitualGuards;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SculkCatalystBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.block.entity.SculkCatalystBlockEntity$CatalystListener")
abstract class SculkCatalystListenerMixin {
    @Shadow private PositionSource positionSource;

    @Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockCatalyst(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 origin, CallbackInfoReturnable<Boolean> callback) {
        positionSource.getPosition(level).ifPresent(pos -> {
            if (RitualGuards.blocks(level, net.minecraft.core.BlockPos.containing(pos), CoreProfiles.SOUL_AND_SCULK)) callback.setReturnValue(false);
        });
    }
}
