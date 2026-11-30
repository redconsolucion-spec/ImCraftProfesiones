"""Exterior de los cascarones del catálogo: relieve en fachadas y cerca perimetral.

Relieve (1 bloque hacia afuera, solo en aire exterior):
  - repisa bajo cada ventana y cornisa (escalón invertido) sobre ventanas y puertas
  - banda horizontal por piso a la altura de las repisas (une las repisas a lo largo del muro)
  - cornisa corrida en el remate del muro
  - contraventanas (trampillas abiertas) a los lados de las ventanas
  - pilastras en las esquinas a partir del 2.º nivel
Nunca se pone nada a la altura de la cabeza frente a una puerta ni sobre banquetas/caminos.
Cerca: anillo del módulo (lados y fondo) en el pasto/tierra, con portón junto a la banqueta
y frente a cualquier puerta lateral o trasera.
"""
from collections import deque
from redeco import nm, B, AIR, STEP, OPP, CW

DIRS = list(STEP.items())
SOFT = ("grass", "fern", "flower", "azalea", "rose", "tulip", "dandelion", "poppy", "orchid", "allium",
        "bluet", "daisy", "cornflower", "lily_of", "bush", "sapling")


def is_air(b):
    n = nm(b).split(":")[-1]
    return n in ("air", "cave_air", "void_air") or (any(k in n for k in SOFT) and "potted" not in n and "block" not in n and "flowering_azalea_leaves" not in n and "azalea_leaves" not in n)


def is_glass(b):
    n = nm(b)
    return "glass" in n or "mcwwindows" in n and "window" in n


def is_door(b):
    return nm(b).endswith("_door") or "mcwdoors" in nm(b)


def is_solid_wall(b):
    n = nm(b)
    if is_air(b) or is_glass(b) or is_door(b): return False
    return not any(k in n for k in ("stairs", "slab", "fence", "trapdoor", "lantern", "torch", "sign", "button",
                                    "carpet", "leaves", "potted", "_pot", "bars", "chain", "rail", "lamp", "simplylight", "_wall"))


def outside(b, size):
    """Aire exterior: alcanzable desde el borde de la caja por aire."""
    W, H, L = size
    get = lambda p: b.get(p, AIR)
    seen = set(); q = deque()
    for x in range(W):
        for z in range(L):
            for y in range(H):
                if (x in (0, W - 1) or z in (0, L - 1)) and is_air(get((x, y, z))):
                    seen.add((x, y, z)); q.append((x, y, z))
    while q:
        x, y, z = q.popleft()
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1)):   # nunca baja: no entra por huecos del techo
            p = (x + dx, y + dy, z + dz)
            if p in seen or not (0 <= p[0] < W and 0 <= p[1] < H and 0 <= p[2] < L): continue
            if is_air(get(p)):
                seen.add(p); q.append(p)
    return seen


def ground_y(b, x, z, H):
    for y in range(H - 1, -1, -1):
        if not is_air(b.get((x, y, z), AIR)) and y <= 2:
            return y
    return 0


PATHY = ("stone_brick", "smooth_stone", "dirt_path", "andesite", "concrete", "gravel", "cobble", "sidewalk", "asphalt",
         "polished", "brick", "tuff", "deepslate")


def decorate(W, trim="stone_brick", shutter="spruce", fence="dark_oak_fence", gate="dark_oak_fence_gate",
             pilaster=None, shutters=True, bands=True, front_fence=False, seed=0):
    """W: rehacer.Bld. trim: base para '<trim>_stairs'. pilaster: bloque para pilastras de esquina (o None)."""
    b = W.b
    Wd, H, L = W.S["size"]
    OUT = outside(b, (Wd, H, L))
    get = lambda x, y, z: b.get((x, y, z), AIR)
    stair = lambda d, half="top": B(f"minecraft:{trim}_stairs", facing=d, half=half, shape="straight", waterlogged=False)
    g = {}
    for x in range(Wd):
        for z in range(L):
            g[(x, z)] = ground_y(b, x, z, H)

    # frente del edificio: primera fila con muro (y=suelo+3)
    inner = [(x, z) for x in range(Wd) for z in range(L) if (x, g[(x, z)] + 3, z) not in OUT and not is_air(get(x, g[(x, z)] + 3, z))]
    zf = min(z for x, z in inner) if inner else 1
    ring = set((x, z) for x in range(Wd) for z in range(L)
               if ((x in (0, Wd - 1) and z >= zf) or z == L - 1 or (front_fence and z == zf - 1)))

    def walkway(x, z):
        if (x, z) in ring: return False
        if z < zf: return True
        n = nm(get(x, g[(x, z)], z))
        return any(k in n for k in PATHY) and "grass" not in n

    # caras: (celda exterior c, dirección d hacia el muro)
    faces = []
    for (x, y, z) in OUT:
        for d, (dx, dz) in DIRS:
            w = get(x + dx, y, z + dz)
            if (x + dx, y, z + dz) not in OUT and not is_air(w):
                faces.append(((x, y, z), d, w))
    face_at = {}
    for c, d, w in faces:
        face_at.setdefault(c, []).append((d, w))

    door_front = set()          # aire frente a puertas (pies, cabeza y uno arriba): intocable
    for c, d, w in faces:
        if is_door(w):
            for yy in range(c[1] - 1, c[1] + 3):
                door_front.add((c[0], yy, c[2]))
    placed = {}

    def can(p, low_ok=False):
        x, y, z = p
        if p not in OUT or p in placed or p in door_front: return False
        if not is_air(get(*p)): return False
        gy = g.get((x, z), 0)
        if y <= gy + 2 and (walkway(x, z) or not low_ok): return False   # altura de cabeza sobre banqueta
        if y <= gy: return False
        return True

    def put(p, st):
        placed[p] = st

    # pilastras: columnas continuas en las esquinas reales del edificio (el muro y su vecino lateral terminan)
    if pilaster:
        cand = {}
        for c, lst in face_at.items():
            ds = [d for d, w in lst if is_solid_wall(w)]
            if len(ds) != 1: continue
            d = ds[0]; dx, dz = STEP[d]
            for s in (CW[d], OPP[CW[d]]):
                sx, sz = STEP[s]
                side = (c[0] + sx, c[1], c[2] + sz)
                beyond = (c[0] + sx + dx, c[1], c[2] + sz + dz)
                if side in OUT and beyond in OUT:
                    cand.setdefault((c[0], c[2], d), []).append(c[1])
        for (x, z, d), ys in cand.items():
            gy = g.get((x, z), 0)
            ys = sorted(y for y in ys if y >= gy + 3)
            run = []
            for y in ys:
                if run and y != run[-1] + 1: break
                run.append(y)
            if len(run) >= 4:
                for y in run:
                    if (x, y, z) not in door_front and is_air(get(x, y, z)):
                        placed[(x, y, z)] = pilaster
    # ventanas por columna (celda exterior, dirección)
    win = {}
    for c, d, w in faces:
        if is_glass(w):
            win.setdefault((c[0], c[2], d), set()).add(c[1])
    runs = []
    for (x, z, d), ys in win.items():
        ys = sorted(ys); s = ys[0]; prev = ys[0]
        for y in ys[1:] + [None]:
            if y is None or y != prev + 1:
                runs.append((x, z, d, s, prev)); s = y
            prev = y if y is not None else prev
    sills = {}
    for x, z, d, y0, y1 in runs:
        if can((x, y0 - 1, z), low_ok=True):
            put((x, y0 - 1, z), stair(d)); sills.setdefault(d, set()).add(y0 - 1)
        if can((x, y1 + 1, z), low_ok=True):
            put((x, y1 + 1, z), stair(d))
    # cornisa sobre puertas exteriores
    for c, d, w in faces:
        if is_door(w) and nm(get(c[0] + STEP[d][0], c[1] + 1, c[2] + STEP[d][1])) != nm(w):
            p = (c[0], c[1] + 2, c[2])     # celda arriba del medio superior de la puerta
            if p in OUT and p not in placed and is_air(get(*p)):
                placed[p] = stair(d)
    # bandas por piso: a la altura de las repisas, a lo largo de muro macizo
    if bands:
        for c, lst in face_at.items():
            for d, w in lst:
                if c[1] in sills.get(d, ()) and is_solid_wall(w) and c[1] >= g.get((c[0], c[2]), 0) + 3 and can(c, low_ok=True):
                    put(c, stair(d))
    # cornisa corrida en el remate: celda exterior cuyo muro tiene aire/techo encima y debajo muro
    for c, lst in face_at.items():
        for d, w in lst:
            dx, dz = STEP[d]
            above = get(c[0] + dx, c[1] + 1, c[2] + dz)
            if is_solid_wall(w) and (c[0] + dx, c[1] + 1, c[2] + dz) in OUT and c[1] >= g.get((c[0], c[2]), 0) + 4 \
                    and is_air(get(c[0], c[1] + 1, c[2])) and can(c):
                put(c, stair(d))
    # contraventanas
    if shutters:
        for x, z, d, y0, y1 in runs:
            side = CW[d]
            for s in (side, OPP[side]):
                sx, sz = STEP[s]
                cx, cz = x + sx, z + sz
                wx, wz = cx + STEP[d][0], cz + STEP[d][1]
                for y in range(y0, y1 + 1):
                    if is_solid_wall(get(wx, y, wz)) and can((cx, y, cz), low_ok=True):
                        put((cx, y, cz), B(f"minecraft:{shutter}_trapdoor", facing=OPP[d], half="bottom", open=True,
                                           powered=False, waterlogged=False))
    for p, st in placed.items():
        W.put(*p, st)
    n_rel = len(placed)

    # ---------- cerca
    nf = 0
    fname = fence if ":" in fence else "minecraft:" + fence
    gname = gate if ":" in gate else "minecraft:" + gate
    for (x, z) in sorted(ring):
        gy = g[(x, z)]
        p = (x, gy + 1, z)
        if not is_air(get(*p)): continue
        if any(nm(get(x, yy, z)).endswith("fence") for yy in (gy + 2, gy + 3)): continue   # poste de farol
        W.put(*p, fname); nf += 1
    # portón frente a puertas del edificio que dan a la cerca
    for (x, z) in ring:
        gy = g[(x, z)]
        if nm(get(x, gy + 1, z)) != fname: continue
        for d, (dx, dz) in DIRS:
            if is_door(get(x + dx, gy + 1, z + dz)):
                W.put(x, gy + 1, z, B(gname, facing=d, open=False, powered=False, in_wall=False))
    return n_rel, nf
