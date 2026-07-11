package dev.arcforgelab.antimagick.compat;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Shared guard for vanilla formation code which has no cancellable NeoForge event. */
public final class RitualGuards {
    public static boolean blocksRitual(Level level, BlockPos pos) {
        return blocks(level, pos, CoreProfiles.RITUAL_SUMMONING);
    }

    public static boolean blocks(Level level, BlockPos pos, ResourceLocation category) { return level instanceof ServerLevel serverLevel && DomeNetworkRegistry.profileIdsAt(serverLevel, pos).contains(category); }

    private RitualGuards() {}
}
