package dev.arcforgelab.check;

import dev.arcforgelab.antimagick.ironsspells.AntiMagickIronsSpells;
import dev.arcforgelab.antimagick.ironsspells.ArtifactClientState;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.world.DomeNode;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A real network round trip in the standalone testmod client/server pair only. */
@EventBusSubscriber(modid = "antimagick_test")
public final class SessionCheck {
    private record Area(BlockPos center) implements DomeNode {
        public boolean isDomeActive() { return true; }
        public int radius() { return 8; }
        public Set<ResourceLocation> profileIds() { return Set.of(AntiMagickIronsSpells.ARTIFACTS); }
    }
    private static Area area;
    private static int remaining;
    @SubscribeEvent
    public static void finish(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (remaining > 0 && --remaining == 0) event.getServer().halt(false);
    }

    @SubscribeEvent
    public static void serverTick(PlayerTickEvent.Post event) {
        if (!Boolean.getBoolean("antimagick.checkSession") || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount == 120) {
            area = new Area(player.blockPosition());
            DomeNetworkRegistry.add(player.serverLevel(), area);
            System.out.println("Session check field enabled");
        }
        if (player.tickCount == 240 && area != null) {
            DomeNetworkRegistry.remove(player.serverLevel(), area);
            area = null;
            remaining = 100;
            System.out.println("Session check field disabled");
        }
    }

    @EventBusSubscriber(modid = "antimagick_test", value = Dist.CLIENT)
    public static final class Client {
        private static boolean seen;
        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            if (!Boolean.getBoolean("antimagick.checkSession")) return;
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft.player == null) return;
            if (ArtifactClientState.isSuppressed()) seen = true;
            else if (seen) {
                seen = false;
                System.out.println("Session check passed: received artifact suppression and release");
                minecraft.stop();
            }
        }
    }
}
