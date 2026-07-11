package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class ObservationGlassBlock extends MultiblockPartBlock {
    public static final MapCodec<ObservationGlassBlock> CODEC = simpleCodec(ObservationGlassBlock::new);
    public ObservationGlassBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends ObservationGlassBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) { builder.add(ModBlockProperties.FORMED); }
}
