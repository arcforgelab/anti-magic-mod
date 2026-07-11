package dev.arcforgelab.antimagick.api;

import net.minecraft.resources.ResourceLocation;

/** A console-addressable class of items, entities, actions, and properties governed by one rule. */
public record SuppressionCategory(ResourceLocation id, String translationKey, CategoryContents contents) {
}
