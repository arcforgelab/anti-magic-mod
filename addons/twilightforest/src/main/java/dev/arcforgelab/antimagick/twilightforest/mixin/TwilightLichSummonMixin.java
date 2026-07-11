package dev.arcforgelab.antimagick.twilightforest.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.twilightforest.AntiMagickTwilightForest;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops Lich minion and shadow-clone goals without disabling the Lich's normal combat. */
@Mixin(targets = {
        "twilightforest.entity.ai.goal.LichMinionsGoal",
        "twilightforest.entity.ai.goal.LichShadowsGoal"
}, remap = false)
abstract class TwilightLichSummonMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockLichSummon(CallbackInfo callback) {
        if (isSummonSuppressed()) callback.cancel();
    }

    private boolean isSummonSuppressed() {
        try {
            Field lichField = getClass().getDeclaredField("lich");
            lichField.setAccessible(true);
            Object lich = lichField.get(this);
            return lich instanceof Entity entity && SuppressionQueries.isProfileActive(entity, AntiMagickTwilightForest.SUMMONS);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
