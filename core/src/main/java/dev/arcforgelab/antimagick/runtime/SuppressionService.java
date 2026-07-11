package dev.arcforgelab.antimagick.runtime;

import dev.arcforgelab.antimagick.api.SuppressionContext;
import dev.arcforgelab.antimagick.api.SuppressionProfileRegistry;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Resolves active profile IDs and delegates their decisions to Core or add-on rules. */
public final class SuppressionService {
    public static boolean isSuppressed(SuppressionContext context) {
        for (ResourceLocation profile : activeProfiles(context)) {
            if (SuppressionProfileRegistry.suppresses(profile, context)) return true;
        }
        return false;
    }

    public static boolean isProfileActive(Entity entity, ResourceLocation profile) {
        return entity != null && DomeNetworkRegistry.profileIdsAt(entity).contains(profile);
    }

    private static Set<ResourceLocation> activeProfiles(SuppressionContext context) {
        Set<ResourceLocation> actorProfiles = context.actor() == null ? Set.of() : DomeNetworkRegistry.profileIdsAt(context.actor());
        if (context.subject() == null || context.subject() == context.actor()) return actorProfiles;
        Set<ResourceLocation> subjectProfiles = DomeNetworkRegistry.profileIdsAt(context.subject());
        if (actorProfiles.isEmpty()) return subjectProfiles;
        if (subjectProfiles.isEmpty()) return actorProfiles;
        Set<ResourceLocation> profiles = new HashSet<>(actorProfiles);
        profiles.addAll(subjectProfiles);
        return profiles;
    }

    private SuppressionService() {}
}
