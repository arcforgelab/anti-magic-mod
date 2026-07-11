package dev.arcforgelab.antimagick.registry;

import dev.arcforgelab.antimagick.AntiMagick;
import dev.arcforgelab.antimagick.world.GeneratorBlock;
import dev.arcforgelab.antimagick.world.RelayBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(AntiMagick.MOD_ID);
    public static final DeferredBlock<GeneratorBlock> GENERATOR = REGISTER.registerBlock("generator", GeneratorBlock::new,
            BlockBehaviour.Properties.of().strength(4.5F).requiresCorrectToolForDrops());
    public static final DeferredBlock<RelayBlock> RELAY = REGISTER.registerBlock("relay", RelayBlock::new,
            BlockBehaviour.Properties.of().strength(3.5F).requiresCorrectToolForDrops());

    private ModBlocks() {}
}
