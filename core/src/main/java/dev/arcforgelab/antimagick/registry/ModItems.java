package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.item.AuthorKeyItem;
import dev.arcforgelab.antimagick.item.NetworkLinkerItem;
import dev.arcforgelab.antimagick.item.MaintenanceWrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(AntiMagick.MOD_ID);
    public static final DeferredItem<BlockItem> GENERATOR = REGISTER.registerSimpleBlockItem(ModBlocks.GENERATOR);
    public static final DeferredItem<BlockItem> CONTAINMENT_FRAME = REGISTER.registerSimpleBlockItem(ModBlocks.CONTAINMENT_FRAME);
    public static final DeferredItem<BlockItem> FLUX_EMITTER = REGISTER.registerSimpleBlockItem(ModBlocks.FLUX_EMITTER);
    public static final DeferredItem<BlockItem> OBSERVATION_GLASS = REGISTER.registerSimpleBlockItem(ModBlocks.OBSERVATION_GLASS);
    public static final DeferredItem<BlockItem> FIELD_COMPRESSOR = REGISTER.registerSimpleBlockItem(ModBlocks.FIELD_COMPRESSOR);
    public static final DeferredItem<BlockItem> RELAY = REGISTER.registerSimpleBlockItem(ModBlocks.RELAY);
    public static final DeferredItem<AuthorKeyItem> AUTHOR_KEY = REGISTER.registerItem("author_key", AuthorKeyItem::new);
    public static final DeferredItem<NetworkLinkerItem> LINKER = REGISTER.registerItem("linker", NetworkLinkerItem::new);
    public static final DeferredItem<MaintenanceWrenchItem> MAINTENANCE_WRENCH = REGISTER.registerItem("maintenance_wrench", MaintenanceWrenchItem::new);

    private ModItems() {}
}
