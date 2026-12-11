package dev.arcforgelab.antimagick.gametest;

import dev.arcforgelab.antimagick.energy.ConversionBuffer;
import dev.arcforgelab.antimagick.energy.EnergyScale;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.AbstractFieldConverterBlockEntity.Port;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class EnergyConverterGameTests {
    private static FieldCompressorBlockEntity fixture(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.FIELD_COMPRESSOR.get());
        return (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    @GameTest(template = "dismantling_empty")
    public static void ordinaryConversionNeedsNoGeneratorOwnerOrPrivateActivation(GameTestHelper helper) {
        var module = fixture(helper);
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.east(), ModBlocks.GENERATOR.get());
        var controller = (GeneratorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos.east()));
        var input = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, module.getBlockPos(), Direction.DOWN);
        helper.assertTrue(input.receiveEnergy(5000, true) == 5000 && module.conversionEnergy() == 0, "Simulation must not change the converter");
        helper.assertTrue(input.receiveEnergy(5000, false) == 5000 && input.extractEnergy(5000, false) == 0, "Input is one-way");
        helper.assertTrue(module.energyStorage(Direction.EAST).receiveEnergy(5000, false) == 0, "Output must refuse input");
        module.converterTick();
        helper.assertTrue(controller.energyStored() == 5000 && module.conversionEnergy() == 0, "Only real input FE must be delivered to an adjacent machine");
        module.converterTick();
        helper.assertTrue(controller.energyStored() == 5000, "Idle converters must never generate energy");
        helper.succeed();
    }
    @GameTest(template = "dismantling_empty")
    public static void conversionPersistsPortsAndChargeButDoesNotImportPrivateLegacyEnergy(GameTestHelper helper) {
        var module = fixture(helper);
        module.setPort(Direction.NORTH, Port.INPUT);
        module.setPort(Direction.DOWN, Port.DISABLED);
        module.energyStorage(Direction.NORTH).receiveEnergy(12345, false);
        CompoundTag saved = module.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putInt("Energy", 2_000_000);
        module.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(module.conversionEnergy() == 12345L * ConversionBuffer.PRECISION && module.port(Direction.NORTH) == Port.INPUT
                && module.port(Direction.DOWN) == Port.DISABLED, "Normal charge and side configuration must survive NBT");
        helper.assertTrue(module.energyStorage(Direction.DOWN).receiveEnergy(100, false) == 0
                && module.energyStorage(Direction.DOWN).extractEnergy(100, false) == 0, "Disabled ports must refuse both directions");
        helper.succeed();
    }
    @GameTest(template = "dismantling_empty")
    public static void sharedBudgetAndFractionalConversionsCannotCreateEnergy(GameTestHelper helper) {
        ConversionBuffer buffer = new ConversionBuffer();
        helper.assertTrue(buffer.receive(Long.MAX_VALUE, true, 1) == ConversionBuffer.RATE && buffer.amount() == 0, "Simulation checks the global rate");
        buffer.receive(ConversionBuffer.RATE, false, 1);
        helper.assertTrue(buffer.receive(1, false, 1) == 0, "Multiple APIs must share one input budget");
        helper.assertTrue(buffer.extract(ConversionBuffer.RATE, false, 1) == ConversionBuffer.RATE && buffer.extract(1, false, 1) == 0, "One global output budget");
        for (double ratio : new double[]{0.4, 1, 2, 4, 10, 0.00001, 1.0 / 3}) {
            EnergyScale scale = new EnergyScale(ratio * ConversionBuffer.PRECISION);
            for (int units = 1; units <= 64; units++) {
                long credit = scale.credit(units);
                helper.assertTrue(scale.debit(units) >= credit && scale.wholeUnits(credit) <= units, "Round trips must not create native energy");
            }
        }
        buffer.restore(Long.MAX_VALUE);
        helper.assertTrue(buffer.amount() == ConversionBuffer.CAPACITY, "Corrupt NBT cannot overflow the buffer");
        buffer.extract(1, false, 2);
        buffer.receive(1, false, 2);
        buffer.refund(1);
        helper.assertTrue(buffer.amount() == ConversionBuffer.CAPACITY, "A reentrant refill during a rejected outbound transfer cannot overflow capacity");
        helper.succeed();
    }
}
