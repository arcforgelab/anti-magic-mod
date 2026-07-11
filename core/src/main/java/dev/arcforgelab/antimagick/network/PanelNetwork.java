package dev.arcforgelab.antimagick.network;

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
        PacketDistributor.sendToPlayer(player, new PanelSnapshotPayload(controller.getBlockPos(), controller.scriptSource(), controller.scriptError(), controller.hasPassword(), controller.isAuthorized(player), relays));
    }

    static void saveScript(IPayloadContext context, SaveScriptPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null) return;
        controller.setScript(player, payload.source());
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
