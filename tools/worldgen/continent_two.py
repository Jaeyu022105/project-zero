"""Writes the data for continent 2 (DESIGN-DOCUMENT §36): its terrain noise, biomes, tags, towns and dimension.

    python tools/worldgen/continent_two.py <vanilla data folder>

The folder is the `data/` of Minecraft 1.21.1 unzipped (it holds `minecraft/worldgen/...`). Run it again after changing
the overworld's noise_settings, density functions or an overridden biome this continent is built from.

How it works:
* The land uses the overworld's own terrain functions under new names. A noise is seeded by its name, so the same maths
  gives different land. Caves and ores keep the vanilla noises.
* Every land biome is our own, built from one of the overworld's biome files (so it keeps the same detail layers) with
  its own colours and extra growth. Seas, rivers, beaches, high peaks and caves stay vanilla.
* Tags, wildlife lists and vanilla surface rules that name the base biome also get the new one, so sand stays sand.
"""
import copy
import json
import os
import re
import sys

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data')
OURS = os.path.join(DATA, 'projectzero')
PREFIX = 'projectzero:continent_two'

# The noises that shape the ground and lay out the biomes. Anything that reads one of them gets a new name too.
LAND_NOISES = {
    'minecraft:continentalness_large', 'minecraft:erosion_large', 'minecraft:ridge', 'minecraft:temperature_large',
    'minecraft:vegetation_large', 'minecraft:offset', 'minecraft:jagged', 'projectzero:great_ranges',
    'projectzero:lake_basin', 'projectzero:rolling_hills', 'projectzero:river_mask',
}

# name: (base biome, vanilla biomes it takes the place of, towns allowed, colours, extra plants)
BIOMES = {
    'emerald_downs': ('plains', ['plains', 'sunflower_plains'], True,
                      dict(grass_color=0x5FB84A, foliage_color=0x4FA545, sky_color=0x6FB2FF), ['wildflowers']),
    'heather_moor': ('meadow', ['meadow'], True,
                     dict(grass_color=0x8F8A6B, foliage_color=0x7C8458, sky_color=0x93AEDC, fog_color=0xC9CBDD),
                     ['wildflowers_dense']),
    'amberwood': ('forest', ['forest', 'birch_forest', 'old_growth_birch_forest'], True,
                  dict(grass_color=0xB4A24A, foliage_color=0xD98A2B, sky_color=0x86B4EE, fog_color=0xE6D9BF), []),
    'blossom_vale': ('flower_forest', ['flower_forest', 'cherry_grove'], True,
                     dict(grass_color=0x86C46A, foliage_color=0xE09BB4, sky_color=0x8FBEFF), []),
    'gloamwood': ('dark_forest', ['dark_forest'], False,
                  dict(grass_color=0x3F5E4A, foliage_color=0x2F5348, sky_color=0x6A86B8, fog_color=0x8FA3AE), []),
    'drowned_grove': ('swamp', ['swamp', 'mangrove_swamp'], False,
                      dict(grass_color=0x4E7D5A, foliage_color=0x3F7A5E, water_color=0x2F7F78, water_fog_color=0x123F3C,
                           sky_color=0x86A8B8, fog_color=0xA9C2C0), []),
    'frostpine_heights': ('taiga', ['taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga'], True,
                          dict(grass_color=0x6F9A86, foliage_color=0x5C8C82, sky_color=0x8AB6F2), []),
    'palefir_wilds': ('snowy_taiga', ['snowy_taiga', 'grove'], False,
                      dict(grass_color=0x9DB7B0, foliage_color=0x8FB3B4, sky_color=0xA6C4F0), []),
    'white_reach': ('snowy_plains', ['snowy_plains', 'ice_spikes'], False,
                    dict(grass_color=0xA9BDB8, sky_color=0xB2CBF2, fog_color=0xDCE8F5), []),
    'copper_steppe': ('savanna', ['savanna', 'savanna_plateau', 'windswept_savanna'], True,
                      dict(grass_color=0xC08A4A, foliage_color=0xA8743A, sky_color=0x7FB0EC, fog_color=0xEAD8BE), []),
    'glasswind_desert': ('desert', ['desert'], False,
                         dict(sky_color=0x86B8F0, fog_color=0xF2E4C6), []),
    'painted_mesas': ('badlands', ['badlands', 'eroded_badlands', 'wooded_badlands'], False,
                      dict(grass_color=0x9C8A4E, foliage_color=0x96813F, sky_color=0x7CB0F0, fog_color=0xEBCFB4), []),
    'rainveil_jungle': ('jungle', ['jungle', 'sparse_jungle', 'bamboo_jungle'], False,
                        dict(grass_color=0x3FA85A, foliage_color=0x2E9A5C, sky_color=0x7DB8E8, fog_color=0xC4DCD6), []),
    'greywind_heights': ('windswept_hills', ['windswept_hills', 'windswept_gravelly_hills', 'windswept_forest'], False,
                         dict(grass_color=0x7F9A7C, foliage_color=0x6C8C6E, sky_color=0x9AB6DA), []),
    'basalt_shore': ('stony_shore', ['stony_shore'], False,
                     dict(grass_color=0x6E8A78, sky_color=0x8FAFD0), []),
}
TOWN_TAG = 'has_structure/continent_two_town'
# Placement of its towns: same spacing as the first continent, own salts, so no town stands at the same place on both.
TOWNS = {
    'continent_two_commuter_town': (1, 192, 128, 428871913, None),
    'continent_two_borough': (2, 320, 192, 530017267, 'continent_two_commuter_town'),
    'continent_two_city': (3, 480, 320, 651120431, 'continent_two_borough'),
    'continent_two_metropolis': (4, 800, 560, 774402889, 'continent_two_city'),
}

vanilla = None


def read(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def write(path, data, root=OURS):
    path = os.path.join(root, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def find(kind, ident):
    """The file of a registry entry: our own version first, then vanilla's."""
    ns, name = ident.split(':')
    for root in (DATA, vanilla):
        path = os.path.join(root, ns, 'worldgen', kind, name + '.json')
        if os.path.exists(path):
            return path
    return None


def strings(node):
    if isinstance(node, dict):
        for key, value in node.items():
            if key != 'type':
                yield from strings(value)
    elif isinstance(node, list):
        for value in node:
            yield from strings(value)
    elif isinstance(node, str) and ':' in node:
        yield node


def renamed(ident):
    return PREFIX + '/' + ident.split(':')[1]


def rename(node, names):
    if isinstance(node, dict):
        return {k: v if k == 'type' else rename(v, names) for k, v in node.items()}
    if isinstance(node, list):
        return [rename(v, names) for v in node]
    return renamed(node) if isinstance(node, str) and node in names else node


def terrain(settings):
    """Copies every land noise and every density function that leads to one, and points the noise router at them."""
    functions = {}
    todo = list(strings(settings['noise_router']))
    while todo:
        ident = todo.pop()
        path = find('density_function', ident)
        if ident not in functions and path:
            functions[ident] = read(path)
            todo.extend(strings(functions[ident]))
    names = set(LAND_NOISES)
    grew = True
    while grew:
        more = {i for i, body in functions.items() if i not in names and names & set(strings(body))}
        grew = bool(more)
        names |= more
    for ident in sorted(names):  # a noise and the function around it may share one id (rolling_hills)
        path = renamed(ident).split(':')[1]
        if ident in LAND_NOISES:
            write(f'worldgen/noise/{path}.json', read(find('noise', ident)))
        if ident in functions:
            write(f'worldgen/density_function/{path}.json', rename(functions[ident], names))
    settings['noise_router'] = rename(settings['noise_router'], names)


def with_ours(biomes):
    """A list of vanilla biome ids plus ours built on any of them."""
    out = list(biomes)
    for name, (base, *_rest) in BIOMES.items():
        if 'minecraft:' + base in biomes and 'projectzero:' + name not in out:
            out.append('projectzero:' + name)
    return out


def surface(node):
    if isinstance(node, dict):
        if node.get('type') == 'minecraft:biome':
            node['biome_is'] = with_ours(node['biome_is'])
        for value in node.values():
            surface(value)
    elif isinstance(node, list):
        for value in node:
            surface(value)


def noise_settings():
    settings = copy.deepcopy(read(find('noise_settings', 'minecraft:overworld')))
    terrain(settings)
    rule = settings['surface_rule']
    surface(rule)
    # The first vanilla rule is the bedrock floor; ours (cliff bands, alpine caps) come right after it.
    assert rule['type'] == 'minecraft:sequence' and 'bedrock' in json.dumps(rule['sequence'][0])
    rule['sequence'].insert(1, {'type': 'projectzero:continent_ground'})
    write('worldgen/noise_settings/continent_two.json', settings)


def biomes():
    for name, (base, _replaces, _towns, colours, plants) in BIOMES.items():
        biome = read(find('biome', 'minecraft:' + base))
        biome['effects'].update(colours)
        biome['effects'].pop('grass_color_modifier', None)
        for plant in plants:
            plant = 'projectzero:' + plant
            if plant not in biome['features'][9]:
                biome['features'][9].append(plant)
        write(f'worldgen/biome/{name}.json', biome)


def feature_order_ok():
    """The game refuses a dimension whose biomes list shared features in conflicting orders."""
    replaced = {b for v in BIOMES.values() for b in v[1]}
    ids = ['projectzero:' + n for n in BIOMES]
    for f in sorted(os.listdir(os.path.join(vanilla, 'minecraft', 'worldgen', 'biome'))):
        n = f[:-5]
        if n not in replaced and n not in ('the_void', 'nether_wastes', 'crimson_forest', 'warped_forest', 'basalt_deltas',
                                           'soul_sand_valley') and 'end' not in n.split('_'):
            ids.append('minecraft:' + n)
    after = {}
    for ident in ids:
        for step, feats in enumerate(read(find('biome', ident))['features']):
            for a, b in zip(feats, feats[1:]):
                after.setdefault((step, a), set()).add((step, b))
    state = {}

    def visit(node, trail):
        if state.get(node) == 2:
            return
        if state.get(node) == 1:
            raise SystemExit('Feature order cycle: ' + ' > '.join(n[1] for n in trail + [node]))
        state[node] = 1
        for nxt in after.get(node, ()):
            visit(nxt, trail + [node])
        state[node] = 2

    for node in list(after):
        visit(node, [])


def insert_ids(path, key):
    """Adds our biomes to an id list in a hand-kept JSON file without reformatting the rest of it."""
    with open(path, encoding='utf-8', newline='') as f:
        text = f.read()
    data = json.loads(text)
    have = data[key]
    want = with_ours(have) if isinstance(have, list) else have
    if want == have:
        return
    m = re.search(r'("%s"\s*:\s*\[)([^\]]*)(\])' % key, text)
    body = m.group(2)
    gap = re.match(r'\s*', body).group(0)
    tail = re.search(r'\s*$', body).group(0)
    added = ''.join(',' + (gap or ' ') + json.dumps(i) for i in want[len(have):])
    text = text[:m.start(2)] + body[:len(body) - len(tail)] + added + tail + text[m.end(2):]
    json.loads(text)
    with open(path, 'w', encoding='utf-8', newline='') as f:
        f.write(text)


def tags():
    base_dir = os.path.join(vanilla, 'minecraft', 'tags', 'worldgen', 'biome')
    for folder, _dirs, files in os.walk(base_dir):
        for file in files:
            rel = os.path.relpath(os.path.join(folder, file), base_dir).replace(os.sep, '/')
            # Our towns stand here, so no vanilla villages, outposts or mansions.
            if 'village' in rel or 'outpost' in rel or 'mansion' in rel or rel == 'is_overworld.json':
                continue
            listed = [v for v in read(os.path.join(folder, file))['values'] if isinstance(v, str)]
            ours = with_ours(listed)[len(listed):]
            merge_tag(os.path.join(DATA, 'minecraft', 'tags', 'worldgen', 'biome', rel), ours)
    merge_tag(os.path.join(DATA, 'minecraft', 'tags', 'worldgen', 'biome', 'is_overworld.json'),
              ['projectzero:' + n for n in BIOMES])
    ours_dir = os.path.join(OURS, 'tags', 'worldgen', 'biome')
    # Natural features only: the first continent's strongholds and bosses stay there.
    for rel in ['has_inland_lakes', 'has_fireflies', 'has_sea_stacks', 'has_structure/fernfall_gorge_broadleaf',
                'has_structure/fernfall_gorge_conifer', 'has_structure/fernfall_gorge_jungle']:
        insert_ids(os.path.join(ours_dir, rel + '.json'), 'values')
    write(f'tags/worldgen/biome/{TOWN_TAG}.json',
          {'replace': False, 'values': ['projectzero:' + n for n, b in BIOMES.items() if b[2]]})


def merge_tag(path, ours):
    if not ours:
        return
    tag = read(path) if os.path.exists(path) else {'replace': False, 'values': []}
    new = [i for i in ours if i not in tag['values']]
    if new:
        tag['values'] += new
        write(path, tag)


def wildlife():
    folder = os.path.join(OURS, 'forge', 'biome_modifier')
    for file in sorted(os.listdir(folder)):
        if file.startswith('wave_'):
            insert_ids(os.path.join(folder, file), 'biomes')


def towns():
    for name, (tier, spacing, separation, salt, keep_off) in TOWNS.items():
        structure = {'type': 'projectzero:frontier_town'} if tier == 1 \
            else {'type': 'projectzero:civilization', 'tier': tier}
        structure.update(biomes='#projectzero:' + TOWN_TAG, step='surface_structures', spawn_overrides={},
                         terrain_adaptation='none')
        write(f'worldgen/structure/{name}.json', structure)
        placement = {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': separation, 'salt': salt}
        if keep_off:
            placement['exclusion_zone'] = {'other_set': 'projectzero:' + keep_off, 'chunk_count': 16}
        write(f'worldgen/structure_set/{name}.json',
              {'structures': [{'structure': 'projectzero:' + name, 'weight': 1}], 'placement': placement})


def dimension():
    write('dimension_type/continent.json', read(os.path.join(DATA, 'minecraft', 'dimension_type', 'overworld.json')))
    replace = {'minecraft:' + old: 'projectzero:' + n for n, b in BIOMES.items() for old in b[1]}
    write('dimension/continent_two.json', {
        'type': 'projectzero:continent',
        'generator': {
            'type': 'minecraft:noise',
            'settings': PREFIX,
            'biome_source': {'type': 'projectzero:continent', 'continent': 2, 'replace': replace},
        },
    })


if __name__ == '__main__':
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    vanilla = os.path.abspath(sys.argv[1])
    noise_settings()
    biomes()
    feature_order_ok()
    tags()
    wildlife()
    towns()
    dimension()
    print('Continent 2:', len(BIOMES), 'biomes,', len(TOWNS), 'town tiers')
