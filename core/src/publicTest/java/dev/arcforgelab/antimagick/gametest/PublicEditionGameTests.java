package dev.arcforgelab.antimagick.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import dev.arcforgelab.antimagick.console.ConsoleCommandEngine;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import dev.arcforgelab.antimagick.world.FieldCompressorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("antimagick")
@PrefixGameTestTemplate(false)
public final class PublicEditionGameTests {
    @GameTest(template = "dismantling_empty")
    public static void publicRejectsPrivateCommandsAndLegacyPower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.GENERATOR.get());
        helper.setBlock(pos.east(), ModBlocks.FIELD_COMPRESSOR.get());
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "public-test"));
        var controller = (GeneratorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var module = (FieldCompressorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos.east()));
        controller.setOwner(player.getUUID());
        module.setOwner(player.getUUID());
        for (String command : new String[]{"/fabricate minecraft:diamond 64", "/auxpower on"}) {
            var result = ConsoleCommandEngine.execute(controller, helper.getLevel(), player, command);
            helper.assertTrue(!result.success() && result.lines().getFirst().startsWith("Неизвестная команда:"), "Public edition must not recognize private commands");
        }
        CompoundTag legacy = new CompoundTag();
        legacy.putUUID("Owner", player.getUUID());
        legacy.putBoolean("Armed", true);
        legacy.putBoolean("Enabled", true);
        legacy.putInt("Energy", 2_000_000);
        module.loadWithComponents(legacy, helper.getLevel().registryAccess());
        module.arm(player);
        module.setEnabled(true);
        FieldCompressorBlockEntity.tick(helper.getLevel(), module.getBlockPos(), module.getBlockState(), module);
        module.supplyController(controller);
        helper.assertTrue(!module.isArmed() && !module.isEnabled() && module.energyStorage().extractEnergy(100_000, false) == 0
                && controller.energyStored() == 0 && controller.auxiliaryModule(false) == null,
                "Old NBT and direct API calls must never activate public auxiliary energy");
        helper.succeed();
    }
}
