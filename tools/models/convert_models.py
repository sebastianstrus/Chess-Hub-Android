#!/usr/bin/env python3
"""Converts the USDZ chess pieces of the iOS app into GLB meshes and JPEG textures for Android.

    python3 tools/models/convert_models.py [--ios ~/Desktop/Chess-Hub]

iOS ships twelve USDZ files, each with its own copy of three textures (~160 MB). The white and the
black set share their geometry and texture coordinates, so Android needs only six meshes and two
sets of textures (a few MB). Runs on macOS: uses `usdcat` and `sips`, which are part of the system.

Output
    app/src/main/assets/models/<piece>.glb                    metres, Y up, base at y = 0
    app/src/main/assets/models/<colour>_{albedo,roughness,normal}.jpg
"""

import argparse
import json
import math
import re
import struct
import subprocess
import tempfile
import zipfile
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent.parent / "app" / "src" / "main" / "assets" / "models"
PIECES = ["pawn", "rook", "knight", "bishop", "queen", "king"]
TEXTURES = {"diff": "albedo", "rough": "roughness", "nor_gl": "normal"}


def read_array(text, name):
    body = re.search(re.escape(name) + r" = \[(.*?)\]", text, re.S).group(1)
    if "(" in body:
        return [tuple(float(x) for x in item.split(",")) for item in re.findall(r"\(([^)]*)\)", body)]
    return [int(x) for x in body.split(",")]


def sub(a, b):
    return tuple(x - y for x, y in zip(a, b))


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def normalized(a):
    length = math.sqrt(dot(a, a)) or 1.0
    return tuple(x / length for x in a)


def load_mesh(usda):
    """Returns (vertices, indices); a vertex is (position, normal, uv) with Y pointing up."""
    points = read_array(usda, "point3f[] points")
    normals = read_array(usda, "normal3f[] normals")
    uvs = read_array(usda, "texCoord2f[] primvars:st")
    uv_indices = read_array(usda, "int[] primvars:st:indices")
    counts = read_array(usda, "int[] faceVertexCounts")
    corners = read_array(usda, "int[] faceVertexIndices")

    y_up = lambda v: (v[0], v[2], -v[1])          # USD file is Z up
    lookup, vertices, indices = {}, [], []
    start = 0
    for count in counts:
        face = []
        for corner in range(start, start + count):
            u, v = uvs[uv_indices[corner]]
            vertex = (y_up(points[corners[corner]]), normalized(y_up(normals[corner])), (u, 1.0 - v))
            key = tuple(round(x, 5) for part in vertex for x in part) + (corners[corner],)
            if key not in lookup:
                lookup[key] = len(vertices)
                vertices.append(vertex)
            face.append(lookup[key])
        for i in range(1, count - 1):
            indices += [face[0], face[i], face[i + 1]]
        start += count
    return vertices, indices


def tangents(vertices, indices):
    tan = [[0.0] * 3 for _ in vertices]
    bitan = [[0.0] * 3 for _ in vertices]
    for i in range(0, len(indices), 3):
        tri = indices[i:i + 3]
        p0, p1, p2 = (vertices[j][0] for j in tri)
        t0, t1, t2 = (vertices[j][2] for j in tri)
        e1, e2 = sub(p1, p0), sub(p2, p0)
        du1, dv1 = sub(t1, t0)
        du2, dv2 = sub(t2, t0)
        det = du1 * dv2 - du2 * dv1
        if abs(det) < 1e-14:
            continue
        r = 1.0 / det
        # glTF: V grows downwards, so the bitangent is measured against -V.
        t = [(e1[k] * dv2 - e2[k] * dv1) * r for k in range(3)]
        b = [-(e2[k] * du1 - e1[k] * du2) * r for k in range(3)]
        area = math.sqrt(dot(cross(e1, e2), cross(e1, e2)))
        t, b = normalized(t), normalized(b)
        for j in tri:
            for k in range(3):
                tan[j][k] += t[k] * area
                bitan[j][k] += b[k] * area
    result = []
    for (_, n, _), t, b in zip(vertices, tan, bitan):
        t = tuple(t[k] - n[k] * dot(n, t) for k in range(3))
        if dot(t, t) < 1e-20:
            t = cross(n, (0.0, 0.0, 1.0)) if abs(n[2]) < 0.9 else cross(n, (1.0, 0.0, 0.0))
        t = normalized(t)
        w = 1.0 if dot(cross(n, t), b) >= 0 else -1.0
        result.append(t + (w,))
    return result


def write_glb(path, name, vertices, indices):
    tan = tangents(vertices, indices)
    positions = [v[0] for v in vertices]
    chunks, views, accessors = [], [], []

    def add(data, component, kind, count, target, **extra):
        offset = sum(len(c) for c in chunks)
        chunks.append(data + b"\0" * (-len(data) % 4))
        views.append({"buffer": 0, "byteOffset": offset, "byteLength": len(data), "target": target})
        accessors.append({"bufferView": len(views) - 1, "componentType": component, "type": kind, "count": count, **extra})

    flat = lambda rows: struct.pack(f"<{sum(len(r) for r in rows)}f", *(x for r in rows for x in r))
    n = len(vertices)
    add(flat(positions), 5126, "VEC3", n, 34962,
        min=[min(p[k] for p in positions) for k in range(3)], max=[max(p[k] for p in positions) for k in range(3)])
    add(flat([v[1] for v in vertices]), 5126, "VEC3", n, 34962)
    add(flat(tan), 5126, "VEC4", n, 34962)
    add(flat([v[2] for v in vertices]), 5126, "VEC2", n, 34962)
    add(struct.pack(f"<{len(indices)}H", *indices), 5123, "SCALAR", len(indices), 34963)

    blob = b"".join(chunks)
    document = {
        "asset": {"version": "2.0", "generator": "Chess Hub tools/models/convert_models.py"},
        "scene": 0, "scenes": [{"nodes": [0]}], "nodes": [{"mesh": 0, "name": name}],
        "meshes": [{"name": name, "primitives": [{
            "attributes": {"POSITION": 0, "NORMAL": 1, "TANGENT": 2, "TEXCOORD_0": 3}, "indices": 4, "material": 0}]}],
        "materials": [{
            "name": "white",
            "pbrMetallicRoughness": {"baseColorTexture": {"index": 0}, "metallicFactor": 0.0, "roughnessFactor": 1.0},
            "normalTexture": {"index": 1}}],
        "textures": [{"source": 0}, {"source": 1}],
        "images": [{"uri": "white_albedo.jpg"}, {"uri": "white_normal.jpg"}],
        "buffers": [{"byteLength": len(blob)}], "bufferViews": views, "accessors": accessors,
    }
    text = json.dumps(document, separators=(",", ":")).encode()
    text += b" " * (-len(text) % 4)
    total = 12 + 8 + len(text) + 8 + len(blob)
    path.write_bytes(struct.pack("<4sII", b"glTF", 2, total) + struct.pack("<I4s", len(text), b"JSON") + text
                     + struct.pack("<I4s", len(blob), b"BIN\0") + blob)
    return n, len(indices) // 3


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--ios", default="~/Desktop/Chess-Hub")
    source = Path(parser.parse_args().ios).expanduser() / "Chess Hub/Resources/3DModels"
    ASSETS.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        for piece in PIECES:
            with zipfile.ZipFile(source / f"piece_{piece}_white.usdz") as archive:
                model = next(n for n in archive.namelist() if n.endswith(".usdc"))
                (tmp / f"{piece}.usdc").write_bytes(archive.read(model))
            usda = tmp / f"{piece}.usda"
            subprocess.run(["usdcat", tmp / f"{piece}.usdc", "-o", usda], check=True)
            n, t = write_glb(ASSETS / f"{piece}.glb", piece, *load_mesh(usda.read_text()))
            print(f"{piece}: {n} vertices, {t} triangles")
        for colour in ("white", "black"):
            with zipfile.ZipFile(source / f"piece_king_{colour}.usdz") as archive:
                for suffix, name in TEXTURES.items():
                    entry = next(n for n in archive.namelist() if n.endswith(f"_{suffix}_4k.png"))
                    png = tmp / f"{colour}_{name}.png"
                    png.write_bytes(archive.read(entry))
                    quality = "95" if name == "normal" else "88"
                    subprocess.run(["sips", "-s", "format", "jpeg", "-s", "formatOptions", quality, png,
                                    "--out", ASSETS / f"{colour}_{name}.jpg"], check=True, stdout=subprocess.DEVNULL)
    size = sum(f.stat().st_size for f in ASSETS.iterdir())
    print(f"{size / 1e6:.1f} MB in {ASSETS}")


if __name__ == "__main__":
    main()
