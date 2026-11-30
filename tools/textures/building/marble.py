"""Marble (大理石) textures. White base with cool grey veins: kept clearly apart from calcite (grey-white with
spots) and quartz (warm cream, no veins).

All surfaces share one vein network (ridged, domain-warped tileable noise) so they read as the same stone;
the finish differs:
  marble          natural stone: soft veins flowing across blocks, soft clouding (no dark cores, no fragments)
  polished_marble cut slab: bevelled frame, the same veins faint, glossy reflection band
  smooth_marble   almost uniform white: only a ghost of the veins
"""
import math
import random

from .common import SIZE, fractal_noise, image, mix, relief, shade

WHITE = (236, 236, 233)
VEIN = (158, 164, 176)       # vein core (cool grey; kept light so a wall does not look busy)
VEIN_SOFT = (204, 207, 212)  # vein halo
JOINT = (198, 200, 204)      # mortar / tile joints: light, never harsh on a floor


def vein_field(seed, fx, fy, turbulence, size=SIZE):
    """0..1 vein intensity along the lines fx*x + fy*y = const, bent by tileable noise (one vein per period)."""
    n = fractal_noise(seed, size=size)
    out = []
    for y in range(size):
        row = []
        for x in range(size):
            phase = 2 * math.pi * (fx * x + fy * y) / size + turbulence * 2 * math.pi * (n[y][x] - 0.5)
            row.append((1 + math.cos(phase)) / 2)
        out.append(row)
    return out


def clouds(seed, amount, cells=((2, 0.7), (4, 0.3))):
    n = fractal_noise(seed, cells)
    return [[(v - 0.5) * amount for v in row] for row in n]


def pixel_noise(seed, amount):
    rnd = random.Random(seed)
    return [[rnd.uniform(-amount, amount) for _ in range(SIZE)] for _ in range(SIZE)]


def ridge_veins(seed, octaves, warp, size=SIZE):
    """0..1 vein network: ridges (|2n - 1| near 0) of tileable fractal noise, sampled through a small tileable
    domain warp. Gives branching, crossing veins like real marble instead of one stripe or one isolated mark,
    so a large floor reads as stone rather than a repeated motif.

    The noise is sampled at (x + y, x - y): still periodic in 16 px, but the lattice of the value noise is turned
    by 45 degrees, so veins do not line up with the block edges (axis-aligned veins looked like cracks)."""
    n = fractal_noise(seed, octaves, size)
    wx = fractal_noise(seed + 7, ((2, 1.0),), size)
    wy = fractal_noise(seed + 9, ((2, 1.0),), size)
    out = []
    for y in range(size):
        row = []
        for x in range(size):
            xx = x + (wx[y][x] - 0.5) * warp
            yy = y + (wy[y][x] - 0.5) * warp
            u, v = int(round(xx + yy)) % size, int(round(xx - yy)) % size
            row.append(1 - abs(2 * n[v][u] - 1))
        out.append(row)
    return out


# One vein network shared by the marble surfaces (same stone, different finish).
# Low-frequency noise only and a small warp: the ridges are long, smooth lines that run on into the next block.
# (Feedback: finer octaves / stronger warp gave short, wriggling branches and isolated bits that looked like
# crawling worms.) FINE_VEINS is kept for the brick-free surfaces that want a little texture, at low weight.
MAIN_VEINS = ridge_veins(52, ((2, 1.0),), 2)
FINE_VEINS = ridge_veins(152, ((2, 0.8), (4, 0.2)), 2)
CLOUD = fractal_noise(252, ((2, 0.7), (4, 0.3)))


def veined(base, x, y, main_k=6, fine=0.0, core=0.0, soft=1.0, cloud=0.05, vx=0, vy=0):
    """Marble surface at (x, y) (vein network sampled at an optional offset): clouding, halo, fine veins, core."""
    sx, sy = (x + vx) % SIZE, (y + vy) % SIZE
    c = shade(base, (CLOUD[sy][sx] - 0.5) * cloud)
    m = MAIN_VEINS[sy][sx] ** main_k
    f = FINE_VEINS[sy][sx] ** 14 * fine
    c = mix(c, VEIN_SOFT, min(1.0, m * soft + f))
    if m > 0.55 and core > 0:
        c = mix(c, VEIN, min(core, (m - 0.55) * 1.6))
    return c


def marble():
    """Natural stone: soft grey veins flowing diagonally across blocks, a fainter second set, soft clouding.
    No dark cores and no short fragments."""
    grain = pixel_noise(1101, 0.008)
    return image(lambda x, y: shade(veined(WHITE, x, y, main_k=6, fine=0.25, soft=1.05), grain[y][x]))


def polished_marble():
    """Cut and polished slab: the same veins, faint, under a glossy finish (user feedback: lighter pattern, more
    shine). The gloss is a soft diagonal reflection band plus a thin second band and a small highlight in the
    upper-left corner, inside a bevelled frame. Each block is framed, so the reflection does not need to tile."""
    base = shade(WHITE, 0.02)
    grain = pixel_noise(1201, 0.003)

    def gloss(x, y):
        d = x + y
        band = max(0.0, 1 - abs(d - 10) / 3.0) * 0.045        # wide soft reflection
        thin = max(0.0, 1 - abs(d - 15) / 1.0) * 0.025        # thin parallel streak
        corner = 0.03 if (x, y) in ((2, 2), (3, 2), (2, 3)) else 0.0
        return band + thin + corner - (x + y) * 0.0015          # slightly darker towards the lower right

    def px(x, y):
        c = shade(veined(base, x, y, main_k=5, soft=0.4, cloud=0.02), grain[y][x] + gloss(x, y))
        edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
        if edge == 0:
            return shade(c, -0.07)                                # bevel frame
        if edge == 1:
            return shade(c, 0.03 if (x == 1 or y == 1) else -0.025)
        return c
    return image(px)


def smooth_marble():
    """Almost uniform white: only a ghost of the vein network and faint clouding (no visible veins)."""
    base = shade(WHITE, 0.02)
    grain = pixel_noise(1301, 0.004)
    return image(lambda x, y: shade(veined(base, x, y, main_k=4, soft=0.2, cloud=0.03),
                                    grain[y][x]))


def marble_bricks():
    """Ashlar: courses of 8 px, blocks 16 px wide, every other course offset by 8. 1 px light joints."""
    cloud = clouds(1400, 0.03)
    grain = pixel_noise(1401, 0.006)
    soft = vein_field(1402, 1, 1, 0.8)
    rnd = random.Random(1403)
    # A block is as wide as the texture, so each course holds exactly one block (which may straddle the edge of
    # the texture): tone and vein offset are per course, otherwise a block would change tone at the seam.
    tones = [rnd.uniform(-0.014, 0.014) for _ in range(2)]
    shifts = [(rnd.randrange(SIZE), rnd.randrange(SIZE)) for _ in range(2)]

    def px(x, y):
        course, ly = y // 8, y % 8
        lx, brick = (x + (8 if course % 2 else 0)) % SIZE, course
        if ly == 7 or lx == 15:
            return shade(JOINT, grain[y][x])
        ox, oy = shifts[brick]
        v = soft[(y + oy) % SIZE][(x + ox) % SIZE] ** 6
        c = shade(WHITE, tones[brick] + cloud[y][x] + grain[y][x])
        c = mix(c, VEIN_SOFT, min(0.6, v * 0.8))
        if ly == 0:
            c = shade(c, 0.018)
        elif ly == 6:
            c = shade(c, -0.03)
        return c
    return image(px)


def marble_tiles():
    """2x2 square tiles, flat, 1 px light joints. Each tile is cut from a different part of the vein network
    (and alternate tiles are turned), so neighbouring tiles never repeat the same mark."""
    grain = pixel_noise(1501, 0.005)
    rnd = random.Random(1503)
    tones = {(i, j): rnd.uniform(-0.012, 0.012) for i in range(2) for j in range(2)}
    offsets = {(i, j): (rnd.randrange(SIZE), rnd.randrange(SIZE)) for i in range(2) for j in range(2)}

    def px(x, y):
        if x % 8 == 7 or y % 8 == 7:
            return shade(JOINT, grain[y][x] + 0.02)
        i, j = x // 8, y // 8
        lx, ly = x % 8, y % 8
        sx, sy = (lx, ly) if (i + j) % 2 == 0 else (6 - ly, lx)
        ox, oy = offsets[(i, j)]
        c = veined(shade(WHITE, 0.01 + tones[(i, j)]), sx, sy, main_k=6, soft=0.8, cloud=0.03, vx=ox, vy=oy)
        return shade(c, grain[y][x])
    return image(px)


def marble_pillar():
    """Side: four vertical flutes, cylindrical shading, faint veins. Seamless vertically so stacked pillars read
    as one column."""
    grain = pixel_noise(1602, 0.005)

    def px(x, y):
        t = (x - 7.5) / 7.5
        light = -0.045 * t * t + grain[y][x]
        if x in (2, 5, 10, 13):
            light -= 0.14                       # flute (shadowed groove)
        elif x in (1, 4, 9, 12):
            light += 0.02                       # lit lip before the groove
        elif x in (0, 15):
            light -= 0.05
        return shade(veined(WHITE, x, y, main_k=6, soft=0.45, cloud=0.03, vx=5), light)
    return image(px)


def marble_pillar_top():
    """End: square plinth with a round column section (groove ring, slightly domed centre)."""
    grain = pixel_noise(1701, 0.005)
    height = [[0.0] * SIZE for _ in range(SIZE)]
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - 7.5, y - 7.5)
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            height[y][x] = 0.3 if edge == 0 else 0.6 if r >= 7.0 else 0.0 if r >= 6.0 else 1.0
    rel = relief(height)

    def px(x, y):
        h = height[y][x]
        r = math.hypot(x - 7.5, y - 7.5)
        light = (h - 1) * 0.06 + rel[y][x] * 0.045 + grain[y][x]
        if h == 1.0:
            light += 0.012 * (1 - r / 6)          # gentle dome
        c = shade(WHITE, light)
        return mix(c, VEIN_SOFT, 0.35) if 2.8 <= r < 3.4 else c   # faint growth ring of the cut section
    return image(px)


def chiseled_marble():
    """Carved relief: raised frame, sunken channel, panel with a raised diamond, corner studs, recessed centre."""
    grain = pixel_noise(1801, 0.005)
    height = [[0.0] * SIZE for _ in range(SIZE)]
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            d = abs(x - 7.5) + abs(y - 7.5)
            if edge == 0:
                h = 1.0
            elif edge == 1:
                h = 0.15
            elif d <= 2.0:
                h = 0.35                       # recessed centre
            elif d <= 5.0:
                h = 1.0                        # raised diamond
            elif edge == 2 and (x in (2, 3, 12, 13) and y in (2, 3, 12, 13)):
                h = 1.0                        # corner studs
            else:
                h = 0.65                       # panel
            height[y][x] = h
    rel = relief(height)

    def px(x, y):
        light = (height[y][x] - 1) * 0.12 + rel[y][x] * 0.065 + grain[y][x]
        return shade(veined(WHITE, x, y, main_k=6, soft=0.35, cloud=0.02, vx=9, vy=3), light)
    return image(px)


TEXTURES = {
    'marble': marble,
    'polished_marble': polished_marble,
    'marble_bricks': marble_bricks,
    'marble_tiles': marble_tiles,
    'marble_pillar': marble_pillar,
    'marble_pillar_top': marble_pillar_top,
    'chiseled_marble': chiseled_marble,
    'smooth_marble': smooth_marble,
}
