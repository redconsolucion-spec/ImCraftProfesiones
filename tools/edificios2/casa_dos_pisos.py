from rehacer import Bld, WHITE, AIR
from redeco import B
from caminar import walk

W = Bld("casa_dos_pisos")
WOOD, COL = "spruce", "brown"
SP, OAK, QZ, DIO = "minecraft:spruce_planks", "minecraft:oak_planks", "minecraft:smooth_quartz", "minecraft:polished_diorite"
# 1) vaciar el interior (sin tocar fachada ni puerta de entrada)
for y in list(range(2, 6)) + list(range(7, 12)):
    for x in range(2, 14):
        for z in range(3, 14):
            if (x, z) in ((5, 3), (6, 3)) and y <= 3:
                continue
            W.put(x, y, z, AIR)
W.fill(2, 1, 4, 13, 1, 13, SP); W.fill(2, 1, 3, 4, 1, 3, SP); W.fill(7, 1, 3, 13, 1, 3, SP)
W.fill(2, 6, 3, 13, 6, 13, SP)
# 2) planta baja (y=2, alto 4)
W.plan(["...EE.#.....",
        "......#.....",
        "......A.....",
        "......A.....",
        "......#.....",
        "......#.....",
        "###.######D#",
        "..#.....#...",
        "..D.....#...",
        "..#.#####...",
        "..#.....#..."], 2, 3, 2, 4, {}, wood=WOOD)
W.fill(9, 1, 3, 13, 1, 8, "supplementaries:checker_block"); W.fill(2, 1, 10, 3, 1, 13, QZ); W.fill(11, 1, 10, 13, 1, 13, DIO)
# escalera de 1 de ancho oculta tras el muro, sube al este por el fondo
W.stairs_line([(6, 13), (7, 13), (8, 13), (9, 13)], 2, "east", "minecraft:spruce_stairs", WHITE)
W.put(10, 6, 13, B("minecraft:spruce_stairs", facing="east", half="bottom", shape="straight", waterlogged=False))  # llegada: escalón, no bloque
for x in range(6, 10):
    W.put(x, 6, 13, AIR)                                  # hueco en la losa: cabeza libre al subir
# 3) planta alta (y=7, alto 5)
W.plan(["......#.....",
        "......#.....",
        "......#.....",
        "......#.....",
        "......#.....",
        "......#.....",
        "###D####D###",
        "..D......D..",
        "..#......#..",
        "..######.#..",
        "..##.....#.."], 2, 3, 7, 5, {}, wood=WOOD)
for x in range(6, 10):
    W.clear(x, 7, 13, x, 11, 13)                          # cubo de la escalera
W.fill(2, 6, 10, 3, 6, 13, QZ)

# ---------------- muebles planta baja
y = 2
W.couch([(2, y, 5), (2, y, 6), (2, y, 7)], "east", "green", WOOD)
W.rug(3, 5, 3, 7, y, "brown"); W.put(4, y, 5, "minecraft:brown_carpet"); W.put(4, y, 7, "minecraft:brown_carpet")
W.table([(4, 6)], y, WOOD, "none"); W.put(4, y + 1, 6, B("minecraft:candle", candles=3, lit=True, waterlogged=False))
W.tv(7, y, 6, "west", WOOD)
W.put(2, y, 4, W.hc(f"{WOOD}_side_table", "east", color="none", waterlogged=False), loot="casa/sala"); W.put(2, y + 1, 4, W.lamp("orange"))
W.put(2, y, 8, W.hc(f"{WOOD}_side_table", "east", color="none", waterlogged=False), loot="casa/sala"); W.put(2, y + 1, 8, W.lamp("orange"))
W.put(2, y, 3, "minecraft:potted_azalea_bush"); W.put(4, y, 3, "handcrafted:terracotta_wide_pot"); W.put(7, y, 3, "minecraft:potted_fern")
W.kitchen([(9, 3), (10, 3), (11, 3), (12, 3), (13, 3)], y, "south", cab="white", app="light")
W.table([(10, 6), (11, 6), (10, 7), (11, 7)], y, WOOD, "white")
for (x, z, f) in ((10, 5, "south"), (11, 5, "south"), (10, 8, "north"), (11, 8, "north")):
    W.chair(x, y, z, f, WOOD, "white")
W.put(10, y + 1, 6, B("minecraft:candle", candles=3, lit=True, waterlogged=False)); W.put(11, y + 1, 7, "minecraft:potted_red_tulip")
W.put(13, y, 8, "minecraft:potted_bamboo")
# estudio (rincón junto a la escalera)
for x in (6, 7, 8):
    W.put(x, y, 10, B("imcraftprof:estanteria_libros", facing="south"), loot="casa/libros")
    W.put(x, y + 1, 10, "minecraft:bookshelf")
W.desk(9, y, 11, "east", WOOD, "brown", pc=True)
# baño
W.bath((2, 12), (2, 13), y)
W.put(3, y, 13, W.rf("white_toilet", "north")); W.put(2, y, 10, W.rf("white_basin", "east"))
W.put(3, y, 10, B(f"handcrafted:{WOOD}_cupboard", facing="south", type=2), loot="casa/bano")
# lavandería / bodega
for z in (11, 12, 13):
    W.put(13, y, z, W.rf(f"{WOOD}_storage_cabinet", "west", open=False), loot="casa/lavanderia")
W.put(11, y, 13, W.rf("white_kitchen_sink", "north")); W.put(11, y, 10, B("minecraft:barrel", facing="up", open=False), loot="casa/bodega")
for (x, z) in ((4, 6), (11, 5), (12, 12), (7, 11), (2, 11)):
    W.light(x, 5, z)

# ---------------- muebles planta alta
y = 7
W.cama("vanilla2", 2, y, 6, "west", "light_blue", WOOD, lamp="white")
W.cupboard(5, y, 3, "south", WOOD, "casa/recamara"); W.cupboard(6, y, 3, "south", WOOD, "casa/recamara")
W.rug(4, 4, 4, 7, y, "light_gray"); W.put(7, y, 8, "minecraft:potted_azalea_bush")
W.put(7, y, 5, W.hc(f"{WOOD}_desk", "east", color="light_blue", waterlogged=False), loot="casa/recamara")
W.put(7, y + 1, 5, W.lamp("white"))
W.chair(6, y, 5, "east", WOOD, "light_blue")
W.cama("litera", 13, y, 5, "east", "green", WOOD, lamp="yellow", color2="lime")
W.cupboard(9, y, 3, "east", WOOD, "casa/recamara"); W.cupboard(9, y, 4, "east", WOOD, "casa/recamara")
W.desk(12, y, 3, "north", WOOD, "green", pc=True)
W.rug(11, 5, 11, 6, y, "green"); W.put(9, y, 8, "minecraft:potted_fern")
W.bath((2, 12), (2, 13), y)
W.put(3, y, 13, W.rf("white_toilet", "north")); W.put(2, y, 10, W.rf("white_basin", "east"))
W.put(9, y, 11, W.hc(f"{WOOD}_side_table", "north", color="none", waterlogged=False), loot="casa/sala"); W.put(9, y + 1, 11, W.lamp("white"))
W.put(6, y, 11, "minecraft:potted_bamboo"); W.rug(6, 10, 8, 10, y, "brown")
W.desk(13, y, 12, "east", WOOD, "gray", pc=True)
W.put(12, y, 13, "minecraft:bookshelf"); W.put(13, y, 13, "minecraft:bookshelf")
W.put(13, y, 10, "minecraft:potted_fern")
for (x, z) in ((4, 5), (11, 5), (7, 10), (2, 11), (12, 11)):
    W.light(x, 11, z)

from exterior import decorate
print("relieve, cerca:", decorate(W, trim="smooth_sandstone", shutter="dark_oak", fence="minecraft:spruce_fence", gate="spruce_fence_gate", pilaster=None))
W.save("out/casa_dos_pisos.nbt")
seen = walk(W.b, (5, 2, 4))
for nombre, p in {"sala": (3, 2, 4), "cocina": (12, 2, 4), "comedor": (12, 2, 8), "estudio": (7, 2, 11), "baño": (3, 2, 11),
                  "lavanderia": (12, 2, 12), "pie escalera": (5, 2, 13), "arriba": (10, 7, 13), "recamara1": (4, 7, 8),
                  "recamara2": (10, 7, 8), "baño2": (3, 7, 10), "estudio2": (12, 7, 10), "pasillo2": (7, 7, 11)}.items():
    print(f"{nombre:13}", "OK" if p in seen else "NO LLEGA")
