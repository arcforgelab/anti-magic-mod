package dev.arcforgelab.antimagick.world;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public interface DomeNode {
    boolean isDomeActive();
    BlockPos center();
    int radius();
    Set<ResourceLocation> profileIds();
}
