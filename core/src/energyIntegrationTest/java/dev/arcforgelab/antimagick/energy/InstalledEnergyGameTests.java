package dev.arcforgelab.antimagick.energy;

import static dev.arcforgelab.antimagick.energy.EnergyIntegrations.*;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class InstalledEnergyGameTests {
    @GameTest(template = "dismantling_empty")
    public static void realNativeApisUseTheSameSidedBuffer(GameTestHelper helper) {
        List<String> names = EnergyIntegrations.loadedSystems();
        for (String name : List.of("MI EU", "Mekanism J", "Grand Power", "AE2 AE", "Electrodynamics J", "BuildCraft MJ (API 2)")) {
            helper.assertTrue(names.contains(name), "Expected installed adapter missing: " + name + "; loaded: " + names);
        }
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.FIELD_COMPRESSOR.get());
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var level = helper.getLevel();
        Object mi = level.getCapability(cap("aztech.modern_industrialization.api.energy.EnergyApi", "SIDED"), module.getBlockPos(), Direction.DOWN);
        helper.assertTrue(number(call(mi, "receive", 5L, true)) == 5 && module.conversionEnergy() == 0, "Real MI API simulation");
        helper.assertTrue(number(call(mi, "receive", 5L, false)) == 5 && module.energyStorage().getEnergyStored() == 50, "MI configured EU rate");
        Object strictCap = call(field(cls("mekanism.common.capabilities.Capabilities"), "STRICT_ENERGY"), "block");
        Object mek = level.getCapability((net.neoforged.neoforge.capabilities.BlockCapability<?, Direction>) strictCap, module.getBlockPos(), Direction.DOWN);
        helper.assertTrue(number(call(mek, "insertEnergy", 250L, constant("mekanism.api.Action", "EXECUTE"))) == 0
                && module.energyStorage().getEnergyStored() == 150, "Mekanism configured Joule rate");
        Object gp = level.getCapability(cap("dev.technici4n.grandpower.api.ILongEnergyStorage", "BLOCK"), module.getBlockPos(), Direction.UP);
        helper.assertTrue(number(call(gp, "extract", 100L, false)) == 100 && module.energyStorage().getEnergyStored() == 50, "Grand Power and native APIs share one ledger");
        if (net.neoforged.fml.ModList.get().isLoaded("gtceu")) {
            Object gt = level.getCapability(cap("com.gregtechceu.gtceu.api.capability.GTCapability", "CAPABILITY_ENERGY_CONTAINER"), module.getBlockPos(), Direction.DOWN);
            helper.assertTrue(number(call(gt, "acceptEnergyFromNetwork", Direction.DOWN, 32L, 2L)) == 2, "GT accepts complete voltage packets");
            module.energyStorage().extractEnergy(256, false);
        }
        Object electro = level.getCapability(cap("voltaic.registers.VoltaicCapabilities", "CAPABILITY_ELECTRODYNAMIC_BLOCK"), module.getBlockPos(), Direction.DOWN);
        Object pack = call(cls("voltaic.prefab.utilities.object.TransferPack"), "joulesVoltage", 50.0, 480.0);
        helper.assertTrue(number(call(call(electro, "receivePower", pack, false), "getJoules")) == 50
                && module.energyStorage().getEnergyStored() == 100, "Voltaic voltage-independent receiving adapter charges exactly once");
        if (net.neoforged.fml.ModList.get().isLoaded("fluxnetworks")) {
            helper.assertTrue(names.contains("Flux Networks"), "The installed Flux adapter must initialize");
            Object fn = level.getCapability(cap("sonar.fluxnetworks.api.FluxCapabilities", "BLOCK"), module.getBlockPos(), Direction.DOWN);
            helper.assertTrue(number(call(fn, "receiveEnergyL", 123L, false)) == 123, "Real Flux native long API");
            Object fnOutput = level.getCapability(cap("sonar.fluxnetworks.api.FluxCapabilities", "BLOCK"), module.getBlockPos(), Direction.UP);
            helper.assertTrue(number(call(fnOutput, "extractEnergyL", 123L, false)) == 123
                    && module.energyStorage().getEnergyStored() == 100, "Flux shares the FE and native ledger");
        }
        if (net.neoforged.fml.ModList.get().isLoaded("ic2")) helper.assertTrue(names.contains("IC2 EU (adjacent devices)"), "The installed IC2 adapter must initialize");
        helper.succeed();
    }
    @GameTest(template = "dismantling_empty")
    public static void realAeCellAndBuildCraftStorageTransferWithoutFeFallback(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.FIELD_COMPRESSOR.get());
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var ae = new OptionalElectricalBridges.AeBridge();
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("ae2:energy_cell"));
        helper.setBlock(pos.east(), block);
        Object cell = helper.getLevel().getBlockEntity(helper.absolutePos(pos.east()));
        ae.receive(cell, 100, false, Direction.WEST);
        helper.assertTrue(ae.extract(cell, 25, true, Direction.WEST) == 25 && ae.extract(cell, 25, false, Direction.WEST) == 25, "Actual AE2 cell extraction supports simulation");
        module.setPort(Direction.EAST, dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port.INPUT);
        ae.transfer(cell, module, Direction.EAST, Direction.WEST);
        helper.assertTrue(module.energyStorage().getEnergyStored() == 150, "Remaining 75 AE convert to exactly 150 FE");
        var mj = new OptionalElectricalBridges.MjBridge();
        Object capacity = call(mj.amountType, "ofMicro", 1_000_000_000L);
        Object storage = call(mj.service, "createStorage", capacity);
        mj.transfer(storage, module, Direction.UP, Direction.DOWN);
        helper.assertTrue(module.energyStorage().getEnergyStored() == 0, "BuildCraft consumes only the available FE equivalent");
        module.setPort(Direction.UP, dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port.INPUT);
        mj.transfer(storage, module, Direction.UP, Direction.DOWN);
        helper.assertTrue(module.energyStorage().getEnergyStored() <= 150 && module.energyStorage().getEnergyStored() >= 149, "Native MJ round trip cannot gain energy");
        helper.succeed();
    }
    @GameTest(template = "dismantling_empty")
    public static void installedIc2DeviceUsesItsPublicEnergyContract(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("ic2")) { helper.succeed(); return; }
        BlockPos pos = new BlockPos(2, 2, 2);
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("ic2:batbox"));
        helper.assertTrue(block != net.minecraft.world.level.block.Blocks.AIR, "The actual IC2 BatBox must exist");
        helper.setBlock(pos, block);
        Object box = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var bridge = new OptionalElectricalBridges.Ic2Bridge();
        helper.assertTrue(bridge.receive(box, 32, true, Direction.UP) == 32, "IC2 simulation must accept an LV packet");
        helper.assertTrue(bridge.receive(box, 32, false, Direction.UP) == 32, "IC2 injection uses the public energy sink");
        helper.assertTrue(bridge.extract(box, 32, true, Direction.UP) == 32 && bridge.extract(box, 32, false, Direction.UP) == 32
                && bridge.extract(box, 32, false, Direction.UP) == 0, "IC2 drawEnergy must debit the actual source exactly once");
        helper.setBlock(pos.west(), ModBlocks.FIELD_COMPRESSOR.get());
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos.west()));
        module.setPort(Direction.EAST, dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port.INPUT);
        call(box, "setFacing", Direction.WEST);
        bridge.receive(box, 32, false, Direction.UP);
        bridge.transfer(box, module, Direction.EAST, Direction.WEST);
        helper.assertTrue(module.energyStorage().getEnergyStored() == 128, "An adjacent real BatBox must supply the converter through its permitted output side");
        module.setPort(Direction.EAST, dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port.OUTPUT);
        bridge.transfer(box, module, Direction.EAST, Direction.WEST);
        helper.assertTrue(module.energyStorage().getEnergyStored() == 128, "IC2 must refuse input into its output face");
        call(box, "setFacing", Direction.NORTH);
        bridge.transfer(box, module, Direction.EAST, Direction.WEST);
        helper.assertTrue(module.energyStorage().getEnergyStored() == 0, "The converter must supply a real IC2 receiver after the face is corrected");
        helper.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void gregTechOutputUsesActualMachineVoltagePackets(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("gtceu")) { helper.succeed(); return; }
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.FIELD_COMPRESSOR.get());
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("gtceu:lv_macerator"));
        helper.assertTrue(block != net.minecraft.world.level.block.Blocks.AIR, "Actual LV macerator must exist");
        helper.setBlock(pos.east(), block);
        var bridge = new EnergyIntegrations.GregBridge(cap("com.gregtechceu.gtceu.api.capability.GTCapability", "CAPABILITY_ENERGY_CONTAINER"));
        Object target = bridge.find(helper.getLevel(), helper.absolutePos(pos.east()), Direction.DOWN);
        helper.assertTrue(target != null, "Actual GT machine must expose its EU capability");
        module.energyStorage(Direction.DOWN).receiveEnergy(1000, false);
        long before = ((Number) call(target, "getEnergyStored")).longValue();
        bridge.transfer(target, module, Direction.EAST, Direction.DOWN);
        long delivered = ((Number) call(target, "getEnergyStored")).longValue() - before;
        helper.assertTrue(delivered > 0 && delivered % 32 == 0
                && module.energyStorage().getEnergyStored() == 1000 - delivered * 4, "Safe complete LV packets must charge the exact FE amount");
        Object output = bridge.view(module, Direction.UP);
        helper.assertTrue((boolean) call(output, "outputsEnergy", Direction.UP), "Output capability must advertise its actual direction");
        helper.succeed();
    }

}
