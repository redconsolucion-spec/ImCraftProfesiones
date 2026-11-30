import nbtlib
from nbtlib import Compound, List, String, Int, Short, IntArray, ByteArray, Double, Float


def read_schem(path):
    f = nbtlib.load(path)
    r = f if "Width" in f else f[""]
    W, H, L = int(r["Width"]), int(r["Height"]), int(r["Length"])
    md = r.get("Metadata", {})
    off = tuple(int(md[k]) for k in ("WEOffsetX", "WEOffsetY", "WEOffsetZ")) if "WEOffsetX" in md else (0, 0, 0)
    pal = {int(v): k for k, v in r["Palette"].items()}
    data = bytes(b & 0xFF for b in r["BlockData"])
    blocks = {}
    i = idx = 0
    n = len(data)
    while i < n:
        v = 0; s = 0
        while True:
            b = data[i]; i += 1
            v |= (b & 0x7F) << s
            if not b & 0x80: break
            s += 7
        y, rem = divmod(idx, W * L); z, x = divmod(rem, W)
        st = pal[v]
        if st != "minecraft:air":
            blocks[(x, y, z)] = st
        idx += 1
    bes = {}
    for be in r.get("BlockEntities", []):
        p = tuple(int(c) for c in be["Pos"])
        d = {k: v for k, v in be.items() if k not in ("Pos",)}
        bes[p] = d
    ents = []
    for e in r.get("Entities", []):
        ents.append({k: v for k, v in e.items()})
    return dict(W=W, H=H, L=L, off=off, blocks=blocks, bes=bes, ents=ents)


def write_schem(path, blocks, bes, ents, data_version=3465):
    xs = [p[0] for p in blocks]; ys = [p[1] for p in blocks]; zs = [p[2] for p in blocks]
    x0, y0, z0 = min(xs), min(ys), min(zs)
    W, H, L = max(xs) - x0 + 1, max(ys) - y0 + 1, max(zs) - z0 + 1
    pal = {"minecraft:air": 0}
    buf = bytearray()
    get = blocks.get
    for y in range(H):
        for z in range(L):
            for x in range(W):
                st = get((x + x0, y + y0, z + z0), "minecraft:air")
                v = pal.get(st)
                if v is None:
                    v = pal[st] = len(pal)
                while True:
                    b = v & 0x7F; v >>= 7
                    if v: buf.append(b | 0x80)
                    else: buf.append(b); break
    belist = []
    for (x, y, z), d in bes.items():
        c = Compound(d)
        c["Pos"] = IntArray([x - x0, y - y0, z - z0])
        belist.append(c)
    elist = []
    for e in ents:
        c = Compound(e)
        px, py, pz = e["Pos"]
        c["Pos"] = List[Double]([Double(float(px) - x0), Double(float(py) - y0), Double(float(pz) - z0)])
        elist.append(c)
    root = Compound({
        "Version": Int(2), "DataVersion": Int(data_version), "Width": Short(W), "Height": Short(H), "Length": Short(L),
        "Metadata": Compound({"WEOffsetX": Int(x0), "WEOffsetY": Int(y0), "WEOffsetZ": Int(z0)}),
        "PaletteMax": Int(len(pal)), "Palette": Compound({k: Int(v) for k, v in pal.items()}),
        "BlockData": ByteArray([b - 256 if b > 127 else b for b in buf]),
        "BlockEntities": List[Compound](belist), "Entities": List[Compound](elist)})
    nbtlib.File(root, root_name="Schematic").save(path, gzipped=True)
    return (W, H, L), (x0, y0, z0)
