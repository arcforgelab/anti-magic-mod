# Modrinth Add-on Publishing

Each file in this directory is a ready-to-use publication card for one optional Anti Magick add-on.

## Common Version Settings

- Version number: `0.1.2`
- Version type: `Release`
- Minecraft version: `1.21.1`
- Loader: `NeoForge`
- Environment: `Client and server` -> `Required on both`
- License: `MIT`
- Categories: `Utility`, `Game Mechanics`
- Source: `https://github.com/arcforgelab/anti-magic-mod`
- Wiki: `https://github.com/arcforgelab/anti-magic-mod/wiki/Аддоны-и-разработка`

Every add-on version has two required dependencies: **Anti Magick** and the target mod. Do not add NeoForge as a dependency: it is selected as the loader.

Add-on versions are independent of the Core version. Add-ons 0.1.2 retain their declared Core range `[0.1.2,)` when Core is updated to 0.1.3; a Core-only update does not require publishing new add-on versions.

## Files

- [Ars Nouveau](ars-nouveau.md)
- [Bonfires](bonfires.md)
- [Bosses of Mass Destruction](bosses-of-mass-destruction.md)
- [Companions](companions.md)
- [Deeper and Darker](deeper-and-darker.md)
- [Etherology](etherology.md)
- [Iron's Spells 'n Spellbooks](irons-spells.md)
- [NeoOrigins](neoorigins.md)
- [Staff Mod](staff-mod.md)
- [The Aether](the-aether.md)
- [The Twilight Forest](the-twilight-forest.md)
