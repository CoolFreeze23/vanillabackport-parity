"""Generates the native wandering trader trade data and the golden dandelion resources into src/main/resources.

Run from the project root:  python -I tools/gen_etrade.py
Inputs (read-only, under $VBP_REF): src-mc (26.2), src-mc263 (26.3-pre-1, only for the Wilderness Bound trades),
assets-26.2/files (26.2 lang, sounds), assets-26.3/lang, and the vanilla 1.21.1 client jar ($MC121_CLIENT_JAR) for the
list of items 1.21.1 has.

Wandering trader data, 1.21.1 form:
  data/minecraft/vbparity/villager_trade/wandering_trader/<id>.json   (native villager_trade/wandering_trader/<id>.json)
  data/minecraft/tags/vbparity/villager_trade/wandering_trader/*.json (native tags/villager_trade/wandering_trader)
  data/minecraft/vbparity/trade_set/wandering_trader/*.json           (native trade_set/wandering_trader)
Changes against the native files: loot functions 1.21.1 lacks are renamed to the add-on's ports
(enchant_with_levels with include_additional_cost_component, filtered with on_pass/on_fail, discard); trades of items
1.21.1 lacks carry a neoforge:item_exists condition, and their tag entries are optional.
"""
import json
import os
import shutil
import zipfile

REF = os.environ.get('VBP_REF', 'ref')
N262 = REF + '/src-mc'
N263 = REF + '/src-mc263'
A262 = REF + '/assets-26.2/files/minecraft'
L263 = REF + '/assets-26.3/lang'
JAR = os.environ.get('MC121_CLIENT_JAR', REF + '/minecraft-1.21.1-client.jar')
OUT = 'src/main/resources'

WB_TRADES = {'emerald_poplar_log', 'emerald_poplar_sapling', 'emerald_shelf_mushroom'}


def load(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def write(rel, data):
    p = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def items_121():
    with zipfile.ZipFile(JAR) as z:
        names = z.namelist()
    pre = 'assets/minecraft/models/item/'
    return {'minecraft:' + n[len(pre):-5] for n in names if n.startswith(pre) and n.endswith('.json')}


def convert_function(f):
    t = f.get('function')
    out = dict(f)
    if t == 'minecraft:enchant_with_levels' and f.get('include_additional_cost_component'):
        out['function'] = 'vbparity:enchant_with_levels'
    elif t == 'minecraft:filtered':
        out['function'] = 'vbparity:filtered'
        for k in ('on_pass', 'on_fail'):
            if k in f:
                out[k] = convert_function(f[k])
    elif t == 'minecraft:discard':
        out['function'] = 'vbparity:discard'
    return out


def trade_items(t):
    ids = [t['wants']['id'], t['gives']['id']]
    if 'additional_wants' in t:
        ids.append(t['additional_wants']['id'])
    return ids


def gen_trades():
    known = items_121()
    src262 = N262 + '/data/minecraft/villager_trade/wandering_trader'
    src263 = N263 + '/data/minecraft/villager_trade/wandering_trader'
    names = sorted(n[:-5] for n in os.listdir(src262)) + sorted(WB_TRADES)
    optional = set()
    for name in names:
        t = load((src263 if name in WB_TRADES else src262) + '/' + name + '.json')
        if 'given_item_modifier' in t:
            raise SystemExit('26.3-format trade ' + name)
        if 'given_item_modifiers' in t:
            t['given_item_modifiers'] = [convert_function(f) for f in t['given_item_modifiers']]
        missing = [i for i in trade_items(t) if i not in known]
        if missing:
            optional.add(name)
            t = {'neoforge:conditions': [{'type': 'neoforge:item_exists', 'item': i} for i in missing], **t}
        write('data/minecraft/vbparity/villager_trade/wandering_trader/' + name + '.json', t)
    # Tags: 26.2 order, with the Wilderness Bound entries at their 26.3 positions.
    for tag in ('buying', 'uncommon', 'common'):
        t262 = load(N262 + '/data/minecraft/tags/villager_trade/wandering_trader/' + tag + '.json')['values']
        t263 = load(N263 + '/data/minecraft/tags/villager_trade/wandering_trader/' + tag + '.json')['values']
        wb = {'minecraft:wandering_trader/' + n for n in WB_TRADES}
        if [v for v in t263 if v not in wb] != t262:
            raise SystemExit('26.3 ' + tag + ' differs from 26.2 outside Wilderness Bound')
        values = []
        for v in t263:
            name = v.split('/', 1)[1]
            values.append({'id': v, 'required': False} if name in optional else v)
        write('data/minecraft/tags/vbparity/villager_trade/wandering_trader/' + tag + '.json', {'values': values})
        ts = load(N262 + '/data/minecraft/trade_set/wandering_trader/' + tag + '.json')
        write('data/minecraft/vbparity/trade_set/wandering_trader/' + tag + '.json', ts)
    print(len(names), 'trades,', len(optional), 'with item conditions')


GATE = {'type': 'vbparity:parity_config', 'switch': 'golden_dandelion'}


def gen_golden_dandelion():
    # Assets (1.21.1 has no items/ model definitions; models/item is used directly).
    a = N262 + '/assets/minecraft/'
    for rel in ('blockstates/golden_dandelion.json', 'blockstates/potted_golden_dandelion.json', 'models/item/golden_dandelion.json'):
        write('assets/minecraft/' + rel, load(a + rel))
    # 1.21.1 picks a block's render layer from the model; native flowers are cutout.
    for rel in ('models/block/golden_dandelion.json', 'models/block/potted_golden_dandelion.json'):
        m = load(a + rel)
        m['render_type'] = 'minecraft:cutout'
        write('assets/minecraft/' + rel, m)
    for rel in ('textures/block/golden_dandelion.png',):
        dst = os.path.join(OUT, 'assets/minecraft', rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(a + rel, dst)
    # Particles: native pause/reset_mob_growth use the 26.2 glint sprite. 1.21.1's minecraft:glint is a different
    # picture used by vanilla particles, so the 26.2 one ships under the add-on's own name.
    for p in ('pause_mob_growth', 'reset_mob_growth'):
        write('assets/minecraft/particles/' + p + '.json', {'textures': ['vbparity:mob_growth_glint']})
    dst = os.path.join(OUT, 'assets/vbparity/textures/particle/mob_growth_glint.png')
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(a + 'textures/particle/glint.png', dst)
    # Sounds.
    for s in ('use', 'unuse'):
        dst = os.path.join(OUT, 'assets/minecraft/sounds/item/golden_dandelion/' + s + '.ogg')
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(A262 + '/sounds/item/golden_dandelion/' + s + '.ogg', dst)
    sounds_path = os.path.join(OUT, 'assets/minecraft/sounds.json')
    sounds = load(sounds_path)
    native = load(A262 + '/sounds.json')
    for key in ('item.golden_dandelion.use', 'item.golden_dandelion.unuse'):
        sounds[key] = native[key]
    write('assets/minecraft/sounds.json', sounds)
    # Lang: every 26.2 language (own namespace, so the shared lang files stay untouched).
    keys = ('block.minecraft.golden_dandelion', 'block.minecraft.potted_golden_dandelion',
            'subtitles.item.golden_dandelion.use', 'subtitles.item.golden_dandelion.unuse')
    n = 0
    for fn in sorted(os.listdir(A262 + '/lang')):
        lang = load(A262 + '/lang/' + fn)
        entries = {k: lang[k] for k in keys if k in lang}
        if entries:
            write('assets/vbparity_golden/lang/' + fn, entries)
            n += 1
    en = load(N262 + '/assets/minecraft/lang/en_us.json')
    write('assets/vbparity_golden/lang/en_us.json', {k: en[k] for k in keys})
    print(n, 'languages')

    # Data: loot tables as native; recipes and unlocks in 1.21.1 format, behind the golden_dandelion switch.
    d = N262 + '/data/minecraft/'
    for rel in ('loot_table/blocks/golden_dandelion.json', 'loot_table/blocks/potted_golden_dandelion.json'):
        t = load(d + rel)
        for pool in t['pools']:
            pool.setdefault('bonus_rolls', 0.0)
        write('data/minecraft/' + rel, t)
    write('data/minecraft/recipe/golden_dandelion.json', {
        'neoforge:conditions': [GATE],
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'key': {'#': {'item': 'minecraft:gold_nugget'}, 'I': {'item': 'minecraft:dandelion'}},
        'pattern': ['###', '#I#', '###'],
        'result': {'count': 1, 'id': 'minecraft:golden_dandelion'}})
    write('data/minecraft/recipe/yellow_dye_from_golden_dandelion.json', {
        'neoforge:conditions': [GATE],
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'yellow_dye',
        'ingredients': [{'item': 'minecraft:golden_dandelion'}],
        'result': {'count': 1, 'id': 'minecraft:yellow_dye'}})
    write('data/minecraft/recipe/suspicious_stew_from_golden_dandelion.json', {
        'neoforge:conditions': [GATE],
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'suspicious_stew',
        'ingredients': [{'item': i} for i in ('minecraft:bowl', 'minecraft:brown_mushroom', 'minecraft:red_mushroom', 'minecraft:golden_dandelion')],
        'result': {'count': 1, 'id': 'minecraft:suspicious_stew',
                   'components': {'minecraft:suspicious_stew_effects': [{'duration': 7, 'id': 'minecraft:saturation'}]}}})
    for rel in ('recipes/decorations/golden_dandelion.json', 'recipes/food/suspicious_stew_from_golden_dandelion.json',
                'recipes/misc/yellow_dye_from_golden_dandelion.json'):
        adv = load(d + 'advancement/' + rel)
        write('data/minecraft/advancement/' + rel, {'neoforge:conditions': [GATE], **adv})
    # Tags (entries added to the loaded ones).
    # Optional entries: a missing id must not empty the whole tag.
    for rel in ('tags/block/small_flowers.json', 'tags/item/small_flowers.json'):
        write('data/minecraft/' + rel, {'values': [{'id': 'minecraft:golden_dandelion', 'required': False}]})
    write('data/minecraft/tags/block/flower_pots.json', {'values': [{'id': 'minecraft:potted_golden_dandelion', 'required': False}]})
    write('data/minecraft/tags/entity_type/cannot_be_age_locked.json',
          load(d + 'tags/entity_type/cannot_be_age_locked.json'))


if __name__ == '__main__':
    gen_trades()
    gen_golden_dandelion()
