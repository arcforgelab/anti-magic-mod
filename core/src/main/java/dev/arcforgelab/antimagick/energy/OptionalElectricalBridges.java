package dev.arcforgelab.antimagick.energy;

import static dev.arcforgelab.antimagick.energy.EnergyIntegrations.*;
import dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Native electrical APIs which do not use an FE-shaped long storage. */
final class OptionalElectricalBridges {
    static void register(List<Bridge> bridges) {
        optional("ae2", () -> bridges.add(new AeBridge()));
        optional("voltaic", () -> bridges.add(new VoltaicBridge()));
        optional("ic2", () -> bridges.add(new Ic2Bridge()));
        optional("buildcraftlib", () -> bridges.add(new MjBridge()));
    }
    static final class AeBridge extends Bridge {
        final Class<?> storage = cls("appeng.api.networking.energy.IAEPowerStorage");
        final Object ae = constant("appeng.api.config.PowerUnit", "AE"), fe = constant("appeng.api.config.PowerUnit", "FE");
        final Object simulate = constant("appeng.api.config.Actionable", "SIMULATE"), execute = constant("appeng.api.config.Actionable", "MODULATE");
        final Object multiplier = constant("appeng.api.config.PowerMultiplier", "ONE");
        AeBridge() { super("AE2 AE", null); }
        @Override Object find(ServerLevel level, BlockPos pos, Direction side) { Object be = level.getBlockEntity(pos); return storage.isInstance(be) ? be : null; }
        @Override EnergyScale scale() { return new EnergyScale(number(call(ae, "convertTo", fe, 1.0)) * ConversionBuffer.PRECISION); }
        @Override boolean integral() { return false; }
        @Override double receive(Object target, double amount, boolean simulation, Direction side) {
            if (!(boolean) call(call(target, "getPowerFlow"), "isAllowInsertion")) return 0;
            return amount - number(call(target, "injectAEPower", amount, simulation ? simulate : execute));
        }
        @Override double extract(Object target, double amount, boolean simulation, Direction side) {
            if (!(boolean) call(call(target, "getPowerFlow"), "isAllowExtraction")) return 0;
            return number(call(target, "extractAEPower", amount, simulation ? simulate : execute, multiplier));
        }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) { throw new UnsupportedOperationException(); }
    }
    static final class VoltaicBridge extends Bridge {
        final Class<?> pack = cls("voltaic.prefab.utilities.object.TransferPack");
        VoltaicBridge() { super("Electrodynamics J", cap("voltaic.registers.VoltaicCapabilities", "CAPABILITY_ELECTRODYNAMIC_BLOCK")); }
        @Override EnergyScale scale() { return EnergyScale.FE; } // Voltaic's own FE wrapper is one Joule per FE.
        @Override boolean integral() { return false; }
        Object pack(double joules, double voltage) { return call(pack, "joulesVoltage", joules, voltage); }
        @Override double receive(Object target, double amount, boolean simulate, Direction side) {
            if (!(boolean) call(target, "isEnergyReceiver")) return 0;
            double voltage = number(call(target, "getVoltage"));
            if (voltage <= 0) voltage = 120;
            return number(call(call(target, "receivePower", pack(amount, voltage), simulate), "getJoules"));
        }
        @Override double extract(Object target, double amount, boolean simulate, Direction side) {
            if (!(boolean) call(target, "isEnergyProducer")) return 0;
            double voltage = number(call(target, "getVoltage"));
            if (voltage <= 0) return 0;
            return number(call(call(target, "extractPower", pack(amount, voltage), simulate), "getJoules"));
        }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) {
            return switch (method.getName()) {
                case "getJoulesStored" -> scale().units(module.storedConverted());
                case "getMaxJoulesStored" -> scale().units(module.capacityConverted());
                case "getVoltage", "getMinimumVoltage", "getMaximumVoltage", "getAmpacity" -> -1.0;
                case "isEnergyReceiver" -> module.port(side) == AbstractFieldConverterBlockEntity.Port.INPUT;
                case "isEnergyProducer" -> module.port(side) == AbstractFieldConverterBlockEntity.Port.OUTPUT;
                case "setJoulesStored" -> throw new UnsupportedOperationException("Use power transfers");
                case "receivePower" -> pack(localReceive(module, side, number(call(args[0], "getJoules")), (boolean) args[1]), number(call(args[0], "getVoltage")));
                case "extractPower" -> pack(localExtract(module, side, number(call(args[0], "getJoules")), (boolean) args[1]), number(call(args[0], "getVoltage")));
                case "getConnectedLoad" -> pack(module.port(side) == AbstractFieldConverterBlockEntity.Port.INPUT ? scale().units(module.receiveConverted(ConversionBuffer.RATE, true)) : 0, 120);
                case "onChange", "overVoltage" -> null;
                default -> throw new UnsupportedOperationException(method.getName());
            };
        }
    }
    static final class Ic2Bridge extends Bridge {
        final Class<?> sink = cls("ic2.api.energy.tile.IEnergySink"), source = cls("ic2.api.energy.tile.IEnergySource");
        Ic2Bridge() { super("IC2 EU (adjacent devices)", null); }
        @Override Object find(ServerLevel level, BlockPos pos, Direction side) {
            Object be = level.getBlockEntity(pos);
            // Conductors need EnergyNet participation and are intentionally not mistaken for batteries.
            return sink.isInstance(be) || source.isInstance(be) ? be : null;
        }
        @Override void transfer(Object target, AbstractFieldConverterBlockEntity module, Direction side, Direction face) {
            if (module.port(side) == AbstractFieldConverterBlockEntity.Port.OUTPUT && sink.isInstance(target)
                    && !(boolean) call(target, "acceptsEnergyFrom", module, face)) return;
            if (module.port(side) == AbstractFieldConverterBlockEntity.Port.INPUT && source.isInstance(target)
                    && !(boolean) call(target, "emitsEnergyTo", module, face)) return;
            super.transfer(target, module, side, face);
        }
        @Override EnergyScale scale() { return new EnergyScale(4 * ConversionBuffer.PRECISION); }
        @Override boolean integral() { return false; }
        @Override double receive(Object target, double amount, boolean simulate, Direction side) {
            if (!sink.isInstance(target)) return 0;
            // LV packets cannot overvolt a compatible sink; honor its demand before delivery.
            double voltage = ((Number) call(target, "getSinkTier")).intValue() <= 0 ? 8 : 32;
            double offered = Math.min(voltage, Math.min(amount, number(call(target, "getDemandedEnergy"))));
            if (offered <= 0) return 0;
            return simulate ? offered : offered - number(call(target, "injectEnergy", side, offered, voltage));
        }
        @Override double extract(Object target, double amount, boolean simulate, Direction side) {
            if (!source.isInstance(target)) return 0;
            double offered = bounded(number(call(target, "getOfferedEnergy")), Math.min(amount, 32));
            if (!simulate && offered > 0) call(target, "drawEnergy", offered);
            return offered;
        }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) { throw new UnsupportedOperationException(); }
    }
    static final class MjBridge extends Bridge {
        final Object service = call(cls("buildcraft.api.v2.BuildCraftApi"), "service", field(cls("buildcraft.api.v2.BuildCraftServices"), "ENERGY"));
        final Class<?> amountType = cls("buildcraft.api.v2.energy.MjAmount");
        final Object simulate = constant("buildcraft.api.v2.OperationMode", "SIMULATE"), execute = constant("buildcraft.api.v2.OperationMode", "EXECUTE");
        MjBridge() { super("BuildCraft MJ (API 2)", null); }
        @Override Object find(ServerLevel level, BlockPos pos, Direction side) { return ((java.util.Optional<?>) call(service, "port", level, pos, side)).orElse(null); }
        @Override EnergyScale scale() { return new EnergyScale(ConversionBuffer.PRECISION / number(call(call(service, "conversion"), "microMjPerFe"))); }
        @Override double receive(Object target, double amount, boolean simulation, Direction side) {
            if (!(boolean) call(target, "canInsert")) return 0;
            return number(call(call(call(target, "insert", call(amountType, "ofMicro", (long) amount), simulation ? simulate : execute), "transferred"), "microMj"));
        }
        @Override double extract(Object target, double amount, boolean simulation, Direction side) {
            if (!(boolean) call(target, "canExtract")) return 0;
            return number(call(call(call(target, "extract", call(amountType, "ofMicro", (long) amount), simulation ? simulate : execute), "transferred"), "microMj"));
        }
        @Override Object invoke(AbstractFieldConverterBlockEntity module, Direction side, Method method, Object[] args) { throw new UnsupportedOperationException(); }
    }
    private OptionalElectricalBridges() {}
}
