package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.console.ConsoleCommandEngine;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class PanelNetwork {
    public static void sendSnapshot(ServerPlayer player, GeneratorBlockEntity controller) {
        List<RelayMapEntry> relays = DomeNetworkRegistry.relaysFor(player.serverLevel(), controller).stream()
                .map(view -> new RelayMapEntry(view.position(), view.radius(), view.active())).toList();
        PacketDistributor.sendToPlayer(player, new PanelSnapshotPayload(controller.getBlockPos(), controller.hasPassword(), controller.isAuthorized(player), relays));
    }

    static void consoleCommand(IPayloadContext context, ConsoleCommandPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null) return;
        if (!controller.isAuthorized(player)) {
            PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), false, List.of("Доступ к контроллеру запрещён.")));
            return;
        }
        ConsoleCommandEngine.Result result = ConsoleCommandEngine.execute(controller, player.serverLevel(), payload.command());
        PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), result.success(), result.lines()));
        sendSnapshot(player, controller);
    }

    static void password(IPayloadContext context, PasswordPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null) return;
        if (payload.mode() == 0 || payload.mode() == 2) controller.setPassword(player, payload.mode() == 2 ? "" : payload.password());
        else if (payload.mode() == 1) controller.unlock(player, payload.password());
        sendSnapshot(player, controller);
    }

    private PanelNetwork() {}
}
