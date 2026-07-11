package dev.arcforgelab.antimagick.api;

/** A server-side action that can be denied by an active dome profile. */
public enum SuppressionAction {
    ITEM_USE,
    ATTACK,
    EFFECT,
    TELEPORT,
    DIMENSION_TRAVEL,
    TOTEM_USE,
    ENTITY_ABILITY,
    PROJECTILE_SPAWN,
    BLOCK_USE,
    ENTITY_SPAWN,
    ENTITY_CONVERSION
}
