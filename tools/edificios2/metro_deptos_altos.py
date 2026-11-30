from rehacer import Bld, WHITE, AIR
from redeco import B, nm
from caminar import walk

W = Bld("metro_deptos_altos")
SLABS = [1, 6, 12, 18, 24, 30, 36, 42, 48, 54, 60]
QZ, AND = "minecraft:smooth_quartz", "minecraft:polished_andesite"
STAIR = "minecraft:smooth_quartz_stairs"
STYLES = [("birch", "light_blue", "white", "light"), ("dark_oak", "green", "brown", "dark"), ("spruce", "orange", "white", "light"),
          ("oak", "red", "light_gray", "light"), ("cherry", "pink", "white", "light"), ("dark_oak", "gray", "gray", "dark"),
          ("spruce", "cyan", "white", "light"), ("birch", "lime", "white", "light"), ("dark_oak", "purple", "black", "dark")]

# 1) vaciar interiores y rehacer losas
for i in range(10):
    F, h = SLABS[i], SLABS[i + 1] - SLABS[i]
    for y in range(F + 1, F + h):
        for x in range(2, 14):
            for z in range(3, 14):
                if i == 0 and (x, z) in ((7, 3), (8, 3)) and y <= 3: continue
                W.put(x, y, z, AIR)
    if i > 0:
        W.fill(2, F, 3, 13, F, 13, f"minecraft:{STYLES[(i - 1) % 9][0]}_planks")
W.fill(2, 1, 4, 13, 1, 13, AND); W.fill(2, 1, 3, 6, 1, 3, AND); W.fill(9, 1, 3, 13, 1, 3, AND)

# 2) plano típico (y el de planta baja)
TIPICO = ["............",
          "............",
          "............",
          "#D###D####D#",
          "...#....#...",
          "...#....#...",
          "...#....#...",
          "...#....#...",
          "#D##....##D#",
          "...#....#...",
          "...######..."]
PB = list(TIPICO); PB[0] = ".....EE....."; PB[3] = "#D##....##D#"
for i in range(10):
    F, h = SLABS[i], SLABS[i + 1] - SLABS[i]
    rows = PB if i == 0 else TIPICO
    W.plan(rows, 2, 3, F + 1, h - 1, {}, wall=WHITE, wood="birch")
    if i > 0:
        for (x, z) in [(x, z) for x in range(2, 5) for z in (12, 13)]:
            W.put(x, F, z, QZ)

# 3) escalera de ida y vuelta en el núcleo (X6..9 Z8..12): tramo A baja→sube al sur, descanso, tramo B regresa al norte
paths = []
for i in range(10):
    F, h = SLABS[i], SLABS[i + 1] - SLABS[i]
    nb = h - 3 - 1
    for k in range(3):
        for x in (6, 7):
            W.put(x, F + 1 + k, 8 + k, B(STAIR, facing="south", half="bottom", shape="straight", waterlogged=False))
            for yy in range(F + 1, F + 1 + k): W.put(x, yy, 8 + k, WHITE)
    for x in range(6, 10):
        for z in (11, 12):
            W.put(x, F + 3, z, QZ)
            for yy in range(F + 1, F + 3): W.put(x, yy, z, WHITE)
    for j in range(nb):
        for x in (8, 9):
            W.put(x, F + 4 + j, 10 - j, B(STAIR, facing="north", half="bottom", shape="straight", waterlogged=False))
            for yy in range(F + 1, F + 4 + j): W.put(x, yy, 10 - j, WHITE)
    for x in (8, 9):
        W.put(x, F + h, 10 - nb, B(STAIR, facing="north", half="bottom", shape="straight", waterlogged=False))  # llegada: escalón
    for lane_a, lane_b in ((6, 9), (7, 8)):
        p = [(lane_a, F + 1, 7)] + [(lane_a, F + 2 + k, 8 + k) for k in range(3)] + [(lane_a, F + 4, 11)]
        p += [(x, F + 4, 11) for x in range(lane_a + 1, lane_b + 1)] if lane_b > lane_a else [(x, F + 4, 11) for x in range(lane_a - 1, lane_b - 1, -1)]
        p += [(lane_b, F + 5 + j, 10 - j) for j in range(nb)] + [(lane_b, F + h + 1, 10 - nb)]
        p += [(lane_b, F + h + 1, z) for z in range(10 - nb - 1, 6, -1)]
        paths.append(p)
    W.put(5, F + 3, 9, B("simplylight:wall_lamp", facing="east"))
# 4) tallar el aire que pide el jugador al subir (pies, cabeza y medio escalón)
for p in paths:
    for o, d in zip(p, p[1:]):
        need = [(o[0], o[1], o[2]), (o[0], o[1] + 1, o[2]), (d[0], d[1], d[2]), (d[0], d[1] + 1, d[2])]
        if d[1] > o[1]: need.append((o[0], o[1] + 2, o[2]))
        for c in need:
            if not nm(W.get(*c)).endswith("_stairs"):
                W.put(*c, AIR)

# 5) muebles
def piso(i):
    F, h = SLABS[i], SLABS[i + 1] - SLABS[i]
    y, top = F + 1, F + h - 1
    wood, col, cab, app = STYLES[(i - 1) % 9]
    # banda norte: cocina, comedor y sala
    W.kitchen([(2, 3), (3, 3), (4, 3), (5, 3), (6, 3)], y, "south", cab=cab, app=app)
    W.table([(8, 3), (9, 3)], y, wood, col)
    W.chair(8, y, 4, "north", wood, col); W.chair(9, y, 4, "north", wood, col)
    W.put(8, y + 1, 3, B("minecraft:candle", candles=3, lit=True, waterlogged=False))
    W.couch([(13, y, 3), (13, y, 4), (13, y, 5)], "west", col, wood)
    W.rug(11, 3, 12, 5, y, col); W.table([(12, 4)], y, wood, "none")
    W.tv(10, y, 4, "east", wood)
    W.put(10, y, 3, "minecraft:potted_azalea_bush")
    # recámara oeste + baño
    W.cama(["fancy2", "vanilla2", "fancy2", "vanilla2"][i % 4], 2, y, 9, "west", col, wood, stands=False)
    W.put(2, y, 7, W.hc(f"{wood}_nightstand", "east", color="none", waterlogged=False), loot="casa/recamara"); W.put(2, y + 1, 7, W.lamp("white"))
    W.cupboard(2, y, 10, "east", wood, "casa/recamara")
    W.bath((3, 13), (4, 13), y); W.put(2, y, 13, W.rf("white_toilet", "north")); W.put(4, y, 12, W.rf("white_basin", "west"))
    # recámara este + baño o lavandería
    W.cama(["litera", "fancy2", "vanilla2", "litera", "fancy2", "vanilla1", "fancy1", "litera", "vanilla2"][i - 1], 13, y, 8, "east",
           "white" if col != "white" else "gray", wood, stands=False, color2=col)
    W.put(13, y, 7, W.hc(f"{wood}_nightstand", "west", color="none", waterlogged=False), loot="casa/recamara"); W.put(13, y + 1, 7, W.lamp("white"))
    W.cupboard(13, y, 10, "west", wood, "casa/recamara")
    if i % 2:
        W.put(13, y, 12, W.rf(f"{wood}_storage_cabinet", "west", open=False), loot="casa/lavanderia")
        W.put(13, y, 13, W.rf(f"{wood}_storage_cabinet", "west", open=False), loot="casa/bano")
        W.put(11, y, 13, W.rf("white_kitchen_sink", "north"))
    else:
        W.put(11, y, 13, W.rf("white_toilet", "north")); W.put(13, y, 13, W.rf("white_basin", "north"))
        W.put(13, y, 12, B(f"handcrafted:{wood}_cupboard", facing="west", type=2), loot="casa/bano")
    for (x, z) in ((4, 4), (11, 4), (3, 8), (12, 8), (3, 12), (12, 12), (7, 7)):
        W.light(x, top, z)

for i in range(1, 10):
    piso(i)
# planta baja: vestíbulo con buzones, conserjería y bodega
y = 2
for x in (2, 3, 4):
    W.put(x, y, 3, W.rf("birch_mail_box", "south", enabled=False)); W.put(x, y + 1, 3, W.rf("birch_mail_box", "south", enabled=False))
W.couch([(13, y, 3), (13, y, 4)], "west", "gray", "birch"); W.put(13, y, 5, "minecraft:potted_bamboo")
W.put(10, y, 3, "minecraft:potted_azalea_bush"); W.put(5, y, 3, "minecraft:potted_fern")
W.rug(6, 4, 9, 5, y, "gray")
W.desk(2, y, 8, "west", "birch", "gray", pc=True, loot="casa/oficina")
W.put(2, y, 10, W.rf("birch_storage_cabinet", "east", open=False), loot="casa/oficina")
W.put(2, y, 12, W.rf("white_toilet", "east")); W.put(4, y, 13, W.rf("white_basin", "north"))
for z in (8, 9, 10):
    W.put(13, y, z, B("imcraftprof:anaquel_metalico", facing="west"), loot="casa/bodega")
W.put(11, y, 13, B("imcraftprof:cajas_carton", facing="north"), loot="casa/bodega"); W.put(13, y, 13, B("imcraftprof:cajas_carton", facing="north"), loot="casa/bodega")
for (x, z) in ((4, 4), (11, 4), (7, 4), (3, 8), (12, 8), (3, 12), (12, 12), (7, 7)):
    W.light(x, 5, z)

from exterior import decorate
print("relieve, cerca:", decorate(W, trim="smooth_quartz", shutters=False, fence="minecraft:nether_brick_fence", gate="dark_oak_fence_gate", pilaster="minecraft:quartz_pillar[axis=y]"))
W.save("out/metro_deptos_altos.nbt")
seen = walk(W.b, (7, 2, 4))
res = {"vestibulo": (8, 2, 5), "conserjeria": (3, 2, 7), "bodega": (12, 2, 8), "baño PB": (3, 2, 12)}
for i in range(1, 10):
    y = SLABS[i] + 1
    res.update({f"P{i+1} sala": (11, y, 5), f"P{i+1} cocina": (4, y, 4), f"P{i+1} rec1": (3, y, 7), f"P{i+1} rec2": (12, y, 7),
                f"P{i+1} baño": (3, y, 12), f"P{i+1} baño2": (12, y, 12)})
res["azotea"] = (8, 61, 7)
bad = [k for k, p in res.items() if p not in seen]
print("puntos:", len(res), "fallan:", bad)
