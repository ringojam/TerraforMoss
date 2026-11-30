"""Shared colour palette for the 16-colour building series (coloured bricks, concrete tiles, checker tiles).

DYE_COLORS follows net.minecraft.world.item.DyeColor (same order and serialized names). The Java side
(terraformoss.registry.BuildingBlocks) builds the block IDs from DyeColor; a mismatch makes runData fail,
because the generated models reference block/<id>.png and the existing-file check rejects missing textures.

Every per-colour value below is a tuning knob. Values are hand-adjusted, not derived from a formula, because
the same lightness / saturation change does not look equally good on every hue.
"""
from .common import luminance, shade

DYE_COLORS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
              'purple', 'blue', 'brown', 'green', 'red', 'black']

# Base colours close to the vanilla concrete blocks, so tiles and bricks combine with them (same hue).
CONCRETE = {
    'white': (207, 213, 214),
    'orange': (224, 97, 1),
    'magenta': (169, 48, 159),
    'light_blue': (36, 137, 199),
    'yellow': (241, 175, 21),
    'lime': (94, 169, 24),
    'pink': (214, 101, 143),
    'gray': (55, 58, 62),
    'light_gray': (125, 125, 115),
    'cyan': (21, 119, 136),
    'purple': (100, 32, 156),
    'blue': (45, 47, 143),
    'brown': (96, 60, 32),
    'green': (73, 91, 36),
    'red': (142, 33, 33),
    'black': (8, 10, 15),
}

# ---- Coloured bricks -----------------------------------------------------------------------------------
# (lightness shift, saturation factor, mortar colour, brick-to-brick lightness spread)
# Saturation is a little below the dye colour (instruction: "彩度はバニラの染料色よりやや抑える").
# Mortar is a neutral grey picked per colour: never very dark on white bricks, clearly lighter than black bricks.
BRICK_TUNING = {
    'white': (0.00, 0.55, (170, 170, 166), 0.030),
    'orange': (-0.02, 0.70, (160, 150, 140), 0.040),
    'magenta': (0.00, 0.66, (158, 150, 154), 0.040),
    'light_blue': (0.02, 0.75, (160, 162, 166), 0.040),
    'yellow': (-0.03, 0.72, (160, 154, 138), 0.040),
    'lime': (0.00, 0.66, (156, 160, 146), 0.040),
    'pink': (0.02, 0.78, (166, 158, 158), 0.040),
    'gray': (0.06, 0.90, (126, 126, 128), 0.045),
    'light_gray': (0.04, 0.80, (176, 175, 170), 0.040),
    'cyan': (0.02, 0.78, (150, 156, 158), 0.040),
    'purple': (0.04, 0.64, (150, 146, 156), 0.045),
    'blue': (0.05, 0.70, (146, 148, 160), 0.045),
    'brown': (0.06, 0.82, (150, 142, 134), 0.045),
    'green': (0.04, 0.82, (146, 150, 136), 0.045),
    'red': (0.03, 0.78, (160, 152, 146), 0.045),
    'black': (0.10, 0.90, (104, 104, 108), 0.050),
}


def brick(color):
    """(brick base colour, mortar colour, lightness spread) for a dye colour."""
    light, sat, mortar, spread = BRICK_TUNING[color]
    return shade(CONCRETE[color], light, sat), mortar, spread


# ---- Concrete tiles ------------------------------------------------------------------------------------
# Joint colour per colour. None = default rule: a darker shade of the tile colour on light colours, a lighter
# one on very dark colours (so black tiles still show their joints).
TILE_JOINT_OVERRIDES = {
    'white': (176, 182, 184),
    'black': (52, 54, 60),
    'gray': (36, 38, 42),
}


def tile(color):
    """(tile face colour, joint colour) for a dye colour."""
    base = CONCRETE[color]
    joint = TILE_JOINT_OVERRIDES.get(color)
    if joint is None:
        joint = shade(base, 0.10) if luminance(base) < 0.12 else shade(base, -0.10)
    return base, joint


# Second colour of the white-based checker tiles (white_<c>_checker_tiles), in registration order.
CHECKER_COLORS = ['black', 'gray', 'blue', 'red', 'green', 'yellow', 'pink', 'brown']

