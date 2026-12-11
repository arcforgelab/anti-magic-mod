package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** Validates and maintains the passive 3x3x3 containment shell. */
public final class MultiblockStructure {
    private static final WeakHashMap<ServerLevel, Map<BlockPos, GeneratorBlockEntity>> CONTROLLERS = new WeakHashMap<>();

    public static void tryFormAround(ServerLevel level, BlockPos changedPos) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            BlockPos center = changedPos.offset(x, y, z);
            if (isComplete(level, center)) form(level, center);
        }
    }

    public static boolean attachController(ServerLevel level, GeneratorBlockEntity controller) {
        Direction inward = controller.facing();
        BlockPos glassPos = controller.getBlockPos().above().relative(inward);
        BlockPos center = glassPos.relative(inward);
        if (!isComplete(level, center) || !level.getBlockState(glassPos).is(ModBlocks.OBSERVATION_GLASS.get())) {
            controller.clearStructure();
            return false;
        }
        if (controller.ownerId() != null) {
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                if (x == 0 && y == 0 && z == 0) continue;
                var placer = BlockOwnership.ownerOf(level, center.offset(x, y, z));
                if (placer != null && !placer.equals(controller.ownerId())) {
                    controller.clearStructure();
                    return false;
                }
            }
        }
        controller.bindStructure(center);
        CONTROLLERS.computeIfAbsent(level, ignored -> new HashMap<>()).put(center.immutable(), controller);
        return true;
    }

    public static void detachController(ServerLevel level, GeneratorBlockEntity controller) {
        Map<BlockPos, GeneratorBlockEntity> controllers = CONTROLLERS.get(level);
        if (controllers != null) controllers.values().removeIf(value -> value == controller);
    }

    public static void breakPart(ServerLevel level, BlockPos brokenPos, Player breaker) {
        BlockPos center = findFormedCenter(level, brokenPos);
        if (center == null) return;
        GeneratorBlockEntity controller = CONTROLLERS.getOrDefault(level, Map.of()).remove(center);
        if (controller != null) {
            if (controller.isDomeActive()) controller.emergencyShutdown(breaker);
            controller.clearStructure();
        }
        unform(level, center);
    }

    public static GeneratorBlockEntity controllerForPart(ServerLevel level, BlockPos pos) {
        for (Map.Entry<BlockPos, GeneratorBlockEntity> entry : CONTROLLERS.getOrDefault(level, Map.of()).entrySet()) {
            BlockPos center = entry.getKey();
            if (Math.abs(pos.getX() - center.getX()) <= 1 && Math.abs(pos.getY() - center.getY()) <= 1
                    && Math.abs(pos.getZ() - center.getZ()) <= 1 && !pos.equals(center)) return entry.getValue();
        }
        return null;
    }

    public static boolean isComplete(ServerLevel level, BlockPos center) {
        if (!level.getBlockState(center).isAir()) return false;
        int glassCount = 0;
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && y == 0 && z == 0) continue;
            BlockState state = level.getBlockState(center.offset(x, y, z));
            int nonZero = (x == 0 ? 0 : 1) + (y == 0 ? 0 : 1) + (z == 0 ? 0 : 1);
            if (nonZero == 1) {
                if (state.is(ModBlocks.OBSERVATION_GLASS.get())) {
                    if (y != 0) return false;
                    glassCount++;
                }
                else if (!state.is(ModBlocks.FLUX_EMITTER.get())) return false;
            } else if (!state.is(ModBlocks.CONTAINMENT_FRAME.get())) return false;
        }
        return glassCount == 1;
    }

    private static void form(ServerLevel level, BlockPos center) {
        forEachShellPos(center, pos -> {
            BlockState state = level.getBlockState(pos);
            int dx = pos.getX() - center.getX();
            int dy = pos.getY() - center.getY();
            int dz = pos.getZ() - center.getZ();
            if ((dx == 0 ? 0 : 1) + (dy == 0 ? 0 : 1) + (dz == 0 ? 0 : 1) == 1 && state.is(ModBlocks.FLUX_EMITTER.get())) {
                Direction towardCenter = Direction.getNearest(-dx, -dy, -dz);
                if (state.getValue(FluxEmitterBlock.FACING) != towardCenter) state = state.setValue(FluxEmitterBlock.FACING, towardCenter);
            }
            if (state.hasProperty(ModBlockProperties.FORMED) && !state.getValue(ModBlockProperties.FORMED)) {
                level.setBlock(pos, state.setValue(ModBlockProperties.FORMED, true), 3);
            } else if (state.is(ModBlocks.FLUX_EMITTER.get())) {
                level.setBlock(pos, state, 3);
            }
        });
        for (Direction direction : Direction.values()) {
            BlockPos glass = center.relative(direction);
            if (level.getBlockState(glass).is(ModBlocks.OBSERVATION_GLASS.get())
                    && level.getBlockEntity(glass.relative(direction).below()) instanceof GeneratorBlockEntity controller
                    && controller.facing() == direction.getOpposite()) {
                attachController(level, controller);
            }
        }
    }

    private static void unform(ServerLevel level, BlockPos center) {
        forEachShellPos(center, pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(ModBlockProperties.FORMED) && state.getValue(ModBlockProperties.FORMED)) {
                level.setBlock(pos, state.setValue(ModBlockProperties.FORMED, false), 3);
            }
        });
    }

    private static BlockPos findFormedCenter(ServerLevel level, BlockPos partPos) {
        BlockPos bestCenter = null;
        int bestScore = 0;
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            BlockPos center = partPos.offset(x, y, z);
            if (center.equals(partPos)) continue;
            int score = 0;
            for (int sx = -1; sx <= 1; sx++) for (int sy = -1; sy <= 1; sy++) for (int sz = -1; sz <= 1; sz++) {
                if (sx == 0 && sy == 0 && sz == 0) continue;
                BlockState state = level.getBlockState(center.offset(sx, sy, sz));
                if (state.hasProperty(ModBlockProperties.FORMED) && state.getValue(ModBlockProperties.FORMED)) score++;
            }
            if (score > bestScore) { bestCenter = center; bestScore = score; }
        }
        return bestScore >= 12 ? bestCenter : null;
    }

    private static void forEachShellPos(BlockPos center, java.util.function.Consumer<BlockPos> consumer) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x != 0 || y != 0 || z != 0) consumer.accept(center.offset(x, y, z));
        }
    }

    private MultiblockStructure() {}
}
