package dev.arcforgelab.antimagick.arsnouveau.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.arsnouveau.AntiMagickArsNouveau;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops an Ars cast before its effects, projectiles, or summons are resolved. */
@Mixin(targets = "com.hollingsworth.arsnouveau.api.spell.SpellResolver", remap = false)
abstract class SpellResolverMixin {
    @Inject(method = "onCast", at = @At("HEAD"), cancellable = true)
    private void antimagick$blockCast(ItemStack stack, Level level, CallbackInfoReturnable<Boolean> callback) {
        if (level instanceof net.minecraft.server.level.ServerLevel && isCasterSuppressed()) {
            callback.setReturnValue(false);
        }
    }

    private boolean isCasterSuppressed() {
        try {
            Field contextField = getClass().getField("spellContext");
            Object context = contextField.get(this);
            Method casterMethod = context.getClass().getMethod("getUnwrappedCaster");
            Object caster = casterMethod.invoke(context);
            return caster instanceof ServerPlayer player
                    && SuppressionQueries.isProfileActive(player, AntiMagickArsNouveau.SPELLS);
        } catch (ReflectiveOperationException ignored) {
            // An Ars API update must not prevent the addon from loading.
            return false;
        }
    }
}
