package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.world.DomeNode;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Keeps only loaded nodes. This avoids ticking or scanning an entire 1024-block sphere. */
public final class DomeNetworkRegistry {
    private static final WeakHashMap<ServerLevel, Set<DomeNode>> NODES = new WeakHashMap<>();

    public static synchronized void add(ServerLevel level, DomeNode node) {
        NODES.computeIfAbsent(level, ignored -> ConcurrentHashMap.newKeySet()).add(node);
    }

    public static synchronized void remove(ServerLevel level, DomeNode node) {
        Set<DomeNode> nodes = NODES.get(level);
        if (nodes != null) nodes.remove(node);
    }

    public static synchronized Set<ResourceLocation> profileIdsAt(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return Set.of();
        Set<DomeNode> nodes = NODES.getOrDefault(level, Collections.emptySet());
        Set<ResourceLocation> result = new HashSet<>();
        for (DomeNode node : nodes) {
            if (node.isDomeActive() && node.center().distSqr(entity.blockPosition()) <= (double) node.radius() * node.radius()) {
                result.addAll(node.profileIds());
            }
        }
        return result;
    }

    private DomeNetworkRegistry() {}
}
