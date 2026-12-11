package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.GENERATOR.get(), (GeneratorBlockEntity generator, net.minecraft.core.Direction side) -> generator.energyStorage());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.RELAY.get(), (RelayBlockEntity relay, net.minecraft.core.Direction side) -> relay.energyStorage());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.FIELD_COMPRESSOR.get(), (FieldCompressorBlockEntity module, net.minecraft.core.Direction side) -> module.energyStorage(side));
        dev.arcforgelab.antimagick.energy.EnergyIntegrations.register(event);
    }
    private ModCapabilities() {}
}
