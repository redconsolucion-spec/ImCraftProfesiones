"""
Redecoración de los edificios del catálogo de imcraftprof (.nbt de estructura) al estilo de la serie:
Handcrafted + Refurbished + Another Furniture + Simply Light. Conserva muros, pisos, escaleras, puertas,
luces, marcadores (imcraftprof:poner/...) y TODAS las tablas de loot (se pasan a los muebles nuevos del mismo cuarto).
"""
import random, collections, copy
import nbtlib
from nbtlib import Compound, List, Int, String

STEP = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
CCW = {v: k for k, v in CW.items()}
AIR = "minecraft:air"


def B(bid, **p):
    return f"{bid}[{','.join(f'{k}={str(v).lower() if isinstance(v, bool) else v}' for k, v in p.items())}]" if p else bid


def nm(b):
    return b.split("[")[0]


def props(b):
    return dict(kv.split("=") for kv in b[b.index("[") + 1:-1].split(",")) if "[" in b else {}


# ------------------------------------------------------------ E/S
def load(path):
    f = nbtlib.load(path)
    pal = f["palette"]
    names = []
    for s in pal:
        n = str(s["Name"]); pr = s.get("Properties")
        names.append(n + ("[" + ",".join(f"{k}={v}" for k, v in pr.items()) + "]" if pr else ""))
    blocks, bes = {}, {}
    for b in f["blocks"]:
        p = tuple(int(c) for c in b["pos"])
        blocks[p] = names[int(b["state"])]
        if "nbt" in b:
            bes[p] = b["nbt"]
    return dict(f=f, size=tuple(map(int, f["size"])), blocks=blocks, bes=bes)


def save(S, path):
    f = S["f"]
    pal, idx = [], {}
    blist = []
    for p, st in sorted(S["blocks"].items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        if st not in idx:
            idx[st] = len(pal)
            c = Compound({"Name": String(nm(st))})
            pr = props(st)
            if pr:
                c["Properties"] = Compound({k: String(v) for k, v in pr.items()})
            pal.append(c)
        e = Compound({"pos": List[Int]([Int(p[0]), Int(p[1]), Int(p[2])]), "state": Int(idx[st])})
        if p in S["bes"]:
            e["nbt"] = S["bes"][p]
        blist.append(e)
    f["palette"] = List[Compound](pal)
    f["blocks"] = List[Compound](blist)
    f.save(path)


# ------------------------------------------------------------ clasificación de bloques
FURN_MODS = ("refurbished_furniture", "handcrafted", "another_furniture", "cfm", "pfm", "nfm")
FURN_VANILLA = ("_bed", "_carpet", "potted_", "flower_pot", "crafting_table", "furnace", "smoker", "cauldron",
                "jukebox", "lectern", "brewing_stand", "loom", "cartography", "fletching", "smithing", "grindstone",
                "composter", "armor_stand", "candle")
KEEP_FURN = ("light_ceiling_light", "ceiling_fan", "light_switch", "lightswitch", "doorbell", "door_mat", "electricity",
             "mailbox", "post_box", "street_light", "lamp")
MISSING = ("cfm:", "pfm:", "nfm:")


def is_marker(S, p):
    be = S["bes"].get(p)
    return be is not None and "LootTable" in be and str(be["LootTable"]).startswith("imcraftprof:poner/")


def is_furniture(S, p):
    b = S["blocks"].get(p, AIR); n = nm(b)
    if n == AIR or is_marker(S, p):
        return False
    ns, bid = n.split(":")
    if any(k in bid for k in KEEP_FURN) and ns == "refurbished_furniture":
        return False
    if ns in FURN_MODS:
        return True
    if ns == "minecraft":
        if bid in ("chest", "barrel", "bookshelf", "trapped_chest"):
            return True
        return any(k in bid for k in FURN_VANILLA)
    if ns == "imcraftprof" and bid in ("cajas_carton", "gabinete_herramientas", "taquilla_personal", "estanteria_libros",
                                       "anaquel_metalico", "caja_herramientas", "caja_militar", "caja_municion", "taquilla_militar"):
        return True
    return False


def is_open(S, p):
    """Celda por la que se puede estar (aire, alfombra, plantas bajas)."""
    b = S["blocks"].get(p, AIR); n = nm(b)
    return n in (AIR, "minecraft:cave_air") or n.endswith("_carpet") or "pressure_plate" in n


def is_wall(S, p):
    """Muro/obstáculo fijo del edificio (no mueble, no puerta, no abierto)."""
    b = S["blocks"].get(p, AIR); n = nm(b)
    if is_open(S, p) or is_furniture(S, p) or is_marker(S, p):
        return False
    return not n.endswith("_door")


def is_door(S, p):
    return nm(S["blocks"].get(p, AIR)).endswith("_door")


# ------------------------------------------------------------ cuartos
def rooms(S):
    W, H, L = S["size"]
    out = []
    for y in range(1, H - 1):
        cand = set()
        for x in range(W):
            for z in range(L):
                p, below = (x, y, z), (x, y - 1, z)
                bl = nm(S["blocks"].get(below, AIR))
                if not (is_wall(S, below) or bl.endswith(("_stairs", "_slab"))) or is_door(S, p):
                    continue
                if is_wall(S, p) or is_wall(S, (x, y + 1, z)):
                    continue
                cand.add((x, z))
        seen = set()
        for c in cand:
            if c in seen:
                continue
            comp, st = [], [c]
            seen.add(c)
            while st:
                a = st.pop(); comp.append(a)
                for d in STEP.values():
                    b = (a[0] + d[0], a[1] + d[1])
                    if b in cand and b not in seen:
                        seen.add(b); st.append(b)
            if len(comp) < 4:
                continue
            if any(x in (0, W - 1) or z in (0, L - 1) for x, z in comp):
                continue                                   # toca la orilla: patio/calle
            roofed = sum(1 for x, z in comp if any(not is_open(S, (x, yy, z)) for yy in range(y + 2, min(H, y + 8))))
            if roofed < len(comp) * .8:
                continue
            out.append(dict(y=y, cells=set(comp)))
    return out


def room_info(S, R):
    y, C = R["y"], R["cells"]
    doors, stairs = set(), set()
    for (x, z) in C:
        for dname, (dx, dz) in STEP.items():
            q = (x + dx, y, z + dz)
            if (q[0], q[2]) in C:
                continue
            if is_door(S, q):
                doors.add(((x, z), dname))
            n = nm(S["blocks"].get(q, AIR))
            if n.endswith("_stairs") or n == "minecraft:ladder" or "scaffold" in n:
                stairs.add((x, z))
        bl = nm(S["blocks"].get((x, y - 1, z), AIR))
        if bl.endswith(("_stairs", "_slab")) or bl == "minecraft:ladder":
            stairs.add((x, z))
        if nm(S["blocks"].get((x, y, z), AIR)) in ("minecraft:ladder",):
            stairs.add((x, z))
    names = collections.Counter()
    for (x, z) in C:
        for yy in (y, y + 1):
            if is_furniture(S, (x, yy, z)):
                names[nm(S["blocks"][(x, yy, z)]).split(":")[1]] += 1
    # altura libre
    hts = []
    for (x, z) in C:
        h = 0
        while is_open(S, (x, y + h, z)) or is_furniture(S, (x, y + h, z)) or is_marker(S, (x, y + h, z)):
            h += 1
            if h > 10: break
        hts.append(h)
    R.update(doors=doors, stairs=stairs, names=names, height=min(hts) if hts else 0)
    return R


def classify(R, residential):
    n = " ".join(R["names"].elements())
    has = lambda *ks: any(k in n for k in ks)
    if not residential and has("anaquel", "taquilla", "cajas_carton", "estanteria", "gabinete", "caja_") and not has("_bed"):
        return "tienda"
    if has("_bed"): return "recamara"
    if has("toilet", "basin", "_bath", "shower"): return "bano"
    if has("stove", "oven", "fridge", "freezer", "kitchen", "sink", "microwave"): return "cocina"
    if has("sofa", "couch", "television"): return "sala"
    if has("anaquel", "taquilla", "cajas_carton", "crate", "estanteria", "gabinete", "caja_"):
        return "tienda" if not residential else ("bodega" if len(R["cells"]) < 20 else "sala")
    if has("desk", "computer"): return "oficina" if not residential else "estudio"
    if has("_table", "_chair"): return "comedor"
    if not residential: return "otro"
    a = len(R["cells"])
    return "sala" if a >= 24 else ("recamara" if a >= 12 else "otro")


# ------------------------------------------------------------ programa de cada cuarto
def program(R, residential):
    n = " ".join(R["names"].elements())
    has = lambda *ks: any(k in n for k in ks)
    a = len(R["cells"])
    prog = []
    if has("stove", "oven", "fridge", "freezer", "kitchen", "sink", "microwave") and not has("basin"):
        prog.append("cocina")
    if has("toilet", "basin", "_bath", "shower"):
        prog.append("bano")
    if has("_bed"):
        prog.append("cama")
    if has("sofa", "couch", "television"):
        prog.append("sala")
    if has("_table", "_chair") and "cocina" in prog or (has("_table") and not prog):
        prog.append("comedor")
    if has("desk", "computer", "estanteria_libros"):
        prog.append("estudio")
    if not prog and residential:
        if has("caja", "anaquel", "cajas_carton", "taquilla", "gabinete", "crate"):
            return []                                       # bodega/cochera: se conserva
        prog = ["sala"] if a >= 24 else (["cama"] if a >= 12 else [])
    if "cocina" in prog and a >= 30 and "comedor" not in prog:
        prog.append("comedor")
    if "cama" in prog and a >= 45 and "sala" not in prog:
        prog.append("sala")
    return prog


LIGHTS = ("light_ceiling_light", "lantern", "sea_lantern", "glowstone", "illuminant", "torch", "_lamp", "shroomlight", "froglight", "lightbulb")


class Room:
    def __init__(self, S, R, rng, style):
        self.S, self.R, self.rng, self.st = S, R, rng, style
        self.y, self.C = R["y"], R["cells"]
        self.used = set()          # celdas ocupadas por muebles (no se pisa)
        self.soft = set()          # alfombras (sí se pisa)
        self.loot_slots = []       # posiciones de contenedores nuevos
        self.groups = []           # grupos de celdas: cada mueble necesita al menos un lado accesible
        self.reserved = set(R["stairs"])
        for (c, d) in R["doors"]:
            self.reserved.add(c)
            dx, dz = STEP[OPP[d]]
            self.reserved.add((c[0] + dx, c[1] + dz))
        # circulación: caminos más cortos entre todas las entradas (puertas y escaleras) quedan libres
        ents = list({c for (c, d) in R["doors"]} | set(R["stairs"]))
        for i in range(len(ents)):
            for j in range(i + 1, len(ents)):
                self.reserved |= set(self._path(ents[i], ents[j]))
        markers = [(x, z) for (x, z) in self.C if any(is_marker(S, (x, yy, z)) for yy in (self.y, self.y + 1))]
        self.used |= set(markers)
        self.groups += [[m] for m in markers]
        self.walls = {d: {c for c in self.C if (c[0] + STEP[d][0], c[1] + STEP[d][1]) not in self.C
                          and is_wall(S, (c[0] + STEP[d][0], self.y, c[1] + STEP[d][1]))} for d in STEP}

    def _path(self, a, b):
        prev, st = {a: None}, [a]
        import collections as _c
        q = _c.deque([a])
        while q:
            u = q.popleft()
            if u == b: break
            for dx, dz in STEP.values():
                v = (u[0] + dx, u[1] + dz)
                if v in self.C and v not in prev:
                    prev[v] = u; q.append(v)
        if b not in prev: return []
        out, u = [], b
        while u is not None:
            out.append(u); u = prev[u]
        return out

    # --- utilidades
    def free(self, c):
        return c in self.C and c not in self.reserved and c not in self.used

    def solid_wall(self, c, d, yy):
        q = (c[0] + STEP[d][0], yy, c[1] + STEP[d][1])
        b = nm(self.S["blocks"].get(q, AIR))
        return is_wall(self.S, q) and "glass" not in b and "pane" not in b and "bars" not in b

    def ok_conn(self, extra_used, extra_groups=()):
        used = self.used | extra_used
        walk = {c for c in self.C if c not in used}
        starts = [c for (c, d) in self.R["doors"]] + list(self.R["stairs"])
        starts = [c for c in starts if c in walk]
        if not starts:
            starts = [next(iter(walk))] if walk else []
        if not starts:
            return False
        seen, st = {starts[0]}, [starts[0]]
        while st:
            a = st.pop()
            for d in STEP.values():
                b = (a[0] + d[0], a[1] + d[1])
                if b in walk and b not in seen:
                    seen.add(b); st.append(b)
        if any(s not in seen for s in starts):
            return False
        # cada mueble (grupo) con al menos un lado accesible
        for g in list(self.groups) + list(extra_groups):
            if not any((c[0] + dx, c[1] + dz) in seen for c in g for dx, dz in STEP.values()):
                return False
        return True

    def commit(self, blocks, cells, containers=(), soft=False, groups=None):
        if soft:
            self.soft |= set(cells)
        else:
            groups = groups if groups is not None else [list(cells)]
            if not self.ok_conn(set(cells), groups):
                return False
            self.used |= set(cells)
            self.groups += groups
        for p, b in blocks.items():
            self.S["blocks"][p] = b
            self.S["bes"].pop(p, None)
        self.loot_slots += list(containers)
        return True

    def runs(self, d, minlen):
        """Tramos libres contiguos pegados al muro d (de izquierda a derecha mirando al muro)."""
        cells = sorted([c for c in self.walls[d] if self.free(c)],
                       key=lambda c: (c[0] * STEP[CW[d]][0] + c[1] * STEP[CW[d]][1]))
        out, cur = [], []
        ax = STEP[CW[d]]
        for c in cells:
            if cur and (c[0] - cur[-1][0], c[1] - cur[-1][1]) == ax:
                cur.append(c)
            else:
                if len(cur) >= minlen: out.append(cur)
                cur = [c]
        if len(cur) >= minlen: out.append(cur)
        return out

    def door_dist(self, c):
        ds = [abs(c[0] - a[0]) + abs(c[1] - a[1]) for (a, d) in self.R["doors"]] or [0]
        return min(ds)


def _shapes(n):
    return ["single"] if n == 1 else ["right"] + ["middle"] * (n - 2) + ["left"]


def rf(name, front, **p):
    return B(f"refurbished_furniture:{name}", facing=OPP[front], **p)


def hc(name, facing, **p):
    return B(f"handcrafted:{name}", facing=facing, **p)


def lamp_af(color):
    return B(f"another_furniture:{color}_lamp", facing="up", base=True, lit=True)


def add(c, d, k=1):
    return (c[0] + STEP[d][0] * k, c[1] + STEP[d][1] * k)


class Furnisher(Room):
    # ---------------- cocina
    def cocina(self):
        st, y = self.st, self.y
        best = None
        for d in STEP:
            for run in self.runs(d, 3):
                score = len(run) * 10 + min(self.door_dist(c) for c in run)
                if best is None or score > best[0]:
                    best = (score, d, run)
        if not best:
            return False
        _, d, run = best
        run = run[:7]
        front = OPP[d]
        seq = ["fridge", "cab", "sink", "drawer", "stove", "drawer", "cab"][:len(run)]
        if "stove" not in seq:
            seq[-1] = "stove"
        tall = self.R["height"] >= 3
        blocks, conts = {}, []
        micro = False
        for c, kind in zip(run, seq):
            p = (c[0], y, c[1])
            up_ok = tall and self.solid_wall(c, d, y + 2)
            if kind == "fridge" and self.solid_wall(c, d, y + 1):
                blocks[p] = rf("light_freezer", front, open=False)
                blocks[(c[0], y + 1, c[1])] = rf("light_fridge", front, open=False)
                conts += [p, (c[0], y + 1, c[1])]
                continue
            if kind in ("fridge", "cab"):
                blocks[p] = rf(f"{st['cab']}_kitchen_cabinetry", front, shape="default")      # (no es contenedor)
            elif kind == "sink":
                blocks[p] = rf(f"{st['cab']}_kitchen_sink", front)
            elif kind == "drawer":
                blocks[p] = rf(f"{st['cab']}_kitchen_drawer", front, open=False); conts.append(p)
            elif kind == "stove":
                blocks[p] = rf(f"{st['app']}_stove", front, open=False)
                if up_ok:
                    blocks[(c[0], y + 2, c[1])] = rf(f"{st['app']}_range_hood", front, powered=False)
                continue
            if up_ok:
                q = (c[0], y + 2, c[1])
                blocks[q] = rf(f"{st['cab']}_kitchen_storage_cabinet", front, hinge="left", open=False); conts.append(q)
            if not micro and kind in ("cab", "drawer"):
                blocks[(c[0], y + 1, c[1])] = rf(f"{st['app']}_microwave", front, open=False); micro = True
        return self.commit(blocks, run, conts, groups=[[c] for c in run])

    # ---------------- cama con buroes y lámparas
    def cama(self):
        st, y = self.st, self.y
        widths = [2, 1] if len(self.C) >= 15 else [1]
        for w in widths:
            best = None
            for d in STEP:
                for run in self.runs(d, w):
                    for i in range(len(run) - w + 1):
                        heads = run[i:i + w]
                        feet = [add(c, OPP[d]) for c in heads]
                        if not all(self.free(f) for f in feet):
                            continue
                        ns = [run[i - 1]] if i > 0 else []
                        ns += [run[i + w]] if i + w < len(run) else []
                        score = 3 * len(ns) + min(self.door_dist(c) for c in heads) + (1 if self.solid_wall(heads[0], d, y + 1) else 0)
                        if best is None or score > best[0]:
                            best = (score, d, heads, feet, ns)
            if not best:
                continue
            _, d, heads, feet, ns = best
            blocks = {}
            for i, (h, f) in enumerate(zip(heads, feet)):
                sh = _shapes(w)[i]
                blocks[(h[0], y, h[1])] = B(f"handcrafted:{st['wood']}_fancy_bed", facing=d, part="head", shape=sh, color=st["bed"], occupied=False)
                blocks[(f[0], y, f[1])] = B(f"handcrafted:{st['wood']}_fancy_bed", facing=d, part="foot", shape=sh, color=st["bed"], occupied=False)
            conts = []
            for c in ns:
                blocks[(c[0], y, c[1])] = hc(f"{st['wood']}_nightstand", OPP[d], color="none", waterlogged=False)
                blocks[(c[0], y + 1, c[1])] = lamp_af(st["lamp"])
                conts.append((c[0], y, c[1]))
            if self.commit(blocks, heads + feet + ns, conts, groups=[heads + feet] + [[c] for c in ns]):
                # tapete al pie de la cama
                rugc = [add(f, OPP[d]) for f in feet]
                rugc += [add(r, CCW[d]) for r in rugc[:1]] + [add(r, CW[d]) for r in rugc[-1:]]
                rugc = [r for r in rugc if self.free(r)]
                if len(rugc) >= 2:
                    self.commit({(r[0], y, r[1]): f"minecraft:{st['rug']}_carpet" for r in rugc}, rugc, soft=True)
                return True
        return False

    # ---------------- ropero
    def ropero(self, n=2):
        st, y = self.st, self.y
        for d in sorted(STEP, key=lambda d: -len(self.walls[d])):
            for run in self.runs(d, n):
                cells = run[:n]
                blocks = {(c[0], y, c[1]): B(f"handcrafted:{st['wood']}_cupboard", facing=OPP[d], type=2) for c in cells}
                if self.commit(blocks, cells, [(c[0], y, c[1]) for c in cells], groups=[[c] for c in cells]):
                    return True
        return False

    # ---------------- sala: sillón, tele enfrente, mesita, tapete, lámpara
    def sala(self):
        st, y = self.st, self.y
        for n in (3, 2):
            cands = []
            for d in STEP:
                for run in self.runs(d, n):
                    for i in range(len(run) - n + 1):
                        seg = run[i:i + n]
                        mid = seg[n // 2]
                        # buscar el muro de enfrente en la dirección OPP[d]
                        k, tv = 1, None
                        while k <= 7:
                            c = add(mid, OPP[d], k)
                            if c not in self.C:
                                break
                            tv = c; k += 1
                        if tv is None or k < 4 or tv not in self.walls[OPP[d]] or not self.free(tv):
                            continue
                        cands.append((min(self.door_dist(c) for c in seg) + k, d, seg, mid, tv, k))
            if not cands:
                for d in STEP:
                    for run in self.runs(d, n):
                        for i in range(len(run) - n + 1):
                            seg = run[i:i + n]; mid = seg[n // 2]
                            if all(self.free(add(c, OPP[d])) for c in seg):
                                cands.append((min(self.door_dist(c) for c in seg), d, seg, mid, None, 3))
            for _, d, seg, mid, tvc, k in sorted(cands, reverse=True, key=lambda t: t[0]):
                facing = OPP[d]
                along = CW[d]
                shapes = _shapes(n)
                if along == CCW[facing]:
                    shapes = shapes[::-1]
                blocks = {(c[0], y, c[1]): hc(f"{st['wood']}_couch", facing, shape=s, color=st["couch"], waterlogged=False)
                          for c, s in zip(seg, shapes)}
                cells, conts, groups = list(seg), [], [seg]
                if tvc is not None:
                    blocks[(tvc[0], y, tvc[1])] = rf(f"{st['wood']}_drawer", d, open=False)
                    blocks[(tvc[0], y + 1, tvc[1])] = rf("television", d, powered=False)
                    cells.append(tvc); conts.append((tvc[0], y, tvc[1])); groups.append([tvc])
                if not self.commit(blocks, cells, conts, groups=groups):
                    continue
                # mesita de centro si hay fondo
                tbl = add(mid, facing, 2)
                if k >= 5 and self.free(tbl):
                    self.commit({(tbl[0], y, tbl[1]): B(f"handcrafted:{st['wood']}_table", shape="single", color="none", waterlogged=False),
                                 (tbl[0], y + 1, tbl[1]): B("minecraft:candle", candles=3, lit=True, waterlogged=False)}, [tbl])
                rugc = [add(c, facing) for c in seg] + [add(c, facing, 2) for c in seg]
                rugc = [r for r in rugc if self.free(r) and r != tbl]
                self.commit({(r[0], y, r[1]): f"minecraft:{st['rug']}_carpet" for r in rugc}, rugc, soft=True)
                # mesita lateral con lámpara
                for side in (add(seg[0], CCW[d]), add(seg[-1], CW[d])):
                    if side in self.walls[d] and self.free(side):
                        if self.commit({(side[0], y, side[1]): hc(f"{st['wood']}_side_table", facing, color="none", waterlogged=False),
                                        (side[0], y + 1, side[1]): lamp_af(st["lamp2"])}, [side], [(side[0], y, side[1])]):
                            break
                return True
        return False

    def sala_chica(self):
        st, y = self.st, self.y
        for d in STEP:
            for run in self.runs(d, 2):
                a, b = run[0], run[1]
                if not self.free(add(a, OPP[d])):
                    continue
                blocks = {(a[0], y, a[1]): B(f"another_furniture:{st['couch']}_sofa", facing=OPP[d], type="single"),
                          (b[0], y, b[1]): hc(f"{st['wood']}_side_table", OPP[d], color="none", waterlogged=False),
                          (b[0], y + 1, b[1]): lamp_af(st["lamp2"])}
                if self.commit(blocks, [a, b], [(b[0], y, b[1])], groups=[[a], [b]]):
                    r = add(a, OPP[d])
                    self.commit({(r[0], y, r[1]): f"minecraft:{st['rug']}_carpet"}, [r], soft=True)
                    return True
        return False

    # ---------------- comedor
    def comedor(self):
        st, y = self.st, self.y
        for (w, h) in ((3, 2), (2, 3), (2, 2), (2, 1), (1, 2), (1, 1)):
            cands = []
            for (x0, z0) in self.C:
                tab = [(x0 + i, z0 + j) for i in range(w) for j in range(h)]
                ring = [(x0 + i, z0 - 1) for i in range(w)] + [(x0 + i, z0 + h) for i in range(w)] + \
                       [(x0 - 1, z0 + j) for j in range(h)] + [(x0 + w, z0 + j) for j in range(h)]
                if not all(self.free(c) and c not in self.soft for c in tab):
                    continue
                if sum(1 for c in ring if self.free(c)) < max(2, len(ring) - 2):
                    continue
                cx = sum(c[0] for c in self.C) / len(self.C); cz = sum(c[1] for c in self.C) / len(self.C)
                cands.append((-(abs(x0 + w / 2 - cx) + abs(z0 + h / 2 - cz)), tab, ring))
            for _, tab, ring in sorted(cands, reverse=True)[:12]:
                tset = set(tab); blocks = {}
                for (x, z) in tab:
                    n_, e_, s_, w_ = (x, z - 1) in tset, (x + 1, z) in tset, (x, z + 1) in tset, (x - 1, z) in tset
                    shape = table_shape(n_, e_, s_, w_)
                    blocks[(x, y, z)] = B(f"handcrafted:{st['wood']}_table", shape=shape, color=st["cloth"], waterlogged=False)
                chairs = []
                for c in ring:
                    if not self.free(c):
                        continue
                    for d in STEP:
                        if add(c, d) in tset:
                            blocks[(c[0], y, c[1])] = hc(f"{st['wood']}_chair", d, color=st["cloth"], waterlogged=False)
                            chairs.append(c); break
                if self.commit(blocks, tab + chairs):
                    x, z = tab[0]
                    self.S["blocks"][(x, y + 1, z)] = B("minecraft:candle", candles=3, lit=True, waterlogged=False)
                    return True
        return False

    # ---------------- baño
    def bano(self):
        st, y = self.st, self.y
        done = 0
        # tina de 2 a lo largo de un muro
        for d in STEP:
            for run in self.runs(d, 2):
                a, b = run[0], run[1]
                along = CW[d]
                blocks = {(a[0], y, a[1]): B(f"refurbished_furniture:{st['bath']}_bath", facing=along, type="bottom"),
                          (b[0], y, b[1]): B(f"refurbished_furniture:{st['bath']}_bath", facing=along, type="head")}
                if len(self.C) >= 8 and self.commit(blocks, [a, b]):
                    done += 1; break
            if done: break
        for item in ("toilet", "basin"):
            placed = False
            for d in STEP:
                for run in self.runs(d, 1):
                    c = run[0]
                    if self.commit({(c[0], y, c[1]): rf(f"{st['bath']}_{item}", OPP[d])}, [c]):
                        placed = True; break
                if placed: break
        return True

    # ---------------- estudio
    def estudio(self):
        st, y = self.st, self.y
        for d in STEP:
            for run in self.runs(d, 1):
                c = run[len(run) // 2]
                ch = add(c, OPP[d])
                if not self.free(ch):
                    continue
                blocks = {(c[0], y, c[1]): hc(f"{st['wood']}_desk", d, color=st["cloth"], waterlogged=False),
                          (c[0], y + 1, c[1]): lamp_af(st["lamp"]),
                          (ch[0], y, ch[1]): hc(f"{st['wood']}_chair", d, color=st["cloth"], waterlogged=False)}
                if self.commit(blocks, [c, ch], [(c[0], y, c[1])], groups=[[c, ch]]):
                    for run2 in self.runs(d, 2):
                        cells = run2[:2]
                        if self.commit({(q[0], yy, q[1]): "minecraft:bookshelf" for q in cells for yy in (y, y + 1)}, cells):
                            break
                    return True
        return False

    # ---------------- detalles
    def plantas(self, n=2):
        st, y = self.st, self.y
        corners = [c for c in self.C if self.free(c) and sum(1 for d in STEP if c in self.walls[d]) >= 2]
        self.rng.shuffle(corners)
        k = 0
        for c in corners:
            if k >= n: break
            if self.commit({(c[0], y, c[1]): self.rng.choice(st["plants"])}, [c]):
                k += 1

    def extra_container(self):
        st, y = self.st, self.y
        for d in STEP:
            for run in self.runs(d, 1):
                for c in run:
                    if self.commit({(c[0], y, c[1]): hc(f"{st['wood']}_drawer", OPP[d], shape="single", type=1)}, [c], [(c[0], y, c[1])]):
                        return True
        return False

    def barrel_on_top(self):
        """Respaldo: barril encima de un mueble bajo pegado al muro (cajonera, buró, ropero)."""
        y = self.y
        for (x, z) in sorted(self.used):
            b = nm(self.S["blocks"].get((x, y, z), AIR))
            if any(k in b for k in ("cupboard", "drawer", "counter", "desk", "cabinetry", "side_table")) and "storage" not in b and is_open(self.S, (x, y + 1, z)):
                if any((x, z) in self.walls[d] for d in STEP):
                    self.S["blocks"][(x, y + 1, z)] = B("minecraft:barrel", facing="up", open=False)
                    return (x, y + 1, z)
        return None

    def luz(self):
        y, h = self.y, self.R["height"]
        for (x, z) in self.C:
            for yy in range(y, y + h + 1):
                if any(k in nm(self.S["blocks"].get((x, yy, z), AIR)) for k in LIGHTS):
                    return
        cx = round(sum(c[0] for c in self.C) / len(self.C)); cz = round(sum(c[1] for c in self.C) / len(self.C))
        best = min(self.C, key=lambda c: abs(c[0] - cx) + abs(c[1] - cz))
        top = y + h - 1
        if top > y + 1 and is_open(self.S, (best[0], top, best[1])):
            self.S["blocks"][(best[0], top, best[1])] = B("simplylight:illuminant_panel", facing="down")


def table_shape(n, e, s, w):
    if n and e and s and w: return "center"
    if n and e and s: return "west_center"
    if n and e and w: return "south_center"
    if n and s and w: return "east_center"
    if e and s and w: return "north_center"
    if n and s: return "east_west_center"
    if e and w: return "north_south_center"
    if n and e: return "south_west_corner"
    if e and s: return "north_west_corner"
    if s and w: return "north_east_corner"
    if w and n: return "south_east_corner"
    if n: return "north_side"
    if e: return "east_side"
    if s: return "south_side"
    if w: return "west_side"
    return "single"


# ------------------------------------------------------------ bloques de mods que no están instalados
MISSING_MAP = {
    "basic_sink": ("sink", None), "sink_light": ("sink", None), "basic_toilet": ("toilet", None), "toilet_light": ("toilet", None),
    "oven_light": ("stove", None), "iron_stove": ("stove", None), "gray_stove": ("stove", None),
    "freezer_light": ("freezer", None), "white_freezer": ("freezer", None), "gray_freezer": ("freezer", None),
    "liquid_crystal_display_television": ("tv", None),
}


def fix_missing(S, rng, st):
    rep = collections.Counter()
    for p, b in list(S["blocks"].items()):
        n = nm(b)
        if not n.startswith(MISSING):
            continue
        bid = n.split(":")[1]
        x, y, z = p
        opens = [d for d in STEP if is_open(S, (x + STEP[d][0], y, z + STEP[d][1]))]
        front = next((d for d in opens if is_wall(S, (x - STEP[d][0], y, z - STEP[d][1]))), opens[0] if opens else "south")
        kind = MISSING_MAP.get(bid, (None,))[0]
        if bid.endswith("sofa"):
            color = bid.replace("_simple_sofa", "").replace("_sofa", "")
            new = B(f"another_furniture:{color if color in ('gray','brown','red','white','black','blue','green') else 'gray'}_sofa", facing=front, type="single")
        elif kind == "sink": new = rf(f"{st['cab']}_kitchen_sink", front)
        elif kind == "toilet": new = rf("white_toilet", front)
        elif kind == "stove": new = rf(f"{st['app']}_stove", front, open=False)
        elif kind == "freezer":
            new = rf("light_freezer", front, open=False)
            if is_open(S, (x, y + 1, z)):
                S["blocks"][(x, y + 1, z)] = rf("light_fridge", front, open=False)
        elif kind == "tv": new = rf("television", front, powered=False)
        else: new = AIR
        S["blocks"][p] = new
        rep[f"{bid}->{nm(new).split(':')[-1]}"] += 1
    return rep


RESIDENTIAL = ("casa", "campo_casa", "campo_jacal", "campo_adobe", "departamentos", "vecindad", "ciudad_duplex", "metro_deptos_altos",
               "metro_hotel", "motel", "pueblo_dos_aguas", "pueblo_una_caida", "pueblo_casa_cura", "esp_prepper", "esp_penthouse",
               "esp_veterano", "esp_curandera", "esp_cazador", "esp_boticario", "granja", "pueblo_adobe_corral", "pueblo_troje")
WOODS = ["dark_oak", "spruce", "oak", "birch"]
COLORS = ["brown", "gray", "white", "green", "blue", "red", "orange", "light_gray", "cyan"]
PLANTS = ["minecraft:potted_azalea_bush", "minecraft:potted_fern", "handcrafted:terracotta_wide_pot", "minecraft:potted_bamboo",
          "minecraft:potted_flowering_azalea_bush"]


def style_for(name, rng):
    c = rng.choice(COLORS)
    return dict(wood=rng.choice(WOODS), bed=c, couch=rng.choice(COLORS), rug=rng.choice(COLORS), lamp=rng.choice(["white", "orange", "yellow", "light_gray"]),
                lamp2=rng.choice(["white", "orange", "yellow"]), cab=rng.choice(["white", "light_gray", "gray", "brown"]),
                app=rng.choice(["light", "dark"]), bath="white", cloth=rng.choice(COLORS), plants=PLANTS)


def redecorate(src, dst, name, log=print):
    rng = random.Random(name)
    S = load(src)
    residential = name.startswith(RESIDENTIAL)
    st = style_for(name, rng)
    rep = {"faltantes": fix_missing(S, rng, st), "cuartos": [], "loot_perdido": []}
    loot_before = sum(1 for p, be in S["bes"].items() if "LootTable" in be)
    for R in rooms(S):
        room_info(S, R)
        prog = program(R, residential)
        if not residential and classify(R, False) in ("tienda", "oficina", "otro", "comedor"):
            prog = []
        if not prog:
            rep["cuartos"].append((R["y"], len(R["cells"]), "se conserva")); Furnisher(S, R, rng, st).luz()
            continue
        # quitar muebles viejos guardando el loot (con respaldo por si no cabe nada nuevo)
        snap_b = {p: S["blocks"].get(p) for (x, z) in R["cells"] for p in [(x, yy, z) for yy in range(R["y"], R["y"] + 4)]}
        snap_e = {p: S["bes"][p] for p in snap_b if p in S["bes"]}
        loot = []
        for (x, z) in R["cells"]:
            for yy in range(R["y"], R["y"] + 3):
                p = (x, yy, z)
                if is_furniture(S, p):
                    be = S["bes"].pop(p, None)
                    if be is not None and "LootTable" in be:
                        loot.append(be["LootTable"])
                    S["blocks"][p] = AIR
        F = Furnisher(S, R, rng, st)
        order = [k for k in ("cama", "cocina", "bano", "sala", "comedor", "estudio") if k in prog]
        got = [k for k in order if getattr(F, k)()]
        if "sala" in prog and "sala" not in got and F.sala_chica():
            got.append("sala")
        if not got:                                         # no cupo nada: se deja como estaba
            for p, b in snap_b.items():
                if b is None: S["blocks"].pop(p, None)
                else: S["blocks"][p] = b
                S["bes"].pop(p, None)
            S["bes"].update(snap_e)
            rep["cuartos"].append((R["y"], len(R["cells"]), "se conserva (sin espacio)"))
            Furnisher(S, R, rng, st).luz()
            continue
        if "cama" in prog:
            F.ropero(2 if len(R["cells"]) >= 14 else 1)
        need = len(loot) - len(F.loot_slots)
        while need > 0 and F.extra_container():
            need -= 1
        F.plantas(2 if len(R["cells"]) >= 20 else 1)
        slots = list(F.loot_slots)
        for t in loot:
            if not slots:
                p = F.barrel_on_top()
                if p: slots = [p]
            if not slots:
                rep["loot_perdido"].append(str(t)); continue
            p = slots.pop(0)
            S["bes"][p] = Compound({"LootTable": String(t)})
        F.luz()
        rep["cuartos"].append((R["y"], len(R["cells"]), "+".join(got) or "-", len(loot)))
    loot_after = sum(1 for p, be in S["bes"].items() if "LootTable" in be)
    rep["loot"] = (loot_before, loot_after)
    save(S, dst)
    return rep
