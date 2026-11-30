"""Edificios emblemáticos y grandes (metrópoli / ciudad).
1) Se arma el cascarón exterior a mano (fachada, pisos, ventanas, torres, cúpulas, pórticos, escalinatas).
2) Se guarda como .nbt de cascarón y se pasa por el generador de interiores (comercio.py) con un perfil.
Las piezas abiertas (estadio, glorieta) se arman completas aquí."""
import math, os, sys
from redeco import B, nm, save, load
from espacio import Pieza, FLORES, bandera

SHELLS = "out_shells"
os.makedirs(SHELLS, exist_ok=True)

STAIR = lambda mat, f, half="bottom": B(f"minecraft:{mat}_stairs", facing=f, half=half, shape="straight", waterlogged=False)
SLAB = lambda mat, t="bottom": B(f"minecraft:{mat}_slab", type=t, waterlogged=False)
OPPD = {"north": "south", "south": "north", "east": "west", "west": "east"}


class Obra(Pieza):
    # ---------- volúmenes
    def caja(self, x1, z1, x2, z2, y1, y2, mat):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                for z in (z1, z2): self.put(x, y, z, mat)
            for z in range(z1, z2 + 1):
                for x in (x1, x2): self.put(x, y, z, mat)

    def losa(self, x1, z1, x2, z2, y, mat):
        self.fill(x1, y, z1, x2, y, z2, mat)

    def edificio(self, x1, z1, x2, z2, niveles, top, muro, piso, techo=None, esquina=None):
        """Caja con losas: niveles = alturas de pie de cada piso; la losa va en nivel-1; techo en 'top'."""
        self.caja(x1, z1, x2, z2, 1, top, muro)
        for lv in niveles:
            self.losa(x1 + 1, z1 + 1, x2 - 1, z2 - 1, lv - 1, piso)
        self.losa(x1, z1, x2, z2, top, techo or muro)
        if esquina:
            for (x, z) in ((x1, z1), (x1, z2), (x2, z1), (x2, z2)):
                for y in range(1, top + 1): self.put(x, y, z, esquina)

    def ventanas(self, x1, z1, x2, z2, filas, cada=3, ancho=1, vidrio="minecraft:glass", lados="nsew", saltar=()):
        """Corta ventanas en los muros perimetrales. filas: lista de (y_inicio, alto)."""
        def corta(x, z):
            for (y0, h) in filas:
                for y in range(y0, y0 + h): self.put(x, y, z, vidrio)
        if "n" in lados or "s" in lados:
            for x in range(x1 + 2, x2 - 1):
                if (x - x1 - 2) % cada < ancho and x not in saltar:
                    if "n" in lados: corta(x, z1)
                    if "s" in lados: corta(x, z2)
        if "w" in lados or "e" in lados:
            for z in range(z1 + 2, z2 - 1):
                if (z - z1 - 2) % cada < ancho:
                    if "w" in lados: corta(x1, z)
                    if "e" in lados: corta(x2, z)

    def puerta(self, x, y, z, facing, wood="dark_oak", hinge="left", escalon=True, mat_esc="stone_brick"):
        """Puerta en el muro; 'facing' = hacia afuera. Con escalón exterior si el piso está un bloque arriba."""
        self.put(x, y, z, B(f"minecraft:{wood}_door", facing=OPPD[facing], half="lower", hinge=hinge, open=False, powered=False))
        self.put(x, y + 1, z, B(f"minecraft:{wood}_door", facing=OPPD[facing], half="upper", hinge=hinge, open=False, powered=False))
        dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[facing]
        if escalon and y >= 2:
            self.put(x + dx, y - 1, z + dz, STAIR(mat_esc, OPPD[facing]))

    def puerta_doble(self, x, y, z, facing, wood="dark_oak", **kw):
        ax = (1, 0) if facing in ("north", "south") else (0, 1)
        self.puerta(x, y, z, facing, wood, "left", **kw)
        self.puerta(x + ax[0], y, z + ax[1], facing, wood, "right", **kw)

    def escalinata(self, x1, x2, z_pie, y_alto, facing="south", mat="stone_brick"):
        """Escalinata de frente (sube en dirección 'facing') desde el suelo hasta y_alto (pie), llegada con escalón."""
        dz = 1 if facing == "south" else -1
        n = y_alto - 1
        for k in range(n):
            z = z_pie + dz * k
            for x in range(x1, x2 + 1):
                for y in range(1, 1 + k): self.put(x, y, z, f"minecraft:{mat}s" if mat.endswith("brick") else f"minecraft:{mat}")
                self.put(x, 1 + k, z, STAIR(mat, facing))
        return z_pie + dz * n

    def columnas(self, xs, z, y1, y2, mat="minecraft:quartz_pillar[axis=y]", capitel="minecraft:chiseled_quartz_block"):
        for x in xs:
            for y in range(y1, y2): self.put(x, y, z, mat)
            self.put(x, y2, z, capitel)

    def fronton(self, x1, x2, z, y0, mat="minecraft:smooth_quartz", stair="smooth_quartz", fondo=1):
        """Frontón triangular sobre un pórtico (frente hacia -z si fondo=1 crece hacia +z)."""
        w = x2 - x1
        for k in range(0, w // 2 + 1):
            for x in range(x1 + k, x2 - k + 1):
                for d in range(fondo):
                    self.put(x, y0 + k, z + d, mat)
            if x1 + k <= x2 - k:
                self.put(x1 + k, y0 + k, z - 1, STAIR(stair, "east"))
                self.put(x2 - k, y0 + k, z - 1, STAIR(stair, "west"))

    def cupula(self, cx, cz, r, y0, mat="minecraft:waxed_oxidized_cut_copper", tambor=2, mat_tambor="minecraft:smooth_quartz", linterna=True):
        for y in range(y0, y0 + tambor):
            for x in range(cx - r, cx + r + 1):
                for z in range(cz - r, cz + r + 1):
                    if r - .8 <= math.hypot(x - cx, z - cz) <= r + .3:
                        self.put(x, y, z, mat_tambor if (x + z) % 3 else "minecraft:glass")
        base = y0 + tambor
        for k in range(r + 1):
            rr = math.sqrt(max(0, r * r - k * k))
            for x in range(cx - r, cx + r + 1):
                for z in range(cz - r, cz + r + 1):
                    d = math.hypot(x - cx, z - cz)
                    if rr - 1.2 <= d <= rr + .3: self.put(x, base + k, z, mat)
        if linterna:
            t = base + r + 1
            for y in (t, t + 1): self.put(cx, y, cz, "minecraft:glass")
            self.put(cx, t + 2, cz, mat)
            self.put(cx, t + 3, cz, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")

    def torre(self, x1, z1, x2, z2, y1, y2, mat, remate="piramide", mat_techo="deepslate_tile", campana=True):
        self.caja(x1, z1, x2, z2, y1, y2, mat)
        # vanos del campanario (arcos) en los últimos 4 bloques
        cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
        for y in range(y2 - 3, y2):
            for (x, z) in ((cx, z1), (cx, z2), (x1, cz), (x2, cz)):
                self.put(x, y, z, "minecraft:air")
        if campana: self.put(cx, y2 - 1, cz, "minecraft:bell[attachment=ceiling,facing=north,powered=false]"); self.put(cx, y2, cz, mat)
        self.losa(x1, z1, x2, z2, y2, mat)
        if remate == "piramide":
            w = x2 - x1
            for k in range(0, w // 2 + 1):
                for x in range(x1 + k, x2 - k + 1):
                    for z in range(z1 + k, z2 - k + 1):
                        edge = x in (x1 + k, x2 - k) or z in (z1 + k, z2 - k)
                        if edge: self.put(x, y2 + 1 + k, z, f"minecraft:{mat_techo}s" if not mat_techo.endswith("tile") else f"minecraft:{mat_techo}s")
            self.put(cx, y2 + 2 + w // 2, cz, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
        elif remate == "cupula":
            self.cupula(cx, cz, (x2 - x1) // 2, y2 + 1, tambor=1)

    def pretil(self, x1, z1, x2, z2, y, mat):
        for x in range(x1, x2 + 1):
            for z in (z1, z2): self.put(x, y, z, mat)
        for z in range(z1, z2 + 1):
            for x in (x1, x2): self.put(x, y, z, mat)

    def reloj(self, x, y, z, facing="north"):
        """Carátula de reloj: bloque claro con manecillas (varas) — decorativo."""
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                self.put(x + dx, y + dy, z, "minecraft:smooth_quartz")
        self.put(x, y, z, "minecraft:black_concrete")

    def guardar_cascaron(self):
        self.save(SHELLS)
        return f"{SHELLS}/{self.name}.nbt"


# ====================================================================== cascarones
def catedral():
    O = Obra("catedral", 48, 48)
    O.suelo("minecraft:polished_andesite"); O.banqueta("nswe")
    x1, z1, x2, z2 = 6, 8, 41, 44
    # atrio elevado y escalinata
    O.fill(4, 1, 4, 43, 1, 46, "minecraft:stone_bricks")
    for x in range(14, 34): O.put(x, 1, 3, STAIR("stone_brick", "south"))
    for x in range(4, 44):
        for z in (4,):
            if not 14 <= x <= 33: O.put(x, 2, z, "minecraft:stone_brick_wall[east=low,north=none,south=none,west=low,up=true,waterlogged=false]")
    O.edificio(x1, z1, x2, z2, [3], 18, "minecraft:smooth_sandstone", "minecraft:polished_andesite", "minecraft:smooth_sandstone",
               esquina="minecraft:cut_sandstone")
    O.pretil(x1, z1, x2, z2, 19, "minecraft:cut_sandstone")
    for x in range(x1, x2 + 1, 2):
        for z in (z1, z2): O.put(x, 20, z, "minecraft:cut_sandstone")
    O.ventanas(x1, z1, x2, z2, [(6, 8)], cada=5, ancho=2, vidrio="minecraft:yellow_stained_glass", lados="we")
    O.ventanas(x1, z1, x2, z2, [(6, 8)], cada=6, ancho=2, vidrio="minecraft:light_blue_stained_glass", lados="s")
    # fachada: torres campanario, rosetón y portada
    O.torre(x1, z1 - 2, x1 + 7, z1 + 5, 1, 30, "minecraft:cut_sandstone", "piramide", "deepslate_tile")
    O.torre(x2 - 7, z1 - 2, x2, z1 + 5, 1, 30, "minecraft:cut_sandstone", "piramide", "deepslate_tile")
    for x in range(x1 + 8, x2 - 7):
        for y in range(1, 22): O.put(x, y, z1 - 1, "minecraft:smooth_sandstone")
    O.fronton(x1 + 8, x2 - 8, z1 - 1, 22, "minecraft:smooth_sandstone", "smooth_sandstone")
    for x in range(x1 + 8, x2 - 7):
        for y in range(1, 22):
            if math.hypot(x - 23.5, y - 14) <= 4: O.put(x, y, z1 - 1, "minecraft:purple_stained_glass" if (x + y) % 2 else "minecraft:red_stained_glass")
            if math.hypot(x - 23.5, y - 14) <= 4.6 and math.hypot(x - 23.5, y - 14) > 4: O.put(x, y, z1 - 1, "minecraft:chiseled_sandstone")
    for y in range(3, 8):
        for x in range(21, 27): O.put(x, y, z1, "minecraft:air"); O.put(x, y, z1 - 1, "minecraft:air")
    for x in range(21, 27): O.put(x, 8, z1 - 1, "minecraft:chiseled_sandstone")
    O.puerta_doble(23, 3, z1 - 1, "north", "dark_oak")
    for x in (21, 22, 25, 26):
        for y in (3, 4, 5, 6, 7): O.put(x, y, z1 - 1, "minecraft:cut_sandstone")
    for x in range(21, 27):
        for y in (5, 6, 7):
            if x in (23, 24): O.put(x, y, z1 - 1, "minecraft:cut_sandstone")
    # torres abiertas hacia la nave
    for (tx1, tx2) in ((x1 + 2, x1 + 5), (x2 - 5, x2 - 2)):
        for x in range(tx1, tx2 + 1):
            for y in range(3, 7): O.put(x, y, z1 + 5, "minecraft:air")
    # cúpula sobre el crucero
    O.cupula(24, 32, 6, 19, tambor=3)
    # puerta lateral
    O.puerta(x2, 3, 36, "east", "dark_oak")
    O.fill(x2 + 1, 1, 35, x2 + 1, 2, 37, "minecraft:stone_bricks")
    # jardines del atrio
    for (x, z) in ((3, 20), (44, 20), (3, 34), (44, 34)): O.laurel(x, z)
    return O


def palacio_gobierno():
    O = Obra("palacio_gobierno", 48, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 4, 6, 43, 29
    niveles = [2, 8, 14]
    O.edificio(x1, z1, x2, z2, niveles, 19, "minecraft:red_terracotta", "minecraft:polished_andesite", "minecraft:smooth_stone",
               esquina="minecraft:smooth_quartz")
    for lv in niveles:
        O.ventanas(x1, z1, x2, z2, [(lv + 1, 3)], cada=4, ancho=2, vidrio="minecraft:glass_pane[east=true,north=false,south=false,west=true,waterlogged=false]", lados="ns", saltar=range(22, 26))
        O.ventanas(x1, z1, x2, z2, [(lv + 1, 3)], cada=4, ancho=1, vidrio="minecraft:glass_pane[east=false,north=true,south=true,west=false,waterlogged=false]", lados="we")
    # portales (arcada) al frente
    for x in range(x1, x2 + 1):
        O.put(x, 0, z1 - 2, "minecraft:polished_andesite"); O.put(x, 0, z1 - 1, "minecraft:polished_andesite")
        O.put(x, 7, z1 - 2, "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]"); O.put(x, 7, z1 - 1, "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]")
        if (x - x1) % 4 == 0:
            for y in range(1, 7): O.put(x, y, z1 - 2, "minecraft:quartz_pillar[axis=y]")
        else:
            O.put(x, 6, z1 - 2, STAIR("smooth_quartz", "east" if (x - x1) % 4 == 1 else "west", "top") if (x - x1) % 4 != 2 else "minecraft:smooth_quartz")
    # balcón central con barandal y puerta, reloj y asta
    O.puerta_doble(23, 2, z1, "north", "dark_oak")
    for x in range(21, 27):
        O.put(x, 7, z1 - 1, "minecraft:smooth_quartz")
        O.put(x, 8, z1 - 2, "minecraft:iron_bars[east=true,north=false,south=false,west=true,waterlogged=false]")
    O.puerta_doble(23, 8, z1, "north", "dark_oak", escalon=False)
    O.torre(20, z1 - 1, 27, z1 + 5, 19, 26, "minecraft:smooth_quartz", "cupula", campana=True)
    O.reloj(23, 23, z1 - 2)
    for y in range(20, 30): O.put(31, y, z1 + 2, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]")
    for i, col in enumerate(["green"] * 3 + ["white"] * 3 + ["red"] * 3):
        for y in range(25, 30): O.put(32 + i, y, z1 + 2, f"minecraft:{col}_wool")
    return O


def museo():
    O = Obra("museo", 48, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 4, 9, 43, 29
    O.fill(2, 1, 4, 45, 1, 30, "minecraft:smooth_stone")         # basamento
    O.edificio(x1, z1, x2, z2, [3, 10], 16, "minecraft:smooth_quartz", "minecraft:polished_diorite", "minecraft:smooth_quartz",
               esquina="minecraft:quartz_bricks")
    O.ventanas(x1, z1, x2, z2, [(4, 4), (11, 3)], cada=5, ancho=1, vidrio="minecraft:glass", lados="we")
    O.ventanas(x1, z1, x2, z2, [(11, 3)], cada=5, ancho=1, vidrio="minecraft:glass", lados="s")
    # pórtico de columnas y frontón
    O.fill(10, 1, 4, 37, 2, 8, "minecraft:smooth_stone")
    O.escalinata(10, 37, 2, 3, "south", "smooth_stone") if False else None
    for x in range(10, 38): O.put(x, 1, 3, STAIR("stone_brick", "south")); O.put(x, 2, 4, STAIR("stone_brick", "south"))
    O.columnas(range(11, 37, 3), 5, 3, 13)
    O.losa(10, 4, 37, 8, 14, "minecraft:smooth_quartz")
    O.fronton(10, 37, 5, 15, "minecraft:smooth_quartz", "smooth_quartz", fondo=4)
    O.puerta_doble(23, 3, z1, "north", "birch", escalon=False)
    O.puerta_doble(16, 3, z1, "north", "birch", escalon=False)
    O.puerta_doble(30, 3, z1, "north", "birch", escalon=False)
    # tragaluz
    for x in range(14, 34):
        for z in range(14, 25):
            if (x + z) % 2 == 0: O.put(x, 16, z, "minecraft:glass")
    return O


def teatro():
    O = Obra("teatro", 32, 48)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 3, 6, 28, 45
    O.edificio(x1, z1, x2, z2, [2], 15, "minecraft:bricks", "minecraft:dark_oak_planks", "minecraft:deepslate_tiles", esquina="minecraft:smooth_quartz")
    # fachada con marquesina iluminada y nombre
    for x in range(x1, x2 + 1):
        for y in range(1, 16): O.put(x, y, z1, "minecraft:smooth_quartz" if (x - x1) % 5 else "minecraft:quartz_pillar[axis=y]")
    for x in range(x1 + 2, x2 - 1):
        for y in (3, 4): O.put(x, y, z1, "minecraft:glass")
        for y in (9, 10, 11): O.put(x, y, z1, "minecraft:light_blue_stained_glass" if x % 3 else "minecraft:smooth_quartz")
    for x in range(x1 + 1, x2):
        O.put(x, 6, z1 - 1, "minecraft:smooth_quartz_slab[type=top,waterlogged=false]"); O.put(x, 6, z1 - 2, "minecraft:smooth_quartz_slab[type=top,waterlogged=false]")
        O.put(x, 7, z1 - 2, "simplylight:illuminant_yellow_block_on" if x % 2 else "simplylight:illuminant_red_block_on")
    for x in (12, 14, 17, 19):
        O.puerta(x, 2, z1, "north", "crimson", "left" if x % 2 == 0 else "right")
    O.fronton(x1, x2, z1, 16, "minecraft:smooth_quartz", "smooth_quartz")
    O.ventanas(x1, z1, x2, z2, [(5, 2)], cada=6, ancho=1, vidrio="minecraft:glass", lados="we")
    # caja escénica más alta al fondo
    O.caja(x1, z2 - 10, x2, z2, 15, 22, "minecraft:bricks"); O.losa(x1, z2 - 10, x2, z2, 22, "minecraft:deepslate_tiles")
    O.puerta(x2, 2, z2 - 3, "east", "spruce")
    return O


def cine():
    O = Obra("cine", 32, 16)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 2, 3, 29, 14
    O.edificio(x1, z1, x2, z2, [2], 10, "minecraft:gray_concrete", "minecraft:black_carpet" if False else "minecraft:red_terracotta", "minecraft:black_concrete")
    for x in range(x1, x2 + 1):
        for y in range(1, 11): O.put(x, y, z1, "minecraft:black_concrete" if y > 6 else "minecraft:gray_concrete")
    for x in range(x1 + 1, x2):
        O.put(x, 6, z1 - 1, "minecraft:smooth_quartz_slab[type=top,waterlogged=false]")
        O.put(x, 7, z1 - 1, "simplylight:illuminant_yellow_block_on" if x % 2 else "simplylight:illuminant_block_on")
    for x in range(8, 24):
        for y in (2, 3, 4):
            if x not in (14, 15, 16, 17): O.put(x, y, z1, "minecraft:glass")
    for x in (14, 15, 16, 17): O.puerta(x, 2, z1, "north", "dark_oak", "left" if x % 2 == 0 else "right")
    return O


def parroquia():
    O = Obra("parroquia", 32, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 6, 8, 25, 29
    O.fill(4, 1, 4, 27, 1, 30, "minecraft:stone_bricks")
    for x in range(12, 20): O.put(x, 1, 3, STAIR("stone_brick", "south"))
    O.edificio(x1, z1, x2, z2, [2 + 1], 12, "minecraft:white_terracotta", "minecraft:polished_andesite", "minecraft:white_terracotta",
               esquina="minecraft:orange_terracotta")
    for k in range(0, 6):
        for z in range(z1, z2 + 1):
            O.put(x1 + 1 + k, 13 + k, z, STAIR("brick", "east")); O.put(x2 - 1 - k, 13 + k, z, STAIR("brick", "west"))
            for x in range(x1 + 2 + k, x2 - 1 - k): O.put(x, 13 + k, z, "minecraft:bricks") if k == 5 else None
    for k in range(0, 6):
        for x in range(x1 + 2 + k, x2 - 1 - k):
            for z in range(z1, z2 + 1): O.put(x, 13 + k, z, "minecraft:bricks")
        for x in range(x1 + 1 + k, x2 - k):
            O.put(x, 13 + k, z1, "minecraft:white_terracotta"); O.put(x, 13 + k, z2, "minecraft:white_terracotta")
    O.ventanas(x1, z1, x2, z2, [(5, 5)], cada=4, ancho=1, vidrio="minecraft:yellow_stained_glass", lados="we")
    O.torre(x2 - 5, z1 - 2, x2 + 1, z1 + 4, 1, 22, "minecraft:white_terracotta", "cupula")
    O.puerta_doble(14, 3, z1, "north", "dark_oak")
    for y in range(3, 7):
        O.put(13, y, z1 - 1, "minecraft:orange_terracotta"); O.put(17, y, z1 - 1, "minecraft:orange_terracotta")
    for x in range(13, 18): O.put(x, 7, z1 - 1, "minecraft:orange_terracotta")
    for y in range(9, 12):
        for x in (15, 16): O.put(x, y, z1, "minecraft:light_blue_stained_glass")
    O.laurel(3, 12); O.laurel(28, 26)
    return O


def palacio_municipal():
    O = Obra("palacio_municipal", 32, 16)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 2, 5, 29, 14
    O.edificio(x1, z1, x2, z2, [2, 8], 13, "minecraft:white_terracotta", "minecraft:polished_andesite", "minecraft:white_terracotta",
               esquina="minecraft:light_gray_terracotta")
    for lv in (2, 8):
        O.ventanas(x1, z1, x2, z2, [(lv + 1, 3)], cada=4, ancho=1, vidrio="minecraft:glass_pane[east=true,north=false,south=false,west=true,waterlogged=false]", lados="ns", saltar=(15, 16))
    for x in range(x1, x2 + 1):
        O.put(x, 0, 3, "minecraft:polished_andesite"); O.put(x, 0, 4, "minecraft:polished_andesite")
        O.put(x, 7, 3, SLAB("smooth_stone")); O.put(x, 7, 4, SLAB("smooth_stone"))
        if (x - x1) % 3 == 0:
            for y in range(1, 7): O.put(x, y, 3, "minecraft:stone_brick_wall[east=none,north=none,south=none,west=none,up=true,waterlogged=false]")
    O.puerta_doble(15, 2, z1, "north", "dark_oak")
    O.puerta_doble(15, 8, z1, "north", "dark_oak", escalon=False)
    for x in range(13, 19): O.put(x, 8, 4, "minecraft:iron_bars[east=true,north=false,south=false,west=true,waterlogged=false]")
    O.fronton(12, 19, z1, 14, "minecraft:white_terracotta", "smooth_quartz")
    O.reloj(15, 16, z1 - 1)
    return O


def centro_comercial():
    O = Obra("centro_comercial", 48, 48)
    O.suelo("minecraft:polished_andesite"); O.banqueta("nswe")
    x1, z1, x2, z2 = 4, 5, 43, 42
    niveles = [2, 8, 14]
    O.edificio(x1, z1, x2, z2, niveles, 19, "minecraft:white_concrete", "minecraft:polished_diorite", "minecraft:light_gray_concrete",
               esquina="minecraft:gray_concrete")
    for lv in niveles:
        O.ventanas(x1, z1, x2, z2, [(lv, 4)], cada=1, ancho=1, vidrio="minecraft:light_blue_stained_glass", lados="n")
        O.ventanas(x1, z1, x2, z2, [(lv + 1, 2)], cada=4, ancho=2, vidrio="minecraft:glass", lados="we")
    for lv in niveles[1:]:
        for x in range(x1, x2 + 1): O.put(x, lv - 1, z1, "minecraft:gray_concrete")
    for x in (20, 21, 26, 27): O.puerta(x, 2, z1, "north", "birch", "left" if x % 2 == 0 else "right")
    O.puerta_doble(23, 2, z2, "south", "birch")
    # letrero y marquesina
    for x in range(x1 + 2, x2 - 1):
        O.put(x, 7, z1 - 1, "minecraft:smooth_quartz_slab[type=top,waterlogged=false]")
    for x in range(14, 34): O.put(x, 20, z1, "simplylight:illuminant_light_blue_block_on")
    O.pretil(x1, z1, x2, z2, 20, "minecraft:light_gray_concrete")
    return O


def mercado_abastos():
    O = Obra("mercado_abastos", 48, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 3, 4, 44, 30
    O.edificio(x1, z1, x2, z2, [2], 9, "minecraft:bricks", "minecraft:polished_andesite", "imcraftprof:lamina_galvanizada")
    for x in range(x1, x2 + 1):
        if (x - x1) % 6 in (2, 3, 4):
            for y in range(4, 8): O.put(x, y, z1, "minecraft:iron_bars[east=true,north=false,south=false,west=true,waterlogged=false]"); O.put(x, y, z2, "minecraft:iron_bars[east=true,north=false,south=false,west=true,waterlogged=false]")
    for z in range(z1 + 2, z2 - 1, 6):
        for y in range(4, 8):
            for zz in (z, z + 1, z + 2): O.put(x1, y, zz, "minecraft:iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]"); O.put(x2, y, zz, "minecraft:iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]")
    # techo de lámina en dientes de sierra
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            k = (z - z1) % 6
            O.put(x, 10 + min(k, 3), z, "imcraftprof:lamina_galvanizada" if k < 4 else "minecraft:glass")
    for x in (10, 11, 23, 24, 36, 37): O.puerta(x, 2, z1, "north", "spruce", "left" if x % 2 == 0 else "right")
    for x in (23, 24): O.puerta(x, 2, z2, "south", "spruce", "left" if x % 2 == 0 else "right")
    for x in range(x1 + 1, x2):
        O.put(x, 0, z1 - 1, "minecraft:polished_andesite")
        O.put(x, 6, z1 - 1, "imcraftprof:lamina_roja_losa")
    return O


def hotel_lujo():
    O = Obra("hotel_lujo", 32, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("nswe")
    x1, z1, x2, z2 = 6, 6, 25, 25
    niveles = [2] + list(range(8, 8 + 5 * 11, 5))
    top = niveles[-1] + 4
    O.edificio(x1, z1, x2, z2, niveles, top, "minecraft:smooth_sandstone", "minecraft:polished_andesite", "minecraft:smooth_stone",
               esquina="minecraft:cut_sandstone")
    for lv in niveles:
        O.ventanas(x1, z1, x2, z2, [(lv + 1, 2)], cada=3, ancho=2, vidrio="minecraft:light_blue_stained_glass")
    O.ventanas(x1, z1, x2, z2, [(2, 4)], cada=1, ancho=1, vidrio="minecraft:glass", lados="n", saltar=(14, 15, 16, 17))
    for x in (15, 16): O.puerta(x, 2, z1, "north", "birch", "left" if x == 15 else "right")
    for x in range(x1 - 2, x2 + 3):
        for z in (z1 - 1, z1 - 2, z1 - 3):
            O.put(x, 7, z, "minecraft:smooth_quartz_slab[type=top,waterlogged=false]") if 12 <= x <= 19 else None
    for x in (12, 19):
        for y in range(1, 7): O.put(x, y, z1 - 3, "minecraft:quartz_pillar[axis=y]")
    # azotea: alberca, camastros y pretil de vidrio
    O.pretil(x1, z1, x2, z2, top + 1, "minecraft:glass")
    for x in range(x1 + 2, x2 - 1):
        for z in range(z1 + 2, z1 + 11):
            borde = x in (x1 + 2, x2 - 2) or z in (z1 + 2, z1 + 10)
            O.put(x, top + 1, z, "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]" if borde else "minecraft:water[level=0]")
    for x in range(x1 + 3, x2 - 2, 3):
        O.put(x, top + 1, z1 + 13, B("handcrafted:birch_bench", facing="north", shape="single", color="white", waterlogged=False))
    for (x, z) in ((x1 + 2, z2 - 2), (x2 - 2, z2 - 2)): O.put(x, top + 1, z, "minecraft:potted_bamboo")
    return O, top


def terminal_autobuses():
    O = Obra("terminal_autobuses", 48, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 3, 4, 44, 18
    O.edificio(x1, z1, x2, z2, [2], 9, "minecraft:light_gray_concrete", "minecraft:polished_diorite", "minecraft:white_concrete")
    O.ventanas(x1, z1, x2, z2, [(2, 5)], cada=1, ancho=1, vidrio="minecraft:light_blue_stained_glass", lados="n", saltar=(22, 23, 24, 25))
    O.ventanas(x1, z1, x2, z2, [(3, 4)], cada=3, ancho=2, vidrio="minecraft:glass", lados="s", saltar=range(0, 0))
    for x in range(22, 26): O.puerta(x, 2, z1, "north", "birch", "left" if x % 2 == 0 else "right")
    # andenes techados atrás
    for x in range(x1, x2 + 1):
        for z in range(z2 + 1, 31):
            O.put(x, 0, z, "minecraft:gray_concrete" if z > z2 + 3 else "minecraft:smooth_stone")
            O.put(x, 1, z, "minecraft:air")
        O.put(x, 1, z2 + 3, SLAB("smooth_stone")) if x % 7 else None
        for z in range(z2 + 1, z2 + 9): O.put(x, 8, z, "minecraft:light_gray_concrete")
    for x in range(x1, x2 + 1, 7):
        for y in range(1, 8): O.put(x, y, z2 + 8, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]")
    for x in range(x1 + 3, x2, 7):
        for z in range(z2 + 4, 31): O.put(x, 0, z, "minecraft:yellow_concrete") if (z - z2) % 2 == 0 else None
    for x in (8, 9, 38, 39): O.puerta(x, 2, z2, "south", "birch", "left" if x % 2 == 0 else "right")
    return O


def estacion_tren():
    O = Obra("estacion_tren", 64, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("n")
    x1, z1, x2, z2 = 4, 4, 59, 15
    O.edificio(x1, z1, x2, z2, [2], 12, "minecraft:red_terracotta", "minecraft:polished_andesite", "minecraft:red_terracotta", esquina="minecraft:smooth_quartz")
    O.ventanas(x1, z1, x2, z2, [(3, 5)], cada=4, ancho=2, vidrio="minecraft:glass", lados="ns", saltar=range(29, 35))
    O.torre(28, z1 - 2, 35, z1 + 4, 1, 24, "minecraft:smooth_quartz", "cupula")
    O.reloj(31, 20, z1 - 3)
    for x in (30, 31, 32, 33): O.puerta(x, 2, z1, "north", "dark_oak", "left" if x % 2 == 0 else "right")
    # andenes con vías y cubierta en arco
    for x in range(0, 64):
        for z in range(16, 32):
            O.put(x, 0, z, "minecraft:smooth_stone" if z in range(16, 19) or z in range(25, 27) else "minecraft:gravel")
        for zr in (21, 29):
            O.put(x, 1, zr, B("minecraft:rail", shape="east_west", waterlogged=False))
        O.put(x, 1, 18, SLAB("smooth_stone")) if False else None
    for x in range(2, 62):
        for z in range(16, 31):
            y = 14 - int(((z - 23.5) / 7.5) ** 2 * 6)
            O.put(x, y, z, "minecraft:glass" if x % 4 else "minecraft:iron_block")
    for x in (10, 11, 52, 53): O.puerta(x, 2, z2, "south", "dark_oak", "left" if x % 2 == 0 else "right")
    for x in range(2, 62, 8):
        for z in (16, 30):
            for y in range(1, 14 - int(((z - 23.5) / 7.5) ** 2 * 6)): O.put(x, y, z, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]")
    return O


def torre_mirador():
    O = Obra("torre_mirador", 32, 32)
    O.suelo("minecraft:polished_andesite"); O.banqueta("nswe")
    x1, z1, x2, z2 = 9, 8, 22, 22
    niveles = [2] + list(range(8, 8 + 6 * 14, 6))
    top = niveles[-1] + 5
    O.edificio(x1, z1, x2, z2, niveles, top, "minecraft:light_gray_concrete", "minecraft:polished_andesite", "minecraft:gray_concrete",
               esquina="minecraft:smooth_quartz")
    for lv in niveles:
        O.ventanas(x1, z1, x2, z2, [(lv, 5)], cada=2, ancho=1, vidrio="minecraft:cyan_stained_glass")
    for lv in niveles[1:]:
        for x in range(x1, x2 + 1):
            for z in (z1, z2): O.put(x, lv - 1, z, "minecraft:smooth_quartz")
        for z in range(z1, z2 + 1):
            for x in (x1, x2): O.put(x, lv - 1, z, "minecraft:smooth_quartz")
    for x in (15, 16): O.puerta(x, 2, z1, "north", "birch", "left" if x == 15 else "right")
    # mirador: último piso todo de vidrio con terraza perimetral y aguja
    t = niveles[-1]
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z in (z1, z2):
                for y in range(t, t + 5): O.put(x, y, z, "minecraft:glass")
    for x in range(x1 - 2, x2 + 3):
        for z in range(z1 - 2, z2 + 3):
            if not (x1 <= x <= x2 and z1 <= z <= z2):
                O.put(x, t - 1, z, "minecraft:smooth_quartz")
                if x in (x1 - 2, x2 + 2) or z in (z1 - 2, z2 + 2):
                    O.put(x, t, z, "minecraft:glass_pane[east=true,north=true,south=true,west=true,waterlogged=false]")
    for y in range(top + 1, top + 18): O.put(15, y, 15, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]")
    O.put(15, top + 18, 15, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    O.put(15, top + 12, 15, "minecraft:redstone_lamp[lit=true]") if False else None
    return O


# ====================================================================== piezas abiertas
def estadio():
    O = Obra("estadio", 64, 64)
    O.suelo("minecraft:polished_andesite"); O.banqueta("nswe")
    cx, cz, a, b = 31.5, 31.5, 28, 28
    for x in range(64):
        for z in range(64):
            e = ((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2
            if e <= 1:
                O.put(x, 0, z, "minecraft:grass_block[snowy=false]" if (z // 3) % 2 else "minecraft:moss_block")
            elif e <= 1.18:
                O.put(x, 0, z, "minecraft:red_terracotta")             # pista
    # líneas de la cancha
    for x in range(20, 44):
        for z in (14, 32, 49): O.put(x, 0, z, "minecraft:white_concrete")
    for z in range(14, 50):
        for x in (20, 43): O.put(x, 0, z, "minecraft:white_concrete")
    for zz, dz in ((14, 0), (49, 0)):
        for x in range(28, 36): O.put(x, 3, zz, "minecraft:quartz_block")
        for y in (1, 2): O.put(28, y, zz, "minecraft:quartz_block"); O.put(35, y, zz, "minecraft:quartz_block")
    # gradas en anillo (sube hacia afuera) con pasillos radiales
    for x in range(64):
        for z in range(64):
            e = math.sqrt(((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2)
            if 1.2 <= e:
                k = int((e - 1.2) / 0.075)
                if k > 11: continue
                ang = math.degrees(math.atan2(z - cz, x - cx)) % 45
                if ang < 4: continue                                  # pasillo
                for y in range(1, k + 1): O.put(x, y, z, "minecraft:smooth_stone")
                O.put(x, k + 1, z, SLAB("smooth_stone") if k % 2 else B("minecraft:red_concrete") if False else SLAB("smooth_stone"))
                if k % 3 == 1: O.put(x, k + 1, z, B("handcrafted:oak_bench", facing="north", shape="single", color="red", waterlogged=False)) if False else None
    # muro exterior con entradas y torres de luz
    for x in range(64):
        for z in range(64):
            e = math.sqrt(((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2)
            if 2.0 <= e <= 2.12 and 2 <= x <= 61 and 2 <= z <= 61:
                ang = math.degrees(math.atan2(z - cz, x - cx)) % 90
                h = 13
                for y in range(1, h): O.put(x, y, z, "minecraft:white_concrete" if not (40 < ang < 50 and y < 4) else "minecraft:air")
    for (x, z) in ((10, 10), (53, 10), (10, 53), (53, 53)):
        for y in range(1, 22): O.put(x, y, z, "minecraft:iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]")
        for dx in (-1, 0, 1):
            for dy in (0, 1): O.put(x + dx, 22 + dy, z, "simplylight:illuminant_block_on")
    return O


def glorieta():
    O = Obra("glorieta_monumento", 32, 32)
    O.suelo("minecraft:grass_block[snowy=false]"); O.banqueta("nswe")
    c = 15.5
    for x in range(32):
        for z in range(32):
            d = math.hypot(x - c, z - c)
            if d <= 13.5 and d > 12: O.put(x, 0, z, "minecraft:polished_andesite")
            if d <= 6.5: O.put(x, 0, z, "minecraft:polished_andesite")
            if 9 <= d <= 11 and O.rng.random() < .5: O.put(x, 1, z, O.rng.choice(FLORES))
    # basamento escalonado y columna con remate (monumento original)
    for k, r in enumerate((5, 4, 3)):
        for x in range(32):
            for z in range(32):
                if max(abs(x - c), abs(z - c)) <= r: O.put(x, 1 + k, z, "minecraft:smooth_quartz" if k < 2 else "minecraft:quartz_bricks")
    for y in range(4, 26):
        for x in (15, 16):
            for z in (15, 16): O.put(x, y, z, "minecraft:quartz_pillar[axis=y]" if y % 6 else "minecraft:chiseled_quartz_block")
    for x in range(14, 18):
        for z in range(14, 18): O.put(x, 26, z, "minecraft:gold_block" if (x in (15, 16) and z in (15, 16)) else "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]")
    for y in (27, 28): O.put(15, y, 15, "minecraft:gold_block"); O.put(16, y, 16, "minecraft:gold_block")
    O.put(15, 29, 16, "minecraft:gold_block"); O.put(16, 29, 15, "minecraft:gold_block"); O.put(15, 30, 15, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    for (x, z) in ((10, 10), (21, 10), (10, 21), (21, 21)): O.farol_colonial(x, z)
    for (x, z) in ((4, 4), (27, 4), (4, 27), (27, 27)): O.laurel(x, z)
    return O


# ====================================================================== variante: centro de cuarentena caído
def estadio_cuarentena():
    """El estadio convertido en centro de cuarentena militar y luego tomado por los zombies:
    carpas en la cancha (dormitorio, triage, mando), helipuerto, perímetro de costales y concertina,
    puesto de control en el acceso, torres de vigilancia; brecha en la defensa, sangre, cuerpos y equipo abandonado."""
    O = estadio()
    O.name = "estadio_cuarentena"
    r = O.rng
    cx, cz = 31.5, 31.5
    H = "horror_element_mod:"
    dirs = ["north", "south", "east", "west"]
    def campo(x, z): return ((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2 <= 1
    def libre(x, z): return not O.get(x, 1, z)
    # cancha desgastada: tierra y lodo donde estuvo el campamento
    for x in range(64):
        for z in range(64):
            if campo(x, z) and r.random() < .35:
                O.put(x, 0, z, r.choice(["minecraft:coarse_dirt", "minecraft:dirt", "minecraft:mud", "minecraft:rooted_dirt"]))
    # helipuerto al centro
    for x in range(25, 39):
        for z in range(25, 39):
            d = math.hypot(x - cx, z - cz)
            if d <= 6.5: O.put(x, 0, z, "minecraft:gray_concrete")
            if 5.5 <= d <= 6.5: O.put(x, 0, z, "minecraft:yellow_concrete")
    for z in range(28, 36):
        O.put(29, 0, z, "minecraft:white_concrete"); O.put(34, 0, z, "minecraft:white_concrete")
    for x in range(29, 35): O.put(x, 0, 31, "minecraft:white_concrete")

    def carpa(x0, z0, largo=7, lona="green", tipo="dormitorio", caida=False):
        """Carpa militar de 5 de ancho: lona a dos aguas, fondo cerrado, entrada con faldón al norte."""
        for z in range(z0, z0 + largo):
            for x in range(x0, x0 + 5): O.put(x, 0, z, f"minecraft:{lona}_carpet" if False else O.get(x, 0, z) or "minecraft:dirt")
            if caida and z > z0 + largo // 2:
                for x in range(x0, x0 + 5): O.put(x, 1, z, f"minecraft:{lona}_carpet")
                continue
            O.put(x0, 1, z, f"minecraft:{lona}_wool"); O.put(x0 + 4, 1, z, f"minecraft:{lona}_wool")
            O.put(x0 + 1, 2, z, f"minecraft:{lona}_wool"); O.put(x0 + 3, 2, z, f"minecraft:{lona}_wool")
            O.put(x0 + 2, 3, z, f"minecraft:{lona}_wool")
            O.put(x0, 2, z, f"minecraft:{lona}_carpet"); O.put(x0 + 4, 2, z, f"minecraft:{lona}_carpet")
            O.put(x0 + 1, 3, z, f"minecraft:{lona}_carpet"); O.put(x0 + 3, 3, z, f"minecraft:{lona}_carpet")
        zb = z0 + largo - 1
        if not caida:
            for x in range(x0 + 1, x0 + 4): O.put(x, 1, zb, f"minecraft:{lona}_wool")
            O.put(x0 + 2, 2, zb, f"minecraft:{lona}_wool")
            O.put(x0 + 1, 2, z0, f"minecraft:{lona}_wool"); O.put(x0 + 3, 2, z0, f"minecraft:{lona}_wool")
            O.put(x0 + 2, 2, z0 + 2, "horror_element_mod:redlanternchain" if r.random() < .5 else "minecraft:lantern[hanging=true,waterlogged=false]")
        # interior
        for z in range(z0 + 1, zb):
            if caida and z > z0 + largo // 2: break
            if tipo == "dormitorio":
                if z % 2 == 0:
                    O.put(x0 + 1, 1, z, "minecraft:green_bed[facing=east,part=foot,occupied=false]") if False else None
                    O.put(x0 + 1, 1, z, B(H + "hospital_bed", facing="east") if r.random() < .3 else "minecraft:green_carpet")
                    O.put(x0 + 3, 1, z, B("imcraftprof:caja_militar", facing="west", open=str(r.random() < .5).lower()), loot="edificio/reten")
            elif tipo == "triage":
                O.put(x0 + 1, 1, z, B(H + "hospital_bed", facing="east"))
                if z % 2: O.put(x0 + 3, 1, z, B("refurbished_furniture:oak_storage_cabinet", facing="west", hinge="left", open=True), loot="edificio/hospital")
            elif tipo == "mando":
                if z == z0 + 2:
                    O.put(x0 + 2, 1, z, B("handcrafted:spruce_table", shape="single", color="green", waterlogged=False))
                    O.put(x0 + 2, 2, z, B("refurbished_furniture:computer", facing="north", powered=False))
                elif z == z0 + 4:
                    O.put(x0 + 1, 1, z, B("imcraftprof:taquilla_militar", facing="east", half="lower", open=False), loot="edificio/policia_armeria")
                    O.put(x0 + 3, 1, z, B("imcraftprof:caja_municion", facing="west", open=True), loot="edificio/policia_armeria")
        # sangre y cuerpos
        if r.random() < .6:
            O.put(x0 + 2, 1, z0 + r.randint(1, largo - 2), B(H + r.choice(["blood_1", "blood_3", "blood_5", "blood_7", "blood_9"]), facing=r.choice(dirs)))
        if caida or r.random() < .35:
            O.put(x0 + 2, 1, z0 + 1, B(H + r.choice(["marine_body", "hazzmat_body", "rotten_body", "scientist_body", "human_remains"]), facing=r.choice(dirs)))

    # carpas: llenar el óvalo en hileras (5x7 con pasillo de 2), sin tocar el helipuerto
    k = 0; ocupado = set()
    for z0 in range(9, 52, 9):
        for x0 in range(13, 47, 7):
            cells = {(x, z) for x in range(x0 - 1, x0 + 6) for z in range(z0 - 1, z0 + 8)}
            if not all(campo(x, z) for x in (x0, x0 + 4) for z in (z0, z0 + 6)): continue
            if any(math.hypot(x - cx, z - cz) < 8 for (x, z) in cells): continue
            if cells & ocupado: continue
            ocupado |= cells
            tipo = "triage" if k in (2, 3) else ("mando" if k == 6 else "dormitorio")
            lona = "white" if tipo == "triage" else "green"
            carpa(x0, z0, 7, lona, tipo, caida=(k % 4 == 3))
            if tipo == "triage": O.put(x0 + 2, 3, z0 + 3, "minecraft:red_wool")
            k += 1
    O.n_carpas = k
    # perímetro interior de costales sobre la pista, con brecha en el lado oeste
    for x in range(64):
        for z in range(64):
            e = math.sqrt(((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2)
            if 1.04 <= e <= 1.12 and libre(x, z):
                ang = math.degrees(math.atan2(z - cz, x - cx)) % 360
                if 160 < ang < 200:                       # brecha: costales regados, barricadas rotas
                    if r.random() < .35: O.put(x, 1, z, "imcraftprof:costales_losa[type=bottom]")
                    elif r.random() < .2: O.put(x, 1, z, B(H + r.choice(["barricade_oak_bloody", "barricade_spruce_bloody", "barricade_birch_bloody"]), facing=r.choice(dirs)))
                    elif r.random() < .25: O.put(x, 1, z, B(H + r.choice(["blood_2", "blood_4", "blood_6", "green_blood_1"]), facing=r.choice(dirs)))
                    continue
                if 80 < ang < 100: continue                    # acceso sur (puesto de control)
                O.put(x, 1, z, "imcraftprof:costales")
                if r.random() < .5: O.put(x, 2, z, "imcraftprof:costales_losa[type=bottom]")
    # concertina y erizos por fuera del perímetro
    for x in range(64):
        for z in range(64):
            e = math.sqrt(((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2)
            if 1.13 <= e <= 1.17 and libre(x, z) and r.random() < .6:
                ang = math.degrees(math.atan2(z - cz, x - cx)) % 360
                if 80 < ang < 100: continue
                O.put(x, 1, z, B("imcraftprof:concertina", facing=r.choice(dirs)) if r.random() < .75 else B("imcraftprof:erizo_checo", facing=r.choice(dirs)))
    # puesto de control en el acceso sur: caballetes, portón de malla, garita de costales
    for x in range(27, 37):
        O.put(x, 1, 57, B("imcraftprof:caballete_militar", facing="south") if x % 3 else "minecraft:air")
    for (x, h) in ((29, "left"), (34, "right")):
        O.put(x, 1, 55, B("imcraftprof:porton_malla", facing="south", half="lower", hinge=h, open="true"))
        O.put(x, 2, 55, B("imcraftprof:porton_malla", facing="south", half="upper", hinge=h, open="true"))
    for x in range(38, 42):
        for z in range(53, 57):
            if x in (38, 41) or z in (53, 56):
                O.put(x, 1, z, "imcraftprof:costales"); O.put(x, 2, z, "imcraftprof:costales")
    O.put(39, 1, 54, B("imcraftprof:caja_municion", facing="north", open=True), loot="edificio/policia_armeria")
    O.put(40, 1, 55, B(H + "marine_body", facing="west"))
    O.put(32, 1, 58, B("horror_element_mod:sign_1", facing="south"))
    # torres de vigilancia (andamio) en las esquinas del campo con reflector apagado
    for (x, z) in ((15, 12), (48, 12), (15, 51), (48, 51)):
        for y in range(1, 7): O.put(x, y, z, "minecraft:scaffolding[bottom=false,distance=0,waterlogged=false]")
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                O.put(x + dx, 7, z + dz, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
        O.put(x, 8, z, H + "broken_light")
        if r.random() < .5: O.put(x + 1, 8, z, B(H + "impaled_soldier", facing="south"))
    # focos del estadio rotos
    for (x, z) in ((10, 10), (53, 10), (10, 53), (53, 53)):
        for dx in (-1, 0, 1): O.put(x + dx, 22, z, H + "broken_light"); O.put(x + dx, 23, z, H + "broken_light")
    # cuerpos, sangre y restos regados por la cancha y la brecha
    for _ in range(70):
        x, z = r.randint(12, 51), r.randint(8, 55)
        if campo(x, z) and libre(x, z) and math.hypot(x - cx, z - cz) > 7:
            O.put(x, 1, z, B(H + r.choice(["blood_1", "blood_2", "blood_3", "blood_6", "blood_8", "blood_10", "green_blood_2",
                                          "human_remains", "severed_hand", "rotten_body", "marine_body", "hazzmat_body"]), facing=r.choice(dirs)))
    for _ in range(14):
        x, z = r.randint(8, 20), r.randint(20, 44)
        if libre(x, z): O.put(x, 1, z, B(H + r.choice(["barbed_wire_bloody", "barbed_wire_body", "sliced_body", "beheaded_body"]), facing="up" if False else r.choice(dirs)))
    # gradas: barricadas y restos
    for _ in range(40):
        x, z = r.randint(2, 61), r.randint(2, 61)
        e = math.sqrt(((x - cx) / 18) ** 2 + ((z - cz) / 24) ** 2)
        if 1.25 <= e <= 1.95:
            y = max(yy for yy in range(0, 14) if O.get(x, yy, z)) + 1
            if not O.get(x, y, z):
                O.put(x, y, z, B(H + r.choice(["blood_4", "rotten_body", "human_remains", "barricadeoak", "blood_9"]), facing=r.choice(dirs)))
    # cajas y equipo abandonado cerca del helipuerto
    for (x, z) in ((24, 30), (24, 33), (39, 30), (39, 33)):
        O.put(x, 1, z, B("imcraftprof:caja_militar", facing="east", open=str(r.random() < .6).lower()), loot="edificio/reten")
    O.put(31, 1, 31, B(H + "hazzmat_body", facing="north"))
    return O
