"""Convierte una estructura guardada (.nbt de bloque de estructura) en edificio de Lost Cities.

Uso:  python3 importar.py archivo.nbt clave "Nombre" [frente] [factor] [--sin-muebles]
  frente: lado de la casa que da a la calle: norte (por omisión), sur, este u oeste.

El edificio ocupa los chunks que hagan falta (con banqueta alrededor), se gira para que el
frente quede al norte (como los demás) y después BuildingOrienter lo voltea hacia la calle.
Los bloques de mods que no están en el modpack se cambian por algo parecido.
"""
import json
import math
import os
import sys

import nbtlib

import lcgen
from lcgen import Grid, st

HERE = os.path.dirname(os.path.abspath(__file__))
IMPORTS = os.path.join(HERE, "importados.json")

ROT = {"norte": 0, "oeste": 1, "sur": 2, "este": 3}   # giros de 90° (horario) para dejar el frente al norte
CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
SLAB = {"polished_deepslate": "polished_deepslate_slab", "smooth_quartz": "smooth_quartz_slab", "oak_planks": "oak_slab",
        "deepslate_tiles": "deepslate_tile_slab", "stone": "stone_slab", "white_concrete": "smooth_quartz_slab"}


def rot_props(props, n):
    for _ in range(n):
        p = dict(props)
        for k in ("facing", "rotation", "axis"):
            if k not in props:
                continue
            v = props[k]
            if k == "facing" and v in CW:
                p[k] = CW[v]
            elif k == "rotation":
                p[k] = str((int(v) + 4) % 16)
            elif k == "axis" and v in "xz":
                p[k] = "z" if v == "x" else "x"
        if any(k in props for k in CW):       # vidrios, bardas, rejas: la conexión gira
            for d in CW:
                if d in props:
                    p[CW[d]] = props[d]
        props = p
    return props


def convert(name, props, nbt):
    """Bloque de la estructura -> (bloque, propiedades) del modpack, o None para aire."""
    ns, path = name.split(":", 1)
    if path in ("air", "cave_air", "structure_void", "structure_block", "jigsaw"):
        return None
    if ns == "copycats":       # Copycats+ no viene en el modpack: se usa el material copiado
        full = str(nbt.get("Material", {}).get("Name", "minecraft:stone")) if nbt else "minecraft:stone"
        mat = full.split(":", 1)[1] if full.startswith("minecraft:") else "polished_deepslate"
        layers = int(props.get("layers", 8))
        if layers >= 8 or "layer" not in path:
            return mat, {}
        if layers >= 4:
            return SLAB.get(mat, "smooth_stone_slab"), {"type": "bottom", "waterlogged": "false"}
        return "gray_carpet", {}
    if ns != "minecraft":
        return None
    if path == "water":
        return "water", {"level": "0"}
    if path == "snow":         # capas de nieve usadas como acabado blanco: se derriten con la luz
        return ("snow_block", {}) if int(props.get("layers", 1)) >= 8 else ("white_carpet", {})
    return path, props


def load(path, front):
    r = nbtlib.load(path)
    pal = r["palette"] if "palette" in r else r["palettes"][0]
    W, H, D = (int(v) for v in r["size"])
    n = ROT[front]
    cells = {}
    for b in r["blocks"]:
        p = pal[int(b["state"])]
        props = {str(k): str(v) for k, v in p.get("Properties", {}).items()}
        c = convert(str(p["Name"]), props, b.get("nbt"))
        if c is None:
            continue
        name, props = c
        x, y, z = (int(v) for v in b["pos"])
        cells[(x, y, z)] = (name, rot_props(props, n))
    out = {}   # girar posiciones n veces 90° en sentido horario: el frente queda en z=0
    for (x, y, z), v in cells.items():
        X, Z, w, d = x, z, W, D
        for _ in range(n):
            X, Z, w, d = d - 1 - Z, X, d, w
        out[(X, y, Z)] = v
    if n % 2:
        W, D = D, W
    # recortar a lo que tiene bloques
    xs = [k[0] for k in out]; ys = [k[1] for k in out]; zs = [k[2] for k in out]
    x0, y0, z0 = min(xs), min(ys), min(zs)
    out = {(x - x0, y - y0, z - z0): v for (x, y, z), v in out.items()}
    return out, max(xs) - x0 + 1, max(ys) - y0 + 1, max(zs) - z0 + 1


class Plan:
    def __init__(self, key, name, cw, ch):
        self.key, self.name, self.cw, self.ch = key, name, cw, ch
        self.floors = []


def spec_for(key, name, cells, W, H, D, factor):
    cw = math.ceil((W + 2) / 16)
    ch = math.ceil((D + 3) / 16)
    plan = Plan(key, name, cw, ch)
    stories = [0] * max(1, math.ceil((H - 1) / lcgen.FH))
    spec = lcgen.Spec(plan, lcgen.make_style(wall="smooth_stone"), stories, {}, factor)
    return spec


def _validate_name(state):
    """Los estados vienen de un mundo 1.20.1 real: basta con que el bloque exista."""
    name, _ = lcgen.parse(state)
    assert name in lcgen.KNOWN, f"bloque desconocido: {name}"


lcgen.validate = _validate_name


class Imported:
    """Se comporta como Builder para Writer: solo guarda el plano y las notas."""
    def __init__(self, spec):
        self.s, self.notes = spec, []


def generate(path, key, name, front="norte", factor=0.03, furnish=True):
    cells, W, H, D = load(path, front)
    spec = spec_for(key, name, cells, W, H, D, factor)
    g = Grid(spec.W, spec.D)
    ox = (spec.W - W) // 2
    for (x, y, z), (bn, props) in cells.items():
        g.set(x + ox, y, z, st(bn, **props))
    # cimiento bajo todo lo que no tenga bloque en y=0 dentro del terreno de la casa
    for x in range(spec.W):
        for z in range(spec.D):
            if g.get(x, 0, z) is None:
                g.set(x, 0, z, st("grass_block", snowy="false") if z < D else st("smooth_stone"))
    spec.style["wall"] = "smooth_stone"
    if furnish:
        import amueblar
        for n in amueblar.furnish(g, key, lcgen.make_style(), spec.W, spec.D):
            print("  ", n)
    G = lcgen.frame(spec, g)
    b = Imported(spec)
    names = lcgen.Writer(spec, G, b).write()
    return spec, G, names, (W, H, D)


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    path, key, name = args[0:3]
    front = args[3] if len(args) > 3 else "norte"
    factor = float(args[4]) if len(args) > 4 else 0.03
    spec, G, names, size = generate(path, key, name, front, factor, furnish="--sin-muebles" not in sys.argv)
    print(f"{key}: {size[0]}×{size[1]}×{size[2]} bloques -> {spec.plan.cw}×{spec.plan.ch} chunks, {len(spec.stories)} pisos, "
          f"{len(G.b)} bloques, {len({v for v in G.b.values()})} estados")
    data = json.load(open(IMPORTS)) if os.path.exists(IMPORTS) else {}
    data[key] = {"archivo": os.path.basename(path), "nombre": name, "frente": front, "factor": factor,
                 "chunks": [spec.plan.cw, spec.plan.ch]}
    json.dump(data, open(IMPORTS, "w"), indent=1, ensure_ascii=False)
