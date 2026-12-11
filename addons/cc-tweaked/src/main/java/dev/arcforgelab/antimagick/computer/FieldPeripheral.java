package dev.arcforgelab.antimagick.computer;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Recheck the live controller on every call, including calls on a retained Lua handle. */
public final class FieldPeripheral implements IPeripheral {
    private final GeneratorBlockEntity controller;

    private FieldPeripheral(GeneratorBlockEntity controller) { this.controller = controller; }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), ModBlockEntities.GENERATOR.get(),
                (controller, side) -> new FieldPeripheral(controller));
    }

    @Override public String getType() { return "antimagick_controller"; }
    @Override public boolean equals(IPeripheral other) {
        return other instanceof FieldPeripheral that && controller == that.controller;
    }

    private void requireAccess() throws LuaException {
        if (!(controller.getLevel() instanceof ServerLevel level) || controller.isRemoved()
                || !level.hasChunkAt(controller.getBlockPos()) || level.getBlockEntity(controller.getBlockPos()) != controller
                || !controller.allowsComputerAccess()) throw new LuaException("Controller access denied");
    }

    @LuaFunction(mainThread = true)
    public final Map<String, Object> getStatus() throws LuaException {
        requireAccess();
        return Map.of("state", controller.operationalStatus(), "radius", controller.radius(),
                "energy", controller.energyStored(), "capacity", controller.energyCapacity(),
                "cost", controller.energyCostPerTick(), "active", controller.isDomeActive());
    }

    @LuaFunction(mainThread = true)
    public final Map<String, Boolean> getCategories() throws LuaException {
        requireAccess();
        var result = new LinkedHashMap<String, Boolean>();
        for (var category : SuppressionCategoryRegistry.categories()) {
            result.put(category.id().toString(), controller.hasProfile(category.id()));
        }
        return result;
    }

    @LuaFunction(mainThread = true)
    public final void setRadius(double radius) throws LuaException {
        requireAccess();
        if (!Double.isFinite(radius) || radius != Math.rint(radius) || radius < 1 || radius > AntiMagickConfig.MAX_RADIUS.get())
            throw new LuaException("Radius must be a whole number in the server range");
        controller.setRadius((int) radius);
    }

    @LuaFunction(mainThread = true)
    public final void setCategory(String category, boolean blocked) throws LuaException {
        requireAccess();
        var id = ResourceLocation.tryParse(category.contains(":") ? category : "antimagick:" + category);
        if (id == null || SuppressionCategoryRegistry.get(id) == null) throw new LuaException("Unknown category");
        controller.setCategory(id, blocked);
    }

    @LuaFunction(mainThread = true)
    public final void start() throws LuaException {
        requireAccess();
        if (!controller.canStart()) throw new LuaException("Check structure and power");
        controller.setRequestedActive(true);
    }

    @LuaFunction(mainThread = true)
    public final void stop() throws LuaException {
        requireAccess();
        controller.setRequestedActive(false);
    }
}
