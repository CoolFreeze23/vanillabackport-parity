"""Generates the vanilla-player data files.

Run from the worktree root:  python -I tools/player_data.py <26.2 data dir> <1.21.1 client jar> <neoforge universal jar>

Writes:
  src/main/resources/data/minecraft/tags/...          new native tags (no 1.21.1 counterpart), always on
  src/main/resources/data/minecraft/loot_table/...    carve/pumpkin, harvest/beehive (block parameter set)
  resourcepacks/native_player_data                    Soul Speed gate (EN07), #bypasses_shield members (DM16),
                                                      tag-keyed tool recipes and unlocks (IC08)
  resourcepacks/native_recipe_book_specials           the five special recipes as recipe-book recipes (IC02)
"""
import copy
import json
import os
import sys
import zipfile

NATIVE = sys.argv[1]
MC = zipfile.ZipFile(sys.argv[2])
NEO = zipfile.ZipFile(sys.argv[3])
RES = 'src/main/resources'
PDATA = RES + '/resourcepacks/native_player_data'
PSPEC = RES + '/resourcepacks/native_recipe_book_specials'
COLOURS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple',
           'blue', 'brown', 'green', 'red', 'black']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(obj, fh, indent=2)
        fh.write('\n')


def native(path):
    with open(os.path.join(NATIVE, path), encoding='utf-8') as fh:
        return json.load(fh)


def effective121(path):
    """1.21.1 file with NeoForge's override on top."""
    p = 'data/minecraft/' + path
    for z in (NEO, MC):
        if p in z.namelist():
            return json.loads(z.read(p))
    return None


def pack(dir_, desc):
    write(dir_ + '/pack.mcmeta', {"pack": {"description": "VanillaBackport Parity: " + desc, "pack_format": 48}})


# --- 1. new native tags (always on: no 1.21.1 tag of that name, the code that reads them is switched) ---
for t in ['item/map_invisibility_equipment', 'item/enchantable/melee_weapon', 'item/enchantable/sweeping', 'item/enchantable/lunge',
          'item/wooden_tool_materials', 'item/iron_tool_materials', 'item/gold_tool_materials', 'item/diamond_tool_materials',
          'item/netherite_tool_materials', 'item/dyes', 'item/shulker_boxes', 'item/book_cloning_target',
          'block/shears_extreme_breaking_speed', 'block/shears_major_breaking_speed', 'block/shears_minor_breaking_speed']:
    data = native('tags/' + t + '.json')
    data['replace'] = False
    write(f'{RES}/data/minecraft/tags/{t}.json', data)

# --- 2. block-interact loot tables in the 1.21.1 block parameter set ---
for t in ['carve/pumpkin', 'harvest/beehive']:
    data = native('loot_table/' + t + '.json')
    data['type'] = 'minecraft:block'
    write(f'{RES}/data/minecraft/loot_table/{t}.json', data)

# --- 3. native_player_data ---
pack(PDATA, 'native player data (Soul Speed gate, tag-based tool recipes and unlocks, damage type tags)')
soul = effective121('enchantment/soul_speed.json')
loc = soul['effects']['minecraft:location_changed']
speed, efficiency = loc[0], loc[1]
assert efficiency['effect']['attribute'].endswith('movement_efficiency')
speed['effect'] = {"type": "minecraft:all_of", "effects": [speed['effect'], efficiency['effect']]}
del loc[1]
write(PDATA + '/data/minecraft/enchantment/soul_speed.json', soul)

nat_shield = native('tags/damage_type/bypasses_shield.json')['values']
old_shield = effective121('tags/damage_type/bypasses_shield.json')['values']
extra = [v for v in nat_shield if v not in old_shield and v != 'minecraft:sulfur_cube_hot']
write(PDATA + '/data/minecraft/tags/damage_type/bypasses_shield.json', {"replace": False, "values": extra})

MATERIALS = {
    'wooden': ({'tag': 'minecraft:planks'}, 'minecraft:wooden_tool_materials'),
    'iron': ({'item': 'minecraft:iron_ingot'}, 'minecraft:iron_tool_materials'),
    'golden': ({'item': 'minecraft:gold_ingot'}, 'minecraft:gold_tool_materials'),
    'diamond': ({'item': 'minecraft:diamond'}, 'minecraft:diamond_tool_materials'),
}
TOOLS = ['sword', 'shovel', 'pickaxe', 'axe', 'hoe']


NEO_FORMS = {'minecraft:iron_ingot': 'c:ingots/iron', 'minecraft:gold_ingot': 'c:ingots/gold', 'minecraft:diamond': 'c:gems/diamond'}


def swap_key(recipe, old, tag):
    # The native material tag; NeoForge's broader c: tag (kept for modded materials) stays as an alternative.
    changed = False
    neo = {'tag': NEO_FORMS[old['item']]} if 'item' in old and old['item'] in NEO_FORMS else None
    for k, v in list(recipe.get('key', {}).items()):
        if v == old:
            recipe['key'][k] = {'tag': tag}
            changed = True
        elif neo is not None and v == neo:
            recipe['key'][k] = [{'tag': tag}, neo]
            changed = True
    return changed


def swap_unlock(adv, old, tag):
    changed = False
    for crit in adv.get('criteria', {}).values():
        for item in crit.get('conditions', {}).get('items', []):
            if item.get('items') == old.get('item') or item.get('items') == '#' + old.get('tag', ''):
                item['items'] = '#' + tag
                changed = True
    return changed


count = 0
for mat, (old, tag) in MATERIALS.items():
    names = [f'{mat}_{t}' for t in TOOLS] + (['shield'] if mat == 'wooden' else [])
    for name in names:
        target = f'{PDATA}/data/minecraft/recipe/{name}.json'
        r = copy.deepcopy(json.load(open(target, encoding='utf-8')) if name == 'shield' and os.path.exists(target) and mat == 'iron' else effective121(f'recipe/{name}.json'))
        if swap_key(r, old, tag):
            write(f'{PDATA}/data/minecraft/recipe/{name}.json', r)
            count += 1
        for folder in ('tools', 'combat'):
            a = effective121(f'advancement/recipes/{folder}/{name}.json')
            if a and swap_unlock(copy.deepcopy(a), old, tag):
                a = copy.deepcopy(a)
                swap_unlock(a, old, tag)
                write(f'{PDATA}/data/minecraft/advancement/recipes/{folder}/{name}.json', a)
for t in ['sword', 'shovel', 'pickaxe', 'axe', 'hoe', 'helmet', 'chestplate', 'leggings', 'boots']:
    name = f'netherite_{t}_smithing'
    r = copy.deepcopy(effective121(f'recipe/{name}.json'))
    if r.get('addition') == {'item': 'minecraft:netherite_ingot'}:
        r['addition'] = {'tag': 'minecraft:netherite_tool_materials'}
        write(f'{PDATA}/data/minecraft/recipe/{name}.json', r)
        count += 1
for name in ['firework_star', 'firework_star_fade']:
    pass  # special recipes in 1.21.1; their dye check stays in code
book = effective121('recipe/book_cloning.json')
print('tool recipes rewritten:', count, '| bypasses_shield extra:', extra)

# --- 4. native_recipe_book_specials (IC02) ---
pack(PSPEC, 'native recipe-book recipes for shulker dyeing, armour dyeing, tipped arrows, suspicious stews and map cloning')
for special in ['shulker_box_coloring', 'armor_dye', 'tipped_arrow', 'suspicious_stew', 'map_cloning']:
    r = effective121(f'recipe/{special}.json')
    r = dict({"neoforge:conditions": [{"type": "neoforge:false"}]}, **r)
    write(f'{PSPEC}/data/minecraft/recipe/{special}.json', r)


def to121_ingredient(v):
    if isinstance(v, str):
        return {'tag': v[1:]} if v.startswith('#') else {'item': v}
    if isinstance(v, list):
        return [to121_ingredient(x) for x in v]
    return v


def convert(rec):
    out = {}
    for k, v in rec.items():
        if k in ('input', 'material', 'dye', 'target', 'source'):
            out[k] = to121_ingredient(v)
        elif k == 'ingredients':
            out[k] = [to121_ingredient(x) for x in v]
        elif k == 'key':
            out[k] = {kk: to121_ingredient(vv) for kk, vv in v.items()}
        else:
            out[k] = v
    return out


def convert_adv(a):
    a = copy.deepcopy(a)
    for crit in a.get('criteria', {}).values():
        cond = crit.get('conditions', {})
        for item in cond.get('items', []) if isinstance(cond.get('items'), list) else []:
            pass
        if crit.get('trigger') == 'minecraft:recipe_unlocked':
            pass
    return a


names = [f'{c}_shulker_box' for c in COLOURS]
names += ['leather_helmet_dyed', 'leather_chestplate_dyed', 'leather_leggings_dyed', 'leather_boots_dyed',
          'leather_horse_armor_dyed', 'wolf_armor_dyed', 'tipped_arrow', 'map_cloning']
names += sorted(f[:-5] for f in os.listdir(os.path.join(NATIVE, 'recipe')) if f.startswith('suspicious_stew_from_') and 'golden_dandelion' not in f)
written = []
for name in names:
    path = os.path.join(NATIVE, 'recipe', name + '.json')
    if not os.path.exists(path):
        print('missing native recipe', name)
        continue
    rec = convert(native('recipe/' + name + '.json'))
    write(f'{PSPEC}/data/minecraft/recipe/{name}.json', rec)
    written.append(name)
    for root, _, files in os.walk(os.path.join(NATIVE, 'advancement', 'recipes')):
        if name + '.json' in files:
            rel = os.path.relpath(os.path.join(root, name + '.json'), os.path.join(NATIVE, 'advancement'))
            write(f'{PSPEC}/data/minecraft/advancement/{rel}'.replace('\\', '/'), convert_adv(native('advancement/' + rel.replace('\\', '/'))))
print('special recipes written:', len(written))
