"""juntar2.py SALIDA.schem DIR nombre1 nombre2 ... : arriba (z chica) el después, atrás el antes; filas de ~150 de ancho."""
import sys
sys.path.insert(0, "/home/claude/ciudad")
from schemio import write_schem
from redeco import load, nm
from nbtlib import String
from juntar_lib import be_id
out, d, names = sys.argv[1], sys.argv[2], sys.argv[3:]
CAT = "/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/"
blocks, bes = {}, {}
x0 = z0 = 0; rowL = 0
for name in names:
    after = load(f"{d}/{name}.nbt"); before = load(CAT + name + ".nbt")
    W, H, L = after["size"]
    if x0 + W > 150 and x0 > 0:
        x0 = 0; z0 += 2 * rowL + 20; rowL = 0
    for row, S in ((0, after), (1, before)):
        oz = z0 + (0 if row == 0 else L + 6)
        for (x, y, z), b in S["blocks"].items():
            p = (x0 + x, y, oz + z); blocks[p] = b
            if (x, y, z) in S["bes"]:
                dd = dict(S["bes"][(x, y, z)]); dd["Id"] = String(be_id(b)); bes[p] = dd
    # letrero con el nombre
    blocks[(x0, 1, z0 - 1)] = "minecraft:oak_sign[rotation=8,waterlogged=false]"
    bes[(x0, 1, z0 - 1)] = {"Id": String("minecraft:sign"), "front_text": __import__("nbtlib").Compound({"messages": __import__("nbtlib").List[String]([String('{"text":"%s"}' % name), String('""'), String('""'), String('""')])})}
    x0 += W + 6; rowL = max(rowL, L)
print(write_schem(out, blocks, bes, []), len(bes))
