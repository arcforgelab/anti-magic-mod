package dev.arcforgelab.antimagick.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Immutable input provided to Core and add-on suppression rules. */
public record SuppressionContext(
        SuppressionAction action,
        ServerLevel level,
        Entity actor,
        ItemStack item,
        Entity subject) {
}
