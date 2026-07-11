package dev.arcforgelab.antimagick.script;

import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** Small deterministic DSL for controller automation. It never evaluates Java or game commands. */
public final class ControlScriptEngine {
    public static final int MAX_LENGTH = 4096;
    private static final Pattern CONDITION = Pattern.compile("if\\s+(energy|time|relays)\\s*(<=|>=|==|<|>)\\s*(\\d+)\\s+then\\s+(.+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern IMPORT = Pattern.compile("import\\s+([a-z0-9_.-]+:[a-z0-9_./-]+)(?:\\s+as\\s+([a-z_][a-z0-9_]*))?", Pattern.CASE_INSENSITIVE);

    public static Program compile(String source) throws ScriptException {
        if (source.length() > MAX_LENGTH) throw new ScriptException("Script is longer than " + MAX_LENGTH + " characters.");
        String[] lines = source.replace("\r", "").split("\n", -1);
        if (lines.length > 64) throw new ScriptException("Script has more than 64 lines.");
        List<Statement> statements = new ArrayList<>();
        Map<String, ResourceLocation> imports = new HashMap<>();
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index].trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            Matcher imported = IMPORT.matcher(line);
            if (imported.matches()) {
                ResourceLocation category = resolveCategory(imported.group(1), index);
                String alias = imported.group(2) == null ? category.getPath() : imported.group(2);
                imports.put(alias.toLowerCase(Locale.ROOT), category);
                continue;
            }
            Matcher condition = CONDITION.matcher(line);
            if (condition.matches()) {
                statements.add(new Conditional(parseVariable(condition.group(1), index), condition.group(2), parseNumber(condition.group(3), index), parseAction(condition.group(4), index, imports)));
            } else statements.add(parseAction(line, index, imports));
        }
        return new Program(List.copyOf(statements));
    }

    private static Variable parseVariable(String raw, int line) throws ScriptException {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "energy" -> Variable.ENERGY;
            case "time" -> Variable.TIME;
            case "relays" -> Variable.RELAYS;
            default -> throw error(line, "Unknown variable: " + raw);
        };
    }

    private static int parseNumber(String raw, int line) throws ScriptException {
        try { return Integer.parseInt(raw); }
        catch (NumberFormatException exception) { throw error(line, "Invalid number: " + raw); }
    }

    private static Action parseAction(String raw, int line, Map<String, ResourceLocation> imports) throws ScriptException {
        String[] words = raw.trim().split("\\s+");
        if (words.length == 1 && words[0].equalsIgnoreCase("start")) return controller -> controller.setRequestedActive(true);
        if (words.length == 1 && words[0].equalsIgnoreCase("stop")) return controller -> controller.setRequestedActive(false);
        if (words.length == 2 && words[0].equalsIgnoreCase("radius")) {
            int radius = parseNumber(words[1], line);
            return controller -> controller.setRadius(radius);
        }
        if (words.length == 2 && (words[0].equalsIgnoreCase("block") || words[0].equalsIgnoreCase("unblock"))) {
            ResourceLocation category = resolveImportedCategory(words[1], imports, line);
            boolean enabled = words[0].equalsIgnoreCase("block");
            return controller -> controller.setCategory(category, enabled);
        }
        throw error(line, "Unknown command: " + raw);
    }

    private static ResourceLocation resolveImportedCategory(String raw, Map<String, ResourceLocation> imports, int line) throws ScriptException {
        ResourceLocation imported = imports.get(raw.toLowerCase(Locale.ROOT));
        if (imported != null) return imported;
        throw error(line, "Category is not imported: " + raw);
    }

    private static ResourceLocation resolveCategory(String raw, int line) throws ScriptException {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || SuppressionCategoryRegistry.get(id) == null) {
            throw error(line, "Unknown category: " + raw);
        }
        return id;
    }

    private static ScriptException error(int line, String message) { return new ScriptException("Line " + (line + 1) + ": " + message); }

    public record Program(List<Statement> statements) {
        public void execute(GeneratorBlockEntity controller, ServerLevel level, int relayCount) {
            Context context = new Context(controller.energyStored(), (int) (level.getDayTime() % 24000L), relayCount);
            for (Statement statement : statements) statement.execute(controller, context);
        }
    }

    private interface Statement { void execute(GeneratorBlockEntity controller, Context context); }
    private interface Action extends Statement { @Override default void execute(GeneratorBlockEntity controller, Context context) { execute(controller); } void execute(GeneratorBlockEntity controller); }
    private record Conditional(Variable variable, String operator, int target, Action action) implements Statement {
        @Override public void execute(GeneratorBlockEntity controller, Context context) {
            int actual = switch (variable) { case ENERGY -> context.energy; case TIME -> context.time; case RELAYS -> context.relays; };
            boolean matches = switch (operator) {
                case "<" -> actual < target; case "<=" -> actual <= target; case ">" -> actual > target; case ">=" -> actual >= target; default -> actual == target;
            };
            if (matches) action.execute(controller);
        }
    }
    private enum Variable { ENERGY, TIME, RELAYS }
    private record Context(int energy, int time, int relays) {}
    public static final class ScriptException extends Exception { public ScriptException(String message) { super(message); } }
    private ControlScriptEngine() {}
}
