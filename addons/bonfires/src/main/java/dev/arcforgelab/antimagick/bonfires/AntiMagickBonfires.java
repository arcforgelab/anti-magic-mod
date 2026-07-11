package dev.arcforgelab.antimagick.bonfires;

import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickBonfires.MOD_ID)
public final class AntiMagickBonfires {
    public static final String MOD_ID = "antimagick_bonfires";
    public static final ResourceLocation BONFIRE_TRAVEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "bonfire_travel");

    public AntiMagickBonfires(IEventBus modBus, ModContainer container) {
        SuppressionCategoryRegistry.register(new SuppressionCategory(BONFIRE_TRAVEL, "category.antimagick_bonfires.bonfire_travel", CategoryContents.empty()), context -> false);
    }
}
