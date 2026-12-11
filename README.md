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
| Core | `antimagick-0.1.3.jar` | Containment structure, controller, relay network, GUI, and vanilla profiles. Required. |
| Bonfires | `antimagick_bonfires-0.1.2.jar` | Suppresses Bonfires travel when its profile is enabled. |
| Ars Nouveau | `antimagick_ars_nouveau-0.1.2.jar` | Ars spells and summoned entities. |
| Iron's Spells 'n Spellbooks | `antimagick_irons_spells-0.1.2.jar` | Spells, magic equipment, artifacts, summons, portals, arcane devices, and optional strict effect suppression. |
| Companions | `antimagick_companions-0.1.2.jar` | Weapon abilities and summoned entities. |
| Etherology | `antimagick_etherology-0.1.2.jar` | Wand abilities and summoned entities. |
| NeoOrigins | `antimagick_neoorigins-0.1.2.jar` | Active origin powers, including packet-triggered powers. |
| The Aether | `antimagick_aether-0.1.2.jar` | Aether portal travel and weapon abilities. |
| Deeper and Darker | `antimagick_deeperdarker-0.1.2.jar` | Otherside portal travel and staff abilities. |
| The Twilight Forest | `antimagick_twilightforest-0.1.2.jar` | Portal travel, wands, summons, and supernatural boss actions. |
| Bosses of Mass Destruction | `antimagick_bomd-0.1.2.jar` | Supernatural boss actions and summons. |
| Staff Mod | `antimagick_avm_staff-0.1.2.jar` | Staff abilities and summoned entities. |

Install the Core on both server and clients. Install an add-on only when its target mod is installed on both sides; every add-on requires the Core.

Core and add-ons have independent versions. Add-ons 0.1.2 declare compatibility with Core 0.1.2 or newer; a compatible Core update does not require replacing them. Keep each installed module's version identical on the server and clients.

## Core Categories

- Enchantments and enchanted equipment
- Teleportation and dimension travel, including vanilla portals as a separate option
- Totems of Undying and spawn eggs
- Enchanting tables, beacons, conduits, ritual summons, sculk, and selected End artifacts
- Trial spawners, vaults, ominous mechanics, Evoker magic, and selected lightning transformations
- Tagged supernatural entity abilities and projectiles
- Selected anomalous effects and death-related artifacts

Normal weapons, tools, bows, shields, food, Elytra flight, construction blocks, and technical mods are intentionally outside these Core rules. The category list is populated from the Core and all installed add-ons, using stable resource IDs rather than enum positions.

## Quick Start

1. Build a hollow `3x3x3` containment shell: 20 containment frames on edges and corners, five flux emitters at face centres, and one observation glass at the remaining face centre. Leave the centre empty.
2. Place the **Anti-Magick Field Controller** one block below and one block outside the observation glass, facing the structure. The placing player owns it.
3. Supply Forge Energy, open the controller, use `/radius`, `/block <category>`, and `/start` in the console.
4. To extend coverage, use a **Network Linker** on a completed owned controller and then on a powered relay. The relay stores that radius and category selection, so it remains active from its own power even while the controller chunk is unloaded. Changes made to a loaded controller are synchronized to its loaded relays.

The controller consumes `baseFePerTick + max(1, floor(radius / 16))` FE per tick. Each relay consumes 10 FE per tick.

## Survival maintenance and relocation

Anti Magick blocks record their placer and can be mined or dismantled only by that owner. They drop themselves when mined with an iron pickaxe or better. For relocation, craft a **Maintenance Wrench** from four iron ingots and two copper ingots (see the [recipe and procedure](wiki/Комплекс-и-ретрансляторы.md)). Right-click your controller with it, or run `/shutdown` in A.M. OS, to stop the whole network and enter maintenance mode. Shift-right-click with the wrench recovers one block into your inventory, dropping it nearby if your inventory is full.

Recover the relays, then the controller and containment shell. A wrench-recovered controller retains its owner, account, selected categories, radius and stored FE. Relays retain FE but must be linked again. Rebuild at the new location, reconnect power and relays, then explicitly run `/start`. `/stop` also stops linked relays, including unloaded ones. Breaking an active containment shell remains an emergency; stop it before dismantling.

## A.M. OS and console

The controller opens the A.M. OS panel. Its desktop provides these working areas:

- **Monitor** shows live FE, capacity, field consumption, operating state, active relays and a one-minute energy graph, with a suggested next action when the field stops.
- **Controls** provides exact radius input, category switches, start/stop and confirmed maintenance. Changes require the controller owner; other authenticated players have a read-only view.
- **Console** is an interactive controller-only command terminal with public-command completion, safe Up/Down recall, clear (`Ctrl+L`) and copy-result actions. Passwords are excluded from recall.
- **Map** shows a top (`X/Z`) or side (`X/Y`) network diagram with cursor-centred zoom, dragging and selected node details. Search loaded relays by name or coordinates, filter nonworking nodes and rename owned relays; names survive relocation.
- **Account** lets the controller owner replace login and password using the current password. A confirmed reset also works from the login screen, stops the network and revokes all sessions without changing the block owner.
- **Appearance** offers six pixel wallpapers and five colour palettes, including high contrast, saved locally on each computer. Accessibility options include 100%/200% text and controls, reduced motion and skipping repeat boot animations. The larger scale applies when the viewport has enough room.

All six applications open from desktop and Start menu icons. Drag window titles to move, drag the lower-right corner to resize, or use the title buttons to minimize, maximize and close. `Alt+Tab` switches open applications; `Esc` closes Start or minimizes the current window before leaving the panel. Fields and actions support keyboard focus.

The console sends one request to the server when `Enter` is pressed and returns an explicit response. It cannot execute Minecraft commands, alter the world outside the controller, or access files:

```text
/help
/status
/radius 128
/block teleport
/unblock enchantments
/start
```

Core categories use short names; add-on categories use their full resource ID. `/categories` lists all available categories. The controller starts with a BIOS check of its structure and power reserve; its owner creates the first login and password after a successful boot. Only a salted hash of the credential pair is stored, and every new panel session requires authentication. Use `/passwd <current> <new>` after login to change the password.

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

Third-party integrations register a `SuppressionCategory` and its rule through the public `dev.arcforgelab.antimagick.api` package. The Core stays Java 21-only; Kotlin add-ons should depend on KotlinForForge themselves rather than making it a Core runtime dependency.

## Releases

Current versions: Core `0.1.3`; add-ons `0.1.2`.

GitHub releases may attach the Core JAR and compatible add-on JARs with their own version numbers. Build settings keep `mod_version`, `addon_version`, and `addon_core_version_range` separate so a Core update does not raise add-on versions or their minimum Core requirement. GitLab CI can create a GitHub release when its pipeline receives a tag matching `vX.Y.Z` and its release variables are configured. Modrinth and CurseForge publish the Core when their protected variables are configured; add-ons use their own Modrinth projects or can be downloaded from the GitHub release artifact.

## Русский

**Anti Magick Core** создаёт питаемые энергией купола подавления и управляет только выбранными ванильными сверхъестественными механиками: зачарованиями, телепортацией, переходами между измерениями, тотемами, яйцами призыва, ритуалами, отдельными способностями существ и артефактами. Обычная алхимия, варочные стойки и стандартные эффекты зелий намеренно не входят в Core. Обычные предметы, элитры, технические и строительные моды Core не блокирует.

Для каждого поддерживаемого мода выпускается отдельный аддон. Он добавляет в интерфейс контроллера свою категорию и не загружается без целевого мода. Переходы между измерениями вынесены в отдельную категорию, поэтому порталы в Нижний мир и другие измерения остаются доступными, пока она не включена.

В контроллере есть экран **A.M. OS**: интерактивная «Консоль» и схематичная «Карта» ретрансляторов. Перед запуском A.M. BIOS проверяет конструкцию и запас FE; при ошибке загрузка останавливается до её устранения. После успешной проверки владелец создаёт первую учётную запись, а при каждом следующем открытии панели требуется логин и пароль. В сохранении остаётся только соль и хеш пары учётных данных, без открытого логина или пароля. Консоль сразу выполняет команды только для текущего контроллера: `/start`, `/stop`, `/radius`, `/block`, `/unblock`, `/categories`, `/status` и `/passwd <текущий> <новый>`. Для точечного запроса используйте `/status energy`, `/status radius`, `/status field`, `/status relays` или `/status categories`. Каждая команда получает ответ сервера; игровые команды, доступ к файлам и фоновое выполнение сценариев отсутствуют.

See [build instructions](docs/BUILD-EDITIONS.md) and [energy conversion](docs/ENERGY-CONVERTER.md).
