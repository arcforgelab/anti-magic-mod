package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Vanilla-only interception points. Target-mod behaviour belongs in add-ons. */
public final class DomeEvents {
    private static final Map<UUID, List<MobEffectInstance>> SUSPENDED_EFFECTS = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DomeEvents::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onAttackEntity);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onTeleport);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onDimensionTravel);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onProjectileJoin);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onUseTotem);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onEntityTick);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onLivingDeath);
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide) return;
        if (suppressed(SuppressionAction.ITEM_USE, player, event.getItemStack(), null)) {
            event.setCanceled(true);
            notify(player);
        }
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) return;
        if (suppressed(SuppressionAction.ATTACK, player, player.getMainHandItem(), event.getTarget())) {
            event.setCanceled(true);
            notify(player);
        }
    }

    private static void onTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        SuppressionAction action = entity instanceof ServerPlayer ? SuppressionAction.TELEPORT : SuppressionAction.ENTITY_ABILITY;
        if (SuppressionService.isSuppressed(new SuppressionContext(action, level, entity, ItemStack.EMPTY, entity))) event.setCanceled(true);
    }

    private static void onDimensionTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        if (SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.DIMENSION_TRAVEL, level, player, ItemStack.EMPTY, player))) event.setCanceled(true);
    }

    private static void onProjectileJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Projectile projectile)) return;
        Entity owner = projectile.getOwner();
        if (SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.PROJECTILE_SPAWN, level, owner, ItemStack.EMPTY, projectile))) event.setCanceled(true);
    }

    private static void onUseTotem(LivingUseTotemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        if (SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.TOTEM_USE, level, player, event.getTotem(), player))) event.setCanceled(true);
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)) return;
        UUID id = entity.getUUID();
        if (entity.getActiveEffects().isEmpty() && !SUSPENDED_EFFECTS.containsKey(id)) return;
        boolean suppress = SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.EFFECT, level, entity, ItemStack.EMPTY, entity));
        if (suppress) {
            List<MobEffectInstance> suspended = SUSPENDED_EFFECTS.computeIfAbsent(id, ignored -> new ArrayList<>());
            for (MobEffectInstance effect : List.copyOf(entity.getActiveEffects())) {
                suspended.add(new MobEffectInstance(effect));
                entity.removeEffect(effect.getEffect());
            }
        } else {
            List<MobEffectInstance> suspended = SUSPENDED_EFFECTS.remove(id);
            if (suspended != null) suspended.forEach(entity::addEffect);
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        SUSPENDED_EFFECTS.remove(event.getEntity().getUUID());
    }

    private static boolean suppressed(SuppressionAction action, ServerPlayer actor, ItemStack item, Entity subject) {
        return SuppressionService.isSuppressed(new SuppressionContext(action, (ServerLevel) actor.level(), actor, item, subject));
    }

    private static void notify(ServerPlayer player) { player.displayClientMessage(Component.translatable("message.antimagick.suppressed"), true); }
    private DomeEvents() {}
}
