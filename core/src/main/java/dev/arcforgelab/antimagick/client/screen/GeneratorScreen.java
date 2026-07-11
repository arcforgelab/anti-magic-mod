package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.api.SuppressionProfile;
import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PasswordPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import dev.arcforgelab.antimagick.network.SaveScriptPayload;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Compact desktop-like controller UI. The server remains authoritative for all state changes. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private enum App { DESKTOP, SYSTEM, CONSOLE, STATS, MAP, SETTINGS }
    private final Map<SuppressionProfile, Button> profileButtons = new LinkedHashMap<>();
    private App app = App.DESKTOP;
    private boolean startMenu;
    private boolean sideMap;
    private Button runButton;
    private MultiLineEditBox editor;
    private EditBox passwordBox;
    private PanelSnapshotPayload observedSnapshot;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 348;
        imageHeight = 246;
    }

    @Override protected void init() { super.init(); rebuild(); }

    private void rebuild() {
        observedSnapshot = PanelClientState.snapshot();
        runButton = null;
        editor = null;
        passwordBox = null;
        clearWidgets();
        profileButtons.clear();
        if (locked()) { buildLock(); return; }
        addRenderableWidget(Button.builder(text("start_menu"), button -> { startMenu = !startMenu; rebuild(); }).bounds(leftPos + 8, topPos + imageHeight - 24, 48, 16).build());
        addRenderableWidget(Button.builder(text("system"), button -> open(App.SYSTEM)).bounds(leftPos + 60, topPos + imageHeight - 24, 58, 16).build());
        addRenderableWidget(Button.builder(text("console"), button -> open(App.CONSOLE)).bounds(leftPos + 120, topPos + imageHeight - 24, 64, 16).build());
        addRenderableWidget(Button.builder(text("map"), button -> open(App.MAP)).bounds(leftPos + 186, topPos + imageHeight - 24, 42, 16).build());
        if (startMenu) {
            addRenderableWidget(Button.builder(text("system"), button -> open(App.SYSTEM)).bounds(leftPos + 8, topPos + imageHeight - 76, 88, 16).build());
            addRenderableWidget(Button.builder(text("settings"), button -> open(App.SETTINGS)).bounds(leftPos + 8, topPos + imageHeight - 58, 88, 16).build());
            addRenderableWidget(Button.builder(text("lock"), button -> { app = App.DESKTOP; PanelClientState.accept(null); rebuild(); }).bounds(leftPos + 8, topPos + imageHeight - 40, 88, 16).build());
        }
        switch (app) {
            case DESKTOP -> buildDesktop();
            case SYSTEM -> buildSystem();
            case CONSOLE -> buildConsole();
            case STATS -> { }
            case MAP -> buildMap();
            case SETTINGS -> buildSettings();
        }
    }

    private void buildDesktop() {
        addRenderableWidget(Button.builder(text("console"), button -> open(App.CONSOLE)).bounds(leftPos + 20, topPos + 48, 90, 34).build());
        addRenderableWidget(Button.builder(text("stats"), button -> open(App.STATS)).bounds(leftPos + 126, topPos + 48, 90, 34).build());
        addRenderableWidget(Button.builder(text("map"), button -> open(App.MAP)).bounds(leftPos + 232, topPos + 48, 90, 34).build());
    }

    private void buildSystem() {
        addRenderableWidget(Button.builder(Component.literal("-16"), button -> send(GeneratorMenu.RADIUS_DOWN)).bounds(leftPos + 12, topPos + 38, 42, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+16"), button -> send(GeneratorMenu.RADIUS_UP)).bounds(leftPos + 294, topPos + 38, 42, 20).build());
        runButton = addRenderableWidget(Button.builder(runLabel(), button -> send(GeneratorMenu.TOGGLE_RUN)).bounds(leftPos + 62, topPos + 38, 222, 20).build());
        for (int index = 0; index < menu.profiles().size(); index++) {
            SuppressionProfile profile = menu.profiles().get(index);
            int profileIndex = index;
            Button button = Button.builder(profileLabel(profile), ignored -> send(GeneratorMenu.PROFILE_BASE + profileIndex)).bounds(leftPos + 12, topPos + 76 + index * 22, 324, 18).build();
            profileButtons.put(profile, addRenderableWidget(button));
        }
    }

    private void buildConsole() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        editor = new MultiLineEditBox(font, leftPos + 12, topPos + 42, imageWidth - 24, imageHeight - 92, Component.literal("# script"), Component.literal("A.M. Script editor"));
        editor.setCharacterLimit(4096);
        editor.setValue(snapshot == null ? "" : snapshot.script());
        addRenderableWidget(editor);
        addRenderableWidget(Button.builder(Component.literal("SAVE"), button -> {
            if (snapshot != null) PacketDistributor.sendToServer(new SaveScriptPayload(snapshot.controller(), editor.getValue()));
        }).bounds(leftPos + imageWidth - 78, topPos + imageHeight - 48, 66, 18).build());
    }

    private void buildSettings() {
        passwordBox = new EditBox(font, leftPos + 18, topPos + 58, 190, 18, Component.literal("Password"));
        passwordBox.setMaxLength(64);
        passwordBox.setResponder(value -> { });
        addRenderableWidget(passwordBox);
        addRenderableWidget(Button.builder(Component.literal("SET PASSWORD"), button -> sendPassword((byte) 0)).bounds(leftPos + 214, topPos + 58, 122, 18).build());
        addRenderableWidget(Button.builder(Component.literal("CLEAR"), button -> sendPassword((byte) 2)).bounds(leftPos + 214, topPos + 82, 122, 18).build());
    }

    private void buildMap() {
        addRenderableWidget(Button.builder(Component.literal(sideMap ? "SIDE" : "TOP"), button -> {
            sideMap = !sideMap;
            rebuild();
        }).bounds(leftPos + 226, topPos + 42, 98, 18).build());
    }

    private void buildLock() {
        passwordBox = new EditBox(font, leftPos + 74, topPos + 112, 200, 20, Component.literal("Password"));
        passwordBox.setMaxLength(64);
        passwordBox.setResponder(value -> { });
        addRenderableWidget(passwordBox);
        addRenderableWidget(Button.builder(Component.literal("UNLOCK"), button -> sendPassword((byte) 1)).bounds(leftPos + 132, topPos + 140, 84, 20).build());
    }

    private void open(App next) { app = next; startMenu = false; rebuild(); }
    private void send(int id) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    private void sendPassword(byte mode) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (snapshot != null) PacketDistributor.sendToServer(new PasswordPayload(snapshot.controller(), mode, passwordBox.getValue()));
    }
    private boolean locked() { PanelSnapshotPayload snapshot = PanelClientState.snapshot(); return snapshot != null && snapshot.passwordSet() && !snapshot.authorized(); }
    private Component profileLabel(SuppressionProfile profile) { return Component.translatable(profile.translationKey()).append(": ").append(Component.translatable(menu.enabled(profile) ? "gui.antimagick.enabled" : "gui.antimagick.disabled")); }
    private Component runLabel() { return Component.translatable(menu.active() ? "gui.antimagick.stop" : "gui.antimagick.start"); }
    private Component text(String key) { return Component.translatable("gui.antimagick.os." + key); }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (PanelClientState.snapshot() != observedSnapshot) {
            rebuild();
            return;
        }
        if (runButton != null) { runButton.setMessage(runLabel()); runButton.active = menu.canStart(); }
        profileButtons.forEach((profile, button) -> button.setMessage(profileLabel(profile)));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF012151A);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + 23, 0xFF27313A);
        graphics.fill(leftPos + 1, topPos + imageHeight - 28, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF20262D);
        graphics.drawString(font, Component.literal("A.M. OS  /  " + app.name()), leftPos + 10, topPos + 8, 0xFFBDEBFF, false);
        if (locked()) { renderLock(graphics); return; }
        switch (app) {
            case DESKTOP -> graphics.drawString(font, Component.literal("CONTROL SURFACE"), leftPos + 12, topPos + 30, 0xFF90A4AE, false);
            case SYSTEM -> renderSystem(graphics);
            case CONSOLE -> renderConsole(graphics);
            case STATS -> renderStats(graphics);
            case MAP -> renderMap(graphics);
            case SETTINGS -> graphics.drawString(font, Component.literal("ACCESS SETTINGS"), leftPos + 18, topPos + 38, 0xFFBDEBFF, false);
        }
    }

    private void renderLock(GuiGraphics graphics) {
        graphics.drawCenteredString(font, Component.literal("A.M. OS LOCKED"), leftPos + imageWidth / 2, topPos + 76, 0xFFFFC66D);
        graphics.drawCenteredString(font, Component.literal("Enter access password"), leftPos + imageWidth / 2, topPos + 94, 0xFFB0BEC5);
    }
    private void renderSystem(GuiGraphics graphics) {
        graphics.drawString(font, Component.translatable("gui.antimagick.radius", menu.radius()), leftPos + 12, topPos + 64, 0xFFE0E0E0, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.energy", menu.energy()), leftPos + 180, topPos + 64, menu.active() ? 0xFF78DD78 : 0xFFFF7777, false);
        if (!menu.formed()) graphics.drawString(font, Component.translatable("gui.antimagick.structure_incomplete"), leftPos + 12, topPos + 208, 0xFFFFC66D, false);
    }
    private void renderConsole(GuiGraphics graphics) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        String message = snapshot == null ? "Waiting for controller..." : snapshot.scriptError().isEmpty() ? "Script accepted. Runs once per second." : snapshot.scriptError();
        graphics.drawString(font, Component.literal(message), leftPos + 12, topPos + imageHeight - 44, snapshot != null && !snapshot.scriptError().isEmpty() ? 0xFFFF7777 : 0xFF78DD78, false);
    }
    private void renderStats(GuiGraphics graphics) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        int relayCount = snapshot == null ? 0 : snapshot.relays().size();
        int activeRelays = snapshot == null ? 0 : (int) snapshot.relays().stream().filter(RelayMapEntry::active).count();
        graphics.drawString(font, Component.literal("FIELD STATUS"), leftPos + 18, topPos + 42, 0xFFBDEBFF, false);
        graphics.drawString(font, Component.literal("Energy: " + menu.energy() + " FE"), leftPos + 18, topPos + 68, 0xFFE0E0E0, false);
        graphics.drawString(font, Component.literal("Radius: " + menu.radius() + " blocks"), leftPos + 18, topPos + 86, 0xFFE0E0E0, false);
        graphics.drawString(font, Component.literal("Containment: " + (menu.formed() ? "READY" : "INCOMPLETE")), leftPos + 18, topPos + 104, menu.formed() ? 0xFF78DD78 : 0xFFFF7777, false);
        graphics.drawString(font, Component.literal("Relays: " + activeRelays + " / " + relayCount + " active"), leftPos + 18, topPos + 122, 0xFFE0E0E0, false);
    }
    private void renderMap(GuiGraphics graphics) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        int x = leftPos + 18, y = topPos + 40, size = 194;
        graphics.fill(x, y, x + size, y + size, 0xFF080B0E);
        graphics.fill(x + size / 2 - 1, y, x + size / 2 + 1, y + size, 0xFF33414C);
        graphics.fill(x, y + size / 2 - 1, x + size, y + size / 2 + 1, 0xFF33414C);
        if (snapshot == null) return;
        int cx = x + size / 2, cy = y + size / 2;
        graphics.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFFB65CFF);
        for (RelayMapEntry relay : snapshot.relays()) {
            int dx = sideMap ? relay.position().getX() - snapshot.controller().getX() : relay.position().getX() - snapshot.controller().getX();
            int dy = sideMap ? relay.position().getY() - snapshot.controller().getY() : relay.position().getZ() - snapshot.controller().getZ();
            float scale = Math.max(0.04F, 86.0F / Math.max(menu.radius(), relay.radius()));
            int px = cx + Math.round(dx * scale), py = cy + Math.round(dy * scale);
            int color = relay.active() ? 0xFF55E3E3 : 0xFF6B747A;
            graphics.fill(px - 2, py - 2, px + 3, py + 3, color);
            drawCircle(graphics, px, py, Math.max(3, Math.round(relay.radius() * scale)), 0x88000000 | (color & 0x00FFFFFF));
        }
        graphics.drawString(font, Component.literal(sideMap ? "X / Y" : "X / Z"), leftPos + 226, topPos + 68, 0xFFB0BEC5, false);
    }
    private void drawCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        for (int step = 0; step < 32; step++) {
            double angle = Math.PI * 2.0D * step / 32.0D;
            int x = centerX + (int) Math.round(Math.cos(angle) * radius);
            int y = centerY + (int) Math.round(Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) { }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY); }
}
