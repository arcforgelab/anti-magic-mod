package dev.arcforgelab.antimagick.console;

import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import dev.arcforgelab.antimagick.console.ConsoleCommandEngine.Result;

/** Public edition has no private console operations. */
final class EditionOperations {
    static Result execute(String command, GeneratorBlockEntity controller, ServerPlayer player, String[] words) {
        return null;
    }
    private EditionOperations() {}
}
