package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops mob spells before their pre-cast side effects while preserving ordinary mob combat. */
@Mixin(value = AbstractSpellCastingMob.class, remap = false)
abstract class MagicMobCastingMixin {
    @Inject(method = "initiateCastSpell", at = @At("HEAD"), cancellable = true, remap = false)
    private void antimagick$blockMobSpell(AbstractSpell spell, int spellLevel, CallbackInfo callback) {
        Entity caster = (Entity) (Object) this;
        if (!caster.level().isClientSide
                && SuppressionQueries.isProfileActive(caster, AntiMagickIronsSpells.SPELLS)) {
            callback.cancel();
        }
    }
}
