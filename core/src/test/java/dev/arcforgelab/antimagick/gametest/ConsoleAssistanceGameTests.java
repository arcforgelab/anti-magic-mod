package dev.arcforgelab.antimagick.gametest;

import dev.arcforgelab.antimagick.client.screen.ConsoleAssistance;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The console helper is intentionally usable on a dedicated server without loading client UI. */
@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class ConsoleAssistanceGameTests {
    @GameTest(template = "dismantling_empty")
    public static void completionOffersOnlyPublicCommandsAndCyclesWithoutLosingItsOriginalPrefix(GameTestHelper helper) {
        List<String> categories = List.of("antimagick:teleport", "antimagick:totems", "test_addon:rituals");
        Set<String> publicCommands = Set.of("/help", "/start", "/stop", "/shutdown", "/computer", "/radius", "/block", "/unblock",
                "/categories", "/status", "/passwd", "/clear", "/copy");
        List<String> root = ConsoleAssistance.candidates("/", categories);
        helper.assertTrue(Set.copyOf(root).equals(publicCommands) && root.size() == publicCommands.size(),
                "Root completion must offer exactly the documented server commands and local clear/copy actions");
        List<String> help = ConsoleAssistance.candidates("/help ", categories);
        helper.assertTrue(help.contains("/help start") && help.contains("/help passwd")
                        && help.stream().allMatch(value -> publicCommands.contains("/" + value.substring("/help ".length())))
                        && !help.contains("/help clear") && !help.contains("/help copy"),
                "Detailed help must suggest supported public server commands without inventing help for local actions");
        helper.assertTrue(Set.copyOf(ConsoleAssistance.candidates("/status ", categories)).equals(Set.of(
                        "/status field", "/status energy", "/status radius", "/status relays", "/status categories")),
                "Status completion must expose only its five supported public views");
        helper.assertTrue(ConsoleAssistance.candidates("/block ", categories).equals(List.of("/block teleport", "/block antimagick:teleport", "/block totems", "/block antimagick:totems", "/block test_addon:rituals"))
                        && ConsoleAssistance.candidates("/block tele", categories).equals(List.of("/block teleport"))
                        && ConsoleAssistance.candidates("/block antimagick:tele", categories).equals(List.of("/block antimagick:teleport"))
                        && ConsoleAssistance.candidates("/unblock test", categories).equals(List.of("/unblock test_addon:rituals")),
                "Category completion must preserve full addon IDs and filter the typed argument prefix");
        for (String privateCommand : List.of("fabricate", "auxpower", "dev")) {
            helper.assertTrue(!root.contains("/" + privateCommand) && !help.contains("/help " + privateCommand)
                            && ConsoleAssistance.candidates("/" + privateCommand, categories).isEmpty()
                            && ConsoleAssistance.candidates("/help " + privateCommand, categories).isEmpty(),
                    "Private material, auxiliary and removed developer operations must never become suggestions");
        }
        ConsoleAssistance assistance = new ConsoleAssistance();
        List<String> choices = ConsoleAssistance.candidates("/s", categories);
        helper.assertTrue(choices.size() > 1, "Control: the public prefix has multiple possible completions");
        String value = "/s";
        for (int step = 0; step <= choices.size() * 2; step++) {
            value = assistance.complete(value, false, categories);
            helper.assertTrue(value.equals(choices.get(step % choices.size())),
                    "Repeated Tab must cycle all original-prefix candidates even though the input now contains a completed command");
        }
        helper.assertTrue(assistance.complete(value, true, categories).equals(choices.getLast()),
                "Shift+Tab must wrap backwards from the first candidate without losing the completion seed");
        helper.assertTrue(assistance.complete("/status e", false, categories).equals("/status energy")
                        && assistance.complete("/not-a-command", false, categories).equals("/not-a-command")
                        && assistance.complete("/block ", false, List.of()).equals("/block ")
                        && assistance.complete("/status r", false, categories).equals("/status radius"),
                "Editing the prefix, unknown input and an empty category registry must not corrupt the next completion");
        assistance.resetCompletion();
        helper.assertTrue(assistance.complete("/s", true, categories).equals(choices.getLast()),
                "A fresh backwards completion must start at the last matching public command");
        helper.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void consoleRecallSkipsSecretsPrivateAndUnknownCommandsAndRestoresTheDraft(GameTestHelper helper) {
        ConsoleAssistance assistance = new ConsoleAssistance();
        String draft = "/block antimagick:tele";
        helper.assertTrue(assistance.recall(draft, -1).equals(draft), "An empty history must preserve the user's unfinished input");
        assistance.remember("/status energy");
        assistance.remember("  /radius 64  ");
        assistance.remember("/radius 64");
        for (String ignored : List.of("/passwd old-password new-password", "/PASSWD another-secret replacement-secret",
                "/fabricate generator 2", "/auxpower on", "/dev give relay", "/unknown private-value", "bare-login bare-password", "")) {
            assistance.remember(ignored);
        }
        String latest = assistance.recall(draft, -1);
        String first = assistance.recall(latest, -1);
        helper.assertTrue(latest.equals("/radius 64") && first.equals("/status energy")
                        && assistance.recall(first, -1).equals(first),
                "Up must recall only accepted public commands, skip consecutive duplicates and stop safely at the oldest entry");
        String next = assistance.recall(first, 1);
        String restored = assistance.recall(next, 1);
        helper.assertTrue(next.equals("/radius 64") && restored.equals(draft) && assistance.recall(restored, 1).equals(draft),
                "Down must return through public history and restore the exact unfinished draft at the newest position");
        String masked = ConsoleAssistance.display("  /PaSsWd old-password new-password  ");
        helper.assertTrue(masked.equals("/passwd ******** ********") && !masked.contains("old-password") && !masked.contains("new-password")
                        && ConsoleAssistance.display("/status energy").equals("/status energy"),
                "The visible command echo must redact both passwords without altering ordinary public commands");
        assistance.resetRecall();
        String newDraft = "/radius 128";
        helper.assertTrue(assistance.recall(newDraft, -1).equals("/radius 64")
                        && assistance.recall("/radius 64", 1).equals(newDraft),
                "A new submission/reset cycle must capture the current draft rather than resurrect an earlier unfinished input");
        helper.succeed();
    }

    private ConsoleAssistanceGameTests() {}
}
