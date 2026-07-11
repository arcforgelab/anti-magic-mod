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
    public static final ResourceLocation TELEPORT = id("teleport");
    public static final ResourceLocation DIMENSION_TRAVEL = id("dimension_travel");
    public static final ResourceLocation TOTEMS = id("totems");
    public static final ResourceLocation SPAWN_EGGS = id("spawn_eggs");
    public static final ResourceLocation ENTITY_ABILITIES = id("entity_abilities");
    public static final ResourceLocation ARCANE_DEVICES = id("arcane_devices");
    public static final ResourceLocation RITUAL_SUMMONING = id("ritual_summoning");
    public static final ResourceLocation SOUL_AND_SCULK = id("soul_and_sculk");
    public static final ResourceLocation END_ARTIFACTS = id("end_artifacts");
    public static final ResourceLocation SUPERNATURAL_SPAWNING = id("supernatural_spawning");
    public static final ResourceLocation ILLAGER_MAGIC = id("illager_magic");
    public static final ResourceLocation WORLD_TRANSMUTATIONS = id("world_transmutations");
    public static final ResourceLocation ANOMALOUS_EFFECTS = id("anomalous_effects");
    public static final ResourceLocation DEATH_ARTIFACTS = id("death_artifacts");

    public static void bootstrap() {
        register(ENCHANTMENTS, new CategoryContents(List.of(), List.of(), List.of("minecraft:enchantments", "minecraft:stored_enchantments"), List.of(SuppressionAction.ITEM_USE, SuppressionAction.ATTACK)));
        register(TELEPORT, new CategoryContents(List.of("minecraft:ender_pearl", "minecraft:chorus_fruit"), List.of("minecraft:enderman", "minecraft:shulker"), List.of("teleport"), List.of(SuppressionAction.TELEPORT)));
        register(DIMENSION_TRAVEL, new CategoryContents(List.of("minecraft:ender_eye"), List.of(), List.of("nether_portal", "end_portal", "end_gateway"), List.of(SuppressionAction.DIMENSION_TRAVEL)));
        register(TOTEMS, new CategoryContents(List.of("minecraft:totem_of_undying"), List.of(), List.of("resurrection"), List.of(SuppressionAction.TOTEM_USE)));
        register(SPAWN_EGGS, new CategoryContents(List.of("minecraft:*_spawn_egg"), List.of(), List.of("summoning"), List.of(SuppressionAction.ITEM_USE)));
        register(ENTITY_ABILITIES, new CategoryContents(List.of(), List.of("minecraft:enderman", "minecraft:endermite", "minecraft:shulker", "minecraft:warden", "minecraft:dragon_fireball", "minecraft:fireball", "minecraft:small_fireball", "minecraft:shulker_bullet", "minecraft:wither_skull"), List.of("supernatural_ability"), List.of(SuppressionAction.ENTITY_ABILITY, SuppressionAction.PROJECTILE_SPAWN)));
        register(ARCANE_DEVICES, new CategoryContents(List.of("minecraft:enchanting_table", "minecraft:beacon", "minecraft:conduit"), List.of(), List.of("enchanting", "beacon", "conduit"), List.of(SuppressionAction.BLOCK_USE)));
        register(RITUAL_SUMMONING, new CategoryContents(List.of("minecraft:end_crystal"), List.of("minecraft:wither", "minecraft:iron_golem", "minecraft:snow_golem", "minecraft:ender_dragon"), List.of("ritual"), List.of(SuppressionAction.ENTITY_SPAWN)));
        register(SOUL_AND_SCULK, new CategoryContents(List.of("minecraft:sculk_shrieker", "minecraft:sculk_catalyst"), List.of("minecraft:warden"), List.of("souls", "sculk"), List.of(SuppressionAction.BLOCK_USE, SuppressionAction.ENTITY_SPAWN)));
        register(END_ARTIFACTS, new CategoryContents(List.of("minecraft:ender_pearl", "minecraft:chorus_fruit", "minecraft:ender_eye", "minecraft:ender_chest"), List.of(), List.of("end_gateway", "ender_storage"), List.of(SuppressionAction.ITEM_USE, SuppressionAction.BLOCK_USE)));
        register(SUPERNATURAL_SPAWNING, new CategoryContents(List.of(), List.of("minecraft:phantom", "minecraft:skeleton_horse"), List.of("trial_spawner", "vault"), List.of(SuppressionAction.ENTITY_SPAWN, SuppressionAction.BLOCK_USE)));
        register(ILLAGER_MAGIC, new CategoryContents(List.of(), List.of("minecraft:vex", "minecraft:evoker_fangs"), List.of("evocation", "wololo"), List.of(SuppressionAction.ENTITY_SPAWN, SuppressionAction.PROJECTILE_SPAWN)));
        register(WORLD_TRANSMUTATIONS, new CategoryContents(List.of(), List.of("minecraft:zombified_piglin", "minecraft:witch", "minecraft:charged_creeper"), List.of("lightning_conversion"), List.of(SuppressionAction.ENTITY_CONVERSION)));
        register(ANOMALOUS_EFFECTS, new CategoryContents(List.of(), List.of(), List.of("minecraft:oozing", "minecraft:infested", "minecraft:weaving", "minecraft:wind_charged"), List.of(SuppressionAction.EFFECT)));
        register(DEATH_ARTIFACTS, new CategoryContents(List.of("minecraft:enchanted_golden_apple", "minecraft:respawn_anchor", "minecraft:recovery_compass", "minecraft:echo_shard"), List.of(), List.of("respawn_anchor", "death_memory"), List.of(SuppressionAction.ITEM_USE, SuppressionAction.BLOCK_USE)));
    }

    private static void register(ResourceLocation id, CategoryContents contents) {
        SuppressionCategoryRegistry.register(new SuppressionCategory(id, "category." + id.getNamespace() + "." + id.getPath(), contents),
                context -> VanillaSuppressionRules.suppresses(id, context));
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, path); }
    private CoreProfiles() {}
}
