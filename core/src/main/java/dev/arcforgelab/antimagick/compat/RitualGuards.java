package dev.arcforgelab.antimagick.compat;

import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Shared guard for vanilla formation code which has no cancellable NeoForge event. */
public final class RitualGuards {
    public static boolean blocksRitual(Level level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel && DomeNetworkRegistry.profileIdsAt(serverLevel, pos).contains(CoreProfiles.RITUAL_SUMMONING);
    }

    private RitualGuards() {}
}
