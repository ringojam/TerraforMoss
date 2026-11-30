"""Phase B1 building-material textures (marble, coloured bricks, cork, concrete tiles) and preview sheets.

The block IDs are defined in Java (terraformoss.registry.BuildingBlocks); this package only decides how each
texture looks. Texture file = block/<base block id>.png (+ marble_pillar_top for the pillar ends).
"""
import os

from pngio import write_png

from . import bricks, concrete_tiles, cork, marble, preview, viewer

FAMILIES = (marble.TEXTURES, bricks.TEXTURES, cork.TEXTURES, concrete_tiles.TEXTURES)


def write_textures(block_dir):
    count = 0
    for family in FAMILIES:
        for name, fn in family.items():
            write_png(os.path.join(block_dir, name + '.png'), fn())
            count += 1
    return count


def write_previews(block_dir, out_dir, root):
    """Preview sheets (PNG) + the 3D viewer of all blocks (viewer.html). Returns the number of files written."""
    count = preview.write_all(block_dir, out_dir)
    missing = viewer.write(root, os.path.join(out_dir, 'viewer.html'))
    if missing:
        print('viewer: missing resources (run gradlew runData / build first): ' + ', '.join(missing[:5]))
    return count + 1
