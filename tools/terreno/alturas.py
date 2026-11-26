"""Lee los mapas de altura de las regiones generadas y saca estadísticas (para comparar terrenos)."""
import sys, glob, struct, zlib, io
import nbtlib

def heights(world):
    hs = []
    for f in glob.glob(f"{world}/region/*.mca"):
        data = open(f, "rb").read()
        for i in range(1024):
            off = int.from_bytes(data[i*4:i*4+3], "big")
            if off == 0:
                continue
            ln = int.from_bytes(data[off*4096:off*4096+4], "big")
            comp = data[off*4096+4]
            raw = data[off*4096+5: off*4096+4+ln]
            nbt = nbtlib.File.parse(io.BytesIO(zlib.decompress(raw)))
            if str(nbt.get("Status", "")) not in ("minecraft:full", "full"):
                continue
            hm = nbt["Heightmaps"].get("OCEAN_FLOOR") or nbt["Heightmaps"].get("WORLD_SURFACE")
            ws = nbt["Heightmaps"]["WORLD_SURFACE"]
            vals = []
            for long in ws:
                v = int(long) & ((1 << 64) - 1)
                for k in range(7):
                    vals.append((v >> (9 * k)) & 511)
            hs.extend(h - 64 - 1 for h in vals[:256])
    return hs

for w in sys.argv[1:]:
    hs = sorted(heights(w))
    n = len(hs)
    if not n:
        print(w, "sin datos"); continue
    q = lambda p: hs[int(p * (n - 1))]
    print(f"{w}: columnas={n} min={hs[0]} p10={q(.1)} p50={q(.5)} p90={q(.9)} p99={q(.99)} max={hs[-1]}  bajo_el_mar={sum(h < 62 for h in hs)*100//n}%")
