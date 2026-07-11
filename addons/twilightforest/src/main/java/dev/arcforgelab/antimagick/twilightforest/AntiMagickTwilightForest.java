package dev.arcforgelab.antimagick.twilightforest;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.minecraft.resources.ResourceLocation;

@Mod(AntiMagickTwilightForest.MOD_ID)
public final class AntiMagickTwilightForest {
    public static final String MOD_ID = "antimagick_twilightforest";
    public static final ResourceLocation PORTAL_TRAVEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "portal_travel");
    public static final ResourceLocation SUMMONS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "summons");
    public AntiMagickTwilightForest(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "portal_travel", "twilightforest", SuppressionAction.DIMENSION_TRAVEL);
        AddonCategoryRegistrar.register(MOD_ID, "magic_wands", "twilightforest", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "twilightforest", SuppressionAction.ENTITY_SPAWN);
        AddonCategoryRegistrar.register(MOD_ID, "supernatural_boss_actions", "twilightforest", SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
    }
}
