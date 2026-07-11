package dev.arcforgelab.antimagick.avmstaff;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickAvmStaff.MOD_ID)
public final class AntiMagickAvmStaff {
    public static final String MOD_ID = "antimagick_avm_staff";
    public AntiMagickAvmStaff(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "staff_abilities", "avm_staff", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "avm_staff", SuppressionAction.ENTITY_SPAWN);
    }
}
