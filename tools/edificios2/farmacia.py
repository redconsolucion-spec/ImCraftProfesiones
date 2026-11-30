from rehacer import Bld, WHITE, AIR
from redeco import B
from caminar import walk

W = Bld("farmacia")
WOOD = "birch"
QZ = "minecraft:smooth_quartz"
for y in range(2, 6):
    for x in range(2, 14):
        for z in range(3, 14):
            if (x, z) in ((7, 3), (8, 3)) and y <= 3: continue
            W.put(x, y, z, AIR)
W.fill(2, 1, 4, 13, 1, 13, QZ); W.fill(2, 1, 3, 6, 1, 3, QZ); W.fill(9, 1, 3, 13, 1, 3, QZ)
W.plan([".....EE.....",
        "............",
        "............",
        "............",
        "............",
        "............",
        "###D####D###",
        "......#.....",
        "##....#.....",
        "..D...#.....",
        "..#...#....."], 2, 3, 2, 4, {}, wall=WHITE, wood=WOOD)
W.fill(2, 1, 10, 7, 1, 13, "minecraft:polished_diorite"); W.fill(9, 1, 10, 13, 1, 13, "minecraft:smooth_stone")
y = 2
ANA = lambda f: B("imcraftprof:anaquel_metalico", facing=f)
for z in range(4, 9):
    W.put(2, y, z, ANA("east"), loot="edificio/hospital_farmacia"); W.put(13, y, z, ANA("west"), loot="edificio/hospital_farmacia")
for x in (4, 5, 10, 11):
    W.put(x, y, 5, ANA("south"), loot="edificio/hospital_farmacia")
# mostrador con caja y computadora, área de despacho detrás
for x in range(6, 10):
    W.put(x, y, 7, W.hc(f"{WOOD}_counter", "north", counter="birch_planks", type="1"), loot="edificio/hospital_farmacia" if x in (6, 9) else None)
W.put(7, y + 1, 7, W.rf("computer", "north", powered=False)); W.put(8, y + 1, 7, "minecraft:potted_azure_bluet")
W.chair(7, y, 8, "north", WOOD, "green")
# sala de espera junto a la entrada
for x in (3, 4):
    W.chair(x, y, 3, "south", WOOD, "green")
W.chair(11, y, 3, "south", WOOD, "green"); W.chair(12, y, 3, "south", WOOD, "green")
W.put(2, y, 3, "minecraft:potted_bamboo"); W.put(13, y, 3, "minecraft:potted_azalea_bush"); W.put(5, y, 3, "minecraft:potted_fern")
W.rug(7, 4, 8, 6, y, "green")
# consultorio
W.desk(7, y, 11, "east", WOOD, "white", pc=True, loot="casa/consultorio")
W.chair(6, y, 12, "east", WOOD, "white")
W.cama("hospital", 2, y, 10, "west")
W.put(6, y, 13, W.rf("white_basin", "north")); W.put(7, y, 13, W.rf(f"{WOOD}_storage_cabinet", "north", open=False), loot="casa/consultorio")
W.put(4, y, 10, "minecraft:potted_azalea_bush")
# baño
W.put(3, y, 13, W.rf("white_toilet", "north")); W.put(2, y, 12, W.rf("white_basin", "east"))
# almacén
for z in range(10, 14):
    W.put(13, y, z, ANA("west"), loot="edificio/hospital_farmacia")
for x in (11, 12):
    W.put(x, y, 13, ANA("north"), loot="edificio/hospital_farmacia")
W.put(9, y, 13, B("imcraftprof:cajas_carton", facing="north"), loot="casa/oficina"); W.put(9, y, 12, B("imcraftprof:cajas_carton", facing="east"), loot="casa/bodega")
for (x, z) in ((7, 5), (3, 7), (12, 7), (5, 12), (11, 11)):
    W.light(x, 5, z)
from exterior import decorate
print("relieve, cerca:", decorate(W, trim="polished_andesite", shutters=False, fence="minecraft:spruce_fence", gate="spruce_fence_gate", pilaster=None))
W.save("out/farmacia.nbt")
seen = walk(W.b, (7, 2, 4))
for n, p in {"venta": (3, 2, 8), "pasillo": (12, 2, 6), "despacho": (8, 2, 8), "consultorio": (5, 2, 11), "baño": (3, 2, 12),
             "almacen": (11, 2, 11)}.items():
    print(f"{n:12}", "OK" if p in seen else "NO LLEGA")
