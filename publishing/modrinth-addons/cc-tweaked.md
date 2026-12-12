# Anti Magick for CC: Tweaked

Suggested slug `anti-magick-cc-tweaked` · [In-game icon](icons/cc-tweaked.png)

## Summary

Manage Anti Magick controllers from Lua. Read power and field status, change the radius and toggle rules with the owner's permission.

## Description

Connect a computer to a powered field controller. Sign in to A.M. OS as the block owner, then run `/computer on`. Every computer on that connection gains access. Use `/computer off` to revoke it.

```lua
local field = assert(peripheral.find("antimagick_controller"))
local status = field.getStatus()
print(status.state, status.energy, status.cost)
```

The server can allow automation for unowned controllers separately. That option defaults to off. See the [method reference](https://github.com/arcforgelab/anti-magic-mod/wiki/CC-Tweaked).

## Version

Install `antimagick_cc_tweaked-0.2.0.jar`, Anti Magick Core 0.2.0 and CC: Tweaked 1.122.0 on both sides. Tested with Minecraft 1.21.1 and NeoForge 21.1.268.
