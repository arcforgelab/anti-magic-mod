package dev.arcforgelab.antimagick.bomd;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickBomd.MOD_ID)
public final class AntiMagickBomd {
    public static final String MOD_ID = "antimagick_bomd";
    public static final ResourceLocation SUMMONS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "summons");
    public AntiMagickBomd(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "supernatural_boss_actions", "bosses_of_mass_destruction", SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY, SuppressionAction.TELEPORT);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "bosses_of_mass_destruction", SuppressionAction.ENTITY_SPAWN);
    }
}
