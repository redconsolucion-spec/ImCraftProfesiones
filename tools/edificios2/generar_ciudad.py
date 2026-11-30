"""
MINI CIUDAD — junta todos los edificios en una cuadrícula de manzanas chicas (Forge 1.20.1)
5 x 4 manzanas de 73x73 separadas por avenidas de 15 (banqueta 3 + arroyo 9 + banqueta 3).
Cada manzana de casas tiene una casa por lado, girada para que su frente dé a esa calle.
Calles con Saros Road Blocks / Road Signs. Autos de Vehicle Restored como entidades (15% funcionales) -> pegar con  //paste -e
"""
import random, math
from schemio import read_schem, write_schem
from nbtlib import Compound, List, String, Float, Double, Int, Byte

OUT = "/home/claude/out/"
rng = random.Random(2026)
blocks, bes, ents = {}, {}, []


def B(bid, **p):
    return f"{bid}[{','.join(f'{k}={str(v).lower()}' for k, v in p.items())}]" if p else bid


def put(x, y, z, st):
    blocks[(x, y, z)] = st
    bes.pop((x, y, z), None)


def fill(x1, y1, z1, x2, y2, z2, st):
    for x in range(min(x1, x2), max(x1, x2) + 1):
        for y in range(min(y1, y2), max(y1, y2) + 1):
            for z in range(min(z1, z2), max(z1, z2) + 1):
                put(x, y, z, st)


# ============================================================
# ROTACIÓN DE ESTADOS (giros de 90°)
# ============================================================
ROTS = {0: {}, 90: {"south": "east", "east": "north", "north": "west", "west": "south"},          # sur -> este
        180: {"south": "north", "north": "south", "east": "west", "west": "east"},
        270: {"south": "west", "west": "north", "north": "east", "east": "south"}}                  # sur -> oeste
SIGN = {0: 0, 90: 12, 180: 8, 270: 4}


def canon_shape(v):
    parts = v.split("_")
    if v.endswith("_corner"):
        a, b = parts[0], parts[1]
        ns = a if a in ("north", "south") else b
        ew = b if ns == a else a
        return f"{ns}_{ew}_corner"
    if v in ("south_north_center",): return "north_south_center"
    if v in ("west_east_center",): return "east_west_center"
    return v


def rot_state(st, r):
    if r == 0 or "[" not in st:
        return st
    m = ROTS[r]
    bid, props = st[:-1].split("[", 1)
    out = []
    for kv in props.split(","):
        k, v = kv.split("=")
        if k in m:
            k = m[k]
        elif k in ("facing", "horizontal_facing") and v in m:
            v = m[v]
        elif k == "axis" and r in (90, 270) and v in ("x", "z"):
            v = "z" if v == "x" else "x"
        elif k == "rotation":
            v = str((int(v) + SIGN[r]) % 16)
        elif k == "shape" and any(d in v for d in m) and not bid.endswith(("_stairs", "rail")):
            v = canon_shape("_".join(m.get(p, p) for p in v.split("_")))
        out.append(f"{k}={v}")
    return f"{bid}[{','.join(out)}]"


# ============================================================
# LOTES: cargar, recortar la banqueta propia, normalizar (u = ancho, v = 0 en el frente)
# ============================================================
def load_lot(rel, zkeep=None, front_min=False):
    s = read_schem(OUT + rel)
    ox, oy, oz = s["off"]
    cells = {}
    for (x, y, z), b in s["blocks"].items():
        wz = z + oz
        if zkeep is not None and wz > zkeep:
            continue
        cells[(x, y + oy, wz)] = (b, s["bes"].get((x, y, z)))
    xs = [p[0] for p in cells]; zs = [p[2] for p in cells]
    x0, x1, z0, z1 = min(xs), max(xs), min(zs), max(zs)
    lot = {}
    for (x, y, z), (b, be) in cells.items():
        if front_min:                                        # el frente está en z mínimo: girar 180 al normalizar
            u, v, b = x1 - x, z - z0, rot_state(b, 180)
        else:
            u, v = x - x0, z1 - z
        lot[(u, y, v)] = (b, be)
    return dict(name=rel.split("/")[-1][:-6], w=x1 - x0 + 1, d=z1 - z0 + 1, cells=lot)


def place_lot(lot, side, cx, cz, D, C=73):
    """side: S (frente al sur), N, E, W. (cx,cz) esquina NO de la manzana; D = fondo de la franja."""
    w, d = lot["w"], lot["d"]
    S = C - D
    pad = (S - w) // 2
    r = {"S": 0, "N": 180, "E": 90, "W": 270}[side]
    for (u, y, v), (b, be) in lot["cells"].items():
        if side == "S":
            x, z = cx + D + pad + u, cz + C - 1 - v
        elif side == "N":
            x, z = cx + S - 1 - pad - u, cz + v
        elif side == "E":
            x, z = cx + C - 1 - v, cz + S - 1 - pad - u
        else:
            x, z = cx + v, cz + D + pad + u
        blocks[(x, y, z)] = rot_state(b, r)
        if be is not None:
            bes[(x, y, z)] = be
        else:
            bes.pop((x, y, z), None)
    return r


# ============================================================
# GEOMETRÍA DE LA CIUDAD
# ============================================================
C, CORR = 73, 15
PITCH = C + CORR
NCOL, NROW = 5, 4
XMAX, ZMAX = NCOL * PITCH + CORR - 1, NROW * PITCH + CORR - 1
cell_origin = lambda c, r: (c * PITCH + CORR, r * PITCH + CORR)
WALLP = dict(up=True, north="none", south="none", east="none", west="none", waterlogged=False)


def is_corr_x(x): return x % PITCH < CORR
def is_corr_z(z): return z % PITCH < CORR


def tree(x, z, kind="oak", h=5):
    for y in range(1, h + 1):
        put(x, y, z, B(f"minecraft:{kind}_log", axis="y"))
    for y in range(h - 2, h + 2):
        r = 2 if y < h else 1
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if abs(dx) + abs(dz) <= r + (1 if y < h else 0) and (x + dx, y, z + dz) not in blocks:
                    put(x + dx, y, z + dz, B(f"minecraft:{kind}_leaves", persistent=True, distance=7, waterlogged=False))


def free_col(x, z, top=6):
    return all((x, y, z) not in blocks for y in range(1, top))


def bench(x, z, facing, n=3, along="x"):
    shapes = ["right", "middle", "left"][:n] if n == 3 else ["right", "left"]
    for i in range(n):
        bx, bz = (x + i, z) if along == "x" else (x, z + i)
        put(bx, 1, bz, B("handcrafted:spruce_bench", facing=facing, shape=shapes[i], color="green"))


def lamp_park(x, z):
    put(x, 1, z, B("simplylight:lamp_post", position="bottom"))
    put(x, 2, z, B("simplylight:lamp_post", position="middle"))
    put(x, 3, z, B("simplylight:lamp_post", position="top"))


# ============================================================
# AUTOS (entidades de Vehicle Restored)
# ============================================================
CARS = {"sports_car": ("large", "sports_wheel"), "smart_car": ("electric", "standard_wheel"),
        "mini_bus": ("large", "standard_wheel"), "off_roader": ("large", "off_road_wheel"),
        "golf_cart": ("electric", "standard_wheel"), "atv": ("small", "off_road_wheel"),
        "quad_bike": ("small", "off_road_wheel"), "moped": ("small", "standard_wheel"),
        "dirt_bike": ("small", "off_road_wheel"), "dune_buggy": ("small", "off_road_wheel")}
STREET_KINDS = ["sports_car", "smart_car", "mini_bus", "off_roader", "sports_car", "smart_car", "off_roader",
                "golf_cart", "moped", "dirt_bike", "atv", "quad_bike"]
NICE = [0xB02E26, 0x3C44AA, 0xF9FFFE, 0x1D1D21, 0x5E7C16, 0x9D9D97, 0xF9801D, 0x169C9C, 0x835432, 0xFED83D]
RUST = [0x5C3A21, 0x6B4A2F, 0x474F52, 0x3A2E27, 0x7A5230, 0x4B4B4B]
spots = []          # (x, z, yaw, kind_or_None, forced_state_or_None)


def build_cars():
    n = len(spots)
    nf = round(n * 0.15)
    free = [i for i, s in enumerate(spots) if s[4] is None]
    rng.shuffle(free)
    states = [s[4] or "inservible" for s in spots]
    for i in free[:nf]:
        states[i] = "funcional"
    rest = free[nf:]
    for i in rest[:len(rest) * 6 // 10]:
        states[i] = "reparable"
    stats = {"funcional": 0, "reparable": 0, "inservible": 0}
    for (x, z, yaw, kind, _), st in zip(spots, states):
        kind = kind or (rng.choice(["sports_car", "off_roader", "smart_car", "mini_bus"]) if st == "funcional" else rng.choice(STREET_KINDS))
        motor, wheel = CARS[kind]
        eng = {"id": String(f"vehicle_restored:{rng.choice(['iron', 'iron', 'gold'])}_{motor}_engine"), "Count": Byte(1)}
        whl = {"id": String(f"vehicle_restored:{wheel}"), "Count": Byte(1)}
        d = {"Id": String(f"vehicle_restored:{kind}"), "Pos": (x, 1.0, z),
             "Rotation": List[Float]([Float(yaw + rng.uniform(-5, 5)), Float(0)]),
             "MaxHealth": Float(100.0), "RequiresFuel": Byte(1), "FuelCapacity": Int(15000), "KeyNeeded": Byte(0)}
        if st == "funcional":
            d.update(Health=Float(100.0), CurrentFuel=Float(rng.randint(4000, 12000)), Color=Int(rng.choice(NICE)),
                     EngineStack=Compound(eng), WheelStack=Compound(whl))
        elif st == "reparable":
            prob = rng.choice(["fuel", "engine", "wheels", "fuel"])
            d.update(Health=Float(rng.randint(20, 70)), Color=Int(rng.choice(NICE + RUST)),
                     CurrentFuel=Float(0 if prob == "fuel" else rng.randint(300, 2000)))
            if prob != "engine": d["EngineStack"] = Compound(eng)
            if prob != "wheels": d["WheelStack"] = Compound(whl)
        else:
            d.update(Health=Float(rng.randint(1, 4)), CurrentFuel=Float(0), Color=Int(rng.choice(RUST)))
            bx, bz = int(math.floor(x)), int(math.floor(z))
            if (bx, 1, bz) not in blocks:
                put(bx, 1, bz, "minecraft:black_carpet")
        ents.append(d)
        stats[st] += 1
    return stats


# ============================================================
# CALLES con bloques de Saros Road Blocks / Road Signs
# ============================================================
RB, RS = "saros_road_blocks_mod", "saros_road_signs_mod"


def asph(tv="default", facing="north"):
    return B(f"{RB}:asphalt", facing=facing, variant="default", texture_variant=tv)


ASPH = asph()
WHITE_FULL = asph("ohae")                      # bloque blanco completo: cebras y líneas de alto
WALK0 = B(f"{RB}:sidewalk", variant="default")
WALK1 = B(f"{RB}:sidewalk", variant="8")       # media altura


def street_lamp(x, z, facing):
    """Farol de Saros: postes y cabeza con brazo hacia 'facing' (hacia el arroyo)."""
    for y in range(1, 6):
        put(x, y, z, B(f"{RB}:street_light_pole", facing=facing))
    put(x, 6, z, B(f"{RB}:street_light", facing=facing))


def post_sign(x, z, sign, facing, extra=1):
    """Señal en poste: base, 'extra' tramos de poste y la señal (su frente mira a 'facing')."""
    put(x, 1, z, f"{RS}:pfosten_unten")
    for y in range(2, 2 + extra):
        put(x, y, z, f"{RS}:pfosten")
    put(x, 2 + extra, z, B(f"{RS}:{sign}", facing=facing))


def traffic_light(x, z, facing):
    """Semáforo de Saros en amarillo intermitente (sin luz en la ciudad), mirando al carril que llega."""
    put(x, 1, z, f"{RS}:pfosten_unten")
    put(x, 2, z, f"{RS}:pfosten"); put(x, 3, z, f"{RS}:pfosten")
    put(x, 4, z, B(f"{RS}:trafficlight", facing=facing, light_state="flashing_yellow"))


def build_streets():
    for x in range(0, XMAX + 1):
        for z in range(0, ZMAX + 1):
            put(x, -1, z, "minecraft:dirt")
            cx, cz = is_corr_x(x), is_corr_z(z)
            if not (cx or cz):
                put(x, 0, z, "minecraft:grass_block[snowy=false]")
                continue
            lx, lz = x % PITCH, z % PITCH
            put(x, -1, z, "minecraft:stone")
            if (cx and 3 <= lx <= 11) or (cz and 3 <= lz <= 11):
                put(x, 0, z, ASPH if rng.random() > 1 / 150 else "minecraft:cobbled_deepslate")
            else:
                curb = (cx and lx in (2, 12)) or (cz and lz in (2, 12))
                put(x, 0, z, WALK0)
                put(x, 1, z, B("minecraft:polished_andesite_slab", type="bottom", waterlogged=False) if curb else WALK1)
    # marcas: línea central amarilla continua, cebras blancas
    for x in range(0, XMAX + 1):
        for z in range(0, ZMAX + 1):
            cx, cz = is_corr_x(x), is_corr_z(z)
            lx, lz = x % PITCH, z % PITCH
            if cz and not cx and lz == 7 and CORR + 2 <= lx <= PITCH - 3:
                put(x, 0, z, asph("road_block_linie_yellow", "east"))
            if cx and not cz and lx == 7 and CORR + 2 <= lz <= PITCH - 3:
                put(x, 0, z, asph("road_block_linie_yellow", "north"))
            if cz and 3 <= lz <= 11 and cx and (lx <= 2 or lx >= 12) and (lz - 3) % 2 == 0:
                put(x, 0, z, WHITE_FULL)
            if cx and 3 <= lx <= 11 and cz and (lz <= 2 or lz >= 12) and (lx - 3) % 2 == 0:
                put(x, 0, z, WHITE_FULL)
    for k in range(NCOL + 1):
        for r in range(NROW + 1):
            X0, Z0 = k * PITCH, r * PITCH
            if X0 - 2 >= 0:
                for z in range(Z0 + 8, Z0 + 12): put(X0 - 2, 0, z, WHITE_FULL)        # llegan del oeste
            if X0 + 16 <= XMAX:
                for z in range(Z0 + 3, Z0 + 7): put(X0 + 16, 0, z, WHITE_FULL)        # llegan del este
            if Z0 - 2 >= 0:
                for x in range(X0 + 3, X0 + 7): put(x, 0, Z0 - 2, WHITE_FULL)         # llegan del norte
            if Z0 + 16 <= ZMAX:
                for x in range(X0 + 8, X0 + 12): put(x, 0, Z0 + 16, WHITE_FULL)       # llegan del sur
            # semáforo en la esquina derecha de cada carril que llega
            traffic_light(X0 + 2, Z0 + 12, "west")       # llegan del oeste (rumbo este)
            traffic_light(X0 + 12, Z0 + 12, "south")     # llegan del sur (rumbo norte)
            traffic_light(X0 + 12, Z0 + 2, "east")       # llegan del este (rumbo oeste)
            traffic_light(X0 + 2, Z0 + 2, "north")       # llegan del norte (rumbo sur)
    # faroles, señales y autos estacionados por tramo
    for k in range(NCOL + 1):                      # calles norte-sur
        for r in range(NROW):
            X0, z0 = k * PITCH, r * PITCH + CORR
            for i, zz in enumerate(range(z0 + 8, z0 + C - 4, 16)):
                if i % 2 == 0: street_lamp(X0 + 2, zz, "east")
                else: street_lamp(X0 + 12, zz + 8, "west")
            post_sign(X0 + 2, z0 + 4, "schild_50", "north")             # al entrar al tramo rumbo sur
            post_sign(X0 + 12, z0 + C - 5, "schild_50", "south")        # rumbo norte
            post_sign(X0 + 2, z0 + C - 3, "zebra", "north")             # aviso de cruce peatonal
            post_sign(X0 + 12, z0 + 2, "zebra", "south")
            for (lx, yaw) in ((4.5, 0), (10.5, 180)):
                for zz in rng.sample(range(z0 + 6, z0 + C - 6, 8), k=rng.choice([0, 0, 1, 1, 2])):
                    spots.append((X0 + lx, zz + .5, yaw, None, None))
    for r in range(NROW + 1):                      # calles este-oeste
        for k in range(NCOL):
            Z0, x0 = r * PITCH, k * PITCH + CORR
            for i, xx in enumerate(range(x0 + 8, x0 + C - 4, 16)):
                if i % 2 == 0: street_lamp(xx, Z0 + 2, "south")
                else: street_lamp(xx + 8, Z0 + 12, "north")
            post_sign(x0 + 4, Z0 + 12, "schild_50", "west")             # rumbo este
            post_sign(x0 + C - 5, Z0 + 2, "schild_50", "east")          # rumbo oeste
            post_sign(x0 + C - 3, Z0 + 12, "zebra", "west")
            post_sign(x0 + 2, Z0 + 2, "zebra", "east")
            for (lz, yaw) in ((4.5, 90), (10.5, 270)):
                for xx in rng.sample(range(x0 + 6, x0 + C - 6, 8), k=rng.choice([0, 0, 1, 1, 2])):
                    spots.append((xx + .5, Z0 + lz, yaw, None, None))
    # dos choques en cruces, con barreras y aviso de obra
    for (k, r) in ((2, 2), (4, 1)):
        X0, Z0 = k * PITCH, r * PITCH
        spots.append((X0 + 6.3, Z0 + 7.6, 35, "sports_car", "inservible"))
        spots.append((X0 + 8.9, Z0 + 5.4, 140, "smart_car", "inservible"))
        for (x, z, f) in ((X0 + 4, Z0 + 4, "north"), (X0 + 10, Z0 + 10, "south"), (X0 + 4, Z0 + 10, "west"), (X0 + 10, Z0 + 4, "east")):
            put(x, 1, z, B(f"{RS}:warn_barke_ohne_licht", facing=f))
        post_sign(X0 + 2, Z0 - 6, "schild_bau", "north"); post_sign(X0 + 12, Z0 + 20, "schild_bau", "south")


# ============================================================
# MANZANAS ESPECIALES
# ============================================================
def green_fill(cx, cz):
    """Árboles sueltos en el pasto que quedó libre dentro de la manzana."""
    for _ in range(14):
        x, z = cx + rng.randint(3, C - 4), cz + rng.randint(3, C - 4)
        if all(free_col(x + dx, z + dz, 9) and blocks.get((x + dx, 0, z + dz), "").startswith("minecraft:grass_block")
               for dx in range(-2, 3) for dz in range(-2, 3)):
            tree(x, z, rng.choice(["oak", "birch", "oak"]), rng.randint(4, 6))


def mini_park(x1, z1, x2, z2):
    """Parquecito para un lote vacío: sendero, flores, bancas, farol y árboles."""
    mx, mz = (x1 + x2) // 2, (z1 + z2) // 2
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if abs(x - mx) <= 1:
                put(x, 0, z, "minecraft:dirt_path")
            elif (x * 3 + z) % 7 == 0:
                put(x, 1, z, rng.choice(["minecraft:allium", "minecraft:azure_bluet", "minecraft:oxeye_daisy", "minecraft:cornflower"]))
    for zz in (z1 + 3, z2 - 5):
        bench(mx + 2, zz, "west", along="z")
    lamp_park(mx - 2, mz)
    for (x, z) in ((x1 + 3, z1 + 3), (x2 - 3, z2 - 3), (x1 + 3, z2 - 3), (x2 - 3, z1 + 3)):
        if free_col(x, z, 9):
            tree(x, z, "oak")


def park(cx, cz, style):
    """Parque de manzana completa: seto perimetral con 4 entradas, senderos en cruz, y fuente o estanque con juegos."""
    E = C - 1
    m = E // 2
    for i in range(1, E):
        for (x, z) in ((cx + i, cz + 1), (cx + i, cz + E - 1), (cx + 1, cz + i), (cx + E - 1, cz + i)):
            if abs(i - m) > 2:
                put(x, 1, z, B("minecraft:azalea_leaves", persistent=True, distance=7, waterlogged=False))
    for i in range(0, C):
        for d in (-1, 0, 1):
            put(cx + i, 0, cz + m + d, "minecraft:dirt_path"); put(cx + m + d, 0, cz + i, "minecraft:dirt_path")
    ccx, ccz = cx + m, cz + m
    if style == "fuente":
        for x in range(ccx - 9, ccx + 10):
            for z in range(ccz - 9, ccz + 10):
                dd = (x - ccx) ** 2 + (z - ccz) ** 2
                if dd <= 81:
                    put(x, 0, z, "minecraft:polished_andesite" if (x + z) % 2 else "minecraft:smooth_stone")
                if dd <= 16:
                    put(x, -1, z, "minecraft:stone_bricks"); put(x, 0, z, "minecraft:water[level=0]")
                elif dd <= 30:
                    put(x, 0, z, "minecraft:stone_bricks"); put(x, 1, z, B("minecraft:stone_brick_slab", type="bottom", waterlogged=False))
        fill(ccx, 0, ccz, ccx, 2, ccz, "minecraft:chiseled_stone_bricks")
        put(ccx, 3, ccz, B("minecraft:water_cauldron", level=3))
        for (x, z, f, al) in ((ccx - 7, ccz - 8, "south", "x"), (ccx + 5, ccz + 8, "north", "x"),
                              (ccx - 8, ccz + 5, "east", "z"), (ccx + 8, ccz - 7, "west", "z")):
            bench(x, z, f, along=al)
        for (dx, dz) in ((-6, -6), (6, 6), (-6, 6), (6, -6)):
            lamp_park(ccx + dx, ccz + dz)
    else:
        px, pz = cx + 17, cz + 17                                 # estanque con muelle
        for x in range(px - 10, px + 11):
            for z in range(pz - 8, pz + 9):
                if ((x - px) / 10) ** 2 + ((z - pz) / 8) ** 2 <= 1:
                    put(x, -1, z, "minecraft:clay"); put(x, 0, z, "minecraft:water[level=0]")
                    if rng.random() < .12:
                        put(x, 1, z, "minecraft:lily_pad")
        for x in range(px + 5, px + 11):
            put(x, 0, pz, "minecraft:spruce_planks"); blocks.pop((x, 1, pz), None)
        bench(px + 12, pz - 1, "west", along="z")
        gx, gz = cx + m + 8, cz + m + 8                           # arenero con resbaladilla
        fill(gx, 0, gz, gx + 12, 0, gz + 12, "minecraft:sand")
        fill(gx, -1, gz, gx + 12, -1, gz + 12, "minecraft:stone")
        fill(gx + 3, 1, gz + 3, gx + 3, 3, gz + 3, "minecraft:red_concrete")
        fill(gx + 3, 1, gz + 5, gx + 3, 3, gz + 5, "minecraft:red_concrete")
        fill(gx + 3, 4, gz + 3, gx + 3, 4, gz + 5, "minecraft:red_concrete")
        for i in range(3):
            put(gx + 4 + i, 3 - i, gz + 4, B("minecraft:smooth_quartz_stairs", facing="west", half="bottom", shape="straight", waterlogged=False))
        bench(gx + 9, gz + 1, "north")
        lamp_park(gx - 2, gz - 2)
    for _ in range(70):                                           # árboles en los cuadrantes
        x, z = cx + rng.randint(4, E - 4), cz + rng.randint(4, E - 4)
        if abs(x - ccx) <= 4 or abs(z - ccz) <= 4:
            continue
        if all(free_col(x + dx, z + dz, 9) and blocks.get((x + dx, 0, z + dz), "").startswith("minecraft:grass_block")
               for dx in range(-2, 3) for dz in range(-2, 3)):
            tree(x, z, rng.choice(["oak", "birch", "cherry", "oak"]), rng.randint(4, 6))
    for _ in range(160):
        x, z = cx + rng.randint(3, E - 3), cz + rng.randint(3, E - 3)
        if blocks.get((x, 0, z), "").startswith("minecraft:grass_block") and (x, 1, z) not in blocks:
            put(x, 1, z, rng.choice(["minecraft:poppy", "minecraft:dandelion", "minecraft:oxeye_daisy", "minecraft:allium",
                                     "minecraft:grass", "minecraft:grass", "minecraft:fern"]))
    for i in (8, 20, E - 20, E - 8):                              # faroles a lo largo de los senderos
        lamp_park(cx + m + 2, cz + i); lamp_park(cx + i, cz + m - 2)


def parking(cx, cz):
    """Estacionamiento de manzana completa: seto, cajones en batería en 3 pasillos, pasillo central y entradas N y S."""
    E = C - 1
    fill(cx + 2, 0, cz + 2, cx + E - 2, 0, cz + E - 2, ASPH)
    fill(cx + 2, -1, cz + 2, cx + E - 2, -1, cz + E - 2, "minecraft:stone")
    for i in range(1, E):
        for (x, z) in ((cx + i, cz + 1), (cx + i, cz + E - 1), (cx + 1, cz + i), (cx + E - 1, cz + i)):
            if not (34 <= i <= 38 and z in (cz + 1, cz + E - 1)):
                put(x, 1, z, B("minecraft:azalea_leaves", persistent=True, distance=7, waterlogged=False))
    fill(cx + 34, 0, cz, cx + 38, 0, cz + E, ASPH)                                # pasillo central y entradas
    for (z1, z2) in ((cz + 10, cz + 16), (cz + 33, cz + 39), (cz + 56, cz + 62)):
        for (rz1, rz2, yaw) in ((z1 - 6, z1 - 1, 180), (z2 + 1, z2 + 6, 0)):
            for x in list(range(cx + 6, cx + 32, 3)) + list(range(cx + 40, cx + E - 4, 3)):
                for z in range(rz1, rz2 + 1):
                    put(x, 0, z, asph("straight", "north"))
                if x + 3 < (cx + 34 if x < cx + 34 else cx + E - 3) and rng.random() < .3:
                    spots.append((x + 2.0, (rz1 + rz2 + 1) / 2, yaw, None, None))
    for (x, z) in ((cx + 36, cz + 25), (cx + 36, cz + 48)):
        street_lamp(x - 2, z, "east"); street_lamp(x + 2, z, "west")
    put(cx + 33, 0, cz + 1, "minecraft:grass_block[snowy=false]"); post_sign(cx + 33, cz + 1, "schildpp", "north")
    put(cx + 39, 0, cz + E - 1, "minecraft:grass_block[snowy=false]"); post_sign(cx + 39, cz + E - 1, "schildpp", "south")
    post_sign(cx + 33, cz + 3, "stopp_schild", "south"); post_sign(cx + 39, cz + E - 3, "stopp_schild", "north")


def place_row(lots, side, cx, cz, D, gap=0):
    """Varias casas pegadas en un mismo lado (casas urbanas en hilera)."""
    S = C - D
    total = sum(l["w"] for l in lots) + gap * (len(lots) - 1)
    off = (S - total) // 2
    for l in lots:
        r = {"S": 0, "N": 180, "E": 90, "W": 270}[side]
        for (u, y, v), (b, be) in l["cells"].items():
            a = off + u
            if side == "S":   x, z = cx + D + a, cz + C - 1 - v
            elif side == "N": x, z = cx + S - 1 - a, cz + v
            elif side == "E": x, z = cx + C - 1 - v, cz + S - 1 - a
            else:             x, z = cx + v, cz + D + a
            blocks[(x, y, z)] = rot_state(b, r)
            if be is not None: bes[(x, y, z)] = be
            else: bes.pop((x, y, z), None)
        off += l["w"] + gap


def urban_plaza(x1, z1, x2, z2):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            put(x, 0, z, "minecraft:bricks" if (x + z) % 4 else "minecraft:polished_andesite")
    mx, mz = (x1 + x2) // 2, (z1 + z2) // 2
    for (dx, dz) in ((-7, -7), (7, 7), (-7, 7), (7, -7)):
        put(mx + dx, 0, mz + dz, "minecraft:grass_block[snowy=false]"); tree(mx + dx, mz + dz, "oak", 5)
    for (x, z, f, al) in ((mx - 1, mz - 4, "south", "x"), (mx - 1, mz + 4, "north", "x"), (mx - 4, mz - 1, "east", "z"), (mx + 4, mz - 1, "west", "z")):
        bench(x, z, f, along=al)
    lamp_park(mx, mz)


# ============================================================
# ARMADO
# ============================================================
HOUSES = [load_lot(f"calle/casa_{n}.schem", 22) for n in
          ("01_el_clasico", "02_cabana_del_bosque", "03_casa_del_abedul", "04_colonial_de_ladrillo", "05_rosa_de_cerezo",
           "06_la_del_taller", "07_la_granja", "08_la_de_la_alberca", "09_la_de_cobre", "10_la_del_arbol")]
HOUSES.append(load_lot("casa_suburbana.schem", 22))
HOUSES += [load_lot(f"moderna/moderna_{n}.schem", 24) for n in
           ("01_cubo_blanco", "02_caja_negra", "03_casa_arena", "04_concreto_crudo", "05_casa_lago", "06_casa_verde",
            "07_la_del_garage", "08_la_del_infinito", "09_nocturna", "10_cerezo_moderno")]
HOUSES += [load_lot(f"victoriana/victoriana_{n}.schem", 29) for n in
           ("01_la_clasica", "02_la_viuda_negra", "03_la_dama_azul", "04_la_del_invernadero", "05_la_mansion_escarlata",
            "06_el_mirador_del_cuervo", "07_la_casona_embrujada", "08_ladrillo_y_encaje", "09_la_rosaleda", "10_la_torre_de_cobre",
            "11_la_de_la_imagen")]
HOUSES += [load_lot(f"craftsman/craftsman_{n}.schem", 29) for n in
           ("01_el_artesano", "02_la_de_terracota", "03_la_cabana_del_lago", "04_el_bungalow_verde", "05_piedra_de_rio",
            "06_la_casa_del_roble", "07_la_de_ladrillo", "08_la_blanca", "09_el_cedro_rojo", "10_gris_pizarra")]
URBAN = [load_lot(f"urbana/urbana_{n}.schem", 17) for n in
         ("01_ladrillo_clasico", "02_taller_de_artista", "03_la_bodega", "04_el_cafe", "05_fachada_verde", "06_noir",
          "07_terracota", "08_escalera_de_incendios", "09_la_del_toldo", "10_ladrillo_blanco")]
TORRE = load_lot("torre_aurora.schem", 38)
DEPTOS = load_lot("edificio_departamentos.schem", 30)
HORDA = load_lot("edificio_horda.schem", 30)
FARMACIA = load_lot("poi_farmacia_helix.schem", 25)
MANSION = load_lot("casa_moderna.schem", None, front_min=True)

GRID = [["H", "H", "H", "H", "PARQUE_LAGO"],
        ["H", "H", "CENTRO", "ESTAC", "H"],
        ["H", "URBANA", "PARQUE_FUENTE", "MANSION", "H"],
        ["H", "H", "ESTAC", "H", "PARQUE_LAGO2"]]

build_streets()
sizes = [4] * 6 + [3] * 6
hi = 0
legend = []
for r, row in enumerate(GRID):
    for c, kind in enumerate(row):
        cx, cz = cell_origin(c, r)
        if kind == "H":
            n = sizes.pop(0)
            lots = HOUSES[hi:hi + n]; hi += n
            D = max(l["d"] for l in lots)
            for l, side in zip(lots, ("S", "E", "N", "W")):
                place_lot(l, side, cx, cz, D)
                legend.append((l["name"], side, c, r))
            if n == 3:
                mini_park(cx + 2, cz + D + 2, cx + D - 3, cz + C - 3)
            green_fill(cx, cz)
        elif kind == "CENTRO":
            D = 39
            for l, side in ((TORRE, "S"), (HORDA, "E"), (DEPTOS, "N"), (FARMACIA, "W")):
                place_lot(l, side, cx, cz, D); legend.append((l["name"], side, c, r))
        elif kind == "URBANA":
            D = 18
            place_row(URBAN[0:3], "S", cx, cz, D); place_row(URBAN[3:6], "E", cx, cz, D)
            place_row(URBAN[6:8], "N", cx, cz, D); place_row(URBAN[8:10], "W", cx, cz, D)
            urban_plaza(cx + D + 2, cz + D + 2, cx + C - D - 3, cz + C - D - 3)
            legend.append(("urbanas_01-10", "todas", c, r))
        elif kind == "MANSION":
            place_lot(MANSION, "S", cx, cz, 27); legend.append((MANSION["name"], "S", c, r))
            mini_park(cx + 20, cz + 3, cx + 52, cz + 34)
            green_fill(cx, cz)
        elif kind.startswith("PARQUE"):
            park(cx, cz, "fuente" if "FUENTE" in kind else "lago")
        elif kind == "ESTAC":
            parking(cx, cz)
assert hi == len(HOUSES), (hi, len(HOUSES))
stats = build_cars()
size, off = write_schem(OUT + "mini_ciudad.schem", blocks, bes, ents)
print("tamaño", size, "offset", off, "bloques", len(blocks), "BE", len(bes), "autos", len(ents), stats)
