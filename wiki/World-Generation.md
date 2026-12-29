# World generation

Edit `structureWaystoneRules` under `worldgen` in `config/waystones.cfg`. Use one line per structure ID and separate the settings with semicolons.

For example, this rule gives villages in Overworld biomes 2, 17 and 35 a 35% chance to generate a waystone. The game chooses the variant automatically.

```text
structure=village;chance=0.35;type=auto;dimensionWhitelist=0;biomeWhitelist=2,17,35
```

## Rule settings

| Setting | Values and behavior |
| --- | --- |
| `structure` | Use `village`, `temple_desert`, `temple_jungle`, `stronghold`, `fortress`, `end_spike` or `world_spawn`. |
| `chance` | Probability from `0` (never) to `1` (always). |
| `type` | Use `auto` for the usual variant or choose `stone`, `sandy`, `mossy`, `stonebrick`, `mossystonebrick`, `nether` or `end`. |
| `name` | Optional fixed name. Duplicate names get a numeric suffix. |
| `forceGlobal` | Set to `true` to make the waystone global. Requires `name`. |
| `autoActivateGlobal` | With `forceGlobal=true`, set to `true` to register the global waystone immediately or `false` to wait for a player to activate it. |
| `dimensionWhitelist` | Comma-separated dimension IDs such as `0,-1,1`, or `*` for all dimensions. |
| `biomeWhitelist` | Comma-separated biome IDs such as `2,17,21`, or `*` for all biomes. |
