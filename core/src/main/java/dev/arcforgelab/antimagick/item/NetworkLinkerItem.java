package dev.arcforgelab.antimagick.item;

import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.RelayBlockEntity;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class NetworkLinkerItem extends Item {
    private static final Map<UUID, BlockPos> SELECTED_GENERATORS = new ConcurrentHashMap<>();
    public NetworkLinkerItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        BlockPos pos = context.getClickedPos();
        if (context.getLevel().getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
            if (generator.isOwner(player.getUUID())) {
                if (!generator.isStructureReady()) {
                    player.displayClientMessage(Component.translatable("message.antimagick.structure_required"), true);
                    return InteractionResult.FAIL;
                }
                SELECTED_GENERATORS.put(player.getUUID(), pos);
                player.displayClientMessage(Component.literal("Generator selected."), true);
                return InteractionResult.SUCCESS;
            }
        }
        if (context.getLevel().getBlockEntity(pos) instanceof RelayBlockEntity relay) {
            BlockPos generatorPos = SELECTED_GENERATORS.get(player.getUUID());
            if (generatorPos != null && context.getLevel().getBlockEntity(generatorPos) instanceof GeneratorBlockEntity generator && generator.isOwner(player.getUUID()) && relay.canManage(player) && relay.linkTo(generator)) {
                player.displayClientMessage(Component.translatable("message.antimagick.linked"), true);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
}
