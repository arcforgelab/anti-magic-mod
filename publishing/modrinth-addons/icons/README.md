# Anti Magick mod icons

Each JAR includes a 256 × 256 transparent PNG named `icon.png` for the NeoForge Mods screen. The front panel identifies the module. Look for the feather for Origins and the green heart for NeoOrigins.

| Icon | Module | Icon | Module |
| :--: | --- | :--: | --- |
| <img src="../../../icon.png" width="64" alt=""> | [Core](../../../core/src/main/resources/icon.png) | <img src="irons-spells.png" width="64" alt=""> | [Iron’s Spells ’n Spellbooks](irons-spells.png) |
| <img src="cc-tweaked.png" width="64" alt=""> | [CC: Tweaked](cc-tweaked.png) | <img src="etherology.png" width="64" alt=""> | [Etherology](etherology.png) |
| <img src="origins.png" width="64" alt=""> | [Origins](origins.png) | <img src="neoorigins.png" width="64" alt=""> | [NeoOrigins](neoorigins.png) |
| <img src="ars-nouveau.png" width="64" alt=""> | [Ars Nouveau](ars-nouveau.png) | <img src="bonfires.png" width="64" alt=""> | [Bonfires](bonfires.png) |
| <img src="bosses-of-mass-destruction.png" width="64" alt=""> | [Bosses of Mass Destruction](bosses-of-mass-destruction.png) | <img src="companions.png" width="64" alt=""> | [Companions](companions.png) |
| <img src="deeper-and-darker.png" width="64" alt=""> | [Deeper and Darker](deeper-and-darker.png) | <img src="staff-mod.png" width="64" alt=""> | [Staff Mod](staff-mod.png) |
| <img src="the-aether.png" width="64" alt=""> | [The Aether](the-aether.png) | <img src="the-twilight-forest.png" width="64" alt=""> | [The Twilight Forest](the-twilight-forest.png) |

## Edit the models in Blender

An AI assistant wrote [studio.py](studio.py) to define the geometry, materials, lights and cameras. Blender 4.5 LTS rendered the icons in Cycles. The mod build uses the checked-in PNGs and runs without Blender.

From the repository root, run this command in a separate Blender process. It builds 14 editable scenes and saves them under `build/icons/`.

```sh
blender -b --factory-startup --python-exit-code 5 \
  --python publishing/modrinth-addons/icons/studio.py -- \
  --models all --size 256 --samples 256 --glow .26 --view hero \
  --out build/icons --save build/icons/Anti-Magick.blend --no-render
```

Open the file, choose a scene and press F12 to render it. Omit `--no-render` to render all PNGs in the same run. To render on the CPU, add `--device CPU`.

For Core, copy `build/icons/core.png` to both `icon.png` and `core/src/main/resources/icon.png`. The other PNGs keep their filenames in this directory. [Gradle](../../../gradle/addon.gradle) selects the matching file for each add-on.
