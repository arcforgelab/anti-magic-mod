package dev.arcforgelab.antimagick.computer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod("antimagick_cc_tweaked")
public final class ComputerIntegration {
    public ComputerIntegration(IEventBus bus) {
        if (ModList.get().isLoaded("computercraft")) bus.addListener(FieldPeripheral::register);
    }
}
