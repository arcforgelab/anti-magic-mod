package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.menu.GeneratorMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create(Registries.MENU, AntiMagick.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<GeneratorMenu>> GENERATOR = REGISTER.register("generator",
            () -> new MenuType<>(GeneratorMenu::new, FeatureFlags.DEFAULT_FLAGS));
    private ModMenus() {}
}
