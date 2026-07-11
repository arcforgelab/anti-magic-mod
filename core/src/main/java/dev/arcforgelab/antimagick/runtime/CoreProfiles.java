package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.api.SuppressionProfile;
import dev.arcforgelab.antimagick.api.SuppressionProfileRegistry;
import net.minecraft.resources.ResourceLocation;

/** Stable IDs persisted by generator block entities. */
public final class CoreProfiles {
    public static final ResourceLocation EFFECTS = id("effects");
    public static final ResourceLocation POTIONS = id("potions");
    public static final ResourceLocation ENCHANTMENTS = id("enchantments");
    public static final ResourceLocation ELYTRA = id("elytra");
    public static final ResourceLocation TELEPORT = id("teleport");
    public static final ResourceLocation DIMENSION_TRAVEL = id("dimension_travel");
    public static final ResourceLocation TOTEMS = id("totems");
    public static final ResourceLocation SPAWN_EGGS = id("spawn_eggs");
    public static final ResourceLocation ENTITY_ABILITIES = id("entity_abilities");

    public static void bootstrap() {
        register(EFFECTS);
        register(POTIONS);
        register(ENCHANTMENTS);
        register(ELYTRA);
        register(TELEPORT);
        register(DIMENSION_TRAVEL);
        register(TOTEMS);
        register(SPAWN_EGGS);
        register(ENTITY_ABILITIES);
    }

    private static void register(ResourceLocation id) {
        SuppressionProfileRegistry.register(new SuppressionProfile(id, "profile." + id.getNamespace() + "." + id.getPath()),
                context -> VanillaSuppressionRules.suppresses(id, context));
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, path); }
    private CoreProfiles() {}
}
