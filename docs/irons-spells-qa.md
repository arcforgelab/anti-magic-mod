# Iron's Spells integration QA

Test with Minecraft 1.21.1, NeoForge 21.1.x, Anti Magick Core 0.1.3 and add-on 0.1.2,
and Iron's Spells 'n Spellbooks 3.16.2. Install the target mod's normal runtime
dependencies on both the client and dedicated server.

Enable the balanced profile set on a powered controller whose dome covers the test area:

```text
/block antimagick_irons_spells:spells
/block antimagick_irons_spells:equipment_passives
/block antimagick_irons_spells:artifacts
/block antimagick_irons_spells:summons
/block antimagick_irons_spells:portal_travel
/start
```

## Spellcasting

1. Inside the dome, attempt a spell from a spellbook, scroll, weapon, and an
   armor-imbued quick-cast slot.
2. Confirm that no spell effect or projectile is created and no mana is spent.
3. Start a spell outside the dome and cross its boundary before the cast ends.
4. Confirm that the in-progress cast is canceled without adding a cooldown.
5. Disable only `spells` and confirm that casting works again.
6. Spawn a wizard or spellcasting boss inside the dome. Confirm that ordinary
   movement and melee continue but spell initiation is denied.
7. Fire a magic projectile outside the dome toward it. Confirm that the
   projectile is discarded after crossing the boundary.
8. Exercise the Fire Boss's direct abilities, including Ominous Fire Orb, and
   confirm their magical entities are denied while the boss remains alive.

## Equipment passives

1. Record the player's attributes without Iron's Spells equipment.
2. Equip school armor and hold a staff outside the dome; confirm their mana,
   spell-power, or other advertised magic bonuses are present.
3. Enter the dome and confirm those Iron's Spells modifiers no longer affect the
   effective attribute values.
4. Confirm that armor points, toughness, weapon attack damage, and attack speed
   provided as ordinary item stats remain active.
5. Leave the dome and confirm the magic bonuses return without re-equipping.
6. Disable only `equipment_passives` and repeat the attribute comparison.
7. Confirm that Boots of Speed retain their ordinary movement-speed modifier.

## Artifacts and Curios

1. Equip attribute curios and compare mana/spell attributes outside and inside
   the dome. Confirm only the curio contributions disappear.
2. Test Expulsion, Lurker, Betrayer, Wicked Bone, Teleportation, Invisibility,
   Visibility, Fireward, Frostward, Poisonward, Concentration, Emerald
   Stoneplate, and Affinity items in their relevant scenarios.
3. Confirm their passive effects do not proc inside the dome and return after
   leaving it without re-equipping.
4. Use Staff of the Nines inside the dome. Confirm its ray, magic damage,
   particles, sound, camera shake, and recoil do not execute.
5. Disable only `artifacts` and confirm the same items work while other enabled
   categories remain suppressed.

## Summons and natural mobs

1. Attempt Spectral Steed, Vex, Zombie, Skeleton, Polar Bear, summoned weapon,
   and Undead Rift creation inside the dome.
2. Confirm no summon remains, then create each outside and lead/move it across
   the boundary. Confirm it is removed on entry.
3. Spawn each natural Iron's Spells mob inside the dome and confirm it is not
   removed merely because `summons` is enabled.

## Portal travel

1. Create and connect an Iron's Spells portal outside the dome, then arrange
   for one endpoint or the traveler to be inside the active area.
2. Confirm `portal_travel` prevents the crossing without destroying either
   endpoint.
3. Disable only `portal_travel` and confirm the existing portal works again.

## Arcane devices

Enable `antimagick_irons_spells:arcane_devices`. Confirm Inscription Table,
Scroll Forge, Arcane Anvil, and Blood Cauldron cannot be opened/used inside the
dome. Confirm Alchemist Cauldron, storage, decorative blocks, and ordinary
crafting remain usable.

## Strict magic effects

1. Without `magic_effects`, apply an Iron's Spells effect outside the dome and
   enter it. Confirm the effect remains; this is the alchemy-compatible mode.
2. Enable `antimagick_irons_spells:magic_effects`. Confirm existing Iron's
   Spells effects are removed on entry and new ones cannot be applied.
3. Confirm vanilla potion effects and effects from other namespaces remain.
4. Confirm an Iron's Spells effect from an elixir is also removed and document
   this intentional strict-mode limitation.

## Mechanical item behaviour

1. Load, fire, and automatically reload the Autoloader Crossbow inside the dome.
2. Confirm that projectile consumption, reload timing, and ordinary damage match
   the same crossbow outside the dome.
3. Throw Twilight Gale and confirm the spear action works while its embedded
   Volt Strike remains subject to `spells`.
4. Confirm ordinary melee attacks still work for magic swords and staffs.

Repeat all scenarios on a dedicated server with a separate client. Review both
`latest.log` files for mixin injection failures and classloading errors.

## Runtime smoke test record

The 0.1.2 development build was launched on a NeoForge 21.1.214 dedicated
server with Iron's Spells `1.21.1-3.16.2`, Curios 9.5.1, GeckoLib 4.7.5.1,
Player Animator 2.0.1 and Iron's Lib 2.1.0. A separate development client
loaded the same mod set, connected to the server and completed the Iron's
Spells config sync.

The following server-authoritative checks passed inside an active test dome:

- an Ominous Fire Orb spell entity was removed by `spells`;
- a newly applied Iron's Spells `fortify` effect was rejected by
  `magic_effects`;
- a vanilla Strength effect on the same entity remained active;
- a natural Necromancer remained alive with `summons` enabled;
- an existing Iron's Spells portal remained present when only `spells` applied;
- Inscription Table registration and placement loaded without a classloading
  or mixin failure.

Both client and server logs were checked for failed mixin applications,
injection errors and missing add-on classes; none were present. The remaining
cast-input, Curios-equipment, portal-crossing and block-interaction cases above
still require the corresponding player actions and should remain release
acceptance checks.
