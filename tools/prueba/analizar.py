"""Lee el mundo de prueba, compara cada edificio generado con el diseño y hace imágenes.

Uso: python3 analizar.py <carpeta_mundo> <encontrados.json> <salida>
"""
import io
import json
import math
import os
import re
import sys
import zlib
from statistics import median

import nbtlib

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, ".."))
import lcgen  # noqa: E402
import lcpreview  # noqa: E402
import edificios  # noqa: E402

WORLD, FOUND, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
os.makedirs(OUT, exist_ok=True)
_cache = {}


def read_chunk(cx, cz):
    key = (cx, cz)
    if key in _cache:
        return _cache[key]
    rx, rz = cx >> 5, cz >> 5
    path = f"{WORLD}/region/r.{rx}.{rz}.mca"
    res = None
    if os.path.exists(path):
        with open(path, "rb") as f:
            data = f.read()
        i = (cx & 31) + (cz & 31) * 32
        off = int.from_bytes(data[i * 4:i * 4 + 3], "big")
        if off:
            ln = int.from_bytes(data[off * 4096:off * 4096 + 4], "big")
            raw = data[off * 4096 + 5: off * 4096 + 4 + ln]
            nbt = nbtlib.File.parse(io.BytesIO(zlib.decompress(raw)))
            res = {"status": str(nbt.get("Status", "")), "sections": {}}
            for sec in nbt.get("sections", []):
                bs = sec.get("block_states")
                if bs is None:
                    continue
                pal = []
                for e in bs["palette"]:
                    name = str(e["Name"])
                    props = e.get("Properties")
                    if props:
                        name += "[" + ",".join(f"{k}={v}" for k, v in sorted(props.items())) + "]"
                    pal.append(name)
                res["sections"][int(sec["Y"])] = (pal, [int(v) & ((1 << 64) - 1) for v in bs.get("data", [])])
    _cache[key] = res
    return res


def block(x, y, z):
    ch = read_chunk(x >> 4, z >> 4)
    if not ch:
        return None
    sec = ch["sections"].get(y >> 4)
    if not sec:
        return "minecraft:air"
    pal, data = sec
    if len(pal) == 1:
        return pal[0]
    bits = max(4, math.ceil(math.log2(len(pal))))
    per = 64 // bits
    idx = ((y & 15) * 16 + (z & 15)) * 16 + (x & 15)
    v = (data[idx // per] >> ((idx % per) * bits)) & ((1 << bits) - 1)
    return pal[v] if v < len(pal) else "minecraft:air"


def name_of(s):
    return s.split("[")[0] if s else None


def surface(x, z, ytop=200):
    for y in range(ytop, -64, -1):
        b = name_of(block(x, y, z))
        if b and b != "minecraft:air" and "leaves" not in b and "grass" != b.split(":")[1] and "flower" not in b:
            return y
    return None


specs = {s.key: s for s in edificios.specs()}
found = json.load(open(FOUND))
log = open("servidor.log", errors="replace").read() if os.path.exists("servidor.log") else ""
report = ["# Prueba de generación de edificios", ""]
errs = re.findall(r"(?:error generating|Exception|ERROR\]).{0,200}", log)
report.append(f"Errores en el log: **{len(errs)}**")
for e in sorted(set(errs))[:15]:
    report.append(f"- `{e.strip()[:180]}`")
report.append("")
report.append("| Edificio | Dónde | Chunks generados | Coincide con el diseño | Piso vs calle |")
report.append("|---|---|---|---|---|")

for name, (bx, bz, typ) in found.items():
    key = name[:-2] if name.endswith("00") else name
    spec = specs[key]
    b = lcgen.Builder(spec)
    g = b.build()
    ox, oz = (bx >> 4) * 16, (bz >> 4) * 16
    statuses = [(read_chunk((ox >> 4) + i, (oz >> 4) + j) or {}).get("status") for i in range(spec.plan.cw) for j in range(spec.plan.ch)]
    gen = sum(1 for s in statuses if s and "full" in s)
    # buscar la altura donde mejor coincide el diseño
    cells = [(x, y, z, name_of(s)) for (x, y, z), s in g.b.items()]
    sample = cells[::max(1, len(cells) // 600)]
    best, best_y = -1, None
    for base in range(-60, 200):
        hit = sum(1 for (x, y, z, n) in sample if name_of(block(ox + x, base + y, oz + z)) == n)
        if hit > best:
            best, best_y = hit, base
    total = sum(1 for (x, y, z, n) in cells if name_of(block(ox + x, best_y + y, oz + z)) == n)
    pct = 100 * total // max(1, len(cells))
    # calle alrededor: superficie en los chunks vecinos
    W, D = spec.W, spec.D
    ring = []
    for t in range(0, max(W, D), 3):
        for (x, z) in ((t, -4), (t, D + 3), (-4, t), (W + 3, t)):
            if 0 <= t < (W if z in (-4, D + 3) else D):
                s = surface(ox + x, oz + z, best_y + 30)
                if s is not None:
                    ring.append(s)
    street = median(ring) if ring else None
    walk = best_y + 2
    diff = None if street is None else int(walk - (street + 1))
    rel = "?" if diff is None else ("al nivel" if diff == 0 else (f"{diff} arriba" if diff > 0 else f"{-diff} abajo ⚠"))
    report.append(f"| {spec.plan.title} | {bx}, {bz} (y={best_y}) | {gen}/{spec.plan.cw * spec.plan.ch} | {pct}% | {rel} |")
    # imagen de lo generado
    G = lcgen.Grid(W + 8, D + 8)
    ymin, ymax = best_y - 7, best_y + max(y for (_, y, _) in g.b) + 1
    for y in range(ymin, ymax + 1):
        for z in range(-4, D + 4):
            for x in range(-4, W + 4):
                s = block(ox + x, y, oz + z)
                if s and name_of(s) not in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air"):
                    G.b[(x + 4, y - ymin, z + 4)] = s
    iso = lcpreview.iso_img(G, W + 8, D + 8, 0, ymax - ymin)
    plans = [lcpreview.plan_img(G, W + 8, D + 8, lv.b + best_y - ymin, max(lv.floor_ys) + best_y - ymin, f"{lv.idx}") for lv in b.levels]
    from PIL import Image
    wtot = iso.width + sum(p.width + 6 for p in plans)
    img = Image.new("RGB", (wtot, max([iso.height] + [p.height for p in plans])), (34, 36, 42))
    img.paste(iso, (0, 0))
    xo = iso.width
    for p in plans:
        img.paste(p, (xo, 0))
        xo += p.width + 6
    img.save(f"{OUT}/{key}.png")

missing = [n for n in ["policia", "hospital_chico", "libreria", "videoclub", "ferreteria", "armas", "bar"] + [k + "00" for k in ("hospital_grande", "bomberos", "gasolinera", "supermercado", "escuela", "iglesia", "motel", "carcel", "reten", "granja")] if n not in found]
report.append("")
report.append("No encontrados: " + (", ".join(missing) if missing else "ninguno"))
open(f"{OUT}/README.md", "w").write("\n".join(report) + "\n")
print("\n".join(report))
