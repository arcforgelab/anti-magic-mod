package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

public final class FluxEmitterBlock extends MultiblockPartBlock {
    public static final MapCodec<FluxEmitterBlock> CODEC = simpleCodec(FluxEmitterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public FluxEmitterBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH)); }
    @Override protected MapCodec<? extends FluxEmitterBlock> codec() { return CODEC; }
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) { builder.add(ModBlockProperties.FORMED, FACING); }
}
