package dev.arcforgelab.antimagick.client;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.screen.GeneratorScreen;
import dev.arcforgelab.antimagick.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AntiMagick.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AntiMagickClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GENERATOR.get(), GeneratorScreen::new);
    }
    private AntiMagickClient() {}
}
