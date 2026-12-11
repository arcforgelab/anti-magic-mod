package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.AccountPayload;
import dev.arcforgelab.antimagick.network.AccountSettingsPayload;
import dev.arcforgelab.antimagick.network.ConsoleCommandPayload;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.network.RenameRelayPayload;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Local pixel desktop: ordinary Minecraft text, drawn once without shadows or scaling. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private enum App {
        MONITOR(4), CONTROLS(5), CONSOLE(0), MAP(1), ACCOUNT(2), THEMES(3);
        final int icon; App(int icon) { this.icon = icon; }
    }
    private static final Set<String> BOOTED = new HashSet<>();
    private static final int TASKBAR_HEIGHT = 23;
    private static final long BIOS_CHECK_MS = 650L, BIOS_DURATION_MS = BIOS_CHECK_MS * 5L, SPLASH_DURATION_MS = 1_200L;
    private final EnumMap<App, AppWindow> windows = new EnumMap<>(App.class);
    private final DesktopPreferences preferences = new DesktopPreferences();
    private final NetworkMapApplication map = new NetworkMapApplication();
    private final SystemApplications system = new SystemApplications();
    private final ConsoleAssistance assistance = new ConsoleAssistance();
    private final List<ConsoleLine> consoleHistory = new ArrayList<>();
    private boolean startMenu, resetConfirmation, desktopVisible, accessibilityTab;
    private int physicalWidth, physicalHeight, displayScale = 1;
    private long clientTicks, toastUntil, lastTitleClick;
    private String toast = "", lastConsoleResult = "", lastAccountMessage = "";
    private AppWindow movingWindow, lastTitleWindow;
    private boolean resizingWindow;
    private double dragOffsetX, dragOffsetY;
    private long zCounter, bootStartedAt = Util.getMillis();
    private EditBox consoleInput, loginBox, passwordBox, currentPasswordBox, newLoginBox, newPasswordBox;
    private String consoleDraft = "", loginDraft = "", passwordDraft = "", currentPasswordDraft = "", newLoginDraft, newPasswordDraft = "", localMessage = "";
    private PanelSnapshotPayload observedSnapshot;
    private boolean observedStructureReady, observedCanStart;
    private int observedLoadingPhase = -1, consoleScroll, pointerX, pointerY;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = 348; imageHeight = 246;
        for (App app : App.values()) windows.put(app, new AppWindow(app));
    }
    @Override protected void init() {
        physicalWidth = width; physicalHeight = height;
        displayScale = Math.max(1, Math.min(preferences.interfaceScale(), Math.min(width / 300, height / 210)));
        width /= displayScale; height /= displayScale;
        imageWidth = Math.max(280, Math.min(760, width - 12)); imageHeight = Math.max(210, Math.min(480, height - 12));
        super.init();
        for (AppWindow w : windows.values()) {
            if (!w.initialized) {
                w.width = Math.min(imageWidth - 4, w.app == App.MAP ? 640 : w.app == App.CONTROLS ? 480 : 460);
                w.height = Math.min(imageHeight - TASKBAR_HEIGHT - 4, 330);
                w.x = 6 + w.app.ordinal() * 9; w.y = 5 + w.app.ordinal() * 7; w.initialized = true;
            }
            fit(w); w.widgetLayer.clear();
        }
        rebuild();
    }
    private void fit(AppWindow w) {
        int availableHeight = imageHeight - TASKBAR_HEIGHT - 4;
        if (w.maximized) { w.x = 2; w.y = 2; w.width = imageWidth - 4; w.height = availableHeight; return; }
        w.width = Math.clamp(w.width, Math.min(280, imageWidth - 4), imageWidth - 4);
        w.height = Math.clamp(w.height, Math.min(180, availableHeight), availableHeight);
        w.x = Math.clamp(w.x, 2, imageWidth - w.width - 2);
        w.y = Math.clamp(w.y, 2, imageHeight - TASKBAR_HEIGHT - w.height - 2);
    }
    private void applyScale(int scale) {
        rememberInputs(); preferences.interfaceScale(scale);
        width = physicalWidth; height = physicalHeight; init();
        if (displayScale != scale) notifyLocal(label("Larger text needs more screen space or a lower Minecraft GUI scale.", "Для крупного текста увеличьте окно или уменьшите масштаб GUI Minecraft."));
    }
    private void rememberInputs() {
        if (consoleInput != null) consoleDraft = consoleInput.getValue();
        if (loginBox != null) loginDraft = loginBox.getValue();
        if (passwordBox != null) passwordDraft = passwordBox.getValue();
        if (currentPasswordBox != null) currentPasswordDraft = currentPasswordBox.getValue();
        if (newLoginBox != null) newLoginDraft = newLoginBox.getValue();
        if (newPasswordBox != null) newPasswordDraft = newPasswordBox.getValue();
    }
    private void rebuild() {
        rememberInputs(); observedSnapshot = snapshot();
        observedStructureReady = menu.formed(); observedCanStart = menu.canStart(); observedLoadingPhase = loadingPhase();
        consoleInput = loginBox = passwordBox = currentPasswordBox = newLoginBox = newPasswordBox = null;
        clearFocus(); clearWidgets();
        if (loadingPhase() < 2) return;
        if (resetConfirmation) {
            Rect r = confirmationRect();
            action(new Rect(r.x + 12, r.y + r.height - 29, 106, 18), label("Reset", "Сбросить"), this::confirmReset);
            DesktopButton cancel = action(new Rect(r.x + r.width - 118, r.y + r.height - 29, 106, 18), label("Cancel", "Отмена"), () -> { resetConfirmation = false; rebuild(); });
            setInitialFocus(cancel); return;
        }
        if (requiresAccount()) {
            Rect r = loginRect();
            loginBox = input(r.x + 80, r.y + 35, r.width - 94, 32, loginDraft, false, label("Login", "Логин"));
            passwordBox = input(r.x + 80, r.y + 62, r.width - 94, 64, passwordDraft, true, label("Password", "Пароль"));
            Rect r2 = loginRect();
            action(new Rect(r2.x + 80, r2.y + 89, r2.width - 94, 18), snapshot() != null && snapshot().accountConfigured() ? label("Sign in", "Войти") : label("Create account", "Создать запись"), this::sendLogin);
            if (snapshot() != null && snapshot().owner() && snapshot().accountConfigured()) action(new Rect(r2.x + 14, r2.y + 115, r2.width - 28, 17), label("Forgot credentials? Reset...", "Забыли данные? Сбросить..."), this::requestReset);
            setInitialFocus(loginBox); return;
        }
        addTaskbarWidgets();
        if (startMenu) {
            for (App app : App.values()) overlay(startEntry(app), appLabel(app), () -> open(app));
            return;
        }
        AppWindow w = activeWindow();
        if (w == null) {
            for (App app : App.values()) overlay(desktopRect(app), appLabel(app) + ". " + appPurpose(app), () -> open(app));
            return;
        }
        addWindowWidgets(w);
        int x = leftPos + w.x, y = topPos + w.y;
        int appWidgetStart = renderables.size();
        switch (w.app) {
            case CONSOLE -> {
                consoleInput = new ConsoleInput(x + 9, y + w.height - 24, w.width - 18, 17);
                action(new Rect(x + 9, y + 25, 91, 18), label("Clear", "Очистить"), this::clearConsole);
                action(new Rect(x + 105, y + 25, 108, 18), label("Copy result", "Копировать"), this::copyResult);
                consoleInput.setMaxLength(256); consoleInput.setValue(consoleDraft);
                addRenderableWidget(consoleInput); setInitialFocus(consoleInput);
            }
            case ACCOUNT -> {
                if (snapshot() == null || !snapshot().owner()) break;
                currentPasswordBox = input(x + 112, y + 28, w.width - 124, 64, currentPasswordDraft, true, label("Current password", "Текущий пароль"));
                newLoginBox = input(x + 112, y + 55, w.width - 124, 32, newLoginDraft == null ? snapshot().accountLogin() : newLoginDraft, false, label("New login", "Новый логин"));
                newPasswordBox = input(x + 112, y + 82, w.width - 124, 64, newPasswordDraft, true, label("New password", "Новый пароль"));
                action(new Rect(x + 10, y + 110, 110, 18), label("Save", "Сохранить"), this::changeCredentials);
                action(new Rect(x + w.width - 150, y + 110, 138, 18), label("Reset account...", "Сбросить запись..."), this::requestReset);
            }
            case MAP -> map.rebuild(font, x + 5, y + 24, w.width - 10, w.height - 29, snapshot(), palette(), russian(), widget -> addRenderableWidget(widget), rename -> {
                if (snapshot() != null) PacketDistributor.sendToServer(new RenameRelayPayload(snapshot().controller(), rename.relay(), rename.name()));
            });
            case CONTROLS -> system.rebuildControls(font, x + 5, y + 24, w.width - 10, w.height - 29, menu, snapshot(), palette(), russian(), widget -> addRenderableWidget(widget), this::sendPanelCommand, this::rebuild);
            case THEMES -> rebuildThemes(w);
            case MONITOR -> { }
        }
        w.widgetLayer.clear(); w.widgetLayer.addAll(renderables.subList(appWidgetStart, renderables.size()));
    }
    private EditBox input(int x, int y, int width, int maximum, String value, boolean secret, String description) {
        EditBox box = new EditBox(font, x, y, width, 18, Component.literal(description));
        box.setMaxLength(maximum); box.setTextShadow(false); box.setTextColor(0xFFE8F2FA);
        if (secret) box.setFormatter((text, ignored) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
        box.setValue(value); addRenderableWidget(box); return box;
    }
    private void submitConsoleCommand() {
        if (consoleInput == null || consoleInput.getValue().isBlank()) return;
        String command = consoleInput.getValue().trim();
        consoleInput.setValue(""); consoleDraft = ""; consoleScroll = 0;
        assistance.remember(command); assistance.resetRecall();
        if (command.equalsIgnoreCase("/clear")) { clearConsole(); return; }
        if (command.equalsIgnoreCase("/copy")) { copyResult(); return; }
        sendPanelCommand(command);
    }
    private void sendPanelCommand(String command) {
        consoleHistory.add(new ConsoleLine("> " + ConsoleAssistance.display(command), 0));
        if (snapshot() == null) { notifyLocal(label("Controller is not ready.", "Контроллер ещё не ответил.")); return; }
        PacketDistributor.sendToServer(new ConsoleCommandPayload(snapshot().controller(), command));
    }
    private void clearConsole() { consoleHistory.clear(); consoleScroll = 0; lastConsoleResult = ""; }
    private void copyResult() {
        if (!lastConsoleResult.isEmpty()) { minecraft.keyboardHandler.setClipboard(lastConsoleResult); notifyLocal(label("Result copied.", "Результат скопирован.")); }
        else notifyLocal(label("No result to copy yet.", "Пока нет результата для копирования."));
    }
    private void notifyLocal(String message) { toast = message; toastUntil = Util.getMillis() + 4_000; }
    private void sendLogin() {
        if (snapshot() == null || loginBox == null || passwordBox == null) return;
        PacketDistributor.sendToServer(new AccountPayload(snapshot().controller(), snapshot().accountConfigured() ? (byte) 1 : (byte) 0, loginBox.getValue(), passwordBox.getValue()));
        passwordBox.setValue(""); passwordDraft = ""; localMessage = "";
    }
    private void changeCredentials() {
        if (snapshot() == null || !snapshot().owner() || currentPasswordBox == null || newLoginBox == null || newPasswordBox == null) return;
        String login = newLoginBox.getValue(), password = newPasswordBox.getValue();
        if (login.isBlank() || password.length() < 4 || currentPasswordBox.getValue().isEmpty()) {
            localMessage = label("Enter the current password, a login and a new password (4+ characters).", "Укажите текущий пароль, логин и новый пароль от 4 символов."); return;
        }
        PacketDistributor.sendToServer(new AccountSettingsPayload(snapshot().controller(), (byte) 0, currentPasswordBox.getValue(), login, password));
        currentPasswordBox.setValue(""); newPasswordBox.setValue(""); currentPasswordDraft = newPasswordDraft = ""; localMessage = "";
    }
    private void requestReset() { if (snapshot() != null && snapshot().owner()) { resetConfirmation = true; localMessage = ""; rebuild(); } }
    private void confirmReset() {
        if (snapshot() != null && snapshot().owner()) PacketDistributor.sendToServer(new AccountSettingsPayload(snapshot().controller(), (byte) 1, "", "", ""));
        resetConfirmation = false;
        for (EditBox box : new EditBox[] {loginBox, passwordBox, currentPasswordBox, newLoginBox, newPasswordBox}) if (box != null) box.setValue("");
        passwordDraft = currentPasswordDraft = newPasswordDraft = ""; newLoginDraft = null; loginDraft = ""; rebuild();
    }
    private void open(App app) {
        windows.get(app).open = true; windows.get(app).minimized = false; windows.get(app).z = ++zCounter; startMenu = false; resetConfirmation = false; desktopVisible = false;
        localMessage = ""; map.release(); rebuild();
    }
    private void close(AppWindow w) { w.open = false; resetConfirmation = false; map.release(); rebuild(); }
    private AppWindow activeWindow() { return desktopVisible ? null : windows.values().stream().filter(w -> w.open && !w.minimized).max(Comparator.comparingLong(w -> w.z)).orElse(null); }
    private List<AppWindow> visibleWindows() { return windows.values().stream().filter(w -> w.open).sorted(Comparator.comparingLong(w -> w.z)).toList(); }
    private PanelSnapshotPayload snapshot() { return PanelClientState.snapshot(); }
    private boolean requiresAccount() { return snapshot() == null || !snapshot().authorized(); }
    private boolean bootReady() { return snapshot() != null && snapshot().authorized() || menu.formed() && menu.canStart(); }
    private String bootKey() {
        String server = minecraft.getCurrentServer() == null ? "local" : minecraft.getCurrentServer().ip;
        return server + ":" + (minecraft.level == null ? "preview" : minecraft.level.dimension().location()) + ":" + (snapshot() == null ? "unknown" : snapshot().controller());
    }
    private int loadingPhase() {
        if (!bootReady()) return 0;
        if (preferences.reducedMotion() || preferences.skipRepeatBoot() && BOOTED.contains(bootKey())) return 2;
        long elapsed = Util.getMillis() - bootStartedAt;
        if (elapsed < BIOS_DURATION_MS) return 0;
        return elapsed < BIOS_DURATION_MS + SPLASH_DURATION_MS ? 1 : 2;
    }
    private boolean russian() { return minecraft != null && minecraft.options.languageCode.startsWith("ru"); }
    private String label(String english, String russian) { return russian() ? russian : english; }
    private DesktopArt.Palette palette() { return preferences.palette(); }
    @Override protected void containerTick() {
        super.containerTick();
        system.tick(menu, snapshot(), ++clientTicks);
        if (loadingPhase() == 2) BOOTED.add(bootKey());
        for (ConsoleResponsePayload response : PanelClientState.drainConsoleResponses()) {
            if (snapshot() == null || !response.controller().equals(snapshot().controller())) continue;
            for (String line : response.lines()) consoleHistory.add(new ConsoleLine(line, response.success() ? 1 : -1)); consoleScroll = 0;
            lastConsoleResult = String.join("\n", response.lines());
            if (activeWindow() == null || activeWindow().app != App.CONSOLE) notifyLocal(lastConsoleResult);
        }
        if (consoleHistory.size() > 1200) consoleHistory.subList(0, consoleHistory.size() - 1000).clear();
        boolean bootChanged = menu.formed() != observedStructureReady || menu.canStart() != observedCanStart;
        if (bootChanged && loadingPhase() < 2) bootStartedAt = Util.getMillis();
        PanelSnapshotPayload current = snapshot();
        boolean accessChanged = current == null != (observedSnapshot == null)
                || current != null && observedSnapshot != null && (current.authorized() != observedSnapshot.authorized()
                    || current.owner() != observedSnapshot.owner() || current.accountConfigured() != observedSnapshot.accountConfigured()
                    || !current.accountLogin().equals(observedSnapshot.accountLogin()));
        if (accessChanged) {
            for (EditBox box : new EditBox[] {passwordBox, currentPasswordBox, newPasswordBox}) if (box != null) box.setValue("");
            passwordDraft = currentPasswordDraft = newPasswordDraft = "";
            newLoginBox = null; newLoginDraft = null;
        }
        if (accessChanged || loadingPhase() != observedLoadingPhase) { localMessage = ""; rebuild(); }
        else { observedSnapshot = current; observedStructureReady = menu.formed(); observedCanStart = menu.canStart(); }
        if (current != null && !current.accountMessage().isEmpty() && !current.accountMessage().equals(lastAccountMessage)) {
            localMessage = current.accountMessage(); notifyLocal(localMessage);
        }
        lastAccountMessage = current == null ? "" : current.accountMessage();
        map.updateSnapshot(current);
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        mx /= displayScale; my /= displayScale;
        if (loadingPhase() < 2) return true;
        if (button != 0 || resetConfirmation || requiresAccount()) return super.mouseClicked(mx, my, button);
        if (startMenu) {
            if (super.mouseClicked(mx, my, button)) return true;
            startMenu = false; rebuild();
        }
        int taskY = topPos + imageHeight - TASKBAR_HEIGHT;
        if (my >= taskY) return super.mouseClicked(mx, my, button);
        if (!desktopVisible) {
            List<AppWindow> stack = visibleWindows().stream().filter(w -> !w.minimized).toList();
            for (int i = stack.size() - 1; i >= 0; i--) {
                AppWindow w = stack.get(i); int x = leftPos + w.x, y = topPos + w.y;
                if (!new Rect(x, y, w.width, w.height).contains(mx, my)) continue;
                if (w != activeWindow()) { w.z = ++zCounter; rebuild(); }
                if (new Rect(x + 2, y + 2, w.width - 62, 20).contains(mx, my)) {
                    long now = Util.getMillis();
                    if (lastTitleWindow == w && now - lastTitleClick < 300) { maximize(w); lastTitleClick = 0; return true; }
                    lastTitleClick = now; lastTitleWindow = w;
                    if (!w.maximized) { movingWindow = w; resizingWindow = false; dragOffsetX = mx - x; dragOffsetY = my - y; }
                    return true;
                }
                if (!w.maximized && new Rect(x + w.width - 11, y + w.height - 11, 10, 10).contains(mx, my)) {
                    movingWindow = w; resizingWindow = true; return true;
                }
                if (w.app == App.MAP && map.mouseClicked(mx, my, button)) return true;
                return super.mouseClicked(mx, my, button);
            }
        }
        for (App app : App.values()) if (desktopRect(app).contains(mx, my)) { open(app); return true; }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        mx /= displayScale; my /= displayScale; dx /= displayScale; dy /= displayScale;
        if (button == 0 && movingWindow != null) {
            if (resizingWindow) {
                int maximumWidth = imageWidth - movingWindow.x - 2, maximumHeight = imageHeight - TASKBAR_HEIGHT - movingWindow.y - 2;
                movingWindow.width = Math.clamp((int) Math.round(mx - leftPos - movingWindow.x), Math.min(280, maximumWidth), maximumWidth);
                movingWindow.height = Math.clamp((int) Math.round(my - topPos - movingWindow.y), Math.min(180, maximumHeight), maximumHeight);
            }
            else { movingWindow.x = (int) Math.round(mx - leftPos - dragOffsetX); movingWindow.y = (int) Math.round(my - topPos - dragOffsetY); }
            fit(movingWindow); rebuild(); return true;
        }
        AppWindow active = activeWindow();
        if (!startMenu && !resetConfirmation && !requiresAccount() && active != null && active.app == App.MAP && map.mouseDragged(mx, my, button, dx, dy)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) { movingWindow = null; map.mouseReleased(); return super.mouseReleased(x / displayScale, y / displayScale, button); }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        mx /= displayScale; my /= displayScale;
        if (loadingPhase() < 2 || requiresAccount() || startMenu || resetConfirmation) return true;
        AppWindow w = activeWindow();
        if (w != null && w.app == App.MAP && map.mouseScrolled(mx, my, sy)) return true;
        if (w != null && w.app == App.CONSOLE && consoleRect(w).contains(mx, my)) {
            Rect r = consoleRect(w); int maximum = Math.max(0, consoleDisplayLines(r.width - 10).size() - Math.max(1, (r.height - 8) / 11));
            consoleScroll = Math.clamp(consoleScroll + (sy > 0 ? 3 : -3), 0, maximum); return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (resetConfirmation) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { resetConfirmation = false; rebuild(); return true; }
            return super.keyPressed(key, scan, modifiers);
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && loadingPhase() == 2 && requiresAccount()) { sendLogin(); return true; }
        if (loadingPhase() == 2 && !requiresAccount()) {
            if (key == GLFW.GLFW_KEY_TAB && (modifiers & GLFW.GLFW_MOD_ALT) != 0) { cycleWindow((modifiers & GLFW.GLFW_MOD_SHIFT) != 0); return true; }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                if (startMenu) { startMenu = false; rebuild(); return true; }
                if (activeWindow() != null) { minimize(activeWindow()); return true; }
            }
            if (activeWindow() != null && activeWindow().app == App.MAP && map.keyPressed(key, scan, modifiers)) return true;
        }
        if (getFocused() instanceof EditBox box && box.canConsumeInput()
                && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            return box.keyPressed(key, scan, modifiers) || box.canConsumeInput();
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override protected void renderBg(GuiGraphics g, float tick, int mx, int my) {
        pointerX = mx; pointerY = my;
        if (loadingPhase() == 0) { renderBios(g); return; }
        if (loadingPhase() == 1) { renderSplash(g); return; }
        DesktopArt.wallpaper(g, leftPos, topPos, imageWidth, imageHeight, preferences.wallpaper());
        if (requiresAccount()) renderLogin(g);
        else {
            renderDesktop(g);
            if (!desktopVisible) for (AppWindow w : visibleWindows()) if (!w.minimized) renderWindow(g, w);
            renderTaskbar(g);
        }
        if (resetConfirmation) renderConfirmation(g);
        if (!toast.isEmpty() && Util.getMillis() < toastUntil && !resetConfirmation) {
            String message = trim(toast.replace('\n', ' '), imageWidth - 28);
            int tx = leftPos + 10, ty = topPos + imageHeight - TASKBAR_HEIGHT - 19;
            g.fill(tx - 3, ty - 3, tx + font.width(message) + 4, ty + 12, 0xF00C1726); g.drawString(font, message, tx, ty, 0xFFFFFFFF, false);
        }
    }
    private void renderDesktop(GuiGraphics g) {
        for (App app : App.values()) {
            Rect r = desktopRect(app); if (r.contains(pointerX, pointerY)) g.fill(r.x, r.y, r.x + r.width, r.y + r.height, 0x705985A6);
            DesktopArt.icon(g, r.x + (r.width - 32) / 2, r.y + 3, 2, app.icon);
            String title = appLabel(app); int tx = r.x + (r.width - font.width(title)) / 2;
            g.fill(tx - 3, r.y + 39, tx + font.width(title) + 3, r.y + 51, 0xD010263A); g.drawString(font, title, tx, r.y + 41, 0xFFF4F8FF, false);
        }
        g.fill(leftPos + imageWidth - 62, topPos + 7, leftPos + imageWidth - 5, topPos + 21, 0xD010263A);
        g.drawString(font, "A.M. OS", leftPos + imageWidth - 58, topPos + 10, 0xFFE1F1FC, false);
    }
    private void renderTaskbar(GuiGraphics g) {
        int y = topPos + imageHeight - TASKBAR_HEIGHT; g.fill(leftPos, y, leftPos + imageWidth, topPos + imageHeight, palette().title);
        control(g, new Rect(leftPos + 4, y + 3, 66, 17), label("Start", "Пуск"), startMenu);
        List<AppWindow> opened = visibleWindows();
        for (int i = 0; i < opened.size(); i++) { Rect r = taskRect(i, opened.size()); AppWindow w = opened.get(i); control(g, r, "", w == activeWindow()); DesktopArt.icon(g, r.x + (r.width - 16) / 2, r.y + 1, 1, w.app.icon); }
        String time = serverTime(); g.drawString(font, time, leftPos + imageWidth - 5 - font.width(time), y + 7, 0xFFFFFFFF, false);
        if (startMenu) {
            Rect first = startEntry(App.values()[0]); g.fill(first.x - 3, first.y - 19, first.x + first.width + 3, y, palette().frame);
            g.drawString(font, "A.M. OS", first.x + 6, first.y - 14, 0xFFFFFFFF, false);
            for (App app : App.values()) { Rect r = startEntry(app); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, r.contains(pointerX, pointerY) ? palette().selection : palette().panel); DesktopArt.icon(g, r.x + 4, r.y + 3, 1, app.icon); g.drawString(font, appLabel(app), r.x + 27, r.y + 7, palette().text, false); }
        }
    }
    private void renderWindow(GuiGraphics g, AppWindow w) {
        int x = leftPos + w.x, y = topPos + w.y;
        g.fill(x, y, x + w.width, y + w.height, palette().frame); g.fill(x + 2, y + 2, x + w.width - 2, y + 21, palette().title);
        g.fill(x + 2, y + 22, x + w.width - 2, y + w.height - 2, palette().panel);
        DesktopArt.icon(g, x + 4, y + 3, 1, w.app.icon); g.drawString(font, appLabel(w.app), x + 25, y + 7, 0xFFFFFFFF, false);
        control(g, new Rect(x + w.width - 57, y + 3, 16, 16), "_", false);
        control(g, new Rect(x + w.width - 39, y + 3, 16, 16), w.maximized ? "=" : "+", false);
        control(g, new Rect(x + w.width - 21, y + 3, 16, 16), "x", false);
        if (!w.maximized) { g.fill(x + w.width - 9, y + w.height - 3, x + w.width - 3, y + w.height - 2, palette().muted); g.fill(x + w.width - 3, y + w.height - 9, x + w.width - 2, y + w.height - 2, palette().muted); }
        g.enableScissor(x + 2, y + 22, x + w.width - 2, y + w.height - 2);
        try { switch (w.app) { case CONSOLE -> renderConsole(g, w); case MAP -> renderMap(g, w); case ACCOUNT -> renderAccountSettings(g, w); case THEMES -> renderThemes(g, w);
            case MONITOR -> system.renderMonitor(g, font, x + 5, y + 24, w.width - 10, w.height - 29, menu, snapshot(), palette(), russian());
            case CONTROLS -> system.renderControls(g, font, x + 5, y + 24, w.width - 10, w.height - 29, menu, snapshot(), palette(), russian()); }
            if (w != activeWindow()) for (Renderable widget : w.widgetLayer) widget.render(g, Integer.MIN_VALUE, Integer.MIN_VALUE, 0);
        } finally { g.disableScissor(); }
    }
    private void renderConsole(GuiGraphics g, AppWindow w) {
        Rect r = consoleRect(w); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, palette().console);
        List<ConsoleLine> lines = consoleDisplayLines(r.width - 10); int visible = Math.max(1, (r.height - 8) / 11);
        int start = Math.max(0, lines.size() - visible - consoleScroll), end = Math.min(lines.size(), start + visible);
        g.enableScissor(r.x + 3, r.y + 3, r.x + r.width - 3, r.y + r.height - 3);
        try {
            if (lines.isEmpty()) g.drawString(font, label("Enter /help for the available commands.", "Введите /help для списка команд."), r.x + 5, r.y + 5, palette().consoleText, false);
            for (int i = start; i < end; i++) { ConsoleLine line = lines.get(i); int color = line.status < 0 ? 0xFFFFA39D : line.status > 0 ? 0xFFA4E6BC : palette().consoleText; g.drawString(font, line.text, r.x + 5, r.y + 4 + (i - start) * 11, color, false); }
        } finally { g.disableScissor(); }
    }
    private List<ConsoleLine> consoleDisplayLines(int width) {
        List<ConsoleLine> result = new ArrayList<>();
        for (ConsoleLine line : consoleHistory) for (FormattedCharSequence text : font.split(Component.literal(line.text), Math.max(20, width))) {
            StringBuilder plain = new StringBuilder(); text.accept((i, style, point) -> { plain.appendCodePoint(point); return true; }); result.add(new ConsoleLine(plain.toString(), line.status));
        }
        return result;
    }
    private void renderMap(GuiGraphics g, AppWindow w) {
        if (snapshot() != null) map.render(g, font, menu, snapshot(), pointerX, pointerY);
    }
    private void renderAccountSettings(GuiGraphics g, AppWindow w) {
        int x = leftPos + w.x, y = topPos + w.y; if (snapshot() == null) return;
        if (!snapshot().owner()) {
            drawWrapped(g, label("Account settings are available to the controller owner.", "Настройки учётной записи доступны владельцу контроллера."), x + 12, y + 34, w.width - 24, palette().text, 4);
            g.drawString(font, label("Signed in: ", "Вход: ") + snapshot().accountLogin(), x + 12, y + 91, palette().muted, false); return;
        }
        g.drawString(font, label("Current password", "Текущий пароль"), x + 10, y + 33, palette().text, false);
        g.drawString(font, label("New login", "Новый логин"), x + 10, y + 60, palette().text, false);
        g.drawString(font, label("New password", "Новый пароль"), x + 10, y + 87, palette().text, false);
        String message = !localMessage.isEmpty() ? localMessage : snapshot().accountMessage();
        if (!message.isEmpty()) drawWrapped(g, message, x + 10, y + 134, w.width - 22, palette().text, 3);
    }
    private void renderThemes(GuiGraphics g, AppWindow w) {
        int x = leftPos + w.x, y = topPos + w.y;
        if (accessibilityTab) {
            drawWrapped(g, label("Local preferences. Larger text scales the entire desktop when it fits.", "Локальные настройки. Крупный текст увеличивает весь рабочий стол, если хватает места."), x + 10, y + 49, w.width - 20, palette().muted, 2);
            return;
        }
        g.drawString(font, trim(label("Wallpaper (local)", "Обои (локально)"), w.width - 20), x + 10, y + 51, palette().muted, false);
        for (DesktopArt.Wallpaper wallpaper : DesktopArt.Wallpaper.values()) {
            Rect r = themeRect(w, wallpaper.ordinal()); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, preferences.wallpaper() == wallpaper ? palette().title : palette().frame);
            DesktopArt.wallpaper(g, r.x + 3, r.y + 3, r.width - 6, r.height - 18, wallpaper); centered(g, wallpaperLabel(wallpaper), r.x + r.width / 2, r.y + r.height - 12, 0xFFFFFFFF);
        }
        for (DesktopArt.Palette palette : DesktopArt.Palette.values()) {
            Rect r = paletteRect(w, palette.ordinal()); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, preferences.palette() == palette ? 0xFF59B5EE : palette.frame); g.fill(r.x + 2, r.y + 2, r.x + r.width - 2, r.y + r.height - 2, palette.panel); centered(g, paletteLabel(palette), r.x + r.width / 2, r.y + 6, palette.text);
        }
        if (!localMessage.isEmpty()) g.drawString(font, trim(localMessage, w.width - 20), x + 10, y + w.height - 13, palette().text, false);
    }
    private void renderLogin(GuiGraphics g) {
        Rect r = loginRect(); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, palette().frame); g.fill(r.x + 2, r.y + 2, r.x + r.width - 2, r.y + r.height - 2, palette().panel); g.fill(r.x + 2, r.y + 2, r.x + r.width - 2, r.y + 23, palette().title);
        boolean configured = snapshot() != null && snapshot().accountConfigured();
        g.drawString(font, configured ? label("A.M. OS - sign in", "A.M. OS — вход") : label("A.M. OS - first account", "A.M. OS — первая запись"), r.x + 10, r.y + 8, 0xFFFFFFFF, false);
        g.drawString(font, label("Login", "Логин"), r.x + 13, r.y + 40, palette().text, false); g.drawString(font, label("Password", "Пароль"), r.x + 13, r.y + 67, palette().text, false);
        if (!localMessage.isEmpty()) drawWrapped(g, localMessage, r.x + 12, r.y + 139, r.width - 24, palette().text, 2);
    }
    private void renderConfirmation(GuiGraphics g) {
        Rect r = confirmationRect(); g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xA0000000); g.fill(r.x, r.y, r.x + r.width, r.y + r.height, palette().frame); g.fill(r.x + 2, r.y + 2, r.x + r.width - 2, r.y + r.height - 2, palette().panel);
        drawWrapped(g, label("Reset this controller's account? The network will stop and all signed-in sessions will end. Create a new account afterwards.", "Сбросить учётную запись контроллера? Сеть остановится, все сеансы завершатся. После сброса создайте новую запись."), r.x + 12, r.y + 13, r.width - 24, palette().text, 6);
    }
    private void renderBios(GuiGraphics g) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF091510); g.drawString(font, "A.M. BIOS / CONTROLLER", leftPos + 12, topPos + 14, 0xFFB7F5C1, false);
        int stage = (int) Math.min(5, (Util.getMillis() - bootStartedAt) / BIOS_CHECK_MS);
        String[] checks = {label("Controller core", "Ядро контроллера"), label("Containment structure", "Удерживающая конструкция"), label("Power subsystem", "Система питания"), label("Account storage", "Хранилище учётной записи"), "A.M. OS"};
        for (int i = 0; i < checks.length; i++) {
            if (stage < i) break; boolean failed = i == 1 && !menu.formed() || i == 2 && !menu.canStart();
            String mark = failed ? "[FAIL] " : stage == i ? "[...] " : "[ OK ] "; g.drawString(font, mark + checks[i], leftPos + 12, topPos + 38 + i * 16, failed ? 0xFFFFAAA0 : 0xFFB7F5C1, false);
            if (failed) { drawWrapped(g, i == 1 ? label("Assemble the 3x3x3 shell.", "Соберите удерживающую оболочку 3×3×3.") : label("Supply FE to the controller.", "Подайте FE на контроллер."), leftPos + 12, topPos + 62 + i * 16, imageWidth - 24, 0xFFFFAAA0, 3); break; }
        }
    }
    private void renderSplash(GuiGraphics g) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, palette().console); centered(g, "A.M. OS", leftPos + imageWidth / 2, topPos + imageHeight / 2 - 22, palette().consoleText); centered(g, label("Loading desktop", "Загрузка рабочего стола"), leftPos + imageWidth / 2, topPos + imageHeight / 2, palette().consoleText);
        int bw = Math.min(220, imageWidth - 60), x = leftPos + (imageWidth - bw) / 2, y = topPos + imageHeight / 2 + 22;
        int progress = (int) Math.clamp((Util.getMillis() - bootStartedAt - BIOS_DURATION_MS) * bw / SPLASH_DURATION_MS, 0L, bw); g.fill(x, y, x + bw, y + 6, palette().frame); g.fill(x, y, x + progress, y + 6, palette().title);
    }
    private void control(GuiGraphics g, Rect r, String text, boolean selected) {
        g.fill(r.x, r.y, r.x + r.width, r.y + r.height, palette().frame); g.fill(r.x + 1, r.y + 1, r.x + r.width - 1, r.y + r.height - 1, selected || r.contains(pointerX, pointerY) ? palette().selection : palette().panel); centered(g, trim(text, r.width - 6), r.x + r.width / 2, r.y + (r.height - 8) / 2, palette().text);
    }
    private void centered(GuiGraphics g, String text, int x, int y, int color) { g.drawString(font, text, x - font.width(text) / 2, y, color, false); }
    private String trim(String text, int width) { return font.width(text) <= width ? text : font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "..."; }
    private void drawWrapped(GuiGraphics g, String text, int x, int y, int width, int color, int maximum) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), Math.max(20, width)); for (int i = 0; i < Math.min(maximum, lines.size()); i++) g.drawString(font, lines.get(i), x, y + i * 11, color, false);
    }
    private String appLabel(App app) { return switch (app) { case MONITOR -> label("Monitor", "Монитор"); case CONTROLS -> label("Controls", "Управление"); case CONSOLE -> label("Console", "Консоль"); case MAP -> label("Network map", "Карта сети"); case ACCOUNT -> label("Account", "Аккаунт"); case THEMES -> label("Appearance", "Оформление"); }; }
    private String appPurpose(App app) { return switch (app) {
        case MONITOR -> label("Live energy, field health and a one-minute energy graph.", "Энергия, состояние поля и график запаса за минуту.");
        case CONTROLS -> label("Radius, categories, start, stop and safe maintenance.", "Радиус, категории, запуск, остановка и безопасное обслуживание.");
        case CONSOLE -> label("Configure categories, radius and field operation.", "Настройка категорий, радиуса и работы поля.");
        case MAP -> label("Explore loaded controllers and relays. Scroll to zoom; drag to pan.", "Карта контроллера и загруженных ретрансляторов. Колесо — масштаб, перетаскивание — обзор.");
        case ACCOUNT -> label("Change credentials or reset the account as the owner.", "Смена логина и пароля, сброс записи владельцем контроллера.");
        case THEMES -> label("Choose local wallpaper and a readable palette.", "Обои и контрастная палитра на этом компьютере.");
    }; }
    private String wallpaperLabel(DesktopArt.Wallpaper wallpaper) { return switch (wallpaper) { case SPACE -> label("Space", "Космос"); case BLOCKS -> label("Blocks", "Блоки"); case FOREST -> label("Forest", "Лес"); case MOUNTAINS -> label("Mountains", "Горы"); case SHEEP -> label("Sheep", "Овечка"); case MEADOW -> label("Meadow", "Луг"); }; }
    private String paletteLabel(DesktopArt.Palette p) { return switch (p) { case BLUE -> label("Blue", "Синий"); case SLATE -> label("Slate", "Графит"); case PINE -> label("Pine", "Хвоя"); case AMBER -> label("Amber", "Янтарь"); case CONTRAST -> label("Contrast", "Контраст"); }; }
    private Rect desktopRect(App app) { int columns = Math.min(3, Math.max(2, (imageWidth - 20) / 94)); return new Rect(leftPos + 10 + app.ordinal() % columns * 94, topPos + 24 + app.ordinal() / columns * 63, 88, 56); }
    private Rect startEntry(App app) { return new Rect(leftPos + 4, topPos + imageHeight - TASKBAR_HEIGHT - App.values().length * 23 + app.ordinal() * 23, 154, 22); }
    private Rect taskRect(int index, int count) { int size = Math.min(56, Math.max(24, (imageWidth - 124) / Math.max(1, count) - 3)); return new Rect(leftPos + 76 + index * (size + 3), topPos + imageHeight - TASKBAR_HEIGHT + 3, size, 17); }
    private Rect consoleRect(AppWindow w) { return new Rect(leftPos + w.x + 8, topPos + w.y + 47, w.width - 16, w.height - 77); }
    private Rect loginRect() { int w = Math.min(320, imageWidth - 20), h = Math.min(166, imageHeight - 10); return new Rect(leftPos + (imageWidth - w) / 2, topPos + (imageHeight - h) / 2, w, h); }
    private Rect confirmationRect() { int w = Math.min(318, imageWidth - 16); return new Rect(leftPos + (imageWidth - w) / 2, topPos + (imageHeight - 132) / 2, w, 132); }
    private Rect themeRect(AppWindow w, int index) { int width = (w.width - 32) / 3, height = Math.max(28, (w.height - 113) / 2); return new Rect(leftPos + w.x + 10 + index % 3 * (width + 6), topPos + w.y + 66 + index / 3 * (height + 5), width, height); }
    private Rect paletteRect(AppWindow w, int index) { Rect last = themeRect(w, 3); int width = (w.width - 20 - (DesktopArt.Palette.values().length - 1) * 5) / DesktopArt.Palette.values().length; return new Rect(leftPos + w.x + 10 + index * (width + 5), last.y + last.height + 9, width, 21); }
    private String serverTime() { if (minecraft == null || minecraft.level == null) return "--:--"; long ticks = Math.floorMod(minecraft.level.getDayTime(), 24_000L), minutes = (ticks * 1_440L / 24_000L + 360L) % 1_440L; return String.format(Locale.ROOT, "%02d:%02d", minutes / 60L, minutes % 60L); }
    private void renderPurposeTooltip(GuiGraphics g, int mx, int my) {
        if (loadingPhase() < 2 || requiresAccount() || resetConfirmation) return;
        String tooltip = null;
        for (App app : App.values()) if ((startMenu ? startEntry(app) : activeWindow() == null ? desktopRect(app) : new Rect(0, 0, 0, 0)).contains(mx, my)) tooltip = appPurpose(app);
        List<AppWindow> opened = visibleWindows(); for (int i = 0; i < opened.size(); i++) if (taskRect(i, opened.size()).contains(mx, my)) tooltip = appPurpose(opened.get(i).app);
        if (tooltip == null) return;
        List<FormattedCharSequence> lines = font.split(Component.literal(tooltip), Math.min(220, width - 24)); int tw = 0; for (FormattedCharSequence line : lines) tw = Math.max(tw, font.width(line));
        int x = Math.clamp(mx + 10, 4, Math.max(4, width - tw - 10)), y = Math.clamp(my + 14, 4, Math.max(4, height - lines.size() * 11 - 10));
        g.pose().pushPose(); g.pose().translate(0, 0, 500); g.fill(x - 4, y - 4, x + tw + 4, y + lines.size() * 11 + 2, 0xFF0C1726);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x, y + i * 11, 0xFFF0F6FF, false); g.pose().popPose();
    }
    private void minimize(AppWindow w) { w.minimized = true; map.release(); rebuild(); }
    private void maximize(AppWindow w) {
        if (!w.maximized) { w.restoreX = w.x; w.restoreY = w.y; w.restoreWidth = w.width; w.restoreHeight = w.height; w.maximized = true; }
        else { w.maximized = false; w.x = w.restoreX; w.y = w.restoreY; w.width = w.restoreWidth; w.height = w.restoreHeight; }
        fit(w); rebuild();
    }
    private void cycleWindow(boolean reverse) {
        List<AppWindow> opened = windows.values().stream().filter(w -> w.open).toList();
        if (opened.isEmpty()) return;
        int index = opened.indexOf(activeWindow());
        open(opened.get(Math.floorMod(index + (reverse ? -1 : 1), opened.size())).app);
    }
    private void addTaskbarWidgets() {
        int y = topPos + imageHeight - TASKBAR_HEIGHT;
        overlay(new Rect(leftPos + 4, y + 3, 66, 17), label("Start menu", "Меню Пуск"), () -> { startMenu = !startMenu; map.release(); rebuild(); });
        List<AppWindow> opened = visibleWindows();
        for (int i = 0; i < opened.size(); i++) {
            AppWindow w = opened.get(i); overlay(taskRect(i, opened.size()), appLabel(w.app), () -> { if (w == activeWindow()) minimize(w); else open(w.app); });
        }
    }
    private void addWindowWidgets(AppWindow w) {
        int x = leftPos + w.x, y = topPos + w.y;
        overlay(new Rect(x + w.width - 57, y + 3, 16, 16), label("Minimize", "Свернуть"), () -> minimize(w));
        overlay(new Rect(x + w.width - 39, y + 3, 16, 16), label("Maximize or restore", "Развернуть или восстановить"), () -> maximize(w));
        overlay(new Rect(x + w.width - 21, y + 3, 16, 16), label("Close", "Закрыть"), () -> close(w));
    }
    private void rebuildThemes(AppWindow w) {
        int x = leftPos + w.x, y = topPos + w.y;
        action(new Rect(x + 10, y + 25, 104, 18), label("Wallpaper", "Оформление"), () -> { accessibilityTab = false; rebuild(); });
        action(new Rect(x + 119, y + 25, 120, 18), label("Accessibility", "Удобство"), () -> { accessibilityTab = true; rebuild(); });
        if (accessibilityTab) {
            int bw = Math.min(165, (w.width - 25) / 2);
            action(new Rect(x + 10, y + 77, bw, 21), label("Text: 100%", "Текст: 100%"), () -> applyScale(1));
            action(new Rect(x + 15 + bw, y + 77, bw, 21), label("Text: 200%", "Текст: 200%"), () -> applyScale(2));
            action(new Rect(x + 10, y + 103, w.width - 20, 21), label("High contrast: ", "Контраст: ") + (palette() == DesktopArt.Palette.CONTRAST ? label("ON", "ВКЛ") : label("OFF", "ВЫКЛ")), () -> { preferences.palette(palette() == DesktopArt.Palette.CONTRAST ? DesktopArt.Palette.BLUE : DesktopArt.Palette.CONTRAST); rebuild(); });
            action(new Rect(x + 10, y + 129, w.width - 20, 21), label("Reduce motion: ", "Без анимаций: ") + (preferences.reducedMotion() ? label("ON", "ВКЛ") : label("OFF", "ВЫКЛ")), () -> { preferences.reducedMotion(!preferences.reducedMotion()); rebuild(); });
            action(new Rect(x + 10, y + 155, w.width - 20, 21), label("Skip repeat boot: ", "Пропуск повторной загрузки: ") + (preferences.skipRepeatBoot() ? label("ON", "ВКЛ") : label("OFF", "ВЫКЛ")), () -> { preferences.skipRepeatBoot(!preferences.skipRepeatBoot()); rebuild(); });
            return;
        }
        for (DesktopArt.Wallpaper scene : DesktopArt.Wallpaper.values()) overlay(themeRect(w, scene.ordinal()), wallpaperLabel(scene), () -> { preferences.wallpaper(scene); });
        for (DesktopArt.Palette color : DesktopArt.Palette.values()) overlay(paletteRect(w, color.ordinal()), paletteLabel(color), () -> { preferences.palette(color); rebuild(); });
    }
    private DesktopButton action(Rect r, String text, Runnable action) { return addRenderableWidget(new DesktopButton(r, text, action, true)); }
    private void overlay(Rect r, String text, Runnable action) { addRenderableWidget(new DesktopButton(r, text, action, false)); }
    private final class DesktopButton extends AbstractButton {
        private final Runnable action; private final boolean painted;
        DesktopButton(Rect r, String text, Runnable action, boolean painted) { super(r.x, r.y, r.width, r.height, Component.literal(text)); this.action = action; this.painted = painted; }
        @Override public void onPress() { action.run(); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
            Rect r = new Rect(getX(), getY(), getWidth(), getHeight());
            if (painted) control(g, r, getMessage().getString(), isHoveredOrFocused());
            if (isFocused()) {
                int color = palette() == DesktopArt.Palette.CONTRAST ? 0xFFFFFF00 : 0xFFFFFFFF;
                g.fill(r.x, r.y, r.x + r.width, r.y + 1, color); g.fill(r.x, r.y + r.height - 1, r.x + r.width, r.y + r.height, color);
                g.fill(r.x, r.y, r.x + 1, r.y + r.height, color); g.fill(r.x + r.width - 1, r.y, r.x + r.width, r.y + r.height, color);
            }
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { }
    @Override public void render(GuiGraphics g, int mx, int my, float tick) {
        if (displayScale > 1) g.flush();
        GuiGraphics canvas = displayScale > 1 ? new DesktopGraphics(minecraft, g, displayScale) : g;
        canvas.pose().pushPose(); canvas.pose().scale(displayScale, displayScale, 1);
        try { super.render(canvas, mx / displayScale, my / displayScale, tick); renderPurposeTooltip(canvas, mx / displayScale, my / displayScale); }
        finally { canvas.pose().popPose(); if (displayScale > 1) canvas.flush(); }
    }
    @Override public void removed() {
        passwordDraft = currentPasswordDraft = newPasswordDraft = "";
        if (passwordBox != null) passwordBox.setValue(""); if (currentPasswordBox != null) currentPasswordBox.setValue(""); if (newPasswordBox != null) newPasswordBox.setValue(""); super.removed();
    }
    private static final class AppWindow {
        final List<Renderable> widgetLayer = new ArrayList<>();
        final App app; int x, y, width, height, restoreX, restoreY, restoreWidth, restoreHeight; long z;
        boolean open, minimized, maximized, initialized; AppWindow(App app) { this.app = app; }
    }
    private record Rect(int x, int y, int width, int height) { boolean contains(double px, double py) { return px >= x && py >= y && px < x + width && py < y + height; } }
    private record ConsoleLine(String text, int status) { }
    private final class ConsoleInput extends EditBox {
        ConsoleInput(int x, int y, int width, int height) { super(font, x, y, width, height, Component.literal(label("Command", "Команда"))); setTextShadow(false); setTextColor(0xFFE8F2FA); }
        @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { submitConsoleCommand(); return true; }
            if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && key == GLFW.GLFW_KEY_L) { clearConsole(); return true; }
            if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 && key == GLFW.GLFW_KEY_C) { copyResult(); return true; }
            if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) { setValue(assistance.recall(getValue(), key == GLFW.GLFW_KEY_UP ? -1 : 1)); moveCursorToEnd(false); return true; }
            if (key == GLFW.GLFW_KEY_TAB && !getValue().isBlank()) {
                String completed = assistance.complete(getValue(), (modifiers & GLFW.GLFW_MOD_SHIFT) != 0, SuppressionCategoryRegistry.categories().stream().map(c -> c.id().toString()).toList());
                if (!completed.equals(getValue())) { setValue(completed); moveCursorToEnd(false); return true; }
            } else assistance.resetCompletion();
            return super.keyPressed(key, scanCode, modifiers);
        }
        @Override public boolean charTyped(char codePoint, int modifiers) { assistance.resetCompletion(); return super.charTyped(codePoint, modifiers); }
    }
}
