"""Deterministic original 16x16 pixel art and Minecraft 26.3 resource definitions."""
from pathlib import Path
import json
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
MOD = 'dejvax_road_builder'


def write_json(path, data):
    target = ROOT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def png(path, pixels):
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    data = b''.join(b'\x00' + bytes(v for color in row for v in color) for row in pixels)
    target = ROOT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
                      + chunk(b'IDAT', zlib.compress(data)) + chunk(b'IEND', b''))


def generate():
    names = {}
    cz = {}
    for shade, value, label, czech in [('dark', 43, 'Dark', 'Tmavý'), ('standard', 66, 'Standard', 'Běžný'), ('light', 98, 'Light', 'Světlý')]:
        for prefix, english, local in [('asphalt', 'Asphalt', 'asfalt'), ('white_marking', 'White Road Marking', 'bílé značení'), ('yellow_marking', 'Yellow Road Marking', 'žluté značení'),
                                       ('crosswalk', 'Pedestrian Crossing', 'přechod pro chodce'), ('stop_line', 'Stop Line', 'stopčára'), ('turn_arrow', 'Turn Lane Arrow', 'odbočovací šipka')]:
            name = prefix + '_' + shade
            names[name] = f'{label} {english}'
            cz[name] = f'{czech} {local}'
            rng = random.Random(26)
            pixels = [[(max(0, min(255, value + rng.randint(-7, 7))),) * 3 + (255,) for _ in range(16)] for _ in range(16)]
            if prefix in ('white_marking', 'yellow_marking'):
                color = (240, 238, 222, 255) if prefix == 'white_marking' else (247, 191, 39, 255)
                for z in range(16):
                    for x in range(6, 10):
                        pixels[z][x] = color
            white = (240, 238, 222, 255)
            if prefix == 'crosswalk':
                for z in range(16):
                    for x in range(16):
                        if x % 8 < 4: pixels[z][x] = white
            if prefix == 'stop_line':
                for z in range(6, 11):
                    for x in range(16): pixels[z][x] = white
            if prefix == 'turn_arrow':
                # Straight + left branch, pointing north in the unrotated model.
                for z in range(2, 15):
                    for x in range(7, 10): pixels[z][x] = white
                for z in range(2, 6):
                    for x in range(8 - (z - 2), 9 + (z - 2)): pixels[z][x] = white
                for z in range(8, 11):
                    for x in range(2, 9): pixels[z][x] = white
                for z in range(6, 13):
                    for x in range(2, 3 + max(0, 3-abs(z-9))): pixels[z][x] = white
            png(f'assets/{MOD}/textures/block/{name}.png', pixels)
    extras = {'curb': ('Curb', 'Obrubník', 177), 'sidewalk_tiles': ('Sidewalk Tiles', 'Chodníkové dlaždice', 158),
              'shoulder': ('Road Shoulder', 'Krajnice', 115), 'storm_drain': ('Storm Drain', 'Silniční vpusť', 62),
              'traffic_island': ('Traffic Island', 'Dopravní ostrůvek', 110), 'median_strip': ('Median Strip', 'Dělicí pás', 95)}
    for name, (english, local, value) in extras.items():
        names[name] = english
        cz[name] = local
        rng = random.Random(name)
        pixels = []
        for z in range(16):
            row = []
            for x in range(16):
                v = value + rng.randint(-10, 10)
                if name == 'sidewalk_tiles' and (z % 8 == 0 or (x + (4 if z >= 8 else 0)) % 8 == 0): v -= 35
                if name == 'curb' and (x in (0, 15) or z in (0, 15)): v -= 28
                if name == 'storm_drain':
                    v = 24 if 2 <= x <= 13 and 2 <= z <= 13 and x % 3 != 0 else 96
                color = (v, v, v, 255)
                if name in ('traffic_island', 'median_strip'):
                    color = (v - 35, v + 18, v - 38, 255) if 1 < x < 14 and 1 < z < 14 else (175, 177, 174, 255)
                row.append(color)
            pixels.append(row)
        png(f'assets/{MOD}/textures/block/{name}.png', pixels)
    for name in names:
        model = f'{MOD}:block/{name}'
        marked = 'marking' in name or name.startswith(('crosswalk_', 'stop_line_'))
        arrow = name.startswith('turn_arrow_')
        variants = {'': {'model': model}}
        if marked:
            variants = {'axis=x': {'model': model, 'y': 90}, 'axis=z': {'model': model}, 'axis=y': {'model': model}}
        if arrow:
            variants = {f'facing={face}': {'model': model, 'y': angle} for face, angle in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]}
        write_json(f'assets/{MOD}/blockstates/{name}.json', {'variants': variants})
        texture = f'{MOD}:block/{name}'
        data = {'parent': 'minecraft:block/cube_all', 'textures': {'all': texture}}
        if marked or arrow:
            asphalt = f'{MOD}:block/asphalt_' + name.rsplit('_', 1)[1]
            data = {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': asphalt, 'bottom': asphalt, 'top': texture}}
        if name in ('traffic_island', 'median_strip'):
            data = {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': f'{MOD}:block/curb', 'bottom': f'{MOD}:block/curb', 'top': texture}}
        write_json(f'assets/{MOD}/models/block/{name}.json', data)
        write_json(f'assets/{MOD}/items/{name}.json', {'model': {'type': 'minecraft:model', 'model': model}})
        write_json(f'data/{MOD}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
        write_json(f'data/{MOD}/recipe/{name}.json', {'type': 'minecraft:stonecutting', 'ingredient': 'minecraft:stone', 'result': {'id': f'{MOD}:{name}', 'count': 1}})
    write_json('data/minecraft/tags/block/mineable/pickaxe.json', {'replace': False, 'values': [f'{MOD}:{name}' for name in names]})
    tool = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]
    for y in range(2, 14):
        for x in range(6, 10): tool[y][x] = (242, 180, 35, 255) if y < 9 else (65, 72, 81, 255)
    for y in range(2, 5):
        for x in range(3, 13): tool[y][x] = (235, 239, 242, 255)
    png(f'assets/{MOD}/textures/item/road_editor.png', tool)
    write_json(f'assets/{MOD}/models/item/road_editor.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{MOD}:item/road_editor'}})
    write_json(f'assets/{MOD}/items/road_editor.json', {'model': {'type': 'minecraft:model', 'model': f'{MOD}:item/road_editor'}})
    write_json(f'data/{MOD}/recipe/road_editor.json', {'type': 'minecraft:crafting_shaped', 'pattern': [' I ', ' S ', ' S '], 'key': {'I': 'minecraft:iron_ingot', 'S': 'minecraft:stick'}, 'result': {'id': f'{MOD}:road_editor', 'count': 1}})
    for lang, labels, tool_name in [('en_us', names, 'Road Editor'), ('cs_cz', cz, 'Silniční editor')]:
        entries = {f'block.{MOD}.{key}': val for key, val in labels.items()}
        entries[f'item.{MOD}.road_editor'] = tool_name
        write_json(f'assets/{MOD}/lang/{lang}.json', entries)
    print(f'Generated {len(names)} blocks, editor, recipes, loot tables and two languages.')


if __name__ == '__main__':
    generate()
