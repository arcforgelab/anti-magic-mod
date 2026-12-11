package dev.arcforgelab.antimagick.energy;

import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class EnergyBridgeGameTests {
    public interface LongPort {
        long receive(long amount, boolean simulate);
        long extract(long amount, boolean simulate);
        long getAmount();
        long getCapacity();
        boolean canReceive();
        boolean canExtract();
    }
    @GameTest(template = "dismantling_empty")
    public static void nativeViewsShareTheFeLedgerAndSimulationBudget(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.FIELD_COMPRESSOR.get());
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var capability = BlockCapability.createSided(ResourceLocation.fromNamespaceAndPath("antimagick_test", "long_energy"), LongPort.class);
        var bridge = new EnergyIntegrations.LongBridge("Test EU", capability, "receive", "extract", "getAmount", "getCapacity", () -> 10);
        LongPort input = (LongPort) bridge.view(module, Direction.DOWN), output = (LongPort) bridge.view(module, Direction.UP);
        helper.assertTrue(input.receive(Long.MAX_VALUE, true) == 10_000 && module.conversionEnergy() == 0, "Native simulation must clamp before multiplying");
        helper.assertTrue(input.receive(5, false) == 5 && module.energyStorage().getEnergyStored() == 50, "Five EU must be exactly fifty FE");
        helper.assertTrue(output.extract(2, true) == 2 && output.extract(2, false) == 2 && output.getAmount() == 3, "Native extraction must charge its exact rate");
        helper.assertTrue(!input.canExtract() && !output.canReceive() && output.receive(10, false) == 0, "Native proxies must honor sided ports");
        helper.assertTrue(module.energyStorage().extractEnergy(30, false) == 30 && output.extract(1, false) == 0, "FE and native interfaces must use the same balance");
        helper.succeed();
    }
}
