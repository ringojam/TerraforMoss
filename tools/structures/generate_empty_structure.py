"""Writes an all-air structure template (gzipped NBT) for GameTests.

Usage (from the project root):
    py -I tools/structures/generate_empty_structure.py <name> <size>
    e.g.  py -I tools/structures/generate_empty_structure.py empty7 7
Output: src/main/resources/data/terraformoss/structure/<name>.nbt  (size x size x size, DataVersion 3955 = 1.21.1)
"""
import gzip
import os
import struct
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))


def s(v):
    b = v.encode('utf-8')
    return struct.pack('>H', len(b)) + b


def tag(t, name, payload):
    return bytes([t]) + s(name) + payload


def int_list(vals):
    return bytes([3]) + struct.pack('>i', len(vals)) + b''.join(struct.pack('>i', v) for v in vals)


def comp_list(items):
    return bytes([10]) + struct.pack('>i', len(items)) + b''.join(items)


def main():
    name, size = sys.argv[1], int(sys.argv[2])
    air = tag(8, 'Name', s('minecraft:air')) + b'\x00'
    root = (tag(3, 'DataVersion', struct.pack('>i', 3955))
            + tag(9, 'size', int_list([size, size, size]))
            + tag(9, 'palette', comp_list([air]))
            + tag(9, 'blocks', comp_list([]))
            + tag(9, 'entities', comp_list([])))
    path = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'terraformoss', 'structure', name + '.nbt')
    with gzip.GzipFile(path, 'wb', mtime=0) as f:  # mtime=0: reproducible bytes
        f.write(tag(10, '', root + b'\x00'))
    print('wrote', path)


if __name__ == '__main__':
    main()
