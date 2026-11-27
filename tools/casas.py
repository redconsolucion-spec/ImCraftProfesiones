"""Las 20 casas no rectangulares (planos en tools/casas20/datos.py) como edificios de Lost Cities.

A diferencia de lcgen.Builder (que supone un rectángulo con muros en la orilla), aquí cada casa se arma
cuarto por cuarto: los muros siguen el contorno de los cuartos cerrados; patios, jardines y cocheras
quedan abiertos (con barda o postes); los pisos altos pueden ser más chicos y dejan terrazas con barandal;
las esquinas cortadas (chaflán, octágono) se respetan. Puertas, ventanas, escaleras y muebles se colocan
solos según el tipo y el nombre de cada cuarto. Los muebles y la validación son los de lcgen.

Uso: lo llama tools/edificios.py (casas.specs()). Para una sola: python3 tools/edificios.py casa07
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "casas20"))
import lcgen  # noqa: E402
from lcgen import FH, DIRS, OPP, Grid, st, rf, make_style, Furnisher  # noqa: E402

ENCLOSED = {"pub", "serv", "dorm", "bod", "com", "obra"}
OPEN = {"ext", "cub", "terr"}
KIND = {"pub": "publico", "serv": "servicio", "dorm": "dormir", "bod": "bodega", "com": "especial", "obra": "bodega",
        "ext": "exterior", "cub": "exterior", "terr": "exterior"}
FACTOR = {"Muy común": 0.12, "Común": 0.08, "Común (orillas)": 0.05, "Poco común": 0.04,
          "Poco común (orillas)": 0.03, "Rara": 0.02}

LOOT = {"E": "casa/sala", "E@dormir": "casa/recamara", "E@servicio": "casa/cocina", "E@bodega": "casa/bodega",
        "E@exterior": "casa/cochera", "E@especial": "edificio/supermercado", "M": "casa/cocina",
        "M@especial": "edificio/supermercado", "f": "casa/cocina", "B": "casa/bodega", "B@exterior": "casa/cochera",
        "B@especial": "edificio/supermercado", "T": "casa/sala", "C": "casa/recamara", "o": "casa/cochera",
        "O": "casa/cochera"}

STYLES = [
    dict(wall="white_concrete", corner="light_gray_concrete", stripe="terracotta", glass="glass", inner="white_concrete",
         door="spruce_door", wood="spruce", kcolor="white", sofa="brown", bed="red", fence="spruce_fence",
         roof="smooth_stone", floors={"publico": "spruce_planks", "dormir": "oak_planks", "servicio": "smooth_stone"}),
    dict(wall="orange_terracotta", corner="white_terracotta", stripe="white_terracotta", glass="glass", inner="smooth_sandstone",
         door="oak_door", wood="oak", kcolor="orange", sofa="orange", bed="yellow", fence="oak_fence",
         roof="red_terracotta", floors={"publico": "oak_planks", "dormir": "oak_planks", "servicio": "white_concrete"}),
    dict(wall="light_blue_terracotta", corner="white_concrete", stripe="white_concrete", glass="glass", inner="white_concrete",
         door="birch_door", wood="birch", kcolor="light_blue", sofa="blue", bed="light_blue", fence="birch_fence",
         roof="smooth_stone", floors={"publico": "birch_planks", "dormir": "birch_planks", "servicio": "white_concrete"}),
    dict(wall="bricks", corner="stone_bricks", stripe="stone_bricks", glass="glass", inner="smooth_sandstone",
         door="dark_oak_door", wood="dark_oak", kcolor="gray", sofa="gray", bed="white", fence="dark_oak_fence",
         roof="stone_bricks", floors={"publico": "dark_oak_planks", "dormir": "spruce_planks", "servicio": "polished_andesite"}),
    dict(wall="yellow_terracotta", corner="white_concrete", stripe="brown_terracotta", glass="glass", inner="white_concrete",
         door="jungle_door", wood="jungle", kcolor="yellow", sofa="green", bed="green", fence="jungle_fence",
         roof="smooth_stone", floors={"publico": "jungle_planks", "dormir": "jungle_planks", "servicio": "smooth_stone"}),
    dict(wall="pink_terracotta", corner="white_concrete", stripe="white_concrete", glass="glass", inner="white_concrete",
         door="cherry_door", wood="cherry", kcolor="pink", sofa="pink", bed="pink", fence="cherry_fence",
         roof="smooth_stone", floors={"publico": "cherry_planks", "dormir": "cherry_planks", "servicio": "white_concrete"}),
    dict(wall="smooth_sandstone", corner="cut_sandstone", stripe="cut_red_sandstone", glass="glass", inner="smooth_sandstone",
         door="acacia_door", wood="acacia", kcolor="red", sofa="red", bed="orange", fence="acacia_fence",
         roof="smooth_sandstone", floors={"publico": "acacia_planks", "dormir": "acacia_planks", "servicio": "smooth_sandstone"}),
    dict(wall="stripped_spruce_log", corner="spruce_log", stripe="dark_oak_planks", glass="glass", inner="spruce_planks",
         door="spruce_door", wood="spruce", kcolor="brown", sofa="brown", bed="brown", fence="spruce_fence",
         roof="dark_oak_planks", floors={"publico": "spruce_planks", "dormir": "spruce_planks", "servicio": "spruce_planks"}),
]
# Casas con estilo fijo (cabaña de madera, rancho, obra negra, moderna).
FIXED = {14: 7, 10: 6, 12: 2}


class _Plan:
    def __init__(self, key, title, cw, ch):
        self.key, self.title, self.cw, self.ch = key, title, cw, ch
        self.floors = []


class HouseSpec:
    """Lo que lcgen.Writer, lcgen.frame y edificios.py esperan de un Spec."""

    def __init__(self, h):
        n = h["n"]
        self.h = h
        self.key = f"casa{n:02d}"
        W, D = h["chunks"]
        cw, ch = (W + 2) // 16, (D + 3) // 16
        self.plan = _Plan(self.key, h["nombre"], cw, ch)
        self.margin = (2, 1, 1)
        self.FW, self.FD = cw * 16, ch * 16
        self.W, self.D = W, D
        assert (self.W, self.D) == (self.FW - 2, self.FD - 3), self.key
        self.stories = list(range(len(h["pisos"])))
        self.cellar = None
        self.loot = dict(LOOT)
        self.factor = FACTOR.get(h["rareza"], 0.05)
        base = STYLES[FIXED.get(n, (n * 5 + 3) % len(STYLES))]
        extra = {}
        if n == 20:
            extra = dict(wall="gray_concrete", corner="gray_concrete", stripe="gray_concrete", inner="gray_concrete",
                         roof="gray_concrete", glass="glass_pane", floors={"publico": "gray_concrete", "dormir": "gray_concrete",
                                                                          "servicio": "gray_concrete", "bodega": "gray_concrete"})
        st_ = dict(base)
        st_.update({k: v for k, v in extra.items() if k != "floors"})
        floors = dict(base.get("floors", {}))
        floors.update(extra.get("floors", {}))
        st_["floors"] = floors
        st_["step"] = st_.get("step", "stone_brick_stairs")
        self.style = make_style(**st_)
        self.courtyards, self.covered, self.post = set(), set(), None

    def generate(self):
        hb = HouseBuilder(self)
        g = lcgen.frame(self, hb.build())
        names = lcgen.Writer(self, g, hb).write()
        return hb, g, names


class _Fl:
    def __init__(self, rooms, title=""):
        self.title = title
        self.rooms = rooms   # (x0, z0, x1, z1, nombre, tipo lcgen) — rectángulo envolvente
        self.furn = []
        self.gaps = []
        self.stairs = []
        self.doors = []


class Lv:
    def __init__(self, idx, rooms, cells, types, title=""):
        self.idx = idx
        self.floor_ys = [0, 1] if idx == 0 else [idx * FH]
        self.b = 2 if idx == 0 else idx * FH + 1
        self.top = idx * FH + FH - 1
        self.cells = cells             # (x, z) -> índice de cuarto
        self.types = types             # índice -> tipo del plano (pub, serv...)
        self.names = [r[0] for r in rooms]
        self.room = dict(cells)        # para Furnisher
        self.kinds = {i: KIND[t] for i, t in types.items()}
        boxes = []
        for i, (name, t, rects) in enumerate(rooms):
            xs = [c[0] for c in cells if cells[c] == i] or [0]
            zs = [c[1] for c in cells if cells[c] == i] or [0]
            boxes.append((min(xs), min(zs), max(xs), max(zs), name, KIND[t]))
        self.fl = _Fl(boxes, title)
        self.walls = set()
        self.stair_cells = set()
        self.reserved = set()
        self.doors = set()            # celdas de puerta
        self.entry = None             # cuarto donde llega la escalera (pisos altos)


class HouseBuilder:
    def __init__(self, spec):
        self.s = spec
        self.st = spec.style
        self.g = Grid(spec.W, spec.D)
        self.levels = []
        self.ladders = set()
        self.notes = []
        self.rnd = sum(map(ord, spec.key))

    # ------------------------------------------------------------------ lo que usa Furnisher
    def mark_door(self, lv, x, z, facing):
        if not hasattr(self, "door_marks"):
            self.door_marks = {}
        self.door_marks.setdefault(lv.idx, []).append((x, z, facing))

    def door_bad(self, lv, compact=False):
        """Casillas que deben quedar libres junto a las puertas (2 de cada lado y las esquinas).
        compact: solo el paso de la puerta (la casilla de enfrente y la de atrás), para baños chicos."""
        bad = set()
        for (x, z, facing) in getattr(self, "door_marks", {}).get(lv.idx, []):
            for d in ([facing] if facing else ["north", "east"]):
                dx, dz = DIRS[d]
                px, pz = dz, dx
                for k in ((1,) if compact else (1, 2)):
                    bad.update({(x + dx * k, z + dz * k), (x - dx * k, z - dz * k)})
                if compact:
                    continue
                for sg in (1, -1):
                    bad.update({(x + dx * sg + px, z + dz * sg + pz), (x + dx * sg - px, z + dz * sg - pz)})
            bad.add((x, z))
        return bad

    def room_name(self, lv, r):
        return lv.names[r] if r is not None else ""

    def void(self, lv, x, z):
        return False

    # ------------------------------------------------------------------ análisis
    def make_levels(self):
        h = self.s.h
        for i, (title, rooms) in enumerate(h["pisos"]):
            cells, types = {}, {}
            for k, (name, t, rects) in enumerate(rooms):
                types[k] = t
                for (x0, z0, x1, z1) in rects:
                    for x in range(x0, x1 + 1):
                        for z in range(z0, z1 + 1):
                            if (x, z) not in h["cortes"]:
                                cells[(x, z)] = k
            self.levels.append(Lv(i, rooms, cells, types, title))

    def enclosed(self, lv, r):
        return r is not None and lv.types[r] in ENCLOSED

    def compute_walls(self, lv):
        for (x, z), r in lv.cells.items():
            if not self.enclosed(lv, r):
                continue
            for dx, dz in DIRS.values():
                n = lv.cells.get((x + dx, z + dz))
                if n is None or not self.enclosed(lv, n):
                    lv.walls.add((x, z))
                    break
                if n != r and (dx, dz) in ((1, 0), (0, 1)):
                    lv.walls.add((x, z))
                    break

    def outside(self, lv, x, z):
        return (x, z) not in lv.cells

    def edge(self, lv, x, z):
        return any(self.outside(lv, x + dx, z + dz) for dx, dz in DIRS.values())

    def corner(self, lv, x, z):
        """Esquina exterior: dos lados adyacentes dan afuera."""
        o = [self.outside(lv, x + dx, z + dz) for dx, dz in ((1, 0), (0, 1), (-1, 0), (0, -1))]
        return any(o[i] and o[(i + 1) % 4] for i in range(4))

    # ------------------------------------------------------------------ estructura
    def floor_block(self, lv, r, x, z):
        t, name = lv.types[r], lv.names[r].lower()
        if t in ("ext", "cub"):
            if any(k in name for k in ("jardín", "huerto", "corral")):
                return "grass_block" if "corral" not in name else "coarse_dirt"
            if "leñera" in name:
                return "coarse_dirt"
            return "smooth_stone" if (x * 7 + z) % 5 else "gravel"
        if t == "terr":
            return self.st["roof"]
        if t == "obra":
            return "gray_concrete"
        return self.st["floors"].get(KIND[t], self.st["floors"]["publico"])

    def shell(self, lv):
        g, s = self.g, self.st
        for (x, z), r in lv.cells.items():
            t = lv.types[r]
            if lv.idx == 0:
                g.set(x, 0, z, st(s["base"]))
                fb = self.floor_block(lv, r, x, z)
                g.set(x, 1, z, st(fb, snowy="false") if fb == "grass_block" else st(fb))
            elif t != "ext":
                fb = self.floor_block(lv, r, x, z) if (x, z) not in lv.walls else s["wall"]
                g.set(x, lv.floor_ys[0], z, st(fb))
            if (x, z) in lv.walls:
                top = lv.b + 1 if t == "obra" else lv.top
                ext = self.edge(lv, x, z) or any(not self.enclosed(lv, lv.cells.get((x + dx, z + dz)))
                                                 for dx, dz in DIRS.values())
                mat = (s["corner"] if self.corner(lv, x, z) else s["wall"]) if ext else s["inner"]
                for y in range(lv.b, top + 1):
                    g.set(x, y, z, st(mat))
                if ext and t != "obra" and not self.corner(lv, x, z):
                    g.set(x, lv.top, z, st(s["stripe"]))
                if t == "obra" and self.corner(lv, x, z):     # varillas que salen de los castillos
                    for y in range(top + 1, top + 3):
                        g.set(x, y, z, st("iron_bars", north="false", east="false", south="false", west="false"))
            elif t in ("ext",) and lv.idx == 0 and self.edge(lv, x, z):
                g.set(x, lv.b, z, st(s["fence"], north="false", east="false", south="false", west="false"))
            elif t == "cub" and self.edge(lv, x, z):
                along = x + z
                if self.corner(lv, x, z) or along % 4 == 0:
                    for y in range(lv.b, lv.top + 1):
                        g.set(x, y, z, st(s["corner"]))
            elif t == "terr" and self.edge(lv, x, z):
                g.set(x, lv.b, z, st(s["fence"], north="false", east="false", south="false", west="false"))

    def street_gaps(self, lv):
        """Entrada a patios y cocheras desde la banqueta (frente, z = 0)."""
        g = self.g
        for (x, z), r in lv.cells.items():
            if lv.idx != 0 or lv.types[r] not in ("ext", "cub") or z != 0:
                continue
            for y in range(lv.b, lv.b + 3):
                if g.name(x, y, z) and not g.name(x, y, z).endswith(("_log", "concrete", "terracotta", "bricks", "sandstone")):
                    g.set(x, y, z, None)
            g.set(x, 1, z, st(self.st.get("step", "stone_brick_stairs"), facing="south", half="bottom"))

    # ------------------------------------------------------------------ escaleras
    def stairs(self, lv, up):
        """Escalera recta de 4 escalones hasta el piso de arriba, o escalera de mano si no cabe."""
        count = up.floor_ys[0] - lv.b
        best = None
        for (x, z), r in sorted(lv.cells.items()):
            if (x, z) in lv.walls or lv.types[r] in ("terr",):
                continue
            for d, (dx, dz) in DIRS.items():
                run = [(x + dx * i, z + dz * i) for i in range(count)]
                land = (x + dx * count, z + dz * count)
                before = (x - dx, z - dz)
                ok = all(lv.cells.get(c) == r and c not in lv.walls and c not in lv.reserved for c in run)
                ok = ok and lv.cells.get(before) is not None and before not in lv.walls
                lr = up.cells.get(land)
                ok = ok and lr is not None and land not in up.walls
                ok = ok and all(up.cells.get(c) is not None and c not in up.walls for c in run[1:])
                if not ok:
                    continue
                side = (dz, dx)
                # carril libre a un lado de toda la escalera (abajo), para no tapar el paso
                lane = None
                for sg in (1, -1):
                    cs = [(c[0] + side[0] * sg, c[1] + side[1] * sg) for c in run]
                    if all(lv.cells.get(c) == r and c not in lv.walls and c not in lv.reserved for c in cs):
                        lane = sg
                        break
                if lane is None:
                    continue
                # arriba, la llegada tiene por dónde salir
                exits = [(land[0] + ddx, land[1] + ddz) for ddx, ddz in DIRS.values()]
                exits = [e for e in exits if e not in run and up.cells.get(e) is not None and e not in up.walls]
                if not exits:
                    continue
                hug = sum(1 for c in run if (c[0] + side[0], c[1] + side[1]) in lv.walls
                          or (c[0] - side[0], c[1] - side[1]) in lv.walls)
                score = hug * 3 + (4 if lv.types[r] == "pub" else 0) + (3 if "escalera" in lv.names[r].lower() else 0)
                score += 2 if up.types[lr] in ENCLOSED else 0
                if best is None or score > best[0]:
                    best = (score, run, land, d, r)
        g = self.g
        if best is None:
            self.ladder(lv, up)
            return
        _, run, land, d, r = best
        for i, (x, z) in enumerate(run):
            y = lv.b + i
            for yy in range(lv.b, y):
                g.set(x, yy, z, st(self.st["inner"]))
            g.set(x, y, z, st(self.st.get("stair", "stone_brick_stairs"), facing=d, half="bottom"))
            for yy in range(y + 1, y + 4):
                g.set(x, yy, z, None)
            lv.reserved.add((x, z))
            lv.stair_cells.add((x, z))
            up.reserved.add((x, z))
        lx, lz = land
        if g.get(lx, up.floor_ys[0], lz) is None:
            g.set(lx, up.floor_ys[0], lz, st(self.st["roof"]))
        up.reserved.add(land)
        lv.reserved.add((run[0][0] - DIRS[d][0], run[0][1] - DIRS[d][1]))
        up.entry = up.cells[land]
        self.notes.append(f"piso {lv.idx}: escalera de {count} escalones")

    def ladder(self, lv, up):
        g = self.g
        for (x, z), r in sorted(lv.cells.items()):
            if (x, z) in lv.walls or (x, z) in lv.reserved or not self.enclosed(lv, r):
                continue
            if up.cells.get((x, z)) is None or (x, z) in up.walls:
                continue
            for d, (dx, dz) in DIRS.items():
                if (x - dx, z - dz) in lv.walls:
                    for y in range(lv.b, up.floor_ys[0] + 1):
                        g.set(x, y, z, st("ladder", facing=d))
                    self.ladders.add((x, z))
                    lv.reserved.add((x, z))
                    up.reserved.add((x, z))
                    up.entry = up.cells[(x, z)]
                    self.notes.append(f"{self.s.key}: escalera de mano en el piso {lv.idx}")
                    return

    # ------------------------------------------------------------------ puertas
    def candidates(self, lv):
        """Celdas de muro donde cabe una puerta: (celda, cuarto A, cuarto B o None = afuera, dirección A->B)."""
        out = []
        for (x, z) in lv.walls:
            r = lv.cells[(x, z)]
            for d in ("north", "east"):
                dx, dz = DIRS[d]
                a, b = (x - dx, z - dz), (x + dx, z + dz)
                px, pz = dz, dx
                if (x + px, z + pz) not in lv.walls and not self.outside(lv, x + px, z + pz):
                    continue
                if (x - px, z - pz) not in lv.walls and not self.outside(lv, x - px, z - pz):
                    continue
                ra = lv.cells.get(a) if a not in lv.walls else "W"
                rb = lv.cells.get(b) if b not in lv.walls else "W"
                if ra == "W" or rb == "W":
                    continue
                if ra is None and rb is None:
                    continue
                if ra is None:
                    out.append(((x, z), rb, None, OPP[d]))
                elif rb is None:
                    out.append(((x, z), ra, None, d))
                elif ra != rb:
                    out.append(((x, z), ra, rb, d))
        return out

    def doors(self, lv):
        g = self.g
        cands = self.candidates(lv)
        open_rooms = {r for r, t in lv.types.items() if t in OPEN}
        enclosed_rooms = {r for r, t in lv.types.items() if t in ENCLOSED}
        connected = set()
        if lv.idx == 0:
            # los patios y cocheras que dan a la banqueta ya son "afuera"
            for (x, z), r in lv.cells.items():
                if r in open_rooms and (z == 0 or self.edge(lv, x, z)):
                    connected.add(r)
            connected.add(None)
        else:
            if lv.entry is not None:
                connected.add(lv.entry)
            connected |= {r for r in open_rooms if lv.types[r] == "terr" and lv.entry is None}
        # cuartos abiertos que se tocan entre sí cuentan como uno
        changed = True
        while changed:
            changed = False
            for (x, z), r in lv.cells.items():
                if r not in open_rooms or r in connected:
                    continue
                if any(lv.cells.get((x + dx, z + dz)) in connected for dx, dz in DIRS.values()
                       if lv.cells.get((x + dx, z + dz)) in open_rooms):
                    connected.add(r)
                    changed = True
        chosen = []
        street_done = False

        baths = {r for r, n in enumerate(lv.names) if "baño" in n.lower()}

        def score(c):
            cell, a, b, d = c
            s = 0
            # el baño no es paso: una sola puerta, nunca a la calle
            if any(r in baths and r in connected for r in (a, b)) or (b is None and a in baths):
                s -= 8
            if b is None:
                if lv.idx != 0:
                    return -99
                s += 10 if cell[1] == 0 and lv.types[a] in ("pub", "com") else (-3 if cell[1] == 0 else -6)
            else:
                s += 3 if "pub" in (lv.types[a], lv.types[b]) else 0
            s -= abs(cell[0] - self.s.W // 2) * 0.05
            return s

        targets = enclosed_rooms | open_rooms
        guard = 0
        while guard < 60:
            guard += 1
            pend = [c for c in cands if c[0] not in lv.doors and self.links(c, connected)
                    and (c[2] is not None or lv.idx == 0)]
            pend = [c for c in pend if not all(n in connected for n in (c[1], c[2]))]
            if not pend:
                break
            c = max(pend, key=score)
            if c[2] is None and street_done and lv.idx == 0 and score(c) < 5:
                # una segunda puerta a la calle solo si no hay otra forma de llegar
                alt = [p for p in pend if p[2] is not None]
                if alt:
                    c = max(alt, key=score)
            chosen.append(c)
            lv.doors.add(c[0])
            connected.update({c[1], c[2]})
            if c[2] is None:
                street_done = True
            if targets <= connected:
                break
        # los locales (tiendita, local) siempre tienen su puerta a la calle
        for r, t in lv.types.items():
            if t == "com" and lv.idx == 0:
                if not any(c[2] is None and c[1] == r for c in chosen):
                    opts = [c for c in cands if c[1] == r and c[2] is None and c[0][1] == 0]
                    if opts:
                        chosen.append(opts[len(opts) // 2])
                        lv.doors.add(opts[len(opts) // 2][0])
        for (cell, a, b, d) in chosen:
            self.place_door(lv, cell, a, b, d)
        for (x, z) in lv.doors:
            for dx, dz in DIRS.values():
                lv.reserved.add((x + dx, z + dz))

    @staticmethod
    def links(c, connected):
        return c[1] in connected or c[2] in connected

    def place_door(self, lv, cell, a, b, d):
        g = self.g
        x, z = cell
        door = self.st["door"]
        if b is None and lv.idx == 0:
            # puerta a la calle: escalón en el muro y la puerta un bloque adentro (como lcgen)
            inward = OPP[d]
            dx, dz = DIRS[inward]
            g.set(x, 1, z, st(self.st.get("step", "stone_brick_stairs"), facing=inward, half="bottom"))
            g.set(x, lv.b, z, None)
            g.set(x, lv.b + 1, z, None)
            ix, iz = x + dx, z + dz
            if (ix, iz) in lv.walls:
                ix, iz = x, z
            g.set(ix, lv.b, iz, st(door, facing=inward, half="lower", hinge="left"))
            g.set(ix, lv.b + 1, iz, st(door, facing=inward, half="upper", hinge="left"))
            lv.reserved.add((ix, iz))
            self.mark_door(lv, ix, iz, inward)
            return
        self.mark_door(lv, x, z, d)
        g.set(x, lv.b, z, st(door, facing=d, half="lower", hinge="left"))
        g.set(x, lv.b + 1, z, st(door, facing=d, half="upper", hinge="left"))

    # ------------------------------------------------------------------ ventanas
    def windows(self, lv):
        g, s = self.g, self.st
        for (x, z) in sorted(lv.walls):
            r = lv.cells[(x, z)]
            if lv.types[r] == "obra" or (x, z) in lv.doors or self.corner(lv, x, z):
                continue
            outs = [(dx, dz) for dx, dz in DIRS.values() if self.outside(lv, x + dx, z + dz)
                    or not self.enclosed(lv, lv.cells.get((x + dx, z + dz)))]
            if len(outs) != 1:
                continue
            dx, dz = outs[0]
            ix, iz = x - dx, z - dz
            if (ix, iz) in lv.walls or lv.cells.get((ix, iz)) != r:
                continue
            ax, az = dz, dx
            if (ix + ax, iz + az) in lv.walls or (ix - ax, iz - az) in lv.walls:
                continue
            along = x if dz else z
            if along % 3 == 0:
                continue
            if g.name(x, lv.b + 1, z) not in ("minecraft:" + s["wall"], "minecraft:" + s["inner"]):
                continue
            for y in range(lv.b + 1, min(lv.b + 3, lv.top)):
                g.set(x, y, z, st(s["glass"]) if "pane" not in s["glass"] else
                      st(s["glass"], north="false", east="false", south="false", west="false"))

    # ------------------------------------------------------------------ techos
    def roofs(self):
        g, s = self.g, self.st
        for i, lv in enumerate(self.levels):
            up = self.levels[i + 1] if i + 1 < len(self.levels) else None
            y = (i + 1) * FH
            roofed = []
            for (x, z), r in lv.cells.items():
                t = lv.types[r]
                if t in ("ext", "terr", "obra"):
                    continue
                if up is not None and (x, z) in up.cells and up.types[up.cells[(x, z)]] != "ext":
                    continue
                if (x, z) in self.ladders and up is not None:
                    continue
                roofed.append((x, z))
            rs = set(roofed)
            for (x, z) in roofed:
                g.set(x, y, z, st(s["roof"]))
            for (x, z) in roofed:
                if any((x + dx, z + dz) not in rs and not (up is not None and (x + dx, z + dz) in up.cells)
                       for dx, dz in DIRS.values()):
                    g.set(x, y + 1, z, st(s["stripe"]))

    # ------------------------------------------------------------------ muebles
    def plan_furniture(self, lv):
        """Códigos de mueble (los de planos.FURN) por cuarto, según su tipo y nombre."""
        items = []
        by_room = {}
        bad = self.door_bad(lv)
        for (x, z), r in lv.cells.items():
            by_room.setdefault(r, []).append((x, z))

        def blocked(c):
            return c in lv.walls or self.outside(lv, c[0], c[1])

        def corridor(c):
            return (blocked((c[0] + 1, c[1])) and blocked((c[0] - 1, c[1]))) or \
                (blocked((c[0], c[1] + 1)) and blocked((c[0], c[1] - 1)))
        for r, cells in sorted(by_room.items()):
            t, name = lv.types[r], lv.names[r].lower()
            free = [c for c in cells if c not in lv.walls and c not in lv.reserved and c not in bad and not corridor(c)]
            if not free:
                continue
            wallside = [c for c in free if any((c[0] + dx, c[1] + dz) in lv.walls or self.outside(lv, c[0] + dx, c[1] + dz)
                                               for dx, dz in DIRS.values())]
            center = [c for c in free if c not in wallside]
            used = set()

            def take(pool, n=1, aisle=True):
                out = []
                for c in pool:
                    if c in used:
                        continue
                    if any((c[0] + dx, c[1] + dz) in lv.doors for dx, dz in DIRS.values()):
                        continue
                    if aisle:
                        # el frente (hacia adentro del cuarto) queda libre como pasillo
                        ins = [(c[0] - dx, c[1] - dz) for dx, dz in DIRS.values() if blocked((c[0] + dx, c[1] + dz))]
                        ins = [i for i in ins if not blocked(i)]
                        if not ins or any(i in used for i in ins):
                            continue
                        used.update(ins)
                    out.append(c)
                    used.add(c)
                    if len(out) == n:
                        break
                return out

            def wall(*codes):
                for code in codes:
                    for c in take(wallside):
                        items.append((c[0], c[1], code))

            def bed():
                for c in wallside:
                    if c in used:
                        continue
                    for dx, dz in DIRS.values():
                        if (c[0] - dx, c[1] - dz) in lv.walls:
                            m = (c[0] + dx, c[1] + dz)
                            if m in free and m not in used and m not in lv.reserved:
                                used.update({c, m, (m[0] + dx, m[1] + dz)})
                                items.append((c[0], c[1], "b"))
                                items.append((m[0], m[1], "b"))
                                return

            def bathroom(r, cells):
                """Taza y lavabo juntos contra una pared; en baños chicos solo se respeta el paso de la puerta."""
                cb = self.door_bad(lv, compact=True)
                inside = {c for c in cells if c not in lv.walls and c not in lv.reserved and c not in cb
                          and c not in getattr(lv, "stair_cells", set())}

                def front_of(c):
                    for dx, dz in DIRS.values():
                        if blocked((c[0] + dx, c[1] + dz)):
                            f = (c[0] - dx, c[1] - dz)
                            if f in cells and not blocked(f) and f not in lv.reserved:
                                return f
                    return None
                spots = sorted(c for c in inside if front_of(c) is not None)
                best = None
                for a in spots:
                    for b in spots:
                        if a >= b or abs(a[0] - b[0]) + abs(a[1] - b[1]) != 1:
                            continue
                        fa, fb = front_of(a), front_of(b)
                        if fa in (a, b) or fb in (a, b) or fa == b or fb == a:
                            continue
                        best = (a, b)
                        break
                    if best:
                        break
                if best is None:
                    # sin par pegado: dos lugares cualesquiera que no se tapen el frente
                    for a in spots:
                        for b in spots:
                            if a != b and front_of(a) != b and front_of(b) != a and front_of(a) not in (b,) :
                                best = (a, b)
                                break
                        if best:
                            break
                def letter(c):
                    f = front_of(c)
                    for d, (dx, dz) in DIRS.items():
                        if (c[0] + dx, c[1] + dz) == f:
                            return lcgen.LETTER[d]
                    return None
                if best:
                    a, b = best
                    items.append((a[0], a[1], "w", letter(a)))
                    items.append((b[0], b[1], "l", letter(b)))
                    used.update({a, b, front_of(a), front_of(b)})
                elif spots:
                    items.append((spots[0][0], spots[0][1], "w", letter(spots[0])))
                    used.add(spots[0])

            def dining():
                """Silla-mesa-silla: mesa con sillas a dos lados y espacio detrás de cada silla."""
                fs = set(free)
                for c in center:
                    if c in used:
                        continue
                    for (dx, dz) in ((1, 0), (0, 1)):
                        a, b = (c[0] - dx, c[1] - dz), (c[0] + dx, c[1] + dz)
                        a2, b2 = (c[0] - 2 * dx, c[1] - 2 * dz), (c[0] + 2 * dx, c[1] + 2 * dz)
                        if all(p in fs and p not in used for p in (a, b, a2, b2)):
                            used.update({c, a, b, a2, b2})
                            items.append((c[0], c[1], "m"))
                            items.append((a[0], a[1], "s"))
                            items.append((b[0], b[1], "s"))
                            return

            if t == "dorm":
                bed()
                wall("E", "C" if len(free) > 20 else "E")
                if len(free) > 24:
                    wall("T")
            elif t == "serv":
                if "baño" in name:
                    bathroom(r, cells)
                elif "cocina" in name or "sala-cocina" in name:
                    wall("k", "f", "M", "M", "E")
                    if "comedor" in name:
                        dining()
                elif "lavadero" in name or "lavander" in name:
                    wall("l", "B")
                else:
                    wall("E")
            elif t == "pub":
                if "comedor" in name and "sala" not in name:
                    dining()
                    wall("E")
                elif "capilla" in name:
                    wall("j", "j")
                    for c in take(center, 4):
                        items.append((c[0], c[1], "Q"))
                elif "pasillo" in name:
                    wall("P")
                else:
                    wall("S", "S", "T", "P")
                    if "comedor" in name or len(free) > 40:
                        dining()
            elif t == "bod":
                if "estudio" in name:
                    wall("D", "L", "E")
                    for c in take(free):
                        items.append((c[0], c[1], "s"))
                else:
                    wall("B", "B", "E")
            elif t == "com":
                wall("M", "M", "K", "E", "E", "E")
            elif t == "obra":
                wall("x", "x", "B")
            elif t in ("ext", "cub"):
                if any(k in name for k in ("cochera", "cajón")):
                    for c in free:
                        if c not in used:
                            items.append((c[0], c[1], "V"))
                    wall("O")
                elif "huerto" in name:
                    for c in free:
                        if (c[0] + c[1] * 2) % 4 == 0 and c not in used:
                            items.append((c[0], c[1], "P"))
                elif "jardín" in name:
                    for c in free:
                        if (c[0] * 3 + c[1] * 2) % 5 == 0 and c not in used:
                            items.append((c[0], c[1], "flor"))
                elif "corral" in name:
                    wall("h", "h")
                elif "lavadero" in name:
                    wall("l", "B")
                elif "leñera" in name:
                    wall("x", "B")
                elif "portal" in name or "porche" in name:
                    wall("Q", "Q", "P")
                elif "tinaco" in name:
                    self.tinaco(lv, free)
                elif "fuente" in name:
                    cx = sum(c[0] for c in free) // len(free)
                    cz = sum(c[1] for c in free) // len(free)
                    items.append((cx, cz, "fuente"))
                elif "patio" in name and "material" in name:
                    wall("x", "x", "B")
            elif t == "terr":
                wall("P")
        return items

    def tinaco(self, lv, free):
        g = self.g
        for c in sorted(free, reverse=True):
            x, z = c
            block = [(x, z), (x - 1, z), (x, z - 1), (x - 1, z - 1)]
            if all(b in free for b in block):
                for (bx, bz) in block:
                    for y in (lv.b, lv.b + 1):
                        g.set(bx, y, bz, st("black_concrete"))
                    lv.reserved.add((bx, bz))
                return

    def furnish(self, lv):
        items = self.plan_furniture(lv)
        lv.fl.furn = items
        self.furnish_items(lv, items)

    def furnish_items(self, lv, items):
        F = Furnisher(self, lv)          # aplica lcgen.Sanitizer sobre los códigos
        y = lv.b
        fronts = {(x, z): fr for (x, z), (c, fr) in F.codes.items()}
        items = sorted((x, z, c) for (x, z), (c, _) in F.codes.items())
        beds = [(x, z) for (x, z, c) in items if c == "b"]
        done = set()
        for a in beds:
            if a in done:
                continue
            mate = next((b for b in beds if b not in done and b != a and abs(a[0] - b[0]) + abs(a[1] - b[1]) == 1), None)
            if mate:
                done.update({a, mate})
                F.bed(a, mate, y)
        names = {"A": "AA", "B": "BB", "C": "CC", "D": "DD", "E": "EE", "G": "GG", "H": "HH", "K": "KK", "L": "LL",
                 "M": "MM", "N": "NN", "P": "PP", "Q": "QQ", "R": "RR", "S": "SS", "T": "TT", "V": "VV", "X": "XX"}
        flores = ["azalea", "flowering_azalea", "rose_bush", "lilac", "peony", "poppy", "dandelion", "oxeye_daisy"]
        for (x, z, code) in items:
            if code == "b":
                continue
            if code == "fuente":
                for dx in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        if dx or dz:
                            self.g.set(x + dx, y, z + dz, st("stone_brick_slab", type="bottom"))
                self.g.set(x, y, z, st("water_cauldron", level="3"))
                continue
            if code == "flor":
                f = flores[(x * 7 + z * 3) % len(flores)]
                if f in ("rose_bush", "lilac", "peony"):
                    self.g.set(x, y, z, st(f, half="lower"))
                    self.g.set(x, y + 1, z, st(f, half="upper"))
                else:
                    self.g.set(x, y, z, st(f))
                continue
            fn = getattr(F, "f_" + names.get(code, code), None)
            if fn is not None and self.g.get(x, y, z) is None:
                fr = fronts.get((x, z))
                fn(x, y, z, lcgen.SHORT.get(fr) if fr else None)

    def lights(self, lv):
        g = self.g
        by_room = {}
        for (x, z), r in lv.cells.items():
            if self.enclosed(lv, r) and lv.types[r] != "obra":
                by_room.setdefault(r, []).append((x, z))
        for r, cells in by_room.items():
            inner = [c for c in cells if c not in lv.walls and c not in lv.reserved]
            if not inner:
                continue
            cx = sum(c[0] for c in inner) / len(inner)
            cz = sum(c[1] for c in inner) / len(inner)
            x, z = min(inner, key=lambda c: (c[0] - cx) ** 2 + (c[1] - cz) ** 2)
            if g.get(x, lv.top, z) is None and g.get(x, lv.top + 1, z) is not None:
                g.set(x, lv.top, z, rf("light_ceiling_light", face="ceiling", facing="north", powered="false"))

    # ------------------------------------------------------------------ todo
    def build(self):
        self.make_levels()
        for lv in self.levels:
            self.compute_walls(lv)
        for lv in self.levels:
            self.shell(lv)
        self.street_gaps(self.levels[0])
        for i in range(len(self.levels) - 1):
            self.stairs(self.levels[i], self.levels[i + 1])
        for lv in self.levels:
            self.doors(lv)
            self.windows(lv)
        self.roofs()
        for lv in self.levels:
            self.furnish(lv)
            self.lights(lv)
        lcgen.Connector(self.g).run()
        return self.g


def specs():
    import datos
    return [HouseSpec(h) for h in datos.H]


if __name__ == "__main__":
    for s in specs():
        hb, g, names = s.generate()
        print(s.key, s.plan.title, len(g.b), "bloques", hb.notes)
