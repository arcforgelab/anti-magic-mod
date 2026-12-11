package dev.arcforgelab.antimagick.runtime;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent stop interlock, including relays whose chunks were unloaded during shutdown. */
public final class DomeNetworkState extends SavedData {
    private static final Factory<DomeNetworkState> FACTORY = new Factory<>(DomeNetworkState::new, DomeNetworkState::load);
    private final Set<UUID> disabled = new HashSet<>();
    private final Map<UUID, UUID> owners = new HashMap<>();

    public static DomeNetworkState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "antimagick_networks");
    }

    public static UUID legacyNetworkId(BlockPos controller) {
        return UUID.nameUUIDFromBytes(("antimagick:legacy:" + controller.asLong()).getBytes(StandardCharsets.UTF_8));
    }

    public boolean isEnabled(UUID networkId) { return networkId != null && !disabled.contains(networkId); }

    public void setEnabled(UUID networkId, boolean enabled) {
        if (enabled ? disabled.remove(networkId) : disabled.add(networkId)) setDirty();
    }

    public void setOwner(UUID networkId, UUID owner) {
        if (owner != null && !owner.equals(owners.put(networkId, owner))) setDirty();
    }

    public UUID ownerOf(UUID networkId) { return owners.get(networkId); }

    private static DomeNetworkState load(CompoundTag tag, HolderLookup.Provider registries) {
        DomeNetworkState state = new DomeNetworkState();
        for (Tag value : tag.getList("DisabledNetworks", Tag.TAG_STRING)) {
            try { state.disabled.add(UUID.fromString(value.getAsString())); }
            catch (IllegalArgumentException ignored) { /* Ignore a malformed entry, preserving other networks. */ }
        }
        for (Tag value : tag.getList("NetworkOwners", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            if (entry.hasUUID("NetworkId") && entry.hasUUID("Owner")) state.owners.put(entry.getUUID("NetworkId"), entry.getUUID("Owner"));
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag networks = new ListTag();
        disabled.forEach(id -> networks.add(StringTag.valueOf(id.toString())));
        tag.put("DisabledNetworks", networks);
        ListTag ownerTags = new ListTag();
        owners.forEach((id, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("NetworkId", id);
            entry.putUUID("Owner", owner);
            ownerTags.add(entry);
        });
        tag.put("NetworkOwners", ownerTags);
        return tag;
    }
}
