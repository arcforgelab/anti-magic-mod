package dev.arcforgelab.antimagick.client;

import dev.arcforgelab.antimagick.AntiMagick;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = AntiMagick.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ClientContainmentEffects {
    private static int flashTicks;

    @SubscribeEvent
    public static void renderContainmentFlash(RenderGuiEvent.Post event) {
        if (flashTicks <= 0) return;
        int alpha = Math.clamp((int) (235 * flashTicks / 30.0F), 0, 235);
        event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), alpha << 24 | 0xFFFFFF);
        flashTicks--;
    }

    public static void trigger() { flashTicks = 30; }
    private ClientContainmentEffects() {}
}
