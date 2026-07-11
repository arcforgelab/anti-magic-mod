package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;

/** Deliberately nondescript companion block for the controller's alternate operating mode. */
public final class FieldCompressorBlock extends Block {
    public static final MapCodec<FieldCompressorBlock> CODEC = simpleCodec(FieldCompressorBlock::new);
    public FieldCompressorBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends FieldCompressorBlock> codec() { return CODEC; }
}
