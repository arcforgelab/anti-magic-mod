package dev.arcforgelab.antimagick.world;

import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Shared lifecycle for passive multiblock shell components. */
public abstract class MultiblockPartBlock extends Block {
    protected MultiblockPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ModBlockProperties.FORMED, false));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            if (placer instanceof Player player) BlockOwnership.recordPlacement(serverLevel, pos, player);
            MultiblockStructure.tryFormAround(serverLevel, pos);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel && state.getValue(ModBlockProperties.FORMED)) {
            MultiblockStructure.breakPart(serverLevel, pos, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && state.getValue(ModBlockProperties.FORMED) && !state.is(newState.getBlock())) {
            MultiblockStructure.breakPart(serverLevel, pos, null);
        }
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) BlockOwnership.release(serverLevel, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
