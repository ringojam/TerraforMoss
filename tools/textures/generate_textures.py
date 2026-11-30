"""Generates Terraformoss placeholder textures (16x16 RGBA PNG). Deterministic: same output on every run.

Usage (from the project root):
    py -I tools/textures/generate_textures.py

Output: src/main/resources/assets/terraformoss/textures/{item,block,gui}/
Building materials (Phase B1) come from the `building` package next to this file; their preview sheets go to
build/previews/building/ (never packed into the jar).
Only Python's standard library is used. Placeholder art only; replace with real textures later.
Ore textures are *overlays*: the block models put them on top of the vanilla stone / deepslate / netherrack
textures, so no vanilla image is copied into this repository.
"""
import math
import os
import random
import sys

# `py -I` (isolated mode) does not put the script directory on sys.path; the helper modules live next to it.
# No __pycache__ in the source tree.
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import building  # noqa: E402  (Phase B1 building materials + preview sheets)
from pngio import write_png  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'terraformoss', 'textures')
PREVIEW_OUT = os.path.join(ROOT, 'build', 'previews', 'building')
CLEAR = (0, 0, 0, 0)


def canvas(fill=CLEAR, size=16):
    return [[fill for _ in range(size)] for _ in range(size)]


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


# ---- Phase 2: processing ------------------------------------------------------------------------------

def moss_plate():
    # Nearly square plate (12x12): green face, darker pressed edge at the bottom, light diagonal sheen.
    px = canvas()
    rnd = random.Random(500)
    for y in range(2, 14):
        for x in range(2, 14):
            if y in (2, 13) and x in (2, 13):
                continue
            c = (84, 128, 48) if y < 12 else (52, 86, 32)
            if y < 12 and (x - y) in (-1, 0):
                c = (140, 186, 90)
            px[y][x] = rgba(scale(c, rnd.choice((0.92, 1.0, 1.06))))
    outline(px, rgba((30, 52, 20)))
    return px


STONE = [(104, 104, 104), (118, 118, 118), (128, 128, 128), (138, 138, 138)]


def stone_base(seed, dark=1.0):
    rnd = random.Random(seed)
    px = canvas()
    for y in range(16):
        for x in range(16):
            px[y][x] = rgba(scale(rnd.choice(STONE), dark))
    return px


def frame(px, color):
    for i in range(16):
        px[0][i] = px[15][i] = px[i][0] = px[i][15] = rgba(color)


# Tier 1 machines are primitive: wood and stone, no metal.
WOOD = [(150, 112, 66), (162, 122, 72), (140, 104, 60), (172, 132, 80)]
WOOD_DARK = (92, 66, 36)


def wood_base(seed, dark=1.0, horizontal=True):
    """Plank-like wood: grain lines along rows (or columns), seams every 4 pixels."""
    rnd = random.Random(seed)
    px = canvas()
    for y in range(16):
        for x in range(16):
            line = y if horizontal else x
            c = rnd.choice(WOOD) if line % 4 else WOOD_DARK
            px[y][x] = rgba(scale(c, dark))
    return px


def moss_press_side():
    # Wooden frame (posts and beams) holding two pressing boards with moss squeezed between them.
    px = wood_base(510, horizontal=False)
    rnd = random.Random(511)
    for y in range(16):
        for x in range(16):
            post = x in (0, 1, 14, 15)
            beam = y in (0, 1, 14, 15)
            if post or beam:
                px[y][x] = rgba(WOOD_DARK if (x in (0, 15) or y in (0, 15)) else (118, 86, 48))
    for x in range(2, 14):
        px[4][x] = px[11][x] = rgba((182, 146, 96))   # pressing boards
        px[5][x] = px[12][x] = rgba((120, 88, 50))
    for y in range(6, 11):
        for x in range(3, 13):
            px[y][x] = rgba(rnd.choice(GREENS[1:4]))
    for y in range(2, 4):
        px[y][7] = px[y][8] = rgba((70, 52, 28))      # screw rod
    return px


def moss_press_top():
    # Top beam with the wooden screw handle (cross bar) in the middle.
    px = wood_base(520)
    frame(px, WOOD_DARK)
    for i in range(3, 13):
        px[7][i] = px[8][i] = rgba((110, 80, 44))
    for y in range(6, 10):
        for x in range(6, 10):
            px[y][x] = rgba((80, 58, 30))
    return px


def moss_press_bottom():
    px = wood_base(530, dark=0.8)
    frame(px, WOOD_DARK)
    return px


def moss_grinder_side():
    # Two stacked millstones (upper / lower) with a seam where the moss powder comes out.
    px = stone_base(540)
    for x in range(16):
        px[7][x] = rgba((60, 60, 60))
        px[8][x] = rgba((88, 88, 88))
    rnd = random.Random(541)
    for x in range(1, 15, 2):
        if rnd.random() < 0.6:
            px[8][x] = rgba(GREENS[rnd.randrange(2, 5)])  # powder in the seam
    frame(px, (72, 72, 72))
    return px


def moss_grinder_top():
    # Round upper millstone with a feed hole and a wooden handle.
    px = stone_base(550, dark=0.9)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.6:
                px[y][x] = rgba((70, 70, 70))
            elif d > 6.8:
                px[y][x] = rgba((96, 96, 96))
            elif d < 1.6:
                px[y][x] = rgba(GREENS[0])          # feed hole with moss
    for y in range(2, 6):
        px[y][11] = px[y][12] = rgba(WOOD[1])       # handle
    px[2][11] = px[2][12] = rgba(WOOD_DARK)
    return px


def moss_grinder_bottom():
    px = stone_base(560, dark=0.75)
    frame(px, (60, 60, 60))
    return px


def moss_forming_table_top():
    # Wooden work surface with a moss plate, a chisel and a small mallet.
    px = wood_base(570)
    frame(px, WOOD_DARK)
    for y in range(3, 8):
        for x in range(3, 9):
            px[y][x] = rgba(GREENS[2] if (x + y) % 3 else GREENS[3])   # moss plate being shaped
    for i in range(6):
        px[9 + i // 2][9 + i] = rgba((120, 120, 124))                 # chisel blade (stone)
    px[9][8] = rgba(WOOD_DARK)
    for y in range(3, 7):
        px[y][12] = rgba(WOOD_DARK)                                    # mallet handle
    for x in range(11, 14):
        px[2][x] = px[3][x] = rgba((112, 112, 116))                    # mallet head (stone)
    return px


def moss_forming_table_side():
    # Table top edge, legs and a shelf with moss balls.
    px = canvas(rgba((0, 0, 0)))
    wood = wood_base(580)
    for y in range(16):
        for x in range(16):
            px[y][x] = wood[y][x]
    for x in range(16):
        px[0][x] = px[3][x] = rgba(WOOD_DARK)
    for y in range(4, 16):
        for x in range(2, 14):
            if x not in (2, 3, 12, 13):
                px[y][x] = rgba(scale(WOOD[2], 0.55))                 # shadow under the table
    for x in range(4, 12):
        px[10][x] = rgba(WOOD[3])                                      # shelf
    for x in (5, 8, 10):
        px[9][x] = rgba(GREENS[3])
    return px


def moss_forming_table_bottom():
    px = wood_base(590, dark=0.8)
    frame(px, WOOD_DARK)
    return px


def hand_crank_wood():
    # Hand crank mounting plate / arm: planks with a dark frame and four wooden pegs.
    px = wood_base(610)
    frame(px, WOOD_DARK)
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[y][x] = rgba((70, 50, 26))
    return px


def hand_crank_part():
    # Axle and grip made of compacted moss (like the moss rod / gear), with light bands.
    rnd = random.Random(620)
    px = canvas()
    for y in range(16):
        for x in range(16):
            c = GREENS[2] if (y // 3) % 2 else GREENS[1]
            px[y][x] = rgba(scale(c, rnd.choice((0.9, 1.0, 1.08))))
    for x in range(16):
        px[0][x] = px[15][x] = rgba((30, 52, 20))
    return px


def moss_dust():
    # Small pile of green powder.
    px = canvas()
    rnd = random.Random(600)
    for y in range(7, 14):
        half = (y - 6) * 0.9
        for x in range(16):
            if abs(x - 7.5) <= half and rnd.random() < 0.9:
                px[y][x] = rgba(rnd.choice(GREENS[1:]))
    for (x, y) in ((3, 5), (12, 4), (10, 6), (5, 3)):
        px[y][x] = rgba(GREENS[3])
    outline(px, rgba((40, 66, 26)))
    return px


def moss_plate_n(fold):
    # Thicker plate per fold; edge band and dots show the fold (like the moss stone colours).
    px = moss_plate()
    darken = 1.0 - 0.18 * (fold - 1)
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[y][x]
            if a and (r, g, b) != (30, 52, 20):
                px[y][x] = rgba(scale((r, g, b), darken))
    base = (52, 86, 32)
    for i in range(fold - 1):
        y = min(13 + i, 14)
        for x in range(2, 14):
            px[y][x] = rgba(scale(base, 0.8 - 0.15 * i))
    for k in range(fold):
        for dx in (0, 1):
            px[7][4 + 3 * k + dx] = px[8][4 + 3 * k + dx] = rgba((190, 230, 140))
    outline(px, rgba((30, 52, 20)))
    return px


def moss_gear():
    # Gear: ring with 8 teeth and a hole.
    px = canvas()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            tooth = (int(round(math.degrees(math.atan2(dy, dx)) / 22.5)) % 2 == 0)
            if 2.2 < d <= 5.2 or (5.2 < d <= 7.0 and tooth):
                px[y][x] = rgba(GREENS[2] if d < 4 else GREENS[1])
    outline(px, rgba((30, 52, 20)))
    return px


def moss_rod():
    # Diagonal rod of compacted moss powder.
    px = canvas()
    for i in range(2, 14):
        x, y = i, 15 - i
        px[y][x] = rgba(GREENS[3])
        if y + 1 < 16:
            px[y + 1][x] = rgba(GREENS[1])
    outline(px, rgba((30, 52, 20)))
    return px


def processing_gui():
    """256x256 sheet: 176x236 background at (0,0); progress bar fill sprite (118x6) at (0,240).

    Layout must match ProcessingMenu / ProcessingScreen (slot and bar positions).
    """
    w, h = 176, 236
    px = canvas(size=256)
    bg, light, shadow, black = (198, 198, 198), (255, 255, 255), (85, 85, 85), (0, 0, 0)
    for y in range(h):
        for x in range(w):
            px[y][x] = rgba(bg)
    # vanilla-like panel border with rounded corners
    for x in range(2, w - 2):
        px[0][x] = px[h - 1][x] = rgba(black)
        px[1][x] = rgba(light)
        px[h - 2][x] = rgba(shadow)
    for y in range(2, h - 2):
        px[y][0] = px[y][w - 1] = rgba(black)
        px[y][1] = rgba(light)
        px[y][w - 2] = rgba(shadow)
    for (x, y) in ((0, 0), (1, 0), (0, 1), (w - 1, 0), (w - 2, 0), (w - 1, 1),
                   (0, h - 1), (1, h - 1), (0, h - 2), (w - 1, h - 1), (w - 2, h - 1), (w - 1, h - 2)):
        px[y][x] = CLEAR
    px[1][1] = rgba(black)
    px[h - 2][w - 2] = rgba(black)

    def sunken(x0, y0, sw, sh, inner=(139, 139, 139)):
        for y in range(y0, y0 + sh):
            for x in range(x0, x0 + sw):
                if y == y0 or x == x0:
                    c = (55, 55, 55)
                elif y == y0 + sh - 1 or x == x0 + sw - 1:
                    c = light
                else:
                    c = inner
                px[y][x] = rgba(c)

    # Rows: environment text 18, slots 32, state 54, progress 66, bar 77, requirements 89/99, button 112,
    # inventory label 142, player inventory 154 / hotbar 212 (ProcessingMenu / ProcessingScreen).
    sunken(43, 31, 18, 18)    # input slot (item at 44,32)
    sunken(115, 31, 18, 18)   # output slot (item at 116,32)
    for r in range(3):
        for c in range(9):
            sunken(7 + 18 * c, 153 + 18 * r, 18, 18)
    for c in range(9):
        sunken(7 + 18 * c, 211, 18, 18)
    # arrow between the slots (JEI click area: ProcessingMenu.ARROW_X/Y/WIDTH/HEIGHT = 68, 33, 23, 13)
    for y in range(37, 42):
        for x in range(68, 84):
            px[y][x] = rgba((139, 139, 139))
    for i in range(7):
        for y in range(39 - i, 40 + i):
            px[y][90 - i] = rgba((139, 139, 139))
    # progress bar frame (fill area 118x6 at 29,78)
    sunken(28, 77, 120, 8, inner=(100, 100, 100))
    # (the work button at y 112..129 is a vanilla widget drawn by the screen)
    # progress bar fill sprite
    for y in range(240, 246):
        for x in range(118):
            px[y][x] = rgba(lerp((150, 210, 90), (60, 120, 40), (y - 240) / 5))
    return px


# ---- Phase 6: environmental transformation and the primitive route ------------------------------------

CLAY = [(150, 156, 170), (160, 166, 180), (142, 148, 162), (168, 172, 186)]
DIRT = [(134, 96, 67), (121, 85, 58), (150, 108, 74), (110, 77, 52)]
LEAF_MOLD = [(62, 42, 26), (52, 35, 22), (72, 50, 30), (44, 30, 18)]


def noise_base(palette, seed, dark=1.0):
    rnd = random.Random(seed)
    px = canvas()
    for y in range(16):
        for x in range(16):
            px[y][x] = rgba(scale(rnd.choice(palette), dark))
    return px


def moss_patches(px, seed, count, radius, colors):
    """Soft moss clumps on a block face (wraps around the edges so tiles join)."""
    rnd = random.Random(seed)
    for _ in range(count):
        cx, cy = rnd.uniform(0, 16), rnd.uniform(0, 16)
        r = rnd.uniform(radius * 0.6, radius)
        for y in range(16):
            for x in range(16):
                dx = min(abs(x - cx), 16 - abs(x - cx))
                dy = min(abs(y - cy), 16 - abs(y - cy))
                if math.hypot(dx, dy) <= r and rnd.random() < 0.85:
                    px[y][x] = rgba(rnd.choice(colors))


def mossy_clay():
    # Grey-blue clay with moss stuck to the surface.
    px = noise_base(CLAY, 700)
    moss_patches(px, 701, 6, 3.2, GREENS[1:4])
    return px


def altered_mossy_clay():
    # The moss has soaked in: deeper green, hardened clay with dark cracks.
    px = noise_base([lerp(c, (60, 100, 50), 0.6) for c in CLAY], 710, dark=0.85)
    moss_patches(px, 711, 7, 3.5, [(40, 78, 34), (48, 90, 40), (34, 66, 30)])
    rnd = random.Random(712)
    for _ in range(3):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for _ in range(6):
            px[y % 16][x % 16] = rgba((30, 44, 28))
            x += rnd.choice((-1, 0, 1))
            y += 1
    return px


def moss_attached_dirt():
    # Dirt with moss only partly attached (fewer, smaller patches than mossy clay).
    px = noise_base(DIRT, 720)
    moss_patches(px, 721, 4, 2.4, GREENS[1:4])
    return px


def leaf_mold():
    # Dark brown soil with bits of decayed leaves and twigs.
    px = noise_base(LEAF_MOLD, 730)
    rnd = random.Random(731)
    for _ in range(14):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[y][x] = rgba(rnd.choice([(110, 78, 40), (96, 84, 38), (130, 92, 50)]))
    for _ in range(3):
        x, y = rnd.randrange(15), rnd.randrange(16)
        px[y][x] = px[y][x + 1] = rgba((90, 64, 36))
    return px


def powder(seed, colors, edge):
    # Small pile of powder (same shape as moss dust).
    px = canvas()
    rnd = random.Random(seed)
    for y in range(7, 14):
        half = (y - 6) * 0.9
        for x in range(16):
            if abs(x - 7.5) <= half and rnd.random() < 0.9:
                px[y][x] = rgba(rnd.choice(colors))
    for (x, y) in ((3, 5), (12, 4), (10, 6), (5, 3)):
        px[y][x] = rgba(colors[0])
    outline(px, rgba(edge))
    return px


def mossy_clay_dust():
    return powder(740, [(132, 150, 128), (118, 138, 112), (146, 160, 140), (104, 126, 100)], (56, 70, 54))


def leaf_mold_dust():
    return powder(750, [(82, 58, 34), (70, 48, 28), (94, 68, 40), (60, 40, 24)], (30, 20, 12))


def large_moss_plate():
    # Bigger and thicker than the moss plate: square 14x14 with a 3 px pressed edge.
    px = canvas()
    rnd = random.Random(760)
    for y in range(1, 15):
        for x in range(1, 15):
            if y in (1, 14) and x in (1, 14):
                continue
            c = (84, 128, 48) if y < 12 else (52, 86, 32) if y < 14 else (40, 68, 26)
            if y < 12 and (x - y) in (-1, 0, 6, 7):
                c = (140, 186, 90)
            px[y][x] = rgba(scale(c, rnd.choice((0.92, 1.0, 1.06))))
    for x in range(3, 13, 3):
        px[6][x] = px[7][x] = rgba((60, 96, 36))
    outline(px, rgba((30, 52, 20)))
    return px


def hammer():
    # Moss hammer: wooden handle from the bottom left, a head of two packed moss lumps bound by an iron band.
    px = canvas()
    rnd = random.Random(770)
    for x in range(1, 11):
        y = 15 - x
        px[y][x] = rgba(rnd.choice(WOOD))
        px[y][x - 1] = rgba(WOOD_DARK)
    cx, cy = 10.5, 5.5
    for y in range(16):
        for x in range(16):
            along = ((x - cx) + (y - cy)) / math.sqrt(2)    # head axis, across the handle
            across = ((x - cx) - (y - cy)) / math.sqrt(2)   # handle direction
            if abs(along) <= 5.0 and abs(across) <= 2.2:
                light = 1.12 if across < 0 else 0.86
                if abs(along) <= 1.6:   # iron band in the middle of the head
                    px[y][x] = rgba(scale((178, 178, 178), light))
                else:                   # large moss balls on both ends
                    px[y][x] = rgba(scale(rnd.choice(GREENS[1:4]), light))
    outline(px, rgba((26, 44, 18)))
    return px


# ---- Phase 7: primitive stations ---------------------------------------------------------------------------

DRY_WOOD = [(176, 150, 108), (186, 160, 116), (166, 140, 100), (194, 168, 124)]


def drying_rack():
    # Posts / bars: vertical grain wood.
    return wood_base(800, dark=0.9, horizontal=False)


def drying_rack_shelf():
    # Shelf: woven string over a light frame (grid pattern).
    px = wood_base(801, dark=1.05)
    for y in range(16):
        for x in range(16):
            if x % 4 == 1 or y % 4 == 1:
                px[y][x] = rgba((222, 214, 196))
    frame(px, WOOD_DARK)
    return px


def cutting_board_top():
    # Light dried wood with a few knife marks.
    rnd = random.Random(810)
    px = canvas()
    for y in range(16):
        for x in range(16):
            px[y][x] = rgba(rnd.choice(DRY_WOOD) if y % 5 else scale(DRY_WOOD[2], 0.9))
    for (x0, y0, length) in ((3, 4, 5), (8, 9, 4), (5, 12, 6)):
        for i in range(length):
            px[y0 - i // 2][x0 + i] = rgba((128, 104, 72))
    return px


def cutting_board_side():
    px = canvas()
    for y in range(16):
        for x in range(16):
            px[y][x] = rgba(scale(DRY_WOOD[x % 4], 0.82))
    return px


def knife():
    # Flint blade (top right) on a short stick handle (bottom left).
    px = canvas()
    rnd = random.Random(820)
    for i in range(2, 8):
        px[15 - i][i] = rgba(rnd.choice(WOOD))
        px[15 - i][i - 1] = rgba(WOOD_DARK)
    for i in range(7, 14):
        for w in range(0, 2 if i < 12 else 1):
            px[15 - i - w][i] = rgba(scale((92, 92, 100), 1.25 if w == 0 else 0.9))
    outline(px, rgba((30, 30, 34)))
    return px


def moss_fiber():
    # A loose bundle of thin green strands.
    px = canvas()
    rnd = random.Random(830)
    for k in range(6):
        x = 3 + k * 2
        for y in range(3, 14):
            xx = x + (1 if (y + k) % 5 == 0 else 0) - (1 if y > 10 and k % 2 else 0)
            if 0 <= xx < 16:
                px[y][xx] = rgba(rnd.choice(GREENS[1:]))
    for x in range(4, 13):
        px[8][x] = rgba((150, 120, 70))   # tie
    outline(px, rgba((30, 52, 20)))
    return px


def dried_moss_fiber():
    # Same bundle, dried to a yellow-brown.
    px = moss_fiber()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[y][x]
            if a and (r, g, b) not in ((30, 52, 20), (150, 120, 70)):
                px[y][x] = rgba(lerp((r, g, b), (176, 152, 82), 0.65))
    return px


def dried_planks():
    # A small stack of light, dried boards.
    px = canvas()
    rnd = random.Random(840)
    for board, y0 in enumerate((4, 8, 12)):
        for y in range(y0, y0 + 3):
            for x in range(2 + board, 14 - board):
                px[y][x] = rgba(scale(rnd.choice(DRY_WOOD), 1.0 if y < y0 + 2 else 0.8))
    outline(px, rgba((96, 76, 50)))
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
    items['moss_plate'] = moss_plate
    items.update({
        'moss_dust': moss_dust,
        'moss_plate_2': lambda: moss_plate_n(2),
        'moss_plate_3': lambda: moss_plate_n(3),
        'moss_gear': moss_gear,
        'moss_rod': moss_rod,
    })
    blocks.update({
        'moss_press_side': moss_press_side,
        'moss_press_top': moss_press_top,
        'moss_press_bottom': moss_press_bottom,
        'moss_grinder_side': moss_grinder_side,
        'moss_grinder_top': moss_grinder_top,
        'moss_grinder_bottom': moss_grinder_bottom,
        'moss_forming_table_side': moss_forming_table_side,
        'moss_forming_table_top': moss_forming_table_top,
        'moss_forming_table_bottom': moss_forming_table_bottom,
        'hand_crank_wood': hand_crank_wood,
        'hand_crank_part': hand_crank_part,
    })
    items.update({
        'mossy_clay_dust': mossy_clay_dust,
        'leaf_mold_dust': leaf_mold_dust,
        'large_moss_plate': large_moss_plate,
        'hammer': hammer,
    })
    blocks.update({
        'mossy_clay': mossy_clay,
        'altered_mossy_clay': altered_mossy_clay,
        'moss_attached_dirt': moss_attached_dirt,
        'leaf_mold': leaf_mold,
    })
    items.update({
        'knife': knife,
        'moss_fiber': moss_fiber,
        'dried_moss_fiber': dried_moss_fiber,
        'dried_planks': dried_planks,
    })
    blocks.update({
        'drying_rack': drying_rack,
        'drying_rack_shelf': drying_rack_shelf,
        'cutting_board_top': cutting_board_top,
        'cutting_board_side': cutting_board_side,
    })
    write_png(os.path.join(OUT, 'gui', 'processing.png'), processing_gui())
    for name, fn in items.items():
        write_png(os.path.join(OUT, 'item', name + '.png'), fn())
    for name, fn in blocks.items():
        write_png(os.path.join(OUT, 'block', name + '.png'), fn())
    print(f'wrote {len(items)} item, {len(blocks)} block and 1 gui textures to {OUT}')

    # Phase B1: building materials (tools/textures/building/). Previews are read back from the written PNGs.
    count = building.write_textures(os.path.join(OUT, 'block'))
    print(f'wrote {count} building material textures to {os.path.join(OUT, "block")}')
    previews = building.write_previews(os.path.join(OUT, 'block'), PREVIEW_OUT, ROOT)
    print(f'wrote {previews} preview files to {PREVIEW_OUT} (3D viewer: viewer.html)')


if __name__ == '__main__':
    sys.exit(main())
