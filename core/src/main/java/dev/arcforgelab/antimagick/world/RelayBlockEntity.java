package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/** A relay borrows the controller's profile and radius but must be independently powered. */
public final class RelayBlockEntity extends BlockEntity implements DomeNode {
    private final EnergyStorage energy = new EnergyStorage(500_000, 50_000, 50_000);
    private BlockPos controller;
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
        controller = generator.getBlockPos();
        if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.refresh(serverLevel);
        setChanged();
        return true;
    }

    private GeneratorBlockEntity controller() {
        if (controller == null || level == null || !(level.getBlockEntity(controller) instanceof GeneratorBlockEntity generator)) return null;
        return generator;
    }

    @Override public boolean isDomeActive() { GeneratorBlockEntity generator = controller(); return powered && generator != null && generator.isDomeActive(); }
    @Override public BlockPos center() { return worldPosition; }
    @Override public int radius() { GeneratorBlockEntity generator = controller(); return generator == null ? 0 : generator.radius(); }
    @Override public Set<ResourceLocation> profileIds() { GeneratorBlockEntity generator = controller(); return generator == null ? Set.of() : generator.profileIds(); }
    public EnergyStorage energyStorage() { return energy; }

    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.add(serverLevel, this); }
    @Override public void setRemoved() { if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.remove(serverLevel, this); super.setRemoved(); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        if (controller != null) tag.putLong("Controller", controller.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.receiveEnergy(tag.getInt("Energy"), false);
        controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
    }
}
