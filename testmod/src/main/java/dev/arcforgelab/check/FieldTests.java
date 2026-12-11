package dev.arcforgelab.check;

import com.mojang.authlib.GameProfile;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dev.arcforgelab.antimagick.api.SuppressionCategoryRegistry;
import dev.arcforgelab.antimagick.computer.FieldPeripheral;
import dev.arcforgelab.antimagick.config.AntiMagickConfig;
import dev.arcforgelab.antimagick.console.ConsoleCommandEngine;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.runtime.BlockOwnership;
import dev.arcforgelab.antimagick.runtime.DomeNetworkRegistry;
import dev.arcforgelab.antimagick.world.*;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.PortalManager;
import io.redspace.ironsspellbooks.entity.spells.portal.PortalData;
import io.redspace.ironsspellbooks.entity.spells.portal.PortalPos;
import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

@GameTestHolder("antimagick_test")
@PrefixGameTestTemplate(false)
public final class FieldTests {
    private static ResourceLocation iron(String path) { return ResourceLocation.fromNamespaceAndPath("irons_spellbooks", path); }
    private static ItemStack item(String path) { return new ItemStack(BuiltInRegistries.ITEM.get(iron(path))); }

    private static final class Field implements DomeNode, AutoCloseable {
        final ServerLevel level;
        final BlockPos center;
        final FakePlayer player;
        final Set<ResourceLocation> profiles = new HashSet<>();

        Field(GameTestHelper helper) {
            level = helper.getLevel();
            center = helper.absolutePos(new BlockPos(4, 2, 4));
            player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "FieldCheck"));
            player.setPos(center.getCenter());
            DomeNetworkRegistry.add(level, this);
        }

        void select(String... ids) {
            profiles.clear();
            for (String id : ids) {
                var key = ResourceLocation.parse(id.contains(":") ? id : "antimagick_irons_spells:" + id);
                if (SuppressionCategoryRegistry.get(key) == null) throw new AssertionError("Unregistered " + key);
                profiles.add(key);
            }
            DomeNetworkRegistry.markDirty(level);
        }
        @Override public boolean isDomeActive() { return true; }
        @Override public BlockPos center() { return center; }
        @Override public int radius() { return 3; }
        @Override public Set<ResourceLocation> profileIds() { return profiles; }
        @Override public void close() { DomeNetworkRegistry.remove(level, this); }
    }

    @GameTest(template = "dismantling_empty")
    public static void castsAndBoundary(GameTestHelper h) {
        try (var f = new Field(h)) {
            var spell = SpellRegistry.FIREBOLT_SPELL.get();
            var data = MagicData.getPlayerMagicData(f.player);
            data.setMana(100);
            for (var source : List.of(CastSource.SPELLBOOK, CastSource.SCROLL, CastSource.SWORD)) {
                f.select("spells");
                h.assertTrue(!spell.attemptInitiateCast(item("scroll"), 1, f.level, f.player, source, true, "mainhand")
                        && !data.isCasting() && data.getMana() == 100, "Cast must fail without mana loss " + source);
                f.select();
                h.assertTrue(spell.attemptInitiateCast(item("scroll"), 1, f.level, f.player, source, true, "mainhand")
                        && data.isCasting(), "Allowed control " + source);
                f.select("spells");
                NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(f.player));
                h.assertTrue(!data.isCasting(), "Crossing must cancel " + source);
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void entitiesAndEffects(GameTestHelper h) {
        try (var f = new Field(h)) {
            var orb = EntityRegistry.OMINOUS_FIRE_ORB.get().create(f.level);
            var natural = EntityRegistry.NECROMANCER.get().create(f.level);
            var summon = EntityRegistry.SUMMONED_VEX.get().create(f.level);
            for (var entity : List.of(orb, natural, summon)) entity.setPos(f.center.getCenter());
            f.select("spells", "summons");
            h.assertTrue(!f.level.addFreshEntity(orb) && !f.level.addFreshEntity(summon), "Spell and summon must be denied");
            h.assertTrue(f.level.addFreshEntity(natural), "Natural mob must remain");
            natural.initiateCastSpell(SpellRegistry.FIREBOLT_SPELL.get(), 1);
            h.assertTrue(!natural.isCasting() && natural.isAlive(), "Caster remains without casting");
            var fortify = BuiltInRegistries.MOB_EFFECT.getHolder(iron("fortify")).orElseThrow();
            h.assertTrue(natural.addEffect(new MobEffectInstance(fortify, 100)), "Effect allowed by default");
            f.select("magic_effects");
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.EntityTickEvent.Pre(natural));
            h.assertTrue(!natural.hasEffect(fortify) && !natural.addEffect(new MobEffectInstance(fortify, 100))
                    && natural.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100)), "Strict effect scope");
            natural.discard();
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void linkedPortal(GameTestHelper h) {
        try (var f = new Field(h)) {
            var portal = EntityRegistry.PORTAL.get().create(f.level);
            portal.setPos(f.center.getCenter());
            var data = new PortalData();
            data.portalEntityId1 = portal.getUUID();
            data.portalEntityId2 = UUID.randomUUID();
            var manager = PortalManager.INSTANCE;
            manager.addPortalData(portal.getUUID(), data);
            f.select("spells");
            h.assertTrue(manager.canUsePortal(portal, f.player), "Spell profile must allow portal");
            f.select("portal_travel");
            h.assertTrue(!manager.canUsePortal(portal, f.player), "Blocked traveler");
            f.player.setPos(f.center.east(6).getCenter());
            h.assertTrue(!manager.canUsePortal(portal, f.player), "Blocked endpoint");
            portal.setPos(f.center.east(6).getCenter());
            data.globalPos1 = PortalPos.of(f.level.dimension(), portal.position(), 0);
            data.globalPos2 = PortalPos.of(f.level.dimension(), f.center.getCenter(), 0);
            h.assertTrue(!manager.canUsePortal(portal, f.player), "Destination inside field");
            var traveler = net.minecraft.world.entity.EntityType.COW.create(f.level);
            traveler.setPos(portal.position());
            portal.setPortalConnected();
            h.assertTrue(f.level.addFreshEntity(traveler), "Missing traveler");
            try {
                for (int tick = 0; tick < 30; tick++) portal.checkForEntitiesToTeleport();
                h.assertTrue(traveler.position().distanceTo(portal.position()) < 1, "Protected destination");
                f.select();
                h.assertTrue(manager.canUsePortal(portal, f.player) && !portal.isRemoved(), "Portal must recover");
                for (int tick = 0; tick < 30; tick++) portal.checkForEntitiesToTeleport();
                h.assertTrue(traveler.position().distanceTo(f.center.getCenter()) < 1, "Real portal crossing after release");
            } finally {
                traveler.discard();
                manager.removePortalData(portal.getUUID());
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void deviceInteractions(GameTestHelper h) {
        try (var f = new Field(h)) {
            var pos = f.center.below();
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            for (String name : List.of("inscription_table", "scroll_forge", "arcane_anvil", "blood_cauldron", "alchemist_cauldron")) {
                var block = BuiltInRegistries.BLOCK.getOptional(iron(name)).orElseThrow();
                f.level.setBlockAndUpdate(pos, block.defaultBlockState());
                for (boolean on : new boolean[]{true, false}) {
                    if (on) f.select("arcane_devices"); else f.select();
                    var event = new PlayerInteractEvent.RightClickBlock(f.player, InteractionHand.MAIN_HAND, pos, hit);
                    NeoForge.EVENT_BUS.post(event);
                    h.assertTrue(event.isCanceled() == (on && !name.equals("alchemist_cauldron")), "Wrong interaction " + name);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void equipment(GameTestHelper h) {
        try (var f = new Field(h)) {
            var player = f.player;
            var armor = item("wizard_chestplate");
            double base = player.getAttributeValue(AttributeRegistry.MAX_MANA);
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            armor.forEachModifier(EquipmentSlot.CHEST, (key, mod) -> {
                var instance = player.getAttribute(key);
                if (instance != null && !instance.hasModifier(mod.id())) instance.addTransientModifier(mod);
            });
            double physical = player.getAttributeValue(Attributes.ARMOR);
            double magic = player.getAttributeValue(AttributeRegistry.MAX_MANA);
            h.assertTrue(physical > 0 && magic > base, "Control armor must grant armor and mana");
            f.select("equipment_passives");
            h.assertTrue(player.getAttributeValue(AttributeRegistry.MAX_MANA) == base
                    && player.getAttributeValue(Attributes.ARMOR) == physical, "Only magic modifiers should vanish");
            f.select();
            h.assertTrue(player.getAttributeValue(AttributeRegistry.MAX_MANA) == magic, "Bonus must recover");
            double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (var slot : List.of(EquipmentSlot.FEET, EquipmentSlot.MAINHAND)) {
                var stack = item(slot == EquipmentSlot.FEET ? "speed_boots" : "ice_staff");
                player.setItemSlot(slot, stack);
                stack.forEachModifier(slot, (key, mod) -> {
                    var instance = player.getAttribute(key);
                    if (instance != null) instance.addOrReplacePermanentModifier(mod);
                });
            }
            double boots = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            double staff = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            h.assertTrue(boots > speed && staff > attack, "Ordinary modifiers must exist");
            f.select("equipment_passives");
            h.assertTrue(boots == player.getAttributeValue(Attributes.MOVEMENT_SPEED)
                    && staff == player.getAttributeValue(Attributes.ATTACK_DAMAGE), "Keep ordinary modifiers");
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void curios(GameTestHelper h) {
        try (var f = new Field(h)) {
            var inv = CuriosApi.getCuriosInventory(f.player).orElseThrow();
            for (String name : List.of("mana_ring", "poisonward_ring", "frostward_ring", "fireward_ring",
                    "expulsion_ring", "lurker_ring", "betrayer_signet", "wicked_bone_ring", "teleportation_amulet",
                    "invisibility_ring", "visibility_ring", "concentration_amulet", "emerald_stoneplate_ring", "affinity_ring")) {
                var stack = item(name);
                var ring = (CurioBaseItem) stack.getItem();
                inv.setEquippedCurio(name.endsWith("_amulet") ? "necklace" : "ring", 0, stack);
                h.assertTrue(ring.isEquippedBy(f.player), "Curio control " + name);
                f.select("artifacts");
                h.assertTrue(!ring.isEquippedBy(f.player), "Equipped passive must be disabled " + name);
                f.select();
                h.assertTrue(ring.isEquippedBy(f.player), "Must recover without re-equipping " + name);
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void ordinaryItemMechanics(GameTestHelper h) {
        try (var f = new Field(h)) {
            int control = -1;
            for (boolean suppressed : new boolean[]{false,true}) {
                if (suppressed) f.select("spells", "artifacts", "equipment_passives", "summons", "portal_travel", "arcane_devices", "magic_effects");
                var crossbow = item("autoloader_crossbow");
                var arrows = new ItemStack(Items.ARROW, 4);
                f.player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
                f.player.setItemInHand(InteractionHand.OFF_HAND, arrows);
                var event = new PlayerInteractEvent.RightClickItem(f.player, InteractionHand.MAIN_HAND);
                NeoForge.EVENT_BUS.post(event);
                h.assertTrue(!event.isCanceled(), "Ordinary use must remain available");
                crossbow.use(f.level, f.player, InteractionHand.MAIN_HAND);
                for (int cycle = 0; cycle < 2; cycle++) {
                    int ticks = 0;
                    while (!CrossbowItem.isCharged(crossbow) && ticks < 100) {
                        crossbow.inventoryTick(f.level, f.player, 0, true);
                        ticks++;
                    }
                    if (control == -1) control = ticks;
                    h.assertTrue(CrossbowItem.isCharged(crossbow) && ticks == control && arrows.getCount() == 3 - cycle,
                            "Load and reload must consume one arrow at the normal rate");
                    crossbow.use(f.level, f.player, InteractionHand.MAIN_HAND);
                    h.assertTrue(!CrossbowItem.isCharged(crossbow), "Firing must discharge");
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void computerAccess(GameTestHelper h) throws LuaException {
        var pos = h.absolutePos(new BlockPos(4, 1, 3));
        var level = h.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Controller"));
        owner.setPos(pos.getCenter());
        level.setBlockAndUpdate(pos, ModBlocks.GENERATOR.get().defaultBlockState().setValue(GeneratorBlock.FACING, Direction.SOUTH));
        var controller = (GeneratorBlockEntity) level.getBlockEntity(pos);
        var peripheral = (FieldPeripheral) level.getCapability(PeripheralCapability.get(), pos, Direction.NORTH);
        h.assertTrue(peripheral != null && peripheral.getType().equals("antimagick_controller"), "Missing peripheral");
        denied(h, peripheral::getStatus);
        try {
            AntiMagickConfig.ALLOW_OWNERLESS_COMPUTERS.set(true);
            peripheral.setRadius(4);
            denied(h, peripheral::start);
            controller.setOwner(owner.getUUID());
            denied(h, peripheral::getStatus);
        } finally {
            AntiMagickConfig.ALLOW_OWNERLESS_COMPUTERS.set(false);
        }
        var center = pos.south(2).above();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int sum = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (sum == 0) continue;
            var where = center.offset(x,y,z);
            var block = where.equals(center.north()) ? ModBlocks.OBSERVATION_GLASS.get()
                    : sum == 1 ? ModBlocks.FLUX_EMITTER.get() : ModBlocks.CONTAINMENT_FRAME.get();
            level.setBlockAndUpdate(where, block.defaultBlockState());
            BlockOwnership.claim(level, where, owner.getUUID());
        }
        MultiblockStructure.tryFormAround(level, center.north());
        controller.tryAttachStructure();
        controller.energyStorage().receiveEnergy(5000, false);
        h.assertTrue(!controller.setComputerAccess(owner,true), "Authentication required");
        h.assertTrue(controller.createAccount(owner,"operator","testing-only-123"), "Owner account");
        h.assertTrue(ConsoleCommandEngine.execute(controller,level,owner,"/computer on").success(), "Enable");
        try {
            AntiMagickConfig.DISABLED_INTEGRATIONS.set(List.of("antimagick_cc_tweaked", "antimagick_irons_spells"));
            denied(h, peripheral::getStatus);
            h.assertTrue(SuppressionCategoryRegistry.get(ResourceLocation.parse("antimagick_irons_spells:spells")) == null,
                    "Disabled add-on must not advertise categories");
        } finally {
            AntiMagickConfig.DISABLED_INTEGRATIONS.set(List.of());
        }
        peripheral.setRadius(3);
        denied(h, () -> peripheral.setRadius(-1));
        denied(h, () -> peripheral.setRadius(3.5));
        denied(h, () -> peripheral.setCategory("missing:bad",true));
        peripheral.setCategory("teleport",true);
        peripheral.start();
        h.assertTrue(controller.requestedActive() && peripheral.getStatus().get("radius").equals(3)
                && peripheral.getCategories().get("antimagick:teleport"), "Control through actual capability");
        peripheral.stop();
        h.assertTrue(!controller.requestedActive(), "Stopped");
        h.assertTrue(ConsoleCommandEngine.execute(controller,level,owner,"/computer off").success(), "Revoke");
        denied(h, peripheral::start);
        controller.setComputerAccess(owner,true);
        controller.shutdownForMaintenance();
        denied(h, peripheral::start);
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void boundaryEntities(GameTestHelper h) {
        try (var f = new Field(h)) {
            for (var type : List.of(EntityRegistry.SPECTRAL_STEED.get(), EntityRegistry.SUMMONED_VEX.get(),
                    EntityRegistry.SUMMONED_ZOMBIE.get(), EntityRegistry.SUMMONED_SKELETON.get(),
                    EntityRegistry.SUMMONED_POLAR_BEAR.get(), EntityRegistry.SUMMONED_SWORD.get(),
                    EntityRegistry.SUMMONED_CLAYMORE.get(), EntityRegistry.SUMMONED_RAPIER.get(),
                    EntityRegistry.UNDEAD_RIFT.get(), EntityRegistry.FIREBOLT_PROJECTILE.get())) {
                f.select(type == EntityRegistry.FIREBOLT_PROJECTILE.get() ? "spells" : "summons");
                var denied = type.create(f.level);
                denied.setPos(f.center.getCenter());
                h.assertTrue(!f.level.addFreshEntity(denied), "Must block spawn " + type);
                var moving = type.create(f.level);
                moving.setPos(f.center.east(5).getCenter());
                h.assertTrue(f.level.addFreshEntity(moving), "Control outside " + type);
                moving.setPos(f.center.getCenter());
                NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.EntityTickEvent.Pre(moving));
                h.assertTrue(!moving.isAlive(), "Must remove on entry " + type);
                moving.discard();
            }
            f.select("spells", "summons");
            var spear = EntityRegistry.THROWN_SPEAR.get().create(f.level);
            spear.setPos(f.center.getCenter());
            h.assertTrue(f.level.addFreshEntity(spear), "Ordinary thrown item must remain");
            spear.discard();
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void artifactUse(GameTestHelper h) {
        try (var f = new Field(h)) {
            for (String id : List.of("staff_of_the_nines", "twilight_gale")) {
                h.assertTrue(!item(id).isEmpty(), "Missing item " + id);
                f.player.setItemInHand(InteractionHand.MAIN_HAND, item(id));
                for (String profile : List.of("artifacts", "spells")) {
                    f.select(profile);
                    var event = new PlayerInteractEvent.RightClickItem(f.player, InteractionHand.MAIN_HAND);
                    NeoForge.EVENT_BUS.post(event);
                    h.assertTrue(event.isCanceled() == (profile.equals("artifacts") && id.equals("staff_of_the_nines")),
                            "Unexpected item result " + profile + " " + id);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "dismantling_empty")
    public static void originPowerHooks(GameTestHelper h) throws Exception {
        String fixture = System.getProperty("antimagick.fixture");
        String target = switch (fixture) {
            case "neo" -> "com.cyberday1.neoorigins.network.NeoOriginsNetwork";
            case "legacy" -> "io.github.apace100.apoli.networking.ModPacketsC2S";
            default -> "com.iafenvoy.origins.network.ServerNetworkHandler";
        };
        var hooks = Arrays.stream(Class.forName(target).getDeclaredMethods())
                .filter(m -> m.getName().contains("antimagick$")).toList();
        h.assertTrue(hooks.size() >= (fixture.equals("neo") ? 3 : 1), "Missing hooks on " + target);
        try (var f = new Field(h)) {
            var api = net.neoforged.neoforge.network.handling.IPayloadContext.class;
            var ctx = java.lang.reflect.Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "player" -> f.player;
                        case "enqueueWork" -> {
                            ((Runnable) args[0]).run();
                            yield java.util.concurrent.CompletableFuture.completedFuture(null);
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            for (var hook : hooks) {
                hook.setAccessible(true);
                for (boolean blocked : new boolean[]{true, false}) {
                    if (blocked) f.select(fixture.equals("neo") ? "antimagick_neoorigins:active_powers" : "antimagick_origins:active_powers");
                    else f.select();
                    if (hook.getName().contains("antimagick$toggle")) {
                        var ci = new org.spongepowered.asm.mixin.injection.callback.CallbackInfo("power", true);
                        hook.invoke(null, null, ctx, ci);
                        h.assertTrue(ci.isCancelled() == blocked, "Wrong toggle decision");
                    } else {
                        boolean[] ran = { false };
                        hook.invoke(null, ctx, (Runnable) () -> ran[0] = true);
                        h.assertTrue(ran[0] != blocked, "Wrong decision " + hook.getName());
                    }
                }
            }
        }
        h.succeed();
    }

    @FunctionalInterface interface Operation { void run() throws LuaException; }
    private static void denied(GameTestHelper h, Operation call) {
        try { call.run(); h.fail("Expected access or input rejection"); }
        catch (LuaException expected) { /* No commands are executed on a denied call. */ }
    }
}
