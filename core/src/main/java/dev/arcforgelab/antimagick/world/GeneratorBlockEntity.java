package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import java.util.HashSet;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

public final class GeneratorBlockEntity extends BlockEntity implements DomeNode, MenuProvider {
    private static final int CAPACITY = 2_000_000;
    private final EnergyStorage energy = new EnergyStorage(CAPACITY, 100_000, 100_000);
    private UUID owner;
    private UUID networkId = UUID.randomUUID();
    private int radius = 128;
    private final Set<ResourceLocation> profileIds = new HashSet<>();
    private final Set<ResourceLocation> readOnlyProfileIds = Collections.unmodifiableSet(profileIds);
    private boolean active;
    private int ticksSinceSave;

    public GeneratorBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.GENERATOR.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity generator) {
        if (level.isClientSide) return;
        boolean wasActive = generator.active;
        int cost = AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, generator.radius / 16);
        generator.active = level.hasNeighborSignal(pos) && generator.energy.extractEnergy(cost, true) == cost;
        if (generator.active) generator.energy.extractEnergy(cost, false);
        if (wasActive != generator.active && level instanceof ServerLevel serverLevel) DomeNetworkRegistry.markDirty(serverLevel);
        if (wasActive != generator.active || ++generator.ticksSinceSave >= 20) {
            generator.ticksSinceSave = 0;
            generator.setChanged();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) return;
        DomeNetworkRegistry.add(serverLevel, this);
        DomeNetworkRegistry.syncLinkedRelays(serverLevel, this);
        DomeNetworkRegistry.refresh(serverLevel);
    }
    @Override public void setRemoved() { if (level instanceof ServerLevel serverLevel) DomeNetworkRegistry.remove(serverLevel, this); super.setRemoved(); }
    public void setOwner(UUID value) { if (owner == null) { owner = value; setChanged(); } }
    public boolean isOwner(UUID value) { return owner != null && owner.equals(value); }
    public UUID networkId() { return networkId; }
    public void setRadius(int value) {
        int newRadius = Math.clamp(value, 1, AntiMagickConfig.MAX_RADIUS.get());
        if (radius == newRadius) return;
        radius = newRadius;
        if (level instanceof ServerLevel serverLevel) {
            DomeNetworkRegistry.syncLinkedRelays(serverLevel, this);
            DomeNetworkRegistry.refresh(serverLevel);
        }
        setChanged();
    }
    public int energyStored() { return energy.getEnergyStored(); }
    public EnergyStorage energyStorage() { return energy; }
    public void toggleProfile(ResourceLocation profile) {
        if (!profileIds.remove(profile)) profileIds.add(profile);
        if (level instanceof ServerLevel serverLevel) {
            DomeNetworkRegistry.syncLinkedRelays(serverLevel, this);
            DomeNetworkRegistry.markDirty(serverLevel);
        }
        setChanged();
    }
    public boolean hasProfile(ResourceLocation profile) { return profileIds.contains(profile); }
    @Override public Component getDisplayName() { return Component.translatable("block.antimagick.generator"); }
    @Override public GeneratorMenu createMenu(int containerId, Inventory inventory, Player player) { return new GeneratorMenu(containerId, inventory, this); }
    @Override public boolean isDomeActive() { return active; }
    @Override public BlockPos center() { return worldPosition; }
    @Override public int radius() { return radius; }
    @Override public Set<ResourceLocation> profileIds() { return readOnlyProfileIds; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("Radius", radius);
        tag.putLong("NetworkMost", networkId.getMostSignificantBits());
        tag.putLong("NetworkLeast", networkId.getLeastSignificantBits());
        if (owner != null) tag.putUUID("Owner", owner);
        ListTag profiles = new ListTag();
        profileIds.forEach(profile -> profiles.add(StringTag.valueOf(profile.toString())));
        tag.put("ProfileIds", profiles);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.receiveEnergy(tag.getInt("Energy"), false);
        radius = Math.clamp(tag.getInt("Radius"), 1, AntiMagickConfig.MAX_RADIUS.get());
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        networkId = new UUID(tag.getLong("NetworkMost"), tag.getLong("NetworkLeast"));
        profileIds.clear();
        if (tag.contains("ProfileIds", Tag.TAG_LIST)) {
            for (Tag profile : tag.getList("ProfileIds", Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(profile.getAsString());
                if (id != null) profileIds.add(id);
            }
        } else if (tag.contains("Profiles", Tag.TAG_LONG_ARRAY)) {
            migrateLegacyProfiles(tag.getLongArray("Profiles"));
        }
    }

    /** Keeps generators from 0.1.x functional after profiles became resource IDs. */
    private void migrateLegacyProfiles(long[] bits) {
        if (bits.length == 0) return;
        long enabled = bits[0];
        // 0-3 were old broad mod-namespace profiles, deliberately not migrated into Core.
        if ((enabled & (1L << 4)) != 0) {
            profileIds.add(CoreProfiles.EFFECTS);
            profileIds.add(CoreProfiles.POTIONS);
        }
        if ((enabled & (1L << 5)) != 0) profileIds.add(CoreProfiles.ELYTRA);
        if ((enabled & (1L << 6)) != 0) profileIds.add(CoreProfiles.TELEPORT);
        if ((enabled & (1L << 7)) != 0) profileIds.add(CoreProfiles.TOTEMS);
        if ((enabled & (1L << 8)) != 0) profileIds.add(CoreProfiles.ENCHANTMENTS);
        if ((enabled & (1L << 9)) != 0) profileIds.add(CoreProfiles.SPAWN_EGGS);
        if ((enabled & (1L << 10)) != 0) profileIds.add(CoreProfiles.DIMENSION_TRAVEL);
    }
}
