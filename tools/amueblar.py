"""Amuebla una casa importada (tools/importar.py) que venía vacía: busca los cuartos, pone puertas en los
vanos de un bloque, decide qué es cada cuarto por su tamaño y le pone muebles con botín como a las demás
casas (mismos códigos de mueble que tools/casas.py) y lámparas de techo de Refurbished.

Se usa desde importar.py (opción por omisión) sobre la rejilla sin banqueta.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import DIRS, OPP, parse, st, rf  # noqa: E402
import casas  # noqa: E402

SOFT = ("carpet", "grass", "fern", "flower", "petals", "snow", "torch", "button", "pressure_plate", "rail")
NOT_FLOOR = ("water", "lava", "leaves", "carpet", "grass", "fern", "chain", "pane", "bars", "fence", "wall", "bamboo",
             "torch", "lantern", "end_rod", "petals", "bush", "flower")


def is_air(g, x, y, z):
    n = g.name(x, y, z)
    return n is None or any(k in n for k in SOFT)


def is_floor(g, x, y, z):
    n = g.name(x, y, z)
    return n is not None and not any(k in n for k in NOT_FLOOR)


def roofed(g, x, y, z, up=10):
    return any(g.name(x, yy, z) is not None and "leaves" not in g.name(x, yy, z) for yy in range(y + 2, y + up))


class _Spec:
    def __init__(self, key, style, W, D):
        self.key, self.style, self.W, self.D = key, style, W, D
        self.loot = dict(casas.LOOT)


def furnish(g, key, style, W, D):
    """Devuelve una lista de notas. g: rejilla del edificio sin banqueta (lcgen.Grid)."""
    notes = []
    hb = casas.HouseBuilder(_Spec(key, style, W, D))
    hb.g = g
    ys = sorted({y for (_, y, _) in g.b})
    levels = []
    for y in range(ys[0] + 1, ys[-1] - 1):
        allst = {(x, z) for x in range(W) for z in range(D)
                 if is_air(g, x, y, z) and is_air(g, x, y + 1, z) and is_floor(g, x, y - 1, z)}
        stand = {c for c in allst if roofed(g, c[0], y, c[1], up=6)}
        if len(stand) < 30:
            continue
        # no repetir el mismo piso un bloque más arriba (alfombras, escalones)
        if levels and levels[-1][0] >= y - 2 and len(stand & levels[-1][1]) > len(stand) * 0.5:
            continue
        levels.append((y, stand, allst))
    for idx, (y, stand, allst) in enumerate(levels):
        solid = {(x, z) for x in range(W) for z in range(D) if not is_air(g, x, y, z) or not is_air(g, x, y + 1, z)}
        # vanos de un bloque: muro a los lados y piso de los dos lados
        doors = []
        for (x, z) in stand:
            for d in ("north", "east"):
                dx, dz = DIRS[d]
                px, pz = dz, dx
                if (x + px, z + pz) not in solid or (x - px, z - pz) not in solid:
                    continue
                a, b = (x - dx, z - dz), (x + dx, z + dz)
                if a not in allst or b not in allst or (a not in stand and b not in stand):
                    continue
                thick = any((c[0] + px, c[1] + pz) in solid and (c[0] - px, c[1] - pz) in solid for c in (a, b))
                if a not in stand or b not in stand:
                    d = d if b not in stand else OPP[d]   # puerta a la calle: abre hacia adentro
                if thick:
                    continue
                doors.append(((x, z), d))
        door_cells = {c for c, _ in doors}
        # cuartos: regiones de piso separadas por muros y puertas
        rooms, seen = [], set()
        for c in sorted(stand - door_cells):
            if c in seen:
                continue
            reg, st_ = {c}, [c]
            seen.add(c)
            while st_:
                p = st_.pop()
                for dx, dz in DIRS.values():
                    n = (p[0] + dx, p[1] + dz)
                    if n in stand and n not in door_cells and n not in seen:
                        seen.add(n)
                        reg.add(n)
                        st_.append(n)
            # cuarto de verdad: casi todo su borde da a muros, no a jardín o terraza descubierta
            open_edge = sum(1 for p in reg for dx, dz in DIRS.values() if (p[0] + dx, p[1] + dz) in allst - stand)
            border = sum(1 for p in reg for dx, dz in DIRS.values() if (p[0] + dx, p[1] + dz) not in reg)
            if len(reg) >= 4 and open_edge <= max(2, border * 0.15):
                rooms.append(reg)
        rooms.sort(key=len, reverse=True)
        names, types = [], {}
        kitchen = False
        for i, reg in enumerate(rooms):
            a = len(reg)
            if a <= 10:
                nm, t = "Baño", "serv"
            elif i == 0 and (idx == 0 or a > 60):
                nm, t = "Sala-comedor" if a > 50 else "Sala", "pub"
            elif not kitchen and idx == 0:
                nm, t = "Cocina", "serv"
                kitchen = True
            else:
                nm, t = f"Recámara {i}", "dorm"
            names.append((nm, t))
            types[i] = t
        if not kitchen and idx == 0 and len(rooms) == 1:
            # una sola estancia grande: cocina integrada
            names[0] = ("Sala-cocina", "pub")
        for (c, d) in doors:
            x, z = c
            hb.mark_door(_Mark(idx), x, z, d)
            hb.g.set(x, y, z, st("spruce_door", facing=d, half="lower", hinge="left"))
            hb.g.set(x, y + 1, z, st("spruce_door", facing=d, half="upper", hinge="left"))
        cells = {}
        for i, reg in enumerate(rooms):
            for c in reg:
                cells[c] = i
        lv = _Level(idx, y, cells, names, solid, door_cells)
        items = hb.plan_furniture(lv)
        if names and names[0][0] == "Sala-cocina":
            free = [c for c in rooms[0] if c not in {(i[0], i[1]) for i in items}]
            for code in ("k", "f", "M"):
                wallside = [c for c in free if any((c[0] + dx, c[1] + dz) in solid for dx, dz in DIRS.values())]
                if wallside:
                    c = wallside[-1]
                    free.remove(c)
                    items.append((c[0], c[1], code))
        for (x, z, *_) in items:
            if g.name(x, y, z) and "carpet" in g.name(x, y, z):
                g.set(x, y, z, None)
        lv.fl.furn = items
        hb.furnish_items(lv, items)
        lights(g, rooms, y, W, D)
        notes.append(f"nivel y={y}: {len(rooms)} cuartos ({', '.join(n for n, _ in names)}), {len(doors)} puertas, "
                     f"{len(items)} muebles")
    return notes


class _Mark:
    def __init__(self, idx):
        self.idx = idx


class _Fl:
    def __init__(self):
        self.furn, self.gaps, self.rooms, self.title = [], [], [], ""


class _Level:
    def __init__(self, idx, y, cells, names, solid, doors):
        self.idx = idx
        self.floor_ys = [y - 1]
        self.b, self.top = y, y + 3
        self.cells = cells
        self.types = {i: t for i, (_, t) in enumerate(names)}
        self.names = [n for n, _ in names]
        self.room = dict(cells)
        self.kinds = {i: casas.KIND[t] for i, t in self.types.items()}
        self.walls = set(solid)
        self.stair_cells, self.reserved, self.doors = set(), set(), set(doors)
        self.fl = _Fl()
        for i, n in enumerate(self.names):
            cs = [c for c, r in cells.items() if r == i]
            self.fl.rooms.append((min(c[0] for c in cs), min(c[1] for c in cs), max(c[0] for c in cs),
                                  max(c[1] for c in cs), n, self.kinds[i]))


def lights(g, rooms, y, W, D):
    for reg in rooms:
        if len(reg) < 6:
            continue
        cx = sum(c[0] for c in reg) / len(reg)
        cz = sum(c[1] for c in reg) / len(reg)
        x, z = min(reg, key=lambda c: (c[0] - cx) ** 2 + (c[1] - cz) ** 2)
        for yy in range(y + 2, y + 8):
            if g.get(x, yy, z) is not None:
                if g.get(x, yy - 1, z) is None and yy - 1 >= y + 2:
                    g.set(x, yy - 1, z, rf("light_ceiling_light", face="ceiling", facing="north", powered="false"))
                break
