# Tools

These scripts regenerate the data the add-on ships. They read decompiled reference trees from a folder named by the
`VBP_REF` environment variable (default `ref/`):

| Folder under `VBP_REF` | Contents |
|---|---|
| `src-vb/` | VanillaBackport 1.2.2, decompiled (classes and its `data/`, `assets/`) |
| `src-platform/` | Platform 1.4.2, decompiled |
| `src-mc/` | Minecraft 26.2 client, decompiled, with its `data/` and `assets/` |
| `src-mc263/` | Minecraft 26.3-pre-1 client, decompiled, with its `data/` and `assets/` |
| `src-121data/` | vanilla 1.21.1 `data/` extracted from the 1.21.1 client jar |
| `mc-1.21.1-data/` | the same 1.21.1 data, as read by `datasweep` and `gen_flora.py` |
| `assets-26.2/files/` | 26.2 asset-index files (sounds, `sounds.json`, lang), sha1-checked |
| `assets-26.3/` | 26.3-pre-1 `sounds.json` and `lang/` |

`MC121_CLIENT_JAR` points at the vanilla 1.21.1 client jar. It defaults to `$VBP_REF/minecraft-1.21.1-client.jar`.

Run every script from the project root:

| Script | Writes |
|---|---|
| `shared_data.py` | native advancement criteria, recipe unlocks, shared tag entries |
| `tag_replace_to_remove.py` | turns full tag replacements into single-entry `remove` lists where that is safe |
| `gen_flora.py` | the 1.21.1-format flora worldgen overrides |
| `gen_native_features.py` | `vbparity/native_biome_features.json` (native feature order and decoration seeds) |
| `datasweep/` | effective-vs-native comparisons and the translation generator |
| `charts/make_charts.py` | the README charts, from `docs/data/*.csv` |

More generators added for the vanilla-wide work (same `VBP_REF` convention):

| Script | Writes |
|---|---|
| `gen_etrade.py` | native wandering trader trade data |
| `gen_village.py` | native villager trade data |
| `gen_world.py` | trial chamber templates, loot, recipes and world data |
| `gen_vblocks_tags.py`, `gen_vblocks_structure.py` | native block behaviour tags and structure fixes |
| `native_vanilla_tags.py` | the built-in pack with the current game's vanilla tags (including the `#dirt` split) |
| `player_data.py` | player, item and combat data |
| `config_doc.py` | `docs/config.md`, the full switch reference |
