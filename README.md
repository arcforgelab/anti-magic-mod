<a href="publishing/modrinth-addons/icons/README.md"><img align="right" src="icon.png" alt="View all 14 Anti Magick mod icons" width="96" height="96"></a>

# Anti Magick

Build a powered field around a base, arena or workshop. Choose which abilities stop at the boundary. For example, block teleportation into an arena while keeping potions, armor and machines in use.

**Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21**

[Downloads](https://github.com/arcforgelab/anti-magic-mod/releases) · [What's in 0.2.0](docs/releases/0.2.0.md) · [Вики на русском](https://github.com/arcforgelab/anti-magic-mod/wiki) · [Report a problem](https://github.com/arcforgelab/anti-magic-mod/issues/new/choose)

![Illustration of an operating containment field in a mountain workshop](docs/assets/containment.png)

*Cover illustration. Follow the block counts below for an in-game build.*

## Choose your files

Install `antimagick-0.2.0-public.jar` on the server **and** each client. Core works on its own. It controls selected vanilla mechanics, including teleportation, enchanted equipment, portals, totems and ritual summons.

| To control | Add alongside Core and the target mod |
| --- | --- |
| Spells, equipment, Curios and portals | [Iron's Spells 3.16.4](wiki/Irons-Spells-n-Spellbooks.md) |
| A controller from Lua | [CC: Tweaked 1.122.0](wiki/CC-Tweaked.md) |
| Active origin powers | [Origins or NeoOrigins](wiki/Origins.md) |
| Travel, summons and other mod abilities | [All 13 add-ons, file names and tested versions](docs/releases/0.2.0.md#compatibility-on-neoforge-1211) |

Install only the add-ons you need, with matching versions and dependencies on both sides. When upgrading from 0.1.x, back up the world and replace the old Core and add-ons together. A release page lists the files available in that version.

## Start a field

1. Build a hollow 3×3×3 shell. Place 20 containment frames along its edges and corners, five flux emitters at face centers and one observation glass at the remaining face center. Leave the middle empty.
2. Place the field controller one block below and one block outside the glass, facing the shell. Use the same player to place all the blocks.
3. Supply Forge Energy. Open the controller, let A.M. BIOS check the structure and create the owner's account.
4. In the A.M. OS console, run these commands one at a time.

```text
/radius 32
/block teleport
/start
/status
```

Use `/categories` to find more rules and `/unblock teleport` to restore teleportation. The controller draws `baseFePerTick + max(1, floor(radius / 16))` FE per tick. For wider coverage, use a Network Linker on the controller and then on a relay. Supply redstone and 10 FE per tick to the relay.

## Automate a controller

With the CC: Tweaked add-on installed, the owner can run `/computer on` after signing in. Every connected computer then has access. Run `/computer off` to revoke access immediately.

```lua
local field = assert(peripheral.find("antimagick_controller"), "Connect a controller first")
local status = field.getStatus()
print(status.state, status.energy, status.radius)
```

The server can disable integrations and separately allow automation on unowned controllers in [server settings](wiki/Настройка-сервера.md).

<details>
<summary>Maintenance, relocation and A.M. OS shortcuts</summary>

## Survival maintenance and relocation

Anti Magick blocks record their placer and can be mined or dismantled only by that owner. They drop themselves when mined with an iron pickaxe or better. For relocation, craft a **Maintenance Wrench** from four iron ingots and two copper ingots (see the [recipe and procedure](wiki/Комплекс-и-ретрансляторы.md)). Right-click your controller with it, or run `/shutdown` in A.M. OS, to stop the whole network and enter maintenance mode. Shift-right-click with the wrench recovers one block into your inventory, dropping it nearby if your inventory is full.

Recover the relays, then the controller and containment shell. A wrench-recovered controller retains its owner, account, selected categories, radius and stored FE. Relays retain FE but must be linked again. Relocation revokes computer access. Rebuild at the new location, reconnect power and relays, then explicitly run `/start`. `/stop` also stops linked relays, including unloaded ones. Breaking an active containment shell remains an emergency. Stop it before dismantling.

## A.M. OS and console

The controller opens the A.M. OS panel. Its desktop has six applications.

- **Monitor** shows live FE, capacity, field consumption, operating state, active relays and a one-minute energy graph, with a suggested next action when the field stops.
- **Controls** provides exact radius input, category switches, start/stop and confirmed maintenance. Changes require the controller owner. Other authenticated players have a read-only view.
- **Console** is an interactive controller-only command terminal with public-command completion, safe Up/Down recall, clear (`Ctrl+L`) and copy-result actions. Passwords are excluded from recall.
- **Map** shows a top (`X/Z`) or side (`X/Y`) network diagram with cursor-centred zoom, dragging and selected node details. Search loaded relays by name or coordinates, filter nonworking nodes and rename owned relays. Names survive relocation.
- **Account** lets the controller owner replace login and password using the current password. A confirmed reset also works from the login screen, stops the network and revokes all sessions without changing the block owner.
- **Appearance** offers six pixel wallpapers and five colour palettes, including high contrast, saved locally on each computer. Accessibility options include 100%/200% text and controls, reduced motion and skipping repeat boot animations. The larger scale applies when the viewport has enough room.

All six applications open from desktop and Start menu icons. Drag window titles to move, drag the lower-right corner to resize, or use the title buttons to minimize, maximize and close. `Alt+Tab` switches open applications. `Esc` closes Start or minimizes the current window before leaving the panel. Fields and actions support keyboard focus.

The console sends one request to the server when `Enter` is pressed and returns an explicit response. It cannot execute Minecraft commands, alter the world outside the controller, or access files.

```text
/help
/status
/radius 128
/block teleport
/unblock enchantments
/start
```

Core categories use short names. Add-on categories use their full resource ID. `/categories` lists all available categories. The controller starts with a BIOS check of its structure and power reserve. Its owner creates the first login and password after a successful boot. Only a salted hash of the credential pair is stored, and every new panel session requires authentication. Use `/passwd <current> <new>` after login to change the password.

</details>

## Build and test

Use the Java 21 toolchain and Python 3.11 or later. `./gradlew --no-parallel packageRelease` prepares the 14 public JARs and their checksums in `build/release/`. Run `scripts/verify.sh` for the full public test suite.

[Build and release process](docs/BUILD-EDITIONS.md) · [Energy APIs](docs/ENERGY-CONVERTER.md) · [Iron's tests](docs/irons-spells-qa.md) · [Contributing](CONTRIBUTING.md) · [MIT license](LICENSE)

## По-русски

[Установка](wiki/Установка.md) · [Сборка комплекса](wiki/Комплекс-и-ретрансляторы.md) · [Команды](wiki/Язык-сценариев.md) · [Категории](wiki/Профили-Core.md) · [Диагностика](wiki/Диагностика.md)

Для ванильных механик достаточно Core. Если в сборке есть сторонние моды, выберите для них отдельные аддоны. Установите одинаковые версии на сервер и клиент. Команды поля вводите в консоли контроллера.

This independent mod is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
