"""Generates the built-in data pack resourcepacks/native_vanilla_tags (switch native_vanilla_tags).

Run from the project root:  python -I tools/native_vanilla_tags.py
Inputs under $VBP_REF: src-121data (vanilla 1.21.1 data), src-vb (VanillaBackport 1.2.2), src-mc (26.2).

For every block and item tag that 1.21.1 and 26.2 share, the effective 1.21.1 tag (vanilla + VB + this add-on's data)
is compared with native, limited to ids that exist in both. A file is written when they differ, *after* the #dirt
split is applied (tags that include #dirt would otherwise lose grass, podzol and so on): `values` holds every native
member explicitly and NeoForge `remove` takes out what native lacks, so other mods' entries are kept.
The native-only tags that the add-on's code reads instead of #dirt (supports_vegetation, ...) are written too.
"""
import glob
import json
import os
import shutil

REF = os.environ.get('VBP_REF', 'ref')
V121 = REF + '/src-121data/data'
VB = REF + '/src-vb/data'
N = REF + '/src-mc/data'
AD = 'src/main/resources/data'
OUT = 'src/main/resources/resourcepacks/native_vanilla_tags'

# Owned by other features or needing code the tag alone does not bring.
SKIP = {'item': {'minecraft:wolf_food', 'minecraft:horse_food'},
        'block': {'minecraft:replaceable_by_trees'}}  # replaceable_by_trees: native_trees_replace_flowers (flora)
# 26.2 renamed these ids; their absence from native tags is the rename, not a membership change.
RENAMED = {'minecraft:chain'}
NATIVE_ONLY = {'block': ['supports_vegetation', 'supports_stem_fruit', 'supports_sugar_cane',
                         'cannot_replace_below_tree_trunk', 'beneath_tree_podzol_replaceable', 'substrate_overworld',
                         'grass_blocks', 'mud', 'moss_blocks'],
               'item': []}


def raw(root, typ, tag):
    ns, path = tag.split(':')
    p = f'{root}/{ns}/tags/{typ}/{path}.json'
    return json.load(open(p, encoding='utf-8')) if os.path.exists(p) else None


def resolve(roots, typ, tag, override=None):
    if override and tag in override:
        return set(override[tag])
    vals, found = [], False
    for r in roots:
        d = raw(r, typ, tag)
        if d is None:
            continue
        found = True
        if d.get('replace'):
            vals = []
        vals += d['values']
    if not found:
        return None
    out = set()
    for e in vals:
        if isinstance(e, dict):
            e = e['id']
        if e.startswith('#'):
            out |= resolve(roots, typ, e[1:], override) or set()
        else:
            out.add(e if ':' in e else 'minecraft:' + e)
    return out


def tags(root, typ):
    base = f'{root}/minecraft/tags/{typ}/'
    return {'minecraft:' + os.path.relpath(p, base)[:-5].replace(os.sep, '/')
            for p in glob.glob(base + '**/*.json', recursive=True)}


def ids(typ):
    """Ids that exist both in the pack (1.21.1 + VB) and in 26.2."""
    def collect(roots_tags, loot):
        s = set()
        for root in roots_tags:
            for t in tags(root, typ):
                s |= resolve([root], typ, t) or set()
        for root in loot:
            if typ == 'block':
                for p in glob.glob(root + '/*/loot_table/blocks/*.json'):
                    ns = p.replace(os.sep, '/').split('/data/')[-1].split('/')[0] if '/data/' in p.replace(os.sep, '/') else 'minecraft'
                    s.add('minecraft:' + os.path.basename(p)[:-5])
        return s
    here = collect([V121, VB], [V121, VB])
    native = collect([N], [N])
    if typ == 'item':
        here |= ids('block')
        native |= ids('block')
    return here & native


def write(typ, tag, values, remove=()):
    d = {'replace': False, 'values': sorted(values)}
    if remove:
        d['remove'] = sorted(remove)
    p = f"{OUT}/data/minecraft/tags/{typ}/{tag.split(':')[1]}.json"
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', newline='\n') as f:
        json.dump(d, f, indent=2)
        f.write('\n')


def main():
    if os.path.isdir(OUT + '/data'):
        shutil.rmtree(OUT + '/data')
    eff = [V121, VB, AD]
    for typ in ('block', 'item'):
        known = ids(typ)
        new_dirt = {x for x in resolve([N], typ, 'minecraft:dirt') if x in known}
        override = {'minecraft:dirt': new_dirt}
        count = 0
        for t in sorted(tags(V121, typ) & tags(N, typ)):
            if t in SKIP[typ]:
                continue
            after = resolve(eff, typ, t, override if t != 'minecraft:dirt' else None)
            before = resolve(eff, typ, t)
            nat = {x for x in resolve([N], typ, t) if x in known}
            after = {x for x in after if x in known}
            if after == nat and before & known == nat:
                continue
            rem = {x for x in before if x in known and x not in nat and x not in RENAMED}
            write(typ, t, nat, rem)
            count += 1
        for t in NATIVE_ONLY[typ]:
            write(typ, 'minecraft:' + t, {x for x in resolve([N], typ, 'minecraft:' + t) if x in known})
            count += 1
        print(typ, count, 'files')


if __name__ == '__main__':
    main()
