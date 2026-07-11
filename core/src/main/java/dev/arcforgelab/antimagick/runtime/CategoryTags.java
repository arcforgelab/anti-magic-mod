package dev.arcforgelab.antimagick.runtime;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Datapack-extensible contents of Core categories. */
final class CategoryTags {
    static final TagKey<Item> ARCANE_DEVICES = item("arcane_devices");
    static final TagKey<Item> SOUL_AND_SCULK = item("soul_and_sculk");
    static final TagKey<Item> END_ARTIFACTS = item("end_artifacts");
    static final TagKey<Item> SUPERNATURAL_SPAWNING = item("supernatural_spawning");
    static final TagKey<Item> DEATH_ARTIFACTS = item("death_artifacts");
    static final TagKey<EntityType<?>> RITUAL_SUMMONING = entity("ritual_summoning");
    static final TagKey<EntityType<?>> SOUL_AND_SCULK_ENTITIES = entity("soul_and_sculk");
    static final TagKey<EntityType<?>> SUPERNATURAL_SPAWNING_ENTITIES = entity("supernatural_spawning");
    static final TagKey<EntityType<?>> ILLAGER_MAGIC = entity("illager_magic");
    static final TagKey<EntityType<?>> WORLD_TRANSMUTATIONS = entity("world_transmutations");
    static final TagKey<EntityType<?>> LIGHTNING_TRANSMUTATIONS = entity("lightning_transmutations");
    static final TagKey<MobEffect> ANOMALOUS_EFFECTS = TagKey.create(Registries.MOB_EFFECT, id("anomalous_effects"));
    private static TagKey<Item> item(String path) { return TagKey.create(Registries.ITEM, id(path)); }
    private static TagKey<EntityType<?>> entity(String path) { return TagKey.create(Registries.ENTITY_TYPE, id(path)); }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("antimagick", path); }
    private CategoryTags() {}
}
