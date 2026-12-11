package dev.arcforgelab.antimagick.console;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Parses one interactive console request. Commands never execute Minecraft commands or scripts. */
public final class ConsoleCommandEngine {
    public static Result execute(GeneratorBlockEntity controller, ServerLevel level, ServerPlayer player, String raw) {
        String input = raw.trim();
        if (input.isEmpty()) return error("Введите команду. Список: /help");
        if (!input.startsWith("/")) return error("Команда должна начинаться с '/'. Список: /help");
        String[] words = input.substring(1).trim().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) return error("Введите команду. Список: /help");
        String command = words[0].toLowerCase(Locale.ROOT);
        if (!List.of("help", "status", "categories").contains(command) && !controller.isOwner(player.getUUID())) {
            return error("Операция недоступна.");
        }
        Result privateResult = EditionOperations.execute(command, controller, player, words);
        if (privateResult != null) return privateResult;
        return switch (command) {
            case "help" -> help(words);
            case "computer" -> computer(controller, player, words);
            case "start" -> start(controller, words);
            case "stop" -> stop(controller, words);
            case "shutdown" -> shutdown(controller, player, words);
            case "radius" -> radius(controller, words);
            case "block" -> category(controller, words, true);
            case "unblock" -> category(controller, words, false);
            case "categories" -> categories(controller, words);
            case "status" -> status(controller, level, words);
            case "passwd" -> changePassword(controller, player, words);
            default -> error("Неизвестная команда: /" + words[0] + ". Список: /help");
        };
    }

    private static Result help(String[] words) {
        if (words.length > 2) return error("Синтаксис: /help [команда]");
        if (words.length == 2) return switch (words[1].toLowerCase(Locale.ROOT)) {
            case "start" -> ok("/start - запросить запуск поля.");
            case "stop" -> ok("/stop - немедленно остановить поле и все связанные ретрансляторы.");
            case "shutdown" -> ok("/shutdown - остановить сеть и подготовить комплекс к разборке (только владелец).");
            case "radius" -> ok("/radius <1..maxRadius> - установить радиус в блоках.");
            case "block" -> ok("/block <категория> - включить подавление категории.");
            case "unblock" -> ok("/unblock <категория> - выключить подавление категории.");
            case "categories" -> ok("/categories - список категорий и их состояний.");
            case "status" -> ok("/status [field|energy|radius|relays|categories] - общий или точечный статус.");
            case "passwd" -> ok("/passwd <текущий_пароль> <новый_пароль> - сменить пароль текущей учётной записи.");
            case "computer" -> ok("/computer on|off - разрешить или запретить управление с подключённых компьютеров.");
            case "help" -> ok("/help [команда] - справка по командам.");
            default -> error("Нет справки для /" + words[1] + ".");
        };
        return ok(List.of(
                "Доступные команды:",
                "/start, /stop - управление полем.",
                "/shutdown - обслуживание и безопасный перенос комплекса.",
                "/radius <число> - задать радиус.",
                "/block <категория>, /unblock <категория> - правила подавления.",
                "/categories - категории; /status [параметр] - параметры поля.",
                "/passwd <текущий> <новый> - сменить пароль.",
                "/computer on|off - управление через CC: Tweaked.",
                "/help [команда] - подробная справка."));
    }

    private static Result computer(GeneratorBlockEntity controller, ServerPlayer player, String[] words) {
        if (words.length != 2 || !(words[1].equals("on") || words[1].equals("off"))) return error("Синтаксис: /computer on|off");
        boolean enabled = words[1].equals("on");
        if (enabled && (!net.neoforged.fml.ModList.get().isLoaded("computercraft")
                || !net.neoforged.fml.ModList.get().isLoaded("antimagick_cc_tweaked")
                || !AntiMagickConfig.integrationEnabled("antimagick_cc_tweaked"))) return error("Интеграция CC: Tweaked недоступна.");
        if (!controller.setComputerAccess(player, enabled)) return error("Нужен вход владельца рядом с контроллером вне режима обслуживания.");
        return ok(enabled ? "Разрешено управление со всех подключённых компьютеров." : "Управление с компьютеров запрещено.");
    }

    private static Result start(GeneratorBlockEntity controller, String[] words) {
        if (words.length != 1) return error("Синтаксис: /start");
        if (!controller.isStructureReady()) return error("Запуск невозможен: удерживающая конструкция не собрана.");
        if (!controller.canStart()) return error("Запуск невозможен: недостаточно FE.");
        controller.setRequestedActive(true);
        return ok("Запуск поля запрошен.");
    }

    private static Result stop(GeneratorBlockEntity controller, String[] words) {
        if (words.length != 1) return error("Синтаксис: /stop");
        controller.setRequestedActive(false);
        return ok("Поле и связанные ретрансляторы остановлены.");
    }

    private static Result shutdown(GeneratorBlockEntity controller, ServerPlayer player, String[] words) {
        if (words.length != 1) return error("Синтаксис: /shutdown");
        if (!controller.isOwner(player.getUUID())) return error("Подготовить комплекс к разборке может только владелец.");
        controller.shutdownForMaintenance();
        return ok("Сеть остановлена. Режим обслуживания: Shift + ПКМ монтажным ключом снимает блоки для переноса.");
    }

    private static Result radius(GeneratorBlockEntity controller, String[] words) {
        if (words.length != 2) return error("Синтаксис: /radius <число>");
        int value;
        try { value = Integer.parseInt(words[1]); }
        catch (NumberFormatException exception) { return error("Радиус должен быть целым числом."); }
        int maximum = AntiMagickConfig.MAX_RADIUS.get();
        if (value < 1 || value > maximum) return error("Радиус должен быть в диапазоне 1.." + maximum + ".");
        controller.setRadius(value);
        return ok("Радиус установлен: " + value + " блоков.");
    }

    private static Result category(GeneratorBlockEntity controller, String[] words, boolean blocked) {
        String syntax = blocked ? "/block <категория>" : "/unblock <категория>";
        if (words.length != 2) return error("Синтаксис: " + syntax);
        ResourceLocation id = resolveCategory(words[1]);
        if (id == null) return error("Категория не найдена: " + words[1] + ". Список: /categories");
        controller.setCategory(id, blocked);
        return ok("Категория " + id + (blocked ? " включена." : " выключена."));
    }

    private static Result categories(GeneratorBlockEntity controller, String[] words) {
        if (words.length != 1) return error("Синтаксис: /categories");
        List<String> lines = new ArrayList<>();
        lines.add("Категории:");
        for (SuppressionCategory category : SuppressionCategoryRegistry.categories()) {
            String id = category.id().getNamespace().equals(AntiMagick.MOD_ID) ? category.id().getPath() : category.id().toString();
            lines.add((controller.hasProfile(category.id()) ? "[ВКЛ] " : "[ВЫКЛ] ") + id);
        }
        return ok(lines);
    }

    private static Result changePassword(GeneratorBlockEntity controller, ServerPlayer player, String[] words) {
        if (words.length != 3) return error("Синтаксис: /passwd <текущий_пароль> <новый_пароль>");
        if (!controller.changePassword(player, words[1], words[2])) return error("Пароль не изменён: неверный текущий пароль или новый пароль короче 4 символов.");
        return ok("Пароль учётной записи изменён.");
    }

    private static Result status(GeneratorBlockEntity controller, ServerLevel level, String[] words) {
        if (words.length > 2) return error("Синтаксис: /status [field|energy|radius|relays|categories]");
        int relays = DomeNetworkRegistry.relaysFor(level, controller).size();
        int activeRelays = (int) DomeNetworkRegistry.relaysFor(level, controller).stream().filter(DomeNetworkRegistry.RelayView::active).count();
        int cost = controller.energyCostPerTick();
        String field = "Поле: " + (controller.isDomeActive() ? "активно" : "неактивно") + "; запрос: " + (controller.requestedActive() ? "включено" : "выключено") + ".";
        String structure = "Конструкция: " + (controller.isStructureReady() ? "готова" : "не собрана") + ".";
        structure += " Обслуживание: " + (controller.isMaintenanceMode() ? "включено" : "выключено") + ".";
        String energy = "Энергия: " + controller.energyStored() + " / " + controller.energyCapacity() + " FE; номинальная нагрузка: " + cost + " FE/т.";
        String radius = "Радиус: " + controller.radius() + " / " + AntiMagickConfig.MAX_RADIUS.get() + " блоков.";
        String relayStatus = "Ретрансляторы: " + activeRelays + " / " + relays + ".";
        String categories = "Активных категорий: " + controller.profileIds().size() + ".";
        if (words.length == 2) return switch (words[1].toLowerCase(Locale.ROOT)) {
            case "field" -> ok(List.of(field, structure));
            case "energy" -> ok(energy);
            case "radius" -> ok(radius);
            case "relays" -> ok(relayStatus);
            case "categories" -> ok(categories + " Полный список: /categories");
            default -> error("Неизвестный параметр статуса: " + words[1] + ". Список: /help status");
        };
        return ok(List.of(
                "Состояние контроллера:",
                field, structure, energy, radius, relayStatus, categories));
    }

    private static ResourceLocation resolveCategory(String raw) {
        ResourceLocation id = raw.contains(":") ? ResourceLocation.tryParse(raw) : ResourceLocation.tryParse(AntiMagick.MOD_ID + ":" + raw);
        return id != null && SuppressionCategoryRegistry.get(id) != null ? id : null;
    }

    private static Result ok(String line) { return ok(List.of(line)); }
    private static Result ok(List<String> lines) { return new Result(true, List.copyOf(lines)); }
    private static Result error(String line) { return new Result(false, List.of(line)); }

    public record Result(boolean success, List<String> lines) {}
    private ConsoleCommandEngine() {}
}
