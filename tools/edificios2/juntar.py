import sys
sys.path.insert(0, "/home/claude/ciudad")
from schemio import write_schem
from redeco import load, nm
from nbtlib import String

IMC = {"caja_militar": "mueble_animado", "caja_municion": "mueble_animado", "taquilla_militar": "mueble_animado",
       "taquilla_personal": "mueble_animado", "anaquel_metalico": "mueble", "cajas_carton": "mueble",
       "estanteria_libros": "mueble", "caja_herramientas": "herramientas", "gabinete_herramientas": "herramientas"}


def be_id(block):
    ns, n = nm(block).split(":")
    if ns == "minecraft": return f"minecraft:{n}"
    if ns == "handcrafted": return "handcrafted:container"
    if ns == "imcraftprof": return "imcraftprof:" + IMC.get(n, "mueble")
    if ns == "refurbished_furniture":
        for k, v in (("kitchen_drawer", "kitchen_drawer"), ("storage_cabinet", "cabinet"), ("freezer", "freezer"),
                     ("fridge", "fridge"), ("crate", "crate"), ("kitchen_sink", "kitchen_sink"), ("_drawer", "drawer")):
            if k in n: return f"refurbished_furniture:{v}"
    return nm(block)


NAMES = ["casa_dos_pisos", "pueblo_dos_aguas", "metro_deptos_altos", "farmacia"]
blocks, bes = {}, {}
x0 = 0
for name in NAMES:
    after = load(f"out/{name}.nbt")
    before = load(f"/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt")
    W, H, L = after["size"]
    for row, S in ((0, after), (1, before)):
        oz = 0 if row == 0 else 26
        for (x, y, z), b in S["blocks"].items():
            p = (x0 + x, y, oz + z)
            blocks[p] = b
            if (x, y, z) in S["bes"]:
                d = dict(S["bes"][(x, y, z)])
                d["Id"] = String(be_id(b))
                bes[p] = d
    x0 += W + 6
# piso de pasto debajo y alrededor
xs = [p[0] for p in blocks]; zs = [p[2] for p in blocks]
for x in range(min(xs) - 3, max(xs) + 4):
    for z in range(min(zs) - 3, max(zs) + 4):
        if (x, 0, z) not in blocks or blocks[(x, 0, z)] in ("minecraft:air",):
            blocks[(x, 0, z)] = "minecraft:grass_block[snowy=false]"
        blocks.setdefault((x, -1, z), "minecraft:dirt")
size, off = write_schem("/home/claude/out/imcraft_piloto/piloto_antes_despues.schem", blocks, bes, [])
print(size, off, len(bes))
