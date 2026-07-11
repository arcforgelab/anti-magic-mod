package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class FluxEmitterBlock extends MultiblockPartBlock {
    public static final MapCodec<FluxEmitterBlock> CODEC = simpleCodec(FluxEmitterBlock::new);
    public FluxEmitterBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends FluxEmitterBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) { builder.add(ModBlockProperties.FORMED); }
}
