package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.world.DomeNode;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/**
 * Indexes loaded domes into 128-block cells. Queries inspect only nodes whose bounding square
 * reaches the entity's cell, then use an exact circle check. This keeps normal entity ticks from
 * scanning every loaded generator and relay in a dimension.
 */
public final class DomeNetworkRegistry {
    private static final int CELL_SIZE = 128;
    private static final WeakHashMap<ServerLevel, LevelIndex> LEVELS = new WeakHashMap<>();

    /** A server config reload can change the allowed profiles without moving any entity. */
    public static synchronized void invalidateProfiles() {
        LEVELS.values().forEach(LevelIndex::bumpRevision);
    }

    public static synchronized void add(ServerLevel level, DomeNode node) {
        LevelIndex index = LEVELS.computeIfAbsent(level, ignored -> new LevelIndex());
        index.nodes.add(node);
        index.index(node);
        index.bumpRevision();
    }

    public static synchronized void remove(ServerLevel level, DomeNode node) {
        LevelIndex index = LEVELS.get(level);
        if (index == null) return;
        index.unindex(node);
        index.nodes.remove(node);
        index.bumpRevision();
    }

    /** Invalidates entity lookups after a node changes active state or selected profiles. */
    public static synchronized void markDirty(ServerLevel level) {
        LevelIndex index = LEVELS.get(level);
        if (index != null) index.bumpRevision();
    }

    /** Rebuilds coverage after a generator radius or a relay link changes. These changes are rare. */
    public static synchronized void refresh(ServerLevel level) {
        LevelIndex index = LEVELS.get(level);
        if (index == null) return;
        index.cells.clear();
        index.coverage.clear();
        for (DomeNode node : index.nodes) index.index(node);
        index.bumpRevision();
    }

    /** Copies a generator configuration to its loaded remote emitters. */
    public static synchronized void syncLinkedRelays(ServerLevel level, GeneratorBlockEntity generator) {
        LevelIndex index = LEVELS.get(level);
        if (index == null) return;
        boolean changed = false;
        for (DomeNode node : index.nodes) {
            if (node instanceof RelayBlockEntity relay) changed |= relay.syncFrom(generator);
        }
        if (changed) index.bumpRevision();
    }

    public static synchronized List<RelayView> relaysFor(ServerLevel level, GeneratorBlockEntity generator) {
        LevelIndex index = LEVELS.get(level);
        if (index == null) return List.of();
        return index.nodes.stream()
                .filter(RelayBlockEntity.class::isInstance)
                .map(RelayBlockEntity.class::cast)
                .filter(relay -> relay.isLinkedTo(generator))
                .sorted(java.util.Comparator.comparingLong(relay -> relay.getBlockPos().asLong()))
                .map(relay -> new RelayView(relay.getBlockPos(), relay.radius(), relay.isDomeActive(),
                        relay.customName(), relay.operationalStatus(), relay.energyStored()))
                .toList();
    }

    public static synchronized Set<ResourceLocation> profileIdsAt(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return Set.of();
        LevelIndex index = LEVELS.get(level);
        if (index == null) return Set.of();
        long position = entity.blockPosition().asLong();
        EntityCache cached = index.entityCache.get(entity);
        if (cached != null && cached.position == position && cached.revision == index.revision) return cached.profiles;
        Set<ResourceLocation> result = profileIdsAt(level, entity.blockPosition());
        index.entityCache.put(entity, new EntityCache(position, index.revision, result));
        return result;
    }

    public static synchronized Set<ResourceLocation> profileIdsAt(ServerLevel level, BlockPos entityPos) {
        LevelIndex index = LEVELS.get(level);
        if (index == null) return Set.of();
        Set<DomeNode> candidates = index.cells.getOrDefault(cellKey(entityPos), Collections.emptySet());
        Set<ResourceLocation> profiles = new HashSet<>();
        for (DomeNode node : candidates) {
            if (node.isDomeActive() && node.center().distSqr(entityPos) <= (double) node.radius() * node.radius()) {
                profiles.addAll(node.profileIds());
            }
        }

        profiles.removeIf(id -> !dev.arcforgelab.antimagick.config.AntiMagickConfig.integrationEnabled(id.getNamespace()));
        return profiles.isEmpty() ? Set.of() : Set.copyOf(profiles);
    }

    private static long cellKey(BlockPos position) {
        return ChunkPos.asLong(Math.floorDiv(position.getX(), CELL_SIZE), Math.floorDiv(position.getZ(), CELL_SIZE));
    }

    private static long cellKey(int x, int z) { return ChunkPos.asLong(x, z); }

    private static final class LevelIndex {
        private final Set<DomeNode> nodes = new HashSet<>();
        private final Map<Long, Set<DomeNode>> cells = new HashMap<>();
        private final Map<DomeNode, Set<Long>> coverage = new HashMap<>();
        private final Map<Entity, EntityCache> entityCache = new WeakHashMap<>();
        private long revision;

        private void index(DomeNode node) {
            int radius = node.radius();
            BlockPos center = node.center();
            int minX = Math.floorDiv(center.getX() - radius, CELL_SIZE);
            int maxX = Math.floorDiv(center.getX() + radius, CELL_SIZE);
            int minZ = Math.floorDiv(center.getZ() - radius, CELL_SIZE);
            int maxZ = Math.floorDiv(center.getZ() + radius, CELL_SIZE);
            Set<Long> nodeCoverage = new HashSet<>();
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    long cell = cellKey(x, z);
                    cells.computeIfAbsent(cell, ignored -> new HashSet<>()).add(node);
                    nodeCoverage.add(cell);
                }
            }
            coverage.put(node, nodeCoverage);
        }

        private void unindex(DomeNode node) {
            Set<Long> nodeCoverage = coverage.remove(node);
            if (nodeCoverage == null) return;
            for (long cell : nodeCoverage) {
                Set<DomeNode> cellNodes = cells.get(cell);
                if (cellNodes == null) continue;
                cellNodes.remove(node);
                if (cellNodes.isEmpty()) cells.remove(cell);
            }
        }

        private void bumpRevision() {
            revision++;
            entityCache.clear();
        }
    }

    private record EntityCache(long position, long revision, Set<ResourceLocation> profiles) {}
    public record RelayView(BlockPos position, int radius, boolean active, String name, String status, int energy) {
        public RelayView(BlockPos position, int radius, boolean active) { this(position, radius, active, "", active ? "active" : "inactive", 0); }
    }
    private DomeNetworkRegistry() {}
}
