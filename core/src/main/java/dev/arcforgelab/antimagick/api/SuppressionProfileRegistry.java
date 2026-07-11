package dev.arcforgelab.antimagick.api;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/**
 * Public extension point for target-mod add-ons. Register profiles during mod construction.
 * Registration is server-safe and the GUI derives a deterministic ID order from this registry.
 */
public final class SuppressionProfileRegistry {
    private static final Map<ResourceLocation, Entry> ENTRIES = new ConcurrentHashMap<>();

    public static void register(SuppressionProfile profile, SuppressionRule rule) {
        Entry previous = ENTRIES.putIfAbsent(profile.id(), new Entry(profile, rule));
        if (previous != null) throw new IllegalStateException("Suppression profile already registered: " + profile.id());
    }

    public static List<SuppressionProfile> profiles() {
        return ENTRIES.values().stream().map(Entry::profile)
                .sorted(Comparator.comparing(profile -> profile.id().toString())).toList();
    }

    public static boolean suppresses(ResourceLocation id, SuppressionContext context) {
        Entry entry = ENTRIES.get(id);
        return entry != null && entry.rule().suppresses(context);
    }

    private record Entry(SuppressionProfile profile, SuppressionRule rule) {}
    private SuppressionProfileRegistry() {}
}
