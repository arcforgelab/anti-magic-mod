package dev.arcforgelab.antimagick.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Registry used by the controller console and add-ons. Rules remain compatible with the original Core API. */
public final class SuppressionCategoryRegistry {
    private static final Map<ResourceLocation, SuppressionCategory> CATEGORIES = new LinkedHashMap<>();

    public static void register(SuppressionCategory category, SuppressionRule rule) {
        CATEGORIES.put(category.id(), category);
        SuppressionProfileRegistry.register(new SuppressionProfile(category.id(), category.translationKey()), rule);
    }

    public static SuppressionCategory get(ResourceLocation id) { return CATEGORIES.get(id); }

    public static List<SuppressionCategory> categories() {
        List<SuppressionCategory> result = new ArrayList<>(CATEGORIES.values());
        result.sort(Comparator.comparing(category -> category.id().toString()));
        return List.copyOf(result);
    }

    private SuppressionCategoryRegistry() {}
}
