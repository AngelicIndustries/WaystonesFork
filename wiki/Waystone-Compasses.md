# Waystone compasses

Right-click a named waystone with a vanilla compass. The needle points to that waystone, much like a lodestone compass. Right-click another named waystone to change the target.

The needle spins when you leave the target's dimension or the waystone breaks. Returning to the same dimension restores tracking. If the waystone broke, bind the compass again.

With Botania installed, craft the compass with Spellbinding Cloth to remove the binding and keep its custom name. This also works for a broken binding.

## Read the locator bar

Keep a bound compass in your inventory and turn until its marker reaches the center of the bar. An arrow points up or down when the target is above or below your view. Hold the player list key (Tab by default) to see the name of the marker nearest the center.

The bar shows one marker per waystone in your dimension. If a marker disappears at the edge, turn toward that side to bring it back into view.

## Name and color a marker

Rename a compass at an anvil. For example, `Home #00FF8F` labels the marker **Home** and colors it mint green. Minecraft color codes work too, so `&aHome` gives you a light green marker. An unnamed compass uses the waystone's name.

The first available color wins.

1. A color code on the compass in your hand.
2. A color code on another compass bound to the same waystone.
3. The matching JourneyMap waypoint's color, then the matching Xaero's Minimap waypoint's color.
4. The client setting `locatorBarColor`. The default, `random`, gives each waystone a consistent color. Set a six-digit hex value to use the same fallback color everywhere.

To follow your minimap colors, leave color codes out of compass names or turn off `locatorBarCustomColors`.

### Minimap waypoints

Activating a waystone adds a waypoint to supported minimaps. You can edit its color in the minimap. Waystones-X preserves that color when updating the waypoint.

Waystones-X saves a local `waystones.properties` file alongside each map's data. It uses this file to find the same waypoint after a rename or a change to the waypoint's Y offset.

## Wear a compass or store it in a bag

With Baubles Expanded, place a bound compass in a charm or amulet slot, or shift-click it in the Baubles inventory. You can keep the marker visible while freeing up a hotbar slot.

Choose which inventories contribute markers under `lodestone.inventories` in `config/waystones.cfg`. These are client settings. All are on by default except `enderChest`.

| Setting | Where the compass can be |
| --- | --- |
| `baubles` | A Baubles Expanded charm or amulet slot |
| `dmodBundles` | A D-Mod bundle |
| `extraUtilitiesBags` | An Extra Utilities Golden Bag of Holding |
| `utilitiesInExcessBags` | A Utilities in Excess Golden Bag of Holding |
| `adventureBackpacks` | A carried or worn Adventure Backpack |
| `okBackpacks` | A carried or worn OK Backpack, including one worn in a Baubles slot |
| `shulkerBoxes` | An Et Futurum Requiem shulker box |
| `openBlocksLuggage` | Carried OpenBlocks Luggage or your own deployed Luggage while loaded in your dimension |
| `enderChest` | Your Ender Chest |

Nested containers must all be enabled. For example, a compass in an OK Backpack inside your Ender Chest needs both `okBackpacks` and `enderChest`.

## Choose when the bar appears

The following client settings are under `lodestone` in `config/waystones.cfg`.

| `locatorBarDisplay` | Behavior |
| --- | --- |
| `DEFAULT` | The locator replaces the XP bar. XP takes priority for five seconds after a change and while you use an anvil or enchanting table. The locator returns when you close either screen. |
| `TAB_ONLY` | Show the locator only while holding the player list key. |
| `TAB_FORCES` | Use the default behavior and let the player list key override XP and the horse jump meter. |

On horseback, the jump meter takes priority while charging and during the cooldown. Both the jump meter and locator appear instantly and fade out over three ticks by default.

| Transition | Fade in | Fade out |
| --- | --- | --- |
| Locator bar | `locatorBarFadeInTicks` | `locatorBarFadeOutTicks` |
| Horse jump meter | `horseJumpBarFadeInTicks` | `horseJumpBarFadeOutTicks` |

Each duration accepts 0 to 20 ticks. Set it to `0` for an instant switch.

* Turn off `locatorBarShowNames` to hide marker labels.
* Turn off `locatorBarShowInSpectator` to hide the bar in Et Futurum Requiem spectator mode.
* Turn off `enableWaystoneLocatorBar` to keep the compass needle without the locator bar.

## Server settings

These settings are under `lodestone` and default to `true`.

| Setting | What turning it off does |
| --- | --- |
| `enableWaystoneCompasses` | Disables binding and tracking. Existing bindings are preserved. |
| `enableCompassBaubles` | Disables equipping waystone compasses in Baubles Expanded slots. |
| `enableSpellbindingCloth` | Disables the Botania unbinding recipe. |

## First launch

Waystones-X includes [MCLib](https://github.com/makamys/MCLib) to load the locator bar, arrows and compass lock sound from Minecraft 1.21.10. The first client launch may download and cache the 1.21.10 client jar and sound. If the resources are unavailable, the game falls back to the XP bar and the XP orb sound.
