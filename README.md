<p align="center">
  <img src="icon.png" width="160" alt="Anti Magick generator icon">
</p>

<h1 align="center">Anti Magick</h1>

<p align="center">Vanilla supernatural controls for NeoForge modpacks.</p>

Anti Magick lets server owners create powered, configurable suppression domes without treating every modded item as magic. The Core module controls only defined vanilla supernatural mechanics. Support for another mod is supplied by a separate optional add-on, so adding or removing an integration cannot make the Core depend on that mod.

**Minecraft:** `1.21.1` · **Loader:** NeoForge · **Java:** 21 · **License:** [MIT](LICENSE)

Полная русская документация находится в [GitHub Wiki](https://github.com/arcforgelab/anti-magic-mod/wiki). Исходники страниц Wiki лежат в каталоге `wiki/` и публикуются workflow `Publish GitHub Wiki`.

## Modules

| Module | File | Purpose |
| --- | --- | --- |
| Core | `antimagick-0.1.0.jar` | Containment structure, controller, relay network, GUI, and vanilla profiles. Required. |
| Bonfires | `antimagick_bonfires-0.1.0.jar` | Suppresses Bonfires travel when its profile is enabled. |
| Ars Nouveau | `antimagick_ars_nouveau-0.1.0.jar` | Adds a profile for Ars Nouveau spells and entities. |
| Companions | `antimagick_companions-0.1.0.jar` | Adds a profile for Companions blood abilities and entities. |

Install the Core on both server and clients. Install an add-on only when its target mod is installed on both sides; every add-on requires the Core.

## Core Profiles

- Enchanted-item attacks and use
- Elytra flight
- Teleportation
- Dimension travel, including vanilla portals, as a separate option
- Totems of Undying
- Spawn eggs
- Tagged supernatural entity abilities and projectiles

Normal weapons, tools, bows, shields, food, construction blocks, and technical mods are intentionally outside these Core rules. The profile screen is populated from the Core and all installed add-ons, using stable resource IDs rather than enum positions.

## Quick Start

1. Build a hollow `3x3x3` containment shell: 20 containment frames on edges and corners, five flux emitters at face centres, and one observation glass at the remaining face centre. Leave the centre empty.
2. Place the **Anti-Magick Field Controller** one block below and one block outside the observation glass, facing the structure. The placing player owns it.
3. Supply Forge Energy, open the controller, set the radius and individual profiles, then start the field.
4. To extend coverage, use a **Network Linker** on a completed owned controller and then on a powered relay. The relay stores that radius and profile selection, so it remains active from its own power even while the controller chunk is unloaded. Changes made to a loaded controller are synchronized to its loaded relays.

The controller consumes `baseFePerTick + radius / 16` FE per tick. Each relay consumes 10 FE per tick.

## A.M. OS and scripts

The controller opens the A.M. OS panel. Its desktop provides four working areas:

- **System** changes the radius and enabled profiles.
- **Console** is a small controller-only script editor.
- **Stats** shows energy, containment readiness, radius, and relay activity.
- **Map** renders a top (`X/Z`) or side (`X/Y`) schematic of linked relays and their active coverage circles.

Scripts are intentionally sandboxed: they cannot execute Minecraft commands, alter the world, or access files. A valid script runs once per second, accepts up to 64 lines and 4096 characters, and may only change this controller's state. Commands are case-insensitive:

```text
# Comments begin with #
start
stop
radius 128
import antimagick:teleport as Teleport
import antimagick:enchantments as Enchantments
block Teleport
unblock Enchantments

if energy >= 10000 then start
if time >= 13000 then block Teleport
if relays == 0 then stop
```

`energy`, `time`, and `relays` are the available condition values. Categories must be imported by their registered IDs before `block` or `unblock` uses their aliases. A controller owner may set or clear an access password in **Settings**. Passwords are stored as a salted one-way hash; the owner always retains access.

## Configuration

Server settings are generated in `config/antimagick-server.toml`:

- `authorUuid`: UUID that may use the private author key.
- `maxRadius`: upper radius bound, default `1024`.
- `baseFePerTick`: base controller power cost, default `20`.

## Development

```bash
git clone git@github.com:arcforgelab/anti-magic-mod.git
cd anti-magic-mod
./gradlew --no-daemon buildAll
```

The Gradle wrapper pins Gradle `8.13`; Java 21 is required. Build output is written to `core/build/libs/` and `addons/*/build/libs/`.

Third-party integrations register a `SuppressionProfile` and `SuppressionRule` through the public `dev.arcforgelab.antimagick.api` package. The Core stays Java 21-only; Kotlin add-ons should depend on KotlinForForge themselves rather than making it a Core runtime dependency.

## Releases

GitLab CI builds every module on every branch. A tag matching `vX.Y.Z` uploads all module JARs to GitHub Releases. Modrinth and CurseForge publish the Core when their protected variables are configured; add-ons can use separate project variables or be uploaded from the GitHub release artifact.

## Русский

**Anti Magick Core** создаёт питаемые энергией купола подавления и управляет только ванильными сверхъестественными механиками: зачарованиями, элитрами, телепортацией, тотемами, яйцами призыва и отдельными способностями существ. Зелья, алхимия и эффекты намеренно не входят в Core. Обычные предметы, технические и строительные моды Core не блокирует.

Для каждого поддерживаемого мода выпускается отдельный аддон. Он добавляет в интерфейс контроллера свой переключатель и не загружается без целевого мода. Переходы между измерениями вынесены в отдельную настройку, поэтому порталы в Нижний мир и другие измерения остаются доступными, пока профиль не включён.

В контроллере есть экран **A.M. OS**: «Система» для ручного управления, «Консоль» для безопасных сценариев, «Показатели» и схематичная «Карта» ретрансляторов. Сценарий выполняется раз в секунду и может менять только текущий контроллер: включать и выключать поле, менять радиус и профили, а также выполнять эти команды по условиям `energy`, `time` и `relays`. Игровые команды, доступ к файлам и изменение мира из сценария невозможны. В разделе «Настройки» владелец может задать пароль; в сохранении хранится только солёный хеш пароля.
