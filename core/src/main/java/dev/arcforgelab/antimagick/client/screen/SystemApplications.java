package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PanelTelemetry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Monitor history and native controls for one open desktop. Bounds are the window's content area. */
public final class SystemApplications {
    private final int[] energyHistory = new int[60];
    private int sampleCount;
    private int nextSample;
    private long lastSampleTick = Long.MIN_VALUE;
    private BlockPos sampledController;
    private PanelSnapshotPayload currentSnapshot;
    private GeneratorMenu currentMenu;
    private EditBox radiusBox;
    private String radiusDraft;
    private int lastRadius = -1;
    private int categoryPage;
    private boolean maintenanceConfirmation;
    private String localMessage = "";
    private boolean currentRussian;
    private final List<AbstractWidget> ownerWidgets = new ArrayList<>();
    private final List<CategoryButton> categoryButtons = new ArrayList<>();

    public void tick(GeneratorMenu menu, PanelSnapshotPayload snapshot, long tick) {
        currentMenu = menu;
        currentSnapshot = snapshot;
        BlockPos controller = snapshot == null ? null : snapshot.controller();
        if (!Objects.equals(sampledController, controller)) {
            sampledController = controller;
            sampleCount = nextSample = 0;
            Arrays.fill(energyHistory, 0);
            lastSampleTick = Long.MIN_VALUE;
            radiusDraft = null;
            lastRadius = -1;
            categoryPage = 0;
            maintenanceConfirmation = false;
        }
        if (snapshot != null && (lastSampleTick == Long.MIN_VALUE || tick < lastSampleTick || tick - lastSampleTick >= 20)) {
            energyHistory[nextSample] = measuredEnergy(menu, snapshot);
            nextSample = (nextSample + 1) % energyHistory.length;
            sampleCount = Math.min(energyHistory.length, sampleCount + 1);
            lastSampleTick = tick;
        }
        if (lastRadius != menu.radius()) {
            if (radiusBox == null || !radiusBox.isFocused()) {
                radiusDraft = Integer.toString(menu.radius());
                if (radiusBox != null) radiusBox.setValue(radiusDraft);
            }
            lastRadius = menu.radius();
        }
        boolean mayControl = mayControl(snapshot, menu);
        for (AbstractWidget widget : ownerWidgets) widget.active = mayControl;
        if (radiusBox != null) radiusBox.setEditable(mayControl);
        for (CategoryButton entry : categoryButtons) {
            PanelTelemetry.CategoryState category = snapshot == null ? null : snapshot.telemetry().categories().stream()
                    .filter(value -> value.id().equals(entry.category.id())).findFirst().orElse(null);
            entry.button.active = mayControl && category != null;
            if (category != null) entry.button.setMessage(Component.literal(categoryLabel(category, currentRussian)));
        }
    }

    public void renderMonitor(GuiGraphics graphics, Font font, int x, int y, int width, int height,
                              GeneratorMenu menu, PanelSnapshotPayload snapshot, DesktopArt.Palette palette, boolean russian) {
        graphics.enableScissor(x, y, x + width, y + height);
        try {
            if (snapshot == null) {
                text(graphics, font, label(russian, "Waiting for controller…", "Ожидание контроллера…"), x, y, width, palette.muted);
                return;
            }
            PanelTelemetry telemetry = snapshot.telemetry();
            int energy = measuredEnergy(menu, snapshot);
            int capacity = telemetry.capacity() > 0 ? telemetry.capacity() : Math.max(1, energy);
            String reason = effectiveReason(menu, telemetry);
            text(graphics, font, label(russian, "Field: ", "Поле: ") + reasonLabel(reason, russian), x + 9, y, width - 9, palette.text);
            graphics.fill(x, y + 2, x + 5, y + 7, reason.equals("running") ? 0xFF258B52 : 0xFFBA742E);
            text(graphics, font, number(energy) + " / " + number(capacity) + " FE", x, y + 14, width, palette.text);
            graphics.fill(x, y + 27, x + width, y + 34, palette.frame);
            int fill = (int) Math.clamp((long) energy * Math.max(0, width - 2) / Math.max(1, capacity), 0L, Math.max(0, width - 2));
            if (fill > 0) graphics.fill(x + 1, y + 28, x + 1 + fill, y + 33, palette.title);
            text(graphics, font, label(russian, "Field cost: ", "Расход поля: ") + telemetry.costPerTick()
                    + label(russian, " FE/t · radius ", " FE/тик · радиус ") + menu.radius(), x, y + 40, width, palette.text);
            boolean compact = height < 145;
            int relayY = compact ? 52 : 64;
            if (!compact) text(graphics, font, label(russian, "Requested: ", "Запрос: ")
                    + label(russian, telemetry.requested() ? "on" : "off", telemetry.requested() ? "вкл" : "выкл")
                    + label(russian, " · Structure: ", " · Конструкция: ")
                    + label(russian, telemetry.formed() ? "ready" : "incomplete", telemetry.formed() ? "готова" : "не собрана"),
                    x, y + 52, width, palette.muted);
            long running = snapshot.relays().stream().filter(relay -> relay.active()).count();
            text(graphics, font, label(russian, "Relays running: ", "Ретрансляторы активны: ") + running + " / " + snapshot.relays().size(),
                    x, y + relayY, width, palette.text);
            int chartTop = y + (compact ? 87 : 109);
            int chartBottom = y + height - 13;
            wrapped(graphics, font, nextAction(reason, russian), x, y + relayY + 13, width, palette.muted, compact ? 1 : 2);
            text(graphics, font, label(russian, "Energy · 60 s · 1 Hz", "Энергия · 60 с · 1 Гц"), x, chartTop - 12, width, palette.muted);
            if (chartBottom > chartTop + 4) renderGraph(graphics, x, chartTop, width, chartBottom - chartTop, capacity, palette);
            text(graphics, font, label(russian, "Only loaded relays are listed.", "Учитываются загруженные ретрансляторы."),
                    x, y + height - 9, width, palette.muted);
        } finally { graphics.disableScissor(); }
    }

    public void renderControls(GuiGraphics graphics, Font font, int x, int y, int width, int height,
                               GeneratorMenu menu, PanelSnapshotPayload snapshot, DesktopArt.Palette palette, boolean russian) {
        graphics.enableScissor(x, y, x + width, y + height);
        try {
            if (maintenanceConfirmation) {
                wrapped(graphics, font, label(russian, "Stop the network and enter maintenance?", "Остановить сеть и включить обслуживание?"),
                        x, y + 6, width, palette.text, 3);
                wrapped(graphics, font, label(russian, "The field and all linked relays will stop. Blocks can then be moved with the maintenance wrench.",
                                "Поле и все связанные ретрансляторы остановятся. После этого блоки можно перенести монтажным ключом."),
                        x, y + 40, width, palette.muted, Math.max(1, (height - 77) / 11));
                return;
            }
            PanelTelemetry telemetry = snapshot == null ? PanelTelemetry.EMPTY : snapshot.telemetry();
            text(graphics, font, label(russian, "Field: ", "Поле: ") + reasonLabel(effectiveReason(menu, telemetry), russian), x, y, width, palette.text);
            text(graphics, font, label(russian, "Radius", "Радиус"), x, y + 18, 52, palette.text);
            text(graphics, font, label(russian, "Categories", "Категории"), x, y + 65, width - 84, palette.text);
            List<PanelTelemetry.CategoryState> categories = telemetry.categories();
            if (categories.isEmpty()) text(graphics, font, label(russian, "No category data yet.", "Данные категорий ещё не получены."), x, y + 84, width, palette.muted);
            String footer = !localMessage.isEmpty() ? localMessage : mayControl(snapshot, menu)
                    ? label(russian, "Changes are applied by the server.", "Изменения применяет сервер.")
                    : label(russian, "Read only · controller owner required.", "Только просмотр · нужен владелец.");
            text(graphics, font, footer, x, y + height - 9, width, palette.muted);
        } finally { graphics.disableScissor(); }
    }

    public void rebuildControls(Font font, int x, int y, int width, int height, GeneratorMenu menu,
                                PanelSnapshotPayload snapshot, DesktopArt.Palette palette, boolean russian,
                                Consumer<AbstractWidget> add, Consumer<String> sendCommand, Runnable requestRebuild) {
        currentMenu = menu;
        currentSnapshot = snapshot;
        currentRussian = russian;
        if (radiusBox != null) radiusDraft = radiusBox.getValue();
        radiusBox = null;
        ownerWidgets.clear();
        categoryButtons.clear();
        if (maintenanceConfirmation) {
            int buttonY = y + height - 27;
            int buttonWidth = (width - 8) / 2;
            own(add, new PanelButton(font, palette, x, buttonY, buttonWidth, 19,
                    label(russian, "Confirm", "Подтвердить"), button -> {
                        if (!mayControl(currentSnapshot, currentMenu)) return;
                        sendCommand.accept("/shutdown");
                        maintenanceConfirmation = false;
                        localMessage = "";
                        requestRebuild.run();
                    }));
            add.accept(new PanelButton(font, palette, x + buttonWidth + 8, buttonY, buttonWidth, 19,
                    label(russian, "Cancel", "Отмена"), button -> { maintenanceConfirmation = false; requestRebuild.run(); }));
            refreshEnabled();
            return;
        }

        radiusBox = new EditBox(font, x + 54, y + 13, Math.max(40, width - 143), 18, Component.literal(label(russian, "Exact radius", "Точный радиус")));
        radiusBox.setMaxLength(10);
        radiusBox.setTextShadow(false);
        radiusBox.setFilter(value -> value.isEmpty() || value.chars().allMatch(c -> c >= '0' && c <= '9'));
        radiusBox.setValue(radiusDraft == null ? Integer.toString(menu.radius()) : radiusDraft);
        radiusBox.setResponder(value -> radiusDraft = value);
        radiusBox.setTooltip(Tooltip.create(Component.literal(label(russian, "Whole blocks, 1..", "Целое число блоков, 1..") + maximumRadius(snapshot))));
        own(add, radiusBox);
        own(add, new PanelButton(font, palette, x + width - 83, y + 13, 83, 18,
                label(russian, "Apply", "Применить"), button -> applyRadius(sendCommand, russian)));
        int powerWidth = (width - 8) / 3;
        own(add, new PanelButton(font, palette, x, y + 37, powerWidth, 19, label(russian, "Start", "Запуск"),
                button -> command(sendCommand, "/start")));
        own(add, new PanelButton(font, palette, x + powerWidth + 4, y + 37, powerWidth, 19, label(russian, "Stop", "Стоп"),
                button -> command(sendCommand, "/stop")));
        PanelButton maintenance = new PanelButton(font, palette, x + (powerWidth + 4) * 2, y + 37,
                width - (powerWidth + 4) * 2, 19, label(russian, "Maintenance", "Обслуживание"), button -> {
                    if (!mayControl(currentSnapshot, currentMenu)) return;
                    maintenanceConfirmation = true;
                    localMessage = "";
                    requestRebuild.run();
                });
        maintenance.setTooltip(Tooltip.create(Component.literal(label(russian, "Stop the entire network and prepare blocks for relocation.",
                "Остановить всю сеть и подготовить блоки к переносу."))));
        own(add, maintenance);

        List<PanelTelemetry.CategoryState> categories = snapshot == null ? List.of() : snapshot.telemetry().categories();
        int rows = Math.max(1, (height - 96) / 20);
        int pages = Math.max(1, (categories.size() + rows - 1) / rows);
        categoryPage = Math.clamp(categoryPage, 0, pages - 1);
        PanelButton previous = new PanelButton(font, palette, x + width - 90, y + 60, 24, 18, "<", button -> {
            if (categoryPage > 0) { categoryPage--; requestRebuild.run(); }
        });
        previous.active = categoryPage > 0;
        add.accept(previous);
        PanelButton page = new PanelButton(font, palette, x + width - 63, y + 60, 36, 18, (categoryPage + 1) + "/" + pages, button -> {});
        page.active = false;
        add.accept(page);
        PanelButton next = new PanelButton(font, palette, x + width - 24, y + 60, 24, 18, ">", button -> {
            if (categoryPage + 1 < pages) { categoryPage++; requestRebuild.run(); }
        });
        next.active = categoryPage + 1 < pages;
        add.accept(next);
        for (int row = 0; row < rows; row++) {
            int index = categoryPage * rows + row;
            if (index >= categories.size()) break;
            PanelTelemetry.CategoryState category = categories.get(index);
            PanelButton toggle = new PanelButton(font, palette, x, y + 81 + row * 20, width, 18,
                    categoryLabel(category, russian), button -> {
                        if (!mayControl(currentSnapshot, currentMenu)) return;
                        PanelTelemetry.CategoryState live = currentSnapshot.telemetry().categories().stream()
                                .filter(value -> value.id().equals(category.id())).findFirst().orElse(null);
                        if (live != null) command(sendCommand, (live.enabled() ? "/unblock " : "/block ") + live.id());
                    });
            toggle.setTooltip(Tooltip.create(Component.literal(category.id().toString())));
            categoryButtons.add(new CategoryButton(category, toggle));
            own(add, toggle);
        }
        refreshEnabled();
    }

    private void refreshEnabled() {
        boolean enabled = mayControl(currentSnapshot, currentMenu);
        for (AbstractWidget widget : ownerWidgets) widget.active = enabled;
        if (radiusBox != null) radiusBox.setEditable(enabled);
    }

    private void own(Consumer<AbstractWidget> add, AbstractWidget widget) { ownerWidgets.add(widget); add.accept(widget); }

    private void applyRadius(Consumer<String> sendCommand, boolean russian) {
        if (!mayControl(currentSnapshot, currentMenu) || radiusBox == null) return;
        try {
            int value = Integer.parseInt(radiusBox.getValue());
            int maximum = maximumRadius(currentSnapshot);
            if (value < 1 || value > maximum) throw new NumberFormatException();
            command(sendCommand, "/radius " + value);
        } catch (NumberFormatException exception) {
            localMessage = label(russian, "Enter a whole number, 1..", "Введите целое число, 1..") + maximumRadius(currentSnapshot) + ".";
        }
    }

    private void command(Consumer<String> sendCommand, String command) {
        if (!mayControl(currentSnapshot, currentMenu)) return;
        localMessage = "";
        sendCommand.accept(command);
    }

    private static boolean mayControl(PanelSnapshotPayload snapshot, GeneratorMenu menu) {
        return snapshot != null && menu != null && snapshot.owner() && snapshot.authorized()
                && (snapshot.telemetry().capacity() > 0 ? snapshot.telemetry().formed() : menu.formed());
    }
    private static int maximumRadius(PanelSnapshotPayload snapshot) { return snapshot == null ? 1024 : Math.max(1, snapshot.telemetry().maxRadius()); }
    private static int measuredEnergy(GeneratorMenu menu, PanelSnapshotPayload snapshot) { return snapshot.telemetry().capacity() > 0 ? snapshot.telemetry().energy() : menu.energy(); }
    private static String effectiveReason(GeneratorMenu menu, PanelTelemetry telemetry) {
        return telemetry.capacity() > 0 ? telemetry.reason() : !menu.formed() ? "structure_incomplete" : menu.active() ? "running" : "stopped";
    }
    private static String categoryLabel(PanelTelemetry.CategoryState category, boolean russian) {
        String translated = Component.translatable(category.translationKey()).getString();
        if (translated.equals(category.translationKey())) translated = category.id().toString();
        return (category.enabled() ? label(russian, "[ON] ", "[ВКЛ] ") : label(russian, "[OFF] ", "[ВЫКЛ] ")) + translated;
    }
    private static String reasonLabel(String reason, boolean russian) {
        return switch (reason) {
            case "running" -> label(russian, "running", "работает");
            case "starting" -> label(russian, "starting", "запускается");
            case "no_energy" -> label(russian, "insufficient FE", "не хватает FE");
            case "maintenance" -> label(russian, "maintenance", "обслуживание");
            case "structure_incomplete" -> label(russian, "structure incomplete", "конструкция не собрана");
            case "stopped" -> label(russian, "stopped", "остановлено");
            default -> label(russian, "waiting for data", "ожидание данных");
        };
    }
    private static String nextAction(String reason, boolean russian) {
        return switch (reason) {
            case "running" -> label(russian, "Network is operating. Settings are in Controls.", "Сеть работает. Параметры доступны в управлении.");
            case "starting" -> label(russian, "Waiting for the next controller tick.", "Ожидание следующего такта контроллера.");
            case "no_energy" -> label(russian, "Supply FE; the requested field will resume.", "Подайте FE: запрошенное поле возобновит работу.");
            case "maintenance" -> label(russian, "Move blocks with the wrench, or start the field.", "Перенесите блоки ключом или запустите поле.");
            case "structure_incomplete" -> label(russian, "Complete the containment shell first.", "Сначала соберите удерживающую оболочку.");
            case "stopped" -> label(russian, "Open Controls and press Start when ready.", "Откройте управление и нажмите «Запуск».");
            default -> label(russian, "Waiting for a server measurement.", "Ожидание измерения от сервера.");
        };
    }

    private void renderGraph(GuiGraphics graphics, int x, int y, int width, int height, int capacity, DesktopArt.Palette palette) {
        graphics.fill(x, y, x + width, y + height, palette.console);
        for (int line = 1; line < 4; line++) graphics.fill(x, y + height * line / 4, x + width, y + height * line / 4 + 1, palette.frame);
        int previousX = -1, previousY = -1;
        for (int i = 0; i < sampleCount; i++) {
            int energy = energyHistory[Math.floorMod(nextSample - sampleCount + i, energyHistory.length)];
            int px = x + (energyHistory.length - sampleCount + i) * Math.max(1, width - 1) / (energyHistory.length - 1);
            int py = y + height - 2 - (int) Math.clamp((long) energy * Math.max(1, height - 3) / Math.max(1, capacity), 0L, Math.max(1, height - 3));
            if (previousX >= 0) line(graphics, previousX, previousY, px, py, palette.consoleText);
            else graphics.fill(px, py, px + 1, py + 1, palette.consoleText);
            previousX = px;
            previousY = py;
        }
    }

    private static void line(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1, error = dx + dy;
        while (true) {
            graphics.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) return;
            int twice = error * 2;
            if (twice >= dy) { error += dy; x0 += sx; }
            if (twice <= dx) { error += dx; y0 += sy; }
        }
    }
    private static String number(int value) { return String.format(java.util.Locale.ROOT, "%,d", value).replace(',', ' '); }
    private static String label(boolean russian, String english, String translated) { return russian ? translated : english; }
    private static void text(GuiGraphics graphics, Font font, String text, int x, int y, int width, int color) {
        graphics.drawString(font, trim(font, text, width), x, y, color, false);
    }
    private static String trim(Font font, String text, int width) {
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }
    private static void wrapped(GuiGraphics graphics, Font font, String text, int x, int y, int width, int color, int maximum) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), Math.max(1, width));
        for (int i = 0; i < Math.min(maximum, lines.size()); i++) graphics.drawString(font, lines.get(i), x, y + i * 11, color, false);
    }

    private record CategoryButton(PanelTelemetry.CategoryState category, PanelButton button) {}
    private static final class PanelButton extends Button {
        private final Font font;
        private final DesktopArt.Palette palette;
        PanelButton(Font font, DesktopArt.Palette palette, int x, int y, int width, int height, String message, OnPress onPress) {
            super(x, y, width, height, Component.literal(message), onPress, DEFAULT_NARRATION);
            this.font = font;
            this.palette = palette;
        }
        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, palette.frame);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1,
                    active && (isHoveredOrFocused()) ? palette.selection : palette.panel);
            String message = trim(font, getMessage().getString(), width - 6);
            graphics.drawString(font, message, getX() + (width - font.width(message)) / 2,
                    getY() + (height - 8) / 2, active ? palette.text : palette.muted, false);
            if (isFocused()) graphics.fill(getX() + 3, getY() + height - 3, getX() + width - 3, getY() + height - 2, palette.title);
        }
    }
}
