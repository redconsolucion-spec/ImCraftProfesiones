"""Arregla llegadas de escalera: si un tramo termina contra un bloque completo una altura arriba
(hay que saltar), ese bloque se cambia por un escalón del mismo material que el tramo.
Solo toca bloques que son piso de verdad (el piso sigue detrás), no cumbreras de techo."""
import sys
from schemio import read_schem, write_schem

D = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
NOFULL = ("stairs", "slab", "door", "fence", "wall", "pane", "bars", "carpet", "lantern", "torch", "sign", "button",
          "pot", "flower", "grass", "rail", "plate", "ladder", "light", "lamp", "bed", "chair", "table", "couch",
          "shelf", "sofa", "leaves", "glass", "chain", "banner", "head", "skull", "candle", "vine", "snow")


def air(b):
    if b is None: return True
    n = b.split("[")[0].split(":")[-1]
    return n in ("air", "cave_air", "void_air") or "carpet" in n or n.endswith("pressure_plate")


def full(b):
    return not air(b) and not any(k in b.split("[")[0] for k in NOFULL)


def prop(b, k):
    return b.split(k + "=")[1].split(",")[0].split("]")[0] if k + "=" in b else None


def arreglar_bloques(bl):
    cambios = []
    for (x, y, z), b in list(bl.items()):
        if not b.split("[")[0].endswith("_stairs") or prop(b, "half") != "bottom": continue
        dx, dz = D[prop(b, "facing")]
        t = (x + dx, y + 1, z + dz)
        if not full(bl.get(t)): continue
        if not (air(bl.get((x, y + 1, z))) and air(bl.get((x, y + 2, z)))): continue      # se puede pisar el escalón
        if not (air(bl.get((t[0], y + 2, t[2]))) and air(bl.get((t[0], y + 3, t[2])))): continue
        # el piso continúa: hacia adelante o a un lado hay otro bloque pisable a la misma altura
        sig = [(t[0] + ax, t[2] + az) for ax, az in ((dx, dz), (dz, dx), (-dz, -dx))]
        if not any(full(bl.get((sx, y + 1, sz))) and air(bl.get((sx, y + 2, sz))) and air(bl.get((sx, y + 3, sz)))
                   for sx, sz in sig): continue
        # techo: la escalera de techo no tiene a nadie parado; exigir que no sea pendiente (no hay escalón abajo atrás del mismo tipo 2 veces)
        bl[t] = b.split("[")[0] + f"[facing={prop(b, 'facing')},half=bottom,shape=straight,waterlogged=false]"
        cambios.append(t)
    return cambios


def arreglar(path, dry=False):
    d = read_schem(path)
    ox, oy, oz = d["off"]
    bl = {(x + ox, y + oy, z + oz): s for (x, y, z), s in d["blocks"].items()}
    cambios = arreglar_bloques(bl)
    if cambios and not dry:
        bes = {(x + ox, y + oy, z + oz): v for (x, y, z), v in d["bes"].items()}
        ents = []
        for e in d["ents"]:
            e = dict(e); px, py, pz = e["Pos"]
            e["Pos"] = [float(px) + ox, float(py) + oy, float(pz) + oz]
            ents.append(e)
        write_schem(path, bl, bes, ents)
    return [(x - ox, y - oy, z - oz) for x, y, z in cambios]


if __name__ == "__main__":
    dry = "--dry" in sys.argv
    for p in sys.argv[1:]:
        if p.startswith("--"): continue
        c = arreglar(p, dry)
        print(p.split("/out/")[-1], len(c), c[:8])
