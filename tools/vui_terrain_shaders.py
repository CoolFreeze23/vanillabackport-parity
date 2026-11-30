"""Adds the native 26.2 terrain sampling and chunk fade-in to the chunk-section shaders.

Patches rendertype_{solid,cutout_mipped,cutout,translucent,tripwire} in
  * resourcepacks/native_fog (the native fog shaders, used while native_fog is on), in place, and
  * resourcepacks/vui_terrain (generated from the 1.21.1 jar's shaders, used while native_fog is off).
Idempotent: a shader that already has the marker is left alone, so the script can be re-run after the fog shaders
are regenerated.  Usage:  python -I tools/vui_terrain_shaders.py <path to minecraft 1.21.1 client jar>
"""
import json
import os
import sys
import zipfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "resourcepacks")
NAMES = ["solid", "cutout_mipped", "cutout", "translucent", "tripwire"]
MARK = "// vbp: native terrain sampling + chunk fade"
UNIFORMS = [
    {"name": "ChunkVisibility", "type": "float", "count": 1, "values": [1.0]},
    {"name": "VbpTextureSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
    {"name": "VbpTerrainSampling", "type": "int", "count": 1, "values": [0]},
]


def patch_fsh(src):
    if MARK in src:
        return src
    lines = src.split("\n")
    out = []
    for line in lines:
        out.append(line)
        if line.startswith("#moj_import <fog.glsl>"):
            out.append("#moj_import <vbp_terrain.glsl>")
        if line.startswith("uniform sampler2D Sampler0;"):
            out.append(MARK)
            out.append("uniform float ChunkVisibility;")
            out.append("uniform vec2 VbpTextureSize;")
            out.append("uniform int VbpTerrainSampling;")
    text = "\n".join(out)
    old = "vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;"
    assert old in text, "unexpected terrain shader"
    text = text.replace(old, "vec4 color = vbp_sample_terrain(Sampler0, texCoord0, VbpTextureSize, VbpTerrainSampling) * vertexColor * ColorModulator;\n"
                             "    color = mix(FogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);")
    return text


def patch_json(src):
    data = json.loads(src)
    names = {u["name"] for u in data["uniforms"]}
    for u in UNIFORMS:
        if u["name"] not in names:
            data["uniforms"].append(u)
    return json.dumps(data, indent=4)


def patch_dir(core, read):
    for n in NAMES:
        base = os.path.join(core, "rendertype_" + n)
        fsh, js = read(n, "fsh"), read(n, "json")
        os.makedirs(core, exist_ok=True)
        with open(base + ".fsh", "w", encoding="utf-8", newline="\n") as f:
            f.write(patch_fsh(fsh))
        with open(base + ".json", "w", encoding="utf-8", newline="\n") as f:
            f.write(patch_json(js))


def main():
    jar = zipfile.ZipFile(sys.argv[1])
    fog = os.path.join(ROOT, "native_fog", "assets", "minecraft", "shaders", "core")

    def read_fog(n, ext):
        with open(os.path.join(fog, "rendertype_%s.%s" % (n, ext)), encoding="utf-8") as f:
            return f.read()

    patch_dir(fog, read_fog)

    legacy = os.path.join(ROOT, "vui_terrain", "assets", "minecraft", "shaders", "core")

    def read_jar(n, ext):
        return jar.read("assets/minecraft/shaders/core/rendertype_%s.%s" % (n, ext)).decode("utf-8")

    patch_dir(legacy, read_jar)
    for n in NAMES:
        with open(os.path.join(legacy, "rendertype_%s.vsh" % n), "w", encoding="utf-8", newline="\n") as f:
            f.write(read_jar(n, "vsh"))
    with open(os.path.join(ROOT, "vui_terrain", "pack.mcmeta"), "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps({"pack": {"pack_format": 34, "description": "VB Parity: native terrain sampling and chunk fade (1.21.1 fog)"}}, indent=2))


if __name__ == "__main__":
    main()
