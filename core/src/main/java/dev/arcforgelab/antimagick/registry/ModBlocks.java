package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.world.GeneratorBlock;
import dev.arcforgelab.antimagick.world.ContainmentFrameBlock;
import dev.arcforgelab.antimagick.world.FieldCompressorBlock;
import dev.arcforgelab.antimagick.world.FluxEmitterBlock;
import dev.arcforgelab.antimagick.world.ObservationGlassBlock;
import dev.arcforgelab.antimagick.world.RelayBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(AntiMagick.MOD_ID);
    public static final DeferredBlock<GeneratorBlock> GENERATOR = REGISTER.registerBlock("generator", GeneratorBlock::new,
            BlockBehaviour.Properties.of().strength(4.5F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<ContainmentFrameBlock> CONTAINMENT_FRAME = REGISTER.registerBlock("containment_frame", ContainmentFrameBlock::new,
            BlockBehaviour.Properties.of().strength(6.0F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<FluxEmitterBlock> FLUX_EMITTER = REGISTER.registerBlock("flux_emitter", FluxEmitterBlock::new,
            BlockBehaviour.Properties.of().strength(5.0F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<ObservationGlassBlock> OBSERVATION_GLASS = REGISTER.registerBlock("observation_glass", ObservationGlassBlock::new,
            BlockBehaviour.Properties.of().strength(3.0F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).noOcclusion());
    public static final DeferredBlock<FieldCompressorBlock> FIELD_COMPRESSOR = REGISTER.registerBlock("field_compressor", FieldCompressorBlock::new,
            BlockBehaviour.Properties.of().strength(4.0F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<RelayBlock> RELAY = REGISTER.registerBlock("relay", RelayBlock::new,
            BlockBehaviour.Properties.of().strength(3.5F).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));

    private ModBlocks() {}
}
