package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/** A relay stores its controller configuration and remains a separately powered remote emitter. */
public final class RelayBlockEntity extends BlockEntity implements DomeNode {
    private static final int LINK_VERSION = 2;
    private final EnergyStorage energy = new EnergyStorage(500_000, 50_000, 50_000);
    private BlockPos controller;
    private int cachedRadius;
    private int linkVersion;
    private final Set<ResourceLocation> cachedProfileIds = new HashSet<>();
    private final Set<ResourceLocation> readOnlyProfileIds = Collections.unmodifiableSet(cachedProfileIds);
    private boolean powered;
    private int ticksSinceSave;

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RELAY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RelayBlockEntity relay) {
        if (level.isClientSide) return;
        boolean wasPowered = relay.powered;
        relay.powered = level.hasNeighborSignal(pos) && relay.energy.extractEnergy(10, true) == 10;
        if (relay.powered) relay.energy.extractEnergy(10, false);
        if (wasPowered != relay.powered && level instanceof ServerLevel serverLevel) DomeNetworkRegistry.markDirty(serverLevel);
        if (wasPowered != relay.powered || ++relay.ticksSinceSave >= 20) {
            relay.ticksSinceSave = 0;
            relay.setChanged();
        }
    }

    public boolean linkTo(GeneratorBlockEntity generator) {
        if (!generator.isStructureReady()) return false;
        controller = generator.getBlockPos();
        linkVersion = LINK_VERSION;
        syncFrom(generator);
        if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.refresh(serverLevel);
        setChanged();
        return true;
    }

    public boolean syncFrom(GeneratorBlockEntity generator) {
        if (!isLinkedTo(generator)) return false;
        Set<ResourceLocation> profiles = generator.profileIds();
        if (cachedRadius == generator.radius() && cachedProfileIds.equals(profiles)) return false;
        cachedRadius = generator.radius();
        cachedProfileIds.clear();
        cachedProfileIds.addAll(profiles);
        setChanged();
        return true;
    }

    public boolean isLinkedTo(GeneratorBlockEntity generator) { return generator != null && generator.getBlockPos().equals(controller); }

    @Override public boolean isDomeActive() { return powered && cachedRadius > 0 && linkVersion == LINK_VERSION; }
    @Override public BlockPos center() { return worldPosition; }
    @Override public int radius() { return cachedRadius; }
    @Override public Set<ResourceLocation> profileIds() { return readOnlyProfileIds; }
    public EnergyStorage energyStorage() { return energy; }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (controller != null && level.getBlockEntity(controller) instanceof GeneratorBlockEntity generator) syncFrom(generator);
        DomeNetworkRegistry.add(serverLevel, this);
    }
    @Override public void setRemoved() { if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.remove(serverLevel, this); super.setRemoved(); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        if (controller != null) tag.putLong("Controller", controller.asLong());
        tag.putInt("LinkVersion", linkVersion);
        tag.putInt("CachedRadius", cachedRadius);
        ListTag profiles = new ListTag();
        cachedProfileIds.forEach(profile -> profiles.add(StringTag.valueOf(profile.toString())));
        tag.put("CachedProfileIds", profiles);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.receiveEnergy(tag.getInt("Energy"), false);
        controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
        linkVersion = tag.getInt("LinkVersion");
        cachedRadius = tag.getInt("CachedRadius");
        cachedProfileIds.clear();
        if (tag.contains("CachedProfileIds", Tag.TAG_LIST)) {
            for (Tag profile : tag.getList("CachedProfileIds", Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(profile.getAsString());
                if (id != null) cachedProfileIds.add(id);
            }
        }
    }
}
