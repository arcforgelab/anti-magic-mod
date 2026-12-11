package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Removes Affinity Ring levels without overwriting spell-level modifiers from unrelated mods. */
@Mixin(value = AbstractSpell.class, remap = false)
abstract class AbstractSpellMixin {
    @Redirect(method = "getLevelFor", at = @At(value = "INVOKE",
            target = "Ltop/theillusivec4/curios/api/CuriosApi;getCuriosInventory(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"),
            remap = false)
    private Optional<ICuriosItemHandler> antimagick$withoutAffinityCurio(LivingEntity caster) {
        if ((!caster.level().isClientSide
                && SuppressionQueries.isProfileActive(caster, AntiMagickIronsSpells.ARTIFACTS))
                || (caster.level().isClientSide
                && dev.arcforgelab.antimagick.ironsspells.ArtifactClientState.isSuppressed())) {
            return Optional.empty();
        }
        return CuriosApi.getCuriosInventory(caster);
    }
}
