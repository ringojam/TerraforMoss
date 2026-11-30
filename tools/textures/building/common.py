"""Shared helpers for the building-material textures: colour math, tileable noise, relief shading.

Every texture is 16x16 and must tile seamlessly (neighbouring blocks repeat it), so all noise / cell
functions here wrap around the edges. Randomness always comes from random.Random(fixed seed).
"""
import colorsys
import math
import random

SIZE = 16


def clamp(v):
    return max(0, min(255, int(round(v))))


def rgba(c, a=255):
    return (clamp(c[0]), clamp(c[1]), clamp(c[2]), a)


def mix(a, b, t):
    return tuple(x + (y - x) * t for x, y in zip(a, b))


def luminance(c):
    """Relative luminance 0..1 (sRGB weights, no gamma) used to pick light / dark joint colours."""
    return (0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]) / 255


def shade(c, light=0.0, sat=1.0):
    """Shifts HLS lightness by `light` (-1..1) and multiplies saturation. Keeps the hue."""
    h, l, s = colorsys.rgb_to_hls(*(v / 255 for v in c))
    l = min(1.0, max(0.0, l + light))
    s = min(1.0, max(0.0, s * sat))
    return tuple(v * 255 for v in colorsys.hls_to_rgb(h, l, s))


def image(fn, size=SIZE):
    """Builds an RGBA image from fn(x, y) -> rgb tuple."""
    return [[rgba(fn(x, y)) for x in range(size)] for y in range(size)]


def value_noise(seed, cells, size=SIZE):
    """Tileable smooth value noise in 0..1 with `cells` lattice cells per side (the lattice wraps)."""
    rnd = random.Random(seed)
    lattice = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    out = []
    for y in range(size):
        row = []
        fy = y * cells / size
        y0, ty = int(fy) % cells, fy - int(fy)
        y1 = (y0 + 1) % cells
        sy = ty * ty * (3 - 2 * ty)
        for x in range(size):
            fx = x * cells / size
            x0, tx = int(fx) % cells, fx - int(fx)
            x1 = (x0 + 1) % cells
            sx = tx * tx * (3 - 2 * tx)
            top = lattice[y0][x0] + (lattice[y0][x1] - lattice[y0][x0]) * sx
            bottom = lattice[y1][x0] + (lattice[y1][x1] - lattice[y1][x0]) * sx
            row.append(top + (bottom - top) * sy)
        out.append(row)
    return out


def fractal_noise(seed, octaves=((2, 0.55), (4, 0.3), (8, 0.15)), size=SIZE):
    """Sum of tileable value-noise octaves ((cells, weight), ...), normalised to 0..1."""
    total = sum(w for _, w in octaves)
    layers = [(value_noise(seed * 31 + i, cells, size), w) for i, (cells, w) in enumerate(octaves)]
    return [[sum(layer[y][x] * w for layer, w in layers) / total for x in range(size)] for y in range(size)]


def voronoi(seed, count, size=SIZE, jitter_min=0.0):
    """Tileable Voronoi cells. Returns (cell index grid, distance-to-centre grid, centres)."""
    rnd = random.Random(seed)
    centres = []
    while len(centres) < count:
        p = (rnd.uniform(0, size), rnd.uniform(0, size))
        if all(wrap_dist(p, q, size) >= jitter_min for q in centres):
            centres.append(p)
    idx = [[0] * size for _ in range(size)]
    dist = [[0.0] * size for _ in range(size)]
    for y in range(size):
        for x in range(size):
            best, best_d = 0, 1e9
            for i, c in enumerate(centres):
                d = wrap_dist((x + 0.5, y + 0.5), c, size)
                if d < best_d:
                    best, best_d = i, d
            idx[y][x], dist[y][x] = best, best_d
    return idx, dist, centres


def wrap_dist(p, q, size=SIZE):
    dx = abs(p[0] - q[0])
    dy = abs(p[1] - q[1])
    return math.hypot(min(dx, size - dx), min(dy, size - dy))


def cell_edges(idx, size=SIZE):
    """True where the pixel's right or lower neighbour (wrapping) is another cell: 1 px boundaries, drawn once."""
    return [[idx[y][x] != idx[y][(x + 1) % size] or idx[y][x] != idx[(y + 1) % size][x] for x in range(size)]
            for y in range(size)]


def relief(height, size=SIZE):
    """Light from the upper left: +1 on edges facing the light, -1 on edges facing away, 0 on flat areas.

    Used for carved / bevelled details (chiselled marble, pillar ends). Does not wrap: carved motifs are
    framed inside one block.
    """
    def h(x, y):
        return height[min(size - 1, max(0, y))][min(size - 1, max(0, x))]
    return [[max(-1.0, min(1.0, (h(x, y) - h(x - 1, y - 1)) * 1.0 + (h(x, y) - h(x + 1, y + 1)) * -0.6))
             for x in range(size)] for y in range(size)]
