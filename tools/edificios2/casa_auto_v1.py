"""Rehace desde cero el interior de una casa del catálogo, conservando el cascarón.

Pasos: analiza el cascarón -> limpia el interior -> escalera recta de 1 (oculta tras muro, llegada con escalón,
medio escalón de cabeza) -> divide cada piso en zona común + cuartos con puerta a la zona común ->
amuebla con el motor (cocina, sala, comedor, camas de estilos variados, baño, estudio) -> loot por cuarto ->
relieve en fachada y cerca -> prueba de recorrido.
"""
import random, sys, collections
from nbtlib import Compound, String
from redeco import load, save, nm, B, AIR, STEP, OPP, CW, CCW, Furnisher, hc, rf, lamp_af, add, PLANTS, is_open
from exterior import outside, is_air, is_door, is_glass, is_solid_wall, decorate
from caminar import walk

CAT = "/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/"
WOODS = ["spruce", "oak", "birch", "dark_oak", "jungle", "acacia", "cherry", "mangrove"]
COLORS = ["white", "light_gray", "gray", "brown", "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "pink"]
WALLS = ["minecraft:white_concrete", "minecraft:smooth_sandstone", "minecraft:smooth_quartz", "minecraft:white_terracotta",
         "minecraft:calcite", "minecraft:mud_bricks", "minecraft:light_gray_concrete"]
TILES = ["minecraft:smooth_quartz", "minecraft:polished_diorite", "supplementaries:checker_block", "minecraft:white_glazed_terracotta",
         "minecraft:calcite", "minecraft:smooth_stone"]
BED_STYLES = ["fancy2", "vanilla2", "fancy2", "litera", "vanilla2", "fancy1", "gemelas"]


def components(cells):
    cells = set(cells); out = []
    while cells:
        st = [cells.pop()]; comp = {st[0]}
        while st:
            a = st.pop()
            for dx, dz in STEP.values():
                q = (a[0] + dx, a[1] + dz)
                if q in cells: cells.discard(q); comp.add(q); st.append(q)
        out.append(comp)
    return out


def connected(cells):
    cells = set(cells)
    if not cells: return False
    st = [next(iter(cells))]; seen = {st[0]}
    while st:
        a = st.pop()
        for dx, dz in STEP.values():
            q = (a[0] + dx, a[1] + dz)
            if q in cells and q not in seen: seen.add(q); st.append(q)
    return len(seen) == len(cells)


# ------------------------------------------------------------------ análisis del cascarón
class Shell:
    def __init__(self, name):
        self.name = name
        self.S = load(CAT + name + ".nbt")
        self.b, self.e = self.S["blocks"], self.S["bes"]
        self.W, self.H, self.L = self.S["size"]
        self.OUT = outside(self.b, self.S["size"])
        # cielo abierto (terrazas, patios): aire sin nada encima
        top = {}
        for (x, y, z), v in self.b.items():
            if not is_air(v): top[(x, z)] = max(top.get((x, z), -1), y)
        for x in range(self.W):
            for z in range(self.L):
                for y in range(top.get((x, z), -1) + 1, self.H):
                    self.OUT.add((x, y, z))
        self.shell = set()
        for p, v in self.b.items():
            if is_air(v): continue
            x, y, z = p
            if any((x + dx, y + dy, z + dz) in self.OUT for dx, dy, dz in
                   ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
                self.shell.add(p)
            elif is_glass(v):
                self.shell.add(p)
        # puertas exteriores (mitad de abajo) y su celda de adentro
        self.ext_doors = []
        for p, v in self.b.items():
            if is_door(v) and "half=lower" in v and p in self.shell:
                x, y, z = p
                ins = [(x + dx, z + dz) for dx, dz in STEP.values() if (x + dx, y, z + dz) not in self.OUT
                       and (x + dx, y, z + dz) not in self.shell]
                if ins:
                    self.ext_doors.append((p, ins[0]))
        self.levels = self._levels()

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)

    def _levels(self):
        cnt = collections.Counter()
        for x in range(self.W):
            for z in range(self.L):
                for y in range(1, self.H - 1):
                    p = (x, y, z)
                    if p in self.OUT or p in self.shell: continue
                    if is_solid_wall(self.get(x, y, z)): continue
                    below = self.get(x, y - 1, z)
                    if is_solid_wall(below) and (x, y - 1, z) not in self.OUT:
                        cnt[y] += 1
        if not cnt: return []
        mx = max(cnt.values())
        lv = []
        for y in sorted(cnt):
            if cnt[y] >= max(10, mx * .35) and (not lv or y - lv[-1] >= 4):
                lv.append(y)
        return lv

    def region(self, y):
        """Celdas interiores del piso y (se quitarán muros y muebles viejos)."""
        cells = set()
        for x in range(1, self.W - 1):
            for z in range(1, self.L - 1):
                if (x, y, z) in self.OUT or (x, y, z) in self.shell or (x, y + 1, z) in self.shell: continue
                if (x, y + 1, z) in self.OUT: continue
                below = self.get(x, y - 1, z)
                if is_air(below) or (x, y - 1, z) in self.OUT: continue
                cells.add((x, z))
        comps, seen = [], set()
        for c in cells:
            if c in seen: continue
            comp, st = set(), [c]; seen.add(c)
            while st:
                a = st.pop(); comp.add(a)
                for dx, dz in STEP.values():
                    q = (a[0] + dx, a[1] + dz)
                    if q in cells and q not in seen:
                        seen.add(q); st.append(q)
            if len(comp) >= 6:
                comps.append(comp)
        return comps


# ------------------------------------------------------------------ constructor
class Casa:
    def __init__(self, name, seed=None):
        self.sh = Shell(name)
        self.name = name
        self.rng = random.Random(seed or name)
        r = self.rng
        self.wood = r.choice(WOODS)
        self.wall = r.choice(WALLS)
        self.tile = r.choice(TILES)
        self.door_wood = r.choice(["spruce", "oak", "birch", "dark_oak", "jungle", "mangrove"])
        self.stair_wood = r.choice(["spruce", "oak", "dark_oak", "birch", "jungle"])
        self.bed_i = r.randrange(len(BED_STYLES))
        self.log = []
        self.kitchen_y = set()
        self.rooms = []           # (y, cells, tipo)
        self.targets = []         # celdas que deben ser alcanzables
        self.S = self.sh.S
        self.b = self.sh.b

    # ---- básicos
    def put(self, x, y, z, st, loot=None):
        self.b[(x, y, z)] = st
        self.S["bes"].pop((x, y, z), None)
        if loot:
            self.S["bes"][(x, y, z)] = Compound({"LootTable": String("imcraftprof:" + loot)})

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)

    # ---- limpieza
    def clear_floor(self, y, cells, ytop):
        sh = self.sh
        for (x, z) in cells:
            for yy in range(y, ytop):
                p = (x, yy, z)
                if p in sh.shell: break
                if p in self.b and not is_air(self.b[p]) or p in self.S["bes"]:
                    self.put(x, yy, z, AIR)

    def slab_material(self, y, cells):
        c = collections.Counter(nm(self.get(x, y, z)) for x, z in cells if is_solid_wall(self.get(x, y, z)))
        return c.most_common(1)[0][0] if c else "minecraft:spruce_planks"

    # ---- escalera
    def stair_options(self, low, up, y0, y1):
        """Tramos rectos de 1 de ancho junto a un muro exterior.
        Devuelve lista de (score, dict): a (arranque), steps, arr (llegada en la losa), e (salida arriba),
        p (lado del cuarto), t (dir de subida), q (lado del muro exterior), wall (muro que la oculta)."""
        n = y1 - y0 - 1
        sh = self.sh
        door_in = {c for _, c in sh.ext_doors}
        opts = []
        for (x, z) in low:
            for t, (tx, tz) in STEP.items():
                cells = [(x + tx * i, z + tz * i) for i in range(n + 3)]
                a, steps, arr, e0 = cells[0], cells[1:n + 1], cells[n + 1], cells[n + 2]
                if not all(c in low for c in [a] + steps + [arr]): continue
                if not all(c in up for c in steps[1:] + [arr]): continue       # s0 no necesita hueco en la losa
                for q in (CW[t], CCW[t]):
                    qx, qz = STEP[q]
                    p = OPP[q]; px, pz = STEP[p]
                    qwall = [(c[0] + qx, c[1] + qz) for c in steps + [arr]
                             if (c[0] + qx, y0 + 1, c[1] + qz) not in sh.shell and (c[0] + qx, c[1] + qz) in low]
                    if qwall and len(qwall) < len(steps) + 1 and False: continue
                    if any(is_door(self.get(c[0] + qx, y0, c[1] + qz)) for c in [a] + steps + [arr]): continue
                    wall0 = [(c[0] + px, c[1] + pz) for c in steps + [arr]]
                    entry = (a[0] + px, a[1] + pz)
                    if entry not in low or any(w not in low for w in wall0): continue
                    if set([a] + steps + [arr] + wall0 + qwall) & door_in or entry in door_in: continue
                    for e in (e0, (arr[0] + px, arr[1] + pz)):
                        if e not in up or e in door_in: continue
                        side = e != e0
                        wall_up = wall0[1:-1] if not side else wall0[1:-1]
                        block = set(steps + [arr] + wall_up + qwall)
                        if not any((e[0] + dx_, e[1] + dz_) in up and (e[0] + dx_, e[1] + dz_) not in block
                                   for dx_, dz_ in STEP.values()): continue
                        dd = min((abs(a[0] - c[0]) + abs(a[1] - c[1]) for c in door_in), default=0)
                        glass = sum(1 for c in steps if is_glass(self.get(c[0] + qx, y0 + 2, c[1] + qz)))
                        corner = 2 if (arr[0] + tx, arr[1] + tz) not in low or (a[0] - tx, a[1] - tz) not in low else 0
                        mid = sum(1 for c in wall0 if all((c[0] + px * k, c[1] + pz * k) in low for k in (1, 2)))
                        score = dd * .5 - glass * 1.5 + corner * 2 + self.rng.random() * .5 - (mid < len(wall0)) * 1 - side * 1.5 - len(qwall) * 1.5
                        opts.append((score, dict(a=a, steps=steps, arr=arr, e=e, p=p, t=t, q=q, wall=wall0, wall_up=wall_up,
                                                 entry=entry, n=n, side=side, s0up=steps[0] in up, qwall=qwall)))
        opts.sort(key=lambda o: -o[0])
        return opts

    def build_stair(self, s, y0, y1):
        mat = f"minecraft:{self.stair_wood}_stairs"
        t = s["t"]
        for i, (x, z) in enumerate(s["steps"]):
            self.put(x, y0 + i, z, B(mat, facing=t, half="bottom", shape="straight", waterlogged=False))
            for yy in range(y0, y0 + i): self.put(x, yy, z, self.wall)
            hi = y1 + 2 if (i > 0 or s["s0up"]) else y1 - 1
            for yy in range(y0 + i + 1, hi):              # cabeza y medio escalón (abre la losa)
                if (x, yy, z) not in self.sh.shell: self.put(x, yy, z, AIR)
        x, z = s["arr"]
        self.put(x, y1 - 1, z, B(mat, facing=t, half="bottom", shape="straight", waterlogged=False))   # llegada: escalón
        for yy in range(y0, y1 - 1): self.put(x, yy, z, self.wall)
        for yy in (y1, y1 + 1):
            if (x, yy, z) not in self.sh.shell: self.put(x, yy, z, AIR)
        # muro que la oculta (abajo) y barandal-muro que cubre el hueco (arriba)
        for (x, z) in s["wall"] + s["qwall"]:
            for yy in range(y0, y1 - 1): self.put(x, yy, z, self.wall)

    def upper_block(self, s, up):
        hole = list(s["steps"][1:]) + ([s["steps"][0]] if s["s0up"] else [])
        keep = set(hole) | {s["arr"], s["e"]}
        walls = set()
        for c in hole:
            for dx, dz in STEP.values():
                q = (c[0] + dx, c[1] + dz)
                if q in up and q not in keep: walls.add(q)
        return set(hole), walls

    def stair_upper_walls(self, s, y1, ytop):
        hole, walls = self.upper_block(s, self.regs_up)
        s["up_block"] = hole | walls | {s["arr"]}
        for (x, z) in walls:
            for yy in range(y1, ytop): self.put(x, yy, z, self.wall)

    # ---- partición: zona común P + cuartos Q con puerta a P
    def partition(self, cells, must, kind, nrooms):
        """cells: región libre. must: celdas que deben quedar en P. kind: 'pb' (planta baja con sala) o 'alta'.
        Devuelve (P, rooms[list of sets], walls set, doors list[(cell, dir_hacia_cuarto)])."""
        xs = [c[0] for c in cells]; zs = [c[1] for c in cells]
        x0, x1, z0, z1 = min(xs), max(xs), min(zs), max(zs)
        best = None
        for axis in ("z", "x"):
            lo, hi = (z0, z1) if axis == "z" else (x0, x1)
            for line in range(lo + 2, hi - 1):
                for pside in (-1, 1):
                    coord = (lambda c: c[1]) if axis == "z" else (lambda c: c[0])
                    P = {c for c in cells if (coord(c) - line) * pside > 0}
                    Q = {c for c in cells if (coord(c) - line) * -pside > 0}
                    Lw = {c for c in cells if coord(c) == line}
                    if not all(m in P for m in must): continue
                    if not Q or not P: continue
                    if not connected(P): continue
                    depthP = len({coord(c) for c in P}); depthQ = len({coord(c) for c in Q})
                    if depthQ < 3: continue
                    if kind == "alta" and depthP > 4: continue
                    if kind == "pb" and depthP < 4: continue
                    res = self.split_rooms(Q, Lw, P, axis, line, pside, nrooms)
                    if not res: continue
                    rooms, walls, doors, sc = res
                    areaP = len(P)
                    sc += (-abs(areaP - .5 * len(cells)) * .15) if kind == "pb" else -areaP * .1
                    # muros que terminan contra ventana: castigo
                    for w in Lw:
                        for d in STEP:
                            if is_glass(self.get(w[0] + STEP[d][0], self.cur_y + 1, w[1] + STEP[d][1])): sc -= 1.5
                    if best is None or sc > best[0]:
                        best = (sc, P, rooms, walls | Lw, doors)
        return best

    def split_rooms(self, Q, Lw, P, axis, line, pside, nrooms):
        """Divide Q con muros perpendiculares a la línea; cada cuarto toca la línea y lleva puerta."""
        along = (lambda c: c[0]) if axis == "z" else (lambda c: c[1])
        vals = sorted({along(c) for c in Q})
        lo, hi = vals[0], vals[-1]
        span = hi - lo + 1
        best = None
        door_in = {c for _, c in self.sh.ext_doors}
        for k in range(min(nrooms), max(nrooms) + 1):
            if span < k * 3 + (k - 1): continue
            # posiciones de muros: intentos aleatorios + reparto uniforme
            trials = []
            w = (span - (k - 1)) / k
            trials.append([round(lo + w * (i + 1) + i) for i in range(k - 1)])
            for _ in range(40):
                cuts = sorted(self.rng.sample(range(lo + 3, hi - 2), k - 1)) if hi - 2 > lo + 3 and k > 1 else []
                trials.append(cuts)
            for cuts in trials:
                if len(set(cuts)) != len(cuts) or any(b - a < 4 for a, b in zip([lo - 1] + cuts, cuts + [hi + 1])): continue
                walls = {c for c in Q if along(c) in cuts}
                rest = Q - walls
                comps = []
                bounds = [lo - 1] + cuts + [hi + 1]
                ok = True
                for a, b_ in zip(bounds, bounds[1:]):
                    R = {c for c in rest if a < along(c) < b_}
                    if not R or not connected(R): ok = False; break
                    comps.append(R)
                if not ok: continue
                # cada cuarto: puerta en la línea Lw hacia P
                doors, sc, sizes = [], 0, []
                for R in comps:
                    cand = []
                    for c in Lw:
                        if any(abs(along(c) - cc) == 0 for cc in cuts): continue
                        if axis == "z":
                            inQ = (c[0], c[1] - pside); inP = (c[0], c[1] + pside)
                        else:
                            inQ = (c[0] - pside, c[1]); inP = (c[0] + pside, c[1])
                        if inQ in R and inP in P:
                            mid = (min(along(q) for q in R) + max(along(q) for q in R)) / 2
                            cand.append((abs(along(c) - mid) * .2 + (3 if c in door_in else 0), c, inQ))
                    if not cand: ok = False; break
                    cand.sort()
                    # la puerta no queda pegada al muro divisorio (para que no estorbe a muebles en esquina)
                    _, dc, inQ = cand[len(cand) // 2] if len(cand) > 2 and self.rng.random() < .3 else cand[0]
                    dq = next(d for d, v in STEP.items() if (dc[0] + v[0], dc[1] + v[1]) == inQ)
                    doors.append((dc, dq))
                    # tamaño: cuartos de 9 a 30
                    a_ = len(R)
                    sc -= max(0, 9 - a_) * 2 + max(0, a_ - 30) * .3
                    sizes.append(a_)
                    xs = {q[0] for q in R}; zs = {q[1] for q in R}
                    if min(len(xs), len(zs)) < 3: sc -= 6
                if not ok: continue
                sizes.sort()
                sc -= sum(max(0, 14 - a_) * 1.2 for a_ in sizes[1:])     # recámaras de al menos ~14
                sc += k * 1.0
                if best is None or sc > best[3]:
                    best = (comps, walls, doors, sc)
        return best

    # ---- muros y puertas
    def build_walls(self, y, walls, ytop):
        for (x, z) in walls:
            for yy in range(y, ytop): self.put(x, yy, z, self.wall)

    def build_door(self, y, c, d):
        x, z = c
        f = d
        self.put(x, y, z, B(f"minecraft:{self.door_wood}_door", facing=f, half="lower", hinge="left", open=False, powered=False))
        self.put(x, y + 1, z, B(f"minecraft:{self.door_wood}_door", facing=f, half="upper", hinge="left", open=False, powered=False))

    # ---- amueblado
    def style(self):
        r = self.rng
        return dict(wood=self.wood, bed=r.choice(COLORS), couch=r.choice(COLORS), rug=r.choice(COLORS),
                    lamp=r.choice(["white", "orange", "yellow", "light_gray"]), lamp2=r.choice(["white", "orange", "yellow"]),
                    cab=r.choice(["white", "light_gray", "gray", "brown"]), app=r.choice(["light", "dark"]), bath="white",
                    cloth=r.choice(COLORS), plants=PLANTS)

    def furnish(self, y, cells, prog, doors, stairs, height, label):
        hs = []
        for (x, z) in cells:
            k = 0
            while k < 8 and is_air(self.get(x, y + k, z)) and (x, y + k, z) not in self.sh.shell: k += 1
            hs.append(k)
        height = min(hs) if hs else 3
        R = dict(y=y, cells=set(cells), doors=set(doors), stairs=set(stairs), names=collections.Counter(), height=height)
        st = self.style()
        F = Cuarto(self.S, R, self.rng, st, self)
        got, loot = [], []
        for k in ("cama", "cocina", "bano", "sala", "comedor", "estudio", "lavanderia"):
            if k not in prog: continue
            n0 = len(F.loot_slots)
            okk = getattr(F, k)()
            if not okk and k == "sala": okk = F.sala_chica()
            if not okk and k == "cama": okk = F.cama(force_small=True)
            if okk: got.append(k)
            if okk and k == "cocina": self.kitchen_y.add(y)
            tab = {"cama": "casa/recamara", "cocina": "casa/cocina", "bano": "casa/bano", "sala": "casa/sala",
                   "comedor": "casa/comedor", "estudio": "casa/libros", "lavanderia": "casa/lavanderia"}[k]
            loot += [(p, tab) for p in F.loot_slots[n0:]]
        if "cama" in prog:
            n0 = len(F.loot_slots); F.ropero(2 if len(cells) >= 14 else 1)
            loot += [(p, "casa/recamara") for p in F.loot_slots[n0:]]
        kind = {"comun_pb": "sala", "sala_comedor": "sala", "comun_alta": "sala", "hall": "hall", "cocina": "cocina",
                "cama": "cama", "bano": "bano", "estudio": "estudio", "lavanderia": "lavanderia"}.get(label.split("+")[0], "hall")
        tabk = {"sala": "casa/sala", "hall": "casa/sala", "cocina": "casa/cocina", "cama": "casa/recamara", "bano": "casa/bano",
                "estudio": "casa/libros", "lavanderia": "casa/lavanderia"}[kind]
        if "+" not in label:
            loot += F.relleno(kind, tabk)
        F.luz()
        for p, tab in loot:
            self.S["bes"][p] = Compound({"LootTable": String("imcraftprof:" + tab)})
        self.log.append(f"  y{y} {label:<10} {len(cells):>3} celdas: {'+'.join(got) or '-'}  loot {len(loot)}")
        return got

    # ---- todo
    def run(self):
        sh = self.sh
        lv = sh.levels
        if not lv:
            raise RuntimeError("sin pisos")
        regs = {y: sh.region(y) for y in lv}
        # tope de cada piso
        tops = {}
        for i, y in enumerate(lv):
            lim = lv[i + 1] - 1 if i + 1 < len(lv) else sh.H
            hs = collections.Counter()
            for comp in regs[y]:
                for (x, z) in comp:
                    if is_solid_wall(self.get(x, y, z)): continue       # muro viejo
                    for yy in range(y + 2, lim + 1):
                        v = self.get(x, yy, z)
                        if (x, yy, z) in sh.shell or (is_solid_wall(v) and not is_solid_wall(self.get(x, yy - 1, z))):
                            hs[yy] += 1; break
            tops[y] = min(lim, hs.most_common(1)[0][0]) if hs else lim
        # 1) limpiar
        for y in lv:
            for comp in regs[y]:
                self.clear_floor(y, comp, tops[y])
        # tapar huecos viejos en losas
        for i, y in enumerate(lv[:-1]):
            ys = lv[i + 1] - 1
            mat = self.slab_material(ys, set().union(*regs[y]) if regs[y] else set())
            up = set().union(*regs[lv[i + 1]]) if regs[lv[i + 1]] else set()
            for (x, z) in up:
                if is_air(self.get(x, ys, z)) and (x, ys, z) not in sh.OUT:
                    self.put(x, ys, z, mat)
        # 2) escaleras entre pisos consecutivos
        stairs = {}
        for i in range(len(lv) - 1):
            y0, y1 = lv[i], lv[i + 1]
            low = max(regs[y0], key=len) if regs[y0] else set()
            up = max(regs[y1], key=len) if regs[y1] else set()
            if not low or not up: continue
            taken = set()
            prev = stairs.get(lv[i - 1]) if i > 0 else None
            if prev:
                taken |= set(prev["steps"] + [prev["arr"], prev["e"]] + prev["wall"] + [prev["a"]])
                taken.add((prev["e"][0] + STEP[prev["p"]][0], prev["e"][1] + STEP[prev["p"]][1]))
            opts = [o for o in self.stair_options(low - taken, up, y0, y1)]
            if not opts:
                self.log.append(f"  ¡sin lugar para escalera {y0}->{y1}!")
                continue
            stairs[y0] = opts[0][1]
        self.stairs = stairs
        for y0, s in stairs.items():
            y1 = lv[lv.index(y0) + 1]
            self.build_stair(s, y0, y1)
            self.regs_up = set().union(*regs[y1]) if regs[y1] else set()
            self.stair_upper_walls(s, y1, tops[y1])
        # 3) cada piso
        door_in = {c: p for p, c in sh.ext_doors}
        for i, y in enumerate(lv):
            self.cur_y = y
            top = tops[y]
            comps = sorted(regs[y], key=len, reverse=True)
            for ci, comp in enumerate(comps):
                free = set(comp)
                must, stair_cells, entries = set(), set(), []
                s_up = stairs.get(y) if ci == 0 else None
                s_dn = stairs.get(lv[i - 1]) if i > 0 and ci == 0 else None
                if s_up:
                    blocked = set(s_up["steps"] + [s_up["arr"]] + s_up["wall"] + s_up["qwall"])
                    free -= blocked
                    must |= {s_up["a"], s_up["entry"]}
                    stair_cells |= {s_up["a"]}
                    entries.append(s_up["a"])
                if s_dn:
                    free -= s_dn["up_block"]
                    must |= {s_dn["e"]}
                    stair_cells |= {s_dn["e"], s_dn["arr"]}
                    entries.append(s_dn["e"])
                for c, p in door_in.items():
                    if c in free and p[1] == y:
                        must.add(c); entries.append(c)
                if not entries:
                    entries.append(next(iter(free)))
                ground = (i == 0)
                multi = len(lv) > 1
                if ground and multi:
                    kind, nrooms, progs = "pb", (1, 2), ["bano", "estudio"]
                elif ground:
                    kind, nrooms, progs = "pb", (2, 3), ["cama", "bano", "cama"]
                else:
                    kind, nrooms, progs = "alta", (2, 3), ["cama", "bano", "cama"]
                all_free, all_must = free, must
                for free in [c for c in components(all_free) if len(c) >= 6]:
                    must_c = all_must & free
                    xs_ = [c[0] for c in free]; zs_ = [c[1] for c in free]
                    fill = len(free) / ((max(xs_) - min(xs_) + 1) * (max(zs_) - min(zs_) + 1))
                    part = None
                    if len(free) >= 30 and fill >= .85:
                        part = self.partition(free, must_c, kind, nrooms)
                        if part is None and kind == "alta":
                            part = self.partition(free, must_c, "pb", nrooms)
                    if part:
                        sc, P, qrooms, walls, doors = part
                        rooms = [P] + list(qrooms)
                    else:
                        rooms, walls, doors = self.bsp(free, set(must_c), 0) if len(free) >= 24 else ([free], set(), [])
                    self.build_walls(y, walls, top)
                    for (c, d) in doors:
                        self.build_door(y, c, d)
                    ent = max(range(len(rooms)), key=lambda k: (len(rooms[k] & must_c), len(rooms[k])))
                    nd = [len(self.doors_for(R, y, [])) for R in rooms]
                    types = self.assign(rooms, ent, ground, multi, i == len(lv) - 1 and len(lv) > 2, nd)
                    h = top - y
                    for R, ty in zip(rooms, types):
                        if ty in ("bano", "lavanderia"):
                            for (x, z) in R: self.put(x, y - 1, z, self.tile)
                        elif ty in ("cama", "estudio"):
                            for (x, z) in R: self.put(x, y - 1, z, f"minecraft:{self.wood}_planks")
                    orden = sorted(range(len(rooms)), key=lambda k: (types[k] != "cocina", types[k] not in ("comun_pb",)))
                    for R, ty in [(rooms[k], types[k]) for k in orden]:
                        prog = {"comun_pb": ["cocina", "sala", "comedor"], "sala_comedor": ["sala", "comedor"], "hall": [], "comun_alta": ["sala"] if len(R) >= 18 else [],
                                "cocina": ["cocina", "comedor"], "cama": ["cama", "estudio"] if len(R) >= 20 else ["cama"], "bano": ["bano"],
                                "estudio": ["estudio", "sala"], "lavanderia": ["lavanderia"]}[ty]
                        if ground and y not in self.kitchen_y and ty in ("sala_comedor", "hall", "estudio", "lavanderia"):
                            prog = ["cocina"] + prog
                        st_c = (stair_cells | set(entries)) & R
                        self.furnish(y, R, prog, self.doors_for(R, y, []), st_c, h, ty)
                        self.rooms.append((y, R, ty)); self.targets.append((y, R))
                    if ground and y not in self.kitchen_y:
                        for R, ty in sorted(zip(rooms, types), key=lambda rt: -len(rt[0])):
                            if ty in ("bano", "cama"): continue
                            self.furnish(y, R, ["cocina"], self.doors_for(R, y, []), (stair_cells | set(entries)) & R, h, ty + "+cocina")
                            if y in self.kitchen_y: break
        return self

    def assign(self, rooms, ent, ground, multi, top_of_many, nd):
        n = len(rooms); A = [len(r) for r in rooms]
        types = [None] * n
        hub = [k for k in range(n) if k != ent and nd[k] >= 3]
        for k in hub: types[k] = "sala_comedor" if A[k] >= 20 else "hall"
        others = [k for k in range(n) if k != ent and k not in hub]
        hall = n >= 3 and A[ent] < 18
        cb = sorted([k for k in others if A[k] >= 5], key=lambda k: (A[k], nd[k]))
        if cb and (n >= 3 or not ground):
            types[cb[0]] = "bano"; others.remove(cb[0])
        others.sort(key=lambda k: -A[k])
        living_done = any(t == "sala_comedor" for t in types)
        if ground:
            if hall and (others or living_done):
                types[ent] = "hall"
                liv = others.pop(0) if not living_done and others else None
            else:
                liv = ent
            if liv is not None:
                if A[liv] >= 30 or not others or A[others[0]] < 12 or (not multi and len(others) < 2):
                    types[liv] = "comun_pb"
                else:
                    types[liv] = "sala_comedor"; types[others.pop(0)] = "cocina"
            for j, k in enumerate(others):
                if multi: types[k] = "estudio" if (j % 2 == 0 and A[k] >= 9) else "lavanderia"
                else: types[k] = "cama" if A[k] >= 8 else "lavanderia"
        else:
            types[ent] = "hall" if hall else "comun_alta"
            for j, k in enumerate(others):
                types[k] = "cama" if A[k] >= 8 else "estudio"
                if top_of_many and j == 2: types[k] = "estudio"
            if n == 1: types[ent] = "cama"
        return types

    def bsp(self, free, must, depth):
        """Partición recursiva por líneas (para plantas irregulares). Devuelve (cuartos, muros, puertas)."""
        area = len(free)
        xs = [c[0] for c in free]; zs = [c[1] for c in free]
        bbox = (max(xs) - min(xs) + 1) * (max(zs) - min(zs) + 1)
        fill = area / bbox
        if (area <= 30 and fill >= .75) or area < 18 or depth > 4:
            return [free], set(), []
        best = None
        for axis in ("x", "z"):
            coord = (lambda c: c[0]) if axis == "x" else (lambda c: c[1])
            perp = ((1, 0) if axis == "x" else (0, 1))
            vals = sorted({coord(c) for c in free})
            for v in vals[2:-2]:
                wall = {c for c in free if coord(c) == v}
                if wall & must: continue
                comps = components(free - wall)
                if len(comps) < 2 or any(len(c) < 6 for c in comps): continue
                if any(min(len({q[0] for q in c}), len({q[1] for q in c})) < 2 for c in comps): continue
                idx = {}
                for k, c in enumerate(comps):
                    for q in c: idx[q] = k
                pairs = collections.defaultdict(list)
                for w in wall:
                    A = (w[0] - perp[0], w[1] - perp[1]); Bq = (w[0] + perp[0], w[1] + perp[1])
                    if A in idx and Bq in idx and idx[A] != idx[Bq]:
                        pairs[tuple(sorted((idx[A], idx[Bq])))].append(w)
                # conexión de todos los pedazos
                g = collections.defaultdict(set)
                for (i_, j_) in pairs: g[i_].add(j_); g[j_].add(i_)
                seen = {0}; st = [0]
                while st:
                    u = st.pop()
                    for w_ in g[u]:
                        if w_ not in seen: seen.add(w_); st.append(w_)
                if len(seen) != len(comps): continue
                fills = []
                for c in comps:
                    cx = [q[0] for q in c]; cz = [q[1] for q in c]
                    fills.append(len(c) / ((max(cx) - min(cx) + 1) * (max(cz) - min(cz) + 1)))
                sc = sum(f * len(c) for f, c in zip(fills, comps)) / area * 10 - len(wall) * .25
                sizes = sorted(len(c) for c in comps)
                sc -= abs(sizes[-1] - sizes[0]) / area * 2
                for w in wall:
                    for d in STEP:
                        if is_glass(self.get(w[0] + STEP[d][0], self.cur_y + 1, w[1] + STEP[d][1])): sc -= 1
                if best is None or sc > best[0]:
                    best = (sc, wall, comps, pairs, perp)
        if best is None:
            return [free], set(), []
        _, wall, comps, pairs, perp = best
        # árbol de puertas
        doors, walls = [], set(wall)
        linked = {0}; edges = sorted(pairs.items(), key=lambda kv: -len(kv[1]))
        changed = True
        while changed:
            changed = False
            for (i_, j_), cand in edges:
                if (i_ in linked) != (j_ in linked):
                    cand = sorted(cand, key=lambda c: (c[0] + c[1]))
                    dcell = cand[len(cand) // 2]
                    d = next(k for k, v in STEP.items() if v == perp)
                    doors.append((dcell, d)); linked |= {i_, j_}; changed = True
        rooms = []
        for c in comps:
            sub_must = (must & c) | {(dc[0] + dx, dc[1] + dz) for dc, _ in doors for dx, dz in STEP.values() if (dc[0] + dx, dc[1] + dz) in c}
            r, w, d = self.bsp(c, sub_must, depth + 1)
            rooms += r; walls |= w; doors += d
        return rooms, walls, doors

    def doors_for(self, cells, y, entries):
        out = []
        for c in cells:
            for d, (dx, dz) in STEP.items():
                if is_door(self.get(c[0] + dx, y, c[1] + dz)):
                    out.append((c, d))
        return out


class Cuarto(Furnisher):
    def __init__(self, S, R, rng, st, casa):
        super().__init__(S, R, rng, st)
        self.casa = casa
        for (x, z) in self.C:                       # lo que ya esté puesto cuenta como ocupado
            if not is_open(S, (x, self.y, z)):
                self.used.add((x, z)); self.groups.append([(x, z)])

    def cocina(self):
        if super().cocina(): return True
        orig = self.runs
        try:
            for k in (2, 1):
                self.runs = lambda d, m, k=k: orig(d, min(m, k))
                if super().cocina(): return True
            return False
        finally:
            self.runs = orig

    def cama(self, force_small=False):
        """Cama con estilo variado: fancy (Handcrafted), vanilla con repisa, litera, gemelas."""
        y, st = self.y, self.st
        c = self.casa
        style = BED_STYLES[c.bed_i % len(BED_STYLES)]
        c.bed_i += 1
        if force_small:
            style = self.rng.choice(["fancy1", "vanilla1"])
        if style == "litera" and self.R["height"] < 4: style = "vanilla2"
        width = {"fancy2": 2, "vanilla2": 2, "litera": 1, "fancy1": 1, "vanilla1": 1, "gemelas": 3}[style]
        if len(self.C) < 14 and width > 1: style, width = ("litera" if self.R["height"] >= 4 else "fancy1"), 1
        for w, sty in ((width, style), (1, "vanilla1" if style.startswith("vanilla") else "fancy1")):
            best = None
            for d in STEP:
                for run in self.runs(d, w):
                    for i in range(len(run) - w + 1):
                        heads = run[i:i + w]
                        if not all(self.solid_wall(h, d, y + 1) for h in heads): continue
                        feet = [add(h, OPP[d]) for h in heads]
                        if not all(self.free(f) for f in feet): continue
                        ns = [run[i - 1]] if i > 0 else []
                        ns += [run[i + w]] if i + w < len(run) else []
                        score = 3 * len(ns) + min(self.door_dist(h) for h in heads)
                        if best is None or score > best[0]:
                            best = (score, d, heads, feet, ns)
            if not best: continue
            _, d, heads, feet, ns = best
            blocks, conts = {}, []
            col, wood = st["bed"], st["wood"]
            def vbed(h, f, yy, cc):
                blocks[(h[0], yy, h[1])] = B(f"minecraft:{cc}_bed", facing=d, part="head", occupied=False)
                blocks[(f[0], yy, f[1])] = B(f"minecraft:{cc}_bed", facing=d, part="foot", occupied=False)
            if sty.startswith("fancy"):
                sh = ["single"] if w == 1 else ["right"] + ["middle"] * (w - 2) + ["left"]
                if CW[d] != "x":  # orden: las plazas crecen hacia CW[d] desde la derecha de la cama
                    pass
                for k, (h, f) in enumerate(zip(heads, feet)):
                    blocks[(h[0], y, h[1])] = B(f"handcrafted:{wood}_fancy_bed", facing=d, part="head", shape=sh[k], color=col, occupied=False)
                    blocks[(f[0], y, f[1])] = B(f"handcrafted:{wood}_fancy_bed", facing=d, part="foot", shape=sh[k], color=col, occupied=False)
            elif sty.startswith("vanilla"):
                for h, f in zip(heads, feet): vbed(h, f, y, col)
                shp = ["single"] if w == 1 else ["left"] + ["middle"] * (w - 2) + ["right"]
                for k, h in enumerate(heads):
                    blocks[(h[0], y + 1, h[1])] = B(f"another_furniture:{wood}_shelf", facing=OPP[d], horizontal=shp[k])
            elif sty == "litera":
                h, f = heads[0], feet[0]
                vbed(h, f, y, col)
                for q in (h, f):
                    blocks[(q[0], y + 1, q[1])] = B(f"minecraft:{wood}_slab", type="top", waterlogged=False)
                vbed(h, f, y + 2, self.rng.choice(COLORS))
            elif sty == "gemelas":
                vbed(heads[0], feet[0], y, col)
                vbed(heads[2], feet[2], y, self.rng.choice(COLORS))
                m = heads[1]
                blocks[(m[0], y, m[1])] = hc(f"{wood}_nightstand", OPP[d], color="none", waterlogged=False)
                blocks[(m[0], y + 1, m[1])] = lamp_af(st["lamp"])
                conts.append((m[0], y, m[1]))
                heads_, feet_ = [heads[0], heads[2]], [feet[0], feet[2]]
            cells = heads + feet + ns
            groups = [heads + feet] + [[q] for q in ns]
            if sty == "gemelas":
                cells = heads + [feet[0], feet[2]] + ns
                groups = [[heads[0], feet[0]], [heads[2], feet[2]], [heads[1]]] + [[q] for q in ns]
            for q in ns:
                blocks[(q[0], y, q[1])] = hc(f"{wood}_nightstand", OPP[d], color="none", waterlogged=False)
                blocks[(q[0], y + 1, q[1])] = lamp_af(st["lamp"])
                conts.append((q[0], y, q[1]))
            if self.commit(blocks, cells, conts, groups=groups):
                rugc = [add(f, OPP[d]) for f in feet if sty != "gemelas"]
                rugc = [r for r in rugc if self.free(r)]
                if len(rugc) >= 1:
                    self.commit({(r[0], y, r[1]): f"minecraft:{st['rug']}_carpet" for r in rugc}, rugc, soft=True)
                return True
        return False

    RELLENO = {
        "sala": ["librero", "mesita", "sillon", "planta", "cajonera", "librero", "silla", "planta"],
        "cama": ["cajonera", "planta", "alacena", "silla", "mesita"],
        "bano": ["gabinete", "planta", "gabinete"],
        "hall": ["banca", "planta", "mesita", "cajonera", "planta"],
        "cocina": ["alacena", "barril", "planta", "alacena"],
        "estudio": ["librero", "librero", "planta", "cajonera", "sillon"],
        "lavanderia": ["gabinete", "barril", "planta", "barril"],
    }
    FRAC = {"sala": .5, "cama": .35, "bano": .35, "hall": .3, "cocina": .4, "estudio": .5, "lavanderia": .5}

    def relleno(self, kind, loot):
        y, st, wood = self.y, self.st, self.st["wood"]
        items = list(self.RELLENO.get(kind, ["planta"]))
        cand = []
        for d in STEP:
            for run in self.runs(d, 1):
                for c in run: cand.append((c, d))
        self.rng.shuffle(cand)
        total = len(cand)
        goal = int(total * self.FRAC.get(kind, .3))
        placed, i = 0, 0
        out = []
        for c, d in cand:
            if placed >= goal or not items: break
            if not self.free(c): continue
            it = items[i % len(items)]
            f = OPP[d]
            wall_up = self.solid_wall(c, d, y + 1)
            p, p1 = (c[0], y, c[1]), (c[0], y + 1, c[1])
            bl, conts = {}, []
            if it == "librero":
                if not wall_up or self.R["height"] < 3: continue
                bl = {p: "minecraft:bookshelf", p1: "minecraft:bookshelf"}
            elif it == "mesita":
                bl = {p: hc(f"{wood}_side_table", f, color="none", waterlogged=False), p1: lamp_af(st["lamp2"])}; conts = [p]
            elif it == "cajonera":
                bl = {p: hc(f"{wood}_drawer", f, shape="single", type=self.rng.randint(1, 4)), p1: self.rng.choice(st["plants"]) if self.rng.random() < .4 else "minecraft:air"}; conts = [p]
            elif it == "sillon":
                bl = {p: B(f"another_furniture:{st['couch']}_sofa", facing=f, type="single")}
            elif it == "silla":
                bl = {p: B(f"another_furniture:{wood}_chair", facing=f, tucked=False, variant=self.rng.randint(1, 4))}
            elif it == "banca":
                bl = {p: hc(f"{wood}_bench", f, color=st["cloth"], shape="single", waterlogged=False)}
            elif it == "planta":
                bl = {p: self.rng.choice(st["plants"])}
            elif it == "gabinete":
                bl = {p: rf(f"{wood}_storage_cabinet", f, hinge="left", open=False)}; conts = [p]
            elif it == "alacena":
                bl = {p: B(f"handcrafted:{wood}_cupboard", facing=f, type=2)}; conts = [p]
            elif it == "barril":
                bl = {p: B("minecraft:barrel", facing="up", open=False)}; conts = [p]
            bl = {k: v for k, v in bl.items() if v != "minecraft:air"}
            if self.commit(bl, [c], conts, groups=[[c]]):
                placed += 1; i += 1
                out += [(q, loot) for q in conts]
            else:
                i += 1
        return out

    def lavanderia(self):
        y, st = self.y, self.st
        for d in STEP:
            for run in self.runs(d, 3):
                cells = run[:3]
                blocks = {(cells[0][0], y, cells[0][1]): rf(f"{st['cab']}_kitchen_sink", OPP[d]),
                          (cells[1][0], y, cells[1][1]): rf(f"{st['wood']}_storage_cabinet", OPP[d], open=False),
                          (cells[2][0], y, cells[2][1]): B("minecraft:barrel", facing="up", open=False)}
                if self.commit(blocks, cells, [(cells[1][0], y, cells[1][1]), (cells[2][0], y, cells[2][1])], groups=[[c] for c in cells]):
                    return True
        return False


# ------------------------------------------------------------------ exterior + prueba
class _W:
    def __init__(self, c): self.c = c; self.b = c.b; self.S = c.S
    def put(self, x, y, z, st): self.c.put(x, y, z, st)


TRIMS = ["stone_brick", "smooth_sandstone", "smooth_quartz", "polished_andesite", "brick", "polished_deepslate", "mud_brick", "polished_granite"]
FENCES = [("spruce_fence", "spruce_fence_gate"), ("dark_oak_fence", "dark_oak_fence_gate"), ("oak_fence", "oak_fence_gate"),
          ("birch_fence", "birch_fence_gate"), ("jungle_fence", "jungle_fence_gate"), ("mangrove_fence", "mangrove_fence_gate")]


def hacer(name, outdir="out", verbose=True):
    c = Casa(name).run()
    r = c.rng
    from redeco import fix_missing
    fix_missing(c.S, r, c.style())
    f, g = r.choice(FENCES)
    rel = decorate(_W(c), trim=r.choice(TRIMS), shutter=r.choice(["spruce", "dark_oak", "oak", "birch", "jungle", "mangrove"]),
                   fence="minecraft:" + f, gate=g, pilaster=None, shutters=r.random() < .7)
    # prueba de recorrido desde la(s) puerta(s) exterior(es)
    starts = []
    for p, inn in c.sh.ext_doors:
        starts.append((inn[0], p[1], inn[1]))
    if not starts:
        starts = [(next(iter(c.targets[0][1]))[0], c.targets[0][0], next(iter(c.targets[0][1]))[1])]
    seen = set()
    for s in starts:
        seen |= walk(c.b, s)
    fails = []
    for (y, cells, ty) in c.rooms:
        if not any((x, y, z) in seen for x, z in cells):
            fails.append((y, ty, len(cells)))
    save(c.S, f"{outdir}/{name}.nbt")
    if verbose:
        print(f"== {name}  pisos {c.sh.levels}  escaleras {len(c.stairs)}  relieve/cerca {rel}")
        for l in c.log: print(l)
        print("  recorrido:", "OK" if not fails else f"FALLA {fails}")
    return c, fails


if __name__ == "__main__":
    for n in sys.argv[1:]:
        hacer(n)
