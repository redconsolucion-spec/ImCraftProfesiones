"""Vecindad: se conservan los muros divisorios originales (cuartos de renta alrededor del patio)
y cada cuarto se amuebla como vivienda mínima con su propia puerta."""
import collections
from redeco import save, nm, B, AIR, STEP, fix_missing
from exterior import is_air, is_door, is_solid_wall, decorate
from casa_auto import Casa, components, _W, FENCES, TRIMS
from caminar import walk

c = Casa("vecindad")
c.kitchen_max = 2
sh = c.sh
y = 2
cells = set().union(*sh.region(y))
# quitar muebles viejos, conservar muros (bloques completos) y puertas
for (x, z) in cells:
    for yy in range(y, y + 4):
        p = (x, yy, z)
        v = c.get(*p)
        if p in sh.shell or is_air(v) or is_door(v): continue
        if all(is_solid_wall(c.get(x, k, z)) for k in range(y, y + 4)): continue     # muro divisorio de piso a techo
        c.put(*p, AIR)
open_cells = {q for q in cells if is_air(c.get(q[0], y, q[1])) and is_air(c.get(q[0], y + 1, q[1]))}
units = [u for u in components(open_cells) if len(u) >= 4]
zf = min(p[2] for p, _ in sh.ext_doors)
door_in = {ci for p, ci in sh.ext_doors if p[2] == zf}          # puertas a la calle
log = []
for i, u in enumerate(sorted(units, key=lambda u: (min(q[1] for q in u), min(q[0] for q in u)))):
    if u & door_in:
        # zaguán de entrada
        c.furnish(y, u, [], c.doors_for(u, y, []), set(), 4, "hall")
        c.rooms.append((y, u, "zaguan")); continue
    c.bed_i = i                     # cada cuarto con otro estilo de cama
    c.wood = c.rng.choice(["spruce", "oak", "birch", "dark_oak", "jungle", "acacia"])
    c.furnish(y, u, ["cocina"], c.doors_for(u, y, []), set(), 4, "cocina+")
    c.furnish(y, u, ["cama", "comedor"] if len(u) >= 9 else ["cama"], c.doors_for(u, y, []), set(), 4, "cama")
    for (x, z) in u: c.put(x, y - 1, z, f"minecraft:{c.wood}_planks")
    c.rooms.append((y, u, "cuarto"))
fix_missing(c.S, c.rng, c.style())
f, g = c.rng.choice(FENCES)
decorate(_W(c), trim="brick", shutter="spruce", fence="minecraft:" + f, gate=g, pilaster=None, shutters=True)
seen = set()
for p, ci in sh.ext_doors: seen |= walk(c.b, (ci[0], p[1], ci[1]))
fails = [(yy, t, len(u)) for (yy, u, t) in c.rooms if not any((x, yy, z) in seen for x, z in u)]
save(c.S, "out_casas/vecindad.nbt")
print("cuartos:", sum(1 for r in c.rooms if r[2] == "cuarto"), "recorrido:", "OK" if not fails else fails)
print("\n".join(c.log))
