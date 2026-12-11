package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.runtime.DomeNetworkState;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/** A relay stores its controller configuration and remains a separately powered remote emitter. */
public final class RelayBlockEntity extends BlockEntity implements DomeNode {
    private static final int LINK_VERSION = 2;
    private final EnergyStorage energy = new EnergyStorage(500_000, 50_000, 50_000);
    private BlockPos controller;
    private UUID networkId;
    private UUID owner;
    private String customName = "";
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
        relay.powered = relay.networkEnabled() && level.hasNeighborSignal(pos) && relay.energy.extractEnergy(10, true) == 10;
        if (relay.powered) relay.energy.extractEnergy(10, false);
        if (wasPowered != relay.powered && level instanceof ServerLevel serverLevel) DomeNetworkRegistry.markDirty(serverLevel);
        if (wasPowered != relay.powered || ++relay.ticksSinceSave >= 20) {
            relay.ticksSinceSave = 0;
            relay.setChanged();
        }
    }

    public boolean linkTo(GeneratorBlockEntity generator) {
        if (!generator.isStructureReady() || owner != null && !owner.equals(generator.ownerId())) return false;
        controller = generator.getBlockPos();
        networkId = generator.networkId();
        owner = generator.ownerId();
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

    public boolean isLinkedTo(GeneratorBlockEntity generator) {
        return generator != null && generator.getBlockPos().equals(controller) && generator.networkId().equals(networkId);
    }

    public boolean canManage(Player player) {
        if (owner != null) return owner.equals(player.getUUID());
        if (controller == null) return false;
        if (level instanceof ServerLevel serverLevel) {
            UUID networkOwner = DomeNetworkState.get(serverLevel).ownerOf(networkId);
            if (networkOwner != null) return networkOwner.equals(player.getUUID());
        }
        if (level != null && level.hasChunkAt(controller) && level.getBlockEntity(controller) instanceof GeneratorBlockEntity generator
                && isLinkedTo(generator)) return generator.isOwner(player.getUUID());
        return false;
    }

    private boolean networkEnabled() {
        return level instanceof ServerLevel serverLevel && DomeNetworkState.get(serverLevel).isEnabled(networkId);
    }

    @Override public boolean isDomeActive() { return powered && cachedRadius > 0 && linkVersion == LINK_VERSION && networkEnabled(); }
    @Override public BlockPos center() { return worldPosition; }
    @Override public int radius() { return cachedRadius; }
    @Override public Set<ResourceLocation> profileIds() { return readOnlyProfileIds; }
    public EnergyStorage energyStorage() { return energy; }
    public int energyStored() { return energy.getEnergyStored(); }
    public String customName() { return customName; }

    /** Empty names restore the default label. Names remain plain text throughout the panel. */
    public boolean rename(Player player, String name) {
        if (!(level instanceof ServerLevel) || player.level() != level || isRemoved() || !canManage(player) || !validName(name)) return false;
        customName = name.strip();
        setChanged();
        return true;
    }

    private static boolean validName(String name) {
        return name != null && name.length() <= 64
                && name.codePoints().noneMatch(c -> Character.isISOControl(c) || Character.getType(c) == Character.FORMAT);
    }

    public String operationalStatus() {
        if (isDomeActive()) return "active";
        if (controller == null || networkId == null || cachedRadius <= 0 || linkVersion != LINK_VERSION) return "unlinked";
        if (!networkEnabled()) return "network_stopped";
        if (level == null || !level.hasNeighborSignal(worldPosition)) return "no_redstone";
        if (energy.getEnergyStored() < 10) return "no_energy";
        return "inactive";
    }
    public UUID ownerId() {
        if (owner != null) return owner;
        if (level instanceof ServerLevel server) {
            UUID inherited = DomeNetworkState.get(server).ownerOf(networkId);
            if (inherited != null) return inherited;
            if (controller != null && server.hasChunkAt(controller) && server.getBlockEntity(controller) instanceof GeneratorBlockEntity generator
                    && isLinkedTo(generator)) return generator.ownerId();
        }
        return null;
    }
    public void setOwner(UUID value) { if (owner == null && value != null) { owner = value; setChanged(); } }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (controller != null && level.hasChunkAt(controller) && level.getBlockEntity(controller) instanceof GeneratorBlockEntity generator) {
            syncFrom(generator);
        }
        if (owner == null && networkId != null) owner = DomeNetworkState.get(serverLevel).ownerOf(networkId);
        BlockOwnership.claim(serverLevel, worldPosition, owner);
        DomeNetworkRegistry.add(serverLevel, this);
    }
    @Override public void setRemoved() { if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.remove(serverLevel, this); super.setRemoved(); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putString("RelayName", customName);
        if (controller != null) tag.putLong("Controller", controller.asLong());
        if (networkId != null) tag.putUUID("NetworkId", networkId);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("LinkVersion", linkVersion);
        tag.putInt("CachedRadius", cachedRadius);
        ListTag profiles = new ListTag();
        cachedProfileIds.forEach(profile -> profiles.add(StringTag.valueOf(profile.toString())));
        tag.put("CachedProfileIds", profiles);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.deserializeNBT(registries, IntTag.valueOf(Math.clamp(tag.getInt("Energy"), 0, energy.getMaxEnergyStored())));
        String savedName = tag.getString("RelayName");
        customName = validName(savedName) ? savedName.strip() : "";
        controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
        networkId = tag.hasUUID("NetworkId") ? tag.getUUID("NetworkId")
                : controller == null ? null : DomeNetworkState.legacyNetworkId(controller);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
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

    public CompoundTag saveForRelocation() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putString("RelayName", customName);
        UUID effectiveOwner = ownerId();
        if (effectiveOwner != null) tag.putUUID("Owner", effectiveOwner);
        return tag;
    }
}
