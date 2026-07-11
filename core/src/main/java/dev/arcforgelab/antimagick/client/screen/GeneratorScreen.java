package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.ConsoleCommandPayload;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PasswordPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Windows XP inspired controller desktop. Server packets remain authoritative. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private enum App { CONSOLE, STATS, MAP, SETTINGS }

    private static final int TASKBAR_HEIGHT = 22;
    private final EnumMap<App, AppWindow> windows = new EnumMap<>(App.class);
    private boolean startMenu;
    private boolean sideMap;
    private long zCounter;
    private EditBox consoleInput;
    private EditBox passwordBox;
    private PanelSnapshotPayload observedSnapshot;
    private final List<ConsoleLine> consoleHistory = new ArrayList<>();
    private int consoleScroll;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 348;
        imageHeight = 246;
        for (App app : App.values()) windows.put(app, new AppWindow(app));
        for (AppWindow window : windows.values()) maximize(window);
    }

    @Override
    protected void init() {
        super.init();
        rebuild();
    }

    private void rebuild() {
        observedSnapshot = PanelClientState.snapshot();
        consoleInput = null;
        passwordBox = null;
        clearWidgets();
        if (locked()) {
            buildLock();
            return;
        }
        for (AppWindow window : visibleWindows()) buildWindowWidgets(window);
    }

    private void buildWindowWidgets(AppWindow window) {
        if (startMenu || window != activeWindow()) return;
        int x = leftPos + window.x;
        int y = topPos + window.y;
        switch (window.app) {
            case CONSOLE -> {
                consoleInput = new ConsoleInput(x + 8, y + window.height - 24, window.width - 16, 16);
                consoleInput.setMaxLength(256);
                consoleInput.setFocused(true);
                addRenderableWidget(consoleInput);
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

    private void submitConsoleCommand() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (consoleInput == null) return;
        String command = consoleInput.getValue();
        consoleHistory.add(new ConsoleLine("> " + command, 0xFF18395F));
        consoleScroll = 0;
        consoleInput.setValue("");
        if (snapshot == null) {
            consoleHistory.add(new ConsoleLine("Контроллер ещё не ответил. Повторите запрос.", 0xFFB82E2E));
            return;
        }
        PacketDistributor.sendToServer(new ConsoleCommandPayload(snapshot.controller(), command));
    }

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
        rebuild();
    }

    private AppWindow activeWindow() {
        return visibleWindows().stream().max(Comparator.comparingLong(window -> window.z)).orElse(null);
    }

    private void maximize(AppWindow window) {
        window.x = 2;
        window.y = 2;
        window.width = imageWidth - 4;
        window.height = imageHeight - TASKBAR_HEIGHT - 4;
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

    private Component text(String key) { return Component.translatable("gui.antimagick.os." + key); }

    @Override
    protected void containerTick() {
        super.containerTick();
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        for (ConsoleResponsePayload response : PanelClientState.drainConsoleResponses()) {
            if (snapshot == null || !response.controller().equals(snapshot.controller())) continue;
            int color = response.success() ? 0xFF168A25 : 0xFFB82E2E;
            for (String line : response.lines()) consoleHistory.add(new ConsoleLine(line, color));
            consoleScroll = 0;
        }
        if (PanelClientState.snapshot() != observedSnapshot) {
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
            // The start menu is a modal overlay: clicks never reach the application below it.
            startMenu = false;
            rebuild();
            return true;
        }
        List<AppWindow> opened = visibleWindows();
        int taskWidth = taskWidth(opened.size());
        int taskX = leftPos + 62;
        for (AppWindow taskWindow : opened) {
            if (inside(mouseX, mouseY, taskX, topPos + imageHeight - 20, taskWidth, 16)) { focus(taskWindow); return true; }
            taskX += taskWidth + 2;
        }
        AppWindow window = activeWindow();
        if (window != null) {
            int x = leftPos + window.x;
            int y = topPos + window.y;
            if (inside(mouseX, mouseY, x, y, window.width, window.height)) {
                if (mouseX >= x + window.width - 16 && mouseY <= y + 16) {
                    close(window);
                    return true;
                }
                if (handleWindowClick(window, mouseX, mouseY)) return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleWindowClick(AppWindow window, double mouseX, double mouseY) {
        int x = leftPos + window.x;
        int y = topPos + window.y;
        switch (window.app) {
            case CONSOLE -> { }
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

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) { return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height; }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        AppWindow active = activeWindow();
        if (active != null && active.app == App.CONSOLE) {
            int x = leftPos + active.x + 8;
            int y = topPos + active.y + 26;
            int height = active.height - 56;
            if (inside(mouseX, mouseY, x, y, active.width - 16, height)) {
                int visible = Math.max(1, height / 10);
                int maximum = Math.max(0, consoleDisplayLines(active.width - 24).size() - visible);
                consoleScroll = Math.clamp(consoleScroll + (scrollY > 0 ? 2 : -2), 0, maximum);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2056A2);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - TASKBAR_HEIGHT - 2, 0xFF3F87C8);
        if (locked()) {
            renderLock(graphics);
            return;
        }
        AppWindow active = activeWindow();
        if (active != null) renderWindow(graphics, active);
        renderTaskbar(graphics);
    }

    private void renderTaskbar(GuiGraphics graphics) {
        int y = topPos + imageHeight - TASKBAR_HEIGHT;
        graphics.fill(leftPos, y, leftPos + imageWidth, topPos + imageHeight, 0xFF245EDC);
        graphics.fill(leftPos, y, leftPos + imageWidth, y + 2, 0xFF6CA5FF);
        renderControl(graphics, leftPos + 4, y + 3, 54, 16, text("start_menu"), startMenu);
        List<AppWindow> opened = visibleWindows();
        int taskWidth = taskWidth(opened.size());
        int x = leftPos + 62;
        AppWindow active = activeWindow();
        for (AppWindow window : opened) {
            renderControl(graphics, x, y + 3, taskWidth, 16, text("tab_" + window.app.name().toLowerCase()), window == active);
            x += taskWidth + 2;
        }
        String time = serverTime();
        graphics.drawString(font, time, leftPos + imageWidth - 5 - font.width(time), y + 7, 0xFFFFFFFF, false);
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
        graphics.fill(x, y, x + window.width, y + window.height, 0xFF0B346C);
        graphics.fill(x + 2, y + 2, x + window.width - 2, y + 18, 0xFF2866D9);
        graphics.fill(x + 2, y + 20, x + window.width - 2, y + window.height - 2, 0xFFEAF2FC);
        graphics.fill(x + window.width - 16, y + 3, x + window.width - 4, y + 15, 0xFFDA3D3D);
        graphics.drawCenteredString(font, Component.literal("x"), x + window.width - 10, y + 5, 0xFFFFFFFF);
        graphics.drawString(font, text(window.app.name().toLowerCase()), x + 7, y + 6, 0xFFFFFFFF, false);
        switch (window.app) {
            case CONSOLE -> renderConsole(graphics, x, y, window);
            case STATS -> renderStats(graphics, x, y);
            case MAP -> renderMap(graphics, x, y, window);
            case SETTINGS -> renderSettings(graphics, x, y);
        }
    }

    private void renderConsole(GuiGraphics graphics, int x, int y, AppWindow window) {
        int logX = x + 8;
        int logY = y + 26;
        int logWidth = window.width - 16;
        int logHeight = window.height - 56;
        graphics.fill(logX, logY, logX + logWidth, logY + logHeight, 0xFF102B4D);
        List<ConsoleLine> lines = consoleDisplayLines(logWidth - 8);
        int visible = Math.max(1, logHeight / 10);
        int start = Math.max(0, lines.size() - visible - consoleScroll);
        int end = Math.min(lines.size(), start + visible);
        int lineY = logY + 4;
        for (int index = start; index < end; index++) {
            ConsoleLine line = lines.get(index);
            graphics.drawString(font, line.text(), logX + 4, lineY, line.color(), false);
            lineY += 10;
        }
        graphics.drawString(font, Component.literal(">"), logX + 2, y + window.height - 20, 0xFF168A25, false);
    }

    private List<ConsoleLine> consoleDisplayLines(int maxWidth) {
        List<ConsoleLine> result = new ArrayList<>();
        for (ConsoleLine line : consoleHistory) result.addAll(wrapConsoleLine(line, maxWidth));
        return result;
    }

    private List<ConsoleLine> wrapConsoleLine(ConsoleLine line, int maxWidth) {
        List<ConsoleLine> result = new ArrayList<>();
        String remaining = line.text();
        while (font.width(remaining) > maxWidth) {
            int split = remaining.length();
            while (split > 1 && font.width(remaining.substring(0, split)) > maxWidth) split--;
            int space = remaining.lastIndexOf(' ', split - 1);
            if (space > 0) split = space;
            result.add(new ConsoleLine(remaining.substring(0, split), line.color()));
            remaining = remaining.substring(split).stripLeading();
        }
        result.add(new ConsoleLine(remaining, line.color()));
        return result;
    }

    private void renderStats(GuiGraphics graphics, int x, int y) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        int relayCount = snapshot == null ? 0 : snapshot.relays().size();
        int activeRelays = snapshot == null ? 0 : (int) snapshot.relays().stream().filter(RelayMapEntry::active).count();
        graphics.drawString(font, text("field_status"), x + 10, y + 28, 0xFF18395F, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.energy", menu.energy()), x + 10, y + 48, 0xFF18395F, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.radius", menu.radius()), x + 10, y + 64, 0xFF18395F, false);
        graphics.drawString(font, text(menu.formed() ? "containment_ready" : "containment_incomplete"), x + 10, y + 80, menu.formed() ? 0xFF168A25 : 0xFFB82E2E, false);
        graphics.drawString(font, Component.translatable("gui.antimagick.os.relays", activeRelays, relayCount), x + 10, y + 96, 0xFF18395F, false);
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

    private int taskWidth(int openCount) {
        if (openCount == 0) return 44;
        int available = imageWidth - 62 - 42 - (openCount - 1) * 2;
        return Math.max(34, Math.min(52, available / openCount));
    }

    private String serverTime() {
        if (minecraft == null || minecraft.level == null) return "--:--";
        long ticks = Math.floorMod(minecraft.level.getDayTime(), 24_000L);
        long minutes = (ticks * 1_440L / 24_000L + 360L) % 1_440L;
        return String.format(Locale.ROOT, "%02d:%02d", minutes / 60L, minutes % 60L);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) { }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY); }

    private static final class AppWindow {
        private final App app;
        private int width;
        private int height;
        private int x;
        private int y;
        private long z;
        private boolean open;

        private AppWindow(App app) {
            this.app = app;
        }
    }

    private record ConsoleLine(String text, int color) {}

    private final class ConsoleInput extends EditBox {
        private ConsoleInput(int x, int y, int width, int height) {
            super(font, x, y, width, height, Component.empty());
            setBordered(true);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
                submitConsoleCommand();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }
}
