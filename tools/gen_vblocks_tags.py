"""Writes the native 26.2 behaviour tags of VBLK-D02 into src/main/resources/data/minecraft/tags.

Each tag is flattened to plain ids (nested native tags resolved) and every entry is optional ("required": false),
so ids that 1.21.1 or VanillaBackport lack are skipped instead of failing the tag. Tags owned by the engine/rng
branch (supports_vegetation, supports_stem_fruit, supports_sugar_cane, dirt) are not written here.

Run: python -I tools/gen_vblocks_tags.py   (reads $VBP_REF/src-mc/data)
"""
import json
import os
import sys

NATIVE = os.path.join(os.environ.get("VBP_REF", "ref"), "src-mc/data/minecraft/tags")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "minecraft", "tags")

TAGS = {
    "block": [
        "supports_crops", "grows_crops", "supports_stem_crops", "supports_melon_stem", "supports_pumpkin_stem",
        "supports_sugar_cane_adjacently", "supports_cactus", "supports_bamboo", "supports_nether_wart",
        "supports_wither_rose", "supports_cocoa", "supports_chorus_plant", "supports_chorus_flower",
        "cannot_support_kelp", "cannot_support_seagrass", "cannot_support_snow_layer", "support_override_snow_layer",
        "supports_big_dripleaf", "supports_small_dripleaf", "supports_lily_pad", "supports_azalea",
        "supports_mangrove_propagule", "supports_hanging_mangrove_propagule", "supports_crimson_fungus",
        "supports_warped_fungus", "supports_crimson_roots", "supports_warped_roots", "supports_nether_sprouts",
        "supports_dry_vegetation", "supports_frogspawn", "overrides_mushroom_light_requirement",
        "prevents_nearby_leaf_decay", "enables_bubble_column_push_up", "enables_bubble_column_drag_down",
    ],
    "fluid": ["supports_frogspawn", "supports_lily_pad", "supports_sugar_cane_adjacently", "bubble_column_can_occupy"],
    "item": ["brewing_fuel", "furnace_minecart_fuel"],
}


def flatten(kind, name, seen=None):
    seen = set() if seen is None else seen
    if (kind, name) in seen:
        return []
    seen.add((kind, name))
    path = os.path.join(NATIVE, kind, name + ".json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    out = []
    for value in data["values"]:
        ident = value["id"] if isinstance(value, dict) else value
        if ident.startswith("#"):
            ns, tag = ident[1:].split(":", 1)
            if ns != "minecraft":
                continue
            out.extend(flatten(kind, tag, seen))
        else:
            out.append(ident)
    result = []
    for ident in out:
        if ident not in result:
            result.append(ident)
    return result


def main():
    for kind, names in TAGS.items():
        folder = os.path.join(OUT, kind)
        os.makedirs(folder, exist_ok=True)
        for name in names:
            members = flatten(kind, name)
            body = {"values": [{"id": m, "required": False} for m in members]}
            with open(os.path.join(folder, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(body, f, indent=2)
                f.write("\n")
            print(kind, name, len(members))


if __name__ == "__main__":
    sys.exit(main())
