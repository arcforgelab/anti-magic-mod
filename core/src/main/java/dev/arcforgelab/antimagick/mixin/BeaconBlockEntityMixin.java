package dev.arcforgelab.antimagick.mixin;
import dev.arcforgelab.antimagick.compat.RitualGuards;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BeaconBlockEntity.class) final class BeaconBlockEntityMixin {
 @Inject(method="tick",at=@At("HEAD"),cancellable=true) private static void guard(Level level,BlockPos pos,BlockState state,BeaconBlockEntity beacon,CallbackInfo ci){if(RitualGuards.blocks(level,pos,CoreProfiles.ARCANE_DEVICES))ci.cancel();}
}
