package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SpawnEggItem;

final class VanillaSuppressionRules {
    static final TagKey<EntityType<?>> SUPERNATURAL_ENTITIES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("antimagick", "supernatural_entities"));
    static final TagKey<EntityType<?>> SUPERNATURAL_PROJECTILES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("antimagick", "supernatural_projectiles"));

    static boolean suppresses(ResourceLocation profile, SuppressionContext context) {
        ItemStack item = context.item();
        if (profile.equals(CoreProfiles.EFFECTS)) return context.action() == SuppressionAction.EFFECT;
        if (profile.equals(CoreProfiles.POTIONS)) return context.action() == SuppressionAction.ITEM_USE && item != null && item.getItem() instanceof PotionItem;
        if (profile.equals(CoreProfiles.ENCHANTMENTS)) return item != null && item.isEnchanted()
                && (context.action() == SuppressionAction.ITEM_USE || context.action() == SuppressionAction.ATTACK);
        if (profile.equals(CoreProfiles.ELYTRA)) return context.action() == SuppressionAction.ITEM_USE && item != null && item.is(Items.ELYTRA);
        if (profile.equals(CoreProfiles.TELEPORT)) return context.action() == SuppressionAction.TELEPORT;
        if (profile.equals(CoreProfiles.DIMENSION_TRAVEL)) return context.action() == SuppressionAction.DIMENSION_TRAVEL;
        if (profile.equals(CoreProfiles.TOTEMS)) return context.action() == SuppressionAction.TOTEM_USE;
        if (profile.equals(CoreProfiles.SPAWN_EGGS)) return context.action() == SuppressionAction.ITEM_USE && item != null && item.getItem() instanceof SpawnEggItem;
        if (profile.equals(CoreProfiles.ENTITY_ABILITIES) && context.subject() != null) {
            return context.action() == SuppressionAction.ENTITY_ABILITY && context.subject().getType().is(SUPERNATURAL_ENTITIES)
                    || context.action() == SuppressionAction.PROJECTILE_SPAWN && context.subject().getType().is(SUPERNATURAL_PROJECTILES);
        }
        return false;
    }

    private VanillaSuppressionRules() {}
}
