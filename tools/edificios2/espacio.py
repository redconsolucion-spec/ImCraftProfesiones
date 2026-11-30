"""Piezas de espacio público para el catálogo (pueblo / ciudad / metrópoli).
Convención del catálogo: suelo en y=0, guarnición z=0 y banqueta z=1 al frente; las piezas de centro llevan banqueta
en los cuatro lados. Se guardan como .nbt de estructura (para el mod) y .schem (para WorldEdit)."""
import math, random, sys, copy
from nbtlib import List, Int, Compound, String
from redeco import load, save, B, nm

TEMPLATE = "/home/claude/jars/x_imc333/data/imcraftprof/structures/catalogo/tiendita.nbt"
FLORES = ["minecraft:poppy", "minecraft:dandelion", "minecraft:oxeye_daisy", "minecraft:allium", "minecraft:azure_bluet",
          "minecraft:cornflower", "minecraft:red_tulip", "minecraft:orange_tulip", "minecraft:pink_tulip"]


class Pieza:
    def __init__(self, name, W, L, seed=None):
        self.name, self.W, self.L = name, W, L
        self.b, self.e = {}, {}
        self.rng = random.Random(seed or name)

    def put(self, x, y, z, st, loot=None):
        if 0 <= x < self.W and 0 <= z < self.L and y >= 0:
            self.b[(x, y, z)] = st
            if loot: self.e[(x, y, z)] = Compound({"LootTable": String("imcraftprof:" + loot)})

    def get(self, x, y, z):
        return self.b.get((x, y, z))

    def fill(self, x1, y1, z1, x2, y2, z2, st):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.put(x, y, z, st)

    # ---------- suelo y banquetas
    def suelo(self, st="minecraft:grass_block[snowy=false]"):
        self.fill(0, 0, 0, self.W - 1, 0, self.L - 1, st)

    def banqueta(self, lados="n"):
        W, L = self.W, self.L
        for x in range(W):
            for z in range(L):
                lado = ("n" if z <= 1 else "") + ("s" if z >= L - 2 else "") + ("w" if x <= 1 else "") + ("e" if x >= W - 2 else "")
                if not any(c in lados for c in lado): continue
                borde = (z == 0 and "n" in lados) or (z == L - 1 and "s" in lados) or (x == 0 and "w" in lados) or (x == W - 1 and "e" in lados)
                self.put(x, 0, z, "minecraft:stone_bricks" if borde else "minecraft:smooth_stone")
        # postes de farol como en el catálogo
        for (x, z) in ((0, 0), (W - 1, 0)) + (((0, L - 1), (W - 1, L - 1)) if "s" in lados else ()):
            for y in (1, 2, 3): self.put(x, y, z, "minecraft:dark_oak_fence[north=false,east=false,south=false,west=false,waterlogged=false]")
            self.put(x, 4, z, "minecraft:lantern[hanging=false,waterlogged=false]")

    # ---------- mobiliario urbano
    def arbol(self, x, z, kind="oak", h=5, r=2):
        if any(self.get(x, y, z) for y in range(1, h + 1)): return
        for y in range(1, h + 1): self.put(x, y, z, B(f"minecraft:{kind}_log", axis="y"))
        for y in range(h - 2, h + 2):
            rr = r if y < h else r - 1
            for dx in range(-rr, rr + 1):
                for dz in range(-rr, rr + 1):
                    if dx * dx + dz * dz <= rr * rr + 1 and not self.get(x + dx, y, z + dz):
                        self.put(x + dx, y, z + dz, B(f"minecraft:{kind}_leaves", persistent=True, distance=7, waterlogged=False))

    def laurel(self, x, z):
        """Laurel de la India podado (copa redonda y densa, típico de plaza)."""
        if any(self.get(x, y, z) for y in range(1, 4)): return
        for y in range(1, 4): self.put(x, y, z, B("minecraft:dark_oak_log", axis="y"))
        for y in range(3, 7):
            r = {3: 2, 4: 3, 5: 3, 6: 2}[y]
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    if dx * dx + dz * dz <= r * r and not self.get(x + dx, y, z + dz):
                        self.put(x + dx, y, z + dz, B("minecraft:jungle_leaves", persistent=True, distance=7, waterlogged=False))

    def jacaranda(self, x, z):
        self.arbol(x, z, "cherry", 5, 3)

    def banca(self, x, z, facing, n=3, along="x", color="green", wood="spruce"):
        sh = ["right", "middle", "left"] if n == 3 else (["right", "left"] if n == 2 else ["single"])
        for i in range(n):
            bx, bz = (x + i, z) if along == "x" else (x, z + i)
            self.put(bx, 1, bz, B(f"handcrafted:{wood}_bench", facing=facing, shape=sh[i], color=color, waterlogged=False))

    def farol(self, x, z):
        self.put(x, 1, z, B("simplylight:lamp_post", position="bottom"))
        self.put(x, 2, z, B("simplylight:lamp_post", position="middle"))
        self.put(x, 3, z, B("simplylight:lamp_post", position="top"))

    def farol_colonial(self, x, z):
        self.put(x, 1, z, "minecraft:polished_blackstone_wall[east=none,north=none,south=none,west=none,up=true,waterlogged=false]")
        for y in (2, 3): self.put(x, y, z, "minecraft:dark_oak_fence[north=false,east=false,south=false,west=false,waterlogged=false]")
        self.put(x, 4, z, "minecraft:lantern[hanging=false,waterlogged=false]")

    def bote(self, x, z):
        self.put(x, 1, z, "minecraft:composter[level=0]")

    def jardinera(self, x1, z1, x2, z2, borde="minecraft:stone_brick_slab[type=bottom,waterlogged=false]", flores=True):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if x in (x1, x2) or z in (z1, z2):
                    self.put(x, 1, z, borde)
                else:
                    self.put(x, 0, z, "minecraft:grass_block[snowy=false]")
                    if flores and self.rng.random() < .45 and not self.get(x, 1, z):
                        self.put(x, 1, z, self.rng.choice(FLORES))

    def fuente(self, cx, cz, r=4, alta=True, mat="minecraft:smooth_quartz", agua_z=True):
        """Fuente circular: pileta con borde de losa, plato central y chorro."""
        for x in range(cx - r - 1, cx + r + 2):
            for z in range(cz - r - 1, cz + r + 2):
                d = math.hypot(x - cx, z - cz)
                if d <= r - .5:
                    self.put(x, 0, z, "minecraft:water[level=0]")
                elif d <= r + .6:
                    self.put(x, 0, z, mat)
                    self.put(x, 1, z, mat.replace("minecraft:", "minecraft:") + "_slab[type=bottom,waterlogged=false]" if "slab" not in mat else mat)
        if alta:
            for y in (0, 1): self.put(cx, y, cz, "minecraft:chiseled_quartz_block")
            self.put(cx, 2, cz, "minecraft:quartz_pillar[axis=y]")
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                self.put(cx + dx, 2, cz + dz, B("minecraft:smooth_quartz_slab", type="top", waterlogged=False))
            self.put(cx, 3, cz, B("minecraft:water_cauldron", level=3))

    # ---------- guardar
    def save(self, outdir):
        S = load(TEMPLATE)
        H = max(p[1] for p in self.b) + 1
        S["f"]["size"] = List[Int]([Int(self.W), Int(H), Int(self.L)])
        S["f"]["entities"] = List[Compound]([])
        S["blocks"] = dict(self.b); S["bes"] = dict(self.e)
        save(S, f"{outdir}/{self.name}.nbt")
        return (self.W, H, self.L)


# ====================================================================== piezas
def parque_chico(name="parque_chico", variante=0):
    """16x16: sendero en cruz o diagonal, bancas, faroles, árboles y flores (pueblo/ciudad)."""
    P = Pieza(name, 16, 16, name)
    P.suelo(); P.banqueta("n")
    if variante == 0:
        for i in range(2, 16):
            for d in (7, 8):
                P.put(d, 0, i, "minecraft:dirt_path");
                if i >= 2: P.put(i, 0, d + 2, "minecraft:dirt_path") if 1 <= i <= 14 else None
        P.banca(10, 5, "west", along="z"); P.banca(5, 13, "north", n=3); P.banca(3, 7, "south", n=2)
        P.farol(9, 13); P.farol(6, 6)
        for (x, z) in ((3, 4), (12, 4), (3, 14), (13, 14)): P.arbol(x, z, P.rng.choice(["oak", "birch"]), 5, 2)
    else:
        for i in range(2, 16):
            P.put(i, 0, i, "minecraft:dirt_path"); P.put(i - 1 if i > 2 else i, 0, i, "minecraft:dirt_path")
        P.jardinera(9, 3, 13, 7); P.jardinera(2, 9, 6, 13)
        P.banca(9, 10, "west", along="z"); P.banca(4, 4, "south", n=2)
        P.farol(8, 7); P.jacaranda(12, 12); P.jacaranda(3, 3)
    for _ in range(40):
        x, z = P.rng.randint(1, 14), P.rng.randint(3, 14)
        if P.get(x, 0, z) == "minecraft:grass_block[snowy=false]" and not P.get(x, 1, z):
            P.put(x, 1, z, P.rng.choice(FLORES + ["minecraft:grass"] * 4))
    P.bote(7, 3)
    return P


def plazuela_fuente(name="plazuela_fuente"):
    """16x16 empedrada con fuente al centro (ciudad)."""
    P = Pieza(name, 16, 16, name)
    P.suelo("minecraft:polished_andesite"); P.banqueta("n")
    for x in range(1, 15):
        for z in range(2, 15):
            if (x + z) % 4 == 0: P.put(x, 0, z, "minecraft:smooth_stone")
    P.fuente(8, 9, r=3)
    for (x, z, f, al) in ((3, 4, "south", "x"), (10, 15, "north", "x"), (1, 7, "east", "z"), (14, 8, "west", "z")):
        P.banca(x, z, f, n=3, along=al)
    for (x, z) in ((2, 2), (13, 2), (2, 14), (13, 14)): P.jardinera(x - 1, z - 1, x + 1, z + 1, flores=False); P.laurel(x, z)
    for (x, z) in ((4, 9), (12, 9)): P.farol_colonial(x, z)
    return P


def kiosco(P, cx, cz, r=5):
    """Kiosco de plaza: base de piedra elevada, escaleras en los 4 lados (llegada con escalón), columnas,
    barandal de herrería y techo de cobre en cúpula."""
    base = "minecraft:stone_bricks"
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            d = math.hypot(x - cx, z - cz)
            if d <= r + .3:
                P.put(x, 0, z, base); P.put(x, 1, z, base)
                P.put(x, 2, z, "minecraft:polished_andesite" if (x + z) % 2 else "minecraft:polished_diorite")
    # escaleras: escalón abajo (y=1) y llegada en escalón (y=2), 3 de ancho en cada lado
    for f, (dx, dz) in (("south", (0, -1)), ("north", (0, 1)), ("east", (-1, 0)), ("west", (1, 0))):
        for k in (-1, 0, 1):
            ex, ez = (cx + k, cz + dz * (r + 1)) if dz else (cx + dx * (r + 1), cz + k)
            ix, iz = (cx + k, cz + dz * r) if dz else (cx + dx * r, cz + k)
            P.put(ex, 1, ez, B("minecraft:stone_brick_stairs", facing=f, half="bottom", shape="straight", waterlogged=False))
            P.put(ex, 2, ez, "minecraft:air")
            P.put(ix, 2, iz, B("minecraft:stone_brick_stairs", facing=f, half="bottom", shape="straight", waterlogged=False))
    # barandal en el borde, menos en las escaleras
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            d = math.hypot(x - cx, z - cz)
            if r - .7 <= d <= r + .3 and abs(x - cx) > 1 and abs(z - cz) > 1:
                P.put(x, 3, z, "minecraft:iron_bars[east=true,north=true,south=true,west=true,waterlogged=false]")
    # columnas
    cols = [(round(cx + (r - 1) * math.cos(a)), round(cz + (r - 1) * math.sin(a))) for a in [i * math.pi / 4 + math.pi / 8 for i in range(8)]]
    for (x, z) in cols:
        for y in range(3, 7): P.put(x, y, z, "minecraft:deepslate_tile_wall[east=none,north=none,south=none,west=none,up=true,waterlogged=false]")
    # techo de cobre (cúpula escalonada) con remate
    for y, rr in ((7, r + .6), (8, r - 1.2), (9, r - 2.6), (10, 1.2)):
        for x in range(cx - r - 1, cx + r + 2):
            for z in range(cz - r - 1, cz + r + 2):
                d = math.hypot(x - cx, z - cz)
                if d <= rr:
                    edge = d > rr - 1.1
                    P.put(x, y, z, "minecraft:waxed_oxidized_cut_copper_slab[type=bottom,waterlogged=false]" if edge and y == 7
                          else "minecraft:waxed_oxidized_cut_copper")
    P.put(cx, 11, cz, "minecraft:lantern[hanging=false,waterlogged=false]")
    P.put(cx, 12, cz, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    for (x, z) in cols[::2]:
        P.put((x + cx) // 2, 6, (z + cz) // 2, "minecraft:lantern[hanging=true,waterlogged=false]")
    P.put(cx, 6, cz, "minecraft:lantern[hanging=true,waterlogged=false]")


def plaza_kiosco(name="plaza_kiosco"):
    """32x32: plaza de armas con kiosco al centro, andadores en cruz y diagonales, jardineras con laureles,
    bancas mirando al kiosco, faroles coloniales y cuatro fuentecitas (núcleo de pueblo/ciudad)."""
    P = Pieza(name, 32, 32, name)
    P.suelo("minecraft:polished_andesite"); P.banqueta("nswe")
    c = 15.5
    for x in range(2, 30):
        for z in range(2, 30):
            if (x * 7 + z * 3) % 11 == 0: P.put(x, 0, z, "minecraft:smooth_stone")
    # jardineras en los 4 cuadrantes (triangulares hacia las diagonales)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        for i in range(3, 12):
            for j in range(3, 12):
                if abs(i - j) <= 2: continue          # andador diagonal
                x = int(c + sx * (i + .5)); z = int(c + sz * (j + .5))
                if not (2 <= x <= 29 and 2 <= z <= 29): continue
                if max(i, j) == 11 or min(i, j) == 3 or abs(i - j) == 3:
                    P.put(x, 1, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")
                else:
                    P.put(x, 0, z, "minecraft:grass_block[snowy=false]")
                    if P.rng.random() < .35: P.put(x, 1, z, P.rng.choice(FLORES))
        for (i, j) in ((8, 5), (5, 8), (9, 9) if False else (10, 6)):
            P.laurel(int(c + sx * (i + .5)), int(c + sz * (j + .5)))
    kiosco(P, 16, 16, r=5)
    # bancas mirando al kiosco y faroles en el anillo
    for (x, z, f, al) in ((14, 8, "south", "x"), (15, 23, "north", "x"), (8, 15, "east", "z"), (23, 14, "west", "z")):
        P.banca(x if al == "x" else x, z, f, n=3, along=al)
    for (x, z) in ((10, 10), (21, 10), (10, 21), (21, 21), (16, 4), (16, 27), (4, 16), (27, 16)):
        P.farol_colonial(x, z)
    for (x, z) in ((6, 6), (25, 6), (6, 25), (25, 25)):
        P.fuente(x, z, r=2, alta=False)
    for (x, z) in ((12, 4), (19, 27)): P.bote(x, z)
    return P


def parque_grande(name="parque_grande"):
    """32x32: seto perimetral, senderos en cruz, fuente al centro, juegos infantiles, estanque y arboleda (ciudad)."""
    P = Pieza(name, 32, 32, name)
    P.suelo(); P.banqueta("nswe")
    m = 16
    for i in range(2, 30):
        for d in (-1, 0, 1):
            P.put(i, 0, m + d, "minecraft:dirt_path"); P.put(m + d, 0, i, "minecraft:dirt_path")
    for i in range(2, 30):
        for (x, z) in ((i, 2), (i, 29), (2, i), (29, i)):
            if abs(i - m) > 2: P.put(x, 1, z, B("minecraft:azalea_leaves", persistent=True, distance=7, waterlogged=False))
    for x in range(m - 5, m + 6):
        for z in range(m - 5, m + 6):
            if math.hypot(x - m, z - m) <= 5.3: P.put(x, 0, z, "minecraft:polished_andesite")
    P.fuente(m, m, r=3)
    # juegos: arenero con resbaladilla y columpio
    P.fill(20, 0, 20, 27, 0, 27, "minecraft:sand")
    P.fill(22, 1, 22, 22, 3, 22, "minecraft:red_concrete"); P.fill(22, 1, 24, 22, 3, 24, "minecraft:red_concrete")
    P.fill(22, 4, 22, 22, 4, 24, "minecraft:red_concrete")
    for i in range(3): P.put(23 + i, 3 - i, 23, B("minecraft:smooth_quartz_stairs", facing="west", half="bottom", shape="straight", waterlogged=False))
    for z in (21, 26):
        for y in (1, 2, 3): P.put(26, y, z, "minecraft:iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]")
    for z in range(21, 27): P.put(26, 4, z, "minecraft:iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]")
    for z in (23, 24): P.put(26, 3, z, "minecraft:chain[axis=y,waterlogged=false]"); P.put(26, 2, z, B("minecraft:spruce_slab", type="top", waterlogged=False))
    P.banca(20, 18, "south", n=3)
    # estanque con muelle
    for x in range(4, 14):
        for z in range(19, 28):
            if ((x - 9) / 5) ** 2 + ((z - 23.5) / 4.5) ** 2 <= 1:
                P.put(x, 0, z, "minecraft:water[level=0]")
                if P.rng.random() < .1: P.put(x, 1, z, "minecraft:lily_pad")
    for x in range(9, 15): P.put(x, 0, 23, "minecraft:spruce_planks"); P.b.pop((x, 1, 23), None)
    # bancas, faroles, arboleda
    for (x, z, f, al) in ((10, 12, "east", "z"), (21, 10, "west", "z"), (12, 21, "north", "x")):
        P.banca(x, z, f, n=3, along=al)
    for (x, z) in ((12, 12), (20, 12), (12, 20), (20, 20), (16, 6), (6, 16), (26, 16), (16, 26)): P.farol(x, z)
    for _ in range(60):
        x, z = P.rng.randint(4, 27), P.rng.randint(4, 27)
        if abs(x - m) <= 3 or abs(z - m) <= 3: continue
        if all(P.get(x + dx, 0, z + dz) == "minecraft:grass_block[snowy=false]" and not P.get(x + dx, 1, z + dz)
               for dx in range(-2, 3) for dz in range(-2, 3)):
            P.arbol(x, z, P.rng.choice(["oak", "birch", "cherry", "oak", "spruce"]), P.rng.randint(4, 6), 2)
    for _ in range(140):
        x, z = P.rng.randint(3, 28), P.rng.randint(3, 28)
        if P.get(x, 0, z) == "minecraft:grass_block[snowy=false]" and not P.get(x, 1, z):
            P.put(x, 1, z, P.rng.choice(FLORES + ["minecraft:grass"] * 5))
    for (x, z) in ((14, 4), (4, 14), (27, 18)): P.bote(x, z)
    return P


def bandera(P, x, z, h=22):
    """Asta monumental con bandera tricolor de lana (sin escudo)."""
    for y in range(1, h + 1): P.put(x, y, z, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]" if y > 3 else "minecraft:polished_andesite")
    P.put(x, h + 1, z, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    cols = ["green"] * 4 + ["white"] * 4 + ["red"] * 4
    for i, col in enumerate(cols):
        for y in range(h - 6, h + 1):
            P.put(x + 1 + i, y, z, f"minecraft:{col}_wool")


def zocalo(name="zocalo"):
    """48x48: gran plaza cívica empedrada (metrópoli) con asta monumental al centro, cuatro fuentes,
    jardineras perimetrales con laureles y faroles."""
    P = Pieza(name, 48, 48, name)
    P.suelo("minecraft:polished_andesite"); P.banqueta("nswe")
    for x in range(2, 46):
        for z in range(2, 46):
            if (x % 6 == 0) or (z % 6 == 0): P.put(x, 0, z, "minecraft:smooth_stone")
    for x in range(20, 28):
        for z in range(20, 28):
            if math.hypot(x - 23.5, z - 23.5) <= 3.6: P.put(x, 1, z, "minecraft:polished_andesite")
    bandera(P, 23, 23)
    for (x, z) in ((11, 11), (36, 11), (11, 36), (36, 36)): P.fuente(x, z, r=3)
    for i in range(4, 44, 8):
        for (x, z) in ((i, 3), (i, 44), (3, i), (44, i)):
            P.jardinera(x - 1, z - 1, x + 1, z + 1, flores=False); P.laurel(x, z)
    for i in range(8, 44, 8):
        for (x, z) in ((i, 7), (i, 40), (7, i), (40, i)): P.farol_colonial(x, z)
    for (x, z, f, al) in ((20, 16, "south", "x"), (26, 31, "north", "x"), (16, 26, "east", "z"), (31, 20, "west", "z")):
        P.banca(x, z, f, n=3, along=al, color="black")
    return P


def malla(P, x, y, z, ax):
    P.put(x, y, z, B("imcraftprof:malla_ciclonica", north=str(ax == "z").lower(), south=str(ax == "z").lower(),
                     east=str(ax == "x").lower(), west=str(ax == "x").lower()))


def cancha_basquet(name="cancha_basquet"):
    """16x32 (2 lotes): cancha de concreto con líneas, tableros y malla ciclónica (ciudad/pueblo)."""
    P = Pieza(name, 16, 32, name)
    P.suelo("minecraft:light_gray_concrete"); P.banqueta("n")
    for x in range(2, 14):
        for z in range(4, 30):
            P.put(x, 0, z, "minecraft:cyan_terracotta" if (3 <= x <= 12 and 5 <= z <= 28) else "minecraft:light_gray_concrete")
    for x in range(3, 13):
        for z in (5, 16, 28): P.put(x, 0, z, "minecraft:white_concrete")
    for z in range(5, 29):
        for x in (3, 12): P.put(x, 0, z, "minecraft:white_concrete")
    for x in range(5, 11):
        for z in (9, 24): P.put(x, 0, z, "minecraft:white_concrete")
    for z, f, dz in ((5, "south", 1), (28, "north", -1)):
        for y in range(1, 5): P.put(7, y, z - dz, "minecraft:iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]")
        for x in (6, 7, 8):
            for y in (5, 6): P.put(x, y, z - dz, "minecraft:white_stained_glass_pane[east=true,north=false,south=false,west=true,waterlogged=false]")
        P.put(7, 5, z, B("minecraft:tripwire_hook", facing=f, attached=False, powered=False))
    for z in range(3, 31):
        for y in (1, 2): malla(P, 1, y, z, "z"); malla(P, 14, y, z, "z")
    for x in range(1, 15):
        if x in (7, 8): continue
        for y in (1, 2): malla(P, x, y, 3, "x"); malla(P, x, y, 30, "x")
    P.banca(2, 2, "south", n=3, color="blue"); P.banca(11, 2, "south", n=3, color="blue")
    P.farol(1, 2); P.farol(14, 2)
    return P


def cancha_futbol(name="cancha_futbol"):
    """32x32: cancha de pasto con porterías, gradas y malla (ciudad/metrópoli)."""
    P = Pieza(name, 32, 32, name)
    P.suelo(); P.banqueta("n")
    for x in range(3, 29):
        for z in range(5, 30):
            if (z // 2) % 2: P.put(x, 0, z, "minecraft:moss_block")
    for x in range(3, 29):
        for z in (5, 17, 29): P.put(x, 0, z, "minecraft:white_concrete")
    for z in range(5, 30):
        for x in (3, 28): P.put(x, 0, z, "minecraft:white_concrete")
    for a in range(0, 360, 15):
        P.put(16 + round(3 * math.cos(math.radians(a))), 0, 17 + round(3 * math.sin(math.radians(a))), "minecraft:white_concrete")
    for z, dz in ((5, 0), (29, 0)):
        for x in range(13, 20):
            P.put(x, 3, z, "minecraft:white_concrete_powder" if False else "minecraft:quartz_block")
        for y in (1, 2): P.put(13, y, z, "minecraft:quartz_block"); P.put(19, y, z, "minecraft:quartz_block")
    # gradas a un lado
    for k in range(3):
        for z in range(7, 28):
            P.put(29 + k, k, z, "minecraft:smooth_stone"); P.put(29 + k, k + 1, z, B("minecraft:smooth_stone_slab", type="bottom", waterlogged=False))
    for z in range(3, 31):
        for y in (1, 2): malla(P, 2, y, z, "z")
    for x in range(2, 29):
        if x in (15, 16): continue
        for y in (1, 2): malla(P, x, y, 3, "x"); malla(P, x, y, 31 if False else 30, "x")
    P.farol(1, 2); P.farol(30, 2)
    return P


PIEZAS = [parque_chico("parque_chico", 0), parque_chico("parque_chico_b", 1), plazuela_fuente(), plaza_kiosco(),
          parque_grande(), zocalo(), cancha_basquet(), cancha_futbol()]

if __name__ == "__main__":
    import os
    os.makedirs("out_esp", exist_ok=True)
    for P in PIEZAS:
        print(P.name, P.save("out_esp"))
