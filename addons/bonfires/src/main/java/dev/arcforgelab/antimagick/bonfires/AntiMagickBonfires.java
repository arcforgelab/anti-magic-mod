package dev.arcforgelab.antimagick.bonfires;

import dev.arcforgelab.antimagick.api.SuppressionProfile;
import dev.arcforgelab.antimagick.api.SuppressionProfileRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickBonfires.MOD_ID)
public final class AntiMagickBonfires {
    public static final String MOD_ID = "antimagick_bonfires";
    public static final ResourceLocation BONFIRE_TRAVEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "bonfire_travel");

    public AntiMagickBonfires(IEventBus modBus, ModContainer container) {
        SuppressionProfileRegistry.register(new SuppressionProfile(BONFIRE_TRAVEL, "profile.antimagick_bonfires.bonfire_travel"), context -> false);
    }
}
