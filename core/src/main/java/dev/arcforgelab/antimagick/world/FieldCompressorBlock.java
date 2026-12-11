package dev.arcforgelab.antimagick.world;

import com.mojang.serialization.MapCodec;
import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModItems;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Sided electrical converter. */
public final class FieldCompressorBlock extends BaseEntityBlock {
    public static final MapCodec<FieldCompressorBlock> CODEC = simpleCodec(FieldCompressorBlock::new);
    public FieldCompressorBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends FieldCompressorBlock> codec() { return CODEC; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FieldCompressorBlockEntity(pos, state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server && placer instanceof Player player) BlockOwnership.recordPlacement(server, pos, player);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModItems.MAINTENANCE_WRENCH.get())) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FieldCompressorBlockEntity module)) return net.minecraft.world.InteractionResult.PASS;
        if (!player.mayBuild() || !level.mayInteract(player, pos) || !module.configurePort(player, hit.getDirection())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.antimagick.maintenance_not_owner"), true);
            return net.minecraft.world.InteractionResult.FAIL;
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.antimagick.converter_port",
                net.minecraft.network.chat.Component.translatable("direction.antimagick." + hit.getDirection().getName()),
                net.minecraft.network.chat.Component.translatable("port.antimagick." + module.port(hit.getDirection()).name().toLowerCase(java.util.Locale.ROOT))), true);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock()) && level instanceof ServerLevel server) BlockOwnership.release(server, pos);
        super.onRemove(state, level, pos, replacement, moved);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FIELD_COMPRESSOR.get(), FieldCompressorBlockEntity::tick);
    }
}
