package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Per-dimension placer records also cover passive parts without block entities. */
@EventBusSubscriber(modid = AntiMagick.MOD_ID)
public final class BlockOwnership extends SavedData {
    private static final Factory<BlockOwnership> FACTORY = new Factory<>(BlockOwnership::new, BlockOwnership::load);
    private final Map<Long, UUID> owners = new HashMap<>();
    private static BlockOwnership get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "antimagick_block_owners");
    }
    public static boolean isManaged(BlockState state) {
        return state.is(ModBlocks.GENERATOR.get()) || state.is(ModBlocks.RELAY.get())
                || state.is(ModBlocks.FIELD_COMPRESSOR.get()) || state.is(ModBlocks.CONTAINMENT_FRAME.get())
                || state.is(ModBlocks.FLUX_EMITTER.get()) || state.is(ModBlocks.OBSERVATION_GLASS.get());
    }
    public static UUID ownerOf(ServerLevel level, BlockPos pos) {
        UUID stored = get(level).owners.get(pos.asLong());
        if (stored != null) return stored;
        if (level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) return generator.ownerId();
        if (level.getBlockEntity(pos) instanceof RelayBlockEntity relay) return relay.ownerId();
        if (level.getBlockEntity(pos) instanceof FieldCompressorBlockEntity module) return module.ownerId();
        return null;
    }
    public static void claim(ServerLevel level, BlockPos pos, UUID owner) {
        if (owner != null && get(level).owners.putIfAbsent(pos.asLong(), owner) == null) get(level).setDirty();
    }
    public static void release(ServerLevel level, BlockPos pos) {
        if (get(level).owners.remove(pos.asLong()) != null) get(level).setDirty();
    }
    public static boolean canManage(ServerLevel level, BlockPos pos, Player player) {
        return player != null && player.getUUID().equals(ownerOf(level, pos));
    }
    /** Existing assembled installations have a known owner; never overwrite a recorded placer. */
    public static void migrateStructure(ServerLevel level, GeneratorBlockEntity generator) {
        if (!generator.isStructureReady() || generator.ownerId() == null) return;
        claim(level, generator.getBlockPos(), generator.ownerId());
        BlockPos center = generator.structureCenter();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            BlockPos pos = center.offset(x, y, z);
            if (isManaged(level.getBlockState(pos))) claim(level, pos, generator.ownerId());
        }
        for (Direction side : Direction.values()) {
            BlockPos pos = generator.getBlockPos().relative(side);
            if (level.getBlockEntity(pos) instanceof FieldCompressorBlockEntity module && ownerOf(level, pos) == null) {
                module.setOwner(generator.ownerId());
                claim(level, pos, generator.ownerId());
            }
        }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) recordPlacement(level, snapshot.getPos(), player);
        } else recordPlacement(level, event.getPos(), player);
    }
    public static void recordPlacement(ServerLevel level, BlockPos pos, Player player) {
        if (!isManaged(level.getBlockState(pos))) return;
        if (level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) generator.setOwner(player.getUUID());
        if (level.getBlockEntity(pos) instanceof RelayBlockEntity relay) relay.setOwner(player.getUUID());
        if (level.getBlockEntity(pos) instanceof FieldCompressorBlockEntity module) module.setOwner(player.getUUID());
        UUID owner = ownerOf(level, pos);
        claim(level, pos, owner == null ? player.getUUID() : owner);
    }
    @SubscribeEvent
    public static void breaking(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isManaged(event.getState())
                && !canManage(level, event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.antimagick.maintenance_not_owner"), true);
        }
    }
    @SubscribeEvent
    public static void mining(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && isManaged(level.getBlockState(event.getPos()))
                && !canManage(level, event.getPos(), event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void explosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isManaged(event.getLevel().getBlockState(pos)));
    }
    private static BlockOwnership load(CompoundTag tag, HolderLookup.Provider registries) {
        BlockOwnership state = new BlockOwnership();
        for (Tag value : tag.getList("Owners", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            if (entry.hasUUID("Owner")) state.owners.put(entry.getLong("Pos"), entry.getUUID("Owner"));
        }
        return state;
    }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        owners.forEach((pos, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos);
            entry.putUUID("Owner", owner);
            entries.add(entry);
        });
        tag.put("Owners", entries);
        return tag;
    }
}
