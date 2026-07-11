package dev.arcforgelab.antimagick.mixin;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cancels every Evoker spell at the shared execution point: fangs, vexes, and wololo. */
@Mixin(targets = "net.minecraft.world.entity.monster.SpellcasterIllager$SpellcasterUseSpellGoal")
abstract class SpellcasterUseSpellGoalMixin {
    @Shadow @Final SpellcasterIllager this$0;

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/SpellcasterIllager$SpellcasterUseSpellGoal;performSpellCasting()V"), cancellable = true)
    private void antimagick$blockEvokerSpell(CallbackInfo callback) {
        if (this$0 instanceof Evoker && DomeNetworkRegistry.profileIdsAt(this$0).contains(CoreProfiles.ILLAGER_MAGIC)) callback.cancel();
    }
}
