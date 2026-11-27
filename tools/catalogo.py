"""Exporta todos los edificios de ImCraft como estructuras (.nbt) para el comando /imcraft catalogo.

Lee lo que ya generó tools/edificios.py (partes, edificios y multiedificios de Lost Cities) y arma cada
edificio completo: sótano, pisos y azotea, con sus muebles y la tabla de botín de cada contenedor.
Los barriles marcadores ("poner/...") se conservan: el mod los cambia por el mueble real al colocarlos.

Uso:  python3 tools/catalogo.py
Salida: src/main/resources/data/imcraftprof/structures/catalogo/<edificio>.nbt
        src/main/resources/data/imcraftprof/catalogo.json (orden, nombre y tamaño de cada uno)
"""
import gzip
import io
import json
import os
import struct
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import parse, FH  # noqa: E402

DATA = os.path.join(HERE, "..", "src", "main", "resources", "data", "imcraftprof")
LC = os.path.join(DATA, "lostcities")
OUT = os.path.join(DATA, "structures", "catalogo")
DATA_VERSION = 3465  # Minecraft 1.20.1


# ---------------------------------------------------------------------------------------------- NBT mínimo

class Tag:
    def __init__(self, kind, value):
        self.kind, self.value = kind, value


def t_int(v): return Tag(3, v)
def t_str(v): return Tag(8, v)
def t_list(kind, items): return Tag(9, (kind, items))
def t_comp(d): return Tag(10, d)


def _payload(buf, tag):
    k, v = tag.kind, tag.value
    if k == 3:
        buf.write(struct.pack(">i", v))
    elif k == 8:
        b = v.encode("utf-8")
        buf.write(struct.pack(">H", len(b)) + b)
    elif k == 9:
        ik, items = v
        buf.write(struct.pack(">bi", ik if items else 0, len(items)))
        for it in items:
            _payload(buf, it)
    elif k == 10:
        for name, t in v.items():
            _named(buf, name, t)
        buf.write(b"\x00")
    else:
        raise ValueError(k)


def _named(buf, name, tag):
    b = name.encode("utf-8")
    buf.write(struct.pack(">bH", tag.kind, len(b)) + b)
    _payload(buf, tag)


def write_nbt(path, root):
    buf = io.BytesIO()
    _named(buf, "", root)
    with gzip.open(path, "wb") as f:
        f.write(buf.getvalue())


# ---------------------------------------------------------------------------------------------- armado

def load(kind, name):
    return json.load(open(os.path.join(LC, kind, name + ".json")))


def conditions():
    out = {}
    d = os.path.join(LC, "conditions")
    for fn in os.listdir(d):
        c = json.load(open(os.path.join(d, fn)))
        out["imcraftprof:" + fn[:-5]] = c["values"][0]["value"]
    return out


def building_blocks(bname, ox, oz, cond, blocks):
    """Bloques de un edificio de 1 chunk en (ox, oz). y = 0 es la base de la planta baja."""
    b = load("buildings", bname)
    pal = {e["char"]: e for e in b["palette"]["palette"]}
    floors = 0
    for p in b["parts"]:
        part = load("parts", p["part"].split(":")[1])
        if p.get("cellar"):
            y0 = -FH
        elif p.get("ground"):
            y0 = 0
        elif "floor" in p:
            y0 = p["floor"] * FH
        else:  # azotea
            y0 = None
        if y0 is None:
            top_part = part
            continue
        floors = max(floors, y0 // FH + 1)
        put(part, y0, ox, oz, pal, cond, blocks)
    put(top_part, floors * FH, ox, oz, pal, cond, blocks)


def put(part, y0, ox, oz, pal, cond, blocks):
    for dy, layer in enumerate(part["slices"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch == " ":
                    continue
                e = pal[ch]
                if e["block"] == "minecraft:air":
                    continue
                loot = cond.get(e["loot"]) if e.get("loot") else None
                blocks[(ox + x, y0 + dy, oz + z)] = (e["block"], loot)


def export(key, cw, ch, cond):
    blocks = {}
    if cw * ch == 1:
        building_blocks(key, 0, 0, cond, blocks)
    else:
        m = load("multibuildings", key)
        for cx in range(m["dimx"]):
            for cz in range(m["dimz"]):
                building_blocks(m["buildings"][cx][cz].split(":")[1], cx * 16, cz * 16, cond, blocks)
    ymin = min(y for (_, y, _) in blocks)
    ymax = max(y for (_, y, _) in blocks)
    states, index, out = [], {}, []
    for (x, y, z), (state, loot) in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        if state not in index:
            index[state] = len(states)
            states.append(state)
        entry = {"pos": t_list(3, [t_int(x), t_int(y - ymin), t_int(z)]), "state": t_int(index[state])}
        if loot:
            entry["nbt"] = t_comp({"LootTable": t_str(loot)})
        out.append(t_comp(entry))
    palette = []
    for s in states:
        name, props = parse(s)
        e = {"Name": t_str(name)}
        if props:
            e["Properties"] = t_comp({k: t_str(v) for k, v in props.items()})
        palette.append(t_comp(e))
    size = [cw * 16, ymax - ymin + 1, ch * 16]
    root = t_comp({
        "DataVersion": t_int(DATA_VERSION),
        "size": t_list(3, [t_int(v) for v in size]),
        "palette": t_list(10, palette),
        "blocks": t_list(10, out),
        "entities": t_list(10, []),
    })
    write_nbt(os.path.join(OUT, key + ".nbt"), root)
    return size, -ymin


def titles():
    out = {}
    try:
        import edificios
        for s in edificios.specs():
            out[s.key] = s.plan.title
    except Exception as e:  # noqa: BLE001
        print("sin nombres de edificios:", e)
    p = os.path.join(HERE, "importados.json")
    if os.path.exists(p):
        for k, v in json.load(open(p)).items():
            out[k] = v.get("nombre", k)
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    sizes = json.load(open(os.path.join(DATA, "edificios.json")))
    cond = conditions()
    names = titles()
    index = []
    for key, (cw, ch) in sorted(sizes.items(), key=lambda kv: (kv[1][0] * kv[1][1], kv[0])):
        size, below = export(key, cw, ch, cond)
        index.append({"clave": key, "nombre": names.get(key, key), "ancho": size[0], "alto": size[1],
                      "fondo": size[2], "sotano": below})
        print(f"{key}: {size[0]}x{size[1]}x{size[2]} (sótano {below})")
    json.dump(index, open(os.path.join(DATA, "catalogo.json"), "w"), indent=1, ensure_ascii=False)
    print(f"{len(index)} edificios")


if __name__ == "__main__":
    main()
