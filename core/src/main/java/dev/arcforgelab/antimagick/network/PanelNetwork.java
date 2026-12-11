package dev.arcforgelab.antimagick.network;

import dev.arcforgelab.antimagick.console.ConsoleCommandEngine;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class PanelNetwork {
    public static void sendSnapshot(ServerPlayer player, GeneratorBlockEntity controller) {
        sendSnapshot(player, controller, "");
    }

    private static void sendSnapshot(ServerPlayer player, GeneratorBlockEntity controller, String accountMessage) {
        PacketDistributor.sendToPlayer(player, buildSnapshot(player, controller, accountMessage));
    }

    public static PanelSnapshotPayload buildSnapshot(ServerPlayer player, GeneratorBlockEntity controller) {
        return buildSnapshot(player, controller, "");
    }

    private static PanelSnapshotPayload buildSnapshot(ServerPlayer player, GeneratorBlockEntity controller, String accountMessage) {
        List<RelayMapEntry> relays = DomeNetworkRegistry.relaysFor(player.serverLevel(), controller).stream()
                .limit(256).map(view -> new RelayMapEntry(view.position(), view.radius(), view.active(), view.name(), view.status(), view.energy())).toList();
        List<PanelTelemetry.CategoryState> categories = SuppressionCategoryRegistry.categories().stream().limit(512)
                .map(category -> new PanelTelemetry.CategoryState(category.id(), category.translationKey(), controller.hasProfile(category.id()))).toList();
        PanelTelemetry telemetry = new PanelTelemetry(controller.energyStored(), controller.energyCapacity(), controller.energyCostPerTick(),
                controller.requestedActive(), controller.isMaintenanceMode(), controller.isStructureReady(), controller.operationalStatus(),
                AntiMagickConfig.MAX_RADIUS.get(), categories);
        return new PanelSnapshotPayload(controller.getBlockPos(), controller.hasAccount(), controller.isAuthorized(player), accountMessage, relays,
                controller.isOwner(player.getUUID()), controller.accountLogin(player), controller.structureCenter(), telemetry);
    }

    public static boolean canRenameRelay(ServerPlayer player, GeneratorBlockEntity controller, RelayBlockEntity relay) {
        if (!(player.containerMenu instanceof GeneratorMenu menu) || controller == null || relay == null
                || menu.controllerAt(controller.getBlockPos()) != controller || !menu.stillValid(player)
                || controller.isRemoved() || controller.getLevel() != player.level() || !controller.isStructureReady()
                || !controller.isOwner(player.getUUID()) || !controller.isAuthorized(player)
                || relay.getLevel() != player.level() || relay.isRemoved()
                || !player.serverLevel().hasChunkAt(relay.getBlockPos())) return false;
        return player.serverLevel().getBlockEntity(relay.getBlockPos()) == relay
                && relay.isLinkedTo(controller) && relay.canManage(player);
    }

    public static void renameRelay(IPayloadContext context, RenameRelayPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null || !player.serverLevel().hasChunkAt(payload.relay())) return;
        if (!(player.serverLevel().getBlockEntity(payload.relay()) instanceof RelayBlockEntity relay)) return;
        boolean accepted = canRenameRelay(player, controller, relay) && relay.rename(player, payload.name());
        if (!menu.stillValid(player) || controller.getLevel() != player.level()) return;
        PacketDistributor.sendToPlayer(player, new ConsoleResponsePayload(payload.controller(), accepted,
                List.of(accepted ? "Имя ретранслятора сохранено." : "Изменение имени недоступно.")));
        sendSnapshot(player, controller);
    }

    static void consoleCommand(IPayloadContext context, ConsoleCommandPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null || !menu.stillValid(player) || controller.getLevel() != player.level()) return;
        if (!controller.isStructureReady()) {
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
        if (controller == null || !menu.stillValid(player) || controller.getLevel() != player.level()) return;
        boolean accepted = payload.mode() == 0
                ? controller.createAccount(player, payload.login(), payload.password())
                : payload.mode() == 1 && controller.authenticate(player, payload.login(), payload.password());
        sendSnapshot(player, controller, accepted ? "Access granted." : "Access denied: check login and password.");
    }

    static void accountSettings(IPayloadContext context, AccountSettingsPayload payload) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof GeneratorMenu menu)) return;
        GeneratorBlockEntity controller = menu.controllerAt(payload.controller());
        if (controller == null || !menu.stillValid(player) || controller.getLevel() != player.level()) return;
        boolean accepted = payload.mode() == 0
                ? controller.changeCredentials(player, payload.currentPassword(), payload.newLogin(), payload.newPassword())
                : payload.mode() == 1 && controller.resetAccount(player);
        sendSnapshot(player, controller, accepted ? "Настройки учётной записи сохранены." : "Изменение отклонено: проверьте права и данные.");
    }

    private PanelNetwork() {}
}
