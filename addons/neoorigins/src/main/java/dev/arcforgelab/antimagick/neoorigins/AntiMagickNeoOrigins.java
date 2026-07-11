package dev.arcforgelab.antimagick.neoorigins;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickNeoOrigins.MOD_ID)
public final class AntiMagickNeoOrigins {
    public static final String MOD_ID = "antimagick_neoorigins";
    public static final ResourceLocation ACTIVE_POWERS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "active_powers");

    public AntiMagickNeoOrigins(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "active_powers", "neoorigins", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY, SuppressionAction.TELEPORT);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "neoorigins", SuppressionAction.ENTITY_SPAWN);
    }
}
