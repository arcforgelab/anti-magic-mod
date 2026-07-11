package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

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
        if (profile.equals(CoreProfiles.ARCANE_DEVICES)) return context.action() == SuppressionAction.BLOCK_USE && item != null && (item.is(Blocks.ENCHANTING_TABLE.asItem()) || item.is(Blocks.BEACON.asItem()) || item.is(Blocks.CONDUIT.asItem()));
        if (profile.equals(CoreProfiles.SOUL_AND_SCULK)) return context.action() == SuppressionAction.BLOCK_USE && item != null && (item.is(Blocks.SCULK_SHRIEKER.asItem()) || item.is(Blocks.SCULK_CATALYST.asItem()));
        if (profile.equals(CoreProfiles.END_ARTIFACTS)) return item != null && ((context.action() == SuppressionAction.ITEM_USE && (item.is(Items.ENDER_PEARL) || item.is(Items.CHORUS_FRUIT) || item.is(Items.ENDER_EYE))) || (context.action() == SuppressionAction.BLOCK_USE && item.is(Blocks.ENDER_CHEST.asItem())));
        if (profile.equals(CoreProfiles.SUPERNATURAL_SPAWNING)) return context.action() == SuppressionAction.BLOCK_USE && item != null && (item.is(Blocks.TRIAL_SPAWNER.asItem()) || item.is(Blocks.VAULT.asItem()));
        if (context.subject() != null && context.action() == SuppressionAction.ENTITY_SPAWN) {
            EntityType<?> type = context.subject().getType();
            if (profile.equals(CoreProfiles.RITUAL_SUMMONING)) return type == EntityType.WITHER || type == EntityType.IRON_GOLEM || type == EntityType.SNOW_GOLEM || type == EntityType.ENDER_DRAGON;
            if (profile.equals(CoreProfiles.SOUL_AND_SCULK)) return type == EntityType.WARDEN;
            if (profile.equals(CoreProfiles.SUPERNATURAL_SPAWNING)) return type == EntityType.PHANTOM || type == EntityType.SKELETON_HORSE;
            if (profile.equals(CoreProfiles.ILLAGER_MAGIC)) return type == EntityType.VEX || type == EntityType.EVOKER_FANGS;
        }
        if (profile.equals(CoreProfiles.WORLD_TRANSMUTATIONS) && context.subject() != null && context.action() == SuppressionAction.ENTITY_CONVERSION) {
            EntityType<?> type = context.subject().getType();
            return type == EntityType.ZOMBIFIED_PIGLIN || type == EntityType.WITCH || type == EntityType.CREEPER;
        }
        if (profile.equals(CoreProfiles.ENTITY_ABILITIES) && context.subject() != null) {
            return context.action() == SuppressionAction.ENTITY_ABILITY && context.subject().getType().is(SUPERNATURAL_ENTITIES)
                    || context.action() == SuppressionAction.PROJECTILE_SPAWN && context.subject().getType().is(SUPERNATURAL_PROJECTILES);
        }
        return false;
    }

    private VanillaSuppressionRules() {}
}
