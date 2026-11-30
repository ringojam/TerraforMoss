"""Cork (コルク) textures, designed as house flooring (user feedback after the first version: the coarse
granules looked like rough aggregate, not like a floor).

Modelled on agglomerated cork flooring: a fine, even granule texture (1-2 px grains, low contrast) with small
darker specks, warm colours, clean low-contrast joints. Still clearly not wood (no grain lines, no knots)
and not sand (grains are clustered into soft cells, and the colour is warm brown).

  cork_block       fine natural cork surface (light honey brown)
  compressed_cork  denser and darker (roasted / high-density cork)
  cork_planks      floating-floor planks: 4 boards per block, staggered end joints, slight bevel
  cork_tiles       2x2 square floor tiles, slightly different tone per tile, fine joints
  white_cork       natural cork bleached to a light cream
  black_cork       dark expanded cork (dark brown to near black)
"""
import random

from .common import SIZE, image, shade, voronoi

CORK = (196, 150, 100)
COMPRESSED = (148, 102, 64)
PLANK = (202, 158, 108)
TILE = (192, 146, 96)
WHITE_CORK = (226, 214, 190)
BLACK_CORK = (60, 45, 36)


def surface(seed, base, cells=110, variance=0.035, speck=0.05, speck_dark=-0.13, light_speck=0.02):
    """Fine agglomerated cork surface: small tileable cells (1-2 px) with a slight tone each, plus dark and light
    specks. Returns px(x, y) -> rgb."""
    idx, _, centres = voronoi(seed, cells, jitter_min=0.9)
    rnd = random.Random(seed + 1)
    tone = [rnd.uniform(-variance, variance) for _ in centres]
    specks = [[rnd.random() for _ in range(SIZE)] for _ in range(SIZE)]
    grain = [[rnd.uniform(-0.008, 0.008) for _ in range(SIZE)] for _ in range(SIZE)]

    def px(x, y):
        light = tone[idx[y][x]] + grain[y][x]
        s = specks[y][x]
        if s < speck:
            light += speck_dark
        elif s > 1 - light_speck:
            light += 0.05
        return shade(base, light)
    return px


def cork_block():
    return image(surface(3000, CORK))


def compressed_cork():
    return image(surface(3100, COMPRESSED, cells=150, variance=0.03, speck=0.06, speck_dark=-0.1))


def white_cork():
    return image(surface(3400, WHITE_CORK, variance=0.025, speck=0.045, speck_dark=-0.08))


def black_cork():
    return image(surface(3500, BLACK_CORK, variance=0.03, speck=0.04, speck_dark=-0.05, light_speck=0.06))


def cork_planks():
    """4 boards of 4 px (3 px face + 1 px joint) with staggered end joints, like a floating cork floor.

    A board is as long as the texture, so each row holds one board that continues across the block edge up
    to its end joint: one tone per row keeps the board uniform across the seam."""
    fine = surface(3200, PLANK, cells=130, variance=0.025, speck=0.035)
    rnd = random.Random(3201)
    board_tone = [rnd.uniform(-0.035, 0.035) for _ in range(4)]
    ends = [15, 7, 11, 3]                       # x of the end joint of each board (staggered)

    def px(x, y):
        board, ly = y // 4, y % 4
        if ly == 3 or x == ends[board]:
            return shade(PLANK, -0.13)          # fine joint, darker but not black
        light = board_tone[board]
        if ly == 0:
            light += 0.02                       # slight bevel
        elif ly == 2:
            light -= 0.015
        return shade(fine(x, y), light)
    return image(px)


def cork_tiles():
    """2x2 floor tiles of 8 px with fine joints; each tile has its own tone (as cork tiles do)."""
    fine = surface(3300, TILE, cells=120, variance=0.03)
    tones = {(0, 0): 0.03, (1, 0): -0.02, (0, 1): -0.01, (1, 1): 0.025}

    def px(x, y):
        if x % 8 == 7 or y % 8 == 7:
            return shade(TILE, -0.12)
        return shade(fine(x, y), tones[(x // 8, y // 8)])
    return image(px)


TEXTURES = {
    'cork_block': cork_block,
    'compressed_cork': compressed_cork,
    'cork_planks': cork_planks,
    'cork_tiles': cork_tiles,
    'white_cork': white_cork,
    'black_cork': black_cork,
}
