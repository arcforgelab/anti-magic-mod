package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PasswordPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import dev.arcforgelab.antimagick.network.SaveScriptPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Windows XP inspired controller desktop. Server packets remain authoritative. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private enum App { SYSTEM, CONSOLE, STATS, MAP, SETTINGS }

    private static final int TASKBAR_HEIGHT = 22;
    private final EnumMap<App, AppWindow> windows = new EnumMap<>(App.class);
    private boolean startMenu;
    private boolean sideMap;
    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;
    private long zCounter;
    private AppWindow draggingWindow;
    private MultiLineEditBox editor;
    private EditBox passwordBox;
    private PanelSnapshotPayload observedSnapshot;
    private String consoleDraft = "";
    private boolean consoleDirty;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 348;
        imageHeight = 246;
        windows.put(App.SYSTEM, new AppWindow(App.SYSTEM, 16, 26, 316, 184));
        windows.put(App.CONSOLE, new AppWindow(App.CONSOLE, 42, 42, 268, 162));
        windows.put(App.STATS, new AppWindow(App.STATS, 66, 48, 214, 144));
        windows.put(App.MAP, new AppWindow(App.MAP, 88, 34, 224, 174));
        windows.put(App.SETTINGS, new AppWindow(App.SETTINGS, 82, 70, 202, 112));
        AppWindow system = windows.get(App.SYSTEM);
        system.open = true;
        system.z = ++zCounter;
    }

    @Override
    protected void init() {
        super.init();
        rebuild();
    }

    private void rebuild() {
        observedSnapshot = PanelClientState.snapshot();
        editor = null;
        passwordBox = null;
        clearWidgets();
        if (locked()) {
            buildLock();
            return;
        }
        for (AppWindow window : visibleWindows()) buildWindowWidgets(window);
    }

    private void buildWindowWidgets(AppWindow window) {
        int x = leftPos + window.x;
        int y = topPos + window.y;
        switch (window.app) {
            case SYSTEM -> {
                // All controls are rendered and hit-tested with their window, not separate Minecraft buttons.
            }
            case CONSOLE -> {
                editor = new MultiLineEditBox(font, x + 8, y + 26, window.width - 16, window.height - 54, Component.literal("# script"), text("script_editor"));
                editor.setCharacterLimit(4096);
                editor.setValue(consoleDirty ? consoleDraft : script());
                editor.setValueListener(value -> { consoleDraft = value; consoleDirty = true; });
                addRenderableWidget(editor);
            }
            case MAP -> { }
            case SETTINGS -> {
                passwordBox = new EditBox(font, x + 10, y + 34, window.width - 20, 18, text("password"));
                passwordBox.setMaxLength(64);
                addRenderableWidget(passwordBox);
            }
            case STATS -> { }
        }
    }

    private void buildLock() {
        passwordBox = new EditBox(font, leftPos + 74, topPos + 112, 200, 20, text("password"));
        passwordBox.setMaxLength(64);
        addRenderableWidget(passwordBox);
    }

    private void saveScript() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (snapshot != null && editor != null) {
            consoleDraft = editor.getValue();
            consoleDirty = false;
            PacketDistributor.sendToServer(new SaveScriptPayload(snapshot.controller(), consoleDraft));
        }
    }

    private void send(int id) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    private void sendPassword(byte mode) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (snapshot != null && passwordBox != null) {
            PacketDistributor.sendToServer(new PasswordPayload(snapshot.controller(), mode, passwordBox.getValue()));
            passwordBox.setValue("");
        }
    }

    private void open(App app) {
        AppWindow window = windows.get(app);
        window.open = true;
        focus(window);
    }

    private void focus(AppWindow window) {
        window.z = ++zCounter;
        startMenu = false;
        rebuild();
    }

    private void close(AppWindow window) {
        window.open = false;
        if (window.app == App.CONSOLE && editor != null) consoleDraft = editor.getValue();
        rebuild();
    }

    private List<AppWindow> visibleWindows() {
        List<AppWindow> result = new ArrayList<>();
        for (AppWindow window : windows.values()) if (window.open) result.add(window);
        result.sort(Comparator.comparingLong(window -> window.z));
        return result;
    }

    private boolean locked() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        return snapshot != null && snapshot.passwordSet() && !snapshot.authorized();
    }

    private String script() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        return snapshot == null ? "" : snapshot.script();
    }

    private Component text(String key) { return Component.translatable("gui.antimagick.os." + key); }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (PanelClientState.snapshot() != observedSnapshot) {
            if (!consoleDirty) consoleDraft = script();
            rebuild();
            return;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (locked()) {
            if (inside(mouseX, mouseY, leftPos + 132, topPos + 140, 84, 20)) {
                sendPassword((byte) 1);
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (inside(mouseX, mouseY, leftPos + 4, topPos + imageHeight - 20, 54, 16)) {
            startMenu = !startMenu;
            rebuild();
            return true;
        }
        if (startMenu) {
            int menuY = topPos + imageHeight - 20 - App.values().length * 20;
            for (App app : App.values()) {
                if (inside(mouseX, mouseY, leftPos + 4, menuY, 100, 18)) { open(app); return true; }
                menuY += 20;
            }
        }
        int taskX = leftPos + 62;
        for (App app : App.values()) {
            AppWindow taskWindow = windows.get(app);
            if (taskWindow.open) {
                if (inside(mouseX, mouseY, taskX, topPos + imageHeight - 20, 52, 16)) { focus(taskWindow); return true; }
                taskX += 54;
            }
        }
        List<AppWindow> order = visibleWindows();
        for (int index = order.size() - 1; index >= 0; index--) {
            AppWindow window = order.get(index);
            int x = leftPos + window.x;
            int y = topPos + window.y;
            if (mouseX < x || mouseX > x + window.width || mouseY < y || mouseY > y + window.height) continue;
            if (mouseX >= x + window.width - 16 && mouseY <= y + 16) {
                close(window);
                return true;
            }
            if (mouseY <= y + 18) {
                focus(window);
                dragging = true;
                draggingWindow = window;
                dragOffsetX = (int) mouseX - x;
                dragOffsetY = (int) mouseY - y;
                return true;
            }
            if (window.z != zCounter) {
                focus(window);
                return true;
            }
            if (handleWindowClick(window, mouseX, mouseY)) return true;
            break;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleWindowClick(AppWindow window, double mouseX, double mouseY) {
        int x = leftPos + window.x;
        int y = topPos + window.y;
        switch (window.app) {
            case SYSTEM -> {
                if (inside(mouseX, mouseY, x + 8, y + 28, 40, 18)) { send(GeneratorMenu.RADIUS_DOWN); return true; }
                if (inside(mouseX, mouseY, x + window.width - 48, y + 28, 40, 18)) { send(GeneratorMenu.RADIUS_UP); return true; }
                if (inside(mouseX, mouseY, x + 52, y + 28, window.width - 104, 18) && menu.canStart()) { send(GeneratorMenu.TOGGLE_RUN); return true; }
                int profileY = y + 60;
                for (int index = 0; index < menu.profiles().size() && profileY <= y + window.height - 18; index++, profileY += 17) {
                    if (inside(mouseX, mouseY, x + 8, profileY, window.width - 16, 17)) { send(GeneratorMenu.PROFILE_BASE + index); return true; }
                }
            }
            case CONSOLE -> {
                if (inside(mouseX, mouseY, x + window.width - 66, y + window.height - 23, 58, 16)) { saveScript(); return true; }
            }
            case MAP -> {
                if (inside(mouseX, mouseY, x + window.width - 55, y + 24, 47, 16)) { sideMap = !sideMap; return true; }
            }
            case SETTINGS -> {
                if (inside(mouseX, mouseY, x + 10, y + 62, 112, 17)) { sendPassword((byte) 0); return true; }
                if (inside(mouseX, mouseY, x + 128, y + 62, 62, 17)) { sendPassword((byte) 2); return true; }
            }
            case STATS -> { }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && draggingWindow != null) {
            draggingWindow.x = clamp((int) mouseX - leftPos - dragOffsetX, 0, imageWidth - draggingWindow.width);
            draggingWindow.y = clamp((int) mouseY - topPos - dragOffsetY, 0, imageHeight - TASKBAR_HEIGHT - draggingWindow.height);
            relayoutInput(draggingWindow);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            draggingWindow = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int clamp(int value, int minimum, int maximum) { return Math.max(minimum, Math.min(maximum, value)); }
    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) { return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height; }

    private void relayoutInput(AppWindow window) {
        int x = leftPos + window.x;
        int y = topPos + window.y;
        if (window.app == App.CONSOLE && editor != null) editor.setPosition(x + 8, y + 26);
        if (window.app == App.SETTINGS && passwordBox != null) passwordBox.setPosition(x + 10, y + 34);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2056A2);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - TASKBAR_HEIGHT - 2, 0xFF3F87C8);
        if (locked()) {
            renderLock(graphics);
            return;
        }
        for (AppWindow window : visibleWindows()) renderWindow(graphics, window);
        renderTaskbar(graphics);
    }

    private void renderTaskbar(GuiGraphics graphics) {
        int y = topPos + imageHeight - TASKBAR_HEIGHT;
        graphics.fill(leftPos, y, leftPos + imageWidth, topPos + imageHeight, 0xFF245EDC);
        graphics.fill(leftPos, y, leftPos + imageWidth, y + 2, 0xFF6CA5FF);
        renderControl(graphics, leftPos + 4, y + 3, 54, 16, text("start_menu"), startMenu || false);
        int x = leftPos + 62;
        for (App app : App.values()) {
            AppWindow window = windows.get(app);
            if (!window.open) continue;
            renderControl(graphics, x, y + 3, 52, 16, text(app.name().toLowerCase()), window.z == zCounter);
            x += 54;
        }
        if (startMenu) {
            int menuY = y - App.values().length * 20;
            graphics.fill(leftPos + 2, menuY - 2, leftPos + 106, y, 0xFF17427D);
            for (App app : App.values()) {
                renderControl(graphics, leftPos + 4, menuY, 100, 18, text(app.name().toLowerCase()), false);
                menuY += 20;
            }
        }
    }

    private void renderWindow(GuiGraphics graphics, AppWindow window) {
        int x = leftPos + window.x;
        int y = topPos + window.y;
        boolean active = window.z == zCounter;
        graphics.fill(x, y, x + window.width, y + window.height, 0xFF0B346C);
        graphics.fill(x + 2, y + 2, x + window.width - 2, y + 18, active ? 0xFF2866D9 : 0xFF56769E);
        graphics.fill(x + 2, y + 20, x + window.width - 2, y + window.height - 2, 0xFFEAF2FC);
        graphics.fill(x + window.width - 16, y + 3, x + window.width - 4, y + 15, 0xFFDA3D3D);
        graphics.drawCenteredString(font, Component.literal("x"), x + window.width - 10, y + 5, 0xFFFFFFFF);
        graphics.drawString(font, text(window.app.name().toLowerCase()), x + 7, y + 6, 0xFFFFFFFF, false);
        switch (window.app) {
            case SYSTEM -> renderSystem(graphics, x, y, window);
            case CONSOLE -> renderConsole(graphics, x, y, window);
            case STATS -> renderStats(graphics, x, y);
            case MAP -> renderMap(graphics, x, y, window);
            case SETTINGS -> renderSettings(graphics, x, y);
        }
    }

    private void renderSystem(GuiGraphics graphics, int x, int y, AppWindow window) {
        renderControl(graphics, x + 8, y + 28, 40, 18, Component.literal("-16"), false);
        renderControl(graphics, x + window.width - 48, y + 28, 40, 18, Component.literal("+16"), false);
        renderControl(graphics, x + 52, y + 28, window.width - 104, 18, Component.translatable(menu.active() ? "gui.antimagick.stop" : "gui.antimagick.start"), !menu.canStart());
        graphics.drawString(font, Component.translatable("gui.antimagick.radius", menu.radius()), x + 8, y + 50, 0xFF18395F, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.energy", menu.energy()), x + window.width - 104, y + 50, menu.active() ? 0xFF168A25 : 0xFFB82E2E, false);
        int profileY = y + 60;
        for (int index = 0; index < menu.profiles().size() && profileY <= y + window.height - 18; index++, profileY += 17) {
            var profile = menu.profiles().get(index);
            Component label = Component.translatable(profile.translationKey()).append(": ").append(Component.translatable(menu.enabled(profile) ? "gui.antimagick.enabled" : "gui.antimagick.disabled"));
            renderControl(graphics, x + 8, profileY, window.width - 16, 17, label, menu.enabled(profile));
        }
        if (!menu.formed()) graphics.drawString(font, Component.translatable("gui.antimagick.structure_incomplete"), x + 8, y + window.height - 15, 0xFFB82E2E, false);
    }

    private void renderConsole(GuiGraphics graphics, int x, int y, AppWindow window) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        String message = snapshot == null ? "Waiting for controller" : snapshot.scriptError().isEmpty() ? "Runs once per second" : snapshot.scriptError();
        graphics.drawString(font, Component.literal(message), x + 8, y + window.height - 20, snapshot != null && !snapshot.scriptError().isEmpty() ? 0xFFB82E2E : 0xFF168A25, false);
        renderControl(graphics, x + window.width - 66, y + window.height - 23, 58, 16, text("save"), false);
    }

    private void renderStats(GuiGraphics graphics, int x, int y) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        int relayCount = snapshot == null ? 0 : snapshot.relays().size();
        int activeRelays = snapshot == null ? 0 : (int) snapshot.relays().stream().filter(RelayMapEntry::active).count();
        graphics.drawString(font, text("field_status"), x + 10, y + 28, 0xFF18395F, false);
        graphics.drawString(font, Component.literal("Energy: " + menu.energy() + " FE"), x + 10, y + 48, 0xFF18395F, false);
        graphics.drawString(font, Component.literal("Radius: " + menu.radius()), x + 10, y + 64, 0xFF18395F, false);
        graphics.drawString(font, Component.literal("Containment: " + (menu.formed() ? "READY" : "INCOMPLETE")), x + 10, y + 80, menu.formed() ? 0xFF168A25 : 0xFFB82E2E, false);
        graphics.drawString(font, Component.literal("Relays: " + activeRelays + " / " + relayCount), x + 10, y + 96, 0xFF18395F, false);
    }

    private void renderSettings(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, text("access_settings"), x + 10, y + 24, 0xFF18395F, false);
        renderControl(graphics, x + 10, y + 62, 112, 17, text("set_password"), false);
        renderControl(graphics, x + 128, y + 62, 62, 17, text("clear"), false);
    }

    private void renderMap(GuiGraphics graphics, int x, int y, AppWindow window) {
        renderControl(graphics, x + window.width - 55, y + 24, 47, 16, text(sideMap ? "side" : "top"), false);
        int mapX = x + 10;
        int mapY = y + 44;
        int size = Math.min(window.width - 20, window.height - 54);
        graphics.fill(mapX, mapY, mapX + size, mapY + size, 0xFF18395F);
        graphics.fill(mapX + size / 2, mapY, mapX + size / 2 + 1, mapY + size, 0xFF87B7DE);
        graphics.fill(mapX, mapY + size / 2, mapX + size, mapY + size / 2 + 1, 0xFF87B7DE);
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (snapshot == null) return;
        int centerX = mapX + size / 2;
        int centerY = mapY + size / 2;
        graphics.fill(centerX - 3, centerY - 3, centerX + 4, centerY + 4, 0xFFFFD24D);
        for (RelayMapEntry relay : snapshot.relays()) {
            int dx = relay.position().getX() - snapshot.controller().getX();
            int dy = (sideMap ? relay.position().getY() : relay.position().getZ()) - (sideMap ? snapshot.controller().getY() : snapshot.controller().getZ());
            float scale = Math.max(0.04F, (size / 2.5F) / Math.max(menu.radius(), relay.radius()));
            int pointX = centerX + Math.round(dx * scale);
            int pointY = centerY + Math.round(dy * scale);
            int color = relay.active() ? 0xFF63E6BE : 0xFF9AAAB8;
            graphics.fill(pointX - 2, pointY - 2, pointX + 3, pointY + 3, color);
            drawCircle(graphics, pointX, pointY, Math.max(3, Math.round(relay.radius() * scale)), 0x55000000 | (color & 0x00FFFFFF));
        }
    }

    private void drawCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        for (int step = 0; step < 32; step++) {
            double angle = Math.PI * 2.0D * step / 32.0D;
            int x = centerX + (int) Math.round(Math.cos(angle) * radius);
            int y = centerY + (int) Math.round(Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void renderLock(GuiGraphics graphics) {
        graphics.fill(leftPos + 48, topPos + 70, leftPos + imageWidth - 48, topPos + 174, 0xFFEAF2FC);
        graphics.fill(leftPos + 50, topPos + 72, leftPos + imageWidth - 50, topPos + 90, 0xFF2866D9);
        graphics.drawString(font, text("locked"), leftPos + 58, topPos + 78, 0xFFFFFFFF, false);
        graphics.drawCenteredString(font, text("enter_password"), leftPos + imageWidth / 2, topPos + 100, 0xFF18395F);
        renderControl(graphics, leftPos + 132, topPos + 140, 84, 20, text("unlock"), false);
    }

    private void renderControl(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean selected) {
        int border = selected ? 0xFF0A3B85 : 0xFF153A68;
        int fill = selected ? 0xFFBFD8F5 : 0xFFEAF2FC;
        graphics.fill(x, y, x + width, y + height, border);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, fill);
        graphics.drawCenteredString(font, label, x + width / 2, y + Math.max(3, (height - 8) / 2), selected ? 0xFF0B346C : 0xFF18395F);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) { }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY); }

    private static final class AppWindow {
        private final App app;
        private final int width;
        private final int height;
        private int x;
        private int y;
        private long z;
        private boolean open;

        private AppWindow(App app, int x, int y, int width, int height) {
            this.app = app;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }
}
