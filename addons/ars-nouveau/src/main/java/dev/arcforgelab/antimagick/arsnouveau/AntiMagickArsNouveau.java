package dev.arcforgelab.antimagick.arsnouveau;

import dev.arcforgelab.antimagick.api.SuppressionContext;
import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickArsNouveau.MOD_ID)
public final class AntiMagickArsNouveau {
    public static final String MOD_ID = "antimagick_ars_nouveau";
    public static final ResourceLocation ARS_SPELLS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "ars_spells");

    public AntiMagickArsNouveau(IEventBus modBus, ModContainer container) {
        SuppressionCategoryRegistry.register(new SuppressionCategory(ARS_SPELLS, "category.antimagick_ars_nouveau.ars_spells", CategoryContents.empty()), AntiMagickArsNouveau::matchesArs);
    }

    private static boolean matchesArs(SuppressionContext context) {
        return context.item() != null && !context.item().isEmpty() && BuiltInRegistries.ITEM.getKey(context.item().getItem()).getNamespace().equals("ars_nouveau")
                || context.subject() != null && BuiltInRegistries.ENTITY_TYPE.getKey(context.subject().getType()).getNamespace().equals("ars_nouveau");
    }
}
