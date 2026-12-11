package dev.arcforgelab.antimagick.energy;

import com.mojang.logging.LogUtils;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity;
import dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Optional API bridges are resolved once, without linking or bundling absent mods. */
public final class EnergyIntegrations {
    private static final List<Bridge> BRIDGES = new ArrayList<>();
    private static final Set<String> FAILED = new HashSet<>();
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    public static void register(RegisterCapabilitiesEvent event) {
        BRIDGES.clear();
        optional("modern_industrialization", () -> {
            Class<?> config = cls("aztech.modern_industrialization.config.MIServerConfig");
            BRIDGES.add(new LongBridge("MI EU", cap("aztech.modern_industrialization.api.energy.EnergyApi", "SIDED"),
                    "receive", "extract", "getAmount", "getCapacity", () -> number(call(field(field(config, "INSTANCE"), "forgeEnergyPerEu"), "getAsInt"))));
        });
        optional("mekanism", () -> {
            Object caps = field(cls("mekanism.common.capabilities.Capabilities"), "STRICT_ENERGY");
            Object helper = field(cls("mekanism.api.energy.IEnergyConversionHelper"), "INSTANCE");
            BRIDGES.add(new MekBridge((BlockCapability<?, Direction>) call(caps, "block"), helper));
        });
        optional("gtceu", () -> BRIDGES.add(new GregBridge(cap("com.gregtechceu.gtceu.api.capability.GTCapability", "CAPABILITY_ENERGY_CONTAINER"))));
        optional("fluxnetworks", () -> BRIDGES.add(new LongBridge("Flux Networks", cap("sonar.fluxnetworks.api.FluxCapabilities", "BLOCK"),
                "receiveEnergyL", "extractEnergyL", "getEnergyStoredL", "getMaxEnergyStoredL", () -> 1)));
        optional("grandpower", () -> BRIDGES.add(new LongBridge("Grand Power", cap("dev.technici4n.grandpower.api.ILongEnergyStorage", "BLOCK"),
                "receive", "extract", "getAmount", "getCapacity", () -> 1)));
        OptionalElectricalBridges.register(BRIDGES);
        for (Bridge bridge : BRIDGES) {
            if (bridge.capability != null) registerView(event, bridge);
        }
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void registerView(RegisterCapabilitiesEvent event, Bridge bridge) {
        event.registerBlockEntity((BlockCapability) bridge.capability, ModBlockEntities.FIELD_COMPRESSOR.get(),
                (module, side) -> bridge.view(module, (Direction) side));
    }
    public static List<String> loadedSystems() { return BRIDGES.stream().map(b -> b.name).toList(); }
    public static void transfer(ServerLevel level, BlockPos neighbor, Direction face, AbstractFieldConverterBlockEntity module, Direction side) {
        for (Bridge bridge : BRIDGES) {
            if (FAILED.contains(bridge.name)) continue;
            try {
                Object target = bridge.find(level, neighbor, face);
                if (target == null || !bridge.supports(target, module.port(side))) continue;
                bridge.transfer(target, module, side, face);
                return; // Never address two energy interfaces of the same neighbor in one tick.
            } catch (RuntimeException ex) { failed(bridge.name, ex); return; }
        }
        IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighbor, face);
        if (target == null) return;
        IEnergyStorage local = module.energyStorage(side);
        if (module.port(side) == Port.OUTPUT && target.canReceive()) {
            int offered = Math.min(100_000, local.extractEnergy(100_000, true));
            int accepted = Math.clamp(target.receiveEnergy(offered, true), 0, offered);
            int reserved = local.extractEnergy(accepted, false);
            int used = Math.clamp(target.receiveEnergy(reserved, false), 0, reserved);
            if (used < reserved) module.refundConverted((long) (reserved - used) * ConversionBuffer.PRECISION);
        } else if (module.port(side) == Port.INPUT && target.canExtract()) {
            int room = local.receiveEnergy(100_000, true);
            int offered = Math.clamp(target.extractEnergy(room, true), 0, room);
            int taken = Math.clamp(target.extractEnergy(offered, false), 0, offered);
            local.receiveEnergy(taken, false);
        }
    }
    static void optional(String id, Runnable setup) {
        if (!ModList.get().isLoaded(id)) return;
        try { setup.run(); } catch (RuntimeException | LinkageError ex) { failed(id, ex); }
    }
    static void failed(String id, Throwable ex) {
        if (FAILED.add(id)) LOGGER.warn("Anti Magick energy adapter {} disabled: {}", id, ex.toString());
    }
    @SuppressWarnings("unchecked")
    static BlockCapability<?, Direction> cap(String owner, String name) { return (BlockCapability<?, Direction>) field(cls(owner), name); }
    static Class<?> cls(String name) { try { return Class.forName(name); } catch (ClassNotFoundException ex) { throw new IllegalStateException(ex); } }
    static Object field(Object target, String name) {
        try { return (target instanceof Class<?> c ? c : target.getClass()).getField(name).get(target instanceof Class<?> ? null : target); }
        catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
    }
    // Public interface methods are cached; package-private implementation classes need no illegal access.
    private static final Map<String, Method> METHODS = new java.util.concurrent.ConcurrentHashMap<>();
    static Object call(Object target, String name, Object... args) {
        Class<?> type = target instanceof Class<?> c ? c : target.getClass();
        String key = type.getName() + "#" + name + Arrays.stream(args).map(a -> a == null ? "null" : a.getClass().getName()).toList();
        Method method = METHODS.computeIfAbsent(key, ignored -> findMethod(type, name, args));
        try { return method.invoke(target instanceof Class<?> ? null : target, args); }
        catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
    }
    private static Method findMethod(Class<?> type, String name, Object[] args) {
        for (Class<?> contract : type.getInterfaces()) {
            try { return findMethod(contract, name, args); } catch (IllegalStateException ignored) {}
        }
        if (type.getSuperclass() != null) {
            try { return findMethod(type.getSuperclass(), name, args); } catch (IllegalStateException ignored) {}
        }
        for (Method method : type.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != args.length) continue;
            Class<?>[] params = method.getParameterTypes();
            boolean matches = true;
            for (int i = 0; i < params.length; i++) {
                Class<?> p = params[i];
                if (p == long.class) p = Long.class; else if (p == int.class) p = Integer.class; else if (p == double.class) p = Double.class; else if (p == boolean.class) p = Boolean.class;
                if (args[i] != null && !p.isInstance(args[i])) matches = false;
            }
            if (matches && Modifier.isPublic(method.getDeclaringClass().getModifiers())) return method;
        }
        throw new IllegalStateException("Unsupported public API: " + type.getName() + "." + name);
    }
    static double number(Object value) { return ((Number) value).doubleValue(); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    static Object constant(String type, String value) { return Enum.valueOf((Class) cls(type), value); }
    static double bounded(double value, double maximum) { return Double.isFinite(value) ? Math.clamp(value, 0, maximum) : 0; }

    public abstract static class Bridge {
        final String name;
        final BlockCapability<?, Direction> capability;
        Bridge(String name, BlockCapability<?, Direction> capability) { this.name = name; this.capability = capability; }
        Object find(ServerLevel level, BlockPos pos, Direction side) { return level.getCapability(capability, pos, side); }
        boolean supports(Object target, Port port) { return true; }
        abstract EnergyScale scale();
        EnergyScale inputScale() { return scale(); }
        abstract double receive(Object target, double amount, boolean simulate, Direction side);
        abstract double extract(Object target, double amount, boolean simulate, Direction side);
        boolean integral() { return true; }
        double units(EnergyScale scale, long available) { return integral() ? scale.wholeUnits(available) : scale.units(available); }
        void transfer(Object target, AbstractFieldConverterBlockEntity module, Direction side, Direction face) {
            EnergyScale scale = module.port(side) == Port.INPUT ? inputScale() : scale();
            if (module.port(side) == Port.OUTPUT) {
                double offered = units(scale, module.extractConverted(ConversionBuffer.RATE, true));
                if (offered <= 0) return;
                double accepted = bounded(receive(target, offered, true, face), offered);
                if (integral()) accepted = Math.floor(accepted);
                long reserved = module.extractConverted(scale.debit(accepted), false);
                double reservedUnits = Math.min(accepted, units(scale, reserved));
                double used = bounded(receive(target, reservedUnits, false, face), reservedUnits);
                long spent = Math.min(reserved, scale.debit(used));
                module.refundConverted(reserved - spent);
            } else if (module.port(side) == Port.INPUT) {
                double room = units(scale, module.receiveConverted(ConversionBuffer.RATE, true));
                if (room <= 0) return;
                double available = bounded(extract(target, room, true, face), room);
                if (integral()) available = Math.floor(available);
                double taken = bounded(extract(target, available, false, face), available);
                module.receiveConverted(scale.credit(taken), false);
            }
        }
        Object view(AbstractFieldConverterBlockEntity module, Direction side) {
            return module.nativeView(name + ":" + side, () -> Proxy.newProxyInstance(capability.typeClass().getClassLoader(),
                    new Class<?>[]{capability.typeClass()}, (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
                            case "toString" -> "AntiMagick " + name + " port";
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> null;
                        };
                        if (method.isDefault() && !(this instanceof OptionalElectricalBridges.VoltaicBridge)
                                && !(this instanceof GregBridge && method.getName().equals("outputsEnergy"))) return InvocationHandler.invokeDefault(proxy, method, args == null ? new Object[0] : args);
                        return invoke(module, side, method, args == null ? new Object[0] : args);
                    }));
        }
        abstract Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args);
        double localReceive(AbstractFieldConverterBlockEntity module, Direction side, double amount, boolean simulate) {
            if (module.port(side) != Port.INPUT || !Double.isFinite(amount) || amount <= 0) return 0;
            EnergyScale scale = inputScale();
            double accepted = Math.min(amount, units(scale, module.receiveConverted(ConversionBuffer.RATE, true)));
            if (integral()) accepted = Math.floor(accepted);
            if (scale.credit(accepted) <= 0) return 0;
            if (!simulate) module.receiveConverted(scale.credit(accepted), false);
            return accepted;
        }
        double localExtract(AbstractFieldConverterBlockEntity module, Direction side, double amount, boolean simulate) {
            if (module.port(side) != Port.OUTPUT || !Double.isFinite(amount) || amount <= 0) return 0;
            EnergyScale scale = scale();
            double taken = Math.min(amount, units(scale, module.extractConverted(ConversionBuffer.RATE, true)));
            if (integral()) taken = Math.floor(taken);
            if (!simulate) module.extractConverted(scale.debit(taken), false);
            return taken;
        }
    }
    static final class LongBridge extends Bridge {
        final String insert, remove, stored, capacity;
        final DoubleSupplier ratio;
        LongBridge(String name, BlockCapability<?, Direction> capability, String insert, String remove, String stored, String capacity, DoubleSupplier ratio) {
            super(name, capability); this.insert = insert; this.remove = remove; this.stored = stored; this.capacity = capacity; this.ratio = ratio;
        }
        @Override boolean supports(Object target, Port port) { return (boolean) call(target, port == Port.INPUT ? "canExtract" : "canReceive"); }
        @Override EnergyScale scale() { return new EnergyScale(ratio.getAsDouble() * ConversionBuffer.PRECISION); }
        @Override double receive(Object target, double amount, boolean simulate, Direction side) { return number(call(target, insert, (long) amount, simulate)); }
        @Override double extract(Object target, double amount, boolean simulate, Direction side) { return number(call(target, remove, (long) amount, simulate)); }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) {
            String name = method.getName();
            if (name.equals(insert)) return (long) localReceive(module, side, number(args[0]), (boolean) args[1]);
            if (name.equals(remove)) return (long) localExtract(module, side, number(args[0]), (boolean) args[1]);
            if (name.equals(stored)) return scale().wholeUnits(module.storedConverted());
            if (name.equals(capacity)) return scale().wholeUnits(module.capacityConverted());
            return switch (name) {
                case "canReceive" -> module.port(side) == Port.INPUT;
                case "canExtract" -> module.port(side) == Port.OUTPUT;
                case "canConnect" -> module.port(side) != Port.DISABLED;
                default -> throw new UnsupportedOperationException(name);
            };
        }
    }
    static final class MekBridge extends Bridge {
        final Object helper, execute = constant("mekanism.api.Action", "EXECUTE"), simulate = constant("mekanism.api.Action", "SIMULATE");
        MekBridge(BlockCapability<?, Direction> capability, Object helper) { super("Mekanism J", capability); this.helper = helper; }
        @Override EnergyScale scale() { return new EnergyScale(ConversionBuffer.PRECISION / number(call(call(helper, "feConversion"), "getConversion"))); }
        @Override double receive(Object target, double amount, boolean simulation, Direction side) { return amount - number(call(target, "insertEnergy", (long) amount, simulation ? simulate : execute)); }
        @Override double extract(Object target, double amount, boolean simulation, Direction side) { return number(call(target, "extractEnergy", (long) amount, simulation ? simulate : execute)); }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) {
            int container = args.length > 0 && args[0] instanceof Integer value ? value : 0;
            return switch (method.getName()) {
                case "getEnergyContainerCount" -> 1;
                case "getEnergy" -> container == 0 ? scale().wholeUnits(module.storedConverted()) : 0L;
                case "getMaxEnergy" -> container == 0 ? scale().wholeUnits(module.capacityConverted()) : 0L;
                case "getNeededEnergy" -> container == 0 ? scale().wholeUnits(Math.max(0, module.capacityConverted() - module.storedConverted())) : 0L;
                case "insertEnergy" -> container == 0 ? (long) number(args[1]) - (long) localReceive(module, side, number(args[1]), args[2] == simulate) : (long) args[1];
                case "extractEnergy" -> container == 0 ? (long) localExtract(module, side, number(args[1]), args[2] == simulate) : 0L;
                case "setEnergy" -> throw new UnsupportedOperationException("Use energy transfers");
                default -> throw new UnsupportedOperationException(method.getName());
            };
        }
    }
    static final class GregBridge extends Bridge {
        GregBridge(BlockCapability<?, Direction> capability) { super("GregTech EU", capability); }
        @Override boolean supports(Object target, Port port) { return port == Port.OUTPUT; }
        Object config() { return field(field(field(cls("com.gregtechceu.gtceu.config.ConfigHolder"), "INSTANCE"), "compat"), "energy"); }
        @Override EnergyScale scale() {
            // A single conservative rate prevents a profit when the modpack sets asymmetric rates.
            return new EnergyScale(Math.max(number(field(config(), "feToEuRatio")), number(field(config(), "euToFeRatio"))) * ConversionBuffer.PRECISION);
        }
        @Override EnergyScale inputScale() {
            return new EnergyScale(Math.min(number(field(config(), "feToEuRatio")), number(field(config(), "euToFeRatio"))) * ConversionBuffer.PRECISION);
        }
        @Override double receive(Object target, double amount, boolean simulate, Direction side) {
            if (!(boolean) call(target, "inputsEnergy", side)) return 0;
            long voltage = Math.min(32, ((Number) call(target, "getInputVoltage")).longValue());
            if (voltage <= 0) return 0;
            long amps = Math.min((long) amount / voltage, ((Number) call(target, "getInputAmperage")).longValue());
            amps = Math.min(amps, Math.max(0, ((Number) call(target, "getEnergyCapacity")).longValue() - ((Number) call(target, "getEnergyStored")).longValue()) / voltage);
            return (simulate ? amps : ((Number) call(target, "acceptEnergyFromNetwork", side, voltage, amps)).longValue()) * voltage;
        }
        @Override double extract(Object target, double amount, boolean simulate, Direction side) { return 0; } // GT sources push voltage packets; never mutate a neighbor's internal ledger.
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) {
            return switch (method.getName()) {
                case "acceptEnergyFromNetwork" -> {
                    long voltage = (long) args[1], amps = (long) args[2];
                    if (voltage <= 0 || amps <= 0 || voltage > 2_147_483_647L) yield 0L;
                    long maxAmps = Math.min(amps, (long) localReceive(module, side, Math.min(ConversionBuffer.RATE / scale().microFePerUnit(), (double) voltage * amps), true) / voltage);
                    if (maxAmps > 0) localReceive(module, side, (double) maxAmps * voltage, false);
                    yield maxAmps;
                }
                case "inputsEnergy" -> module.port(side) == Port.INPUT;
                case "outputsEnergy" -> module.port(side) == Port.OUTPUT;
                case "getEnergyStored" -> scale().wholeUnits(module.storedConverted());
                case "getEnergyCapacity" -> scale().wholeUnits(ConversionBuffer.CAPACITY);
                case "getInputVoltage" -> (long) Integer.MAX_VALUE;
                case "getInputAmperage" -> 100_000L;
                case "getOutputVoltage" -> 32L;
                case "getOutputAmperage" -> 100_000L;
                case "changeEnergy" -> throw new UnsupportedOperationException("Use voltage packets");
                default -> method.getReturnType() == boolean.class ? false : 0L;
            };
        }
    }
    private EnergyIntegrations() {}
}
