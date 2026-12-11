package dev.arcforgelab.antimagick.ironsspells;

import dev.arcforgelab.antimagick.api.CategoryContents;
import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionCategory;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(AntiMagickIronsSpells.MOD_ID)
public final class AntiMagickIronsSpells {
    public static final String MOD_ID = "antimagick_irons_spells";
    public static final String TARGET_MOD_ID = "irons_spellbooks";
    public static final ResourceLocation SPELLS = id("spells");
    public static final ResourceLocation EQUIPMENT_PASSIVES = id("equipment_passives");
    public static final ResourceLocation ARTIFACTS = id("artifacts");
    public static final ResourceLocation SUMMONS = id("summons");
    public static final ResourceLocation PORTAL_TRAVEL = id("portal_travel");
    public static final ResourceLocation ARCANE_DEVICES = id("arcane_devices");
    public static final ResourceLocation MAGIC_EFFECTS = id("magic_effects");

    private static final Set<String> ARCANE_DEVICE_IDS = Set.of(
            "inscription_table", "scroll_forge", "arcane_anvil", "blood_cauldron");

    public AntiMagickIronsSpells(IEventBus modBus, ModContainer container) {
        register(SPELLS);
        register(EQUIPMENT_PASSIVES);
        register(ARTIFACTS);
        register(SUMMONS);
        register(PORTAL_TRAVEL);
        register(ARCANE_DEVICES);
        register(MAGIC_EFFECTS);
        modBus.addListener(AntiMagickIronsSpells::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(ArtifactSuppressionPayload.TYPE,
                ArtifactSuppressionPayload.STREAM_CODEC, ArtifactSuppressionPayload::handle);
    }

    private static void register(ResourceLocation id) {
        SuppressionCategoryRegistry.register(
                new SuppressionCategory(id, "category." + id.getNamespace() + "." + id.getPath(), CategoryContents.empty()),
                context -> {
                    if (id.equals(SPELLS)) {
                        return (context.action() == SuppressionAction.PROJECTILE_SPAWN
                                || context.action() == SuppressionAction.ENTITY_SPAWN)
                                && isSpellEntity(context.subject());
                    }
                    if (id.equals(SUMMONS)) {
                        return context.action() == SuppressionAction.ENTITY_SPAWN
                                && context.subject() instanceof IMagicSummon;
                    }
                    if (id.equals(ARTIFACTS)) {
                        return context.action() == SuppressionAction.ITEM_USE
                                && itemPath(context.item()).equals("staff_of_the_nines");
                    }
                    if (id.equals(ARCANE_DEVICES)) {
                        return context.action() == SuppressionAction.BLOCK_USE
                                && ARCANE_DEVICE_IDS.contains(itemPath(context.item()));
                    }
                    return false;
                });
    }

    public static boolean isSpellEntity(Entity entity) {
        if (entity == null || entity instanceof IMagicSummon || !isTargetEntity(entity)) return false;
        if (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("ominous_fire_orb")) return true;
        String className = entity.getClass().getName();
        return className.startsWith("io.redspace.ironsspellbooks.entity.spells.")
                && !className.endsWith(".portal.PortalEntity")
                && !className.endsWith(".thrown_spear.ThrownSpear");
    }

    private static boolean isTargetEntity(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(TARGET_MOD_ID);
    }

    private static String itemPath(ItemStack stack) {
        if (stack.isEmpty()) return "";
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(TARGET_MOD_ID) ? id.getPath() : "";
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
