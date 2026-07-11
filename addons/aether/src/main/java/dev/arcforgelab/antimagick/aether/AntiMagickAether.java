package dev.arcforgelab.antimagick.aether;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.minecraft.resources.ResourceLocation;

@Mod(AntiMagickAether.MOD_ID)
public final class AntiMagickAether {
    public static final String MOD_ID = "antimagick_aether";
    public static final ResourceLocation PORTAL_TRAVEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "portal_travel");
    public AntiMagickAether(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "portal_travel", "aether", SuppressionAction.DIMENSION_TRAVEL);
        AddonCategoryRegistrar.register(MOD_ID, "weapon_abilities", "aether", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
    }
}
