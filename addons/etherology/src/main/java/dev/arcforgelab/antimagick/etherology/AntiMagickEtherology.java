package dev.arcforgelab.antimagick.etherology;

import dev.arcforgelab.antimagick.api.AddonCategoryRegistrar;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiMagickEtherology.MOD_ID)
public final class AntiMagickEtherology {
    public static final String MOD_ID = "antimagick_etherology";
    public AntiMagickEtherology(IEventBus modBus, ModContainer container) {
        AddonCategoryRegistrar.register(MOD_ID, "wand_abilities", "etherology", SuppressionAction.ITEM_USE, SuppressionAction.ATTACK, SuppressionAction.PROJECTILE_SPAWN, SuppressionAction.ENTITY_ABILITY);
        AddonCategoryRegistrar.register(MOD_ID, "summons", "etherology", SuppressionAction.ENTITY_SPAWN);
    }
}
