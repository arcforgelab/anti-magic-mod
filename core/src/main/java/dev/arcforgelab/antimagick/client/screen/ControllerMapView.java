package dev.arcforgelab.antimagick.client.screen;

import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/** One shared world-to-screen transform for drawing, selection, zooming and dragging. */
final class ControllerMapView {
    record Bounds(int x, int y, int width, int height) {
        boolean contains(double px, double py) { return px >= x && px < x + width && py >= y && py < y + height; }
    }
    private double centerX, centerV;
    private double scale = 0.25;
    private boolean initialized, side, dragging;
    private BlockPos controller, selected;

    void prepare(PanelSnapshotPayload snapshot, Bounds bounds, int radius) {
        if (!initialized || !snapshot.controller().equals(controller)) {
            controller = snapshot.controller();
            reset(snapshot, bounds, radius);
        }
        if (selected != null && !selected.equals(snapshot.controller())
                && snapshot.relays().stream().noneMatch(relay -> relay.position().equals(selected))) selected = snapshot.controller();
    }

    void reset(PanelSnapshotPayload snapshot, Bounds bounds, int radius) {
        initialized = true; controller = snapshot.controller(); selected = controller;
        centerX = controller.getX(); centerV = vertical(controller);
        scale = Math.clamp(Math.min(bounds.width(), bounds.height()) / (2.4D * Math.max(16, radius)), 0.015625D, 8.0D);
        dragging = false;
    }
    boolean side() { return side; }
    void toggle(PanelSnapshotPayload snapshot) {
        side = !side; centerX = snapshot.controller().getX(); centerV = vertical(snapshot.controller()); dragging = false;
    }
    void zoom(Bounds bounds, double mouseX, double mouseY, double direction) {
        double worldX = worldX(bounds, mouseX), worldV = worldV(bounds, mouseY);
        scale = Math.clamp(scale * Math.pow(1.3D, direction), 0.015625D, 8.0D);
        centerX = worldX - (mouseX - middleX(bounds)) / scale;
        centerV = worldV - (mouseY - middleY(bounds)) / scale * (side ? -1 : 1);
    }
    void click(PanelSnapshotPayload snapshot, Bounds bounds, double x, double y) {
        double nearest = 64;
        double controllerDistance = distanceSquared(pointX(bounds, snapshot.controller()), pointY(bounds, snapshot.controller()), x, y);
        if (controllerDistance < nearest) { nearest = controllerDistance; selected = snapshot.controller(); }
        for (RelayMapEntry relay : snapshot.relays()) {
            int px = pointX(bounds, relay.position()), py = pointY(bounds, relay.position());
            if (!bounds.contains(px, py)) continue;
            double distance = distanceSquared(px, py, x, y);
            if (distance < nearest) { nearest = distance; selected = relay.position(); }
        }
        dragging = true;
    }
    boolean drag(double dx, double dy) {
        if (!dragging) return false;
        centerX -= dx / scale; centerV -= dy / scale * (side ? -1 : 1);
        return true;
    }
    void release() { dragging = false; }
    BlockPos selected(PanelSnapshotPayload snapshot) { return selected == null ? snapshot.controller() : selected; }
    void select(PanelSnapshotPayload snapshot, BlockPos position, boolean center) {
        if (!position.equals(snapshot.controller()) && snapshot.relays().stream().noneMatch(relay -> relay.position().equals(position))) return;
        selected = position.immutable();
        if (center) center(position);
    }
    void centerSelection(PanelSnapshotPayload snapshot) { center(selected(snapshot)); }
    private void center(BlockPos position) {
        centerX = position.getX(); centerV = vertical(position); dragging = false;
    }
    void pan(double pixelsX, double pixelsY) {
        centerX -= pixelsX / scale; centerV -= pixelsY / scale * (side ? -1 : 1);
    }

    void render(GuiGraphics g, Font font, Bounds bounds, PanelSnapshotPayload snapshot,
            int radius, boolean controllerActive, int mouseX, int mouseY, boolean russian) {
        prepare(snapshot, bounds, radius);
        g.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(), 0xFF102331);
        g.enableScissor(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height());
        try {
            double step = gridStep();
            double left = worldX(bounds, bounds.x()), right = worldX(bounds, bounds.x() + bounds.width());
            for (double wx = Math.ceil(left / step) * step; wx <= right; wx += step) {
                int px = (int) Math.round(middleX(bounds) + (wx - centerX) * scale);
                g.fill(px, bounds.y(), px + 1, bounds.y() + bounds.height(), 0xFF274352);
            }
            double v1 = worldV(bounds, bounds.y()), v2 = worldV(bounds, bounds.y() + bounds.height());
            for (double wv = Math.ceil(Math.min(v1, v2) / step) * step; wv <= Math.max(v1, v2); wv += step) {
                int py = (int) Math.round(middleY(bounds) + (wv - centerV) * scale * (side ? -1 : 1));
                g.fill(bounds.x(), py, bounds.x() + bounds.width(), py + 1, 0xFF274352);
            }
            int cx = pointX(bounds, snapshot.controller()), cy = pointY(bounds, snapshot.controller());
            for (RelayMapEntry relay : snapshot.relays()) {
                int px = pointX(bounds, relay.position()), py = pointY(bounds, relay.position());
                line(g, cx, cy, px, py, bounds, 0xFF355265);
                circle(g, px, py, relay.radius() * scale, bounds, relay.active() ? 0xFF2F7867 : 0xFF4D5C65);
            }
            circle(g, pointX(bounds, snapshot.fieldCenter()), pointY(bounds, snapshot.fieldCenter()), radius * scale,
                    bounds, controllerActive ? 0xFFBDA14D : 0xFF6B6349);
            for (RelayMapEntry relay : snapshot.relays()) {
                marker(g, pointX(bounds, relay.position()), pointY(bounds, relay.position()),
                        relay.active() ? 0xFF75E7BA : 0xFF8998A5, relay.position().equals(selected), false);
            }
            marker(g, cx, cy, 0xFFFFD36C, snapshot.controller().equals(selected), true);
            double pointerX = bounds.contains(mouseX, mouseY) ? worldX(bounds, mouseX) : centerX;
            double pointerV = bounds.contains(mouseX, mouseY) ? worldV(bounds, mouseY) : centerV;
            String coordinates = "X " + Math.round(pointerX) + (side ? "  Y " : "  Z ") + Math.round(pointerV);
            g.fill(bounds.x() + 3, bounds.y() + 3, bounds.x() + 8 + font.width(coordinates), bounds.y() + 15, 0xE5102331);
            g.drawString(font, coordinates, bounds.x() + 5, bounds.y() + 5, 0xFFE5F3FF, false);
            String ruler = Math.round(step) + (russian ? " бл." : " blocks");
            g.drawString(font, ruler, bounds.x() + bounds.width() - font.width(ruler) - 5,
                    bounds.y() + bounds.height() - 12, 0xFFB9D4DE, false);
        } finally { g.disableScissor(); }
    }

    java.util.List<String> selection(PanelSnapshotPayload snapshot, int radius, boolean active, boolean russian) {
        BlockPos pos = selected == null ? snapshot.controller() : selected;
        String label = russian ? "Контроллер" : "Controller";
        int selectedRadius = radius;
        for (RelayMapEntry relay : snapshot.relays()) if (relay.position().equals(pos)) {
            label = russian ? "Ретранслятор" : "Relay"; selectedRadius = relay.radius(); active = relay.active(); break;
        }
        return java.util.List.of(label + "  R " + selectedRadius + "  "
                        + (active ? (russian ? "ВКЛ" : "ON") : (russian ? "ВЫКЛ" : "OFF")),
                "X " + pos.getX() + "  Y " + pos.getY() + "  Z " + pos.getZ());
    }

    private double gridStep() {
        double needed = 36 / scale, power = Math.pow(10, Math.floor(Math.log10(needed)));
        for (int multiple : new int[] {1, 2, 5, 10}) if (power * multiple >= needed) return power * multiple;
        return power * 10;
    }
    private double vertical(BlockPos pos) { return side ? pos.getY() : pos.getZ(); }
    private int pointX(Bounds b, BlockPos p) { return (int) Math.round(middleX(b) + (p.getX() - centerX) * scale); }
    private int pointY(Bounds b, BlockPos p) { return (int) Math.round(middleY(b) + (vertical(p) - centerV) * scale * (side ? -1 : 1)); }
    private double worldX(Bounds b, double x) { return centerX + (x - middleX(b)) / scale; }
    private double worldV(Bounds b, double y) { return centerV + (y - middleY(b)) / scale * (side ? -1 : 1); }
    private double middleX(Bounds b) { return b.x() + b.width() / 2D; }
    private double middleY(Bounds b) { return b.y() + b.height() / 2D; }
    private double distanceSquared(double ax, double ay, double bx, double by) { return (ax - bx) * (ax - bx) + (ay - by) * (ay - by); }

    private static void marker(GuiGraphics g, int x, int y, int color, boolean selected, boolean controller) {
        int size = controller ? 4 : 3;
        if (selected) {
            g.fill(x - size - 2, y - size - 2, x + size + 3, y - size - 1, 0xFFFFFFFF);
            g.fill(x - size - 2, y + size + 2, x + size + 3, y + size + 3, 0xFFFFFFFF);
            g.fill(x - size - 2, y - size - 2, x - size - 1, y + size + 3, 0xFFFFFFFF);
            g.fill(x + size + 2, y - size - 2, x + size + 3, y + size + 3, 0xFFFFFFFF);
        }
        g.fill(x - size, y - size, x + size + 1, y + size + 1, color);
        if (controller) g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF4F421B);
    }

    /** Screen-bounded work even when a large dome is magnified or panned off screen. */
    private static void circle(GuiGraphics g, int cx, int cy, double radius, Bounds b, int color) {
        if (radius < 2) return;
        for (int x = b.x(); x < b.x() + b.width(); x++) {
            double dx = x - (double) cx;
            if (Math.abs(dx) > radius) continue;
            int dy = (int) Math.round(Math.sqrt(radius * radius - dx * dx));
            g.fill(x, cy - dy, x + 1, cy - dy + 1, color); g.fill(x, cy + dy, x + 1, cy + dy + 1, color);
        }
        for (int y = b.y(); y < b.y() + b.height(); y++) {
            double dy = y - (double) cy;
            if (Math.abs(dy) > radius) continue;
            int dx = (int) Math.round(Math.sqrt(radius * radius - dy * dy));
            g.fill(cx - dx, y, cx - dx + 1, y + 1, color); g.fill(cx + dx, y, cx + dx + 1, y + 1, color);
        }
    }
    private static void line(GuiGraphics g, int ax, int ay, int bx, int by, Bounds b, int color) {
        // Parametric clipping avoids iterating through distant off-screen world coordinates.
        double dx = bx - (double) ax, dy = by - (double) ay;
        double min = 0, max = 1;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {ax - (double) b.x(), b.x() + b.width() - 1D - ax, ay - (double) b.y(), b.y() + b.height() - 1D - ay};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0) { if (q[i] < 0) return; continue; }
            double ratio = q[i] / p[i];
            if (p[i] < 0) min = Math.max(min, ratio); else max = Math.min(max, ratio);
            if (min > max) return;
        }
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) * (max - min)));
        for (int i = 0; i <= steps; i++) {
            double fraction = min + (max - min) * i / steps;
            int x = (int) Math.round(ax + dx * fraction), y = (int) Math.round(ay + dy * fraction);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }
}
