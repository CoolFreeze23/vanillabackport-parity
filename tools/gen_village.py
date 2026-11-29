"""Generates the native villager trade data and the native villager data hooks into src/main/resources.

Run from the project root:  python -I tools/gen_village.py
Inputs (read-only, under $VBP_REF, default ref/): src-mc (26.2) data, and the vanilla 1.21.1 client jar
($MC121_CLIENT_JAR) for the list of items 1.21.1 has.

Villager trades, 1.21.1 form (the registries are the add-on's `vbparity:villager_trade` / `vbparity:trade_set`, see etrade):
  data/minecraft/vbparity/villager_trade/<profession>/<level>/<id>.json  (native villager_trade/<profession>/..., every
      profession and the common smith ones, plus the trade_rebalance datapack's trades, whose ids are all new)
  data/minecraft/tags/vbparity/villager_trade/<profession>/level_<n>.json (native tags/villager_trade)
  data/minecraft/tags/vbparity/villager_trade/trade_rebalance/<armorer|librarian>/level_<n>.json (the datapack's tags)
  data/minecraft/vbparity/trade_set/<profession>/level_<n>.json          (native trade_set)
  data/minecraft/vbparity/trade_set/trade_rebalance/<armorer|librarian>/level_<n>.json (native trade set, datapack tag)
Changes against the native files:
  - 26.2 loot functions 1.21.1 lacks or has in an older shape use the add-on's ports (vbparity:enchant_with_levels,
    vbparity:enchant_randomly, vbparity:set_random_dyes, vbparity:set_random_potion, vbparity:filtered, vbparity:discard);
  - the number provider minecraft:sum is vbparity:sum;
  - the item sub-predicates minecraft:map_id and minecraft:dyed_color are vbparity:map_id / vbparity:dyed_color;
  - the merchant predicate on minecraft:villager/variant is the 1.21.1 villager type_specific predicate (any_of for
    a list);
  - trades of items 1.21.1 lacks carry a neoforge:item_exists condition, and their tag entries are optional.
Other data: tags/potion/tradeable.json, the seven village/explorer map structure tags and the seven trade_rebalance
`trades/*_common` enchantment tags (1.21.1 has them only in its own trade_rebalance pack), the hero gift tables
baby_gift / unemployed_gift, tags/item/villager_picks_up.json, the 26.2 advancement adventure/voluntary_exile in a form
that matches both banner names.
"""
import json
import os
import zipfile

REF = os.environ.get('VBP_REF', 'ref')
N = REF + '/src-mc/data/minecraft/'
RB = N + 'datapacks/trade_rebalance/data/minecraft/'
JAR = os.environ.get('MC121_CLIENT_JAR', os.path.expanduser('~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar'))
OUT = 'src/main/resources'
PROFESSIONS = ('armorer', 'butcher', 'cartographer', 'cleric', 'farmer', 'fisherman', 'fletcher', 'leatherworker',
               'librarian', 'mason', 'shepherd', 'toolsmith', 'weaponsmith')
REBALANCED = ('armorer', 'librarian')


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


FUNCTIONS = {
    'minecraft:filtered': 'vbparity:filtered',
    'minecraft:discard': 'vbparity:discard',
    'minecraft:set_random_dyes': 'vbparity:set_random_dyes',
    'minecraft:set_random_potion': 'vbparity:set_random_potion',
}
SUB_PREDICATES = {'minecraft:map_id': 'vbparity:map_id', 'minecraft:dyed_color': 'vbparity:dyed_color'}


def convert_number(v):
    if isinstance(v, dict):
        out = {k: convert_number(x) for k, x in v.items()}
        if out.get('type') == 'minecraft:sum':
            out['type'] = 'vbparity:sum'
        return out
    if isinstance(v, list):
        return [convert_number(x) for x in v]
    return v


def convert_function(f):
    t = f.get('function')
    out = {k: convert_number(v) for k, v in f.items()}
    if t in FUNCTIONS:
        out['function'] = FUNCTIONS[t]
    elif t in ('minecraft:enchant_with_levels', 'minecraft:enchant_randomly') and f.get('include_additional_cost_component'):
        out['function'] = 'vbparity:' + t.split(':')[1]
    for k in ('on_pass', 'on_fail'):
        if k in f:
            out[k] = convert_function(f[k])
    if 'item_filter' in f and 'predicates' in f['item_filter']:
        out['item_filter'] = dict(f['item_filter'])
        out['item_filter']['predicates'] = {SUB_PREDICATES.get(k, k): v for k, v in f['item_filter']['predicates'].items()}
    return out


def villager_type_condition(t):
    return {'condition': 'minecraft:entity_properties', 'entity': 'this',
            'predicate': {'type_specific': {'type': 'minecraft:villager', 'variant': t}}}


def convert_predicate(p):
    if p.get('condition') == 'minecraft:entity_properties' and set(p.get('predicate', {})) == {'minecraft:predicates'} \
            and set(p['predicate']['minecraft:predicates']) == {'minecraft:villager/variant'} and p.get('entity') == 'this':
        v = p['predicate']['minecraft:predicates']['minecraft:villager/variant']
        if isinstance(v, str):
            return villager_type_condition(v)
        if len(v) == 1:
            return villager_type_condition(v[0])
        return {'condition': 'minecraft:any_of', 'terms': [villager_type_condition(x) for x in v]}
    raise SystemExit('unknown merchant predicate ' + json.dumps(p))


def trade_items(t):
    ids = [t['wants']['id'], t['gives']['id']]
    if 'additional_wants' in t:
        ids.append(t['additional_wants']['id'])
    return ids


def convert_trade(t, known):
    if 'given_item_modifier' in t:
        raise SystemExit('26.3-format trade')
    t = {k: convert_number(v) for k, v in t.items()}
    if 'given_item_modifiers' in t:
        t['given_item_modifiers'] = [convert_function(f) for f in t['given_item_modifiers']]
    if 'merchant_predicate' in t:
        t['merchant_predicate'] = convert_predicate(t['merchant_predicate'])
    missing = [i for i in trade_items(t) if i not in known]
    if missing:
        t = {'neoforge:conditions': [{'type': 'neoforge:item_exists', 'item': i} for i in missing], **t}
    return t, bool(missing)


def walk(root, sub):
    for dp, _, fs in os.walk(root + sub):
        for f in fs:
            if f.endswith('.json'):
                full = os.path.join(dp, f).replace(os.sep, '/')
                yield full[len(root):]


def gen_trades():
    known = items_121()
    optional = set()
    count = 0
    for root in (N, RB):
        for rel in walk(root, 'villager_trade/'):
            tid = rel[len('villager_trade/'):-5]
            if tid.startswith('wandering_trader/'):
                continue
            if root == RB and os.path.exists(N + rel):
                if load(N + rel) != load(RB + rel):
                    raise SystemExit('rebalance trade overrides a base trade: ' + rel)
                continue
            t, opt = convert_trade(load(root + rel), known)
            if opt:
                optional.add('minecraft:' + tid)
            write('data/minecraft/vbparity/villager_trade/' + tid + '.json', t)
            count += 1

    def tag_values(values):
        return [{'id': v, 'required': False} if v in optional else v for v in values]

    tags = 0
    for rel in walk(N, 'tags/villager_trade/'):
        path = rel[len('tags/villager_trade/'):-5]
        if path.startswith('wandering_trader/'):
            continue
        write('data/minecraft/tags/vbparity/villager_trade/' + path + '.json', {'values': tag_values(load(N + rel)['values'])})
        tags += 1
    for rel in walk(RB, 'tags/villager_trade/'):
        path = rel[len('tags/villager_trade/'):-5]
        if not path.split('/')[0] in REBALANCED:
            raise SystemExit('unexpected rebalance tag ' + path)
        write('data/minecraft/tags/vbparity/villager_trade/trade_rebalance/' + path + '.json',
              {'values': tag_values(load(RB + rel)['values'])})
        tags += 1
    sets = 0
    for prof in PROFESSIONS:
        for lvl in range(1, 6):
            rel = 'trade_set/%s/level_%d.json' % (prof, lvl)
            ts = convert_number(load(N + rel))
            write('data/minecraft/vbparity/' + rel, ts)
            sets += 1
            if prof in REBALANCED:
                if os.path.exists(RB + rel):
                    raise SystemExit('rebalance pack overrides a trade set')
                rts = dict(ts)
                if rts['trades'] != '#minecraft:%s/level_%d' % (prof, lvl):
                    raise SystemExit('trade set not on its own tag: ' + rel)
                rts['trades'] = '#minecraft:trade_rebalance/%s/level_%d' % (prof, lvl)
                write('data/minecraft/vbparity/trade_set/trade_rebalance/%s/level_%d.json' % (prof, lvl), rts)
                sets += 1
    print(count, 'trades,', len(optional), 'with item conditions,', tags, 'tags,', sets, 'trade sets')


def gen_other():
    write('data/minecraft/tags/potion/tradeable.json', load(N + 'tags/potion/tradeable.json'))
    for s in ('desert_village', 'plains_village', 'savanna_village', 'snowy_village', 'taiga_village', 'jungle_explorer',
              'swamp_explorer'):
        rel = 'tags/worldgen/structure/on_%s_maps.json' % s
        write('data/minecraft/' + rel, load(N + rel))
    for s in ('desert', 'jungle', 'plains', 'savanna', 'snow', 'swamp', 'taiga'):
        rel = 'tags/enchantment/trades/%s_common.json' % s
        write('data/minecraft/' + rel, load(RB + rel))
    for g in ('baby_gift', 'unemployed_gift'):
        rel = 'loot_table/gameplay/hero_of_the_village/%s.json' % g
        t = load(N + rel)
        for pool in t['pools']:
            pool.setdefault('bonus_rolls', 0.0)
        write('data/minecraft/' + rel, t)
    write('data/minecraft/tags/item/villager_picks_up.json', load(N + 'tags/item/villager_picks_up.json'))
    gen_banner_advancements()
    # The 26.2 trade_rebalance chest tables, as the layout the experiment's tables are brought to (read by
    # village/RebalanceChestLoot, not a loot table directory).
    for n in ('abandoned_mineshaft', 'ancient_city', 'desert_pyramid', 'jungle_temple', 'pillager_outpost'):
        write('data/vbparity/rebalance_chests/%s.json' % n, load(RB + 'loot_table/chests/%s.json' % n))


LEGACY_NAME = '{"color":"gold","translate":"block.minecraft.ominous_banner"}'
NATIVE_NAME = '{"translate":"block.minecraft.ominous_banner"}'


def native_icon(icon):
    # The 26.2 icon in 1.21.1 component form (tooltip_display hides the patterns = hide_additional_tooltip).
    comps = {k: v for k, v in icon['components'].items() if k != 'minecraft:tooltip_display'}
    comps['minecraft:item_name'] = NATIVE_NAME
    comps['minecraft:hide_additional_tooltip'] = {}
    return {'components': comps, 'count': 1, 'id': icon['id']}


def gen_banner_advancements():
    # voluntary_exile: native matches the banner patterns and item name only; this version accepts the native
    # (plain) and the 1.21.1 (gold) name, so banners from either version count whatever the switch says.
    native = load(N + 'advancement/adventure/voluntary_exile.json')
    adv = load(REF + '/src-121data/data/minecraft/advancement/adventure/voluntary_exile.json')
    cond = adv['criteria']['voluntary_exile']['conditions']['entity'][0]
    head = cond['predicate']['equipment']['head']
    nhead = native['criteria']['voluntary_exile']['conditions']['entity'][0]['predicate']['minecraft:equipment']['head']
    if set(nhead['components']) != {'minecraft:banner_patterns', 'minecraft:item_name'} \
            or nhead['components']['minecraft:banner_patterns'] != head['components']['minecraft:banner_patterns']:
        raise SystemExit('native voluntary_exile predicate changed')
    terms = []
    for name in (NATIVE_NAME, LEGACY_NAME):
        comps = {'minecraft:banner_patterns': head['components']['minecraft:banner_patterns'], 'minecraft:item_name': name}
        terms.append({'condition': 'minecraft:entity_properties', 'entity': 'this',
                      'predicate': {'type': cond['predicate']['type'],
                                    'equipment': {'head': {'components': comps, 'items': head['items']}}}})
    adv['criteria']['voluntary_exile']['conditions']['entity'] = [{'condition': 'minecraft:any_of', 'terms': terms}]
    adv['display']['icon'] = native_icon(native['display']['icon'])
    write('data/minecraft/advancement/adventure/voluntary_exile.json', adv)
    hero = load(REF + '/src-121data/data/minecraft/advancement/adventure/hero_of_the_village.json')
    hero['display']['icon'] = native_icon(load(N + 'advancement/adventure/hero_of_the_village.json')['display']['icon'])
    write('data/minecraft/advancement/adventure/hero_of_the_village.json', hero)


def gen_test_structure():
    """GameTest template vbparity:village_platform: a 24 x 8 x 24 box, stone floor at y 0, air above."""
    import gzip
    import struct

    def s(v):
        b = v.encode('utf-8')
        return struct.pack('>H', len(b)) + b

    def named(tag_type, name, payload):
        return bytes([tag_type]) + s(name) + payload

    def int_list(name, values):
        return named(9, name, bytes([3]) + struct.pack('>i', len(values)) + b''.join(struct.pack('>i', v) for v in values))

    def compound_list(name, items):
        return named(9, name, bytes([10]) + struct.pack('>i', len(items)) + b''.join(i + b'\x00' for i in items))

    sx, sy, sz = 24, 8, 24
    palette = [named(8, 'Name', s('minecraft:stone')), named(8, 'Name', s('minecraft:air'))]
    blocks = []
    for y in range(sy):
        for z in range(sz):
            for x in range(sx):
                blocks.append(int_list('pos', [x, y, z]) + named(3, 'state', struct.pack('>i', 0 if y == 0 else 1)))
    root = (named(3, 'DataVersion', struct.pack('>i', 3955)) + int_list('size', [sx, sy, sz])
            + compound_list('palette', palette) + compound_list('blocks', blocks) + compound_list('entities', []))
    data = named(10, '', root + b'\x00')
    p = 'src/gametest/resources/data/vbparity/structure/village_platform.nbt'
    with gzip.open(p, 'wb') as f:
        f.write(data)


if __name__ == '__main__':
    gen_trades()
    gen_other()
    gen_test_structure()
