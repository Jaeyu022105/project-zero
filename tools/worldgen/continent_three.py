"""Writes the data for continent 3, the mountain and sky temple land (DESIGN-DOCUMENT §36e).

    python tools/worldgen/continent_three.py <vanilla data folder>

The folder is the `data/` of Minecraft 1.21.1 unzipped, as for continent_two.py, whose helpers this uses. Run it again
after changing the overworld's noise_settings or an overridden biome this continent is built from.

How it differs from continent 2: the land is not a copy of the overworld's formula. `projectzero:sky_land` (Java,
worldgen/terrain/SkyLandFunction) works out the ground height itself, and `projectzero:sky_continent` picks the biomes
from that same land. The world is 192 blocks taller, so the ranges have room.
"""
import copy
import json
import os
import sys

import continent_two as two

PREFIX = 'projectzero:continent_three'
MIN_Y, HEIGHT = -64, 640
BLOCKS_PER_DEPTH = 173.0            # SkyLandFunction.BLOCKS_PER_DEPTH
LID = (544, 560)                    # the ground fades out here, whatever the noise says

# name: (base biome, [] (nothing is replaced: the biome source is our own), towns allowed, colours, extra plants)
BIOMES = {
    'jade_vale': ('plains', [], True,
                  dict(grass_color=0x6DB457, foliage_color=0x5AA04C, sky_color=0x8DBCEB, fog_color=0xDCE6EA), ['maple_trees_rare']),
    'ladder_fields': ('plains', [], True,
                      dict(grass_color=0x93BE4C, foliage_color=0x6FA548, sky_color=0x93C0EC, fog_color=0xE2E9E2), []),
    'lotus_mere': ('swamp', [], False,
                   dict(grass_color=0x6FA865, foliage_color=0x6B9E5C, water_color=0x3F8F8A, water_fog_color=0x1B4B47,
                        sky_color=0x9CBFDA, fog_color=0xD3E0DD), ['lotus_patches']),
    'peachbloom_hollow': ('cherry_grove', [], True,
                          dict(grass_color=0x8CC46A, foliage_color=0xA6CC74, sky_color=0xA9C8F2, fog_color=0xF0E2E8), []),
    'redmaple_woods': ('forest', [], True,
                       dict(grass_color=0xA9A24E, foliage_color=0xC4452C, sky_color=0x93B6E2, fog_color=0xE9DCCF), []),
    'whisper_bamboo': ('bamboo_jungle', [], False,
                       dict(grass_color=0x74B24A, foliage_color=0x67A544, sky_color=0x94C0DC, fog_color=0xD2E2D2), []),
    'old_cedar_shade': ('old_growth_spruce_taiga', [], False,
                        dict(grass_color=0x5F8C58, foliage_color=0x4F7E54, sky_color=0x8DAFD0, fog_color=0xC6D4D2), []),
    'mistpine_slopes': ('windswept_forest', [], False,
                        dict(grass_color=0x7C9F6A, foliage_color=0x648C5E, sky_color=0x9CBFE6, fog_color=0xDDE6EC),
                        ['mountain_pines']),
    'prayer_steppe': ('meadow', [], True,
                      dict(grass_color=0xB9AE62, foliage_color=0x9BA05A, sky_color=0x6FA6EE, fog_color=0xE4E6E4),
                      ['mountain_pines_rare']),
    'stillsnow_plateau': ('snowy_plains', [], False,
                          dict(grass_color=0xA9B79A, sky_color=0x8CB4F0, fog_color=0xE6EEF6), ['mountain_pines_rare']),
    'cloud_columns': ('sparse_jungle', [], False,
                      dict(grass_color=0x6CA85C, foliage_color=0x5D9C54, sky_color=0x9CC2E4, fog_color=0xDDE8EA),
                      ['mountain_pines']),
    'cloud_sea_peaks': ('snowy_slopes', [], False,
                        dict(grass_color=0xA9BDB8, sky_color=0x6C9FEE, fog_color=0xE8F0FA), []),
}
# Features taken out of the base biome, or changed for another in the same place of the list.
SWAPS = {
    'redmaple_woods': {'minecraft:trees_birch_and_oak': 'projectzero:maple_trees', 'projectzero:fallen_birch_rare': None},
    'whisper_bamboo': {'minecraft:bamboo_vegetation': 'projectzero:whisper_bamboo', 'minecraft:patch_melon': None,
                       'projectzero:fallen_jungle_rare': None, 'minecraft:vines': None},
    'cloud_columns': {'minecraft:trees_sparse_jungle': None, 'minecraft:patch_melon_sparse': None,
                      'projectzero:fallen_jungle_rare': None},
    'jade_vale': {'minecraft:trees_plains': None},
}
CLIMATE = {'mistpine_slopes': (0.45, 0.7), 'prayer_steppe': (0.5, 0.4), 'cloud_columns': (0.7, 0.9), 'old_cedar_shade': (0.4, 0.8),
           'peachbloom_hollow': (0.6, 0.8)}
TOWN_TAG = 'has_structure/continent_three_town'
TOWNS = {
    'continent_three_hamlet': (1, 192, 128, 611904277, None),
    'continent_three_temple_town': (2, 320, 192, 237715093, 'continent_three_hamlet'),
    'continent_three_monastery_city': (3, 480, 320, 905513269, 'continent_three_temple_town'),
    'continent_three_sky_capital': (4, 800, 560, 118240873, 'continent_three_monastery_city'),
}

# name: (biomes, site settings, spacing and separation in chunks, salt)
TEMPLES = {
    'hanging_cloister': (['mistpine_slopes', 'cloud_sea_peaks', 'cloud_columns'], dict(site='cliff', min_y=100), 26, 12, 771203951),
    'cloudcrown_temple': (['cloud_sea_peaks', 'mistpine_slopes'], dict(site='summit', min_y=235, max_relief=40, blend=4), 30, 14, 330981727),
    'lantern_pagoda': (['jade_vale', 'peachbloom_hollow', 'redmaple_woods', 'prayer_steppe', 'whisper_bamboo', 'old_cedar_shade', 'ladder_fields'],
                       dict(max_relief=12, blend=8), 52, 24, 158846203),
    'sky_river_court': (['prayer_steppe', 'stillsnow_plateau', 'mistpine_slopes', 'cloud_sea_peaks'],
                        dict(base='max', max_relief=26, blend=12), 44, 20, 604417889),
}


def part(name):
    return {'type': 'projectzero:sky_land', 'noise': PREFIX + '/land', 'ranges': PREFIX + '/ranges', 'part': name}


def flat(node):
    return {'type': 'minecraft:flat_cache', 'argument': {'type': 'minecraft:cache_2d', 'argument': node}}


def terrain():
    folder = 'worldgen/density_function/continent_three/'
    for noise in ('land', 'ranges'):
        two.write(f'worldgen/noise/continent_three/{noise}.json', {'firstOctave': 0, 'amplitudes': [1.0]})
    for name in ('height', 'factor', 'continents', 'ranges', 'form', 'warmth', 'wet'):
        two.write(folder + name + '.json', flat(part(name)))
    top = MIN_Y + HEIGHT
    ground = 0.0                    # depth is 0 at y = height * BLOCKS_PER_DEPTH
    two.write(folder + 'depth.json', {'type': 'minecraft:add', 'argument1': {
        'type': 'minecraft:y_clamped_gradient', 'from_y': MIN_Y, 'to_y': top,
        'from_value': ground - MIN_Y / BLOCKS_PER_DEPTH, 'to_value': ground - top / BLOCKS_PER_DEPTH},
        'argument2': PREFIX + '/height'})
    two.write(folder + 'sloped_cheese.json', {'type': 'minecraft:add', 'argument1': {
        'type': 'minecraft:mul', 'argument1': 4.0, 'argument2': {'type': 'minecraft:quarter_negative', 'argument': {
            'type': 'minecraft:mul', 'argument1': PREFIX + '/depth', 'argument2': PREFIX + '/factor'}}},
        'argument2': 'minecraft:overworld/base_3d_noise'})


def relink(node):
    """The overworld's router with our own land in it, and the lid moved up to the taller sky."""
    if isinstance(node, dict):
        if node.get('type') == 'minecraft:y_clamped_gradient' and node.get('from_y') == 352:
            node = dict(node, from_y=LID[0], to_y=LID[1])
        return {k: v if k == 'type' else relink(v) for k, v in node.items()}
    if isinstance(node, list):
        return [relink(v) for v in node]
    if isinstance(node, str) and node.startswith('minecraft:overworld') and node.split('/')[-1] in ('sloped_cheese', 'depth', 'factor'):
        return PREFIX + '/' + node.split('/')[-1]
    return node


def noise_settings():
    settings = copy.deepcopy(two.read(two.find('noise_settings', 'minecraft:overworld')))
    terrain()
    router = relink(settings['noise_router'])
    router.update(continents=PREFIX + '/continents', erosion=PREFIX + '/ranges', ridges=PREFIX + '/form',
                  temperature=PREFIX + '/warmth', vegetation=PREFIX + '/wet', depth=PREFIX + '/depth')
    text = json.dumps(router)
    assert '352' not in text and 'overworld_large_biomes' not in text, 'the overworld router has changed: check relink()'
    settings['noise_router'] = router
    settings['noise']['height'] = HEIGHT
    rule = settings['surface_rule']
    two.surface(rule)
    assert rule['type'] == 'minecraft:sequence' and 'bedrock' in json.dumps(rule['sequence'][0])
    rule['sequence'].insert(1, {'type': 'projectzero:sky_ground'})
    two.write('worldgen/noise_settings/continent_three.json', settings)


def features():
    def placed(name, feature, *placement):
        two.write(f'worldgen/placed_feature/{name}.json', {'feature': feature, 'placement': list(placement)})

    def tree(ident, chance=None):
        entry = {'feature': ident, 'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {
            'type': 'minecraft:would_survive', 'state': {'Name': 'minecraft:oak_sapling', 'Properties': {'stage': '0'}}}}]}
        return entry if chance is None else {'feature': entry, 'chance': chance}

    square = {'type': 'minecraft:in_square'}
    dry = {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0}
    floor = {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}
    here = {'type': 'minecraft:biome'}

    def count(n):
        return {'type': 'minecraft:count', 'count': n}

    def rare(n):
        return {'type': 'minecraft:rarity_filter', 'chance': n}

    two.write('worldgen/configured_feature/mountain_pine.json', {'type': 'projectzero:mountain_pine', 'config': {}})
    two.write('worldgen/configured_feature/rice_paddies.json', {'type': 'projectzero:rice_paddy', 'config': {}})
    two.write('worldgen/configured_feature/maple_trees.json', {'type': 'minecraft:random_selector', 'config': {
        'features': [tree('minecraft:fancy_oak', 0.35)], 'default': tree('minecraft:oak')}})
    placed('mountain_pines', 'projectzero:mountain_pine', count(5), square, dry, floor, here)
    placed('mountain_pines_rare', 'projectzero:mountain_pine', rare(5), square, dry, floor, here)
    placed('maple_trees', 'projectzero:maple_trees', count(9), square, dry, floor, here)
    placed('maple_trees_rare', 'projectzero:maple_trees', rare(6), square, dry, floor, here)
    placed('whisper_bamboo', 'projectzero:giant_bamboo', count(4), square, dry,
           {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, here)
    placed('rice_paddies', 'projectzero:rice_paddies', {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'})


def biomes():
    for name, (base, _replaces, _towns, colours, plants) in BIOMES.items():
        biome = two.read(two.find('biome', 'minecraft:' + base))
        biome['effects'].update(colours)
        biome['effects'].pop('grass_color_modifier', None)
        swaps = SWAPS.get(name, {})
        grown = [swaps.get(f, f) for f in biome['features'][9]]
        biome['features'][9] = [f for f in grown if f] + ['projectzero:' + p for p in plants]
        if name == 'ladder_fields':
            biome['features'][8].append('projectzero:rice_paddies')     # before anything grows
        if name in CLIMATE:
            biome['temperature'], biome['downfall'] = CLIMATE[name]
        two.write(f'worldgen/biome/{name}.json', biome)


def temples():
    for name, (where, site, spacing, separation, salt) in TEMPLES.items():
        two.write(f'tags/worldgen/biome/has_structure/{name}.json',
                  {'replace': False, 'values': ['projectzero:' + b for b in where]})
        two.write(f'worldgen/structure/{name}.json', dict(
            type='projectzero:landmark', templates=[name], **site, biomes=f'#projectzero:has_structure/{name}',
            step='surface_structures', spawn_overrides={}, terrain_adaptation='none'))
        two.write(f'worldgen/structure_set/{name}.json', {
            'structures': [{'structure': 'projectzero:' + name, 'weight': 1}],
            'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': separation, 'salt': salt}})
    # what the monks left behind
    def item(name, weight, low=1, high=1):
        return {'type': 'minecraft:item', 'name': name, 'weight': weight, 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]}
    two.write('loot_table/chests/sky_temple.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': {'type': 'minecraft:uniform', 'min': 4, 'max': 7}, 'entries': [
            item('minecraft:candle', 10, 1, 4), item('minecraft:paper', 10, 2, 7), item('minecraft:ink_sac', 6, 1, 3),
            item('projectzero:terrace_rice', 10, 2, 8), item('minecraft:honey_bottle', 5, 1, 2), item('minecraft:book', 8, 1, 3),
            item('minecraft:gold_ingot', 7, 1, 5), item('minecraft:emerald', 6, 1, 4)]},
        {'rolls': 1, 'entries': [item('minecraft:golden_apple', 6), item('minecraft:experience_bottle', 8, 2, 6),
                                 item('minecraft:name_tag', 5), item('minecraft:diamond', 4, 1, 3), item('minecraft:amethyst_shard', 8, 2, 8)]}]})


def dimension():
    kind = two.read(os.path.join(two.DATA, 'minecraft', 'dimension_type', 'overworld.json'))
    kind.update(height=HEIGHT, logical_height=HEIGHT, min_y=MIN_Y)
    two.write('dimension_type/sky_continent.json', kind)
    two.write('dimension/continent_three.json', {
        'type': 'projectzero:sky_continent',
        'generator': {'type': 'minecraft:noise', 'settings': PREFIX,
                      'biome_source': {'type': 'projectzero:sky_continent'}},
    })


if __name__ == '__main__':
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    two.vanilla = os.path.abspath(sys.argv[1])
    two.BIOMES, two.PREFIX, two.TOWN_TAG, two.TOWNS = BIOMES, PREFIX, TOWN_TAG, TOWNS
    noise_settings()
    features()
    biomes()
    two.feature_order_ok()
    two.tags()
    two.wildlife()
    two.towns()
    temples()
    dimension()
    print('Continent 3:', len(BIOMES), 'biomes,', len(TOWNS), 'town tiers')
