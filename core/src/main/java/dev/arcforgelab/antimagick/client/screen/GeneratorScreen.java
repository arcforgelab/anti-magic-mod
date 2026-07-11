package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.ConsoleCommandPayload;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import dev.arcforgelab.antimagick.network.AccountPayload;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Windows XP inspired controller desktop. Server packets remain authoritative. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private enum App { CONSOLE, MAP }

    private static final int TASKBAR_HEIGHT = 22;
    private static final long BIOS_CHECK_MS = 750L;
    private static final long BIOS_DURATION_MS = BIOS_CHECK_MS * 5L;
    private static final long SPLASH_DURATION_MS = 1_900L;
    private static final ResourceLocation LUNAR_DESKTOP = ResourceLocation.fromNamespaceAndPath(AntiMagick.MOD_ID, "textures/gui/lunar_desktop.png");
    private final EnumMap<App, AppWindow> windows = new EnumMap<>(App.class);
    private boolean startMenu;
    private boolean sideMap;
    private long zCounter;
    private EditBox consoleInput;
    private EditBox loginBox;
    private EditBox passwordBox;
    private PanelSnapshotPayload observedSnapshot;
    private boolean observedBootReady;
    private boolean observedStructureReady;
    private boolean observedCanStart;
    private int observedLoadingPhase;
    private long bootStartedAt = Util.getMillis();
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
        observedBootReady = bootReady();
        observedStructureReady = menu.formed();
        observedCanStart = menu.canStart();
        observedLoadingPhase = loadingPhase();
        consoleInput = null;
        loginBox = null;
        passwordBox = null;
        clearWidgets();
        if (loadingPhase() < 2) return;
        if (requiresAccount()) {
            buildAccount();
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
        }
    }

    private void buildAccount() {
        loginBox = new EditBox(font, leftPos + 74, topPos + 108, 200, 18, text("login"));
        loginBox.setMaxLength(32);
        addRenderableWidget(loginBox);
        passwordBox = new EditBox(font, leftPos + 74, topPos + 134, 200, 18, text("password"));
        passwordBox.setMaxLength(64);
        passwordBox.setFormatter((value, ignored) -> FormattedCharSequence.forward("*".repeat(value.length()), Style.EMPTY));
        addRenderableWidget(passwordBox);
    }

    private void submitConsoleCommand() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (consoleInput == null) return;
        String command = consoleInput.getValue();
        consoleHistory.add(new ConsoleLine("> " + consoleDisplayCommand(command), 0xFF18395F));
        consoleScroll = 0;
        consoleInput.setValue("");
        if (snapshot == null) {
            consoleHistory.add(new ConsoleLine("Контроллер ещё не ответил. Повторите запрос.", 0xFFB82E2E));
            return;
        }
        PacketDistributor.sendToServer(new ConsoleCommandPayload(snapshot.controller(), command));
    }

    private String consoleDisplayCommand(String command) {
        String[] words = command.trim().split("\\s+");
        if (words.length == 3 && words[0].equalsIgnoreCase("/passwd")) return "/passwd ******** ********";
        return command;
    }

    private void sendAccount() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        if (snapshot != null && loginBox != null && passwordBox != null) {
            PacketDistributor.sendToServer(new AccountPayload(snapshot.controller(), snapshot.accountConfigured() ? (byte) 1 : (byte) 0, loginBox.getValue(), passwordBox.getValue()));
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

    private boolean requiresAccount() {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        return snapshot == null || !snapshot.authorized();
    }

    private boolean bootReady() { return menu.formed() && menu.canStart(); }
    private int loadingPhase() {
        if (!bootReady()) return 0;
        long elapsed = Util.getMillis() - bootStartedAt;
        if (elapsed < BIOS_DURATION_MS) return 0;
        return elapsed < BIOS_DURATION_MS + SPLASH_DURATION_MS ? 1 : 2;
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
        boolean bootComponentChanged = menu.formed() != observedStructureReady || menu.canStart() != observedCanStart;
        if (bootComponentChanged) bootStartedAt = Util.getMillis();
        if (PanelClientState.snapshot() != observedSnapshot || bootReady() != observedBootReady || bootComponentChanged || loadingPhase() != observedLoadingPhase) {
            rebuild();
            return;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (loadingPhase() < 2) return true;
        if (requiresAccount()) {
            if (inside(mouseX, mouseY, leftPos + 132, topPos + 164, 84, 20)) {
                sendAccount();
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
        if (loadingPhase() == 0) {
            renderBios(graphics);
            return;
        }
        if (loadingPhase() == 1) {
            renderSplash(graphics);
            return;
        }
        graphics.blit(LUNAR_DESKTOP, leftPos, topPos, 0, 0.0F, 0.0F, imageWidth, imageHeight, 1448, 1086);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0x22000000);
        if (requiresAccount()) {
            renderAccount(graphics);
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
            case MAP -> renderMap(graphics, x, y, window);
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

    private void renderBios(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF07110B);
        graphics.drawString(font, Component.literal("A.M. BIOS v1.0 - CONTROLLER BOOT"), leftPos + 12, topPos + 14, 0xFF7CFF9A, false);
        int stage = (int) Math.min(5, (Util.getMillis() - bootStartedAt) / BIOS_CHECK_MS);
        if (stage == 0) {
            graphics.drawString(font, Component.literal("[....] Initializing controller core"), leftPos + 12, topPos + 38, 0xFFB7FBC5, false);
            return;
        }
        graphics.drawString(font, Component.literal("[ OK ] Controller core"), leftPos + 12, topPos + 38, 0xFF7CFF9A, false);
        if (stage == 1) {
            graphics.drawString(font, Component.literal("[....] Scanning containment structure"), leftPos + 12, topPos + 52, 0xFFB7FBC5, false);
            return;
        }
        if (!menu.formed()) {
            graphics.drawString(font, Component.literal("[FAIL] Containment structure not detected"), leftPos + 12, topPos + 52, 0xFFFF6B6B, false);
            graphics.drawString(font, Component.literal("BOOT HALTED: assemble the 3x3x3 containment shell."), leftPos + 12, topPos + 76, 0xFFFF6B6B, false);
            return;
        }
        graphics.drawString(font, Component.literal("[ OK ] Containment structure"), leftPos + 12, topPos + 52, 0xFF7CFF9A, false);
        if (stage == 2) {
            graphics.drawString(font, Component.literal("[....] Testing FE power reserve"), leftPos + 12, topPos + 66, 0xFFB7FBC5, false);
            return;
        }
        if (!menu.canStart()) {
            graphics.drawString(font, Component.literal("[FAIL] FE power reserve insufficient"), leftPos + 12, topPos + 66, 0xFFFF6B6B, false);
            graphics.drawString(font, Component.literal("BOOT HALTED: supply FE or install the compressor."), leftPos + 12, topPos + 90, 0xFFFF6B6B, false);
            return;
        }
        graphics.drawString(font, Component.literal("[ OK ] Power subsystem"), leftPos + 12, topPos + 66, 0xFF7CFF9A, false);
        if (stage == 3) {
            graphics.drawString(font, Component.literal("[....] Mounting secure account storage"), leftPos + 12, topPos + 80, 0xFFB7FBC5, false);
            return;
        }
        graphics.drawString(font, Component.literal("[ OK ] Secure account storage"), leftPos + 12, topPos + 80, 0xFF7CFF9A, false);
        if (stage == 4) {
            graphics.drawString(font, Component.literal("[....] Starting A.M. OS"), leftPos + 12, topPos + 94, 0xFFB7FBC5, false);
            return;
        }
        graphics.drawString(font, Component.literal("BOOT COMPLETE"), leftPos + 12, topPos + 106, 0xFF7CFF9A, false);
    }

    private void renderSplash(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF05090F);
        graphics.drawCenteredString(font, Component.literal("A.M. OS"), leftPos + imageWidth / 2, topPos + 92, 0xFF8EE8FF);
        graphics.drawCenteredString(font, Component.literal("ANTI-MAGICK OPERATING SYSTEM"), leftPos + imageWidth / 2, topPos + 110, 0xFFBFD8F5);
        int progress = (int) Math.min(220, (Util.getMillis() - bootStartedAt - BIOS_DURATION_MS) * 220L / SPLASH_DURATION_MS);
        graphics.fill(leftPos + 64, topPos + 142, leftPos + 284, topPos + 148, 0xFF153A68);
        graphics.fill(leftPos + 66, topPos + 144, leftPos + 66 + progress, topPos + 146, 0xFF5BA7E5);
        graphics.drawCenteredString(font, Component.literal("Loading graphical shell"), leftPos + imageWidth / 2, topPos + 158, 0xFF87B7DE);
    }

    private void renderAccount(GuiGraphics graphics) {
        PanelSnapshotPayload snapshot = PanelClientState.snapshot();
        boolean configured = snapshot != null && snapshot.accountConfigured();
        graphics.fill(leftPos + 48, topPos + 70, leftPos + imageWidth - 48, topPos + 192, 0xFFEAF2FC);
        graphics.fill(leftPos + 50, topPos + 72, leftPos + imageWidth - 50, topPos + 90, 0xFF2866D9);
        graphics.drawString(font, Component.literal(configured ? "A.M. OS LOGIN" : "A.M. OS INITIAL ACCOUNT"), leftPos + 58, topPos + 78, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.literal("Login"), leftPos + 74, topPos + 98, 0xFF18395F, false);
        graphics.drawString(font, Component.literal("Password"), leftPos + 74, topPos + 124, 0xFF18395F, false);
        renderControl(graphics, leftPos + 132, topPos + 164, 84, 20, Component.literal(configured ? "LOGIN" : "CREATE"), false);
        if (snapshot != null && !snapshot.accountMessage().isEmpty()) {
            graphics.drawCenteredString(font, Component.literal(snapshot.accountMessage()), leftPos + imageWidth / 2, topPos + 188, snapshot.authorized() ? 0xFF168A25 : 0xFFB82E2E);
        }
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
