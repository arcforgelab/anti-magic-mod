package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

final class VanillaSuppressionRules {
    static final TagKey<EntityType<?>> SUPERNATURAL_ENTITIES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("antimagick", "supernatural_entities"));
    static final TagKey<EntityType<?>> SUPERNATURAL_PROJECTILES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("antimagick", "supernatural_projectiles"));

    static boolean suppresses(ResourceLocation profile, SuppressionContext context) {
        ItemStack item = context.item();
        if (profile.equals(CoreProfiles.ENCHANTMENTS)) return item != null && item.isEnchanted()
                && (context.action() == SuppressionAction.ITEM_USE || context.action() == SuppressionAction.ATTACK);
        if (profile.equals(CoreProfiles.TELEPORT)) return context.action() == SuppressionAction.TELEPORT;
        if (profile.equals(CoreProfiles.DIMENSION_TRAVEL)) return context.action() == SuppressionAction.DIMENSION_TRAVEL;
        if (profile.equals(CoreProfiles.TOTEMS)) return context.action() == SuppressionAction.TOTEM_USE;
        if (profile.equals(CoreProfiles.SPAWN_EGGS)) return context.action() == SuppressionAction.ITEM_USE && item != null && item.getItem() instanceof SpawnEggItem;
        if (profile.equals(CoreProfiles.ARCANE_DEVICES)) return context.action() == SuppressionAction.BLOCK_USE && item != null && item.is(CategoryTags.ARCANE_DEVICES);
        if (profile.equals(CoreProfiles.SOUL_AND_SCULK)) return context.action() == SuppressionAction.BLOCK_USE && item != null && item.is(CategoryTags.SOUL_AND_SCULK);
        if (profile.equals(CoreProfiles.END_ARTIFACTS)) return item != null && item.is(CategoryTags.END_ARTIFACTS) && (context.action() == SuppressionAction.ITEM_USE || context.action() == SuppressionAction.BLOCK_USE);
        if (profile.equals(CoreProfiles.SUPERNATURAL_SPAWNING)) return context.action() == SuppressionAction.BLOCK_USE && item != null && item.is(CategoryTags.SUPERNATURAL_SPAWNING);
        if (profile.equals(CoreProfiles.DEATH_ARTIFACTS)) return item != null && item.is(CategoryTags.DEATH_ARTIFACTS) && (context.action() == SuppressionAction.ITEM_USE || context.action() == SuppressionAction.BLOCK_USE);
        if (context.subject() != null && context.action() == SuppressionAction.ENTITY_SPAWN) {
            EntityType<?> type = context.subject().getType();
            if (profile.equals(CoreProfiles.RITUAL_SUMMONING)) return type.is(CategoryTags.RITUAL_SUMMONING);
            if (profile.equals(CoreProfiles.SOUL_AND_SCULK)) return type.is(CategoryTags.SOUL_AND_SCULK_ENTITIES);
            if (profile.equals(CoreProfiles.SUPERNATURAL_SPAWNING)) return type.is(CategoryTags.SUPERNATURAL_SPAWNING_ENTITIES);
            if (profile.equals(CoreProfiles.ILLAGER_MAGIC)) return type.is(CategoryTags.ILLAGER_MAGIC);
        }
        if (profile.equals(CoreProfiles.WORLD_TRANSMUTATIONS) && context.subject() != null && context.action() == SuppressionAction.ENTITY_CONVERSION) {
            EntityType<?> type = context.subject().getType();
            return type.is(CategoryTags.WORLD_TRANSMUTATIONS);
        }
        if (profile.equals(CoreProfiles.ENTITY_ABILITIES) && context.subject() != null) {
            return context.action() == SuppressionAction.ENTITY_ABILITY && context.subject().getType().is(SUPERNATURAL_ENTITIES)
                    || context.action() == SuppressionAction.PROJECTILE_SPAWN && context.subject().getType().is(SUPERNATURAL_PROJECTILES);
        }
        return false;
    }

    private VanillaSuppressionRules() {}
}
