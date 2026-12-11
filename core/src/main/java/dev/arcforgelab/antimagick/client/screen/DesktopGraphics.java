package dev.arcforgelab.antimagick.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Maps desktop coordinates to Minecraft's screen-space scissor rectangles. */
public final class DesktopGraphics extends GuiGraphics {
    private final int scale;

    public DesktopGraphics(Minecraft minecraft, GuiGraphics source, int scale) {
        super(minecraft, source.bufferSource());
        this.scale = Math.max(1, scale);
        pose().last().pose().set(source.pose().last().pose());
        pose().last().normal().set(source.pose().last().normal());
    }

    @Override public void enableScissor(int left, int top, int right, int bottom) {
        super.enableScissor(left * scale, top * scale, right * scale, bottom * scale);
    }

    @Override public boolean containsPointInScissor(int x, int y) {
        // Both hit points and clip rectangles arrive in the same logical desktop coordinates.
        return super.containsPointInScissor(x * scale, y * scale);
    }

    @Override public int guiWidth() { return super.guiWidth() / scale; }
    @Override public int guiHeight() { return super.guiHeight() / scale; }
}
