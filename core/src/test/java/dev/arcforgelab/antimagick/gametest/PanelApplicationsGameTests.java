package dev.arcforgelab.antimagick.gametest;

import com.mojang.authlib.GameProfile;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import dev.arcforgelab.antimagick.network.ConsoleCommandPayload;
import dev.arcforgelab.antimagick.network.PanelNetwork;
import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.PanelTelemetry;
import dev.arcforgelab.antimagick.network.RelayMapEntry;
import dev.arcforgelab.antimagick.network.RenameRelayPayload;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import dev.arcforgelab.antimagick.runtime.CoreProfiles;
import dev.arcforgelab.antimagick.world.GeneratorBlock;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.MultiblockStructure;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Exercises the desktop's measurements and actions through the actual server payload handlers. */
@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class PanelApplicationsGameTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 5);
    private static final BlockPos CONTROLLER = CENTER.offset(0, -1, -2);
    private static final BlockPos RELAY = new BlockPos(10, 1, 4);
    private static final String LOGIN = "panel-test";
    private static final String PASSWORD = "panel-test-password";

    @GameTest(template = "dismantling_empty")
    public static void liveTelemetryTracksRealEnergyCategoriesAndCompleteNetworkLifecycle(GameTestHelper helper) {
        Fixture fixture = fixture(helper);
        PanelSnapshotPayload initial = snapshot(fixture);
        helper.assertTrue(initial.authorized() && initial.owner() && initial.accountConfigured()
                        && initial.accountLogin().equals(LOGIN) && initial.fieldCenter().equals(helper.absolutePos(CENTER)),
                "The authenticated owner must receive its actual account and field location");
        helper.assertTrue(initial.telemetry().energy() == 1_999_999 && initial.telemetry().capacity() == 2_000_000
                        && initial.telemetry().formed() && !initial.telemetry().requested() && !initial.telemetry().maintenance()
                        && initial.telemetry().reason().equals("stopped")
                        && initial.telemetry().maxRadius() == AntiMagickConfig.MAX_RADIUS.get(),
                "Initial monitoring must report the complete real FE reserve and a formed, stopped machine");
        helper.assertTrue(initial.telemetry().categories().stream().map(PanelTelemetry.CategoryState::id).collect(Collectors.toSet())
                        .equals(SuppressionCategoryRegistry.categories().stream().map(category -> category.id()).collect(Collectors.toSet())),
                "The applications must receive every registered suppression category");
        command(fixture, fixture.owner(), "/radius 32");
        command(fixture, fixture.owner(), "/unblock teleport");
        PanelTelemetry changed = snapshot(fixture).telemetry();
        helper.assertTrue(fixture.controller().radius() == 32 && fixture.relay().radius() == 32
                        && changed.costPerTick() == fixture.controller().energyCostPerTick()
                        && !category(changed, CoreProfiles.TELEPORT).enabled()
                        && category(changed, CoreProfiles.TELEPORT).translationKey().equals(SuppressionCategoryRegistry.get(CoreProfiles.TELEPORT).translationKey()),
                "Owner controls must change the authoritative radius, relay configuration, nominal load and selected category");
        command(fixture, fixture.owner(), "/block teleport");
        command(fixture, fixture.owner(), "/start");
        tick(helper, fixture);
        PanelSnapshotPayload running = snapshot(fixture);
        helper.assertTrue(running.telemetry().reason().equals("running") && running.telemetry().requested()
                        && !running.telemetry().maintenance() && category(running.telemetry(), CoreProfiles.TELEPORT).enabled()
                        && running.telemetry().energy() == 1_999_999 - changed.costPerTick(),
                "A real server tick must activate the field and report the FE actually consumed");
        RelayMapEntry relay = running.relays().getFirst();
        helper.assertTrue(relay.position().equals(helper.absolutePos(RELAY)) && relay.active()
                        && relay.status().equals("active") && relay.energy() == 49_990 && relay.radius() == 32,
                "Relay monitoring must include the loaded relay's real reserve, active state and synchronized radius");
        assertSnapshotRoundTrip(helper, running);
        command(fixture, fixture.owner(), "/stop");
        PanelSnapshotPayload stopped = snapshot(fixture);
        helper.assertTrue(stopped.telemetry().reason().equals("stopped") && !stopped.telemetry().requested()
                        && !stopped.relays().getFirst().active() && stopped.relays().getFirst().status().equals("network_stopped"),
                "Stopping from the panel must immediately appear in both controller and remote-emitter monitoring");
        command(fixture, fixture.owner(), "/shutdown");
        helper.assertTrue(snapshot(fixture).telemetry().maintenance() && snapshot(fixture).telemetry().reason().equals("maintenance"),
                "Shutdown must be distinguishable from an ordinary stop in the live applications");
        command(fixture, fixture.owner(), "/start");
        helper.assertTrue(fixture.controller().tryConsumeEnergy(fixture.controller().energyStored()), "Control: drain the actual reserve");
        tick(helper, fixture);
        helper.assertTrue(snapshot(fixture).telemetry().reason().equals("no_energy") && !fixture.controller().isDomeActive(),
                "A requested field without FE must report its actual power failure");
        fixture.controller().clearStructure();
        helper.assertTrue(!snapshot(fixture).telemetry().formed() && snapshot(fixture).telemetry().reason().equals("structure_incomplete"),
                "Loss of the assembly must be distinguishable from missing power");
        helper.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void relayNamesPersistAcrossSaveRelocationAndPayloadRoundTrips(GameTestHelper helper) {
        Fixture fixture = fixture(helper);
        String name = "Северная башня · 01";
        rename(fixture, fixture.owner(), name);
        helper.assertTrue(fixture.relay().customName().equals(name) && snapshot(fixture).relays().getFirst().name().equals(name),
                "Renaming through the real panel gateway must update the relay and its map entry");
        assertSnapshotRoundTrip(helper, snapshot(fixture));
        CompoundTag saved = fixture.relay().saveWithoutMetadata(helper.getLevel().registryAccess());
        RelayBlockEntity restored = new RelayBlockEntity(helper.absolutePos(RELAY), fixture.relay().getBlockState());
        restored.setLevel(helper.getLevel());
        restored.loadCustomOnly(saved, helper.getLevel().registryAccess());
        helper.assertTrue(restored.customName().equals(name) && restored.energyStored() == 50_000
                        && restored.isLinkedTo(fixture.controller()) && restored.canManage(fixture.owner()),
                "Normal world persistence must retain the relay's name, energy, owner and network binding");
        RelayBlockEntity relocated = new RelayBlockEntity(helper.absolutePos(new BlockPos(12, 1, 8)), fixture.relay().getBlockState());
        relocated.setLevel(helper.getLevel());
        relocated.loadCustomOnly(fixture.relay().saveForRelocation(), helper.getLevel().registryAccess());
        helper.assertTrue(relocated.customName().equals(name) && relocated.energyStored() == 50_000
                        && relocated.canManage(fixture.owner()) && !relocated.isLinkedTo(fixture.controller()),
                "A portable relay must retain its name and reserve while requiring an explicit new network link");
        for (String invalid : List.of("x".repeat(65), "line\nbreak", "tab\tname", "zero\u0000name", "hidden\u202Ename", "zero\u200Bwidth")) {
            rename(fixture, fixture.owner(), invalid);
            helper.assertTrue(fixture.relay().customName().equals(name), "Malformed or invisible-control names must be rejected without changing the saved label");
        }
        FakePlayer stranger = player(helper.getLevel(), fixture.controller().getBlockPos(), UUID.randomUUID());
        helper.assertTrue(!fixture.relay().rename(stranger, "Captured") && fixture.relay().customName().equals(name),
                "The relay's own mutation API must independently enforce the persisted owner");
        rename(fixture, fixture.owner(), "");
        helper.assertTrue(fixture.relay().customName().isEmpty() && snapshot(fixture).relays().getFirst().name().isEmpty(),
                "An empty label must reset the custom name through the same authorized gateway");
        helper.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void desktopControlAndRelayRenameRequireTheLiveAuthenticatedOwnerMenu(GameTestHelper helper) {
        Fixture fixture = fixture(helper);
        helper.assertTrue(PanelNetwork.canRenameRelay(fixture.owner(), fixture.controller(), fixture.relay()),
                "Control: the nearby authenticated owner has its correct controller menu open");
        fixture.owner().containerMenu = fixture.owner().inventoryMenu;
        assertDesktopDenied(helper, fixture, fixture.owner());
        fixture.owner().containerMenu = fixture.menu();
        fixture.controller().logout(fixture.owner());
        assertDesktopDenied(helper, fixture, fixture.owner());
        helper.assertTrue(fixture.controller().authenticate(fixture.owner(), LOGIN, PASSWORD), "Control: restore the owner's account session");
        fixture.owner().moveTo(Vec3.atCenterOf(fixture.controller().getBlockPos().east(20)));
        assertDesktopDenied(helper, fixture, fixture.owner());
        fixture.owner().moveTo(Vec3.atCenterOf(fixture.controller().getBlockPos()));
        FakePlayer stranger = player(helper.getLevel(), fixture.controller().getBlockPos(), UUID.randomUUID());
        helper.assertTrue(fixture.controller().authenticate(stranger, LOGIN, PASSWORD), "Control: the other player knows the panel password");
        stranger.containerMenu = new GeneratorMenu(18, stranger.getInventory(), fixture.controller());
        assertDesktopDenied(helper, fixture, stranger);
        ServerLevel otherLevel = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(otherLevel != null, "Control: the server supplies a second dimension");
        FakePlayer otherDimension = player(otherLevel, fixture.controller().getBlockPos(), fixture.owner().getUUID());
        otherDimension.containerMenu = new GeneratorMenu(19, otherDimension.getInventory(), fixture.controller());
        assertDesktopDenied(helper, fixture, otherDimension);
        ConsoleCommandPayload.handle(new ConsoleCommandPayload(fixture.controller().getBlockPos().east(), "/start"), context(fixture.owner()));
        RenameRelayPayload.handle(new RenameRelayPayload(fixture.controller().getBlockPos().east(), fixture.relay().getBlockPos(), "Wrong controller"), context(fixture.owner()));
        helper.assertTrue(!fixture.controller().requestedActive() && fixture.relay().customName().isEmpty(),
                "A payload naming a different controller cannot use an otherwise authorized menu");
        RelayBlockEntity stale = new RelayBlockEntity(fixture.relay().getBlockPos(), fixture.relay().getBlockState());
        stale.setLevel(helper.getLevel());
        stale.loadCustomOnly(fixture.relay().saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(!PanelNetwork.canRenameRelay(fixture.owner(), fixture.controller(), stale),
                "A stale block-entity object with valid saved owner and link data must not pass the live-world gate");
        fixture.relay().setRemoved();
        helper.assertTrue(!PanelNetwork.canRenameRelay(fixture.owner(), fixture.controller(), fixture.relay()),
                "A removed relay must not remain a writable desktop target");
        command(fixture, fixture.owner(), "/start");
        helper.assertTrue(fixture.controller().requestedActive(), "The real nearby authenticated owner must retain control after rejected attempts");
        helper.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void menuEnergySynchronizationPreservesFullReserveAcrossSignedShortBoundaries(GameTestHelper helper) {
        Fixture fixture = fixture(helper);
        GeneratorMenu client = new GeneratorMenu(41, fixture.owner().getInventory());
        fixture.menu().addSlotListener(new ContainerListener() {
            @Override public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {}
            @Override public void dataChanged(AbstractContainerMenu menu, int index, int value) {
                // Vanilla menu data packets transmit each value as a signed short.
                client.setData(index, (short) value);
            }
        });
        for (int reserve : List.of(1_999_999, 65_535, 65_536, 131_071, 2_000_000, 32_768, 0)) {
            int previous = fixture.controller().energyStored();
            if (previous > 0) helper.assertTrue(fixture.controller().tryConsumeEnergy(previous), "Control: reset the reserve between boundary cases");
            charge(helper, fixture.controller(), reserve);
            fixture.menu().broadcastChanges();
            helper.assertTrue(client.energy() == reserve && client.energy() == fixture.controller().energyStored(),
                    "Actual menu data synchronization must retain every FE across low-word sign changes and high-word transitions");
        }
        helper.succeed();
    }

    private static void assertDesktopDenied(GameTestHelper helper, Fixture fixture, FakePlayer player) {
        int energyBefore = fixture.controller().energyStored();
        helper.assertTrue(!PanelNetwork.canRenameRelay(player, fixture.controller(), fixture.relay()),
                "The unauthorized desktop context must fail the production rename gate");
        ConsoleCommandPayload.handle(new ConsoleCommandPayload(fixture.controller().getBlockPos(), "/start"), context(player));
        RenameRelayPayload.handle(new RenameRelayPayload(fixture.controller().getBlockPos(), fixture.relay().getBlockPos(), "Captured"), context(player));
        helper.assertTrue(!fixture.controller().requestedActive() && !fixture.controller().isDomeActive()
                        && fixture.controller().energyStored() == energyBefore && fixture.relay().customName().isEmpty(),
                "Rejected controls must not start the network, spend FE or rename its relay");
    }

    private static void assertSnapshotRoundTrip(GameTestHelper helper, PanelSnapshotPayload snapshot) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            PanelSnapshotPayload.STREAM_CODEC.encode(buffer, snapshot);
            helper.assertTrue(snapshot.equals(PanelSnapshotPayload.STREAM_CODEC.decode(buffer)) && !buffer.isReadable(),
                    "The complete live snapshot, names, states, categories and full FE values must survive actual packet encoding");
        } finally {
            buffer.release();
        }
    }

    private static PanelTelemetry.CategoryState category(PanelTelemetry telemetry, ResourceLocation id) {
        return telemetry.categories().stream().filter(category -> category.id().equals(id)).findFirst().orElseThrow();
    }

    private static PanelSnapshotPayload snapshot(Fixture fixture) { return PanelNetwork.buildSnapshot(fixture.owner(), fixture.controller()); }
    private static void command(Fixture fixture, FakePlayer player, String command) {
        ConsoleCommandPayload.handle(new ConsoleCommandPayload(fixture.controller().getBlockPos(), command), context(player));
    }
    private static void rename(Fixture fixture, FakePlayer player, String name) {
        RenameRelayPayload.handle(new RenameRelayPayload(fixture.controller().getBlockPos(), fixture.relay().getBlockPos(), name), context(player));
    }

    private static IPayloadContext context(FakePlayer player) {
        return (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[] {IPayloadContext.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("player")) return player;
                    throw new AssertionError("Unexpected payload context dependency: " + method.getName());
                });
    }

    private static Fixture fixture(GameTestHelper helper) {
        FakePlayer owner = player(helper.getLevel(), helper.absolutePos(CONTROLLER), UUID.randomUUID());
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && y == 0 && z == 0) continue;
            int nonZero = (x == 0 ? 0 : 1) + (y == 0 ? 0 : 1) + (z == 0 ? 0 : 1);
            Block block = nonZero == 1 ? ModBlocks.FLUX_EMITTER.get() : ModBlocks.CONTAINMENT_FRAME.get();
            BlockPos position = CENTER.offset(x, y, z);
            helper.setBlock(position, block);
            BlockOwnership.claim(helper.getLevel(), helper.absolutePos(position), owner.getUUID());
        }
        helper.setBlock(CENTER.north(), ModBlocks.OBSERVATION_GLASS.get());
        MultiblockStructure.tryFormAround(helper.getLevel(), helper.absolutePos(CENTER.north()));
        helper.setBlock(CONTROLLER, ModBlocks.GENERATOR.get().defaultBlockState().setValue(GeneratorBlock.FACING, Direction.SOUTH));
        GeneratorBlockEntity controller = (GeneratorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(CONTROLLER));
        BlockOwnership.claim(helper.getLevel(), controller.getBlockPos(), owner.getUUID());
        controller.setOwner(owner.getUUID());
        controller.onLoad();
        controller.tryAttachStructure();
        controller.setRadius(3);
        charge(helper, controller, 1_999_999);
        helper.assertTrue(controller.isStructureReady() && controller.createAccount(owner, LOGIN, PASSWORD),
                "Control: the fixture provides a formed, charged controller with a real owner account");
        GeneratorMenu menu = new GeneratorMenu(17, owner.getInventory(), controller);
        owner.containerMenu = menu;
        helper.setBlock(RELAY, ModBlocks.RELAY.get());
        helper.setBlock(RELAY.east(), Blocks.REDSTONE_BLOCK);
        RelayBlockEntity relay = (RelayBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(RELAY));
        relay.setOwner(owner.getUUID());
        BlockOwnership.claim(helper.getLevel(), relay.getBlockPos(), owner.getUUID());
        relay.onLoad();
        helper.assertTrue(relay.linkTo(controller) && relay.energyStorage().receiveEnergy(50_000, false) == 50_000,
                "Control: a loaded owned relay is linked and supplied with its own real FE reserve");
        return new Fixture(controller, relay, owner, menu);
    }

    private static FakePlayer player(ServerLevel level, BlockPos position, UUID id) {
        FakePlayer player = new FakePlayer(level, new GameProfile(id, "panel-test"));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(position));
        return player;
    }

    private static void charge(GameTestHelper helper, GeneratorBlockEntity controller, int target) {
        while (controller.energyStored() < target) {
            helper.assertTrue(controller.energyStorage().receiveEnergy(target - controller.energyStored(), false) > 0,
                    "Control: charge the controller to the requested exact FE reserve");
        }
        helper.assertTrue(controller.energyStored() == target, "Control: the reserve matches the intended test case");
    }

    private static void tick(GameTestHelper helper, Fixture fixture) {
        GeneratorBlockEntity.tick(helper.getLevel(), fixture.controller().getBlockPos(), fixture.controller().getBlockState(), fixture.controller());
        RelayBlockEntity.tick(helper.getLevel(), fixture.relay().getBlockPos(), fixture.relay().getBlockState(), fixture.relay());
    }

    private record Fixture(GeneratorBlockEntity controller, RelayBlockEntity relay, FakePlayer owner, GeneratorMenu menu) {}
    private PanelApplicationsGameTests() {}
}
