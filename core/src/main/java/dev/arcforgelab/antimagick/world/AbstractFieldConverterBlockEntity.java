package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.energy.ConversionBuffer;
import dev.arcforgelab.antimagick.energy.EnergyIntegrations;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Public conversion ledger, independent of the private edition's auxiliary source and NBT. */
public abstract class AbstractFieldConverterBlockEntity extends BlockEntity {
    public enum Port { INPUT, OUTPUT, DISABLED }
    protected UUID owner;
    private final ConversionBuffer conversion = new ConversionBuffer();
    private final Map<Direction, Port> ports = new EnumMap<>(Direction.class);
    private final Map<Direction, IEnergyStorage> sidedEnergy = new EnumMap<>(Direction.class);
    private final Map<String, Object> nativeViews = new HashMap<>();
    private final IEnergyStorage unsidedEnergy = view(null);
    protected AbstractFieldConverterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIELD_COMPRESSOR.get(), pos, state);
        for (Direction side : Direction.values()) {
            ports.put(side, side == Direction.DOWN ? Port.INPUT : Port.OUTPUT);
            sidedEnergy.put(side, view(side));
        }
    }
    public UUID ownerId() { return owner; }
    public boolean isOwner(UUID value) { return owner != null && owner.equals(value); }
    public void setOwner(UUID value) { if (owner == null && value != null) { owner = value; setChanged(); } }
    public Port port(Direction side) { return side == null ? Port.DISABLED : ports.get(side); }
    public boolean configurePort(Player player, Direction side) {
        if (player == null || !isOwner(player.getUUID())) return false;
        setPort(side, Port.values()[(port(side).ordinal() + 1) % Port.values().length]);
        return true;
    }
    public void setPort(Direction side, Port port) {
        ports.put(side, port);
        if (level != null) level.invalidateCapabilities(worldPosition);
        setChanged();
    }
    protected long gameTime() { return level == null ? 0 : level.getGameTime(); }
    public long capacityConverted() { return ConversionBuffer.CAPACITY + (generatedStored() > 0 ? ConversionBuffer.CAPACITY : 0); }
    public long storedConverted() { return conversion.amount() + (long) generatedStored() * ConversionBuffer.PRECISION; }
    public long conversionEnergy() { return conversion.amount(); }
    public long receiveConverted(long amount, boolean simulate) {
        if (isRemoved() || level == null || level.isClientSide) return 0;
        long result = conversion.receive(amount, simulate, gameTime());
        if (!simulate && result > 0) setChanged();
        return result;
    }
    public long extractConverted(long amount, boolean simulate) {
        if (isRemoved() || level == null || level.isClientSide) return 0;
        long result = conversion.extract(amount, simulate, gameTime());
        if (!simulate && result > 0) setChanged();
        long remainder = Math.max(0, amount - result);
        // Whole FE are drawn from the private source; sub-FE rounding can only lose energy.
        if (remainder > 0) {
            int fe = (int) Math.min(100_000, remainder / ConversionBuffer.PRECISION + (remainder % ConversionBuffer.PRECISION == 0 ? 0 : 1));
            result += Math.min(remainder, (long) generatedEnergy(fe, simulate) * ConversionBuffer.PRECISION);
        }
        return result;
    }
    public void refundConverted(long amount) { if (amount > 0) { conversion.refund(amount); setChanged(); } }
    public Object nativeView(String key, java.util.function.Supplier<Object> factory) { return nativeViews.computeIfAbsent(key, ignored -> factory.get()); }
    protected int generatedEnergy(int amount, boolean simulate) { return 0; }
    protected int generatedStored() { return 0; }
    public IEnergyStorage energyStorage() { return unsidedEnergy; }
    public IEnergyStorage energyStorage(Direction side) { return side == null ? energyStorage() : sidedEnergy.get(side); }
    private IEnergyStorage view(Direction side) {
        return new IEnergyStorage() {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                if (amount <= 0 || side != null && port(side) != Port.INPUT) return 0;
                long maximum = receiveConverted((long) amount * ConversionBuffer.PRECISION, true);
                int accepted = (int) (maximum / ConversionBuffer.PRECISION);
                if (!simulate) receiveConverted((long) accepted * ConversionBuffer.PRECISION, false);
                return accepted;
            }
            @Override public int extractEnergy(int amount, boolean simulate) {
                if (amount <= 0 || side != null && port(side) != Port.OUTPUT) return 0;
                int stored = (int) (extractConverted((long) amount * ConversionBuffer.PRECISION, true) / ConversionBuffer.PRECISION);
                if (!simulate) extractConverted((long) stored * ConversionBuffer.PRECISION, false);
                return stored;
            }
            @Override public int getEnergyStored() { return (int) (conversion.amount() / ConversionBuffer.PRECISION) + generatedStored(); }
            @Override public int getMaxEnergyStored() { return 2_000_000 + (generatedStored() > 0 ? 2_000_000 : 0); }
            @Override public boolean canExtract() { return side == null || port(side) == Port.OUTPUT; }
            @Override public boolean canReceive() { return side == null || port(side) == Port.INPUT; }
        };
    }
    public void converterTick() {
        if (!(level instanceof ServerLevel server)) return;
        // At most six loaded neighbors; no chunk tickets and no network/world scans.
        int offset = (int) (gameTime() % Direction.values().length);
        for (int i = 0; i < Direction.values().length; i++) {
            Direction side = Direction.values()[(i + offset) % Direction.values().length];
            BlockPos neighbor = worldPosition.relative(side);
            if (port(side) == Port.DISABLED || !server.hasChunkAt(neighbor)) continue;
            if (port(side) == Port.OUTPUT && storedConverted() == 0) continue;
            if (port(side) == Port.INPUT && gameTime() % 4 != 0) continue;
            if (server.getBlockEntity(neighbor) instanceof AbstractFieldConverterBlockEntity) continue;
            EnergyIntegrations.transfer(server, neighbor, side.getOpposite(), this, side);
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putLong("ConversionEnergy", conversion.amount());
        CompoundTag sides = new CompoundTag();
        for (Direction side : Direction.values()) sides.putInt(side.getName(), port(side).ordinal());
        tag.put("ConversionPorts", sides);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        conversion.restore(tag.getLong("ConversionEnergy"));
        CompoundTag sides = tag.getCompound("ConversionPorts");
        for (Direction side : Direction.values()) {
            int value = sides.getInt(side.getName());
            ports.put(side, sides.contains(side.getName()) && value >= 0 && value < Port.values().length ? Port.values()[value] : side == Direction.DOWN ? Port.INPUT : Port.OUTPUT);
        }
    }
}
