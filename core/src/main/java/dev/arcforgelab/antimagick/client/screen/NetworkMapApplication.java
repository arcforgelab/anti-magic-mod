package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Stateful network map application. Live snapshots never replace its text widgets or their drafts. */
final class NetworkMapApplication {
    record RelayRename(BlockPos relay, String name) {}
    private static final int ROW_HEIGHT = 26;
    private final ControllerMapView map = new ControllerMapView();
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private EditBox search, rename;
    private FlatButton filter, zoomIn, zoomOut, home, selectedCenter, projection, save;
    private RelayList relayList;
    private MapCanvas mapCanvas;
    private Font font;
    private DesktopArt.Palette palette = DesktopArt.Palette.BLUE;
    private PanelSnapshotPayload snapshot;
    private Consumer<RelayRename> renameAction = ignored -> {};
    private GeneratorMenu menu;
    private ControllerMapView.Bounds mapBounds = new ControllerMapView.Bounds(0, 0, 1, 1);
    private BlockPos controller, renameTarget;
    private int x, y, width, height, detailY, listOffset;
    private boolean russian, failuresOnly, updatingName, nameDirty, renamePending;
    private String submittedName = "", feedback = "";
    private long submittedAt;

    /** Bounds are the window's content rectangle, below its title bar. Re-adds existing widgets. */
    void rebuild(Font font, int x, int y, int width, int height, PanelSnapshotPayload snapshot,
            DesktopArt.Palette palette, boolean russian, Consumer<AbstractWidget> add,
            Consumer<RelayRename> renameAction) {
        this.font = font; this.x = x; this.y = y; this.width = width; this.height = height;
        this.palette = palette; this.russian = russian; this.renameAction = renameAction;
        if (search == null) createWidgets();
        search.setHint(text("Search name or coordinates", "Поиск: имя или координаты"));
        rename.setHint(text("Relay name", "Имя ретранслятора"));
        search.setMessage(text("Search relays by name or coordinates", "Поиск ретрансляторов по имени и координатам"));
        rename.setMessage(text("Selected relay name", "Имя выбранного ретранслятора"));
        filter.setTooltip(Tooltip.create(text("Show only relays that are not operating", "Только неработающие ретрансляторы")));
        relayList.setTooltip(Tooltip.create(text("Up/Down: select. Enter: center. Home/End: first/last.", "Вверх/вниз — выбор. Enter — по центру. Home/End — первый/последний.")));
        mapCanvas.setTooltip(Tooltip.create(text("Wheel: zoom. Drag: pan. Keyboard: arrows, +/-, Home.", "Колесо — масштаб. Перетаскивание — обзор. Клавиши: стрелки, +/-, Home.")));
        int filterWidth = Math.min(102, Math.max(78, width / 3));
        search.setRectangle(Math.max(40, width - filterWidth - 4), 18, x, y);
        filter.setRectangle(filterWidth, 18, x + width - filterWidth, y);
        int toolbarY = y + 22, cursor = x;
        home.setRectangle(78, 18, cursor, toolbarY); cursor += 82;
        selectedCenter.setRectangle(78, 18, cursor, toolbarY); cursor += 82;
        projection.setRectangle(36, 18, cursor, toolbarY); cursor += 40;
        zoomIn.setRectangle(22, 18, cursor, toolbarY); cursor += 26;
        zoomOut.setRectangle(22, 18, cursor, toolbarY);
        detailY = y + height - 44;
        int areaY = y + 44, areaHeight = Math.max(24, detailY - areaY - 4);
        if (width >= 420) {
            int listWidth = Math.clamp(width / 3, 145, 190);
            mapBounds = new ControllerMapView.Bounds(x, areaY, width - listWidth - 6, areaHeight);
            relayList.setRectangle(listWidth, areaHeight, x + width - listWidth, areaY);
        } else {
            int listHeight = Math.min(60, Math.max(28, areaHeight / 2));
            mapBounds = new ControllerMapView.Bounds(x, areaY, width, Math.max(20, areaHeight - listHeight - 4));
            relayList.setRectangle(width, listHeight, x, mapBounds.y() + mapBounds.height() + 4);
        }
        mapCanvas.setRectangle(mapBounds.width(), mapBounds.height(), mapBounds.x(), mapBounds.y());
        rename.setRectangle(Math.max(40, width - 84), 18, x, y + height - 18);
        save.setRectangle(80, 18, x + width - 80, y + height - 18);
        updateSnapshot(snapshot);
        widgets.forEach(add);
    }

    private void createWidgets() {
        search = new EditBox(font, 0, 0, 100, 18, Component.empty());
        search.setMaxLength(96); search.setTextShadow(false);
        search.setTextColor(0xFFE8F2FA); search.setResponder(value -> listOffset = 0);
        rename = new EditBox(font, 0, 0, 100, 18, Component.empty());
        rename.setMaxLength(64); rename.setTextShadow(false);
        rename.setTextColor(0xFFE8F2FA); rename.setTextColorUneditable(0xFFB5C3CE);
        rename.setResponder(value -> { if (!updatingName) { nameDirty = true; feedback = ""; } });
        filter = new FlatButton(() -> { failuresOnly = !failuresOnly; listOffset = 0; });
        home = new FlatButton(() -> { if (snapshot != null && menu != null) { map.reset(snapshot, mapBounds, menu.radius()); synchronizeName(); } });
        selectedCenter = new FlatButton(() -> { if (snapshot != null) map.centerSelection(snapshot); });
        projection = new FlatButton(() -> { if (snapshot != null) map.toggle(snapshot); });
        zoomIn = new FlatButton(() -> map.zoom(mapBounds, mapBounds.x() + mapBounds.width() / 2D, mapBounds.y() + mapBounds.height() / 2D, 1));
        zoomOut = new FlatButton(() -> map.zoom(mapBounds, mapBounds.x() + mapBounds.width() / 2D, mapBounds.y() + mapBounds.height() / 2D, -1));
        save = new FlatButton(this::submitRename);
        relayList = new RelayList(); mapCanvas = new MapCanvas();
        // Native widgets supply Tab focus, keyboard activation and narration.
        widgets.addAll(List.of(search, filter, home, selectedCenter, projection, zoomIn, zoomOut,
                mapCanvas, relayList, rename, save));
    }

    void updateSnapshot(PanelSnapshotPayload value) {
        if (value == null) return;
        snapshot = value;
        if (!value.controller().equals(controller)) {
            controller = value.controller(); listOffset = 0; renameTarget = null;
            nameDirty = renamePending = false; feedback = "";
        }
        if (menu != null) map.prepare(value, mapBounds, menu.radius());
        if (rename != null) synchronizeName();
    }

    void render(GuiGraphics graphics, Font font, GeneratorMenu menu, PanelSnapshotPayload snapshot,
            int mouseX, int mouseY) {
        this.menu = menu; this.font = font; updateSnapshot(snapshot);
        if (snapshot == null || search == null) return;
        map.prepare(snapshot, mapBounds, menu.radius());
        filter.setMessage(text((failuresOnly ? "[x] " : "[ ] ") + "Not working", (failuresOnly ? "[x] " : "[ ] ") + "Не работают"));
        home.setMessage(text("Controller", "Контроллер")); selectedCenter.setMessage(text("Center selected", "К выбору"));
        projection.setMessage(Component.literal(map.side() ? "X/Y" : "X/Z"));
        zoomIn.setMessage(Component.literal("+")); zoomOut.setMessage(Component.literal("-"));
        save.setMessage(text(renamePending ? "Waiting..." : "Rename", renamePending ? "Ожидание..." : "Назвать"));
        RelayMapEntry selected = selectedRelay();
        boolean editable = snapshot.owner() && selected != null;
        rename.setEditable(editable); rename.active = selected != null;
        save.active = editable && nameDirty && !renamePending && validName(rename.getValue());
        save.setTooltip(Tooltip.create(text(editable ? "Rename the selected relay. Empty restores its default name." : "Only the owner can rename relays.",
                editable ? "Имя выбранного ретранслятора. Пустое — стандартное имя." : "Имена меняет только владелец.")));
        String first, second;
        if (selected != null) {
            first = status(selected) + " · FE " + selected.energy() + " · R " + selected.radius();
            second = coordinates(selected.position());
        } else {
            int energy = snapshot.telemetry().capacity() > 0 ? snapshot.telemetry().energy() : menu.energy();
            first = label("Controller", "Контроллер") + " · FE " + energy + " · R " + menu.radius();
            second = coordinates(snapshot.controller());
        }
        graphics.drawString(font, trim(first, width), x, detailY, palette.text, false);
        graphics.drawString(font, trim(feedback.isEmpty() ? second : feedback, width), x, detailY + 11,
                feedback.isEmpty() ? palette.muted : palette.text, false);
    }

    private void synchronizeName() {
        RelayMapEntry selected = selectedRelay();
        BlockPos target = selected == null ? null : selected.position();
        if (!java.util.Objects.equals(target, renameTarget)) {
            renameTarget = target; nameDirty = renamePending = false; feedback = "";
            setName(selected == null ? "" : selected.name());
        } else if (selected != null) {
            if (renamePending && selected.name().equals(submittedName)) {
                renamePending = false;
                nameDirty = !rename.getValue().strip().equals(submittedName);
                feedback = nameDirty ? label("Name saved. The new draft is unsaved.", "Имя сохранено. Новый черновик ещё не сохранён.")
                        : label("Name saved.", "Имя сохранено.");
            }
            if (renamePending && Util.getMillis() - submittedAt > 8_000L) {
                renamePending = false; feedback = label("No confirmation. You can retry.", "Нет подтверждения. Можно повторить.");
            }
            if (!nameDirty && !rename.isFocused() && !rename.getValue().equals(selected.name())) setName(selected.name());
        }
    }
    private void setName(String value) {
        updatingName = true; rename.setValue(value); updatingName = false;
    }
    private boolean validName(String value) {
        return value.length() <= 64 && value.codePoints().noneMatch(point -> Character.isISOControl(point) || Character.getType(point) == Character.FORMAT);
    }
    private void submitRename() {
        RelayMapEntry selected = selectedRelay();
        if (snapshot == null || !snapshot.owner() || selected == null || !nameDirty || renamePending || !validName(rename.getValue())) return;
        submittedName = rename.getValue().strip(); submittedAt = Util.getMillis(); renamePending = true;
        renameAction.accept(new RelayRename(selected.position(), submittedName));
    }
    private RelayMapEntry selectedRelay() {
        if (snapshot == null) return null;
        BlockPos selected = map.selected(snapshot);
        return snapshot.relays().stream().filter(relay -> relay.position().equals(selected)).findFirst().orElse(null);
    }
    private List<RelayMapEntry> filteredRelays() {
        if (snapshot == null) return List.of();
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).strip().replace(',', ' ').replace(';', ' ');
        String[] tokens = query.isEmpty() ? new String[0] : query.split("\\s+");
        return snapshot.relays().stream().filter(relay -> !failuresOnly || !relay.active()).filter(relay -> {
            String haystack = (relay.name() + " " + relay.position().getX() + " " + relay.position().getY() + " " + relay.position().getZ()
                    + " " + coordinates(relay.position())).toLowerCase(Locale.ROOT);
            for (String token : tokens) if (!haystack.contains(token)) return false;
            return true;
        }).sorted(Comparator.comparing((RelayMapEntry relay) -> relay.name().toLowerCase(Locale.ROOT))
                .thenComparingInt(relay -> relay.position().getX()).thenComparingInt(relay -> relay.position().getY())
                .thenComparingInt(relay -> relay.position().getZ())).toList();
    }
    private void select(RelayMapEntry relay, boolean center) {
        map.select(snapshot, relay.position(), center); synchronizeName();
    }

    // Mouse clicks and Tab focus go through the screen's native widget dispatch.
    boolean mouseClicked(double mouseX, double mouseY, int button) { return false; }
    boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return button == 0 && map.drag(dx, dy);
    }
    void mouseReleased() { map.release(); }
    void release() { map.release(); }
    boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (amount == 0) return false;
        if (mapBounds.contains(mouseX, mouseY)) { map.zoom(mapBounds, mouseX, mouseY, Math.signum(amount)); return true; }
        if (relayList != null && relayList.isMouseOver(mouseX, mouseY)) { relayList.scroll(amount); return true; }
        return false;
    }
    boolean keyPressed(int key, int scanCode, int modifiers) {
        if (rename != null && rename.isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            submitRename(); return true;
        }
        return false;
    }

    private String status(RelayMapEntry relay) {
        if (relay.active()) return label("Operating", "Работает");
        return switch (relay.status()) {
            case "unlinked" -> label("Not linked", "Нет связи");
            case "network_stopped" -> label("Network stopped", "Сеть остановлена");
            case "no_redstone" -> label("No redstone signal", "Нет редстоуна");
            case "no_energy" -> label("Insufficient energy", "Недостаточно FE");
            default -> label("Not operating", "Не работает");
        };
    }
    private String name(RelayMapEntry relay) { return relay.name().isBlank() ? label("Relay", "Ретранслятор") : relay.name(); }
    private static String coordinates(BlockPos pos) { return "X " + pos.getX() + "  Y " + pos.getY() + "  Z " + pos.getZ(); }
    private String label(String english, String russian) { return this.russian ? russian : english; }
    private Component text(String english, String russian) { return Component.literal(label(english, russian)); }
    private String trim(String text, int available) {
        if (font.width(text) <= available) return text;
        return font.plainSubstrByWidth(text, Math.max(0, available - font.width("..."))) + "...";
    }

    private final class FlatButton extends AbstractButton {
        private final Runnable action;
        FlatButton(Runnable action) { super(0, 0, 20, 18, Component.empty()); this.action = action; }
        @Override public void onPress() { action.run(); }
        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float tick) {
            g.fill(getX(), getY(), getX() + width, getY() + height, isFocused() ? palette.title : palette.frame);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1,
                    isHoveredOrFocused() && active ? palette.selection : palette.panel);
            String caption = trim(getMessage().getString(), width - 6);
            g.drawString(font, caption, getX() + (width - font.width(caption)) / 2, getY() + (height - 8) / 2,
                    active ? palette.text : palette.muted, false);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }

    private final class MapCanvas extends AbstractWidget {
        MapCanvas() { super(0, 0, 1, 1, text("Network map", "Карта сети")); }
        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float tick) {
            if (snapshot == null || menu == null) return;
            map.render(g, font, mapBounds, snapshot, menu.radius(), menu.active(), mouseX, mouseY, russian);
            if (isFocused()) g.renderOutline(getX(), getY(), width, height, palette.title);
        }
        @Override public void onClick(double mouseX, double mouseY) {
            if (snapshot != null) { map.click(snapshot, mapBounds, mouseX, mouseY); synchronizeName(); }
        }
        @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (snapshot == null || menu == null) return false;
            switch (key) {
                case GLFW.GLFW_KEY_LEFT -> map.pan(16, 0);
                case GLFW.GLFW_KEY_RIGHT -> map.pan(-16, 0);
                case GLFW.GLFW_KEY_UP -> map.pan(0, 16);
                case GLFW.GLFW_KEY_DOWN -> map.pan(0, -16);
                case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD -> map.zoom(mapBounds, getX() + width / 2D, getY() + height / 2D, 1);
                case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> map.zoom(mapBounds, getX() + width / 2D, getY() + height / 2D, -1);
                case GLFW.GLFW_KEY_HOME -> map.reset(snapshot, mapBounds, menu.radius());
                default -> { return false; }
            }
            synchronizeName(); return true;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, text("Network map", "Карта сети"));
            output.add(NarratedElementType.USAGE, text("Arrows pan, plus and minus zoom, Home resets.", "Стрелки — обзор, плюс и минус — масштаб, Home — сброс."));
        }
    }

    private final class RelayList extends AbstractWidget {
        RelayList() { super(0, 0, 1, 1, text("Relay list", "Список ретрансляторов")); }
        private int rowHeight() { return height < 40 ? 14 : ROW_HEIGHT; }
        private int visibleRows() { return Math.max(1, (height - 14) / rowHeight()); }
        private void clamp(List<RelayMapEntry> relays) { listOffset = Math.clamp(listOffset, 0, Math.max(0, relays.size() - visibleRows())); }
        private void scroll(double amount) {
            listOffset += amount > 0 ? -1 : 1; clamp(filteredRelays());
        }
        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float tick) {
            List<RelayMapEntry> relays = filteredRelays(); clamp(relays);
            g.fill(getX(), getY(), getX() + width, getY() + height, palette.console);
            g.drawString(font, label("Relays", "Реле") + " " + relays.size() + " / " + (snapshot == null ? 0 : snapshot.relays().size()), getX() + 4, getY() + 3, palette.consoleText, false);
            g.enableScissor(getX() + 1, getY() + 14, getX() + width - 4, getY() + height - 1);
            try {
                if (relays.isEmpty()) g.drawString(font, trim(label("No matching relays", "Нет совпадений"), width - 10), getX() + 4, getY() + 18, palette.consoleText, false);
                for (int row = 0; row < visibleRows() && row + listOffset < relays.size(); row++) {
                    RelayMapEntry relay = relays.get(row + listOffset); int rowY = getY() + 14 + row * rowHeight();
                    boolean selected = snapshot != null && relay.position().equals(map.selected(snapshot));
                    if (selected) g.fill(getX() + 1, rowY, getX() + width - 4, rowY + rowHeight() - 1, palette.title);
                    else if (mouseX >= getX() && mouseX < getX() + width && mouseY >= rowY && mouseY < rowY + rowHeight()) g.fill(getX() + 1, rowY, getX() + width - 4, rowY + rowHeight() - 1, 0xFF264154);
                    g.fill(getX() + 4, rowY + 5, getX() + 8, rowY + 9, relay.active() ? 0xFF75E7BA : 0xFF8998A5);
                    g.drawString(font, trim(name(relay), width - 22), getX() + 12, rowY + 3, 0xFFF3F7FA, false);
                    if (rowHeight() == ROW_HEIGHT) g.drawString(font, trim(coordinates(relay.position()), width - 12), getX() + 4, rowY + 14, 0xFFBECED9, false);
                }
            } finally { g.disableScissor(); }
            if (relays.size() > visibleRows()) {
                int track = height - 14, thumb = Math.max(5, track * visibleRows() / relays.size());
                int thumbY = getY() + 14 + (track - thumb) * listOffset / Math.max(1, relays.size() - visibleRows());
                g.fill(getX() + width - 3, thumbY, getX() + width - 1, thumbY + thumb, palette.title);
            }
            if (isFocused()) g.renderOutline(getX(), getY(), width, height, palette.title);
        }
        @Override public void onClick(double mouseX, double mouseY) {
            List<RelayMapEntry> relays = filteredRelays(); clamp(relays);
            int row = ((int) mouseY - getY() - 14) / rowHeight();
            if (mouseY >= getY() + 14 && row >= 0 && row < visibleRows() && row + listOffset < relays.size()) select(relays.get(row + listOffset), false);
        }
        @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
            List<RelayMapEntry> relays = filteredRelays(); if (relays.isEmpty()) return false;
            int index = -1;
            for (int i = 0; i < relays.size(); i++) if (relays.get(i).position().equals(map.selected(snapshot))) index = i;
            switch (key) {
                case GLFW.GLFW_KEY_UP -> index = Math.max(0, index - 1);
                case GLFW.GLFW_KEY_DOWN -> index = Math.min(relays.size() - 1, index + 1);
                case GLFW.GLFW_KEY_HOME -> index = 0;
                case GLFW.GLFW_KEY_END -> index = relays.size() - 1;
                case GLFW.GLFW_KEY_PAGE_UP -> index = Math.max(0, index - visibleRows());
                case GLFW.GLFW_KEY_PAGE_DOWN -> index = Math.min(relays.size() - 1, Math.max(0, index) + visibleRows());
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> { if (index >= 0) select(relays.get(index), true); return true; }
                default -> { return false; }
            }
            select(relays.get(index), false);
            if (index < listOffset) listOffset = index;
            if (index >= listOffset + visibleRows()) listOffset = index - visibleRows() + 1;
            return true;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            RelayMapEntry selected = selectedRelay();
            output.add(NarratedElementType.TITLE, Component.literal(selected == null ? label("Relay list", "Список ретрансляторов") : name(selected) + ", " + status(selected) + ", " + coordinates(selected.position())));
            output.add(NarratedElementType.USAGE, text("Up and down select. Enter centers. Type in Search to filter.", "Вверх и вниз — выбор. Enter — по центру. Поиск фильтрует список."));
        }
    }
}
