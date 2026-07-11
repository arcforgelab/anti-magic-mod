package dev.arcforgelab.antimagick.api;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Entity;

/** Reusable category registration for optional integrations. */
public final class AddonCategoryRegistrar {
    public static ResourceLocation register(String addonNamespace, String path, String targetNamespace, SuppressionAction... actions) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(addonNamespace, path);
        Set<SuppressionAction> allowed = Set.of(actions);
        SuppressionCategoryRegistry.register(new SuppressionCategory(id, "category." + addonNamespace + "." + path, CategoryContents.empty()),
                context -> allowed.contains(context.action()) && matchesTarget(context, targetNamespace));
        return id;
    }

    private static boolean matchesTarget(SuppressionContext context, String namespace) {
        if (!context.item().isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(context.item().getItem()).getNamespace().equals(namespace)) return true;
        Entity subject = context.subject();
        if (subject == null || !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(subject.getType()).getNamespace().equals(namespace)) return false;
        // EntityJoinLevelEvent has no spawn reason. Only owner-bound entities are safe to treat as summons here.
        return context.action() != SuppressionAction.ENTITY_SPAWN || subject instanceof OwnableEntity ownable && ownable.getOwner() != null;
    }

    private AddonCategoryRegistrar() {}
}
