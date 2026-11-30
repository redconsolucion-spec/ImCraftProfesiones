from rehacer import Bld, WHITE, AIR
from redeco import B
from caminar import walk

W = Bld("pueblo_dos_aguas")
WOOD = "dark_oak"
TC, DO, QZ = "minecraft:terracotta", "minecraft:dark_oak_planks", "minecraft:smooth_quartz"
WALL = "minecraft:white_terracotta"
for y in range(2, 6):
    for x in range(3, 13):
        for z in range(5, 15):
            if (x, z) == (5, 5) and y <= 3: continue
            W.put(x, y, z, AIR)
for y in range(7, 12):
    W.clear(3, y, 7, 12, y, 14)
W.fill(3, 1, 6, 12, 1, 14, TC); W.fill(3, 1, 5, 4, 1, 5, TC); W.fill(6, 1, 5, 12, 1, 5, TC)
W.fill(3, 6, 7, 12, 6, 14, DO)
# planta baja
W.plan(["..E..#....",
        ".....#....",
        ".....A....",
        ".....A....",
        ".....#....",
        "###.######",
        "..#.......",
        "..D.......",
        "..#.######",
        "..#.....##"], 3, 5, 2, 4, {}, wall=WALL, wood=WOOD)
W.fill(3, 1, 11, 4, 1, 14, QZ)
W.stairs_line([(7, 14), (8, 14), (9, 14), (10, 14)], 2, "east", "minecraft:dark_oak_stairs", WALL)
W.put(11, 6, 14, B("minecraft:dark_oak_stairs", facing="east", half="bottom", shape="straight", waterlogged=False))  # llegada: escalón
for x in range(7, 11): W.put(x, 6, 14, AIR)
# planta alta
W.plan(["....#.....",
        "....#.....",
        "....#.....",
        "....#.....",
        "###D###D##",
        "..D.......",
        "..#.####..",
        "..##    .."], 3, 7, 7, 5, {}, wall=WALL, wood=WOOD)
for x in range(7, 11): W.clear(x, 7, 14, x, 11, 14)
W.fill(3, 6, 12, 4, 6, 14, QZ)

y = 2
W.couch([(3, y, 6), (3, y, 7), (3, y, 8)], "east", "orange", WOOD)
W.rug(4, 6, 4, 8, y, "red"); W.table([(4, 7)], y, WOOD, "none")
W.put(4, y + 1, 7, B("minecraft:candle", candles=3, lit=True, waterlogged=False))
W.tv(7, y, 6, "west", WOOD)
W.put(3, y, 5, W.hc(f"{WOOD}_side_table", "east", color="none", waterlogged=False), loot="casa/sala"); W.put(3, y + 1, 5, W.lamp("orange"))
W.put(3, y, 9, W.hc(f"{WOOD}_side_table", "east", color="none", waterlogged=False), loot="casa/sala"); W.put(3, y + 1, 9, W.lamp("orange"))
W.put(7, y, 5, "handcrafted:terracotta_wide_pot"); W.put(7, y, 9, "minecraft:potted_cactus")
W.kitchen([(12, 5), (12, 6), (12, 7), (12, 8), (12, 9)], y, "west", cab="brown", app="dark")
W.table([(10, 7), (10, 8)], y, WOOD, "red")
for (x, z, f) in ((10, 6, "south"), (10, 9, "north"), (11, 7, "west"), (11, 8, "west")):
    W.chair(x, y, z, f, WOOD, "red")
W.put(10, y + 1, 7, "minecraft:potted_red_tulip")
# lavadero y alacena al fondo
W.put(12, y, 11, W.rf("brown_kitchen_sink", "west")); W.put(12, y, 12, W.rf(f"{WOOD}_storage_cabinet", "west", open=False), loot="casa/lavanderia")
W.put(8, y, 11, B("minecraft:barrel", facing="up", open=False), loot="casa/bodega"); W.put(9, y, 11, B("minecraft:barrel", facing="up", open=False), loot="casa/cocina")
W.put(7, y, 11, "handcrafted:terracotta_wide_pot")
W.bath((3, 13), (3, 14), y); W.put(4, y, 14, W.rf("white_toilet", "north")); W.put(3, y, 11, W.rf("white_basin", "east"))
for (x, z) in ((5, 7), (10, 7), (9, 12), (3, 12)): W.light(x, 5, z)

y = 7
W.cama("vanilla2", 3, y, 9, "west", "red", WOOD, lamp="orange")
W.cupboard(6, y, 7, "west", WOOD, "casa/recamara"); W.cupboard(6, y, 8, "west", WOOD, "casa/recamara")
W.rug(4, 8, 5, 9, y, "orange")
W.bed(12, y, 8, "east", 2, "yellow", WOOD, lamp="white")
W.cupboard(8, y, 9, "east", WOOD, "casa/recamara"); W.cupboard(8, y, 10, "east", WOOD, "casa/recamara")
W.put(8, y, 7, W.hc(f"{WOOD}_desk", "west", color="yellow", waterlogged=False), loot="casa/recamara"); W.put(8, y + 1, 7, W.lamp("yellow"))
W.chair(9, y, 7, "west", WOOD, "yellow"); W.rug(10, 8, 10, 9, y, "yellow")
W.bath((3, 13), (3, 14), y); W.put(4, y, 14, W.rf("white_toilet", "north")); W.put(3, y, 12, W.rf("white_basin", "east"))
W.put(6, y, 13, "minecraft:potted_azalea_bush"); W.put(12, y, 13, "handcrafted:terracotta_wide_pot")
W.put(12, y, 14, W.hc(f"{WOOD}_side_table", "west", color="none", waterlogged=False), loot="casa/sala"); W.put(12, y + 1, 14, W.lamp("white"))
for (x, z) in ((4, 8), (10, 8), (8, 12), (3, 13)): W.light(x, 11, z)

# la maceta del balcón tapaba la puerta: se recorre un lugar
W.put(4, 7, 5, W.get(5, 7, 5)); W.put(5, 7, 5, AIR)
from exterior import decorate
print("relieve, cerca:", decorate(W, trim="stone_brick", shutter="spruce", fence="minecraft:dark_oak_fence", gate="dark_oak_fence_gate", pilaster=None))
W.save("out/pueblo_dos_aguas.nbt")
seen = walk(W.b, (5, 2, 6))
for n, p in {"sala": (4, 2, 9), "cocina": (11, 2, 5), "comedor": (9, 2, 7), "baño": (4, 2, 12), "lavadero": (11, 2, 11),
             "pie escalera": (6, 2, 14), "arriba": (11, 7, 14), "recamara1": (5, 7, 10), "balcon1": (5, 7, 5),
             "recamara2": (10, 7, 10), "balcon2": (10, 7, 5), "baño2": (4, 7, 12), "pasillo": (8, 7, 12)}.items():
    print(f"{n:13}", "OK" if p in seen else "NO LLEGA")
