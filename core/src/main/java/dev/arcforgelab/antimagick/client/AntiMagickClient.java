package dev.arcforgelab.antimagick.client;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.screen.GeneratorScreen;
import dev.arcforgelab.antimagick.client.render.GeneratorRenderer;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AntiMagick.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AntiMagickClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GENERATOR.get(), GeneratorScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.GENERATOR.get(), GeneratorRenderer::new);
    }

    public static void triggerContainmentFlash() { ClientContainmentEffects.trigger(); }
    private AntiMagickClient() {}
}
