package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.item.AuthorKeyItem;
import dev.arcforgelab.antimagick.item.NetworkLinkerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(AntiMagick.MOD_ID);
    public static final DeferredItem<BlockItem> GENERATOR = REGISTER.registerSimpleBlockItem(ModBlocks.GENERATOR);
    public static final DeferredItem<BlockItem> RELAY = REGISTER.registerSimpleBlockItem(ModBlocks.RELAY);
    public static final DeferredItem<AuthorKeyItem> AUTHOR_KEY = REGISTER.registerItem("author_key", AuthorKeyItem::new);
    public static final DeferredItem<NetworkLinkerItem> LINKER = REGISTER.registerItem("linker", NetworkLinkerItem::new);

    private ModItems() {}
}
