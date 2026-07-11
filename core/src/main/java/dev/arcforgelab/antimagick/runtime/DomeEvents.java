package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionAction;
import dev.arcforgelab.antimagick.api.SuppressionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Vanilla-only interception points. Target-mod behaviour belongs in add-ons. */
public final class DomeEvents {
    public static void register() {
        NeoForge.EVENT_BUS.addListener(DomeEvents::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onItemPickup);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onLeftClickBlock);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onAttackEntity);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onTeleport);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onDimensionTravel);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onProjectileJoin);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onEntityConversion);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onEffectApplicable);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onStruckByLightning);
        NeoForge.EVENT_BUS.addListener(DomeEvents::onUseTotem);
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

    private static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel)) return;
        if (event.getItemEntity().getItem().isEnchanted() && SuppressionService.isProfileActive(player, CoreProfiles.ENCHANTMENTS)) {
            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
            notify(player);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide) return;
        ItemStack block = new ItemStack(event.getLevel().getBlockState(event.getPos()).getBlock());
        if (suppressed(SuppressionAction.BLOCK_USE, player, block, null)
                || suppressed(SuppressionAction.ITEM_USE, player, event.getItemStack(), null)) {
            event.setCanceled(true);
            notify(player);
        }
    }

    private static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide) return;
        if (suppressed(SuppressionAction.ATTACK, player, event.getItemStack(), null)) {
            event.setCanceled(true);
            notify(player);
        }
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide) return;
        if (suppressed(SuppressionAction.ITEM_USE, player, event.getItemStack(), event.getTarget())) {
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

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getEntity() instanceof Projectile) return;
        Entity entity = event.getEntity();
        if (SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.ENTITY_SPAWN, level, null, ItemStack.EMPTY, entity))) event.setCanceled(true);
    }

    private static void onEntityConversion(LivingConversionEvent.Pre event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        Entity outcome = event.getOutcome().create(level);
        if (outcome != null && SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.ENTITY_CONVERSION, level, event.getEntity(), ItemStack.EMPTY, outcome))) {
            event.setCanceled(true);
            event.setConversionTimer(Integer.MAX_VALUE);
        }
    }

    private static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) return;
        var effect = event.getEffectInstance().getEffect();
        if (effect.is(CategoryTags.ANOMALOUS_EFFECTS)
                && SuppressionService.isProfileActive(event.getEntity(), CoreProfiles.ANOMALOUS_EFFECTS)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static void onStruckByLightning(EntityStruckByLightningEvent event) {
        Entity entity = event.getEntity();
        if (entity.getType().is(CategoryTags.LIGHTNING_TRANSMUTATIONS) && SuppressionService.isProfileActive(entity, CoreProfiles.WORLD_TRANSMUTATIONS)) event.setCanceled(true);
    }

    private static void onLivingDamage(LivingDamageEvent.Pre event) {
        Entity attacker = attacker(event.getSource().getEntity());
        if (attacker instanceof LivingEntity living && !(attacker instanceof ServerPlayer) && living.getMainHandItem().isEnchanted()
                && SuppressionService.isProfileActive(living, CoreProfiles.ENCHANTMENTS)) event.setNewDamage(0.0F);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof ServerPlayer) && hasEnchantedArmor(victim) && SuppressionService.isProfileActive(victim, CoreProfiles.ENCHANTMENTS)) {
            event.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (container, reduction) -> 0.0F);
        }
    }

    private static Entity attacker(Entity entity) { return entity instanceof Projectile projectile ? projectile.getOwner() : entity; }
    private static boolean hasEnchantedArmor(LivingEntity entity) {
        for (ItemStack stack : entity.getArmorSlots()) if (stack.isEnchanted()) return true;
        return false;
    }

    private static void onUseTotem(LivingUseTotemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        if (SuppressionService.isSuppressed(new SuppressionContext(SuppressionAction.TOTEM_USE, level, player, event.getTotem(), player))) event.setCanceled(true);
    }

    private static boolean suppressed(SuppressionAction action, ServerPlayer actor, ItemStack item, Entity subject) {
        return SuppressionService.isSuppressed(new SuppressionContext(action, (ServerLevel) actor.level(), actor, item, subject));
    }

    private static void notify(ServerPlayer player) { player.displayClientMessage(Component.translatable("message.antimagick.suppressed"), true); }
    private DomeEvents() {}
}
