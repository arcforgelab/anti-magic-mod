package dev.arcforgelab.antimagick;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.registry.ModCapabilities;
import dev.arcforgelab.antimagick.registry.ModItems;
import dev.arcforgelab.antimagick.registry.ModMenus;
import dev.arcforgelab.antimagick.runtime.DomeEvents;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTabs;

@Mod(AntiMagick.MOD_ID)
public final class AntiMagick {
    public static final String MOD_ID = "antimagick";

    public AntiMagick(IEventBus modBus, ModContainer container) {
        CoreProfiles.bootstrap();
        ModBlocks.REGISTER.register(modBus);
        ModItems.REGISTER.register(modBus);
        ModMenus.REGISTER.register(modBus);
        ModBlockEntities.REGISTER.register(modBus);
        modBus.addListener(ModCapabilities::register);
        modBus.addListener(AntiMagick::addCreativeTabItems);
        container.registerConfig(ModConfig.Type.SERVER, AntiMagickConfig.SPEC);
        DomeEvents.register();
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.GENERATOR);
            event.accept(ModItems.RELAY);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.LINKER);
            event.accept(ModItems.AUTHOR_KEY);
        }
    }
}
