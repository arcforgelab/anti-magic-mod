package dev.arcforgelab.antimagick.config;

import java.util.UUID;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntiMagickConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> AUTHOR_UUID;
    public static final ModConfigSpec.BooleanValue ALLOW_OWNERLESS_COMPUTERS;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> DISABLED_INTEGRATIONS;
    public static final ModConfigSpec.IntValue MAX_RADIUS;
    public static final ModConfigSpec.IntValue FE_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("security");
        AUTHOR_UUID = builder.comment("UUID allowed to use an Author Key. Leave empty until the server owner sets it.")
                .define("authorUuid", "");
        builder.pop();
        builder.push("integrations");
        ALLOW_OWNERLESS_COMPUTERS = builder.comment("Allow every attached computer to control unowned controllers. Owned controllers always require opt-in.")
                .define("allowOwnerlessComputers", false);
        DISABLED_INTEGRATIONS = builder.comment("Integration IDs disabled on this server, e.g. antimagick_ars_nouveau or antimagick_cc_tweaked.")
                .defineListAllowEmpty("disabled", java.util.List.of(), () -> "antimagick_ars_nouveau",
                        value -> value instanceof String id && id.matches("antimagick_[a-z0-9_]+"));
        builder.pop();
        builder.push("generator");
        MAX_RADIUS = builder.comment("Hard upper bound for a generator radius.").defineInRange("maxRadius", 1024, 1, 1024);
        FE_PER_TICK = builder.comment("Base FE/t. The generator radius adds to this cost. Each relay consumes 10 FE/t separately.").defineInRange("baseFePerTick", 20, 0, 100000);
        builder.pop();
        SPEC = builder.build();
    }

    public static boolean integrationEnabled(String namespace) {
        return !namespace.startsWith("antimagick_") || !SPEC.isLoaded() || !DISABLED_INTEGRATIONS.get().contains(namespace);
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
