"""Writes the vblocks GameTest template: 16 x 10 x 16, a stone floor at y = 0, air above (cleared by the framework).

Run: python -I tools/gen_vblocks_structure.py
"""
import gzip
import os
import struct

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "gametest", "resources", "data", "vbparity", "structure", "vblocks_box.nbt")
SIZE = (16, 10, 16)
DATA_VERSION = 3955  # 1.21.1


def tag_string(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def named(tag_type, name, payload):
    return bytes([tag_type]) + tag_string(name) + payload


def compound(entries):
    return b"".join(entries) + b"\x00"


def int_list(name, values):
    return named(9, name, bytes([3]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values))


def main():
    palette = [compound([named(8, "Name", tag_string("minecraft:stone"))])]
    blocks = []
    for x in range(SIZE[0]):
        for z in range(SIZE[2]):
            blocks.append(compound([int_list("pos", [x, 0, z]), named(3, "state", struct.pack(">i", 0))]))
    body = compound([
        named(3, "DataVersion", struct.pack(">i", DATA_VERSION)),
        int_list("size", list(SIZE)),
        named(9, "palette", bytes([10]) + struct.pack(">i", len(palette)) + b"".join(palette)),
        named(9, "blocks", bytes([10]) + struct.pack(">i", len(blocks)) + b"".join(blocks)),
        named(9, "entities", bytes([10]) + struct.pack(">i", 0)),
    ])
    root = bytes([10]) + tag_string("") + body
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with gzip.open(OUT, "wb") as f:
        f.write(root)
    print(OUT)


if __name__ == "__main__":
    main()
