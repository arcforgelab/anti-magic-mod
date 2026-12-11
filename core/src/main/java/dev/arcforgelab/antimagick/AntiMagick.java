package dev.arcforgelab.antimagick;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.registry.ModCapabilities;
import dev.arcforgelab.antimagick.registry.ModItems;
import dev.arcforgelab.antimagick.registry.ModMenus;
import dev.arcforgelab.antimagick.runtime.DomeEvents;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.network.ScreenFlashPayload;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.ConsoleCommandPayload;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import dev.arcforgelab.antimagick.network.AccountPayload;
import dev.arcforgelab.antimagick.network.AccountSettingsPayload;
import dev.arcforgelab.antimagick.network.RenameRelayPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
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
        modBus.addListener(AntiMagick::registerPayloads);
        modBus.addListener((ModConfigEvent.Reloading event) -> {
            if (event.getConfig().getSpec() == AntiMagickConfig.SPEC) DomeNetworkRegistry.invalidateProfiles();
        });
        container.registerConfig(ModConfig.Type.SERVER, AntiMagickConfig.SPEC);
        DomeEvents.register();
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.GENERATOR);
            event.accept(ModItems.CONTAINMENT_FRAME);
            event.accept(ModItems.FLUX_EMITTER);
            event.accept(ModItems.OBSERVATION_GLASS);
            event.accept(ModItems.FIELD_COMPRESSOR);
            event.accept(ModItems.RELAY);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.LINKER);
            event.accept(ModItems.MAINTENANCE_WRENCH);
            event.accept(ModItems.AUTHOR_KEY);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("4").playToClient(ScreenFlashPayload.TYPE, ScreenFlashPayload.STREAM_CODEC, ScreenFlashPayload::handle);
        event.registrar("4")
                .playToClient(PanelSnapshotPayload.TYPE, PanelSnapshotPayload.STREAM_CODEC, PanelSnapshotPayload::handle)
                .playToClient(ConsoleResponsePayload.TYPE, ConsoleResponsePayload.STREAM_CODEC, ConsoleResponsePayload::handle)
                .playToServer(ConsoleCommandPayload.TYPE, ConsoleCommandPayload.STREAM_CODEC, ConsoleCommandPayload::handle)
                .playToServer(AccountPayload.TYPE, AccountPayload.STREAM_CODEC, AccountPayload::handle)
                .playToServer(AccountSettingsPayload.TYPE, AccountSettingsPayload.STREAM_CODEC, AccountSettingsPayload::handle)
                .playToServer(RenameRelayPayload.TYPE, RenameRelayPayload.STREAM_CODEC, RenameRelayPayload::handle);
    }
}
