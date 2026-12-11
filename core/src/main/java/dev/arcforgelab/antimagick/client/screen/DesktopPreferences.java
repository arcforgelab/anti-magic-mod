package dev.arcforgelab.antimagick.client.screen;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/** Local appearance only: this file contains no controller, account or server data. */
final class DesktopPreferences {
    private final Path path;
    private DesktopArt.Wallpaper wallpaper = DesktopArt.Wallpaper.SPACE;
    private DesktopArt.Palette palette = DesktopArt.Palette.BLUE;
    private int interfaceScale = 1;
    private boolean reducedMotion, skipRepeatBoot = true;

    DesktopPreferences() {
        path = Minecraft.getInstance().gameDirectory.toPath().resolve("config/antimagick-desktop.properties");
        if (!Files.isRegularFile(path)) return;
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            values.load(reader);
            wallpaper = DesktopArt.Wallpaper.valueOf(values.getProperty("wallpaper", "SPACE"));
            palette = DesktopArt.Palette.valueOf(values.getProperty("palette", "BLUE"));
            interfaceScale = Math.clamp(Integer.parseInt(values.getProperty("interfaceScale", "1")), 1, 2);
            reducedMotion = Boolean.parseBoolean(values.getProperty("reducedMotion", "false"));
            skipRepeatBoot = Boolean.parseBoolean(values.getProperty("skipRepeatBoot", "true"));
        } catch (IOException | IllegalArgumentException ignored) {
            // A missing or obsolete local theme never prevents opening a controller.
        }
    }

    DesktopArt.Wallpaper wallpaper() { return wallpaper; }
    DesktopArt.Palette palette() { return palette; }
    int interfaceScale() { return interfaceScale; }
    boolean reducedMotion() { return reducedMotion; }
    boolean skipRepeatBoot() { return skipRepeatBoot; }
    boolean interfaceScale(int value) { interfaceScale = Math.clamp(value, 1, 2); return save(); }
    boolean reducedMotion(boolean value) { reducedMotion = value; return save(); }
    boolean skipRepeatBoot(boolean value) { skipRepeatBoot = value; return save(); }
    boolean wallpaper(DesktopArt.Wallpaper value) { wallpaper = value; return save(); }
    boolean palette(DesktopArt.Palette value) { palette = value; return save(); }

    private boolean save() {
        Properties values = new Properties();
        values.setProperty("wallpaper", wallpaper.name());
        values.setProperty("palette", palette.name());
            values.setProperty("interfaceScale", Integer.toString(interfaceScale));
            values.setProperty("reducedMotion", Boolean.toString(reducedMotion));
            values.setProperty("skipRepeatBoot", Boolean.toString(skipRepeatBoot));
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                values.store(writer, "Anti Magick local desktop appearance");
            }
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }
}
