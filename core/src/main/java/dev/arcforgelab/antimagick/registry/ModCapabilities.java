package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.GENERATOR.get(), (GeneratorBlockEntity generator, net.minecraft.core.Direction side) -> generator.energyStorage());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.RELAY.get(), (RelayBlockEntity relay, net.minecraft.core.Direction side) -> relay.energyStorage());
    }
    private ModCapabilities() {}
}
