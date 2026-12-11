# Iron’s Spells compatibility record

**Anti Magick 0.2.0 · Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21**

The test loader uses the public Core and add-on JARs from `build/release`. The [dependency lock](../testmod/mods.lock.json) pins Iron’s Spells 3.16.4, Iron’s Lib 2.4.0, GeckoLib 4.9.6, Curios 9.6.1 and Player Animator 2.0.4 by SHA-512.

## Gameplay checks

[FieldTests](../testmod/src/main/java/dev/arcforgelab/check/FieldTests.java) registers a short-lived field in the real server index. Each test includes an allowed control. The computer test builds a powered multiblock.

| Check | Observed result |
| --- | --- |
| Casting | Firebolt initiation from book, scroll and imbued item sources was denied without spending mana. A cast started while allowed was canceled on the next protected tick. |
| Mobs and effects | A natural Necromancer remained alive but could not cast. Ominous Fire Orb was rejected. Strict mode removed existing Fortify, rejected reapplication and preserved vanilla Strength. |
| Movement and summons | Spectral Steed, Vex, Zombie, Skeleton, Polar Bear, three summoned blades, Undead Rift and Firebolt were rejected on creation and removed on entry. An ordinary thrown spear survived. |
| Equipment | Wizard armor lost its mana bonus and kept its armor. Removing suppression restored mana without re-equipping. Speed Boots and Ice Staff retained movement and attack values. |
| Curios | The equipped check switched off and recovered without re-equipping for 14 items, listed below. |
| Use | The artifacts rule canceled Staff of the Nines use. Twilight Gale use remained available. |
| Portal | A protected traveler, entrance or destination denied passage. A live entity at the entrance stayed there while the exit was protected and teleported through the same portal after release. |
| Devices | Right-click events for Inscription Table, Scroll Forge, Arcane Anvil and Blood Cauldron were blocked. Alchemist Cauldron remained available. |
| Autoloader | Two load and fire cycles with all seven rules enabled matched the unsuppressed timing and ammunition consumption. |

Curios covered Mana, Expulsion, Lurker, Betrayer, Wicked Bone, Teleportation, Invisibility, Visibility, Fireward, Frostward, Poisonward, Concentration, Emerald Stoneplate and Affinity. The tests exercise the shared equipped check. Individual special-effect animations and every possible trigger are outside that assertion.

## Dedicated session

A separate development client connected to a loopback-only dedicated server with the NeoOrigins, CC: Tweaked and Iron’s test set. Iron’s completed its configuration sync. The [session probe](../testmod/src/main/java/dev/arcforgelab/check/SessionCheck.java) activated and removed a server field. The client observed both changes in the artifact state before exiting. Both Gradle processes completed successfully. No failed mixin injections or missing Anti Magick models appeared. The virtual Linux desktop lacked the optional Flite narrator library.

## Reproduce

Run `scripts/verify.sh` from the repository root. For a shorter pass after packaging, use the following commands.

```sh
python3 scripts/prepare-compat.py origins
./gradlew --configure-on-demand -PcompatTest=origins :testmod:runGameTestServer
```

Require `All 11 required tests passed` in the log. Nine tests cover Iron’s, one covers CC peripherals and one invokes the transformed Origins or NeoOrigins hooks. The fixture directories are disposable. Keep saves and personal mod libraries elsewhere.

For a network check, stage `neo` and copy its test JARs to the separate `mods` folders in `testmod/build/dedicated/neo` and `testmod/build/client/neo`. Use a dedicated development instance with an accepted EULA. Set `server-ip=127.0.0.1`, `server-port=25576` and use a local development login. Run `:testmod:runServer` and `:testmod:runClient` with `-PcompatTest=neo` in separate terminals. The client must report `Session check passed`. The dedicated test server shuts down after the probe.

## Scope

The automated tests cover server decisions and the multiplayer artifact payload. They do not measure every damage value, audio cue, camera effect, armor quick-cast keybinding, third-party spell or cross-dimension portal combination. Strict `magic_effects` intentionally includes effects from Iron’s elixirs. Leave it off for alchemy-friendly play.
