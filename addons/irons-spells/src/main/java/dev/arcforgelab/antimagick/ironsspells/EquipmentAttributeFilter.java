package dev.arcforgelab.antimagick.ironsspells;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/** Calculates an attribute without magic modifiers contributed by equipped Iron's Spells items. */
public final class EquipmentAttributeFilter {
    public static Double filteredValue(LivingEntity entity, Holder<Attribute> attribute,
            boolean suppressEquipment, boolean suppressArtifacts) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return null;

        Set<ResourceLocation> suppressedIds = new HashSet<>();
        if (suppressEquipment && isMagicAttribute(attribute)) {
            suppressedIds.addAll(equippedMagicModifierIds(entity, attribute));
        }
        if (suppressArtifacts) {
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (isCurioModifier(modifier.id())) suppressedIds.add(modifier.id());
            }
        }
        if (suppressedIds.isEmpty()) return null;

        double base = instance.getBaseValue();
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!suppressedIds.contains(modifier.id()) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                base += modifier.amount();
            }
        }

        double value = base;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!suppressedIds.contains(modifier.id()) && modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                value += base * modifier.amount();
            }
        }
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!suppressedIds.contains(modifier.id()) && modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                value *= 1.0D + modifier.amount();
            }
        }
        return attribute.value().sanitizeValue(value);
    }

    private static Set<ResourceLocation> equippedMagicModifierIds(LivingEntity entity, Holder<Attribute> queriedAttribute) {
        Set<ResourceLocation> result = new HashSet<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty() || !isIronSpellsItem(stack)) continue;
            stack.forEachModifier(slot, (attribute, modifier) -> {
                if (attribute.equals(queriedAttribute)
                        && modifier.id().getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID)) {
                    result.add(modifier.id());
                }
            });
        }
        return result;
    }

    private static boolean isIronSpellsItem(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID);
    }

    private static boolean isMagicAttribute(Holder<Attribute> attribute) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        return id != null && id.getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID);
    }

    private static boolean isCurioModifier(ResourceLocation id) {
        if (!id.getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID)) return false;
        String path = id.getPath();
        return path.startsWith("ring_") || path.startsWith("necklace_") || path.startsWith("spellbook_");
    }

    private EquipmentAttributeFilter() {}
}
