package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.script.ControlScriptEngine;
import java.util.Collections;
import java.util.HashSet;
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
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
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
    private static final String LEGACY_SCRIPT_TEMPLATE = "# A.M. Control Script\n# if energy >= 10000 then start\n# if time >= 13000 then disable teleport\n";
    private final EnergyStorage energy = new EnergyStorage(CAPACITY, 100_000, 100_000);
    private UUID owner;
    private int radius = 128;
    private final Set<ResourceLocation> profileIds = new HashSet<>();
    private final Set<ResourceLocation> readOnlyProfileIds = Collections.unmodifiableSet(profileIds);
    private BlockPos structureCenter;
    private boolean requestedActive;
    private boolean active;
    private int ticksSinceSave;
    private String scriptSource = "";
    private String scriptError = "";
    private ControlScriptEngine.Program program = emptyProgram();
    private String passwordSalt = "";
    private String passwordHash = "";
    private final Set<UUID> unlockedPlayers = new HashSet<>();

    public GeneratorBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.GENERATOR.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity controller) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (serverLevel.getGameTime() % 20L == 0L) controller.runScript(serverLevel);
        boolean wasActive = controller.active;
        boolean covert = controller.isStructureReady() && controller.hasCompressor();
        boolean shouldRun = controller.isStructureReady() && (covert || controller.requestedActive);
        if (shouldRun && !covert) {
            int cost = AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, controller.radius / 16);
            controller.active = controller.energy.extractEnergy(cost, true) == cost;
            if (controller.active) controller.energy.extractEnergy(cost, false);
        } else controller.active = shouldRun;

        if (controller.active) controller.emitEnergy(serverLevel);
        if (wasActive != controller.active) DomeNetworkRegistry.markDirty(serverLevel);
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
    public void bindStructure(BlockPos center) { structureCenter = center.immutable(); setChanged(); }
    public void clearStructure() {
        boolean wasActive = active;
        structureCenter = null;
        requestedActive = false;
        active = false;
        if (wasActive && level instanceof ServerLevel serverLevel) DomeNetworkRegistry.markDirty(serverLevel);
        setChanged();
    }
    public boolean isStructureReady() { return structureCenter != null; }
    public BlockPos structureCenter() { return structureCenter == null ? worldPosition : structureCenter; }

    public void emergencyShutdown(Player breaker) {
        boolean wasActive = active;
        active = false;
        requestedActive = false;
        if (level instanceof ServerLevel serverLevel) {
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

    public void setOwner(UUID value) { if (owner == null) { owner = value; setChanged(); } }
    public boolean isOwner(UUID value) { return owner != null && owner.equals(value); }
    public boolean isAuthorized(Player player) { return isOwner(player.getUUID()) || unlockedPlayers.contains(player.getUUID()); }
    public boolean hasPassword() { return !passwordHash.isEmpty(); }
    public boolean unlock(Player player, String password) {
        if (isOwner(player.getUUID()) || (!passwordHash.isEmpty() && MessageDigest.isEqual(passwordHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII), hash(passwordSalt, password).getBytes(java.nio.charset.StandardCharsets.US_ASCII)))) {
            unlockedPlayers.add(player.getUUID());
            return true;
        }
        return false;
    }
    public boolean setPassword(Player player, String password) {
        if (!isOwner(player.getUUID()) || password.length() > 64) return false;
        if (password.isBlank()) { passwordSalt = ""; passwordHash = ""; unlockedPlayers.clear(); setChanged(); return true; }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        passwordSalt = Base64.getEncoder().encodeToString(salt);
        passwordHash = hash(passwordSalt, password);
        unlockedPlayers.clear();
        setChanged();
        return true;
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
    public EnergyStorage energyStorage() { return energy; }
    public boolean canStart() {
        int cost = AntiMagickConfig.FE_PER_TICK.get() + Math.max(1, radius / 16);
        return isStructureReady() && (hasCompressor() || energy.extractEnergy(cost, true) == cost);
    }
    public void toggleRequestedActive() { if (canStart()) { requestedActive = !requestedActive; setChanged(); } }
    public void setRequestedActive(boolean value) { if (value ? canStart() : true) { requestedActive = value; setChanged(); } }
    public boolean requestedActive() { return requestedActive; }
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

    /** Script-facing category mutator. Category IDs are persisted as the dome's active rule set. */
    public void setCategory(ResourceLocation category, boolean blocked) {
        setProfile(category, blocked);
    }
    public String scriptSource() { return scriptSource; }
    public String scriptError() { return scriptError; }
    public boolean setScript(Player player, String source) {
        if (!isAuthorized(player)) return false;
        try {
            program = ControlScriptEngine.compile(source);
            scriptSource = source;
            scriptError = "";
            setChanged();
            return true;
        } catch (ControlScriptEngine.ScriptException exception) {
            scriptError = exception.getMessage();
            setChanged();
            return false;
        }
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

    private void runScript(ServerLevel level) {
        if (scriptError.isEmpty()) program.execute(this, level, DomeNetworkRegistry.relaysFor(level, this).stream().filter(DomeNetworkRegistry.RelayView::active).toList().size());
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest((salt + password).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("Radius", radius);
        if (owner != null) tag.putUUID("Owner", owner);
        if (structureCenter != null) tag.putLong("StructureCenter", structureCenter.asLong());
        tag.putBoolean("RequestedActive", requestedActive);
        tag.putString("Script", scriptSource);
        tag.putString("ScriptError", scriptError);
        tag.putString("PasswordSalt", passwordSalt);
        tag.putString("PasswordHash", passwordHash);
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
        structureCenter = tag.contains("StructureCenter") ? BlockPos.of(tag.getLong("StructureCenter")) : null;
        requestedActive = tag.getBoolean("RequestedActive");
        scriptSource = tag.getString("Script");
        if (LEGACY_SCRIPT_TEMPLATE.equals(scriptSource)) scriptSource = "";
        scriptError = tag.getString("ScriptError");
        passwordSalt = tag.getString("PasswordSalt");
        passwordHash = tag.getString("PasswordHash");
        try { program = ControlScriptEngine.compile(scriptSource); }
        catch (ControlScriptEngine.ScriptException exception) { scriptError = exception.getMessage(); program = emptyProgram(); }
        profileIds.clear();
        if (tag.contains("ProfileIds", Tag.TAG_LIST)) {
            for (Tag profile : tag.getList("ProfileIds", Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(profile.getAsString());
                if (id != null) profileIds.add(id);
            }
        } else if (tag.contains("Profiles", Tag.TAG_LONG_ARRAY)) migrateLegacyProfiles(tag.getLongArray("Profiles"));
    }

    private void migrateLegacyProfiles(long[] bits) {
        if (bits.length == 0) return;
        long enabled = bits[0];
        // The former potion-and-effect profile is intentionally not migrated: alchemy is outside Core suppression.
        if ((enabled & (1L << 5)) != 0) profileIds.add(CoreProfiles.ELYTRA);
        if ((enabled & (1L << 6)) != 0) profileIds.add(CoreProfiles.TELEPORT);
        if ((enabled & (1L << 7)) != 0) profileIds.add(CoreProfiles.TOTEMS);
        if ((enabled & (1L << 8)) != 0) profileIds.add(CoreProfiles.ENCHANTMENTS);
        if ((enabled & (1L << 9)) != 0) profileIds.add(CoreProfiles.SPAWN_EGGS);
        if ((enabled & (1L << 10)) != 0) profileIds.add(CoreProfiles.DIMENSION_TRAVEL);
    }

    private static ControlScriptEngine.Program emptyProgram() {
        try { return ControlScriptEngine.compile(""); }
        catch (ControlScriptEngine.ScriptException exception) { throw new IllegalStateException(exception); }
    }
}
