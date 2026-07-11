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
        sendSnapshot(player, controller, "");
    }

    private static void sendSnapshot(ServerPlayer player, GeneratorBlockEntity controller, String accountMessage) {
        List<RelayMapEntry> relays = DomeNetworkRegistry.relaysFor(player.serverLevel(), controller).stream()
                .map(view -> new RelayMapEntry(view.position(), view.radius(), view.active())).toList();
        PacketDistributor.sendToPlayer(player, new PanelSnapshotPayload(controller.getBlockPos(), controller.hasAccount(), controller.isAuthorized(player), accountMessage, relays));
    }

    static void consoleCommand(IPayloadContext context, ConsoleCommandPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null) return;
        if (!controller.canStart()) {
            PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), false, List.of("A.M. BIOS остановила загрузку: устраните ошибку конструкции или питания.")));
            return;
        }
        if (!controller.isAuthorized(player)) {
            PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), false, List.of("Доступ к контроллеру запрещён.")));
            return;
        }
        ConsoleCommandEngine.Result result = ConsoleCommandEngine.execute(controller, player.serverLevel(), player, payload.command());
        PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), result.success(), result.lines()));
        sendSnapshot(player, controller);
    }

    static void account(IPayloadContext context, AccountPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null) return;
        boolean accepted = payload.mode() == 0
                ? controller.createAccount(player, payload.login(), payload.password())
                : payload.mode() == 1 && controller.authenticate(player, payload.login(), payload.password());
        sendSnapshot(player, controller, accepted ? "Access granted." : "Access denied: check login and password.");
    }

    private PanelNetwork() {}
}
