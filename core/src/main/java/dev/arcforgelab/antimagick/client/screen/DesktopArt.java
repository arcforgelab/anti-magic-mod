package dev.arcforgelab.antimagick.client.screen;

import net.minecraft.client.gui.GuiGraphics;

/** Small code-native pixel scenes. Coordinates snap to the GUI pixel grid. */
final class DesktopArt {
    enum Wallpaper { SPACE, BLOCKS, FOREST, MOUNTAINS, SHEEP, MEADOW }
    enum Palette {
        BLUE(0xFF122D51, 0xFF235DB8, 0xFFF0F4FA, 0xFF10283F, 0xFF405975, 0xFF0C1B2D, 0xFFD7E9FF, 0xFFB8D6FF),
        SLATE(0xFF090E17, 0xFF34445B, 0xFF182332, 0xFFF3F6FA, 0xFFBCCDDD, 0xFF080F18, 0xFFE3F2FF, 0xFF405B79),
        PINE(0xFF102A23, 0xFF256047, 0xFFEDF6ED, 0xFF173B2B, 0xFF416451, 0xFF0B2019, 0xFFD7F8DC, 0xFFA5D5B1),
        AMBER(0xFF392916, 0xFF80521A, 0xFFFFF3D9, 0xFF3C2A0B, 0xFF705C3C, 0xFF251A0C, 0xFFFFE7A8, 0xFFF2CE81),
        CONTRAST(0xFFFFFFFF, 0xFF182D75, 0xFF000000, 0xFFFFFFFF, 0xFFE1E1E1, 0xFF000000, 0xFFFFFFFF, 0xFF334D80);
        final int frame, title, panel, text, muted, console, consoleText, selection;
        Palette(int frame, int title, int panel, int text, int muted, int console, int consoleText, int selection) {
            this.frame = frame; this.title = title; this.panel = panel; this.text = text;
            this.muted = muted; this.console = console; this.consoleText = consoleText; this.selection = selection;
        }
    }

    static void wallpaper(GuiGraphics graphics, int x, int y, int width, int height, Wallpaper scene) {
        PixelCanvas c = new PixelCanvas(graphics, x, y, width, height);
        switch (scene) {
            case SPACE -> {
                c.rect(0, 0, 128, 80, 0xFF08152E);
                for (int i = 0; i < 85; i++) c.rect((i * 47 + 7) % 128, (i * 29 + 5) % 65, 1, 1, i % 3 == 0 ? 0xFF8DAEDE : 0xFFE1EFFF);
                c.disc(99, 20, 13, 0xFF5186B0); c.disc(96, 18, 10, 0xFF709887);
                c.rect(91, 13, 7, 4, 0xFFB0D7D9); c.rect(100, 24, 8, 4, 0xFF466F72);
                c.rect(0, 66, 128, 14, 0xFF576172);
                for (int i = 0; i < 15; i++) c.rect(i * 11 - 7, 66 + i % 4, 9, 3, 0xFF7C8994);
                c.disc(37, 77, 8, 0xFF414E60); c.disc(105, 73, 6, 0xFF414E60);
            }
            case BLOCKS -> {
                c.rect(0, 0, 128, 80, 0xFF7CBFE6);
                cloud(c, 17, 12); cloud(c, 87, 8);
                for (int col = 0; col < 16; col++) {
                    int top = 41 + ((col * 7) % 4) * 5;
                    for (int row = top; row < 80; row += 8) {
                        c.rect(col * 8, row, 8, 8, row == top ? 0xFF4D9345 : 0xFF765239);
                        c.rect(col * 8 + 1, row + 2, 3, 2, row == top ? 0xFF77B353 : 0xFF926344);
                        c.rect(col * 8 + 5, row + 5, 2, 2, 0xFF5B4939);
                    }
                }
                c.rect(77, 45, 8, 35, 0xFF428DC0); c.rect(78, 45, 2, 35, 0xFF72B8DA);
                tree(c, 30, 43); tree(c, 105, 40);
            }
            case FOREST -> {
                c.rect(0, 0, 128, 80, 0xFFA2CFC1); c.disc(96, 14, 8, 0xFFF6E5A3);
                c.rect(0, 54, 128, 26, 0xFF426B45); c.rect(0, 68, 128, 12, 0xFF34563D);
                for (int i = 0; i < 9; i++) tree(c, i * 16 - 2, 47 + i % 3 * 5);
                c.rect(45, 64, 39, 3, 0xFF638C70); c.rect(54, 67, 34, 4, 0xFF567F67);
                for (int i = 0; i < 14; i++) c.rect((i * 23) % 128, 64 + i % 13, 1, 2, 0xFFE2CA75);
            }
            case MOUNTAINS -> {
                c.rect(0, 0, 128, 80, 0xFF90BED3); c.disc(103, 15, 9, 0xFFFFE5AA);
                mountain(c, 31, 20, 0xFF7B8E9A); mountain(c, 83, 11, 0xFF5B768A);
                mountain(c, 58, 33, 0xFF456575); mountain(c, 119, 34, 0xFF375764);
                c.rect(0, 65, 128, 15, 0xFF5C9CA8); c.rect(0, 69, 128, 2, 0xFF8EC4C3);
                c.rect(0, 76, 128, 4, 0xFF385D4D);
            }
            case SHEEP -> {
                meadow(c); c.rect(67, 48, 31, 18, 0xFFF5EFE1); c.rect(63, 51, 8, 12, 0xFFE1D8C4);
                c.rect(65, 55, 7, 7, 0xFFB29F91); c.rect(65, 55, 2, 2, 0xFF302C2C);
                c.rect(73, 64, 4, 8, 0xFF726355); c.rect(90, 64, 4, 8, 0xFF726355);
                c.rect(73, 48, 5, 3, 0xFFFFFFFF); c.rect(84, 58, 9, 3, 0xFFE0D6C4);
                tree(c, 17, 47);
            }
            case MEADOW -> meadow(c);
        }
    }

    private static void meadow(PixelCanvas c) {
        c.rect(0, 0, 128, 80, 0xFF4F9BD5); c.rect(0, 20, 128, 22, 0xFF76B9E5);
        cloud(c, 16, 11); cloud(c, 81, 17); cloud(c, 110, 7);
        for (int col = 0; col < 128; col += 2) {
            int top = 43 + (int) Math.round(Math.sin(col / 27.0) * 7);
            c.rect(col, top, 2, 80 - top, 0xFF63A842);
            int foreground = 65 + (int) Math.round(Math.sin(col / 35.0 + 1) * 5);
            c.rect(col, foreground, 2, 80 - foreground, 0xFF43833D);
        }
        for (int i = 0; i < 21; i++) c.rect((i * 43 + 3) % 128, 65 + i % 12, 1, 1, 0xFFF0DB8A);
    }

    private static void cloud(PixelCanvas c, int x, int y) {
        c.rect(x - 4, y + 3, 23, 4, 0xFFEEF5F3); c.rect(x, y, 11, 8, 0xFFFFFFFF);
        c.rect(x + 11, y + 2, 6, 5, 0xFFFFFFFF);
    }
    private static void tree(PixelCanvas c, int x, int base) {
        c.rect(x + 7, base - 20, 4, 24, 0xFF6A4D34); c.rect(x, base - 30, 19, 11, 0xFF2D6243);
        c.rect(x - 3, base - 23, 25, 10, 0xFF357A47); c.rect(x + 3, base - 29, 8, 3, 0xFF50934E);
    }
    private static void mountain(PixelCanvas c, int center, int top, int color) {
        for (int y = top; y < 70; y += 2) {
            int half = (y - top) * 3 / 4;
            c.rect(center - half, y, half * 2 + 2, 2, color);
            if (y < top + 9) c.rect(center - half, y, half * 2 + 2, 2, 0xFFE3ECEB);
        }
    }

    static void icon(GuiGraphics g, int x, int y, int scale, int kind) {
        PixelCanvas c = new PixelCanvas(g, x, y, 16 * scale, 16 * scale, 16, 16);
        switch (kind) {
            case 0 -> { // console
                c.rect(1, 2, 14, 12, 0xFF263746); c.rect(2, 3, 12, 2, 0xFF8CBDE0);
                c.rect(3, 7, 1, 1, 0xFF97F3B4); c.rect(4, 8, 1, 1, 0xFF97F3B4);
                c.rect(3, 9, 1, 1, 0xFF97F3B4); c.rect(7, 10, 5, 1, 0xFFE5F4FF);
            }
            case 1 -> { // map
                c.rect(1, 2, 14, 12, 0xFFE8D8AC); c.rect(2, 3, 5, 7, 0xFF69A365);
                c.rect(8, 7, 6, 5, 0xFF85B67B); c.rect(7, 3, 2, 10, 0xFF5F9BC6);
                c.rect(10, 5, 3, 3, 0xFFC3533B); c.rect(11, 4, 1, 5, 0xFFC3533B);
            }
            case 2 -> { // account
                c.rect(5, 1, 6, 7, 0xFFE5C49B); c.rect(5, 1, 6, 2, 0xFF624933);
                c.rect(3, 9, 10, 6, 0xFF669AC2); c.rect(6, 9, 4, 2, 0xFFB7D8E7);
            }
            case 4 -> { // system monitor
                c.rect(1, 2, 14, 11, 0xFFB8CDD6); c.rect(2, 3, 12, 9, 0xFF132B32);
                c.rect(3, 8, 2, 1, 0xFF7CF0BA); c.rect(5, 5, 1, 4, 0xFF7CF0BA);
                c.rect(6, 5, 2, 1, 0xFF7CF0BA); c.rect(8, 6, 1, 4, 0xFF7CF0BA);
                c.rect(9, 9, 3, 1, 0xFF7CF0BA); c.rect(6, 13, 4, 2, 0xFF6F8794);
            }
            case 5 -> { // controls
                c.rect(1, 1, 14, 14, 0xFF475968); c.rect(3, 4, 10, 1, 0xFFB6CCD7);
                c.rect(3, 8, 10, 1, 0xFFB6CCD7); c.rect(3, 12, 10, 1, 0xFFB6CCD7);
                c.rect(5, 3, 3, 3, 0xFFEAB66A); c.rect(9, 7, 3, 3, 0xFF76D9BB);
                c.rect(4, 11, 3, 3, 0xFFAB8EE3);
            }
            default -> { // themes
                c.rect(1, 2, 14, 12, 0xFFDDD6C2); c.rect(2, 3, 12, 9, 0xFF75B4DB);
                c.rect(2, 9, 12, 3, 0xFF75A558); c.rect(10, 4, 2, 2, 0xFFFFD572);
                c.rect(6, 14, 4, 1, 0xFF98A2AC);
            }
        }
    }

    private record PixelCanvas(GuiGraphics g, int x, int y, int width, int height, int baseWidth, int baseHeight) {
        PixelCanvas(GuiGraphics g, int x, int y, int width, int height) { this(g, x, y, width, height, 128, 80); }
        void rect(int rx, int ry, int rw, int rh, int color) {
            int x1 = Math.max(0, rx), y1 = Math.max(0, ry), x2 = Math.min(baseWidth, rx + rw), y2 = Math.min(baseHeight, ry + rh);
            if (x1 < x2 && y1 < y2) g.fill(x + x1 * width / baseWidth, y + y1 * height / baseHeight,
                    x + x2 * width / baseWidth, y + y2 * height / baseHeight, color);
        }
        void disc(int cx, int cy, int radius, int color) {
            for (int dy = -radius; dy <= radius; dy++) {
                int half = (int) Math.sqrt(radius * radius - dy * dy);
                rect(cx - half, cy + dy, half * 2 + 1, 1, color);
            }
        }
    }
    private DesktopArt() {}
}
