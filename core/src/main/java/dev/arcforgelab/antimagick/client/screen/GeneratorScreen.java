package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.api.SuppressionProfile;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private final Map<SuppressionProfile, Button> profileButtons = new LinkedHashMap<>();
    private Button runButton;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 248;
        imageHeight = 132 + menu.profiles().size() * 24;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("-16"), button -> send(GeneratorMenu.RADIUS_DOWN)).bounds(leftPos + 12, topPos + 37, 42, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+16"), button -> send(GeneratorMenu.RADIUS_UP)).bounds(leftPos + 194, topPos + 37, 42, 20).build());
        runButton = addRenderableWidget(Button.builder(runLabel(), button -> send(GeneratorMenu.TOGGLE_RUN)).bounds(leftPos + 64, topPos + 37, 120, 20).build());
        for (int index = 0; index < menu.profiles().size(); index++) {
            SuppressionProfile profile = menu.profiles().get(index);
            int profileIndex = index;
            Button button = Button.builder(profileLabel(profile), ignored -> send(GeneratorMenu.PROFILE_BASE + profileIndex))
                    .bounds(leftPos + 12, topPos + 92 + index * 24, 224, 20).build();
            profileButtons.put(profile, addRenderableWidget(button));
        }
    }

    private void send(int id) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    private Component profileLabel(SuppressionProfile profile) {
        return Component.translatable(profile.translationKey()).append(": ")
                .append(Component.translatable(menu.enabled(profile) ? "gui.antimagick.enabled" : "gui.antimagick.disabled"));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        profileButtons.forEach((profile, button) -> button.setMessage(profileLabel(profile)));
        runButton.setMessage(runLabel());
        runButton.active = menu.canStart();
    }

    private Component runLabel() { return Component.translatable(menu.active() ? "gui.antimagick.stop" : "gui.antimagick.start"); }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xEE1B1E24);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF30343B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 12, 12, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.radius", menu.radius()), 64, 43, 0xFFE0E0E0, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.energy", menu.energy()).append("  ")
                .append(Component.translatable(menu.active() ? "gui.antimagick.active" : "gui.antimagick.idle")), 12, 61, menu.active() ? 0xFF78DD78 : 0xFFFF7777, false);
        if (!menu.formed()) graphics.drawString(font, Component.translatable("gui.antimagick.structure_incomplete"), 12, 76, 0xFFFFC66D, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY); }
}
