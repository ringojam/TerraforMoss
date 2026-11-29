"""Generates Terraformoss placeholder textures (16x16 RGBA PNG). Deterministic: same output on every run.

Usage (from the project root):
    py -I tools/textures/generate_textures.py

Output: src/main/resources/assets/terraformoss/textures/{item,block}/
Only Python's standard library is used. Placeholder art only; replace with real textures later.
Ore textures are *overlays*: the block models put them on top of the vanilla stone / deepslate / netherrack
textures, so no vanilla image is copied into this repository.
"""
import math
import os
import random
import struct
import sys
import zlib

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'terraformoss', 'textures')
CLEAR = (0, 0, 0, 0)


def write_png(path, px):
    raw = b''.join(b'\x00' + bytes(c for p in row for c in p) for row in px)

    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def canvas(fill=CLEAR):
    return [[fill for _ in range(16)] for _ in range(16)]


def rgba(c, a=255):
    return tuple(max(0, min(255, int(v))) for v in c) + (a,)


def scale(c, k):
    return tuple(v * k for v in c)


def lerp(a, b, t):
    return tuple(x + (y - x) * t for x, y in zip(a, b))


GREENS = [(52, 89, 32), (71, 112, 41), (89, 133, 51), (107, 150, 60), (128, 168, 72)]


def outline(px, color):
    """Draws a 1px outline on transparent pixels that touch an opaque pixel."""
    src = [row[:] for row in px]
    for y in range(16):
        for x in range(16):
            if src[y][x][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and src[ny][nx][3] and src[ny][nx] != color:
                    px[y][x] = color
                    break


# ---- Moss balls (items) --------------------------------------------------------------------------------

def moss_ball():
    """Phase 0 algorithm, kept byte-identical (seed 42, first consumer of the RNG)."""
    rnd = random.Random(42)
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            dx, dy = x - 7.5, y - 8.0
            d = (dx * dx + dy * dy) ** 0.5
            if d > 6.6:
                row.append(CLEAR)
                continue
            light = max(0.0, 1 - (((x - 5.5) ** 2 + (y - 5.5) ** 2) ** 0.5) / 9)
            i = min(4, max(0, int(light * 4.5 + rnd.uniform(-0.8, 0.8))))
            if d > 5.8:
                i = max(0, i - 2)
            row.append(GREENS[i] + (255,))
        px.append(row)
    return px


def shaded_shape(inside, palette, seed, jitter=0.8, light_center=(5.0, 5.0), light_radius=10.0):
    rnd = random.Random(seed)
    px = canvas()
    n = len(palette) - 1
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            light = max(0.0, 1 - math.hypot(x - light_center[0], y - light_center[1]) / light_radius)
            i = min(n, max(0, int(light * (n + 0.5) + rnd.uniform(-jitter, jitter))))
            px[y][x] = rgba(palette[i])
    return px


def large_moss_ball():
    # Bigger, lumpy outline (radius modulated by angle) and light, fluffy greens.
    def inside(x, y):
        dx, dy = x - 7.5, y - 7.5
        r = 6.6 + 0.8 * math.sin(5 * math.atan2(dy, dx))
        return math.hypot(dx, dy) <= r
    pal = [(60, 100, 36), (82, 128, 46), (104, 150, 58), (128, 172, 72), (150, 192, 88)]
    px = shaded_shape(inside, pal, 101)
    outline(px, rgba((40, 70, 25)))
    return px


def dense_moss_ball():
    # Smaller, darker, with a darker inner ring and a crisp outline.
    pal = [(36, 70, 26), (48, 88, 32), (62, 106, 40), (80, 126, 50)]
    px = shaded_shape(lambda x, y: math.hypot(x - 7.5, y - 7.5) <= 5.8, pal, 102)
    for y in range(16):
        for x in range(16):
            if px[y][x][3] and 2.6 <= math.hypot(x - 7.5, y - 7.5) <= 3.6:
                px[y][x] = rgba((30, 58, 22))
    outline(px, rgba((20, 38, 14)))
    return px


def ultra_dense_moss_ball():
    # Very dark, diagonal compression stripes and a small bright highlight.
    pal = [(24, 52, 22), (32, 64, 28), (42, 78, 34)]
    px = shaded_shape(lambda x, y: math.hypot(x - 7.5, y - 7.5) <= 5.4, pal, 103)
    for y in range(16):
        for x in range(16):
            if px[y][x][3] and (x + y) % 3 == 0:
                px[y][x] = rgba((16, 36, 16))
    px[5][6] = px[5][5] = px[6][5] = rgba((120, 180, 90))
    outline(px, rgba((10, 22, 10)))
    return px


def industrial_moss_ball():
    # Octagon with a metallic band and rivets.
    def inside(x, y):
        dx, dy = abs(x - 7.5), abs(y - 7.5)
        return dx <= 6 and dy <= 6 and dx + dy <= 9
    pal = [(26, 70, 40), (34, 86, 50), (44, 104, 60)]
    px = shaded_shape(inside, pal, 104)
    for x in range(16):
        for y in (7, 8):
            if px[y][x][3]:
                px[y][x] = rgba((150, 156, 160) if y == 7 else (110, 116, 120))
    for x in (4, 11):
        px[7][x] = rgba((220, 220, 210))
    outline(px, rgba((14, 34, 20)))
    return px


def supercompressed_moss_ball():
    # Small rhombus, near-black with a glowing core.
    px = canvas()
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 6:
                t = d / 6
                px[y][x] = rgba(lerp((150, 255, 190), (12, 30, 18), min(1.0, t * 1.6)))
    outline(px, rgba((120, 230, 170)))
    return px


# ---- Multi-fold moss stones (blocks) -------------------------------------------------------------------

PIPS = {
    1: [(7, 7)],
    2: [(4, 4), (10, 10)],
    3: [(4, 4), (7, 7), (10, 10)],
    4: [(4, 4), (10, 4), (4, 10), (10, 10)],
    5: [(4, 4), (10, 4), (7, 7), (4, 10), (10, 10)],
    6: [(4, 4), (10, 4), (4, 7), (10, 7), (4, 10), (10, 10)],
}


def moss_stone(fold):
    """Base colour darkens 2→16; frame/pip colour shows the group, pip count the step within the group.

    group A (2-5): dark seams, light-green pips = fold-1
    group B (6-10, MoE range starts at 6): gold frame + pips = fold-5
    group C (11-16): cyan frame + pips = fold-10
    """
    t = (fold - 2) / 14
    base = lerp((96, 140, 56), (22, 72, 56), t)
    rnd = random.Random(1000 + fold)
    px = canvas()
    for y in range(16):
        for x in range(16):
            px[y][x] = rgba(scale(base, rnd.choice((0.78, 0.88, 1.0, 1.1))))
    if fold <= 5:
        frame, pip, pips = scale(base, 0.55), (170, 215, 120), fold - 1
    elif fold <= 10:
        frame, pip, pips = (196, 164, 64), (236, 206, 96), fold - 5
    else:
        frame, pip, pips = (80, 210, 196), (150, 245, 230), fold - 10
    for i in range(16):
        px[0][i] = px[15][i] = px[i][0] = px[i][15] = rgba(frame)
    if fold > 5:
        inner = scale(base, 0.5)
        for i in range(1, 15):
            px[1][i] = px[14][i] = px[i][1] = px[i][14] = rgba(inner)
    for (x, y) in PIPS[pips]:
        for dx in (0, 1):
            for dy in (0, 1):
                px[y + dy][x + dx] = rgba(pip)
    return px


# ---- Ore overlays (blocks, transparent background) -----------------------------------------------------

def blob(px, cx, cy, r, colors, seed, edge=None):
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r + rnd.uniform(-0.4, 0.4):
                px[y][x] = rgba(rnd.choice(colors))
    if edge:
        outline(px, rgba(edge))


def moss_ore_overlay():
    # Ordinary green moss specks scattered in the stone.
    px = canvas()
    colors = [GREENS[1], GREENS[2], GREENS[3], GREENS[4]]
    for i, (cx, cy, r) in enumerate([(3, 3, 1.4), (11, 2.5, 1.2), (7, 7.5, 1.6), (2.5, 11, 1.2),
                                     (12, 10, 1.5), (8, 13, 1.0)]):
        blob(px, cx, cy, r, colors, 200 + i)
    return px


def dense_moss_ore_overlay():
    # Fewer, larger, darker and denser moss clumps with outlines.
    px = canvas()
    colors = [(40, 80, 28), (52, 96, 34), (64, 112, 42)]
    for i, (cx, cy, r) in enumerate([(4.5, 4.5, 2.6), (11, 9.5, 2.8), (4, 12, 1.8)]):
        blob(px, cx, cy, r, colors, 300 + i)
    outline(px, rgba((22, 44, 16)))
    return px


def crystal(px, cx, cy, h, body, light, dark):
    # Small rhombus crystal with a highlight on the upper-left facet.
    for y in range(16):
        for x in range(16):
            if abs(x - cx) + abs(y - cy) * 0.75 <= h * 0.75:
                px[y][x] = rgba(light if (x < cx and y < cy) else (dark if (x > cx and y > cy) else body))


def industrial_moss_ore_overlay():
    # Crystallised deep-green moss.
    px = canvas()
    for cx, cy, h in [(4, 4, 2), (11, 5, 2), (6, 11, 2), (12, 12, 1)]:
        crystal(px, cx, cy, h, (24, 100, 56), (110, 220, 150), (10, 56, 30))
    outline(px, rgba((8, 36, 20)))
    return px


def nether_industrial_moss_ore_overlay():
    # Special moss crystals for netherrack: teal body with a golden glint.
    px = canvas()
    for cx, cy, h in [(4, 5, 2), (11, 3, 1), (11, 10, 2), (4, 12, 1)]:
        crystal(px, cx, cy, h, (30, 160, 140), (250, 220, 110), (14, 80, 76))
    outline(px, rgba((10, 50, 44)))
    return px


def main():
    items = {
        'moss_ball': moss_ball,
        'large_moss_ball': large_moss_ball,
        'dense_moss_ball': dense_moss_ball,
        'ultra_dense_moss_ball': ultra_dense_moss_ball,
        'industrial_moss_ball': industrial_moss_ball,
        'supercompressed_moss_ball': supercompressed_moss_ball,
    }
    blocks = {f'moss_stone_{n}': (lambda n=n: moss_stone(n)) for n in range(2, 17)}
    blocks.update({
        'moss_ore_overlay': moss_ore_overlay,
        'dense_moss_ore_overlay': dense_moss_ore_overlay,
        'industrial_moss_ore_overlay': industrial_moss_ore_overlay,
        'nether_industrial_moss_ore_overlay': nether_industrial_moss_ore_overlay,
    })
    for name, fn in items.items():
        write_png(os.path.join(OUT, 'item', name + '.png'), fn())
    for name, fn in blocks.items():
        write_png(os.path.join(OUT, 'block', name + '.png'), fn())
    print(f'wrote {len(items)} item and {len(blocks)} block textures to {OUT}')


if __name__ == '__main__':
    sys.exit(main())
