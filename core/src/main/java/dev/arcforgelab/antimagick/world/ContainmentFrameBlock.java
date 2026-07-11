package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class ContainmentFrameBlock extends MultiblockPartBlock {
    public static final MapCodec<ContainmentFrameBlock> CODEC = simpleCodec(ContainmentFrameBlock::new);
    public ContainmentFrameBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends ContainmentFrameBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) { builder.add(ModBlockProperties.FORMED); }
}
