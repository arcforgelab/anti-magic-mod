package dev.arcforgelab.antimagick.ironsspells.mixin;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import dev.arcforgelab.antimagick.ironsspells.EquipmentAttributeFilter;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes only Iron's Spells equipment bonuses while preserving ordinary armor and weapon stats. */
@Mixin(LivingEntity.class)
abstract class LivingEntityAttributeMixin {
    @Inject(method = "getAttributeValue", at = @At("HEAD"), cancellable = true)
    private void antimagick$withoutMagicEquipment(
            Holder<Attribute> attribute, CallbackInfoReturnable<Double> callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        boolean suppressEquipment = SuppressionQueries.isProfileActive(entity, AntiMagickIronsSpells.EQUIPMENT_PASSIVES);
        boolean suppressArtifacts = SuppressionQueries.isProfileActive(entity, AntiMagickIronsSpells.ARTIFACTS);
        if (!suppressEquipment && !suppressArtifacts) return;

        Double filteredValue = EquipmentAttributeFilter.filteredValue(entity, attribute, suppressEquipment, suppressArtifacts);
        if (filteredValue != null) callback.setReturnValue(filteredValue);
    }
}
