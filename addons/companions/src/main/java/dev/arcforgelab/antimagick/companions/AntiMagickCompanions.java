package dev.arcforgelab.antimagick.companions;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickCompanions.MOD_ID)
public final class AntiMagickCompanions {
    public static final String MOD_ID = "antimagick_companions";
    public static final ResourceLocation WEAPON_ABILITIES = ResourceLocation.fromNamespaceAndPath(MOD_ID, "weapon_abilities");
    public static final ResourceLocation SUMMONS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "summons");

    public AntiMagickCompanions(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "weapon_abilities", "companions", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "companions", SuppressionAction.ENTITY_SPAWN);
    }
}
