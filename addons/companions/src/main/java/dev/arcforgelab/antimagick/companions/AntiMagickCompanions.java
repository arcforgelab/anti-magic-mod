package dev.arcforgelab.antimagick.companions;

import dev.arcforgelab.antimagick.api.SuppressionContext;
import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickCompanions.MOD_ID)
public final class AntiMagickCompanions {
    public static final String MOD_ID = "antimagick_companions";
    public static final ResourceLocation BLOOD_ABILITIES = ResourceLocation.fromNamespaceAndPath(MOD_ID, "blood_abilities");

    public AntiMagickCompanions(IEventBus modBus, ModContainer container) {
        SuppressionCategoryRegistry.register(new SuppressionCategory(BLOOD_ABILITIES, "category.antimagick_companions.blood_abilities", CategoryContents.empty()), AntiMagickCompanions::matchesCompanions);
    }

    private static boolean matchesCompanions(SuppressionContext context) {
        return context.item() != null && !context.item().isEmpty() && BuiltInRegistries.ITEM.getKey(context.item().getItem()).getNamespace().equals("companions")
                || context.subject() != null && BuiltInRegistries.ENTITY_TYPE.getKey(context.subject().getType()).getNamespace().equals("companions");
    }
}
