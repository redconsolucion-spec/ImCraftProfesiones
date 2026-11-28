"""Generador de edificios para Lost Cities a partir de planos (tools/planos.py).

Convierte un plano (cuartos, puertas, escaleras, muebles por código) en partes de Lost Cities con:
  - planta baja elevada un bloque (escalón en la entrada) para que no se vea enterrada,
  - muros, ventanas, franjas y luces según el estilo del edificio,
  - muebles de Refurbished Furniture orientados y conectados (mesas, escritorios, sillones, barras),
  - escaleras de ida y vuelta o escaleras de mano entre pisos,
  - edificios de varios chunks (multibuildings),
  - validación de todos los bloques contra los estados reales de Minecraft 1.20.1 y Refurbished.

Coordenadas: x = este, z = sur, y = arriba. Lost Cities: slices[y][z] = cadena de x.
"""
import json
import os
import re
from collections import defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources", "data", "imcraftprof", "lostcities")
FH = 6  # altura de piso de Lost Cities

DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
OPP = {"north": "south", "south": "north", "west": "east", "east": "west"}
CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
CCW = {v: k for k, v in CW.items()}
SHORT = {"n": "north", "s": "south", "w": "west", "e": "east", "N": "north", "S": "south", "W": "west", "E": "east"}


# ---------------------------------------------------------------------------------------------- validación

def _load_states(path, ns):
    out = {}
    for line in open(path):
        line = line.strip()
        if not line:
            continue
        name, _, js = line.partition(" ")
        out[f"{ns}:{name}"] = json.loads(js) if js else {}
    return out


KNOWN = {}
KNOWN.update(_load_states(os.path.join(HERE, "ref", "mc_states.txt"), "minecraft"))
KNOWN.update(_load_states(os.path.join(HERE, "ref", "rf_states.txt"), "refurbished_furniture"))
# Otros mods de muebles (sacados de sus blockstates con .github/workflows/inspect.yml)
for _ns in ("pfm", "cfm", "nfm", "furniture", "assortedstorage", "steelhold", "tacz", "vehicle_restored", "engineersdecor"):
    _p = os.path.join(HERE, "ref", f"{_ns}_states.txt")
    if os.path.exists(_p):
        KNOWN.update(_load_states(_p, _ns))
# Bloques de ImCraft
KNOWN["imcraftprof:gabinete_herramientas"] = {"facing": ["east", "north", "south", "west"]}
KNOWN["imcraftprof:caja_herramientas"] = {"facing": ["east", "north", "south", "west"]}
_F4 = ["east", "north", "south", "west"]
_CARGA = ["vacio", "algo", "lleno"]
for _n in ("taquilla_militar", "taquilla_personal"):
    KNOWN[f"imcraftprof:{_n}"] = {"facing": _F4, "half": ["lower", "upper"], "open": ["false", "true"]}
for _n in ("caja_militar", "caja_municion"):
    KNOWN[f"imcraftprof:{_n}"] = {"facing": _F4, "open": ["false", "true"]}
KNOWN["imcraftprof:anaquel_metalico"] = {"facing": _F4, "half": ["lower", "upper"], "carga": _CARGA}
KNOWN["imcraftprof:cajas_carton"] = {"facing": _F4, "cantidad": ["1", "2", "3"], "carga": _CARGA}
# barricadas y lámina (tools/barricadas.py)
KNOWN["imcraftprof:costales"] = {}
KNOWN["imcraftprof:costales_losa"] = {"type": ["bottom", "double", "top"], "waterlogged": ["false", "true"]}
for _n in ("concertina", "erizo_checo", "caballete_militar"):
    KNOWN[f"imcraftprof:{_n}"] = {"facing": _F4}
for _n in ("malla_ciclonica", "malla_puas"):
    KNOWN[f"imcraftprof:{_n}"] = {d: ["false", "true"] for d in ("east", "north", "south", "west", "waterlogged")}
KNOWN["imcraftprof:porton_malla"] = {"facing": _F4, "half": ["lower", "upper"], "hinge": ["left", "right"],
                                     "open": ["false", "true"], "powered": ["false", "true"]}
for _c in ("galvanizada", "oxidada", "roja", "verde", "azul"):
    KNOWN[f"imcraftprof:lamina_{_c}"] = {}
    KNOWN[f"imcraftprof:lamina_{_c}_escalera"] = {"facing": _F4, "half": ["bottom", "top"],
                                                  "shape": ["inner_left", "inner_right", "outer_left", "outer_right", "straight"],
                                                  "waterlogged": ["false", "true"]}
    KNOWN[f"imcraftprof:lamina_{_c}_losa"] = {"type": ["bottom", "double", "top"], "waterlogged": ["false", "true"]}
# teja de barro (techos de pueblo)
KNOWN["imcraftprof:teja"] = {}
KNOWN["imcraftprof:teja_escalera"] = {"facing": _F4, "half": ["bottom", "top"],
                                     "shape": ["inner_left", "inner_right", "outer_left", "outer_right", "straight"],
                                     "waterlogged": ["false", "true"]}
KNOWN["imcraftprof:teja_losa"] = {"type": ["bottom", "double", "top"], "waterlogged": ["false", "true"]}
KNOWN["imcraftprof:estanteria_libros"] = {"facing": _F4, "carga": _CARGA}

# Mods cuyo "facing" es la espalda del mueble (MrCrayfish y Nosiphus). En los demás es el frente.
BACK_FACING = {"refurbished_furniture", "cfm", "nfm", "vehicle_restored"}
EXTRA_PROPS = {"waterlogged": ["true", "false"]}
BUILTIN_PROPS = {
    "chest": {"facing": ["north", "south", "east", "west"], "type": ["single", "left", "right"]},
    "bed": {"facing": ["north", "south", "east", "west"], "part": ["head", "foot"], "occupied": ["true", "false"]},
}
CONTAINERS = re.compile(r"(chest|barrel|_crate|_drawer|storage_cabinet|_fridge|_freezer|mail_box|_cooler|_herramientas|_cabinet|coffer|taquilla_militar|taquilla_personal|caja_militar|caja_municion|anaquel_metalico|cajas_carton|estanteria_libros)$")


def parse(state):
    m = re.match(r"^([a-z0-9_:]+)(?:\[(.*)\])?$", state)
    assert m, f"estado mal escrito: {state}"
    props = {}
    if m.group(2):
        for kv in m.group(2).split(","):
            k, v = kv.split("=")
            props[k] = v
    return m.group(1), props


def validate(state):
    name, props = parse(state)
    assert name in KNOWN, f"bloque desconocido: {name}"
    allowed = dict(KNOWN[name])
    short = name.split(":")[1]
    for key, extra in BUILTIN_PROPS.items():
        if short == key or short.endswith("_" + key):
            allowed.update(extra)
    allowed.update(EXTRA_PROPS)
    for k, v in props.items():
        assert k in allowed, f"{state}: propiedad {k} no existe"
        vals = allowed[k]
        if set(vals) <= {"true", "false"}:
            vals = ["true", "false"]
        assert v in vals, f"{state}: valor {k}={v} no válido ({vals})"


def st(name, **props):
    if ":" not in name:
        name = "minecraft:" + name
    if not props:
        return name
    return name + "[" + ",".join(f"{k}={str(v).lower()}" for k, v in props.items()) + "]"


def rf(name, **props):
    return st("refurbished_furniture:" + name, **props)


# ---------------------------------------------------------------------------------------------- rejilla

class Grid:
    def __init__(self, W, D):
        self.W, self.D = W, D
        self.b = {}        # (x,y,z) -> estado
        self.loot = {}     # (x,y,z) -> condición de botín

    def set(self, x, y, z, state, loot=None):
        if 0 <= x < self.W and 0 <= z < self.D:
            if state is None:
                self.b.pop((x, y, z), None)
                self.loot.pop((x, y, z), None)
            else:
                self.b[(x, y, z)] = state
                if loot:
                    self.loot[(x, y, z)] = loot
                else:
                    self.loot.pop((x, y, z), None)

    def get(self, x, y, z):
        return self.b.get((x, y, z))

    def name(self, x, y, z):
        s = self.b.get((x, y, z))
        return parse(s)[0] if s else None

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in range(min(x0, x1), max(x0, x1) + 1):
                    self.set(x, y, z, state)


# ---------------------------------------------------------------------------------------------- estilos

DEFAULT_STYLE = {
    "wall": "smooth_quartz", "corner": "quartz_pillar", "stripe": "blue_concrete", "band": "light_blue_concrete",
    "base": "polished_andesite", "glass": "light_gray_stained_glass", "inner": "white_concrete",
    "door": "dark_oak_door", "wood": "oak", "kcolor": "white", "sofa": "gray", "bed": "white", "toilet": "white",
    "fence": "dark_oak_fence", "roof": "smooth_stone", "light": "sea_lantern", "plant": "potted_fern",
    "floors": {
        "publico": "polished_andesite", "oficina": "light_gray_concrete", "servicio": "white_concrete",
        "dormir": "oak_planks", "clinico": "white_concrete", "bodega": "stone_bricks", "especial": "gray_concrete",
        "pasillo": "polished_andesite", "exterior": "gray_concrete",
    },
    "storefront": True,  # ventanas grandes en la planta baja de cuartos públicos
}


def make_style(**over):
    s = json.loads(json.dumps(DEFAULT_STYLE))
    floors = over.pop("floors", {})
    s.update(over)
    s["floors"].update(floors)
    return s


# ---------------------------------------------------------------------------------------------- especificación

class Spec:
    """Cómo convertir un plano en edificio.

    stories: índices de plan.floors para cada piso desde la planta baja (repetir un índice = piso igual).
    cellar: índice del plano del sótano (o None). roof: índice del plano de azotea (o None).
    loot: código de mueble -> tabla de botín (p. ej. "casa/oficina" o "edificio/policia").
    """

    def __init__(self, plan, style, stories, loot, factor, cellar=None, roof=None, courtyards=(),
                 covered=(), post=None, desc=""):
        self.plan, self.style, self.stories, self.loot = plan, style, stories, loot
        self.factor, self.cellar, self.roof = factor, cellar, roof
        self.courtyards, self.covered, self.post = set(courtyards), set(covered), post
        self.key = plan.key
        self.margin = getattr(plan, "margin", (2, 1, 1))   # banqueta: frente (norte), lados, atrás
        f, sd, bk = self.margin
        self.FW, self.FD = plan.cw * 16, plan.ch * 16      # tamaño total (chunks)
        self.W, self.D = self.FW - 2 * sd, self.FD - f - bk  # tamaño del edificio


class Level:
    """Un nivel del edificio ya ubicado en y."""

    def __init__(self, idx, fl, floor_ys, b, top):
        self.idx, self.fl = idx, fl          # idx: -1 sótano, 0 planta baja, 1.. pisos
        self.floor_ys = floor_ys             # capas de piso (planta baja: cimiento + piso)
        self.b, self.top = b, top            # primera y última capa habitable
        self.walls = set()                   # (x, z) muros
        self.room = {}                       # (x, z) -> índice de cuarto
        self.kinds = {}                      # índice de cuarto -> tipo
        self.stair_cells = set()


def _level_geometry(idx):
    if idx == -1:
        return [-FH], -FH + 1, -1
    if idx == 0:
        return [0, 1], 2, FH - 1
    y = idx * FH
    return [y], y + 1, y + FH - 1


# ---------------------------------------------------------------------------------------------- conversión

class Builder:
    def __init__(self, spec):
        self.s = spec
        self.st = spec.style
        self.g = Grid(spec.W, spec.D)
        self.levels = []
        self.notes = []
        self.roof_y = len(spec.stories) * FH

    # ------------------------------------------------------------------ utilidades
    def is_ext_room(self, lv, r):
        return r is not None and lv.kinds[r] == "exterior"

    def room_name(self, lv, r):
        return lv.fl.rooms[r][4] if r is not None else ""

    def courtyard(self, lv, r):
        return r is not None and self.room_name(lv, r) in self.s.courtyards

    # ------------------------------------------------------------------ análisis del plano
    def analyse(self, lv):
        W, D = self.s.W, self.s.D
        for i, (x0, z0, x1, z1, name, kind) in enumerate(lv.fl.rooms):
            lv.kinds[i] = kind
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1):
                    lv.room[(x, z)] = i
        for z in range(D):
            for x in range(W):
                r = lv.room.get((x, z))
                if x in (0, W - 1) or z in (0, D - 1):
                    lv.walls.add((x, z))
                    continue
                if r is None:
                    lv.walls.add((x, z))
                    continue
                for (dx, dz) in ((1, 0), (0, 1)):
                    r2 = lv.room.get((x + dx, z + dz))
                    if r2 is not None and r2 != r and not (self.is_ext_room(lv, r) and self.is_ext_room(lv, r2)):
                        if self.open_hall(lv, r, r2):
                            continue
                        lv.walls.add((x, z))
        for (x0, z0, x1, z1) in lv.fl.stairs:
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1):
                    lv.stair_cells.add((x, z))

    def open_hall(self, lv, r, r2):
        """Un pasillo sin nombre queda abierto hacia los cuartos con los que no comparte puerta."""
        rooms = lv.fl.rooms
        hall = [k for k in (r, r2) if rooms[k][5] == "pasillo" and not rooms[k][4]]
        if not hall:
            return False
        for (x, z, side) in lv.fl.doors:
            dx, dz = DIRS[SHORT[side]]
            a, b = lv.room.get((x, z)), lv.room.get((x + dx, z + dz))
            if {a, b} == {r, r2}:
                return False
        return True

    def inward_room(self, lv, x, z):
        """Cuarto hacia adentro de un muro perimetral."""
        W, D = self.s.W, self.s.D
        cands = []
        if z == 0:
            cands.append((x, 1))
        if z == D - 1:
            cands.append((x, D - 2))
        if x == 0:
            cands.append((1, z))
        if x == W - 1:
            cands.append((W - 2, z))
        for c in cands:
            r = lv.room.get(c)
            if r is not None:
                return r
        return None

    def perimeter(self, x, z):
        return x in (0, self.s.W - 1) or z in (0, self.s.D - 1)

    def corner(self, x, z):
        return x in (0, self.s.W - 1) and z in (0, self.s.D - 1)

    # ------------------------------------------------------------------ estructura de un nivel
    def void(self, lv, x, z):
        """Casillas sin nada en pisos altos (patios abiertos)."""
        if lv.idx <= 0:
            return False
        r = lv.room.get((x, z))
        if r is None and self.perimeter(x, z):
            r = self.inward_room(lv, x, z)
        return self.courtyard(lv, r)

    def build_shell(self, lv):
        g, st = self.g, self.st
        W, D = self.s.W, self.s.D
        for z in range(D):
            for x in range(W):
                if self.void(lv, x, z):
                    continue
                r = lv.room.get((x, z))
                per = self.perimeter(x, z)
                ext_in = self.is_ext_room(lv, self.inward_room(lv, x, z)) if per else False
                in_ext = self.is_ext_room(lv, r)
                # pisos
                if lv.idx == 0:
                    g.set(x, 0, z, st_(st["base"]))
                    g.set(x, 1, z, st_(st["base"] if per and not ext_in else self.floor_for(lv, r if r is not None else self.inward_room(lv, x, z), x, z)))
                elif lv.idx == -1:
                    g.set(x, lv.floor_ys[0], z, st_("gray_concrete"))
                else:
                    g.set(x, lv.floor_ys[0], z, st_(st["wall"] if per and not ext_in else self.floor_for(lv, r if r is not None else self.inward_room(lv, x, z), x, z)))
                # muros
                if (x, z) in lv.walls:
                    if per and ext_in and lv.idx >= 0:
                        self.open_perimeter(lv, x, z)
                    elif per:
                        self.wall_column(lv, x, z, inner=False)
                    else:
                        facade = in_ext or any(self.is_ext_room(lv, lv.room.get((x + dx, z + dz))) for dx, dz in DIRS.values())
                        self.wall_column(lv, x, z, inner=not facade)
        if lv.idx == -1:
            for z in range(D):
                for x in range(W):
                    if self.perimeter(x, z):
                        g.fill(x, lv.b, z, x, lv.top, z, st_(st["wall"]))

    def floor_for(self, lv, r, x, z):
        if r is None:
            return self.st["base"]
        kind = lv.kinds[r]
        name = self.room_name(lv, r).lower()
        if kind == "exterior":
            if any(k in name for k in ("huerto", "establo")):
                return "coarse_dirt" if (x + z) % 3 else "dirt_path"
            if "patio" in name:
                return "gravel" if (x * 7 + z) % 5 == 0 else "smooth_stone"
            return self.st["floors"]["exterior"]
        return self.st["floors"].get(kind, self.st["floors"]["publico"])

    def wall_column(self, lv, x, z, inner):
        g, st = self.g, self.st
        if lv.idx == -1:
            mat = st["wall"]
        elif inner:
            mat = st["inner"]
        else:
            mat = st["corner"] if self.corner(x, z) else st["wall"]
        for y in range(lv.b, lv.top + 1):
            g.set(x, y, z, st_(mat))
        if not inner and lv.idx >= 0 and not self.corner(x, z):
            g.set(x, lv.top, z, st_(self.st["stripe"]))

    def open_perimeter(self, lv, x, z):
        """Perímetro junto a un cuarto exterior: postes si está techado, barda si es patio abierto."""
        g = self.g
        covered = self.is_covered(lv, x, z)
        along = x if z in (0, self.s.D - 1) else z
        if self.corner(x, z) or (covered and along % 5 == 0):
            for y in range(lv.b, lv.top + 1):
                g.set(x, y, z, st_(self.st["corner"] if self.corner(x, z) else self.st["wall"]))
        elif not covered:
            g.set(x, lv.b, z, st_(self.st["fence"]))

    def is_covered(self, lv, x, z):
        r = lv.room.get((x, z))
        if r is None:
            r = self.inward_room(lv, x, z)
        name = self.room_name(lv, r)
        if name in self.s.covered:
            return True
        above = self.levels_by_idx.get(lv.idx + 1)
        if above is not None:
            rx, rz = (x, z)
            r2 = above.room.get((rx, rz))
            if r2 is None and self.perimeter(x, z):
                r2 = self.inward_room(above, x, z)
            if r2 is not None and not self.is_ext_room(above, r2):
                return True
        return False

    def open_sky(self, lv, x, z):
        """True si sobre esta casilla no hay techo (patio, huerto)."""
        r = lv.room.get((x, z))
        if r is None and self.perimeter(x, z):
            r = self.inward_room(lv, x, z)
        return self.is_ext_room(lv, r) and not self.is_covered(lv, x, z)

    # ------------------------------------------------------------------ ventanas
    def windows(self, lv):
        if lv.idx < 0:
            return
        g, s = self.g, self.st
        W, D = self.s.W, self.s.D
        edges = []
        for x in range(W):
            edges.append((x, 0, "north"))
            edges.append((x, D - 1, "south"))
        for z in range(1, D - 1):
            edges.append((0, z, "west"))
            edges.append((W - 1, z, "east"))
        for (x, z, side) in edges:
            if self.corner(x, z):
                continue
            along = x if side in ("north", "south") else z
            n = W if side in ("north", "south") else D
            if along <= 1 or along >= n - 2:
                continue
            r = self.inward_room(lv, x, z)
            if r is None or self.is_ext_room(lv, r) or lv.kinds[r] == "especial" and "armer" in self.room_name(lv, r).lower():
                continue
            # no junto a muros interiores que tocan la fachada
            dx, dz = DIRS[OPP[side]]
            ix, iz = x + dx, z + dz
            if (ix, iz) in lv.walls:
                continue
            ax, az = (1, 0) if side in ("north", "south") else (0, 1)
            if (ix + ax, iz + az) in lv.walls or (ix - ax, iz - az) in lv.walls:
                continue
            if g.name(x, lv.b, z) not in (None, "minecraft:" + s["wall"], "minecraft:" + s["inner"]):
                continue
            if along % 3 == 0:
                continue
            store = lv.idx == 0 and s.get("storefront") and lv.kinds[r] == "publico" and side == "north"
            ys = range(lv.b, lv.top) if store else range(lv.b + 1, min(lv.b + 3, lv.top))
            for y in ys:
                g.set(x, y, z, st_(s["glass"]))

    # ------------------------------------------------------------------ puertas
    def doors(self, lv):
        g = self.g
        cells = []
        for (x, z, side) in lv.fl.doors:
            side = SHORT[side]
            if (x, z) in lv.walls:
                cx, cz = x, z
            else:
                dx, dz = DIRS[side]
                cx, cz = x + dx, z + dz
            if not (0 <= cx < self.s.W and 0 <= cz < self.s.D):
                continue
            dx, dz = DIRS[side]
            if self.void(lv, x, z) or self.void(lv, x + dx, z + dz) or self.void(lv, cx, cz):
                continue
            cells.append((cx, cz, side))
        for (x, z) in getattr(lv.fl, "gaps", []):
            for y in range(lv.b, lv.b + 2):
                g.set(x, y, z, None)
            self.mark_door(lv, x, z, None)
        # agrupar puertas contiguas en la misma línea de muro
        used = set()
        groups = []
        for c in cells:
            if (c[0], c[1]) in used:
                continue
            horiz = c[2] in ("north", "south")
            grp = [c]
            used.add((c[0], c[1]))
            k = 1
            while True:
                nxt = [d for d in cells if (d[0], d[1]) == ((c[0] + k, c[1]) if horiz else (c[0], c[1] + k))]
                if not nxt:
                    break
                grp.append(nxt[0])
                used.add((nxt[0][0], nxt[0][1]))
                k += 1
            groups.append(grp)
        for grp in groups:
            x0, z0, side = grp[0]
            per = self.perimeter(x0, z0)
            if per:
                # hacia adentro
                if z0 == 0:
                    inward = "south"
                elif z0 == self.s.D - 1:
                    inward = "north"
                elif x0 == 0:
                    inward = "east"
                else:
                    inward = "west"
            else:
                inward = side
            ext_side = self.is_ext_room(lv, self.inward_room(lv, x0, z0)) if per else False
            if per and lv.idx != 0 and not ext_side:
                continue  # puerta a la calle repetida en un piso alto: se queda el muro
            if len(grp) == 3 or len(grp) > 4:
                self.garage(lv, grp, inward)
                continue
            if per and ext_side:
                for (x, z, _) in grp:
                    for y in range(lv.b, lv.b + 2):
                        g.set(x, y, z, None)
                    self.mark_door(lv, x, z, inward)
                continue
            pairs = [grp[i:i + 2] for i in range(0, len(grp), 2)]
            for pr in pairs:
                self.door_pair(lv, pr, inward, per and lv.idx == 0)

    def door_pair(self, lv, pr, facing, recess):
        g = self.g
        door = self.st["door"]
        if recess:
            dx, dz = DIRS[facing]
            placed = []
            for (x, z, _) in pr:
                # escalón en el muro, puerta un bloque adentro
                g.set(x, 1, z, st_(self.step_block(), facing=facing, half="bottom"))
                g.set(x, lv.b, z, None)
                g.set(x, lv.b + 1, z, None)
                placed.append((x + dx, z + dz))
            cells = placed
        else:
            cells = [(x, z) for (x, z, _) in pr]
        # bisagras: cada hoja abre hacia su orilla
        left_of = CCW[facing]
        if len(cells) == 2:
            a, b = cells
            ldx, ldz = DIRS[left_of]
            # la hoja que está más hacia la "izquierda" (vista mirando hacia facing) lleva bisagra izquierda
            if (b[0] - a[0]) * ldx + (b[1] - a[1]) * ldz > 0:
                a, b = b, a
            hinges = [(a, "left"), (b, "right")]
        else:
            hinges = [(cells[0], "left")]
        for ((x, z), hinge) in hinges:
            self.mark_door(lv, x, z, facing)
            g.set(x, lv.b, z, st_(door, facing=facing, half="lower", hinge=hinge))
            g.set(x, lv.b + 1, z, st_(door, facing=facing, half="upper", hinge=hinge))
            for y in range(lv.b + 2, lv.top + 1):
                if g.get(x, y, z) is None and (x, z) in lv.walls:
                    g.set(x, y, z, st_(self.st["wall"]))

    def step_block(self):
        return self.st.get("step", "stone_brick_stairs")

    def mark_door(self, lv, x, z, facing):
        """Recuerda dónde hay una puerta o un paso para no ponerle muebles enfrente."""
        if not hasattr(self, "door_marks"):
            self.door_marks = {}
        self.door_marks.setdefault(lv.idx, []).append((x, z, facing))

    def garage(self, lv, grp, facing):
        g = self.g
        for (x, z, _) in grp:
            self.mark_door(lv, x, z, facing)
            for y in range(lv.b, lv.b + 3):
                g.set(x, y, z, None)
            if lv.idx == 0 and self.perimeter(x, z):
                g.set(x, 1, z, st_("smooth_stone_slab", type="top"))

    # ------------------------------------------------------------------ escaleras
    def stairs(self, lv, nxt_floor_ys, nxt):
        """Escaleras de ida y vuelta: cada tramo empieza junto al descanso del anterior, en la otra columna."""
        g = self.g
        top_y = max(nxt_floor_ys)
        for (x0, z0, x1, z1) in lv.fl.stairs:
            count = top_y - lv.b          # escalones; el piso de arriba es el descanso
            lx, lz = x1 - x0 + 1, z1 - z0 + 1
            along_x = lx >= lz
            L, Wd = (lx, lz) if along_x else (lz, lx)
            key = (x0, z0, x1, z1)
            prev = self.flights.get(key)
            if prev is None:
                start, step, col = L - 1 - count, 1, 0
            else:
                start, step, col = prev[0], -prev[1], (1 - prev[2]) if Wd >= 2 else prev[2]
            land = start + count * step
            ok = lv.idx >= 0 and nxt is not None and 0 <= start < L and 0 <= land < L and (prev is None or Wd >= 2)
            if not ok:
                if nxt is not None or self.s.roof is not None:
                    self.ladder(lv, key, nxt_floor_ys)
                continue
            if along_x:
                d = "east" if step > 0 else "west"
            else:
                d = "south" if step > 0 else "north"

            def cell(j):
                return (x0 + j, z0 + col) if along_x else (x0 + col, z0 + j)

            for i in range(count):
                x, z = cell(start + i * step)
                y = lv.b + i
                for yy in range(lv.b, y):
                    g.set(x, yy, z, st_(self.st["inner"]))
                g.set(x, y, z, st_(self.st.get("stair", "stone_brick_stairs"), facing=d, half="bottom"))
                self.reserved.add((x, z))
                for yy in range(y + 1, y + 4):
                    g.set(x, yy, z, None)
            self.reserved.add(cell(land))
            # el descanso y la casilla de al lado quedan libres en el piso de arriba
            lx_, lz_ = cell(land)
            for yy in range(top_y + 1, top_y + 3):
                g.set(lx_, yy, lz_, None)
            self.flights[key] = (land, step, col)
            self.notes.append(f"nivel {lv.idx}: escalera de {count} escalones")

    def ladder(self, lv, rect, nxt_floor_ys):
        g = self.g
        x0, z0, x1, z1 = rect
        top_y = max(nxt_floor_ys)
        best = None
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1):
                for d, (dx, dz) in DIRS.items():
                    if (x, z) in self.reserved:
                        continue
                    if (x - dx, z - dz) in lv.walls and (x - dx, z - dz) not in lv.stair_cells:
                        best = (x, z, d)
                        break
                if best:
                    break
            if best:
                break
        if best is None:
            x, z = x0, z0
            g.set(x - 1, lv.b, z, st_(self.st["inner"]))
            best = (x, z, "east")
        x, z, facing = best
        for y in range(lv.b, top_y + 1):
            g.set(x, y, z, st_("ladder", facing=facing))
        self.ladders.add((x, z))
        self.notes.append(f"{self.s.key}: escalera de mano en nivel {lv.idx} ({x},{z})")

    # ------------------------------------------------------------------ luces de techo
    def ceiling_lights(self, lv, ceil_y):
        """Lámparas de techo de Refurbished colgadas bajo el techo: se apagan solas con el corte de luz."""
        g = self.g
        for i, (x0, z0, x1, z1, name, kind) in enumerate(lv.fl.rooms):
            if kind == "exterior" or lv.idx < -1:
                continue
            w, d = x1 - x0 + 1, z1 - z0 + 1
            xs = [x0 + w // 2] if w < 9 else list(range(x0 + 2, x1, 5))
            zs = [z0 + d // 2] if d < 9 else list(range(z0 + 2, z1, 5))
            for x in xs:
                for z in zs:
                    if (x, z) in lv.walls or (x, z) in lv.stair_cells or (x, z) in self.ladders:
                        continue
                    if g.get(x, ceil_y, z) is None:
                        continue
                    if self.st.get("luz_techo", "refurbished") == "refurbished":
                        if g.get(x, ceil_y - 1, z) is None:
                            g.set(x, ceil_y - 1, z, rf("light_ceiling_light", face="ceiling", facing="north", powered="false"))
                    else:
                        g.set(x, ceil_y, z, st_(self.st["light"]))

    # ------------------------------------------------------------------ muebles
    def furniture(self, lv):
        F = Furnisher(self, lv)
        F.place_all()

    # ------------------------------------------------------------------ azotea
    def roof(self):
        g, s = self.g, self.st
        top = self.levels_by_idx[len(self.s.stories) - 1]
        y = self.roof_y
        W, D = self.s.W, self.s.D
        roofed = set()
        for z in range(D):
            for x in range(W):
                if not self.void(top, x, z) and not self.open_sky(top, x, z):
                    roofed.add((x, z))
        for (x, z) in roofed:
            g.set(x, y, z, st_(s["roof"]))
        if s.get("techo", "plano") != "plano" and roofed:
            sloped_roof(g, roofed, y + 1, s)
            return
        for (x, z) in roofed:
            edge = self.perimeter(x, z) or any((x + dx, z + dz) not in roofed for dx, dz in DIRS.values())
            if edge:
                g.set(x, y + 1, z, st_(s["corner"] if self.corner(x, z) else s["stripe"]))
                if self.corner(x, z):
                    g.set(x, y + 2, z, st_(s["light"]))
        if self.s.roof is None and self.st.get("azotea_viva", True):
            self.roof_details(roofed, y)
        if self.s.roof is not None:
            fl = self.s.plan.floors[self.s.roof]
            rl = Level(len(self.s.stories), fl, [y], y + 1, y + 2)
            self.analyse_roof(rl)
            Furnisher(self, rl, roof=True).place_all()
        # escotilla de la escalera de mano a la azotea
        for (x, z) in self.ladders:
            if (x, z) in roofed and g.name(x, y - 1, z) == "minecraft:ladder":
                g.set(x, y, z, g.get(x, y - 1, z))

    def roof_details(self, roofed, y):
        """Azotea mexicana: tinacos, antenas, tendederos, tanque de gas, macetas, cuarto en obra negra y varillas.
        Todo dentro del pretil, sin tapar la escotilla de la escalera. Sorteo fijo por edificio."""
        import zlib
        import random
        g = self.g
        r = random.Random(zlib.crc32(self.s.key.encode()))
        inner = {(x, z) for (x, z) in roofed
                 if all((x + dx, z + dz) in roofed for dx in (-1, 0, 1) for dz in (-1, 0, 1))}
        inner -= {(x, z) for (x, z) in self.ladders}
        inner -= {(x + dx, z + dz) for (x, z) in self.ladders for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
        used = set()
        top = y + 1

        def fits(cells, h=2):
            return all(c in inner and c not in used for c in cells) and \
                all(g.get(x, top + k, z) is None for (x, z) in cells for k in range(h))

        def spot(w, d, h=2, tries=40):
            cells = sorted(inner)
            if not cells:
                return None
            for _ in range(tries):
                x, z = r.choice(cells)
                fp = [(x + i, z + j) for i in range(w) for j in range(d)]
                if fits(fp, h):
                    # un bloque de aire alrededor para poder pasar
                    used.update((a + dx, b + dz) for (a, b) in fp for dx in (-1, 0, 1) for dz in (-1, 0, 1))
                    return x, z
            return None

        # cuarto de azotea en obra negra (solo azoteas grandes): muros de block, sin techo, varillas en las esquinas
        if len(inner) >= 60 and r.random() < 0.3:
            p = spot(4, 4, 3)
            if p:
                x0, z0 = p
                door = (x0 + 1 + r.randrange(2), z0)
                for i in range(4):
                    for j in range(4):
                        if i in (0, 3) or j in (0, 3):
                            for k in range(2):
                                if (x0 + i, z0 + j) != door:
                                    g.set(x0 + i, top + k, z0 + j, st("gray_concrete" if (i + j + k) % 3 else "stone_bricks"))
                for (i, j) in ((0, 0), (3, 0), (0, 3), (3, 3)):
                    g.set(x0 + i, top + 2, z0 + j, st("iron_bars"))
                    g.set(x0 + i, top + 3, z0 + j, st("iron_bars"))
        # tinacos (1 o 2): negros o blancos, 2x2 de 2 de alto con tapa
        for _ in range(1 if len(inner) < 40 else 2):
            if r.random() < 0.85:
                p = spot(2, 2, 3)
                if p:
                    col = "black" if r.random() < 0.6 else "white"
                    for i in range(2):
                        for j in range(2):
                            g.set(p[0] + i, top, p[1] + j, st(f"{col}_concrete"))
                            g.set(p[0] + i, top + 1, p[1] + j, st(f"{col}_concrete"))
                            g.set(p[0] + i, top + 2, p[1] + j, st("smooth_stone_slab", type="bottom"))
        # tendedero: dos postes y cadena, con ropa colgando
        if r.random() < 0.45:
            p = spot(5, 1, 3)
            if p:
                x0, z0 = p
                for x in (x0, x0 + 4):
                    g.set(x, top, z0, st("oak_fence"))
                    g.set(x, top + 1, z0, st("oak_fence"))
                for x in range(x0 + 1, x0 + 4):
                    g.set(x, top + 1, z0, st("chain", axis="x"))
                ropa = ["red_wool", "blue_wool", "white_wool", "yellow_wool", "light_blue_wool", "pink_wool"]
                for x in range(x0 + 1, x0 + 4):
                    if r.random() < 0.7:
                        g.set(x, top, z0, st(r.choice(ropa)))
        # antena de TV
        if r.random() < 0.6:
            p = spot(1, 1, 4)
            if p:
                g.set(p[0], top, p[1], st("iron_bars"))
                g.set(p[0], top + 1, p[1], st("iron_bars"))
                g.set(p[0], top + 2, p[1], st("lightning_rod", facing="up"))
        # tanque de gas estacionario (acostado)
        if r.random() < 0.45:
            p = spot(2, 1, 1)
            if p:
                g.set(p[0], top, p[1], st("white_concrete"))
                g.set(p[0] + 1, top, p[1], st("white_concrete"))
        # macetas junto al pretil
        if r.random() < 0.35:
            for _ in range(3):
                p = spot(1, 1, 1, tries=10)
                if p:
                    g.set(p[0], top, p[1], st(r.choice(["potted_red_tulip", "potted_cactus", "potted_fern", "potted_poppy"])))
        # varillas saliendo de las esquinas del pretil (casa "por terminar")
        if r.random() < 0.35:
            xs = [x for (x, _) in roofed]
            zs = [z for (_, z) in roofed]
            for (x, z) in ((min(xs), min(zs)), (max(xs), min(zs)), (min(xs), max(zs)), (max(xs), max(zs))):
                if (x, z) in roofed and g.get(x, y + 3, z) is None:
                    g.set(x, y + 3, z, st("iron_bars"))
                    g.set(x, y + 4, z, st("iron_bars"))

    def analyse_roof(self, rl):
        for i, (x0, z0, x1, z1, name, kind) in enumerate(rl.fl.rooms):
            rl.kinds[i] = kind
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1):
                    rl.room[(x, z)] = i
        rl.walls = {(x, z) for x in range(self.s.W) for z in range(self.s.D) if self.perimeter(x, z)}

    # ------------------------------------------------------------------ todo
    def build(self):
        s = self.s
        self.ladders = set()
        self.reserved = set()
        self.flights = {}
        idxs = []
        if s.cellar is not None:
            idxs.append((-1, s.cellar))
        for i, fi in enumerate(s.stories):
            idxs.append((i, fi))
        for (idx, fi) in idxs:
            fys, b, top = _level_geometry(idx)
            lv = Level(idx, s.plan.floors[fi], fys, b, top)
            self.analyse(lv)
            self.levels.append(lv)
        self.levels_by_idx = {lv.idx: lv for lv in self.levels}
        for lv in self.levels:
            self.build_shell(lv)
        for lv in self.levels:
            self.windows(lv)
            self.doors(lv)
        for k, lv in enumerate(self.levels):
            nxt = self.levels_by_idx.get(lv.idx + 1)
            nfys = nxt.floor_ys if nxt is not None else [self.roof_y]
            if lv.fl.stairs:
                self.stairs(lv, nfys, nxt)
        for lv in self.levels:
            self.furniture(lv)
        for lv in self.levels:
            nxt = self.levels_by_idx.get(lv.idx + 1)
            ceil = max(nxt.floor_ys) if nxt is not None else self.roof_y
            if nxt is not None and nxt.idx == 0:
                ceil = 0
            self.ceiling_lights(lv, ceil if lv.idx >= 0 else 0)
        self.roof()
        if s.post:
            s.post(self)
        Connector(self.g).run()
        return self.g


def sloped_roof(g, cells, y0, s):
    """Techo inclinado sobre las casillas techadas (se usa su rectángulo envolvente).

    s["techo"]: "dos_aguas" (cumbrera a lo largo del lado largo), "una_caida" (baja hacia el frente, z=0),
    "cuatro_aguas". s["techo_escalera"], s["techo_losa"], s["techo_lleno"]: bloques del techo.
    s["techo_pendiente"]: "normal" (escaleras, sube 1 por casilla) o "baja" (losas, sube 1/2 por casilla).
    Los muros de los extremos (hastiales) se rellenan con s["wall"]. Deja 1 de alero si cabe en la rejilla.
    """
    kind = s["techo"]
    stairs = s.get("techo_escalera", "imcraftprof:lamina_roja_escalera")
    slab = s.get("techo_losa", "imcraftprof:lamina_roja_losa")
    full = s.get("techo_lleno", "imcraftprof:lamina_roja")
    low = s.get("techo_pendiente", "normal") == "baja" or kind == "una_caida"
    wall = s["wall"]
    xs = [c[0] for c in cells]
    zs = [c[1] for c in cells]
    x0, x1, z0, z1 = min(xs) - 1, max(xs) + 1, min(zs) - 1, max(zs) + 1     # alero
    ridge_x = (x1 - x0) >= (z1 - z0)                                        # cumbrera a lo largo de x

    def put_slope(x, z, level2, facing):
        """level2 = altura en medios bloques."""
        y = y0 + level2 // 2
        if low:
            g.set(x, y, z, st(slab, type="top" if level2 % 2 else "bottom", waterlogged="false"))
        else:
            g.set(x, y0 + level2 // 2, z, st(stairs, facing=facing, half="bottom", shape="straight", waterlogged="false"))
        return y

    def fill_gable(x, z, ytop):
        for yy in range(y0, ytop):
            if g.get(x, yy, z) is None:
                g.set(x, yy, z, st(wall))

    for z in range(z0, z1 + 1):
        for x in range(x0, x1 + 1):
            if kind == "una_caida":
                k = z - z0                                  # sube hacia atrás
                yy = put_slope(x, z, k, "south")
                if (x in (x0 + 1, x1 - 1)) and z0 < z < z1:
                    fill_gable(x, z, yy)
                continue
            if kind == "dos_aguas":
                if ridge_x:
                    d1, d2 = z - z0, z1 - z
                    f1, f2 = "south", "north"
                else:
                    d1, d2 = x - x0, x1 - x
                    f1, f2 = "east", "west"
                d = min(d1, d2)
                facing = f1 if d1 < d2 else f2
            else:  # cuatro aguas
                ds = {"south": z - z0, "north": z1 - z, "east": x - x0, "west": x1 - x}
                facing = min(ds, key=ds.get)
                d = ds[facing]
                d1 = d2 = None
            lv = d * (1 if low else 2)
            if kind == "dos_aguas" and d1 == d2:
                # cumbrera: losa arriba (ancho impar)
                yy = y0 + lv // 2
                g.set(x, yy, z, st(slab, type="bottom" if not low or lv % 2 == 0 else "top", waterlogged="false")
                      if low else st(full))
            else:
                yy = put_slope(x, z, lv, facing)
            if kind == "dos_aguas":
                end = (x in (x0 + 1, x1 - 1)) if ridge_x else (z in (z0 + 1, z1 - 1))
                inside = (z0 < z < z1) if ridge_x else (x0 < x < x1)
                if end and inside:
                    fill_gable(x, z, yy)


def st_(name, **props):
    return st(name, **props)


# ---------------------------------------------------------------------------------------------- muebles

class Furnisher:
    """Coloca los muebles del plano con bloques de Refurbished orientados."""

    def __init__(self, builder, lv, roof=False):
        self.B, self.lv, self.g, self.st = builder, lv, builder.g, builder.st
        self.roof = roof
        self.codes = {}
        for item in lv.fl.furn:
            x, z, code = item[0], item[1], item[2]
            front = item[3] if len(item) > 3 else None
            self.codes[(x, z)] = (code, front)
        if not roof:
            Sanitizer(self).run()

    def loot(self, code, x=None, z=None):
        """Botín según el código del mueble; "E@dormir" permite cambiarlo según el tipo de cuarto."""
        t = None
        if x is not None:
            r = self.lv.room.get((x, z))
            kind = self.lv.kinds.get(r) if r is not None else None
            t = self.B.s.loot.get(f"{code}@{kind}")
        t = t or self.B.s.loot.get(code)
        return cond_id(t) if t else None

    def table(self, code, x, z):
        r = self.lv.room.get((x, z))
        kind = self.lv.kinds.get(r) if r is not None else None
        return self.B.s.loot.get(f"{code}@{kind}") or self.B.s.loot.get(code)

    def brand(self):
        """Marca de muebles del edificio: Refurbished, Paladin's o CFM/Nosiphus (fija por edificio)."""
        b = self.st.get("marca")
        if b:
            return b
        return ("rf", "pfm", "cfm")[sum(map(ord, self.B.s.key)) % 3]

    def poner(self, x, y, z, block, front, code=None, table=None):
        """Marcador para FurniturePlacer (Java): barril cuyo facing es el valor de facing del mueble real."""
        ns = block.split(":")[0]
        fval = OPP[front] if ns in BACK_FACING else front
        t = table or (self.table(code, x, z) if code else None)
        self.put(x, y, z, st("barrel", facing=fval, open="false"), cond_id(f"poner/{block.replace(':', '/')}/{t or '-'}"))

    def military(self, x, z):
        name = self.B.room_name(self.lv, self.lv.room.get((x, z))).lower()
        return self.B.s.key in ("reten", "carcel") or self.B.s.key.startswith(("base_", "puesto")) or "armer" in name or "militar" in name

    def store(self, x, z):
        r = self.lv.room.get((x, z))
        return self.B.s.key in ("supermercado", "ferreteria", "bodega", "tiendita", "farmacia", "papeleria", "gasolinera") \
            or self.lv.kinds.get(r) == "bodega"

    def tall(self, x, y, z, name, loot=None, **props):
        """Mueble propio de 2 de alto (taquillas, anaquel)."""
        if y + 1 > self.lv.top:
            return False
        self.put(x, y, z, st(name, half="lower", **props), loot)
        self.put(x, y + 1, z, st(name, half="upper", **props))
        return True

    def workshop(self, x, z):
        name = self.B.room_name(self.lv, self.lv.room.get((x, z))).lower()
        return self.B.s.key == "taller" or bool(re.search(r"taller|cochera|garaje|mec[aá]n|herramient|mantenim|refacc", name))

    def solid(self, x, z):
        if not (0 <= x < self.B.s.W and 0 <= z < self.B.s.D):
            return True
        if (x, z) in self.lv.walls:
            return True
        return False

    def back_dir(self, x, z, code):
        """Dirección hacia la espalda del mueble (pared). Refurbished: facing = espalda."""
        # fila: preferir paredes perpendiculares a la fila
        row_x = self.codes.get((x - 1, z), (None,))[0] == code or self.codes.get((x + 1, z), (None,))[0] == code
        row_z = self.codes.get((x, z - 1), (None,))[0] == code or self.codes.get((x, z + 1), (None,))[0] == code
        order = ["north", "south", "west", "east"]
        if row_z and not row_x:
            order = ["west", "east", "north", "south"]
        for d in order:
            dx, dz = DIRS[d]
            if self.solid(x + dx, z + dz):
                return d
        return order[0]

    def front_toward(self, x, z, targets):
        for d, (dx, dz) in DIRS.items():
            c = self.codes.get((x + dx, z + dz), (None,))[0]
            if c in targets:
                return d
        return None

    def place_all(self):
        lv, g = self.lv, self.g
        y = lv.b
        beds = [(x, z) for (x, z), (c, _) in self.codes.items() if c == "b" and (self.roof or not self.B.void(lv, x, z))]
        done_beds = set()
        for (x, z) in sorted(beds):
            if (x, z) in done_beds:
                continue
            mate = None
            for d in ("east", "south"):
                dx, dz = DIRS[d]
                if (x + dx, z + dz) in beds and (x + dx, z + dz) not in done_beds:
                    mate = (x + dx, z + dz)
                    break
            if mate is None:
                continue
            done_beds.update({(x, z), mate})
            self.bed((x, z), mate, y)
        for (x, z), (code, front) in sorted(self.codes.items()):
            if code == "b":
                continue
            if (x, z) in lv.stair_cells or (x, z) in self.B.ladders or (x, z) in getattr(lv.fl, "gaps", []):
                continue
            if not self.roof and self.B.void(lv, x, z):
                continue
            wall = (x, z) in lv.walls
            if wall and code not in ("i", "N", "y"):
                continue
            if g.get(x, y, z) is not None and code not in ("i", "N", "H", "y") and not self.roof:
                continue
            fn = getattr(self, "f_" + {"A": "AA", "B": "BB", "C": "CC", "D": "DD", "E": "EE", "G": "GG", "H": "HH",
                                        "K": "KK", "L": "LL", "M": "MM", "N": "NN", "P": "PP", "Q": "QQ", "R": "RR",
                                        "S": "SS", "T": "TT", "V": "VV", "X": "XX"}.get(code, code), None)
            if fn is None:
                continue
            fd = SHORT.get(front) if front else None
            fn(x, y, z, fd)

    # facing de Refurbished = espalda = opuesto al frente
    def facing(self, x, z, code, front):
        if front:
            return OPP[front]
        return self.back_dir(x, z, code)

    def put(self, x, y, z, state, loot=None):
        self.g.set(x, y, z, state, loot)

    def bed(self, a, b, y):
        # cabecera hacia la pared
        (ax, az), (bx, bz) = a, b
        da = sum(self.solid(ax + dx, az + dz) for dx, dz in DIRS.values())
        db = sum(self.solid(bx + dx, bz + dz) for dx, dz in DIRS.values())
        head, foot = (a, b) if da >= db else (b, a)
        d = [k for k, v in DIRS.items() if v == (head[0] - foot[0], head[1] - foot[1])][0]
        color = self.st["bed"]
        self.put(head[0], y, head[1], st(f"{color}_bed", facing=d, part="head"))
        self.put(foot[0], y, foot[1], st(f"{color}_bed", facing=d, part="foot"))

    # ------------------------------------------------------------- códigos
    def f_LL(self, x, y, z, front):  # librero: estanterías donde sí se guardan libros (2 de alto)
        fr = front or OPP[self.back_dir(x, z, "L")]
        t = self.loot("L", x, z) or cond_id("casa/libros")
        self.put(x, y, z, st("imcraftprof:estanteria_libros", facing=fr, carga="lleno"), t)
        if y + 1 <= self.lv.top:
            self.put(x, y + 1, z, st("imcraftprof:estanteria_libros", facing=fr, carga="lleno"), cond_id("casa/libros"))

    def f_EE(self, x, y, z, front):  # estante con botín (en talleres: gabinete rodante y caja de herramientas)
        f = self.facing(x, z, "E", front)
        if self.workshop(x, z):
            self.put(x, y, z, st("imcraftprof:gabinete_herramientas", facing=OPP[f]), self.loot("E", x, z))
            if (x + z) % 2 == 0 and y + 1 < self.lv.top:
                self.put(x, y + 1, z, st("imcraftprof:caja_herramientas", facing=OPP[f]), self.loot("E", x, z))
            return
        if self.store(x, z) and self.tall(x, y, z, "imcraftprof:anaquel_metalico", self.loot("E", x, z),
                                          facing=OPP[f], carga="lleno"):
            return
        w = self.st["wood"]
        self.put(x, y, z, rf(f"{w}_storage_cabinet", facing=f, hinge="left", open="false"), self.loot("E", x, z))
        self.put(x, y + 1, z, rf(f"{w}_storage_cabinet", facing=f, hinge="right", open="false"), self.loot("E", x, z))

    def f_c(self, x, y, z, front):  # cintas VHS
        f = self.facing(x, z, "c", front)
        self.put(x, y, z, rf("dark_oak_storage_cabinet", facing=f, hinge="left", open="false"), self.loot("c", x, z))
        self.put(x, y + 1, z, rf("dark_oak_storage_cabinet", facing=f, hinge="right", open="false"), self.loot("c", x, z))

    def f_MM(self, x, y, z, front):  # mostrador
        f = self.facing(x, z, "M", front)
        self.put(x, y, z, rf(f"{self.st['kcolor']}_kitchen_drawer", facing=f, open="false"), self.loot("M", x, z))

    def f_KK(self, x, y, z, front):  # caja registradora
        f = self.facing(x, z, "M", front)
        self.put(x, y, z, rf(f"{self.st['kcolor']}_kitchen_cabinetry", facing=f, shape="default"))
        self.put(x, y + 1, z, rf("computer", facing=f, powered="false"))

    def f_SS(self, x, y, z, front):  # sillón
        f = self.facing(x, z, "S", front)
        b, c = self.brand(), self.st["sofa"]
        if b == "pfm":
            self.put(x, y, z, st(f"pfm:{c}_simple_sofa", facing=OPP[f], shape="straight"))
        elif b == "cfm":
            self.put(x, y, z, st(f"cfm:{c}_sofa", facing=f, type="single"))
        else:
            self.put(x, y, z, rf(f"{c}_sofa", facing=f, shape="default"))

    def f_s(self, x, y, z, front):  # silla: mirando a la mesa/escritorio/mostrador
        fr = front or self.front_toward(x, z, ("m", "D", "M", "K", "T", "p"))
        f = OPP[fr] if fr else self.back_dir(x, z, "s")
        self.put(x, y, z, rf(f"{self.st['wood']}_chair", facing=f, tucked="false"))

    def f_m(self, x, y, z, front):  # mesa
        self.put(x, y, z, rf(f"{self.st['wood']}_table", north="false", east="false", south="false", west="false"))

    def f_DD(self, x, y, z, front):  # escritorio (frente hacia la silla)
        fr = front or self.front_toward(x, z, ("s",))
        f = OPP[fr] if fr else self.back_dir(x, z, "D")
        self.put(x, y, z, rf(f"{self.st['wood']}_desk", facing=f, left="false", right="false"))
        kind = self.lv.kinds.get(self.lv.room.get((x, z)))
        if kind in ("oficina", "clinico", "especial") and (x + z) % 2 == 0:
            self.put(x, y + 1, z, rf("computer", facing=f, powered="false"))
        elif kind in ("oficina", "clinico", "especial"):
            # escritorio sin computadora: algo con botín de oficina (cajonera, caja de papeles encima o gabinete)
            loot = self.loot("D", x, z) or cond_id("casa/oficina")
            pick = (x * 7 + z * 3 + y) % 3
            if pick == 0:
                self.put(x, y, z, rf(f"{self.st['kcolor']}_kitchen_drawer", facing=f, open="false"), loot)
            elif pick == 1:
                self.put(x, y + 1, z, st("imcraftprof:cajas_carton", facing=f, cantidad=1, carga="lleno"), loot)
            else:
                self.put(x, y, z, rf(f"{self.st['wood']}_storage_cabinet", facing=f, hinge="left", open="false"), loot)

    def f_p(self, x, y, z, front):  # pupitre: escritorio + silla mirando al pizarrón
        boards = [(bx, bz) for (bx, bz), (c, _) in self.codes.items() if c == "y"]
        d = "west"
        if boards:
            bx, bz = min(boards, key=lambda b: abs(b[0] - x) + abs(b[1] - z))
            if abs(bx - x) >= abs(bz - z):
                d = "west" if bx < x else "east"
            else:
                d = "north" if bz < z else "south"
        # el alumno mira hacia d; la silla queda detrás del escritorio
        dx, dz = DIRS[d]
        self.put(x, y, z, rf(f"{self.st['wood']}_desk", facing=d, left="false", right="false"))
        cx, cz = x - dx, z - dz
        if self.g.get(cx, y, cz) is None and (cx, cz) not in self.lv.walls and (cx, cz) not in self.codes:
            self.put(cx, y, cz, rf(f"{self.st['wood']}_chair", facing=OPP[d], tucked="false"))

    def f_CC(self, x, y, z, front):  # cofre vanilla: facing = frente
        f = front or OPP[self.back_dir(x, z, "C")]
        self.put(x, y, z, st("chest", facing=f, type="single"), self.loot("C", x, z))

    def f_AA(self, x, y, z, front):  # cofre de armería: caja fuerte (policía) o caja militar con munición (retén, cárcel)
        fr = front or OPP[self.back_dir(x, z, "A")]
        if self.B.s.key in ("reten", "carcel", "armas"):
            self.put(x, y, z, st("imcraftprof:caja_militar", facing=fr, open="false"), self.loot("A", x, z))
            self.put(x, y + 1, z, st("imcraftprof:caja_municion", facing=fr, open="false"), self.loot("A", x, z))
            return
        self.poner(x, y, z, "steelhold:reinforced_safe", fr, "A")

    def f_BB(self, x, y, z, front):  # caja con botín: militar, de cartón o de madera según el lugar
        fr = front or OPP[self.back_dir(x, z, "B")]
        if self.military(x, z):
            self.put(x, y, z, st("imcraftprof:caja_militar", facing=fr, open="false"), self.loot("B", x, z))
            if (x * 3 + z) % 3 == 0:
                self.put(x, y + 1, z, st("imcraftprof:caja_municion", facing=fr, open="false"),
                         self.loot("A", x, z) or self.loot("B", x, z))
            return
        r = self.lv.room.get((x, z))
        name = self.B.room_name(self.lv, r).lower()
        if self.store(x, z) or self.lv.kinds.get(r) in ("bodega", "servicio") or "lavader" in name:
            n = 1 + (x * 7 + z * 3) % 3
            self.put(x, y, z, st("imcraftprof:cajas_carton", facing=fr, cantidad=n, carga="lleno"), self.loot("B", x, z))
            return
        self.put(x, y, z, rf(f"{self.st['wood']}_crate", open="false"), self.loot("B", x, z))

    def f_TT(self, x, y, z, front):  # tele sobre cajonera
        f = self.facing(x, z, "T", front)
        self.put(x, y, z, rf(f"{self.st['wood']}_drawer", facing=f, left="false", right="false", open="false"), self.loot("T", x, z))
        if self.brand() == "cfm":
            self.put(x, y + 1, z, st("nfm:liquid_crystal_display_television", facing=f, mounted="false"))
        else:
            self.put(x, y + 1, z, rf("television", facing=f, powered="false"))

    def f_k(self, x, y, z, front):  # estufa
        f = self.facing(x, z, "k", front)
        b = self.brand()
        if b == "pfm":
            self.put(x, y, z, st(("pfm:white_stove", "pfm:iron_stove", "pfm:gray_stove")[(x + z) % 3], facing=OPP[f], open="false"))
        elif b == "cfm":
            self.put(x, y, z, st("nfm:oven_light", facing=f))
        else:
            self.put(x, y, z, rf("light_stove", facing=f, open="false"))

    def f_f(self, x, y, z, front):  # refri con congelador
        f = self.facing(x, z, "f", front)
        b = self.brand()
        if b == "pfm":
            col = ("white", "iron", "gray")[(x + z) % 3]
            self.poner(x, y, z, f"pfm:{col}_fridge", OPP[f], "f")
            if y + 1 < self.lv.top:
                self.put(x, y + 1, z, st(f"pfm:{col}_freezer", facing=OPP[f]))
            return
        if b == "cfm":
            self.poner(x, y, z, "cfm:fridge_light", OPP[f], "f")
            if y + 1 < self.lv.top:
                self.put(x, y + 1, z, st("cfm:freezer_light", facing=f, open="false"))
            return
        self.put(x, y, z, rf("light_fridge", facing=f, open="false"), self.loot("f", x, z))
        if y + 1 < self.lv.top:
            self.put(x, y + 1, z, rf("light_freezer", facing=f, open="false"), self.loot("f", x, z))

    def f_w(self, x, y, z, front):  # excusado
        f = self.facing(x, z, "w", front)
        b = self.brand()
        if b == "pfm":
            self.put(x, y, z, st("pfm:basic_toilet", facing=OPP[f], toilet="clean"))
        elif b == "cfm":
            self.put(x, y, z, st("nfm:toilet_light", facing=f))
        else:
            self.put(x, y, z, rf(f"{self.st['toilet']}_toilet", facing=f))

    def f_l(self, x, y, z, front):  # lavabo
        f = self.facing(x, z, "l", front)
        b = self.brand()
        if b == "pfm":
            self.put(x, y, z, st("pfm:basic_sink", facing=OPP[f]))
        elif b == "cfm":
            self.put(x, y, z, st("nfm:sink_light", facing=f))
        else:
            self.put(x, y, z, rf(f"{self.st['toilet']}_basin", facing=f))

    def f_RR(self, x, y, z, front):  # vitrina de armas (TaCZ)
        f = self.facing(x, z, "R", front)
        self.poner(x, y, z, "tacz:gun_display_case", OPP[f], "R")

    def outdoor(self, x, z):
        return self.lv.kinds.get(self.lv.room.get((x, z))) == "exterior"

    def f_PP(self, x, y, z, front):
        if self.outdoor(x, z) and not self.roof:
            crops = [st("wheat", age="7"), st("carrots", age="7"), st("potatoes", age="7"), st("beetroots", age="3")]
            self.put(x, max(self.lv.floor_ys), z, st("farmland", moisture="7"))
            self.put(x, y, z, crops[(x // 2 + z) % len(crops)])
            return
        plants = ["potted_fern", "potted_azalea_bush", "potted_bamboo", "potted_oak_sapling"]
        self.put(x, y, z, st(plants[(x * 3 + z) % len(plants)]))

    def f_GG(self, x, y, z, front):
        f = self.facing(x, z, "G", front)
        self.put(x, y, z, rf("light_electricity_generator", facing=f, powered="false"))

    def f_VV(self, x, y, z, front):  # lugar de vehículo: marcas en el piso
        if (x + z) % 2 == 0 and not self.roof:
            for fy in self.lv.floor_ys[-1:]:
                self.put(x, fy, z, st("yellow_concrete"))

    def f_a(self, x, y, z, front):  # ambulancia: lugar marcado
        for fy in self.lv.floor_ys[-1:]:
            self.put(x, fy, z, st("white_concrete" if (x + z) % 2 else "red_concrete"))

    def f_g(self, x, y, z, front):  # bomba de gasolina de Vehicle Restored (2 de alto; la pone FurniturePlacer)
        fr = front or OPP[self.back_dir(x, z, "g")]
        self.poner(x, y, z, "vehicle_restored:gas_pump", fr, table="-")
        self.put(x, y + 1, z, None)
        self.put(x, y + 2, z, None)

    def f_XX(self, x, y, z, front):  # banco de trabajo (en talleres, con caja de herramientas encima)
        f = self.facing(x, z, "X", front)
        self.put(x, y, z, rf("workbench", facing=f, powered="false"))
        if self.workshop(x, z) and self.g.get(x, y + 1, z) is None and (x + z) % 2 == 0:
            self.put(x, y + 1, z, st("imcraftprof:caja_herramientas", facing=OPP[f]), self.loot("E", x, z) or self.loot("B", x, z))

    def f_O(self, x, y, z, front):  # gabinete rodante de herramientas
        fr = front or OPP[self.back_dir(x, z, "O")]
        self.put(x, y, z, st("imcraftprof:gabinete_herramientas", facing=fr), self.loot("O", x, z) or self.loot("E", x, z))

    def f_o(self, x, y, z, front):  # caja de herramientas (sobre el piso o sobre lo que esté abajo)
        fr = front or OPP[self.back_dir(x, z, "o")]
        self.put(x, y, z, st("imcraftprof:caja_herramientas", facing=fr), self.loot("o", x, z) or self.loot("B", x, z))

    def f_QQ(self, x, y, z, front):  # banca: escalón de madera; la gente mira hacia el púlpito
        altar = [(ax, az) for (ax, az), (c, _) in self.codes.items() if c == "j"]
        if front:
            fr = front
        elif altar:
            ax, az = altar[0]
            fr = ("south" if az > z else "north") if abs(az - z) >= abs(ax - x) else ("east" if ax > x else "west")
        else:
            fr = OPP[self.back_dir(x, z, "Q")]
        self.put(x, y, z, st(f"{self.st['wood']}_stairs", facing=OPP[fr], half="bottom"))

    def f_i(self, x, y, z, front):  # barrotes de piso a techo (cerca si es al aire libre)
        if self.outdoor(x, z):
            self.put(x, y, z, st(self.st["fence"].replace("iron_bars", "oak_fence"), north="false", east="false", south="false", west="false"))
            return
        for yy in range(y, self.lv.top + 1):
            self.put(x, yy, z, st("iron_bars", north="false", east="false", south="false", west="false"))

    def f_x(self, x, y, z, front):  # costales
        self.put(x, y, z, st("smooth_sandstone"))
        self.put(x, y + 1, z, st("smooth_sandstone_slab", type="bottom"))

    def f_NN(self, x, y, z, front):  # letrero de neón en la fachada
        self.put(x, self.lv.top, z, st("pearlescent_froglight", axis="y"))

    def f_HH(self, x, y, z, front):  # helipuerto (pintado en la azotea)
        self.put(x, self.lv.floor_ys[0], z, st("yellow_concrete"))

    def f_t(self, x, y, z, front):  # tienda de campaña
        self.put(x, y, z, st("green_wool"))
        self.put(x, y + 1, z, st("green_carpet"))

    def f_d(self, x, y, z, front):  # taquilla (militar en armerías, retén y cárcel; de personal en los demás)
        fr = OPP[self.facing(x, z, "d", front)]
        name = "imcraftprof:taquilla_militar" if self.military(x, z) else "imcraftprof:taquilla_personal"
        self.tall(x, y, z, name, self.loot("d", x, z), facing=fr, open="false")

    def f_j(self, x, y, z, front):  # altar / escenario
        self.put(x, y, z, st("smooth_quartz"))
        if (x + z) % 3 == 0:
            self.put(x, y + 1, z, st("white_candle", candles="3", lit="false"))

    def f_z(self, x, y, z, front):  # campana
        self.put(x, y, z, st("bell", attachment="floor", facing="north"))

    def f_h(self, x, y, z, front):
        self.put(x, y, z, st("hay_block", axis="y"))
        if (x + z) % 2 == 0:
            self.put(x, y + 1, z, st("hay_block", axis="y"))

    def f_y(self, x, y, z, front):  # pizarrón
        self.put(x, y + 1, z, st("green_terracotta"))
        self.put(x, y + 2, z, st("green_terracotta"))

    def f_u(self, x, y, z, front):  # maquinita
        f = self.facing(x, z, "u", front)
        self.put(x, y, z, rf("black_kitchen_cabinetry", facing=f, shape="default"))
        self.put(x, y + 1, z, rf("computer", facing=f, powered="false"))

    def f_e(self, x, y, z, front):  # equipo / extintores
        f = self.facing(x, z, "e", front)
        self.put(x, y, z, rf("red_kitchen_storage_cabinet", facing=f, hinge="left", open="false"), self.loot("e", x, z))


# ---------------------------------------------------------------------------------------------- acomodo

FRONT_RULE = set("ELMKCATkfwlRXedcGOoSDTu")      # muebles que necesitan su frente libre
OBSTACLE = FRONT_RULE | set("Bbxhjt")
FLOOR_MARKS = set("VaHNiy")                      # marcas en el piso o en el muro: no estorban
LETTER = {"north": "n", "south": "s", "west": "w", "east": "e"}


class Sanitizer:
    """Reglas de acomodo sobre los códigos de mueble de un piso, antes de colocarlos:
    - nada frente a puertas (2 casillas de cada lado) ni en las esquinas junto a ellas;
    - mostradores: si detrás hay 1-2 casillas libres hasta la pared, se pegan a la pared; con 3 o más, fila doble
      espalda con espalda;
    - cada mueble deja libre la casilla de su frente (pasillo);
    - comedores silla-mesa-silla: sillas a los lados de la mesa solo si detrás de la silla queda espacio.
    """

    def __init__(self, F):
        self.F, self.lv, self.B = F, F.lv, F.B
        self.codes = F.codes

    def free(self, c):
        return (0 <= c[0] < self.B.s.W and 0 <= c[1] < self.B.s.D and c not in self.lv.walls
                and c not in self.lv.stair_cells and c not in self.B.ladders)

    def same_room(self, a, b):
        return self.lv.room.get(a) is not None and self.lv.room.get(a) == self.lv.room.get(b)

    def front(self, c):
        code, fr = self.codes[c]
        if fr:
            return SHORT[fr]
        return OPP[self.F.back_dir(c[0], c[1], code)]

    def run(self):
        self.doors()
        self.counters()
        self.fronts()
        self.dining()

    # ------------------------------------------------------------- puertas
    def doors(self):
        marks = getattr(self.B, "door_marks", {}).get(self.lv.idx, [])
        bad = set()
        for (x, z, facing) in marks:
            axes = [facing] if facing else ["north", "east"]
            for d in axes:
                dx, dz = DIRS[d]
                px, pz = dz, dx
                for k in (1, 2):
                    bad.add((x + dx * k, z + dz * k))
                    bad.add((x - dx * k, z - dz * k))
                for sg in (1, -1):
                    bad.add((x + dx * sg + px, z + dz * sg + pz))
                    bad.add((x + dx * sg - px, z + dz * sg - pz))
            bad.add((x, z))
        # baños chicos: taza y lavabo solo tienen que dejar libre el paso de la puerta
        passage = set()
        for (x, z, facing) in marks:
            passage.add((x, z))
            for d in ([facing] if facing else ["north", "east"]):
                dx, dz = DIRS[d]
                passage.update({(x + dx, z + dz), (x - dx, z - dz)})
        self.door_bad = bad
        for c in list(self.codes):
            code = self.codes[c][0]
            if code in "wl" and c not in passage:
                continue
            if c in bad and code not in FLOOR_MARKS:
                del self.codes[c]

    # ------------------------------------------------------------- mostradores
    def counters(self):
        cells = [c for c, (code, _) in self.codes.items() if code in ("M", "K")]
        if not cells:
            return
        fronts = {c: self.front(c) for c in cells}
        seen = set()
        for c in sorted(cells):
            if c in seen:
                continue
            f = fronts[c]
            ax = (1, 0) if f in ("north", "south") else (0, 1)
            run = [c]
            seen.add(c)
            for sg in (1, -1):
                k = 1
                while True:
                    n = (c[0] + ax[0] * k * sg, c[1] + ax[1] * k * sg)
                    if n in fronts and fronts[n] == f and n not in seen:
                        run.append(n)
                        seen.add(n)
                        k += 1
                    else:
                        break
            back = OPP[f]
            bx, bz = DIRS[back]
            depths = []
            for (x, z) in run:
                k, wall = 0, False
                while True:
                    n = (x + bx * (k + 1), z + bz * (k + 1))
                    if not self.free(n) or not self.same_room(n, (x, z)):
                        wall = not self.free(n)
                        break
                    if n in self.codes:
                        break
                    k += 1
                depths.append((k, wall))
            if not all(w for _, w in depths):
                continue
            dmin = min(k for k, _ in depths)
            if dmin == 0:
                continue
            if dmin <= 2:
                moved = {}
                for (x, z) in run:
                    moved[(x + bx * dmin, z + bz * dmin)] = (self.codes.pop((x, z))[0], LETTER[f])
                self.codes.update(moved)
            else:
                for (x, z) in run:
                    n = (x + bx, z + bz)
                    if n not in self.codes and n not in self.door_bad:
                        self.codes[n] = ("M", LETTER[back])

    # ------------------------------------------------------------- frente libre
    def fronts(self):
        changed = True
        while changed:
            changed = False
            for c in sorted(self.codes):
                if c not in self.codes or self.codes[c][0] not in FRONT_RULE:
                    continue
                f = self.front(c)
                n = (c[0] + DIRS[f][0], c[1] + DIRS[f][1])
                if not self.free(n) or n not in self.codes:
                    continue
                oc = self.codes[n][0]
                if oc not in OBSTACLE or (self.codes[c][0] in "DS" and oc in "sm"):
                    continue
                if self.codes[c][0] in "MK" and oc in "MK":
                    continue          # fila doble de mostradores
                mine_wall = not self.free((c[0] - DIRS[f][0], c[1] - DIRS[f][1]))
                other_back = OPP[self.front(n)] if oc in FRONT_RULE else None
                other_wall = other_back is not None and not self.free((n[0] + DIRS[other_back][0], n[1] + DIRS[other_back][1]))
                victim = n if (mine_wall and not other_wall) else c
                del self.codes[victim]
                changed = True

    # ------------------------------------------------------------- comedores
    def dining(self):
        """Silla-mesa-silla: cada fila de mesas lleva sillas en sus dos lados largos y detrás de cada silla queda
        espacio (pared sí, otro mueble o mesa no). Si una fila no cabe así, se quita."""
        tables = {c for c, (code, _) in self.codes.items() if code == "m"}
        if not tables:
            return
        for c in list(self.codes):
            if self.codes[c][0] == "s" and any((c[0] + dx, c[1] + dz) in tables for dx, dz in DIRS.values()):
                del self.codes[c]
        for t in tables:
            del self.codes[t]
        runs, seen = [], set()
        for t in sorted(tables):
            if t in seen:
                continue
            run, st_ = [t], [t]
            seen.add(t)
            while st_:
                p = st_.pop()
                for dx, dz in DIRS.values():
                    n = (p[0] + dx, p[1] + dz)
                    if n in tables and n not in seen:
                        seen.add(n)
                        run.append(n)
                        st_.append(n)
            runs.append(sorted(run))
        runs.sort(key=lambda r: (r[0][1], r[0][0]))
        kept = set()

        def ok_chair(c, d, run):
            dx, dz = DIRS[d]
            behind = (c[0] + dx, c[1] + dz)
            if c in self.codes or c in kept or not self.free(c) or c in self.door_bad or not self.same_room(c, run[0]):
                return False
            if behind in self.codes or behind in kept:
                return False
            return True

        for run in runs:
            xs = {p[0] for p in run}
            zs = {p[1] for p in run}
            if len(xs) > 1 and len(zs) == 1:
                axes = [("north", "south")]
            elif len(zs) > 1 and len(xs) == 1:
                axes = [("west", "east")]
            else:
                axes = [("north", "south"), ("west", "east")]
            done = False
            for sa, sb in axes:
                ca = [((p[0] + DIRS[sa][0], p[1] + DIRS[sa][1]), sa) for p in run]
                cb = [((p[0] + DIRS[sb][0], p[1] + DIRS[sb][1]), sb) for p in run]
                va = [c for c, d in ca if ok_chair(c, d, run)]
                vb = [c for c, d in cb if ok_chair(c, d, run) and c not in va]
                need = max(1, len(run) // 2)
                if len(va) >= need and len(vb) >= need:
                    for c in run:
                        self.codes[c] = ("m", None)
                        kept.add(c)
                    for c in va + vb:
                        self.codes[c] = ("s", None)
                        kept.add(c)
                    done = True
                    break
            if not done:
                continue      # no cabe silla-mesa-silla: esa fila de mesas no se pone


# ---------------------------------------------------------------------------------------------- conexiones

class Connector:
    """Calcula los estados de conexión como lo haría el juego al colocarlos."""

    def __init__(self, g):
        self.g = g

    def run(self):
        g = self.g
        for (x, y, z), s in list(g.b.items()):
            name, p = parse(s)
            short = name.split(":")[1]
            if name.startswith("refurbished_furniture:") and short.endswith("_table"):
                for d, (dx, dz) in DIRS.items():
                    n = g.name(x + dx, y, z + dz)
                    p[d] = "true" if n and n.endswith("_table") and n.startswith("refurbished") else "false"
            elif name.startswith("refurbished_furniture:") and (short.endswith("_desk") or short.endswith("_drawer")) and "kitchen" not in short:
                f = p["facing"]
                p["left"] = self.same(x, y, z, CW[f], name, f)
                p["right"] = self.same(x, y, z, CCW[f], name, f)
            elif name.startswith("refurbished_furniture:") and short.endswith("_sofa"):
                f = p["facing"]
                left = self.same(x, y, z, CCW[f], None, f, suffix="_sofa") == "true"
                right = self.same(x, y, z, CW[f], None, f, suffix="_sofa") == "true"
                p["shape"] = "middle" if left and right else ("right" if left else ("left" if right else "default"))
            elif name == "minecraft:iron_bars" or short.endswith("_fence"):
                for d, (dx, dz) in DIRS.items():
                    n = g.get(x + dx, y, z + dz)
                    p[d] = "true" if n and self.connects(n, name) else "false"
            else:
                continue
            g.b[(x, y, z)] = name + "[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]"

    def same(self, x, y, z, d, name, facing, suffix=None):
        dx, dz = DIRS[d]
        s = self.g.get(x + dx, y, z + dz)
        if not s:
            return "false"
        n, p = parse(s)
        ok = (n == name) if name else n.endswith(suffix)
        return "true" if ok and p.get("facing") == facing else "false"

    @staticmethod
    def connects(other, me):
        n, _ = parse(other)
        if n == me or n.endswith("_fence") and me.endswith("_fence"):
            return True
        if n.endswith("iron_bars") and me.endswith("iron_bars"):
            return True
        if any(k in n for k in ("_door", "_stairs", "_slab", "ladder", "_bed", "refurbished", "_candle", "lantern", "torch", "chest", "potted", "_carpet")):
            return False
        return True


# ---------------------------------------------------------------------------------------------- salida

CHARS = [c for c in "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!$%&()*+,-./:;<=>?@[]^_{|}~"]
CHARS += [chr(c) for c in range(0xC0, 0x24F) if chr(c).isprintable()]


COND_TABLES = {}


_IDS = None


def check_block(block):
    """Truena si el bloque es de un mod que está en tools/ids_juego.txt (exportado del juego con /imcraft exportar)
    y ese mod no lo registra. Así no se cuelan nombres sacados de texturas que el mod no registra."""
    global _IDS
    if _IDS is None:
        _IDS, path = {}, os.path.join(os.path.dirname(os.path.abspath(__file__)), "ids_juego.txt")
        if os.path.exists(path):
            for line in open(path, encoding="utf-8"):
                tok = line.strip().split(" ")[0]
                if ":" in tok and not tok.startswith("#"):
                    ns, name = tok.split(":", 1)
                    _IDS.setdefault(ns, set()).add(name)
    ns, name = block.split(":", 1)
    if ns in _IDS and name not in _IDS[ns]:
        raise ValueError(f"El bloque {block} no existe en el juego (tools/ids_juego.txt)")


def cond_id(table):
    if table.startswith("poner/"):
        ns, name = table.split("/")[1:3]
        check_block(f"{ns}:{name}")
    cid = "imcraftprof:lc_" + table.replace("/", "_")
    COND_TABLES[cid] = table
    return cid


class Writer:
    def __init__(self, spec, grid, builder):
        self.s, self.g, self.B = spec, grid, builder

    def palette(self):
        keys = sorted({(s, self.g.loot.get(p)) for p, s in self.g.b.items()}, key=lambda k: (k[1] or "", k[0]))
        wall = (st(self.s.style["wall"]), None)
        if wall in keys:
            keys.remove(wall)
        keys.insert(0, wall)
        assert len(keys) < len(CHARS), f"{self.s.key}: demasiados estados ({len(keys)})"
        self.char = {k: CHARS[i] for i, k in enumerate(keys)}
        pal = [{"char": " ", "block": "minecraft:air"}]
        for (s, loot), ch in self.char.items():
            validate(s)
            if loot:
                assert CONTAINERS.search(parse(s)[0]), f"botín en bloque que no guarda cosas: {s}"
            e = {"char": ch, "block": s}
            if loot:
                e["loot"] = loot
            pal.append(e)
        return pal

    def part(self, cx, cz, y0, h):
        assert self.g.W == self.s.FW
        sl = []
        for y in range(y0, y0 + h):
            layer = []
            for z in range(cz * 16, cz * 16 + 16):
                row = ""
                for x in range(cx * 16, cx * 16 + 16):
                    s = self.g.b.get((x, y, z))
                    row += " " if s is None else self.char[(s, self.g.loot.get((x, y, z)))]
                layer.append(row)
            sl.append(layer)
        return {"xsize": 16, "zsize": 16, "slices": sl, "meta": [{"key": "dontconnect", "boolean": True}]}

    def write(self):
        s = self.s
        pal = self.palette()
        n = len(s.stories)
        cw, ch = s.plan.cw, s.plan.ch
        names = []
        os.makedirs(f"{RES}/parts", exist_ok=True)
        os.makedirs(f"{RES}/buildings", exist_ok=True)
        for cx in range(cw):
            for cz in range(ch):
                bname = s.key if cw == ch == 1 else f"{s.key}{cx}{cz}"
                parts = []
                if s.cellar is not None:
                    pn = f"{bname}_sotano"
                    self.dump(pn, self.part(cx, cz, -FH, FH))
                    parts.append({"part": f"imcraftprof:{pn}", "cellar": True})
                for i in range(n):
                    pn = f"{bname}_piso{i}"
                    self.dump(pn, self.part(cx, cz, i * FH, FH))
                    cond = {"ground": True} if i == 0 else {"floor": i}
                    parts.append(dict({"part": f"imcraftprof:{pn}"}, **cond))
                pn = f"{bname}_azotea"
                top_h = max(3, min(FH * 2, max(y for (_, y, _) in self.g.b) - n * FH + 1))   # techos inclinados
                self.dump(pn, self.part(cx, cz, n * FH, top_h))
                parts.append({"part": f"imcraftprof:{pn}", "top": True})
                wall_ch = self.char[(st(s.style["wall"]), None)]
                building = {
                    "filler": wall_ch, "rubble": wall_ch,
                    "allowDoors": False, "allowFillers": False, "overrideFloors": True,
                    "minfloors": n, "maxfloors": n,
                    "mincellars": 1 if s.cellar is not None else 0, "maxcellars": 1 if s.cellar is not None else 0,
                    "preferslonely": 0.0,         # 0.5 dejaba casi todo vacío (cada vecino con edificio = 50% de quedar sin casa)
                    "palette": {"palette": pal},
                    "parts": parts,
                }
                with open(f"{RES}/buildings/{bname}.json", "w") as f:
                    json.dump(building, f, indent=1, ensure_ascii=False)
                names.append((cx, cz, bname))
        if cw * ch > 1:
            os.makedirs(f"{RES}/multibuildings", exist_ok=True)
            grid = [[None] * ch for _ in range(cw)]
            for cx, cz, bn in names:
                grid[cx][cz] = f"imcraftprof:{bn}"
            with open(f"{RES}/multibuildings/{s.key}.json", "w") as f:
                json.dump({"dimx": cw, "dimz": ch, "buildings": grid}, f, indent=1)
        # condiciones de botín
        os.makedirs(f"{RES}/conditions", exist_ok=True)
        tables = set(s.loot.values()) | {COND_TABLES[c] for c in self.g.loot.values() if c in COND_TABLES}
        for t in sorted(tables):
            cid = cond_id(t).split(":")[1]
            with open(f"{RES}/conditions/{cid}.json", "w") as f:
                json.dump({"values": [{"factor": 1, "value": f"imcraftprof:{t}"}]}, f, indent=1)
        return names

    def dump(self, name, part):
        for layer in part["slices"]:
            assert len(layer) == 16 and all(len(r) == 16 for r in layer)
        with open(f"{RES}/parts/{name}.json", "w") as f:
            json.dump(part, f, indent=1, ensure_ascii=False)


def frame(spec, g):
    """Coloca el edificio dentro de sus chunks con banqueta alrededor."""
    f, sd, bk = spec.margin
    G = Grid(spec.FW, spec.FD)
    for (x, y, z), state in g.b.items():
        G.set(x + sd, y, z + f, state, g.loot.get((x, y, z)))
    side = st(spec.style.get("sidewalk", "smooth_stone"))
    curb = st(spec.style.get("curb", "stone_bricks"))
    for z in range(spec.FD):
        for x in range(spec.FW):
            inside = sd <= x < spec.FW - sd and f <= z < spec.FD - bk
            if inside:
                continue
            edge = x in (0, spec.FW - 1) or z in (0, spec.FD - 1)
            G.set(x, 0, z, curb if edge and z == 0 else side)
    def rnd(x, z, k=0):
        h = (x * 73856093) ^ (z * 19349663) ^ (k * 83492791) ^ (sum(map(ord, spec.key)) * 2654435761 & 0xFFFF)
        return (h & 0xFFFF) / 0xFFFF

    # columnas de las entradas (escalón en el muro del frente): ahí no va nada
    doors = {x for x in range(spec.FW) if (G.get(x, 1, f) or "").split("[")[0].endswith(("_stairs", "_slab"))}
    blocked = {x + dx for x in doors for dx in (-1, 0, 1)}
    fence = st("dark_oak_fence", north="false", east="false", south="false", west="false")

    def lamp(x, z):
        for y in (1, 2, 3):
            G.set(x, y, z, fence)
        G.set(x, 4, z, st("lantern", hanging="false"))

    # postes de luz en las esquinas del frente y cada ~12 bloques
    for x in sorted({0, spec.FW - 1} | set(range(12, spec.FW - 6, 12))):
        if x not in blocked:
            lamp(x, 0)
    # jardineras, bancas y botes a lo largo del frente (fila de afuera)
    deco = ["planter", "bench", "planter", "bin"]
    k = 0
    for x in range(3, spec.FW - 3, 5):
        if x in blocked or G.get(x, 1, 0):
            continue
        kind = deco[k % len(deco)]
        k += 1
        if kind == "planter":
            G.set(x, 0, 0, st("grass_block", snowy="false"))
            G.set(x, 1, 0, st("flowering_azalea" if rnd(x, 0) < 0.5 else "azalea"))
        elif kind == "bench":
            for bx in (x, x + 1):
                if bx not in blocked and not G.get(bx, 1, 0):
                    G.set(bx, 1, 0, st("spruce_stairs", facing="south", half="bottom"))
        else:
            G.set(x, 1, 0, st("composter"))
    # hidrante
    if any(t in spec.key for t in ("policia", "bomberos", "hospital", "escuela", "supermercado")):
        hx = spec.FW - 3
        if hx not in blocked and not G.get(hx, 1, 0):
            G.set(hx, 1, 0, st("red_nether_brick_wall"))
    # abandono: banqueta con grietas y pasto
    for z in range(spec.FD):
        for x in range(spec.FW):
            if (sd <= x < spec.FW - sd and f <= z < spec.FD - bk) or G.get(x, 1, z):
                continue
            r = rnd(x, z, 7)
            if r < 0.06:
                G.set(x, 0, z, st("coarse_dirt"))
                if r < 0.04:
                    G.set(x, 1, z, st("grass"))
            elif r < 0.12:
                G.set(x, 0, z, st("cracked_stone_bricks"))
    return G


def generate(spec):
    b = Builder(spec)
    g = frame(spec, b.build())
    w = Writer(spec, g, b)
    names = w.write()
    return b, g, names
