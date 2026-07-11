package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Stable IDs persisted by generator block entities. */
public final class CoreProfiles {
    public static final ResourceLocation ENCHANTMENTS = id("enchantments");
    public static final ResourceLocation ELYTRA = id("elytra");
    public static final ResourceLocation TELEPORT = id("teleport");
    public static final ResourceLocation DIMENSION_TRAVEL = id("dimension_travel");
    public static final ResourceLocation TOTEMS = id("totems");
    public static final ResourceLocation SPAWN_EGGS = id("spawn_eggs");
    public static final ResourceLocation ENTITY_ABILITIES = id("entity_abilities");

    public static void bootstrap() {
        register(ENCHANTMENTS, new CategoryContents(List.of(), List.of(), List.of("minecraft:enchantments", "minecraft:stored_enchantments"), List.of(SuppressionAction.ITEM_USE, SuppressionAction.ATTACK)));
        register(ELYTRA, new CategoryContents(List.of("minecraft:elytra"), List.of(), List.of(), List.of(SuppressionAction.ITEM_USE)));
        register(TELEPORT, new CategoryContents(List.of("minecraft:ender_pearl", "minecraft:chorus_fruit"), List.of("minecraft:enderman", "minecraft:shulker"), List.of("teleport"), List.of(SuppressionAction.TELEPORT)));
        register(DIMENSION_TRAVEL, new CategoryContents(List.of("minecraft:ender_eye"), List.of(), List.of("nether_portal", "end_portal", "end_gateway"), List.of(SuppressionAction.DIMENSION_TRAVEL)));
        register(TOTEMS, new CategoryContents(List.of("minecraft:totem_of_undying"), List.of(), List.of("resurrection"), List.of(SuppressionAction.TOTEM_USE)));
        register(SPAWN_EGGS, new CategoryContents(List.of("minecraft:*_spawn_egg"), List.of(), List.of("summoning"), List.of(SuppressionAction.ITEM_USE)));
        register(ENTITY_ABILITIES, new CategoryContents(List.of(), List.of("minecraft:enderman", "minecraft:endermite", "minecraft:shulker", "minecraft:warden", "minecraft:dragon_fireball", "minecraft:fireball", "minecraft:small_fireball", "minecraft:shulker_bullet", "minecraft:wither_skull"), List.of("supernatural_ability"), List.of(SuppressionAction.ENTITY_ABILITY, SuppressionAction.PROJECTILE_SPAWN)));
    }

    private static void register(ResourceLocation id, CategoryContents contents) {
        SuppressionCategoryRegistry.register(new SuppressionCategory(id, "category." + id.getNamespace() + "." + id.getPath(), contents),
                context -> VanillaSuppressionRules.suppresses(id, context));
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, path); }
    private CoreProfiles() {}
}
