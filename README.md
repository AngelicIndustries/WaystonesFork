# Waystones-X (Unofficial Waystones Fork)

![title_combined](images/waystones_title_combined.png)

Teleport back to activated waystones. For Survival, Adventure or Servers.
([Waystones](https://github.com/TwelveIterations/Waystones) mod fork.)

[![hub](images/badges/github.png)](https://github.com/JackOfNoneTrades/WaystonesFork/releases)
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/waystones-x)
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/waystones-x)
[![mcmodcn](images/badges/mcmodcn.png)](https://www.mcmod.cn/class/24645.html)
[![67](images/badges/67.png)](https://67.fentanylsolutions.org/mod/waystones-x)
[![maven](images/badges/maven.png)](https://maven.angelic.industries/#/releases/net/blay09/mods/waystones)
![forge](images/badges/forge.png)
[![cord](images/badges/cord.png)](https://discord.gg/xAWCqGrguG)

[![trailer](https://img.youtube.com/vi/3zaHQrlv-5o/0.jpg)](https://www.youtube.com/watch?v=3zaHQrlv-5o)

[![yt](images/icons/youtube.png) Trailer](https://www.youtube.com/watch?v=3zaHQrlv-5o)

![pretty](images/screenshots/pretty.png)
![variants](images/screenshots/variants.png)

### Fixes:
* Nether portals aren't generated when teleporting to the Nether (@kuzuanpa)
* Fixed some rendering bugs (@kuzuanpa)

### New features:
* New textures by DarkBum.
* Clicking an activated Waystone will open the teleport menu, instead of needing to shift-click it (much more intuitive)
* If configured, Waystones show nametags with their name.
* Duplicate Waystone names are disallowed.
* If a player exits the Waystone creation menu without properly naming it, the creation/naming menu will be shown upon next interaction (instead of creating an empty-named Waystone).
* GUI Configuration.
* Configurable worldgen.
* Automatic activation upon naming.
* Configurable [Village Names](https://modrinth.com/mod/village-names) mod compatibility.
* Configurable teleportation XP level cost. Flat cost, distance cost, flat cross-dim cost.
* Configurable independent teleportation cooldowns. Cooldown status indicator.
* Waystone list sorting by Name and Distance.
* Waystone list filtering.
* "Undiscovering/Forgetting" Waystones.
* Waystone renaming.
* Generated names for unnamed Waystones: suggested in the naming box, or assigned automatically to world-generated ones. Configurable name generator.
* Pinned Waystones which appear at the top of the list.
* Global Waystones are stored in the save NBT, no more conflicts.
* Sandstone, Mossy, (Mossy) Stonebrick, Netherbrick, Endstone Waystone variants.
* Activating a waystone adds a waypoint to JourneyMap and Xaero's Minimap. Waystones-X keeps a local `waystones.properties` file alongside each map's data so it can update the same waypoint after a rename or a change to the Y offset.
* Antique Atlas integration: Waystone markers on atlases, village icons in the Waystone menu.
* Compass tracking inspired by Minecraft's lodestone. Right-click a named waystone with a vanilla compass to track it. Use the compass on another waystone to change its target. The needle spins if the waystone breaks or is in another dimension.
  * The locator bar shows waystones tracked by compasses in your inventory. Hold the player list key (Tab by default) to see the name of the marker closest to the center. Rename a compass to `Home #00FF8F` or `&aHome` to set its label and color.
  * In `lodestone.inventories`, choose which containers count. D-Mod bundles, Golden Bags of Holding from Extra Utilities and Utilities in Excess, carried and worn Adventure Backpacks, and Et Futurum Requiem shulker boxes are enabled by default. Your Ender Chest is opt-in. For nested containers, every container in the chain must be enabled.
  * A color code on the held compass takes priority, followed by codes on other compasses for the same waystone. Otherwise the marker follows the matching JourneyMap or Xaero's Minimap waypoint color, in that order. Without a match it uses `locatorBarColor`, which defaults to a stable random color per waystone.
  * The locator returns as soon as you close an anvil or enchanting table. On horseback, the jump meter takes priority while charging and during the cooldown.
  * The locator and horse jump bars appear instantly and fade out over 3 ticks by default. Under `lodestone`, adjust `locatorBarFadeInTicks`, `locatorBarFadeOutTicks`, `horseJumpBarFadeInTicks` and `horseJumpBarFadeOutTicks` independently. Set a duration to `0` for an instant switch.
  * With Botania, craft a bound compass with Spellbinding Cloth to clear its target and keep its name. This also works for broken bindings. Servers can disable the recipe with `enableSpellbindingCloth`.
  * In the `lodestone` config category, set `locatorBarDisplay` to `TAB_ONLY` to keep the XP bar until you hold Tab, or `TAB_FORCES` to let Tab override XP and the horse jump meter. Set `locatorBarShowInSpectator` to `false` to hide markers in Et Futurum Requiem spectator mode. Set `enableWaystoneLocatorBar` to `false` to hide the bar. Servers can disable tracking and binding with `enableWaystoneCompasses` without losing existing bindings.
  * Waystones-X includes [MCLib](https://github.com/makamys/MCLib) to load the locator bar, arrows and compass lock sound from Minecraft 1.21.10. The first client launch can download and cache the 1.21.10 client jar and sound. If those resources are unavailable, the XP bar and orb sound still work.

### Teleport cooldowns:
`waystoneCooldown` sets the cooldown for placed waystones in seconds (default `0`, disabled). The handheld Warp Stone and inventory button use separate cooldowns.

### Worldgen configuration system:
You can define a list of rules under the `structureWaystoneRules` key in the config. Each rule can have the following properties:
* `structure`: Vanilla or modded structure id this rule applies to (for example village, temple_desert).
* `chance`: Spawn probability from `0` to `1` (`0` = never, `1` = always).
* `type`: Waystone variant override: `auto`, `stone`, `sandy`, or `mossy`. `auto` keeps structure/default logic.
* `name`: Optional fixed name override. If duplicates exist, a number suffix is appended automatically. Makes the most sense for unique structures.
* `forceGlobal`: `true`/`false`. If `true`, the Waystone is forced to become global. Requires name to be set.
* `autoActivateGlobal`: `true`/`false`. Only relevant when `forceGlobal=true`. `true` immediately registers as global, false waits until player activation.
* `dimensionWhitelist`: Allowed dimension IDs, comma-separated (for example `0,-1,1`) or `*` for all.
* `biomeWhitelist`: Allowed biome IDs, comma-separated (for example `2,17,21`) or `*` for all.

Example: `structure=village;chance=0.35;type=auto;dimensionWhitelist=0;biomeWhitelist=2,17,35`

Currently supported `structure` ids:
* `village`
* `temple_desert`
* `temple_jungle`
* `stronghold`
* `fortress`
* `end_spike`
* `world_spawn`

## Dependencies
* [UniMixins](https://modrinth.com/mod/unimixins) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/unimixins)  [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/unimixins/versions) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/UniMixins/releases)


![village](images/screenshots/village.png)
![buttons](images/screenshots/buttons.png)
![cant_warp](images/screenshots/cant_warp.png)

## Building

`./gradlew build`.

## Credits
* BlayTheNinth for the original mod.
* New textures by DarkBum.
* kuzuanpa for some bugfixes.
* Textures and ideas from [BetterWaystonesMenu](https://github.com/Loxoz/BetterWaystonesMenu/tree/1.18.2).
* Locator bar behavior and marker sprites from [Locator Lodestones](https://github.com/PneumonoIsNotAvailable/LocatorLodestones) by Pneumono_ ([MIT license](src/main/resources/META-INF/LICENSE-LocatorLodestones.txt)).
* brandyyn for some fixes.
* Omgise for Chinese translation.
* [GT:NH buildscript](https://github.com/GTNewHorizons/ExampleMod1.7.10).

## License

This project is a fork of [Waystones](https://github.com/TwelveIterations/Waystones/tree/1.7.10) by BlayTheNinth.

- **Original Waystones code**: [MIT License](LICENSE-MIT) (Copyright 2016 BlayTheNinth) ([archive](https://archive.md/IolUS))
- **New contributions**: [LGPLv3](LICENSE) (Copyright 2025 jack)

The combined work is distributed under LGPLv3 terms. The original MIT-licensed portions remain available under MIT terms.

## Buy me a coffee

* [ko-fi.com](https://ko-fi.com/jackisasubtlejoke)
* Monero: `893tQ56jWt7czBsqAGPq8J5BDnYVCg2tvKpvwTcMY1LS79iDabopdxoUzNLEZtRTH4ewAcKLJ4DM4V41fvrJGHgeKArxwmJ`

<br>

![license](images/license_small.png)
