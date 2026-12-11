package dev.arcforgelab.antimagick.config;

import java.util.UUID;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntiMagickConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> AUTHOR_UUID;
    public static final ModConfigSpec.IntValue MAX_RADIUS;
    public static final ModConfigSpec.IntValue FE_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("security");
        AUTHOR_UUID = builder.comment("UUID allowed to use an Author Key. Leave empty until the server owner sets it.")
                .define("authorUuid", "");
        builder.pop();
        builder.push("generator");
        MAX_RADIUS = builder.comment("Hard upper bound for a generator radius.").defineInRange("maxRadius", 1024, 1, 1024);
        FE_PER_TICK = builder.comment("Base FE/t. The generator radius adds to this cost; each relay consumes 10 FE/t separately.").defineInRange("baseFePerTick", 20, 0, 100000);
        builder.pop();
        SPEC = builder.build();
    }

    public static boolean isDeveloper(UUID playerId) {
        if (playerId == null) return false;
        String configured = AUTHOR_UUID.get().trim();
        if (configured.isEmpty()) return false;
        try { return UUID.fromString(configured).equals(playerId); }
        catch (IllegalArgumentException ignored) { return false; }
    }

    private AntiMagickConfig() {}
}
