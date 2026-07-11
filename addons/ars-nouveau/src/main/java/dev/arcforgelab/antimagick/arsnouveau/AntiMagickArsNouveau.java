package dev.arcforgelab.antimagick.arsnouveau;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickArsNouveau.MOD_ID)
public final class AntiMagickArsNouveau {
    public static final String MOD_ID = "antimagick_ars_nouveau";
    public static final ResourceLocation SPELLS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "spells");
    public static final ResourceLocation SUMMONS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "summons");

    public AntiMagickArsNouveau(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "spells", "ars_nouveau", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "ars_nouveau", SuppressionAction.ENTITY_SPAWN);
    }
}
