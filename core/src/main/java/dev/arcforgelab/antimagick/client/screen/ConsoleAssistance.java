package dev.arcforgelab.antimagick.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Explicit public commands only: private operations and credentials never enter recall or suggestions. */
public final class ConsoleAssistance {
    private static final List<String> PUBLIC_COMMANDS = List.of("help", "start", "stop", "shutdown", "computer", "radius", "block", "unblock", "categories", "status", "passwd", "clear", "copy");
    private final List<String> history = new ArrayList<>();
    private int cursor;
    private String draft = "", completionSeed = "", lastCompletion = "";
    private int completionIndex;

    public void remember(String command) {
        String value = command.trim();
        String name = value.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        if (!name.startsWith("/") || !PUBLIC_COMMANDS.contains(name.substring(1)) || name.equals("/passwd")) return;
        if (history.isEmpty() || !history.getLast().equals(value)) history.add(value);
        if (history.size() > 100) history.removeFirst();
        resetRecall();
    }
    public String recall(String input, int direction) {
        if (history.isEmpty()) return input;
        if (cursor == history.size()) draft = input;
        cursor = Math.clamp(cursor + direction, 0, history.size());
        return cursor == history.size() ? draft : history.get(cursor);
    }
    public void resetRecall() { cursor = history.size(); draft = ""; resetCompletion(); }
    public void resetCompletion() { completionSeed = ""; lastCompletion = ""; completionIndex = 0; }
    public String complete(String input, boolean backwards, List<String> categories) {
        if (!input.equals(lastCompletion) || completionSeed.isEmpty()) { completionSeed = input; completionIndex = backwards ? -1 : 0; }
        else completionIndex += backwards ? -1 : 1;
        List<String> candidates = candidates(completionSeed, categories);
        if (candidates.isEmpty()) return input;
        lastCompletion = candidates.get(Math.floorMod(completionIndex, candidates.size()));
        return lastCompletion;
    }
    public static List<String> candidates(String input, List<String> categories) {
        String lower = input.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("/")) return List.of();
        int space = lower.indexOf(' ');
        if (space < 0) return PUBLIC_COMMANDS.stream().map(name -> "/" + name).filter(name -> name.startsWith(lower)).toList();
        String command = lower.substring(1, space), prefix = lower.substring(space + 1);
        List<String> choices = switch (command) {
            case "help" -> PUBLIC_COMMANDS.stream().filter(name -> !name.equals("clear") && !name.equals("copy")).toList();
            case "computer" -> List.of("on", "off");
            case "status" -> List.of("field", "energy", "radius", "relays", "categories");
            case "block", "unblock" -> categories.stream().flatMap(value -> value.startsWith("antimagick:")
                    ? java.util.stream.Stream.of(value.substring("antimagick:".length()), value) : java.util.stream.Stream.of(value)).distinct().toList();
            default -> List.of();
        };
        return choices.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix)).map(value -> "/" + command + " " + value).toList();
    }
    public static String display(String command) {
        return command.trim().split("\\s+", 2)[0].equalsIgnoreCase("/passwd") ? "/passwd ******** ********" : command;
    }
}
