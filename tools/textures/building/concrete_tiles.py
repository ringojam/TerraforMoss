"""Concrete tiles (コンクリートタイル): 8 patterns x 16 colours + 8 white-based checker tiles.

Floor use comes first: flat faces (tiny noise only), 1 px joints, no strong shading, the hue of the vanilla
concrete colour. Every pattern has a period that divides 16, and joints are drawn on one side of each
boundary only, so a floor of many blocks continues the pattern without doubled or broken joints. The one
exception is `bordered`, whose border runs around all four sides of every block on purpose.

A pattern is a function (x, y) -> (tile id, is_joint, extra) evaluated on the 16x16 grid; colouring is shared.
"""
import random

from . import palette
from .common import SIZE, cell_edges, image, shade

PATTERNS = ['large', 'small', 'rectangular', 'diagonal', 'hexagonal', 'bordered', 'mosaic', 'herringbone']

_rnd = random.Random(4000)
GRAIN = [[_rnd.uniform(-1.0, 1.0) for _ in range(SIZE)] for _ in range(SIZE)]
TILE_TONE = [_rnd.uniform(-1.0, 1.0) for _ in range(64)]


# ---- Patterns: (x, y) -> (tile key, joint?) ---------------------------------------------------------------

def grid(pitch_x, pitch_y, offset=0):
    """Rectangular tiles; every other row shifted by `offset` px (running bond when offset = pitch_x / 2)."""
    def fn(x, y):
        row = y // pitch_y
        xx = (x + (offset if row % 2 else 0)) % SIZE
        return (row, xx // pitch_x), xx % pitch_x == pitch_x - 1 or y % pitch_y == pitch_y - 1
    return fn


def diagonal(x, y):
    # Squares turned 45 degrees: joints on x + y = 8k and x - y = 8k (period 16 in both directions).
    u, v = (x + y) // 8, (x - y) // 8
    return ((u + v) % 2,), (x + y) % 8 == 0 or (x - y) % 8 == 0


def _hex_cells():
    # Voronoi of the lattice (8, 0) / (4, 8): hexagons 8 px wide, two rows per 16 px. Centres include the
    # wrapped copies so the cells tile; ids repeat with the period.
    centres = [(0.5, 0.5), (8.5, 0.5), (4.5, 8.5), (12.5, 8.5)]
    idx = [[0] * SIZE for _ in range(SIZE)]
    for y in range(SIZE):
        for x in range(SIZE):
            best, best_d = 0, 1e9
            for i, (cx, cy) in enumerate(centres):
                dx = min(abs(x - cx), SIZE - abs(x - cx))
                dy = min(abs(y - cy), SIZE - abs(y - cy))
                # slightly squash y so the lattice cells are closer to regular hexagons
                d = dx * dx + (dy * 0.87) ** 2
                if d < best_d - 1e-9:
                    best, best_d = i, d
            idx[y][x] = best
    return idx, cell_edges(idx)


HEX_IDX, HEX_EDGES = _hex_cells()


def hexagonal(x, y):
    return (HEX_IDX[y][x],), HEX_EDGES[y][x]


def bordered(x, y):
    # One tile per block, enclosed on all four sides by a 1 px border (user feedback: a joint on the right /
    # bottom only did not frame a single block). Two blocks side by side therefore show a 2 px border between
    # them: intended for this pattern, every block reads as one framed tile.
    return (0,), min(x, y, SIZE - 1 - x, SIZE - 1 - y) == 0


def _herringbone_brick(cx, cy):
    # Domino tiling (bricks of 2x1 cells): horizontal brick starts where (cx - cy) % 4 == 0, vertical ones
    # start where it is 3. Period 4 cells = 16 px with 4 px cells, so the zigzag continues across blocks.
    r = (cx - cy) % 4
    if r == 0:
        return ('h', cx % 4, cy % 4)
    if r == 1:
        return ('h', (cx - 1) % 4, cy % 4)
    if r == 3:
        return ('v', cx % 4, cy % 4)
    return ('v', cx % 4, (cy - 1) % 4)


def herringbone(x, y):
    cx, cy, lx, ly = x // 4, y // 4, x % 4, y % 4
    brick = _herringbone_brick(cx, cy)
    joint = (lx == 3 and _herringbone_brick((cx + 1) % 4, cy) != brick) or \
            (ly == 3 and _herringbone_brick(cx, (cy + 1) % 4) != brick) or \
            (lx == 3 and ly == 3)
    return brick, joint


PATTERN_FN = {
    'large': grid(8, 8),
    'small': grid(4, 4),
    'rectangular': grid(8, 4, 4),
    'diagonal': diagonal,
    'hexagonal': hexagonal,
    'bordered': bordered,
    'mosaic': grid(4, 4, 2),
    'herringbone': herringbone,
}

# Tile-to-tile lightness variation per pattern (mosaic is the one meant to vary visibly).
TONE_SPREAD = {'large': 0.012, 'small': 0.01, 'rectangular': 0.012, 'diagonal': 0.01, 'hexagonal': 0.012,
               'bordered': 0.0, 'mosaic': 0.045, 'herringbone': 0.016}


def _tone(key):
    return TILE_TONE[hash_key(key) % len(TILE_TONE)]


def hash_key(key):
    """Deterministic hash (Python's hash() of str is randomised per process)."""
    h = 17
    for part in key:
        for ch in str(part):
            h = (h * 31 + ord(ch)) & 0xffffffff
    return h


def tiles(color, pattern):
    face, joint = palette.tile(color)
    fn = PATTERN_FN[pattern]
    spread = TONE_SPREAD[pattern]

    def px(x, y):
        key, is_joint = fn(x, y)
        if is_joint:
            return shade(joint, GRAIN[y][x] * 0.006)
        return shade(face, _tone(key) * spread + GRAIN[y][x] * 0.007)
    return image(px)


def checker(second):
    """White / colour squares of 8 px without grout lines (feedback: a joint on one side of each square broke the
    symmetry). The period is 16 px so the checkerboard continues across blocks."""
    white, _ = palette.tile('white')
    other, _ = palette.tile(second)

    def px(x, y):
        c = white if (x // 8 + y // 8) % 2 == 0 else other
        return shade(c, GRAIN[y][x] * 0.007)
    return image(px)


TEXTURES = {}
for _pattern in PATTERNS:
    for _color in palette.DYE_COLORS:
        TEXTURES[f'{_color}_concrete_{_pattern}_tiles'] = (lambda c=_color, p=_pattern: tiles(c, p))
for _second in palette.CHECKER_COLORS:
    TEXTURES[f'white_{_second}_checker_tiles'] = (lambda s=_second: checker(s))
