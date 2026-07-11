package dev.arcforgelab.antimagick.api;

import net.minecraft.resources.ResourceLocation;

/** Metadata for one selectable generator profile. */
public record SuppressionProfile(ResourceLocation id, String translationKey) {
}
