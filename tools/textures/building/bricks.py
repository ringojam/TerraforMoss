"""Coloured bricks (色付きレンガ), 16 colours from one structure.

Running bond: courses of 4 px (3 px brick + 1 px mortar), bricks 8 px wide (7 px + 1 px mortar), every other
course offset by 4 px. The pattern period is exactly 16 px, so neighbouring blocks continue the bond and no
joint is doubled at block edges. Brick tones, bevel and speckles are lightness shifts (HLS), so they read the
same on white and on black bricks; per-colour values come from palette.BRICK_TUNING.
"""
import random

from . import palette
from .common import SIZE, image, shade

STRUCTURE_SEED = 2000   # same brick layout / tones / speckles for every colour


def _structure():
    rnd = random.Random(STRUCTURE_SEED)
    # 4 courses x 2 bricks per period. A brick that straddles the texture edge keeps one tone (index by period).
    tones = {(course, b): rnd.uniform(-1.0, 1.0) for course in range(4) for b in range(2)}
    speckle = [[rnd.random() for _ in range(SIZE)] for _ in range(SIZE)]
    grain = [[rnd.uniform(-1.0, 1.0) for _ in range(SIZE)] for _ in range(SIZE)]
    return tones, speckle, grain


TONES, SPECKLE, GRAIN = _structure()


def bricks(color):
    base, mortar, spread = palette.brick(color)

    def px(x, y):
        course, ly = y // 4, y % 4
        xx = (x + (4 if course % 2 else 0)) % SIZE
        lx = xx % 8
        if ly == 3 or lx == 7:
            return shade(mortar, GRAIN[y][x] * 0.015)
        light = TONES[(course, xx // 8)] * spread + GRAIN[y][x] * 0.012
        if ly == 0:
            light += 0.03         # top edge catches the light
        elif ly == 2:
            light -= 0.03         # lower edge in shadow
        if lx == 0:
            light += 0.01
        s = SPECKLE[y][x]
        if s < 0.07:
            light -= 0.06         # pits
        elif s > 0.95:
            light += 0.04         # grains
        return shade(base, light)
    return image(px)


TEXTURES = {f'{color}_bricks': (lambda color=color: bricks(color)) for color in palette.DYE_COLORS}
