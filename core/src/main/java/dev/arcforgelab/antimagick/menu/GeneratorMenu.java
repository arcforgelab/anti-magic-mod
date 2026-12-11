package dev.arcforgelab.antimagick.menu;

import dev.arcforgelab.antimagick.api.SuppressionProfile;
import dev.arcforgelab.antimagick.api.SuppressionProfileRegistry;
import dev.arcforgelab.antimagick.registry.ModMenus;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.network.PanelNetwork;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

/** The profile mask follows the registry's deterministic resource-location order. */
public final class GeneratorMenu extends AbstractContainerMenu {
    public static final int RADIUS_DOWN = 1;
    public static final int RADIUS_UP = 2;
    public static final int TOGGLE_RUN = 3;
    public static final int PROFILE_BASE = 100;
    private final int[] clientData = new int[7];
    private GeneratorBlockEntity generator;
    private final ServerPlayer viewer;
    private long lastSnapshotTick = Long.MIN_VALUE;

    public GeneratorMenu(int containerId, Inventory inventory) {
        super(ModMenus.GENERATOR.get(), containerId);
        viewer = inventory.player instanceof ServerPlayer player ? player : null;
        for (int index = 0; index < clientData.length; index++) {
            final int dataIndex = index;
            addDataSlot(new DataSlot() {
                @Override public int get() { return generator == null ? clientData[dataIndex] : serverValue(dataIndex); }
                @Override public void set(int value) { clientData[dataIndex] = value; }
            });
        }
    }

    public GeneratorMenu(int containerId, Inventory inventory, GeneratorBlockEntity generator) { this(containerId, inventory); this.generator = generator; }

    private int serverValue(int index) {
        return switch (index) {
            case 0 -> generator.radius();
            case 1 -> generator.energyStored() & 0xFFFF;
            case 2 -> generator.isDomeActive() ? 1 : 0;
            case 3 -> profileMask();
            case 4 -> generator.isStructureReady() ? 1 : 0;
            case 5 -> generator.canBootPanel() ? 1 : 0;
            case 6 -> generator.energyStored() >>> 16;
            default -> 0;
        };
    }

    private int profileMask() {
        int mask = 0;
        List<SuppressionProfile> profiles = SuppressionProfileRegistry.profiles();
        for (int index = 0; index < Math.min(31, profiles.size()); index++) if (generator.hasProfile(profiles.get(index).id())) mask |= 1 << index;
        return mask;
    }

    public int radius() { return clientData[0]; }
    public int energy() { return generator == null ? (clientData[6] & 0xFFFF) << 16 | clientData[1] & 0xFFFF : generator.energyStored(); }
    public boolean active() { return clientData[2] != 0; }
    public boolean formed() { return clientData[4] != 0; }
    public boolean canStart() { return clientData[5] != 0; }
    public List<SuppressionProfile> profiles() { return SuppressionProfileRegistry.profiles(); }
    public boolean enabled(SuppressionProfile profile) { int index = profiles().indexOf(profile); return index >= 0 && index < 31 && (clientData[3] & (1 << index)) != 0; }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (generator == null || viewer == null || viewer.containerMenu != this || !stillValid(viewer)
                || generator.getLevel() != viewer.level()) return;
        long now = viewer.serverLevel().getGameTime();
        if (lastSnapshotTick == Long.MIN_VALUE || now < lastSnapshotTick || now - lastSnapshotTick >= 20) {
            lastSnapshotTick = now;
            PanelNetwork.sendSnapshot(viewer, generator);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (generator == null || !generator.isAuthorized(player) || !generator.isOwner(player.getUUID())) return false;
        if (id == RADIUS_DOWN) generator.setRadius(generator.radius() - 16);
        else if (id == RADIUS_UP) generator.setRadius(generator.radius() + 16);
        else if (id == TOGGLE_RUN) generator.toggleRequestedActive();
        else if (id >= PROFILE_BASE && id < PROFILE_BASE + Math.min(31, profiles().size())) generator.toggleProfile(profiles().get(id - PROFILE_BASE).id());
        else return false;
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public void removed(Player player) { super.removed(player); if (generator != null) generator.logout(player); }
    public GeneratorBlockEntity controllerAt(net.minecraft.core.BlockPos position) { return generator != null && generator.getBlockPos().equals(position) ? generator : null; }
    @Override public boolean stillValid(Player player) { return generator == null || !generator.isRemoved() && player.distanceToSqr(generator.getBlockPos().getCenter()) <= 64.0D; }
}
