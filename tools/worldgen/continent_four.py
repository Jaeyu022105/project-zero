"""Writes the data for continent 4, the Nordic islands and volcanoes (DESIGN-DOCUMENT §36k).

    python tools/worldgen/continent_four.py <vanilla data folder>

The folder is the `data/` of Minecraft 1.21.1 unzipped, as for continent_two.py and continent_three.py, whose helpers this
uses. Run it again after changing the overworld's noise_settings or an overridden biome this continent is built from.

The land is `projectzero:isle_land` (Java, worldgen/terrain/IsleLandFunction), the biomes are laid out on that same land by
`projectzero:isle_continent`, and `projectzero:isle_ground` puts down black sand, ash, lava, moss, ice and snow.
"""
import copy
import json
import os
import sys

import continent_three as three
import continent_two as two

PREFIX = 'projectzero:continent_four'
NORTH = dict(sky_color=0x86A9CC, fog_color=0xC9D6DE, water_color=0x2E6C86, water_fog_color=0x0E2C3A)
SMOKE = dict(sky_color=0x7E8088, fog_color=0x8D8683, water_color=0x3A6470, water_fog_color=0x14262B, grass_color=0x7C8A5C,
             foliage_color=0x6F7D50)

# name: (base biome, [] (nothing is replaced: the biome source is our own), towns allowed, colours, extra plants)
BIOMES = {
    'greenholm': ('plains', [], True, dict(NORTH, grass_color=0x7DBB52, foliage_color=0x68A548), ['snowcotton_patch']),
    'ling_moor': ('meadow', [], True, dict(NORTH, grass_color=0x93A45C, foliage_color=0x7B9A54, fog_color=0xCFCFD8), []),
    'birkshade': ('birch_forest', [], True, dict(NORTH, grass_color=0x86B45A, foliage_color=0x9DB64C), []),
    'pinefell': ('taiga', [], True, dict(NORTH, grass_color=0x6E9A68, foliage_color=0x557F5C), []),
    'greyfell': ('windswept_hills', [], False, dict(NORTH, grass_color=0x84966C, foliage_color=0x6C8462), []),
    'whitefell': ('snowy_slopes', [], False, dict(NORTH, grass_color=0xA4B7A8, fog_color=0xDFE9F2), []),
    'hoarcap': ('snowy_plains', [], False, dict(NORTH, grass_color=0xA9BDB8, fog_color=0xE4EEF7), []),
    'black_strand': ('stony_shore', [], False, dict(NORTH, grass_color=0x7DA85C), []),
    'fjord': ('cold_ocean', [], False, dict(NORTH, water_color=0x2A7C80, water_fog_color=0x0D3438), []),
    'cinderlands': ('stony_shore', [], False, SMOKE, []),
    'emberflow': ('stony_shore', [], False, dict(SMOKE, sky_color=0x8A6E68, fog_color=0x8E6A5C), []),
    'crater_lake': ('stony_shore', [], False, dict(NORTH, water_color=0x1F8FA0, water_fog_color=0x0C3A42), []),
    'mosslava': ('stony_shore', [], False, dict(NORTH, grass_color=0x8FAE4A, foliage_color=0x7D9A48),
                 ['fern_carpet', 'lone_geyser', 'sulfur_spikes_patch']),
}
CLIMATE = {'black_strand': (0.3, 0.6), 'cinderlands': (0.9, 0.3), 'emberflow': (1.2, 0.0), 'crater_lake': (0.9, 0.5), 'mosslava': (0.4, 0.8),
           'greenholm': (0.4, 0.7), 'ling_moor': (0.35, 0.7), 'birkshade': (0.4, 0.7)}
TOWN_TAG = 'has_structure/continent_four_town'
TOWNS = {
    'continent_four_fishing_village': (1, 192, 128, 340918857),
    'continent_four_harbour_town': (2, 320, 192, 812250461),
    'continent_four_jarl_city': (3, 480, 320, 118733951),
    'continent_four_high_hall': (4, 800, 560, 690441277),
}
# Whose homes and herds are here: added to the lists of forge/biome_modifier.
LIVES = {
    'cinderhorn_drake_nest': ['cinderlands'],
    'hailwing_drake_nest': ['whitefell', 'hoarcap'],
    'cragback_drake_nest': ['greyfell'],
    # skerryfin_drake_* and kilnheart_drake_* are kept by hand; the Kilnheart's biomes are the tag kilnheart_lives
}


def part(name):
    return {'type': 'projectzero:isle_land', 'noise': PREFIX + '/land', 'ranges': PREFIX + '/ranges', 'part': name}


def terrain():
    folder = 'worldgen/density_function/continent_four/'
    for noise in ('land', 'ranges'):
        two.write(f'worldgen/noise/continent_four/{noise}.json', {'firstOctave': 0, 'amplitudes': [1.0]})
    for name in ('height', 'factor', 'continents', 'ranges', 'form', 'warmth', 'wet'):
        two.write(folder + name + '.json', three.flat(part(name)))
    top, scale = three.MIN_Y + three.HEIGHT, three.BLOCKS_PER_DEPTH
    two.write(folder + 'depth.json', {'type': 'minecraft:add', 'argument1': {
        'type': 'minecraft:y_clamped_gradient', 'from_y': three.MIN_Y, 'to_y': top,
        'from_value': -three.MIN_Y / scale, 'to_value': -top / scale}, 'argument2': PREFIX + '/height'})
    two.write(folder + 'sloped_cheese.json', {'type': 'minecraft:add', 'argument1': {
        'type': 'minecraft:mul', 'argument1': 4.0, 'argument2': {'type': 'minecraft:quarter_negative', 'argument': {
            'type': 'minecraft:mul', 'argument1': PREFIX + '/depth', 'argument2': PREFIX + '/factor'}}},
        'argument2': 'minecraft:overworld/base_3d_noise'})


def noise_settings():
    settings = copy.deepcopy(two.read(two.find('noise_settings', 'minecraft:overworld')))
    terrain()
    three.PREFIX = PREFIX
    router = three.relink(settings['noise_router'])
    router.update(continents=PREFIX + '/continents', erosion=PREFIX + '/ranges', ridges=PREFIX + '/form',
                  temperature=PREFIX + '/warmth', vegetation=PREFIX + '/wet', depth=PREFIX + '/depth')
    text = json.dumps(router)
    assert '352' not in text and 'overworld_large_biomes' not in text, 'the overworld router has changed: check relink()'
    settings['noise_router'] = router
    settings['noise']['height'] = three.HEIGHT
    rule = settings['surface_rule']
    two.surface(rule)
    assert rule['type'] == 'minecraft:sequence' and 'bedrock' in json.dumps(rule['sequence'][0])
    rule['sequence'].insert(1, {'type': 'projectzero:isle_ground'})
    two.write('worldgen/noise_settings/continent_four.json', settings)


def biomes():
    for name, (base, _replaces, _towns, colours, plants) in BIOMES.items():
        biome = two.read(two.find('biome', 'minecraft:' + base))
        biome['effects'].update(colours)
        biome['effects'].pop('grass_color_modifier', None)
        if name in ('cinderlands', 'emberflow'):
            biome['features'][9] = [f for f in biome['features'][9] if f == 'minecraft:glow_lichen']
            biome['effects']['particle'] = {'options': {'type': 'minecraft:ash'}, 'probability': 0.02 if name == 'emberflow' else 0.008}
            biome['has_precipitation'] = False
        have = biome['features'][9]
        biome['features'][9] = have + ['projectzero:' + p for p in plants if 'projectzero:' + p not in have]
        if name in CLIMATE:
            biome['temperature'], biome['downfall'] = CLIMATE[name]
        two.write(f'worldgen/biome/{name}.json', biome)


def lives():
    """Adds our biomes to a hand-kept list without reformatting the rest of the file."""
    for name, where in LIVES.items():
        path = os.path.join(two.OURS, 'forge', 'biome_modifier', name + '.json')
        data = two.read(path)
        new = ['projectzero:' + b for b in where if 'projectzero:' + b not in data['biomes']]
        if new:
            data['biomes'] += new
            two.write(path, data)


def dimension():
    two.write('dimension/continent_four.json', {
        'type': 'projectzero:sky_continent',       # as tall as the third continent
        'generator': {'type': 'minecraft:noise', 'settings': PREFIX,
                      'biome_source': {'type': 'projectzero:isle_continent'}},
    })


if __name__ == '__main__':
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    two.vanilla = os.path.abspath(sys.argv[1])
    two.BIOMES, two.PREFIX, two.TOWN_TAG, two.TOWNS = BIOMES, PREFIX, TOWN_TAG, TOWNS
    noise_settings()
    biomes()
    two.feature_order_ok()
    two.tags()
    two.wildlife()
    lives()
    two.towns()
    dimension()
    print('Continent 4:', len(BIOMES), 'biomes,', len(TOWNS), 'town tiers')
