# Changelog

## 0.2.0

[Installation, migration and tested mod versions](docs/releases/0.2.0.md)

- Added separate Iron's Spells, CC: Tweaked and Origins integrations, updated NeoOrigins active powers and added per-integration server controls.
- Added a verified public release inventory, game tests against real add-on JARs and automated releases.
- Added dedicated textures for observation glass and the author key, plus in-game artwork for every add-on.

### Controller and network

- Reduced held block size and made standalone flux emitters face the player on placement.
- Replaced dark observation glass with clear glass and added a synchronized animated core with converging beams, rotating energy rings and sparks.
- Reworked A.M. OS with pixel icons, six desktop applications, readable text, six wallpapers and five locally saved palettes.
- Added live system monitoring, a one-minute energy graph, graphical owner-only controls, searchable named relays, window movement/resizing/minimize/maximize, keyboard navigation and accessibility settings.
- Added safe public-command completion and recall, clear/copy console actions, full-range FE synchronization and persistent relay names.
- Added zoom, pan, projection switching and node details to the network map.
- Added owner-only account changes and a confirmed account reset that stops the network and revokes sessions.
- Persisted individual block ownership, restricted dismantling and configuration to owners, and blocked piston/explosion ownership bypasses.

- Improved controller inventory transactions and server-side permission checks.
- Fixed survival mining and block drops for every Anti Magick block with an iron pickaxe or better.
- Added a craftable Maintenance Wrench: right-click an owned controller to shut down for maintenance, then Shift-right-click to recover individual blocks. Controller settings, ownership, account and stored energy survive wrench relocation; relays retain energy and require relinking.
- Added owner-only `/shutdown` and made `/stop` stop the entire relay network, including unloaded relays. Stopped shell dismantling no longer triggers a containment failure.
- Added the optional Iron's Spells 'n Spellbooks integration with separate spellcasting, equipment, artifact, summon, portal, arcane-device, and strict effect suppression profiles.
- Iron's Spells equipment suppression preserves ordinary armor, weapon attributes, and mechanical item behaviour such as the Autoloader Crossbow.
- Iron's Spells mob casts and spell entities are suppressed without removing naturally spawned mobs; existing portals and Curios abilities have dedicated controls.

## 0.1.0

- Powered anti-magic generator and linked relay network.
- Profile-based suppression for modded items, effects, teleports, spawn eggs, enchantments, and selected vanilla mechanics.
- Russian and English user interface, custom block textures, crafting recipes, and optional Bonfires integration.
