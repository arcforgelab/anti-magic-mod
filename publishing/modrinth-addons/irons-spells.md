# Anti Magick: Iron's Spells 'n Spellbooks

## Project

- Name: `Anti Magick: Iron's Spells 'n Spellbooks`
- Slug: `anti-magick-irons-spells`
- Summary:

```text
Optional Anti Magick integration for Iron's spells, equipment, artifacts, summons, portals, devices, and effects.
```

## Description

~~~~md
# Anti Magick: Iron's Spells 'n Spellbooks

Optional compatibility add-on for Anti Magick and Iron's Spells 'n Spellbooks.

Seven independent categories suppress player and mob spells, magic equipment bonuses, Curios artifacts, summons, portal travel, arcane devices, and—optionally—all Iron's Spells effects. Ordinary armor, weapon attacks, mechanical item functions, natural mobs, world generation, and alchemy remain available unless their specific strict category is selected.

## Requirements

- Anti Magick Core 0.2.0
- Iron's Spells 'n Spellbooks 3.16.4
- The target mod's normal dependencies, including Curios API and GeckoLib
- Minecraft Java Edition 1.21.1
- NeoForge 21.1.268
- Required on both client and server

## Categories

```text
/block antimagick_irons_spells:spells
/block antimagick_irons_spells:equipment_passives
/block antimagick_irons_spells:artifacts
/block antimagick_irons_spells:summons
/block antimagick_irons_spells:portal_travel
/block antimagick_irons_spells:arcane_devices
/block antimagick_irons_spells:magic_effects
```

`magic_effects` is intentionally strict: it also removes an Iron's Spells effect obtained from an elixir because the effect no longer retains its source.
~~~~

## Version

Tested with Iron's Spells ’n Spellbooks 3.16.4 on NeoForge 21.1.268.

- File: `antimagick_irons_spells-0.2.0.jar`
- Title: `Anti Magick: Iron's Spells 'n Spellbooks 0.2.0`
- Required dependencies: `Anti Magick`, `Iron's Spells 'n Spellbooks`
- Changelog:

```md
- Initial Iron's Spells 'n Spellbooks integration release.
- Adds independent controls for spells, magic equipment, artifacts, summons, portals, arcane devices, and strict magic effects.
- Preserves ordinary combat, mechanical weapon behaviour, natural mobs, world generation, and alchemy by default.
```
