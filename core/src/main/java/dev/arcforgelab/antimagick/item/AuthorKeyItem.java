package dev.arcforgelab.antimagick.item;

import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import java.util.UUID;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;

public final class AuthorKeyItem extends Item {
    public AuthorKeyItem(Properties properties) { super(properties.stacksTo(1)); }
    public boolean grantsAccess(Player player, ItemStack stack) {
        try { return !AntiMagickConfig.AUTHOR_UUID.get().isBlank() && UUID.fromString(AntiMagickConfig.AUTHOR_UUID.get()).equals(player.getUUID()); }
        catch (IllegalArgumentException ignored) { return false; }
    }
}
