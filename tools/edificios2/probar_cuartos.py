import sys
from redeco import *
for name in sys.argv[1:]:
    S = load(f"/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/{name}.nbt")
    for R in rooms(S):
        room_info(S, R)
        print(name, "y", R["y"], "celdas", len(R["cells"]), "alto", R["height"], "puertas", len(R["doors"]), "esc", len(R["stairs"]),
              classify(R, name.startswith(("casa", "campo_casa", "departamentos", "vecindad"))), dict(R["names"]))
