package dev.arcforgelab.antimagick.arsnouveau.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.arsnouveau.AntiMagickArsNouveau;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops an Ars cast before its effects, projectiles, or summons are resolved. */
@Mixin(targets = "com.hollingsworth.arsnouveau.api.spell.SpellResolver", remap = false)
abstract class SpellResolverMixin {
    @Inject(method = "onCast", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockCast(ItemStack stack, Level level, CallbackInfoReturnable<Boolean> callback) {
        if (level instanceof net.minecraft.server.level.ServerLevel && isCasterSuppressed()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "onCastOnBlock(Lnet/minecraft/world/phys/BlockHitResult;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockCastOnBlock(BlockHitResult target, CallbackInfoReturnable<Boolean> callback) {
        if (isCasterSuppressed()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "onCastOnBlock(Lnet/minecraft/world/item/context/UseOnContext;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockCastOnBlockContext(UseOnContext context, CallbackInfoReturnable<Boolean> callback) {
        if (isCasterSuppressed()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "onCastOnEntity", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockCastOnEntity(ItemStack stack, Entity target, InteractionHand hand, CallbackInfoReturnable<Boolean> callback) {
        if (isCasterSuppressed()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "onResolveEffect", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockResolvedEffect(Level level, HitResult target, CallbackInfo callback) {
        if (level instanceof net.minecraft.server.level.ServerLevel && isCasterSuppressed()) {
            callback.cancel();
        }
    }

    @Inject(method = "resume", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockResumedSpell(Level level, CallbackInfo callback) {
        if (level instanceof net.minecraft.server.level.ServerLevel && isCasterSuppressed()) {
            callback.cancel();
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
