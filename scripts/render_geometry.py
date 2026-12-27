"""Render actual planner test outputs for review (optional development dependency: Pillow)."""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
COLORS = {'ASPHALT': '#42464b', 'WHITE': '#f4f0de', 'YELLOW': '#efc83d', 'CURB': '#a5aaad',
          'SIDEWALK': '#707d88', 'SHOULDER': '#7c7965', 'DRAIN': '#24292f', 'CROSSWALK': '#eeeeee',
          'STOP': '#ffbd8b', 'ARROW': '#ffda80', 'ISLAND': '#4f945e', 'MEDIAN': '#679965'}
SCENARIOS = [('t', 'T intersection'), ('x', 'X intersection'), ('roundabout', 'Roundabout'),
             ('curve', 'Rounded bend'), ('turns', 'Turn lanes / islands / median'), ('taper', 'Width transition')]


def main():
    image = Image.new('RGB', (1500, 1100), '#141a21')
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 20)
    small = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 14)
    for index, (name, title) in enumerate(SCENARIOS):
        cells = json.loads((ROOT / f'build/geometry/{name}.json').read_text())
        min_x, max_x = min(c[0] for c in cells), max(c[0] for c in cells)
        min_z, max_z = min(c[2] for c in cells), max(c[2] for c in cells)
        size = min(450 / (max_x-min_x+1), 430 / (max_z-min_z+1))
        left, top = 20 + index % 3 * 500, 60 + index // 3 * 490
        draw.text((left, top-35), title, font=font, fill='#e7edf5')
        for x, y, z, surface, heading in cells:
            a, b = left + (x-min_x)*size, top + (z-min_z)*size
            color = COLORS[surface]
            if surface == 'CROSSWALK' and (z if heading % 2 else x) % 2: color = COLORS['ASPHALT']
            draw.rectangle((int(a), int(b), int(a+size), int(b+size)), fill=color)
            if surface in ('WHITE', 'YELLOW') and size >= 4:
                draw.rectangle((a+size*.35, b, a+size*.65, b+size) if heading % 2 == 0 else (a, b+size*.35, a+size, b+size*.65), fill=color)
        draw.text((left, top+435), f'{len(cells)} surface columns / actual planner output', font=small, fill='#98adc3')
    draw.text((20, 1030), 'Dejvax Road Builder 0.2.0 ALPHA - geometry verification; this is not an in-game screenshot.', font=font, fill='#e7edf5')
    target = ROOT / 'build/geometry/geometry-review.png'
    image.save(target)
    print(target)


if __name__ == '__main__':
    main()
