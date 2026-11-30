"""Preview sheets for checking the building textures (build/previews/building/, never packed into the jar).

Every sheet is assembled from the PNG files that were just written to the resource folder (read back from
disk), so what is previewed is exactly the game texture. Upscaling is nearest-neighbour only.
Flat face views only (no 3D / lighting): the in-game look still needs a runClient check.
"""
import os

from pngio import read_png, write_png

from . import palette
from .concrete_tiles import PATTERNS

BG = (38, 40, 44, 255)
PANEL = (54, 57, 62, 255)
TEXT = (230, 230, 230, 255)

# 3x5 pixel font for labels (rows top to bottom, '1' = ink).
FONT = {
    'A': '010101111101101', 'B': '110101110101110', 'C': '011100100100011', 'D': '110101101101110',
    'E': '111100110100111', 'F': '111100110100100', 'G': '011100101101011', 'H': '101101111101101',
    'I': '111010010010111', 'J': '001001001101010', 'K': '101101110101101', 'L': '100100100100111',
    'M': '101111111101101', 'N': '110101101101101', 'O': '010101101101010', 'P': '110101110100100',
    'Q': '010101101110011', 'R': '110101110101101', 'S': '011100010001110', 'T': '111010010010010',
    'U': '101101101101111', 'V': '101101101101010', 'W': '101101111111101', 'X': '101101010101101',
    'Y': '101101010010010', 'Z': '111001010100111', '0': '111101101101111', '1': '010110010010111',
    '2': '110001010100111', '3': '110001010001110', '4': '101101111001001', '5': '111100110001110',
    '6': '011100111101111', '7': '111001010010010', '8': '111101111101111', '9': '111101111001110',
    '_': '000000000000111', '-': '000000111000000', ' ': '000000000000000',
}


class Sheet:
    def __init__(self, width, height):
        self.w, self.h = width, height
        self.px = [[BG for _ in range(width)] for _ in range(height)]

    def blit(self, img, x0, y0):
        for y, row in enumerate(img):
            if 0 <= y0 + y < self.h:
                line = self.px[y0 + y]
                for x, p in enumerate(row):
                    if 0 <= x0 + x < self.w:
                        line[x0 + x] = p

    def rect(self, x0, y0, w, h, color):
        for y in range(max(0, y0), min(self.h, y0 + h)):
            for x in range(max(0, x0), min(self.w, x0 + w)):
                self.px[y][x] = color

    def text(self, x0, y0, s, scale=2, color=TEXT):
        for i, ch in enumerate(s.upper()):
            glyph = FONT.get(ch, FONT[' '])
            for gy in range(5):
                for gx in range(3):
                    if glyph[gy * 3 + gx] == '1':
                        self.rect(x0 + (i * 4 + gx) * scale, y0 + gy * scale, scale, scale, color)

    def save(self, path):
        write_png(path, self.px)


def tiled(img, nx, ny):
    h, w = len(img), len(img[0])
    return [[img[y % h][x % w] for x in range(w * nx)] for y in range(h * ny)]


def zoom(img, k):
    return [[p for p in row for _ in range(k)] for row in img for _ in range(k)]


def grid_of(textures, layout):
    """Composes a mosaic of blocks: layout = rows of texture names (one name per block)."""
    rows = []
    for names in layout:
        imgs = [textures[n] for n in names]
        for y in range(16):
            rows.append([p for img in imgs for p in img[y]])
    return rows


class Previews:
    def __init__(self, texture_dir, out_dir):
        self.texture_dir, self.out_dir = texture_dir, out_dir
        self.cache = {}
        self.count = 0

    def tex(self, name):
        if name not in self.cache:
            self.cache[name] = read_png(os.path.join(self.texture_dir, name + '.png'))
        return self.cache[name]

    def textures(self, names):
        return {n: self.tex(n) for n in names}

    def save(self, sheet, name):
        sheet.save(os.path.join(self.out_dir, name))
        self.count += 1

    # Single block x8 next to a 4x4 field x2, with a label: the basic comparison cell.
    def palette_sheet(self, names, columns, file_name, labels=None):
        cell_w, cell_h, pad = 128 + 8 + 128, 14 + 128, 12
        rows = (len(names) + columns - 1) // columns
        sheet = Sheet(pad + columns * (cell_w + pad), pad + rows * (cell_h + pad))
        for i, name in enumerate(names):
            x0 = pad + (i % columns) * (cell_w + pad)
            y0 = pad + (i // columns) * (cell_h + pad)
            sheet.text(x0, y0, (labels or names)[i])
            img = self.tex(name)
            sheet.blit(zoom(img, 8), x0, y0 + 14)
            sheet.blit(zoom(tiled(img, 4, 4), 2), x0 + 136, y0 + 14)
        self.save(sheet, file_name)


MARBLE = ['marble', 'polished_marble', 'marble_bricks', 'marble_tiles', 'marble_pillar', 'marble_pillar_top',
          'chiseled_marble', 'smooth_marble']
CORK = ['cork_block', 'compressed_cork', 'cork_planks', 'cork_tiles', 'white_cork', 'black_cork']


def tile_name(color, pattern):
    return f'{color}_concrete_{pattern}_tiles'


def marble_facade():
    # 16 x 12 wall: smooth plinth, pillars every 5 blocks, brick wall with a chiselled band, tiles and polished
    # panels, natural marble at the top.
    rows = []
    for y in range(12):
        row = []
        for x in range(16):
            if y == 11:
                row.append('smooth_marble')
            elif x % 5 == 0:
                row.append('marble_pillar_top' if y in (0, 10) else 'marble_pillar')
            elif y == 6:
                row.append('chiseled_marble')
            elif y in (7, 8, 9, 10):
                row.append('marble_bricks')
            elif y in (3, 4, 5):
                row.append('polished_marble' if (x // 5) % 2 == 0 else 'marble_tiles')
            else:
                row.append('marble')
        rows.append(row)
    return rows


def brick_wall():
    # Banded wall: neighbouring colours in stripes, plus a red / white / black chequer block.
    colors = palette.DYE_COLORS
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x < 8:
                row.append(f'{colors[y]}_bricks')
            else:
                row.append(f'{["red", "white", "black", "light_gray"][((x // 2) + (y // 2)) % 4]}_bricks')
        rows.append(row)
    return rows


def cork_floor():
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                row.append('black_cork')
            elif edge == 1:
                row.append('cork_planks')
            elif 5 <= x <= 10 and 5 <= y <= 10:
                row.append('white_cork' if (x + y) % 2 else 'cork_tiles')
            elif x < 5:
                row.append('compressed_cork')
            else:
                row.append('cork_block' if y < 8 else 'cork_tiles')
        rows.append(row)
    return rows


def concrete_room():
    # Room floor: bordered white frame, gray herringbone corridor, black/white checker hall, hexagonal and
    # mosaic corners, plain vanilla-like large tiles. Shows how patterns and colours meet.
    rows = []
    for y in range(16):
        row = []
        for x in range(24):
            if y == 0 or y == 15 or x == 0 or x == 23:
                row.append(tile_name('white', 'bordered'))
            elif 6 <= y <= 9:
                row.append(tile_name('light_gray', 'herringbone'))
            elif x < 8:
                row.append('white_black_checker_tiles')
            elif x < 16:
                row.append(tile_name('cyan', 'hexagonal') if y < 6 else tile_name('yellow', 'mosaic'))
            else:
                row.append(tile_name('light_blue', 'diagonal') if y < 6 else tile_name('white', 'large'))
        rows.append(row)
    return rows


def write_all(texture_dir, out_dir):
    p = Previews(texture_dir, out_dir)
    bricks = [f'{c}_bricks' for c in palette.DYE_COLORS]
    checkers = [f'white_{c}_checker_tiles' for c in palette.CHECKER_COLORS]

    p.palette_sheet(MARBLE, 2, 'marble_palette.png')
    p.palette_sheet(bricks, 4, 'brick_palette.png')
    p.palette_sheet(CORK, 2, 'cork_palette.png')
    p.palette_sheet(checkers, 4, 'checker_palette.png')

    # Patterns side by side in four representative colours (light, mid, saturated, dark).
    pattern_names = [tile_name(c, pat) for c in ('white', 'light_gray', 'cyan', 'black') for pat in PATTERNS]
    p.palette_sheet(pattern_names, 4, 'concrete_pattern_palette.png',
                    labels=[n.replace('_concrete_', ' ').replace('_tiles', '') for n in pattern_names])

    # Every colour x every pattern, each as a 2x2 block field (joints between blocks visible).
    cell, pad = 64, 8
    sheet = Sheet(110 + len(PATTERNS) * (cell + pad), 20 + len(palette.DYE_COLORS) * (cell + pad))
    for j, pat in enumerate(PATTERNS):
        sheet.text(110 + j * (cell + pad), 4, pat[:10], scale=1)
    for i, color in enumerate(palette.DYE_COLORS):
        y0 = 20 + i * (cell + pad)
        sheet.text(4, y0 + 28, color, scale=1)
        for j, pat in enumerate(PATTERNS):
            sheet.blit(zoom(tiled(p.tex(tile_name(color, pat)), 2, 2), 2), 110 + j * (cell + pad), y0)
    p.save(sheet, 'concrete_color_palette.png')

    _mixed(p, marble_facade(), 3, 'marble_wall_preview.png', MARBLE, 16)
    _mixed(p, brick_wall(), 2, 'brick_wall_preview.png', bricks, 8)
    _mixed(p, cork_floor(), 2, 'cork_floor_preview.png', CORK, 16)
    gray = [tile_name('light_gray', pat) for pat in PATTERNS]
    _mixed(p, concrete_room(), 2, 'concrete_floor_preview.png', gray + checkers[:1], 16)
    return p.count


def _mixed(p, layout, scale, file_name, field_names, n):
    """Fields of `field_names` (n x n blocks at 1:1) followed by the mixed layout at `scale`."""
    size, pad, columns = 16 * n, 12, 4
    rows = (len(field_names) + columns - 1) // columns
    mixed = zoom(grid_of(p.textures({x for r in layout for x in r}), layout), scale)
    width = max(pad + columns * (size + pad), pad + len(mixed[0]) + pad)
    sheet = Sheet(width, pad + rows * (size + 14 + pad) + 14 + len(mixed) + pad)
    for i, name in enumerate(field_names):
        x0 = pad + (i % columns) * (size + pad)
        y0 = pad + (i // columns) * (size + 14 + pad)
        sheet.text(x0, y0, name, scale=2 if len(name) * 8 <= size else 1)
        sheet.blit(tiled(p.tex(name), n, n), x0, y0 + 14)
    y0 = pad + rows * (size + 14 + pad)
    sheet.text(pad, y0, 'mixed')
    sheet.blit(mixed, pad, y0 + 14)
    p.save(sheet, file_name)
