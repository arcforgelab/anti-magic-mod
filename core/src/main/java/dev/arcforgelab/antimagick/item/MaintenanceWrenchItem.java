package dev.arcforgelab.antimagick.item;

import dev.arcforgelab.antimagick.registry.ModBlockEntities;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.MultiblockPartBlock;
import dev.arcforgelab.antimagick.world.MultiblockStructure;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import java.util.List;

/** Owner-operated shutdown and one-block recovery without resetting a controller's settings. */
public final class MaintenanceWrenchItem extends Item {
    public MaintenanceWrenchItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.antimagick.maintenance_wrench.hint"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        if (!isServiceBlock(state)) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.FAIL;
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!BlockOwnership.canManage(level, pos, player)) return fail(player, "message.antimagick.maintenance_not_owner");
        GeneratorBlockEntity controller = controllerAt(level, pos, state, blockEntity);
        if (controller != null && !controller.isOwner(player.getUUID())
                || blockEntity instanceof RelayBlockEntity relay && !relay.canManage(player)) {
            return fail(player, "message.antimagick.maintenance_not_owner");
        }
        if (!player.isShiftKeyDown()) {
            if (blockEntity instanceof FieldCompressorBlockEntity module) {
                if (!module.arm(player)) {
                    if (!module.configurePort(player, context.getClickedFace())) return fail(player, "message.antimagick.maintenance_not_owner");
                    player.displayClientMessage(Component.translatable("message.antimagick.converter_port",
                            Component.translatable("direction.antimagick." + context.getClickedFace().getName()),
                            Component.translatable("port.antimagick." + module.port(context.getClickedFace()).name().toLowerCase(java.util.Locale.ROOT))), true);
                } else player.displayClientMessage(Component.literal("Настройка сохранена."), true);
                return InteractionResult.SUCCESS;
            }
            if (blockEntity instanceof GeneratorBlockEntity generator) {
                generator.shutdownForMaintenance();
                player.displayClientMessage(Component.translatable("message.antimagick.maintenance_ready"), true);
                return InteractionResult.SUCCESS;
            }
            return fail(player, "message.antimagick.wrench_hint");
        }
        if (controller != null && !controller.isMaintenanceMode()) return fail(player, "message.antimagick.shutdown_required");
        if (blockEntity instanceof RelayBlockEntity relay && relay.isDomeActive()) return fail(player, "message.antimagick.relay_stop_required");

        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) return InteractionResult.FAIL;
        ItemStack recovered = new ItemStack(state.getBlock());
        if (blockEntity instanceof GeneratorBlockEntity generator) {
            BlockItem.setBlockEntityData(recovered, ModBlockEntities.GENERATOR.get(), generator.saveForRelocation());
        } else if (blockEntity instanceof RelayBlockEntity relay) {
            BlockItem.setBlockEntityData(recovered, ModBlockEntities.RELAY.get(), relay.saveForRelocation());
        } else if (blockEntity instanceof FieldCompressorBlockEntity module) {
            BlockItem.setBlockEntityData(recovered, ModBlockEntities.FIELD_COMPRESSOR.get(), module.saveForRelocation());
        }
        if (!level.destroyBlock(pos, false, player)) return InteractionResult.FAIL;
        player.getInventory().add(recovered);
        if (!recovered.isEmpty()) player.drop(recovered, false);
        return InteractionResult.SUCCESS;
    }

    private static GeneratorBlockEntity controllerAt(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (blockEntity instanceof GeneratorBlockEntity generator) return generator;
        if (state.getBlock() instanceof MultiblockPartBlock) return MultiblockStructure.controllerForPart(level, pos);
        if (state.is(ModBlocks.FIELD_COMPRESSOR.get())) {
            GeneratorBlockEntity stoppedController = null;
            for (Direction direction : Direction.values()) {
                if (level.getBlockEntity(pos.relative(direction)) instanceof GeneratorBlockEntity generator
                        && generator.ownerId() != null && generator.ownerId().equals(BlockOwnership.ownerOf(level, pos))) {
                    if (!generator.isMaintenanceMode()) return generator;
                    stoppedController = generator;
                }
            }
            return stoppedController;
        }
        return null;
    }

    private static boolean isServiceBlock(BlockState state) {
        return state.is(ModBlocks.GENERATOR.get()) || state.is(ModBlocks.RELAY.get())
                || state.is(ModBlocks.FIELD_COMPRESSOR.get()) || state.getBlock() instanceof MultiblockPartBlock;
    }

    private static InteractionResult fail(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return InteractionResult.FAIL;
    }
}
