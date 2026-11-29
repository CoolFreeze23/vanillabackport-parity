"""Generate the world-slice data (vanilla-world.md, WORLD-01..24) from the native 26.2 tree and the 1.21.1 jar.

Run from the project root:  VBP_REF=<ref> MC121_CLIENT_JAR=<1.21.1 client jar> python -I tools/gen_world.py

Writes (all under src/main/resources/):
  resourcepacks/world_<switch>/...   built-in packs, added only while the switch is on (vworld/WorldPacks.java)
  data/minecraft/...                 new ids that change nothing on their own (recipes behind a world_config condition,
                                     damage types, the meadow grass feature, the metal_nuggets tag)
"""
import copy
import gzip
import io
import json
import os
import sys
import zipfile

import nbtlib
from nbtlib import tag as T

REF = os.environ.get("VBP_REF", "ref")
JAR = os.environ.get("MC121_CLIENT_JAR", os.path.join(REF, "minecraft-1.21.1-client.jar"))
NATIVE = os.path.join(REF, "src-mc", "data", "minecraft")
VB = os.path.join(REF, "src-vb", "data", "minecraft")
RES = os.path.join("src", "main", "resources")
ADDON = os.path.join(RES, "data", "minecraft")
DATA_VERSION = 3955
PACK_FORMAT = 48

jar = zipfile.ZipFile(JAR)
JAR_NAMES = set(jar.namelist())


def jar_json(rel):
    return json.loads(jar.read("data/minecraft/" + rel).decode("utf-8"))


def jar_has(rel):
    return ("data/minecraft/" + rel) in JAR_NAMES


def effective_json(rel):
    """1.21.1 jar < VB < add-on main data (the file a world pack sits on top of)."""
    for root in (ADDON, VB):
        p = os.path.join(root, rel)
        if os.path.exists(p):
            return json.load(open(p, encoding="utf-8"))
    return jar_json(rel) if jar_has(rel) else None


def native_json(rel):
    return json.load(open(os.path.join(NATIVE, rel), encoding="utf-8"))


written = []


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")
    written.append(path)


def pack_root(switch):
    root = os.path.join(RES, "resourcepacks", "world_" + switch)
    meta = os.path.join(root, "pack.mcmeta")
    if not os.path.exists(meta):
        write_json(meta, {"pack": {"description": "VanillaBackport Parity: " + switch, "pack_format": PACK_FORMAT}})
    return os.path.join(root, "data", "minecraft")


def cond(switch):
    return [{"type": "vbparity:world_config", "switch": switch}]


# ---------------------------------------------------------------- NBT helpers

def to_nbt(v):
    if isinstance(v, bool):
        return T.Byte(1 if v else 0)
    if isinstance(v, int):
        return T.Int(v)
    if isinstance(v, float):
        return T.Float(v)
    if isinstance(v, str):
        return T.String(v)
    if isinstance(v, dict):
        return T.Compound({k: to_nbt(x) for k, x in v.items()})
    if isinstance(v, list):
        items = [to_nbt(x) for x in v]
        if not items:
            return T.List[T.Compound]([])
        return T.List[type(items[0])](items)
    raise TypeError(v)


def load_nbt_bytes(data):
    return nbtlib.File.parse(io.BytesIO(gzip.decompress(data)))


def save_nbt(nbt, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    nbtlib.File(nbt).save(path, gzipped=True)
    written.append(path)


def state_key(state):
    props = state.get("Properties", {})
    return str(state["Name"]) + "[" + ",".join(f"{k}={props[k]}" for k in sorted(props)) + "]"


def normal_form(nbt):
    pal = nbt["palette"]
    blocks = sorted((tuple(int(x) for x in b["pos"]), state_key(pal[int(b["state"])]),
                     nbtlib.serialize_tag(b["nbt"], compact=True) if "nbt" in b else "") for b in nbt["blocks"])
    ents = sorted(nbtlib.serialize_tag(e, compact=True) for e in nbt["entities"])
    return [list(int(x) for x in nbt["size"]), blocks, ents]


RENAMED_BLOCKS = {"minecraft:iron_chain": "minecraft:chain"}


def convert_template(native_path, spawner_configs):
    nbt = nbtlib.load(native_path)
    nbt = T.Compound(nbt)
    nbt["DataVersion"] = T.Int(DATA_VERSION)
    for state in nbt["palette"]:
        name = str(state["Name"])
        if name in RENAMED_BLOCKS:
            state["Name"] = T.String(RENAMED_BLOCKS[name])
    for b in nbt["blocks"]:
        if "nbt" in b and str(b["nbt"].get("id")) == "minecraft:trial_spawner":
            be = b["nbt"]
            for key in ("normal_config", "ominous_config"):
                if key in be and isinstance(be[key], T.String):
                    if not spawner_configs:
                        raise ValueError("spawner reference outside the spawner pack: " + native_path)
                    ref = str(be[key]).split(":", 1)[1]
                    be[key] = to_nbt(native_json("trial_spawner/" + ref + ".json"))
    return nbt


# ---------------------------------------------------------------- WORLD-01 / WORLD-02 trial chambers

def trial_chambers():
    base = os.path.join(NATIVE, "structure", "trial_chambers")
    # WORLD-01 needs no file: 1.21.1 TrialSpawnerBlockEntity.loadAdditional merges ominous_config over normal_config,
    # and that merge already gives every native ominous config (WorldGameTests.world_trial_spawner_configs_are_native).
    chamber_root = pack_root("native_trial_chambers")
    shipped = new = same = 0
    for dirpath, _, files in os.walk(base):
        for f in files:
            if not f.endswith(".nbt"):
                continue
            p = os.path.join(dirpath, f)
            rel = os.path.relpath(p, os.path.join(NATIVE, "structure")).replace("\\", "/")
            if rel.startswith("trial_chambers/spawner/"):
                continue
            converted = convert_template(p, False)
            jar_rel = "data/minecraft/structure/" + rel
            if jar_rel in JAR_NAMES:
                old = load_nbt_bytes(jar.read(jar_rel))
                if normal_form(old) == normal_form(converted):
                    same += 1
                    continue
            else:
                new += 1
            save_nbt(converted, os.path.join(chamber_root, "structure", rel))
            shipped += 1
    pools = os.path.join(NATIVE, "worldgen", "template_pool", "trial_chambers")
    pool_count = 0
    for dirpath, _, files in os.walk(pools):
        for f in files:
            p = os.path.join(dirpath, f)
            rel = "worldgen/template_pool/" + os.path.relpath(p, os.path.join(NATIVE, "worldgen", "template_pool")).replace("\\", "/")
            nat = json.load(open(p, encoding="utf-8"))
            if effective_json(rel) != nat:
                write_json(os.path.join(chamber_root, rel), nat)
                pool_count += 1
    print(f"trial chambers: {shipped} templates shipped ({new} new, {same} already equal), {pool_count} pools")


# ---------------------------------------------------------------- WORLD-23 mansion leaf

def mansion_leaf():
    rel = "structure/woodland_mansion/1x1_b3.nbt"
    old = load_nbt_bytes(jar.read("data/minecraft/" + rel))
    nat = nbtlib.load(os.path.join(NATIVE, rel))
    nat_states = {tuple(int(x) for x in b["pos"]): state_key(nat["palette"][int(b["state"])]) for b in nat["blocks"]}
    changed = 0
    pal = old["palette"]
    for b in old["blocks"]:
        pos = tuple(int(x) for x in b["pos"])
        cur = pal[int(b["state"])]
        if str(cur["Name"]) == "minecraft:dark_oak_leaves" and str(cur["Properties"]["persistent"]) == "false":
            want = nat_states.get(pos)
            if want and "persistent=true" in want:
                target = copy.deepcopy(cur)
                target["Properties"]["persistent"] = T.String("true")
                idx = next((i for i, s in enumerate(pal) if state_key(s) == state_key(target)), None)
                if idx is None:
                    pal.append(target)
                    idx = len(pal) - 1
                b["state"] = T.Int(idx)
                changed += 1
    assert changed == 1, changed
    save_nbt(old, os.path.join(pack_root("native_structure_templates"), rel))


# ---------------------------------------------------------------- simple overrides

def enchantments():
    root = pack_root("native_power_frost_walker")
    power = jar_json("enchantment/power.json")
    power["effects"]["minecraft:damage"][0]["effect"]["value"]["base"] = 1.0
    write_json(os.path.join(root, "enchantment/power.json"), power)
    fw = jar_json("enchantment/frost_walker.json")
    fw["effects"]["minecraft:location_changed"][0]["requirements"] = {
        "condition": "minecraft:all_of",
        "terms": [
            {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_ground": True}}},
            {"condition": "minecraft:inverted", "term": {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"vehicle": {}}}},
        ],
    }
    write_json(os.path.join(root, "enchantment/frost_walker.json"), fw)


def large_dripstone():
    rel = "worldgen/configured_feature/large_dripstone.json"
    d = effective_json(rel)
    d["config"]["column_radius"] = {"type": "minecraft:clamped", "source": d["config"]["column_radius"], "min_inclusive": 3, "max_inclusive": 16}
    write_json(os.path.join(pack_root("native_large_dripstone"), rel), d)


def tags():
    write_json(os.path.join(pack_root("native_horse_carrots"), "tags/item/horse_food.json"),
               {"replace": False, "values": ["minecraft:carrot"]})
    write_json(os.path.join(pack_root("native_stronghold_bias"), "tags/worldgen/biome/stronghold_biased_to.json"),
               {"replace": False, "values": ["minecraft:cherry_grove"]})
    write_json(os.path.join(ADDON, "tags/item/metal_nuggets.json"),
               {"replace": False, "values": [{"id": "minecraft:copper_nugget", "required": False}, "minecraft:iron_nugget", "minecraft:gold_nugget"]})


# ---------------------------------------------------------------- WORLD-16 damage types

def damage_types():
    write_json(os.path.join(ADDON, "damage_type/mace_smash.json"), native_json("damage_type/mace_smash.json"))
    write_json(os.path.join(ADDON, "damage_type/ender_pearl.json"), native_json("damage_type/ender_pearl.json"))
    for tag_name, ids in {"mace_smash": ["minecraft:mace_smash"], "is_player_attack": ["minecraft:mace_smash"],
                          "is_fall": ["minecraft:ender_pearl"], "bypasses_armor": ["minecraft:ender_pearl"],
                          "no_knockback": ["minecraft:ender_pearl"]}.items():
        p = os.path.join(ADDON, "tags/damage_type", tag_name + ".json")
        d = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {"replace": False, "values": []}
        for i in ids:
            if i not in d["values"]:
                d["values"].append(i)
        write_json(p, d)
    adv = jar_json("advancement/adventure/overoverkill.json")
    tags_ = adv["criteria"]["overoverkill"]["conditions"]["damage"]["type"]["tags"]
    for t in tags_:
        if t["id"] == "minecraft:is_player_attack":
            t["id"] = "minecraft:mace_smash"
    write_json(os.path.join(pack_root("native_damage_types"), "advancement/adventure/overoverkill.json"), adv)


# ---------------------------------------------------------------- WORLD-20 lodestone

def lodestone():
    root = pack_root("native_lodestone_advancement")
    adv = native_json("advancement/adventure/use_lodestone.json")
    adv["display"]["icon"] = {"count": 1, "id": "minecraft:lodestone"}
    write_json(os.path.join(root, "advancement/adventure/use_lodestone.json"), adv)
    write_json(os.path.join(root, "advancement/nether/use_lodestone.json"),
               {"criteria": {"impossible": {"trigger": "minecraft:impossible"}}, "requirements": [["impossible"]]})


# ---------------------------------------------------------------- recipes

def ingredient_121(v):
    if isinstance(v, list):
        return [ingredient_121(x) for x in v]
    if isinstance(v, str):
        return {"tag": v[1:]} if v.startswith("#") else {"item": v}
    return v


def recipe_121(r):
    r = copy.deepcopy(r)
    if "ingredient" in r:
        r["ingredient"] = ingredient_121(r["ingredient"])
    if "key" in r:
        r["key"] = {k: ingredient_121(v) for k, v in r["key"].items()}
    if "ingredients" in r:
        r["ingredients"] = [ingredient_121(x) for x in r["ingredients"]]
    if "result" in r and isinstance(r["result"], dict):
        r["result"].setdefault("count", 1)
    return r


def stonecut_key(r):
    ing = r["ingredient"]
    ing = ing if isinstance(ing, str) else (ing.get("item") or "#" + ing.get("tag", ""))
    res = r["result"]
    return (ing, res["id"], res.get("count", 1))


def all_recipes(root_iter):
    out = {}
    for name, data in root_iter:
        out[name] = data
    return out


def jar_recipes():
    for n in JAR_NAMES:
        if n.startswith("data/minecraft/recipe/") and n.endswith(".json"):
            yield n[len("data/minecraft/recipe/"):-5], json.loads(jar.read(n))


def dir_recipes(root):
    d = os.path.join(root, "recipe")
    if not os.path.isdir(d):
        return
    for f in os.listdir(d):
        if f.endswith(".json"):
            yield f[:-5], json.load(open(os.path.join(d, f), encoding="utf-8"))


def advancement_for(recipe_id):
    base = os.path.join(NATIVE, "advancement", "recipes")
    for cat in os.listdir(base):
        p = os.path.join(base, cat, recipe_id + ".json")
        if os.path.exists(p):
            return cat, json.load(open(p, encoding="utf-8"))
    return None, None


def recipes():
    eff = all_recipes(jar_recipes())
    eff.update(all_recipes(dir_recipes(VB)))
    eff.update({k: v for k, v in dir_recipes(ADDON) if "vbparity:world_config" not in json.dumps(v)})  # not our own output
    native = all_recipes(dir_recipes(NATIVE))
    items = {n.rsplit("/", 1)[1][:-5] for n in JAR_NAMES if n.startswith("assets/minecraft/models/item/")}
    eff_cut = {}
    for k, r in eff.items():
        if r.get("type") == "minecraft:stonecutting":
            eff_cut.setdefault(stonecut_key(r), []).append(k)
    sc_root = pack_root("native_stonecutting")
    added, renamed = [], []
    for k, r in sorted(native.items()):
        if r.get("type") != "minecraft:stonecutting" or k in eff:
            continue
        key = stonecut_key(r)
        if key[0].startswith("#") or key[0].split(":")[1] not in items or key[1].split(":")[1] not in items:
            continue
        old = eff_cut.get(key)
        body = recipe_121(r)
        body["neoforge:conditions"] = cond("native_stonecutting")
        write_json(os.path.join(ADDON, "recipe", k + ".json"), body)
        cat, adv = advancement_for(k)
        if adv:
            adv["neoforge:conditions"] = cond("native_stonecutting")
            write_json(os.path.join(ADDON, "advancement", "recipes", cat, k + ".json"), adv)
        if old:
            for o in old:
                write_json(os.path.join(sc_root, "recipe", o + ".json"), {"neoforge:conditions": [{"type": "neoforge:false"}]})
                ocat = next((n.split("/")[4] for n in JAR_NAMES if n.startswith("data/minecraft/advancement/recipes/") and n.endswith("/" + o + ".json")), None)
                if ocat:
                    write_json(os.path.join(sc_root, "advancement", "recipes", ocat, o + ".json"), {"neoforge:conditions": [{"type": "neoforge:false"}]})
            renamed.append((k, old))
        else:
            added.append(k)
    print(f"stonecutting: {len(added)} new, {len(renamed)} renamed")
    for k, o in renamed:
        print("  renamed", o, "->", k)

    # WORLD-03 name tag
    nt = recipe_121(native["name_tag"])
    nt["neoforge:conditions"] = cond("native_name_tag_recipe")
    write_json(os.path.join(ADDON, "recipe", "name_tag.json"), nt)
    cat, adv = advancement_for("name_tag")
    adv["neoforge:conditions"] = cond("native_name_tag_recipe")
    write_json(os.path.join(ADDON, "advancement", "recipes", cat, "name_tag.json"), adv)

    # WORLD-19 recipe book category and group
    book_root = pack_root("native_recipe_book")
    count = 0
    for k, r in sorted(eff.items()):
        n = native.get(k)
        if n is None or "category" not in r or r.get("type", "").startswith("minecraft:crafting_special_"):
            continue  # special recipes carry no group in 1.21.1
        native_category = n.get("category", "misc")  # the 26.2 codecs omit the default
        if r.get("category") == native_category and r.get("group", "") == n.get("group", ""):
            continue
        body = copy.deepcopy(r)
        body["category"] = native_category
        if "group" in n:
            body["group"] = n["group"]
        else:
            body.pop("group", None)
        write_json(os.path.join(book_root, "recipe", k + ".json"), body)
        count += 1
    print(f"recipe book: {count} recipes")


def main():
    trial_chambers()
    mansion_leaf()
    enchantments()
    large_dripstone()
    tags()
    damage_types()
    lodestone()
    recipes()
    lang()
    print(len(written), "files written")


# ---------------------------------------------------------------- lang (all 26.2 languages)

LANG_KEYS = ["death.attack.mace_smash", "death.attack.mace_smash.item",
             "advancements.adventure.use_lodestone.title", "advancements.adventure.use_lodestone.description"]


def lang():
    src = os.path.join(REF, "assets-26.2", "files", "minecraft", "lang")
    out = os.path.join(RES, "assets", "vbparity_world", "lang")
    n = 0
    files = {f: os.path.join(src, f) for f in os.listdir(src) if f.endswith(".json")}
    files["en_us.json"] = os.path.join(REF, "src-mc", "assets", "minecraft", "lang", "en_us.json")
    for f in sorted(files):
        d = json.load(open(files[f], encoding="utf-8"))
        keys = {k: d[k] for k in LANG_KEYS if k in d}
        if keys:
            write_json(os.path.join(out, f), keys)
            n += 1
    print(f"lang: {n} languages")


if __name__ == "__main__":
    main()
