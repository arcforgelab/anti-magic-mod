package dev.arcforgelab.antimagick.api;

import dev.arcforgelab.antimagick.runtime.SuppressionService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Server-side query methods for add-ons. */
public final class SuppressionQueries {
    public static boolean isSuppressed(SuppressionContext context) { return SuppressionService.isSuppressed(context); }
    public static boolean isProfileActive(Entity entity, ResourceLocation profile) { return SuppressionService.isProfileActive(entity, profile); }
    private SuppressionQueries() {}
}
