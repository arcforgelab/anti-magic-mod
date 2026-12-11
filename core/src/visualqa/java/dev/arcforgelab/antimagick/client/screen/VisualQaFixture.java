package dev.arcforgelab.antimagick.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.client.PanelClientState;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PanelTelemetry;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.registry.ModItems;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import dev.arcforgelab.antimagick.world.GeneratorBlock;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.MultiblockStructure;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.lwjgl.glfw.GLFW;

/** Offline UI fixtures: real screen/rendering, representative data, no server or account requests. */
@EventBusSubscriber(modid = AntiMagick.MOD_ID, value = Dist.CLIENT)
public final class VisualQaFixture {
    private static final boolean ENABLED = Boolean.getBoolean("antimagick.visualqa");
    private static final Path ROOT = Path.of(System.getProperty("antimagick.visualqa.root", "visual-qa"));
    private static String lastRequest = "";
    private static JsonObject pending;
    private static int captureAfter;
    private static boolean ready;
    private static boolean worldNeedsSetup;
    private static volatile boolean worldSetupDone;
    private static final BlockPos WORLD_CENTER = new BlockPos(0, -58, 0);
    private static final BlockPos WORLD_CONTROLLER = WORLD_CENTER.offset(0, -1, -2);

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null) return;
        try {
            if (worldNeedsSetup && minecraft.player != null && minecraft.level != null && minecraft.getSingleplayerServer() != null) {
                worldNeedsSetup = false;
                minecraft.getSingleplayerServer().execute(() -> {
                    try { setupWorld(minecraft); worldSetupDone = true; }
                    catch (Exception failure) { report(failure); }
                });
            }
            if (worldSetupDone) {
                worldSetupDone = false;
                minecraft.setScreen(null);
                minecraft.options.hideGui = true;
                pending = JsonParser.parseString(lastRequest).getAsJsonObject();
                captureAfter = 100;
            }
            if (!(minecraft.screen instanceof TitleScreen || minecraft.screen instanceof Preview || minecraft.level != null)) return;
            if (!ready) {
                ready = true;
                minecraft.options.guiScale().set(1);
                minecraft.options.languageCode = "ru_ru";
                minecraft.options.framerateLimit().set(60);
                Files.writeString(ROOT.resolve("ready.txt"), "Minecraft renderer ready; isolated offline UI fixture\n");
            }
            Path request = ROOT.resolve("request.json");
            if (!Files.isRegularFile(request)) return;
            String content = Files.readString(request);
            if (content.equals(lastRequest)) return;
            lastRequest = content;
            JsonObject values = JsonParser.parseString(content).getAsJsonObject();
            if (get(values, "scene", "DESKTOP").equals("EXIT")) { minecraft.stop(); return; }
            GLFW.glfwSetWindowSize(minecraft.getWindow().getWindow(), number(values, "width", 854), number(values, "height", 480));
            minecraft.resizeDisplay();
            String scene = get(values, "scene", "DESKTOP");
            if (scene.equals("WORLD_CREATE")) {
                worldNeedsSetup = true;
                GameRules rules = new GameRules();
                LevelSettings settings = new LevelSettings("Anti Magick isolated visual QA", GameType.CREATIVE,
                        false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
                minecraft.createWorldOpenFlows().createFreshLevel("antimagick-visual-qa", settings,
                        new WorldOptions(42L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
                return;
            }
            if (scene.startsWith("WORLD_") && minecraft.getSingleplayerServer() != null) {
                minecraft.setScreen(null);
                minecraft.options.hideGui = true;
                minecraft.getSingleplayerServer().execute(() -> {
                    ServerLevel world = minecraft.getSingleplayerServer().overworld();
                    GeneratorBlockEntity generator = (GeneratorBlockEntity) world.getBlockEntity(WORLD_CONTROLLER);
                    if (scene.equals("WORLD_STOP")) generator.shutdownForMaintenance();
                    else if (scene.equals("WORLD_NIGHT")) world.setDayTime(18_000L);
                    else if (scene.equals("WORLD_DAY")) world.setDayTime(6_000L);
                    else if (scene.equals("WORLD_HELD_EMITTER") || scene.equals("WORLD_HELD_FRAME")) {
                        ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.getInventory().setItem(0, new ItemStack(scene.equals("WORLD_HELD_EMITTER") ? ModItems.FLUX_EMITTER.get() : ModItems.CONTAINMENT_FRAME.get()));
                        player.inventoryMenu.broadcastChanges();
                    }
                });
                if (scene.startsWith("WORLD_HELD_")) minecraft.options.hideGui = false;
                pending = values; captureAfter = 100; return;
            }
            pending = values;
            minecraft.setScreen(new Preview(values));
            captureAfter = 20;
        } catch (Exception failure) { report(failure); }
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (!ENABLED || pending == null || !(Minecraft.getInstance().screen instanceof Preview
                || get(pending, "scene", "").startsWith("WORLD_"))) return;
        if (--captureAfter > 0) return;
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            String name = get(pending, "name", "fixture");
            if (!name.matches("[a-zA-Z0-9_-]+")) throw new IllegalArgumentException("Invalid fixture name");
            Files.createDirectories(ROOT.resolve("screenshots"));
            image.writeToFile(ROOT.resolve("screenshots").resolve(name + ".png"));
            Files.writeString(ROOT.resolve("screenshots").resolve(name + ".json"), pending.toString());
            Files.writeString(ROOT.resolve("captured.txt"), name);
            pending = null;
        } catch (Exception failure) { pending = null; report(failure); }
    }

    private static void setupWorld(Minecraft minecraft) {
        var server = minecraft.getSingleplayerServer();
        ServerLevel world = server.overworld();
        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
        world.setDayTime(6_000L);
        world.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        world.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && y == 0 && z == 0) continue;
            BlockPos pos = WORLD_CENTER.offset(x, y, z);
            int axes = (x == 0 ? 0 : 1) + (y == 0 ? 0 : 1) + (z == 0 ? 0 : 1);
            var block = axes > 1 ? ModBlocks.CONTAINMENT_FRAME.get()
                    : z == -1 ? ModBlocks.OBSERVATION_GLASS.get() : ModBlocks.FLUX_EMITTER.get();
            world.setBlockAndUpdate(pos, block.defaultBlockState());
            BlockOwnership.claim(world, pos, player.getUUID());
        }
        world.setBlockAndUpdate(WORLD_CONTROLLER, ModBlocks.GENERATOR.get().defaultBlockState().setValue(GeneratorBlock.FACING, Direction.SOUTH));
        GeneratorBlockEntity generator = (GeneratorBlockEntity) world.getBlockEntity(WORLD_CONTROLLER);
        generator.setOwner(player.getUUID());
        generator.tryAttachStructure();
        MultiblockStructure.tryFormAround(world, WORLD_CENTER.offset(1, 1, 1));
        BlockPos modulePos = WORLD_CONTROLLER.east();
        world.setBlockAndUpdate(modulePos, ModBlocks.FIELD_COMPRESSOR.get().defaultBlockState());
        FieldCompressorBlockEntity module = (FieldCompressorBlockEntity) world.getBlockEntity(modulePos);
        module.setOwner(player.getUUID());
        BlockOwnership.claim(world, modulePos, player.getUUID());
        module.arm(player); module.setEnabled(true);
        generator.setCategory(CoreProfiles.ENCHANTMENTS, true);
        generator.setRequestedActive(true);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.getInventory().setItem(0, new ItemStack(ModItems.CONTAINMENT_FRAME.get()));
        player.inventoryMenu.broadcastChanges();
        player.connection.teleport(0.5, -59.12, -4.7, 0F, 0F);
    }

    private static final class Preview extends Screen {
        private final JsonObject values;
        private GeneratorScreen delegate;
        Preview(JsonObject values) { super(Component.literal("Anti Magick offline visual fixture")); this.values = values; }

        @Override protected void init() {
            try {
                boolean authorized = !get(values, "scene", "DESKTOP").equals("LOGIN");
                BlockPos controller = new BlockPos(128, 72, -64);
                List<RelayMapEntry> relays = List.of(
                        new RelayMapEntry(controller.offset(100, 12, -90), 64, true, "Северная башня", "active", 88_640),
                        new RelayMapEntry(controller.offset(-88, -5, 56), 48, true, "Ферма", "active", 175_200),
                        new RelayMapEntry(controller.offset(135, 24, 120), 80, false, "Дальний карьер", "no_energy", 4),
                        new RelayMapEntry(controller.offset(-165, 40, -105), 96, false, "Западные ворота", "no_redstone", 85_400),
                        new RelayMapEntry(controller.offset(70, -11, 150), 48, false, "Склад", "network_stopped", 99_100),
                        new RelayMapEntry(controller.offset(-110, 31, -60), 64, true, "Поселение", "active", 200_000));
                PanelTelemetry telemetry = new PanelTelemetry(1_750_000, 2_000_000, 28, true, false, true, "running", 1024,
                        SuppressionCategoryRegistry.categories().stream().map(category -> new PanelTelemetry.CategoryState(
                                category.id(), category.translationKey(), !category.id().getPath().contains("projectile"))).toList());
                PanelClientState.accept(new PanelSnapshotPayload(controller, true, authorized, "", relays,
                        !get(values, "owner", "true").equals("false"), "visual_operator", controller.offset(0, 1, 2), telemetry));
                Inventory inventory = new Inventory(null);
                GeneratorMenu menu = new GeneratorMenu(0, inventory);
                menu.setData(0, 128); menu.setData(1, 1_750_000); menu.setData(2, 1);
                menu.setData(4, 1); menu.setData(5, 1);
                delegate = new GeneratorScreen(menu, inventory, Component.literal("A.M. OS"));
                DesktopPreferences preferences = (DesktopPreferences) read(delegate, "preferences");
                preferences.wallpaper(DesktopArt.Wallpaper.valueOf(get(values, "wallpaper", "SPACE")));
                preferences.palette(DesktopArt.Palette.valueOf(get(values, "palette", "BLUE")));
                preferences.interfaceScale(number(values, "scale", 1));
                preferences.reducedMotion(get(values, "reducedMotion", "false").equals("true"));
                preferences.skipRepeatBoot(true);
                delegate.init(minecraft, width, height);
                write(delegate, "bootStartedAt", Util.getMillis() - 30_000L);
                invoke(delegate, "rebuild");
                String scene = get(values, "scene", "DESKTOP");
                if (List.of("CONSOLE", "MAP", "ACCOUNT", "THEMES", "MONITOR", "CONTROLS").contains(scene)) openApp(scene);
                if (scene.equals("WINDOWS")) { openApp("MAP"); openApp("MONITOR"); openApp("CONSOLE"); }
                if (scene.equals("UI_CHECK")) { checkDesktop(); checkAccountIdentity(); openApp("CONSOLE"); }
                if (scene.startsWith("MAP_")) openApp("MAP");
                if (scene.equals("ACCESSIBILITY")) { openApp("THEMES"); write(delegate, "accessibilityTab", true); invoke(delegate, "rebuild"); }
                if (scene.equals("MAINTENANCE")) {
                    openApp("CONTROLS"); write(read(delegate, "system"), "maintenanceConfirmation", true); invoke(delegate, "rebuild");
                }
                if (scene.equals("CONSOLE")) {
                    PanelClientState.acceptConsoleResponse(new ConsoleResponsePayload(controller, true, List.of(
                            "> /radius 128", "Радиус установлен: 128 блоков.",
                            "> /block enchantments", "Категория antimagick:enchantments включена.",
                            "> /start", "Запуск поля запрошен.", "> /status", "Состояние контроллера:",
                            "Поле: активно; запрос: включено.", "Конструкция: готова. Обслуживание: выключено.",
                            "Энергия: 1750000 / 2000000 FE; номинальная нагрузка: 28 FE/т.",
                            "Радиус: 128 / 1024 блоков.", "Ретрансляторы: 3 / 4.", "Активных категорий: 5.")));
                    invoke(delegate, "containerTick");
                }
                if (scene.equals("RESET")) { write(delegate, "resetConfirmation", true); invoke(delegate, "rebuild"); }
                if (scene.startsWith("MAP") || scene.equals("WINDOWS")) {
                    NetworkMapApplication application = (NetworkMapApplication) read(delegate, "map");
                    ControllerMapView map = (ControllerMapView) read(application, "map");
                    write(application, "menu", menu); application.updateSnapshot(PanelClientState.snapshot());
                    map.select(PanelClientState.snapshot(), relays.get(2).position(), false);
                    if (scene.equals("MAP_FAILURES")) write(application, "failuresOnly", true);
                    if (scene.equals("MAP_SEARCH")) ((EditBox) read(application, "search")).setValue(get(values, "query", "карьер"));
                    if (get(values, "mapView", "TOP").equals("SIDE")) map.toggle(PanelClientState.snapshot());
                    application.updateSnapshot(PanelClientState.snapshot());
                    if (scene.equals("MAP_CHECK")) checkMap(application, map);
                }
                if (scene.equals("MONITOR")) {
                    SystemApplications system = (SystemApplications) read(delegate, "system");
                    for (int sample = 0; sample < 60; sample++) {
                        int energy = 1_200_000 + sample * 8_000 + (int) (Math.sin(sample / 4D) * 100_000);
                        PanelTelemetry measured = new PanelTelemetry(energy, 2_000_000, 28, true, false, true, "running", 1024, telemetry.categories());
                        system.tick(menu, new PanelSnapshotPayload(controller, true, true, "", relays, true, "visual_operator", controller.offset(0, 1, 2), measured), sample * 20L);
                    }
                }
                Files.writeString(ROOT.resolve("scene.txt"), values.toString());
            } catch (Exception failure) { report(failure); }
        }
        @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF111820);
            if (delegate != null) delegate.render(graphics, -100, -100, partialTick);
        }
        @Override public void tick() {
            if (delegate != null) try { invoke(delegate, "containerTick"); } catch (Exception failure) { report(failure); }
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void onClose() { }
        private void openApp(String name) throws Exception {
            Class<?> appClass = Class.forName(GeneratorScreen.class.getName() + "$App");
            Object selected = java.util.Arrays.stream(appClass.getEnumConstants()).filter(value -> value.toString().equals(name)).findFirst().orElseThrow();
            Method open = GeneratorScreen.class.getDeclaredMethod("open", appClass);
            open.setAccessible(true); open.invoke(delegate, selected);
        }
        private void checkMap(NetworkMapApplication application, ControllerMapView map) throws Exception {
            var bounds = (ControllerMapView.Bounds) read(application, "mapBounds");
            double scale = (double) read(map, "scale"), centerX = (double) read(map, "centerX"), centerV = (double) read(map, "centerV");
            double px = bounds.x() + bounds.width() * .73, py = bounds.y() + bounds.height() * .38;
            double worldX = centerX + (px - bounds.x() - bounds.width() / 2D) / scale;
            double worldV = centerV + (py - bounds.y() - bounds.height() / 2D) / scale * (map.side() ? -1 : 1);
            application.mouseScrolled(px, py, 1);
            double nextScale = (double) read(map, "scale"), nextX = (double) read(map, "centerX"), nextV = (double) read(map, "centerV");
            double anchoredX = nextX + (px - bounds.x() - bounds.width() / 2D) / nextScale;
            double anchoredV = nextV + (py - bounds.y() - bounds.height() / 2D) / nextScale * (map.side() ? -1 : 1);
            require(Math.abs(worldX - anchoredX) < 1e-8 && Math.abs(worldV - anchoredV) < 1e-8, "wheel anchor");
            map.click(PanelClientState.snapshot(), bounds, bounds.x() + bounds.width() / 2D, bounds.y() + bounds.height() / 2D);
            require(application.mouseDragged(0, 0, 0, 16, -9), "drag dispatch"); application.mouseReleased();
            require(!application.mouseDragged(0, 0, 0, 1, 1), "drag release");
            map.centerSelection(PanelClientState.snapshot());
            require((double) read(map, "centerX") == map.selected(PanelClientState.snapshot()).getX(), "selected center");
            EditBox search = (EditBox) read(application, "search"), rename = (EditBox) read(application, "rename");
            search.setValue("карьер"); rename.setValue("Черновик имени"); rename.setFocused(true);
            application.updateSnapshot(PanelClientState.snapshot());
            require(read(application, "search") == search && read(application, "rename") == rename, "stable widgets");
            require(rename.getValue().equals("Черновик имени") && rename.isFocused(), "live snapshot draft and focus");
            Method filtered = NetworkMapApplication.class.getDeclaredMethod("filteredRelays"); filtered.setAccessible(true);
            require(((List<?>) filtered.invoke(application)).size() == 1, "name search");
            search.setValue("263 96 56"); require(((List<?>) filtered.invoke(application)).size() == 1, "coordinate search");
            search.setValue(""); write(application, "failuresOnly", true);
            require(((List<?>) filtered.invoke(application)).size() == 3, "inactive filter");
            write(application, "failuresOnly", false); rename.setFocused(false); search.setValue("");
            Files.writeString(ROOT.resolve("fresh-map-checks.txt"), "PASS: anchored wheel zoom; drag/release; selected center; stable live widgets, draft and focus; name/coordinate search; inactive filter. Offline client fixture only.\n");
        }
        private void require(boolean condition, String check) { if (!condition) throw new IllegalStateException("Client fixture check failed: " + check); }
        private void checkDesktop() throws Exception {
            openApp("CONSOLE");
            EditBox command = (EditBox) read(delegate, "consoleInput");
            delegate.setFocused(command); command.setFocused(true);
            require(delegate.keyPressed(GLFW.GLFW_KEY_E, 0, 0), "inventory key consumed by input");
            require(delegate.charTyped('e', 0) && command.getValue().equals("e"), "native E text input");
            Object window = activeWindow();
            int oldWidth = (int) read(window, "width"), oldHeight = (int) read(window, "height");
            clickWindow(window, oldWidth - 31, 11);
            require((boolean) read(window, "maximized"), "maximize");
            clickWindow(window, (int) read(window, "width") - 31, 11);
            require(!(boolean) read(window, "maximized") && (int) read(window, "width") == oldWidth && (int) read(window, "height") == oldHeight, "restore");
            int scale = (int) read(delegate, "displayScale");
            int x = (int) read(window, "x"), y = (int) read(window, "y");
            double px = ((int) inherited(delegate, "leftPos") + x + 65) * scale;
            double py = ((int) inherited(delegate, "topPos") + y + 10) * scale;
            delegate.mouseClicked(px, py, 0);
            require(delegate.mouseDragged(px + 10 * scale, py + 6 * scale, 0, 10 * scale, 6 * scale), "window drag dispatch");
            delegate.mouseReleased(px, py, 0);
            int expectedX = Math.clamp(x + 10, 2, (int) inherited(delegate, "imageWidth") - oldWidth - 2);
            int expectedY = Math.clamp(y + 6, 2, (int) inherited(delegate, "imageHeight") - 23 - oldHeight - 2);
            require((int) read(window, "x") == expectedX && (int) read(window, "y") == expectedY, "window drag and edge clamp");
            px = ((int) inherited(delegate, "leftPos") + (int) read(window, "x") + oldWidth - 5) * scale;
            py = ((int) inherited(delegate, "topPos") + (int) read(window, "y") + oldHeight - 5) * scale;
            delegate.mouseClicked(px, py, 0); delegate.mouseDragged(px - 12 * scale, py - 10 * scale, 0, -12 * scale, -10 * scale); delegate.mouseReleased(px, py, 0);
            require((int) read(window, "width") < oldWidth && (int) read(window, "height") < oldHeight, "window resize");
            clickWindow(window, (int) read(window, "width") - 49, 11);
            require((boolean) read(window, "minimized"), "minimize");
            openApp("MAP"); openApp("MONITOR"); openApp("CONSOLE");
            Object previous = activeWindow();
            require(delegate.keyPressed(GLFW.GLFW_KEY_TAB, 0, GLFW.GLFW_MOD_ALT) && activeWindow() != previous, "Alt Tab switches");
            Object switched = activeWindow();
            require(delegate.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0) && (boolean) read(switched, "minimized"), "Escape minimizes");
            openApp("MAP"); delegate.setFocused(null); delegate.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
            require(delegate.getFocused() != null, "native Tab focus");
            Object mapWindow = activeWindow();
            for (Object other : ((java.util.Map<?, ?>) read(delegate, "windows")).values()) {
                if (other != mapWindow) write(other, "minimized", true);
            }
            write(mapWindow, "width", 280); write(mapWindow, "height", 180);
            write(mapWindow, "x", (int) inherited(delegate, "imageWidth") - 282); write(mapWindow, "y", 2);
            invoke(delegate, "rebuild");
            double iconX = ((int) inherited(delegate, "leftPos") + 14) * scale;
            double iconY = ((int) inherited(delegate, "topPos") + 45) * scale;
            delegate.mouseClicked(iconX, iconY, 0); delegate.mouseReleased(iconX, iconY, 0);
            require(read(activeWindow(), "app").toString().equals("MONITOR"), "exposed desktop icon click");
            Files.writeString(ROOT.resolve("fresh-desktop-checks-" + scale + "x.txt"), "PASS: E text input; maximize/restore; drag and edge clamp; resize; minimize; Alt+Tab; Escape; native Tab focus; exposed desktop icon click. Programmatic native screen events, offline fixture.\n");
        }
        private Object activeWindow() throws Exception {
            Method method = GeneratorScreen.class.getDeclaredMethod("activeWindow"); method.setAccessible(true); return method.invoke(delegate);
        }
        private void clickWindow(Object window, int offsetX, int offsetY) throws Exception {
            int scale = (int) read(delegate, "displayScale");
            double px = ((int) inherited(delegate, "leftPos") + (int) read(window, "x") + offsetX) * scale;
            double py = ((int) inherited(delegate, "topPos") + (int) read(window, "y") + offsetY) * scale;
            delegate.mouseClicked(px, py, 0); delegate.mouseReleased(px, py, 0);
        }
        private void checkAccountIdentity() throws Exception {
            PanelSnapshotPayload original = PanelClientState.snapshot();
            openApp("ACCOUNT");
            EditBox login = (EditBox) read(delegate, "newLoginBox");
            EditBox current = (EditBox) read(delegate, "currentPasswordBox");
            EditBox replacement = (EditBox) read(delegate, "newPasswordBox");
            login.setValue("stale_fixture_login"); current.setValue("fixture_current"); replacement.setValue("fixture_replacement");
            PanelClientState.accept(new PanelSnapshotPayload(original.controller(), true, true, "Данные обновлены.", original.relays(),
                    true, "renamed_operator", original.fieldCenter(), original.telemetry()));
            invoke(delegate, "containerTick");
            require(((EditBox) read(delegate, "newLoginBox")).getValue().equals("renamed_operator"), "identity refresh replaces stale login draft");
            require(current.getValue().isEmpty() && replacement.getValue().isEmpty(), "identity refresh clears secret widgets");
            ((EditBox) read(delegate, "newLoginBox")).setValue("another_stale_fixture_login");
            PanelClientState.accept(new PanelSnapshotPayload(original.controller(), false, false, "Учётная запись сброшена.", original.relays(),
                    true, "", original.fieldCenter(), original.telemetry()));
            invoke(delegate, "containerTick");
            require(read(delegate, "newLoginDraft") == null && read(delegate, "currentPasswordDraft").equals("")
                    && read(delegate, "newPasswordDraft").equals(""), "reset clears cached account drafts");
            require(read(delegate, "loginBox") != null, "reset opens account creation");
            PanelClientState.accept(original); invoke(delegate, "containerTick"); openApp("ACCOUNT");
            require(((EditBox) read(delegate, "newLoginBox")).getValue().equals(original.accountLogin()), "new account identity restores current login");
            Files.writeString(ROOT.resolve("fresh-account-checks.txt"), "PASS: snapshot identity change refreshes login and clears secret widgets; reset clears drafts and opens account creation; restored identity uses current login. Synthetic client snapshots only, no account payload sent.\n");
        }
    }

    private static String get(JsonObject object, String key, String fallback) { return object.has(key) ? object.get(key).getAsString() : fallback; }
    private static int number(JsonObject object, String key, int fallback) { return object.has(key) ? object.get(key).getAsInt() : fallback; }
    private static Object read(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); return field.get(target);
    }
    private static Object inherited(Object target, String name) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); return field.get(target); }
            catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(name);
    }
    private static void write(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); field.set(target, value);
    }
    private static void invoke(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name); method.setAccessible(true); method.invoke(target);
    }
    private static void report(Exception failure) {
        try {
            java.io.StringWriter output = new java.io.StringWriter();
            failure.printStackTrace(new java.io.PrintWriter(output));
            Files.writeString(ROOT.resolve("error.txt"), output.toString());
        }
        catch (Exception ignored) { }
    }
    private VisualQaFixture() {}
}
