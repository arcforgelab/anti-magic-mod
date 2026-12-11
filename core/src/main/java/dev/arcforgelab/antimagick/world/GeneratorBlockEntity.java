package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.runtime.DomeNetworkState;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import java.util.Collections;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Base64;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.arcforgelab.antimagick.network.ScreenFlashPayload;
import dev.arcforgelab.antimagick.network.PanelNetwork;

/** Controller for a formed containment shell. The legacy generator ID is intentionally preserved. */
public final class GeneratorBlockEntity extends BlockEntity implements DomeNode, MenuProvider {
    private static final int CAPACITY = 2_000_000;
    private final EnergyStorage energy = new EnergyStorage(CAPACITY, 100_000, 100_000);
    private UUID owner;
    private UUID networkId = UUID.randomUUID();
    private int radius = 128;
    private final Set<ResourceLocation> profileIds = new HashSet<>();
    private final Set<ResourceLocation> readOnlyProfileIds = Collections.unmodifiableSet(profileIds);
    private BlockPos structureCenter;
    private boolean requestedActive;
    private boolean maintenanceMode;
    private boolean computerAccess;
    private boolean active;
    private int ticksSinceSave;
    private String accountSalt = "";
    private String accountHash = "";
    private final Set<UUID> unlockedPlayers = new HashSet<>();
    private final Map<UUID, String> sessionLogins = new HashMap<>();

    public GeneratorBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.GENERATOR.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity controller) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        boolean wasActive = controller.active;
        boolean shouldRun = controller.isStructureReady() && controller.requestedActive && !controller.maintenanceMode;
        if (shouldRun) {
            FieldCompressorBlockEntity supply = controller.auxiliaryModule(true);
            if (supply != null) supply.supplyController(controller);
            int cost = AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, controller.radius / 16);
            controller.active = controller.energy.extractEnergy(cost, true) == cost;
            if (controller.active) controller.energy.extractEnergy(cost, false);
        } else controller.active = shouldRun;

        if (controller.active) controller.emitEnergy(serverLevel);
        if (wasActive != controller.active) { DomeNetworkRegistry.markDirty(serverLevel); controller.syncRenderState(); }
        if (wasActive != controller.active || controller.active || ++controller.ticksSinceSave >= 20) {
            controller.ticksSinceSave = 0;
            controller.setChanged();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel serverLevel)) return;
        tryAttachStructure();
        updateNetworkState();
        DomeNetworkRegistry.add(serverLevel, this);
        if (isStructureReady()) {
            DomeNetworkRegistry.syncLinkedRelays(serverLevel, this);
            DomeNetworkRegistry.refresh(serverLevel);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel) {
            DomeNetworkRegistry.remove(serverLevel, this);
            MultiblockStructure.detachController(serverLevel, this);
        }
        super.setRemoved();
    }

    public void tryAttachStructure() {
        if (level instanceof ServerLevel serverLevel) MultiblockStructure.attachController(serverLevel, this);
    }

    public Direction facing() { return getBlockState().getValue(GeneratorBlock.FACING); }
    public void bindStructure(BlockPos center) {
        boolean changed = !center.equals(structureCenter);
        structureCenter = center.immutable();
        if (level instanceof ServerLevel server) BlockOwnership.migrateStructure(server, this);
        if (changed) syncRenderState();
        setChanged();
    }
    public void clearStructure() {
        boolean wasActive = active;
        structureCenter = null;
        requestedActive = false;
        active = false;
        updateNetworkState();
        syncRenderState();
        if (wasActive && level instanceof ServerLevel serverLevel) DomeNetworkRegistry.markDirty(serverLevel);
        setChanged();
    }
    public boolean isStructureReady() { return structureCenter != null; }
    public BlockPos structureCenter() { return structureCenter == null ? worldPosition : structureCenter; }

    public void emergencyShutdown(Player breaker) {
        boolean wasActive = active;
        active = false;
        requestedActive = false;
        updateNetworkState();
        if (level instanceof ServerLevel serverLevel) {
            if (!wasActive) { setChanged(); return; }
            for (ServerPlayer player : serverLevel.players()) {
                if (player.distanceToSqr(worldPosition.getCenter()) > 625.0D) continue;
                int duration = player == breaker ? 12_000 : 6_000;
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, duration, 2));
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, duration, 1));
                PacketDistributor.sendToPlayer(player, new ScreenFlashPayload());
                player.displayClientMessage(Component.translatable("message.antimagick.containment_failure"), true);
            }
            serverLevel.sendParticles(ParticleTypes.FLASH, structureCenter().getX() + 0.5, structureCenter().getY() + 0.5, structureCenter().getZ() + 0.5, 1, 0, 0, 0, 0);
            if (wasActive) DomeNetworkRegistry.markDirty(serverLevel);
        }
        setChanged();
    }

    public void setOwner(UUID value) {
        if (owner == null && value != null) {
            owner = value;
            updateNetworkState();
            if (level instanceof ServerLevel server) {
                BlockOwnership.claim(server, worldPosition, owner);
                BlockOwnership.migrateStructure(server, this);
            }
            setChanged();
        }
    }
    public UUID ownerId() { return owner; }
    public UUID networkId() { return networkId; }
    public boolean isOwner(UUID value) { return owner != null && owner.equals(value); }
    public boolean isAuthorized(Player player) { return unlockedPlayers.contains(player.getUUID()); }
    public boolean hasAccount() { return !accountHash.isEmpty(); }
    public boolean createAccount(Player player, String login, String password) {
        if (!isOwner(player.getUUID()) || hasAccount() || !canBootPanel() || !validCredentials(login, password)) return false;
        setAccount(login, password);
        unlockedPlayers.add(player.getUUID());
        sessionLogins.put(player.getUUID(), login);
        return true;
    }
    public boolean authenticate(Player player, String login, String password) {
        if (!hasAccount() || !canBootPanel() || !validCredentials(login, password) || !matches(login, password)) return false;
        unlockedPlayers.add(player.getUUID());
        sessionLogins.put(player.getUUID(), login);
        return true;
    }
    public boolean changePassword(Player player, String currentPassword, String newPassword) {
        String login = sessionLogins.get(player.getUUID());
        if (!isOwner(player.getUUID()) || !isAuthorized(player) || login == null || !validPassword(newPassword) || !matches(login, currentPassword)) return false;
        setAccount(login, newPassword);
        unlockedPlayers.add(player.getUUID());
        sessionLogins.put(player.getUUID(), login);
        return true;
    }
    public void logout(Player player) {
        unlockedPlayers.remove(player.getUUID());
        sessionLogins.remove(player.getUUID());
    }
    public String accountLogin(Player player) { return isAuthorized(player) ? sessionLogins.getOrDefault(player.getUUID(), "") : ""; }
    public boolean changeCredentials(Player player, String currentPassword, String newLogin, String newPassword) {
        String currentLogin = sessionLogins.get(player.getUUID());
        if (!isOwner(player.getUUID()) || !isAuthorized(player) || currentLogin == null
                || !validCredentials(newLogin, newPassword) || !matches(currentLogin, currentPassword)) return false;
        setAccount(newLogin, newPassword);
        unlockedPlayers.add(player.getUUID());
        sessionLogins.put(player.getUUID(), newLogin);
        return true;
    }
    public boolean resetAccount(Player player) {
        if (!isOwner(player.getUUID())) return false;
        shutdownForMaintenance();
        accountSalt = "";
        accountHash = "";
        unlockedPlayers.clear();
        sessionLogins.clear();
        setChanged();
        return true;
    }
    private void setAccount(String login, String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        accountSalt = Base64.getEncoder().encodeToString(salt);
        accountHash = hash(accountSalt, login, password);
        unlockedPlayers.clear();
        sessionLogins.clear();
        setChanged();
    }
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
    public int energyCapacity() { return CAPACITY; }
    public int energyCostPerTick() { return AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, radius / 16); }
    public EnergyStorage energyStorage() { return energy; }
    /** Internal transactions are not limited by the per-tick energy-transfer capability. */
    public boolean tryConsumeEnergy(int amount) {
        if (!(level instanceof ServerLevel serverLevel) || !serverLevel.getServer().isSameThread()
                || amount <= 0 || energy.getEnergyStored() < amount) return false;
        energy.deserializeNBT(serverLevel.registryAccess(), IntTag.valueOf(energy.getEnergyStored() - amount));
        setChanged();
        return true;
    }
    public boolean canStart() {
        int cost = AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, radius / 16);
        return isStructureReady() && (auxiliaryModule(true) != null || energy.extractEnergy(cost, true) == cost);
    }
    public boolean canBootPanel() { return isStructureReady() && (canStart() || auxiliaryModule(false) != null); }
    public FieldCompressorBlockEntity auxiliaryModule(boolean requireEnabled) {
        if (level == null || owner == null) return null;
        for (Direction side : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof FieldCompressorBlockEntity module
                    && module.isOwner(owner) && module.isArmed() && (!requireEnabled || module.isEnabled())) return module;
        }
        return null;
    }
    public void toggleRequestedActive() { setRequestedActive(!requestedActive); }
    public void setRequestedActive(boolean value) {
        if (value && !canStart()) return;
        requestedActive = value;
        if (value) maintenanceMode = false;
        else active = false;
        updateNetworkState();
        syncRenderState();
        setChanged();
    }
    public boolean setComputerAccess(ServerPlayer player, boolean enabled) {
        if (!isOwner(player.getUUID()) || !isAuthorized(player) || player.level() != level
                || player.distanceToSqr(worldPosition.getCenter()) > 64 || (enabled && maintenanceMode)) return false;
        computerAccess = enabled;
        setChanged();
        return true;
    }

    public boolean allowsComputerAccess() {
        if (maintenanceMode || !AntiMagickConfig.integrationEnabled("antimagick_cc_tweaked")) return false;
        return owner == null ? AntiMagickConfig.ALLOW_OWNERLESS_COMPUTERS.get() : computerAccess;
    }

    public void shutdownForMaintenance() {
        computerAccess = false;
        maintenanceMode = true;
        setRequestedActive(false);
    }
    public boolean isMaintenanceMode() { return maintenanceMode; }
    private void updateNetworkState() {
        if (level instanceof ServerLevel serverLevel) {
            DomeNetworkState.get(serverLevel).setOwner(networkId, owner);
            DomeNetworkState.get(serverLevel).setEnabled(networkId, requestedActive && !maintenanceMode && isStructureReady());
            DomeNetworkRegistry.markDirty(serverLevel);
        }
    }
    public boolean requestedActive() { return requestedActive; }
    public String operationalStatus() {
        if (!isStructureReady()) return "structure_incomplete";
        if (maintenanceMode) return "maintenance";
        if (!requestedActive) return "stopped";
        if (isDomeActive()) return "running";
        return canStart() ? "starting" : "no_energy";
    }
    public boolean hasCompressor() {
        if (level == null) return false;
        for (Direction direction : Direction.values()) if (level.getBlockState(worldPosition.relative(direction)).is(ModBlocks.FIELD_COMPRESSOR.get())) return true;
        return false;
    }
    public void toggleProfile(ResourceLocation profile) {
        if (!profileIds.remove(profile)) profileIds.add(profile);
        if (level instanceof ServerLevel serverLevel) {
            DomeNetworkRegistry.syncLinkedRelays(serverLevel, this);
            DomeNetworkRegistry.markDirty(serverLevel);
        }
        setChanged();
    }
    public void setProfile(ResourceLocation profile, boolean enabled) {
        if (profileIds.contains(profile) != enabled) toggleProfile(profile);
    }

    /** Console-facing category mutator. Category IDs are persisted as the dome's active rule set. */
    public void setCategory(ResourceLocation category, boolean blocked) {
        setProfile(category, blocked);
    }
    public boolean hasProfile(ResourceLocation profile) { return profileIds.contains(profile); }
    @Override public Component getDisplayName() { return Component.translatable("block.antimagick.generator"); }
    @Override
    public GeneratorMenu createMenu(int containerId, Inventory inventory, Player player) {
        GeneratorMenu menu = new GeneratorMenu(containerId, inventory, this);
        if (player instanceof ServerPlayer serverPlayer) PanelNetwork.sendSnapshot(serverPlayer, this);
        return menu;
    }
    @Override public boolean isDomeActive() { return active && isStructureReady(); }
    @Override public BlockPos center() { return structureCenter(); }
    @Override public int radius() { return radius; }
    @Override public Set<ResourceLocation> profileIds() { return readOnlyProfileIds; }

    private void emitEnergy(ServerLevel level) {
        if (level.getGameTime() % 5 != 0) return;
        BlockPos center = structureCenter();
        double x = center.getX() + 0.5;
        double y = center.getY() + 0.5;
        double z = center.getZ() + 0.5;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 2, 0.12, 0.12, 0.12, 0.01);
        for (Direction direction : Direction.values()) {
            BlockPos face = center.relative(direction);
            if (level.getBlockState(face).is(ModBlocks.FLUX_EMITTER.get())) {
                for (int step = 1; step <= 3; step++) {
                    double progress = step / 4.0D;
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            x + direction.getStepX() * progress,
                            y + direction.getStepY() * progress,
                            z + direction.getStepZ() * progress,
                            1, 0.01, 0.01, 0.01, 0.005);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, face.getX() + 0.5, face.getY() + 0.5, face.getZ() + 0.5, 3, 0.05, 0.05, 0.05, 0.02);
            }
        }
    }

    private boolean matches(String login, String password) {
        return MessageDigest.isEqual(accountHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII), hash(accountSalt, login, password).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }
    private static boolean validCredentials(String login, String password) { return !login.isBlank() && login.length() <= 32 && validPassword(password); }
    private static boolean validPassword(String password) { return password.length() >= 4 && password.length() <= 64; }
    private static String hash(String salt, String login, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest((salt + '\u0000' + login + '\u0000' + password).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("Radius", radius);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putUUID("NetworkId", networkId);
        if (structureCenter != null) tag.putLong("StructureCenter", structureCenter.asLong());
        tag.putBoolean("RequestedActive", requestedActive);
        tag.putBoolean("MaintenanceMode", maintenanceMode);
        tag.putBoolean("ComputerAccess", computerAccess);
        tag.putString("AccountSalt", accountSalt);
        tag.putString("AccountHash", accountHash);
        ListTag profiles = new ListTag();
        profileIds.forEach(profile -> profiles.add(StringTag.valueOf(profile.toString())));
        tag.put("ProfileIds", profiles);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.deserializeNBT(registries, IntTag.valueOf(Math.clamp(tag.getInt("Energy"), 0, CAPACITY)));
        radius = Math.clamp(tag.getInt("Radius"), 1, AntiMagickConfig.MAX_RADIUS.get());
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        networkId = tag.hasUUID("NetworkId") ? tag.getUUID("NetworkId") : DomeNetworkState.legacyNetworkId(worldPosition);
        structureCenter = tag.contains("StructureCenter") ? BlockPos.of(tag.getLong("StructureCenter")) : null;
        requestedActive = tag.getBoolean("RequestedActive");
        maintenanceMode = tag.getBoolean("MaintenanceMode");
        computerAccess = owner != null && !maintenanceMode && tag.getBoolean("ComputerAccess");
        accountSalt = tag.getString("AccountSalt");
        accountHash = tag.getString("AccountHash");
        profileIds.clear();
        if (tag.contains("ProfileIds", Tag.TAG_LIST)) {
            for (Tag profile : tag.getList("ProfileIds", Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(profile.getAsString());
                if (id != null) profileIds.add(id);
            }
        } else if (tag.contains("Profiles", Tag.TAG_LONG_ARRAY)) migrateLegacyProfiles(tag.getLongArray("Profiles"));
    }

    /** Carry settings and stored FE, never the old structure, network links or running state. */
    public CompoundTag saveForRelocation() {
        CompoundTag tag = saveWithoutMetadata(level.registryAccess());
        tag.remove("StructureCenter");
        tag.putUUID("NetworkId", UUID.randomUUID());
        tag.putBoolean("RequestedActive", false);
        tag.putBoolean("MaintenanceMode", true);
        tag.remove("ComputerAccess");
        return tag;
    }

    private void syncRenderState() {
        if (level instanceof ServerLevel server) server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Active", active);
        if (structureCenter != null) tag.putLong("StructureCenter", structureCenter.asLong());
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        active = tag.getBoolean("Active");
        structureCenter = tag.contains("StructureCenter") ? BlockPos.of(tag.getLong("StructureCenter")) : null;
    }
    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    private void migrateLegacyProfiles(long[] bits) {
        if (bits.length == 0) return;
        long enabled = bits[0];
        // The former potion-and-effect profile is intentionally not migrated: alchemy is outside Core suppression.
        if ((enabled & (1L << 6)) != 0) profileIds.add(CoreProfiles.TELEPORT);
        if ((enabled & (1L << 7)) != 0) profileIds.add(CoreProfiles.TOTEMS);
        if ((enabled & (1L << 8)) != 0) profileIds.add(CoreProfiles.ENCHANTMENTS);
        if ((enabled & (1L << 9)) != 0) profileIds.add(CoreProfiles.SPAWN_EGGS);
        if ((enabled & (1L << 10)) != 0) profileIds.add(CoreProfiles.DIMENSION_TRAVEL);
    }

}
