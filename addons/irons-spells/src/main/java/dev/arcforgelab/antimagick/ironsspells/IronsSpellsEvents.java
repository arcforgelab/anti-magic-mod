package dev.arcforgelab.antimagick.ironsspells;

import dev.arcforgelab.antimagick.api.SuppressionQueries;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-authoritative cancellation for casts started inside or carried into a dome. */
@EventBusSubscriber(modid = AntiMagickIronsSpells.MOD_ID)
public final class IronsSpellsEvents {
    private static final Map<ServerPlayer, Boolean> ARTIFACT_SYNC = new WeakHashMap<>();

    @SubscribeEvent
    public static void onSpellPreCast(SpellPreCastEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && SuppressionQueries.isProfileActive(player, AntiMagickIronsSpells.SPELLS)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (SuppressionQueries.isProfileActive(player, AntiMagickIronsSpells.SPELLS)
                    && MagicData.getPlayerMagicData(player).isCasting()) {
                Utils.serverSideCancelCast(player, false);
            }
            boolean artifactsSuppressed = SuppressionQueries.isProfileActive(player, AntiMagickIronsSpells.ARTIFACTS);
            if (!Boolean.valueOf(artifactsSuppressed).equals(ARTIFACT_SYNC.put(player, artifactsSuppressed))) {
                PacketDistributor.sendToPlayer(player, new ArtifactSuppressionPayload(artifactsSuppressed));
            }
        }
    }

    /** Removes spell products that are created in, or later cross into, a matching dome. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        if (entity instanceof IMagicSummon summon
                && SuppressionQueries.isProfileActive(entity, AntiMagickIronsSpells.SUMMONS)) {
            summon.onUnSummon();
            return;
        }
        if (AntiMagickIronsSpells.isSpellEntity(entity)
                && SuppressionQueries.isProfileActive(entity, AntiMagickIronsSpells.SPELLS)) {
            entity.discard();
            return;
        }
        if (entity instanceof AbstractSpellCastingMob caster
                && caster.isCasting()
                && SuppressionQueries.isProfileActive(caster, AntiMagickIronsSpells.SPELLS)) {
            caster.cancelCast();
        }
        if (entity instanceof LivingEntity living
                && SuppressionQueries.isProfileActive(living, AntiMagickIronsSpells.MAGIC_EFFECTS)) {
            List<Holder<MobEffect>> effects = living.getActiveEffects().stream()
                    .map(instance -> instance.getEffect())
                    .filter(effect -> isIronSpellsEffect(effect.value()))
                    .toList();
            effects.forEach(living::removeEffect);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!event.getEntity().level().isClientSide
                && isIronSpellsEffect(event.getEffectInstance().getEffect().value())
                && SuppressionQueries.isProfileActive(event.getEntity(), AntiMagickIronsSpells.MAGIC_EFFECTS)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onArcaneDeviceUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide) return;
        var id = BuiltInRegistries.BLOCK.getKey(event.getLevel().getBlockState(event.getPos()).getBlock());
        if (id.getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID)
                && (id.getPath().equals("inscription_table")
                || id.getPath().equals("scroll_forge")
                || id.getPath().equals("arcane_anvil")
                || id.getPath().equals("blood_cauldron"))
                && SuppressionQueries.isProfileActive(player, AntiMagickIronsSpells.ARCANE_DEVICES)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("message.antimagick.suppressed"), true);
        }
    }

    private static boolean isIronSpellsEffect(MobEffect effect) {
        var id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return id != null && id.getNamespace().equals(AntiMagickIronsSpells.TARGET_MOD_ID);
    }

    private IronsSpellsEvents() {}
}
