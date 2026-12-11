package dev.arcforgelab.antimagick.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;

/** Public energy converter; no auxiliary source exists in this edition. */
public final class FieldCompressorBlockEntity extends AbstractFieldConverterBlockEntity {
    public FieldCompressorBlockEntity(BlockPos pos, BlockState state) { super(pos, state); }
    public boolean isArmed() { return false; }
    public boolean isEnabled() { return false; }
    public boolean arm(Player player) { return false; }
    public void setEnabled(boolean value) {}
    public void supplyController(GeneratorBlockEntity controller) {}
    public static void tick(Level level, BlockPos pos, BlockState state, FieldCompressorBlockEntity module) { module.converterTick(); }
    public CompoundTag saveForRelocation() { return saveWithoutMetadata(level.registryAccess()); }
}
