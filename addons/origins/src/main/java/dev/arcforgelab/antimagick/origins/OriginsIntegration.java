package dev.arcforgelab.antimagick.origins;

import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod("antimagick_origins")
public final class OriginsIntegration {
    public static final ResourceLocation ACTIVE = ResourceLocation.fromNamespaceAndPath("antimagick_origins", "active_powers");

    public OriginsIntegration() {
        if (!ModList.get().isLoaded("origins")) return;
        SuppressionCategoryRegistry.register(new SuppressionCategory(ACTIVE,
                "category.antimagick_origins.active_powers", CategoryContents.empty()), context -> false);
    }
}
