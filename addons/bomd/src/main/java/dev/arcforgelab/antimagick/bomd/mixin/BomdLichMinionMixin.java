package dev.arcforgelab.antimagick.bomd.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.bomd.AntiMagickBomd;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents the Lich's scheduled minion action without removing the boss. */
@Mixin(targets = {
        "com.cerbon.bosses_of_mass_destruction.entity.custom.lich.MinionAction",
        "com.cerbon.bosses_of_mass_destruction.entity.custom.lich.MinionRageAction"
}, remap = false)
abstract class BomdLichMinionMixin {
    @Inject(method = "perform", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockMinionSummon(CallbackInfoReturnable<Integer> callback) {
        if (isSummonSuppressed()) callback.setReturnValue(0);
    }

    private boolean isSummonSuppressed() {
        try {
            Field entityField = getClass().getDeclaredField("entity");
            entityField.setAccessible(true);
            Object entity = entityField.get(this);
            return entity instanceof Entity boss && SuppressionQueries.isProfileActive(boss, AntiMagickBomd.SUMMONS);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
