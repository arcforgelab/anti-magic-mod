package dev.arcforgelab.antimagick.deeperdarker;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.minecraft.resources.ResourceLocation;

@Mod(AntiMagickDeeperDarker.MOD_ID)
public final class AntiMagickDeeperDarker {
    public static final String MOD_ID = "antimagick_deeperdarker";
    public static final ResourceLocation PORTAL_TRAVEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "portal_travel");
    public AntiMagickDeeperDarker(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "portal_travel", "deeperdarker", SuppressionAction.DIMENSION_TRAVEL);
        AddonCategoryRegistrar.register(MOD_ID, "staff_abilities", "deeperdarker", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN);
    }
}
