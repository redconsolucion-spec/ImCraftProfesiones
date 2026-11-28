"""Casas especiales (3.3.0): 12 casas (4 por tipo de lugar) y el edificio tomado por bandidos.

Solo mundo (sin mecánicas): construcción, muebles con botín y decoración de mods (Doomsday Decoration, ZCraft,
Horror Elements, The Last Day, Supplementaries). La decoración se pone con marcadores que FurniturePlacer cambia por el
bloque del mod; si el mod no está, el marcador se quita (no queda barril). Algunas tienen sótano con túnel mal hecho que
termina en una bodega escondida.
Uso: python3 tools/lcpreview.py <clave>
"""
import os
import random
import sys
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lcgen import make_style, Spec, st, cond_id, DIRS  # noqa: E402
import planos  # noqa: E402

B = planos.Building
CASA = {"C": "casa/recamara", "f": "casa/cocina", "T": "casa/sala", "B": "casa/bodega", "E": "casa/recamara"}

# ---------------------------------------------------------------------------------------------- decoración de mods
ZC, DD, HE, TLD = "zcraft_decorations", "doomsday_decoration", "horror_element_mod", "the_last_day"

CADAVERES = [f"{ZC}:sfz_siren_{i}" for i in range(1, 19)] + [f"{ZC}:sfz_siqudenvren"] + \
            [f"{TLD}:deadman_{i}" for i in range(1, 11)] + [f"{HE}:rotten_body", f"{HE}:human_remains"]
RESTOS = [f"{DD}:remains_{i}" for i in range(1, 10)] + [f"{DD}:bodybag"]
SANGRE = [f"{TLD}:blood_{i}" for i in range(1, 25)] + [f"{HE}:blood_{i}" for i in range(1, 11)] + [f"{ZC}:sfz_dishangxueye"]
BASURA = [f"{TLD}:trash_{i:02d}" for i in range(1, 12)] + [f"{ZC}:la_ji_{i}" for i in (1, 2, 4, 5, 6, 7, 8, 9)] + \
         [f"{ZC}:sfz_laji", f"{ZC}:sfz_laji_3", f"{ZC}:sfz_lajidai", f"{ZC}:sfz_yiduizhuantou", f"{DD}:trashbag", f"{DD}:wastepaper_1"]
BARRICADA = [f"{HE}:barricadeoak", f"{HE}:barricadespruce", f"{HE}:barricade_darkoak", f"{HE}:barricade_birch",
             f"{HE}:barricade_oak_bloody", f"{HE}:barricade_spruce_bloody"]
COSTALES = [f"{DD}:sandbag", f"{DD}:sandbag_2", f"{DD}:sandbag_3", f"{DD}:sandbag_4", f"{DD}:sandbag_5", f"{ZC}:sha_dai_1"]
ALAMBRE = [f"{ZC}:sfz_tiesiwang", f"{ZC}:sfz_cstiesiwang", f"{ZC}:tie_si_wang_1", f"{HE}:barbed_wire", f"{HE}:barbed_wire_bloody"]
FOGATA = [f"{ZC}:firebarrol_2", f"{ZC}:sfz_gouhuo", f"{ZC}:sfz_ranhaodetietong"]
MUNICION = [f"{TLD}:ammobox_01", f"{TLD}:ammobox_02", f"{DD}:ammunitionbox", f"{ZC}:sfz_csdanyaoxiang"]
CASQUILLOS = [f"{TLD}:bullet_01", f"{TLD}:bullet_02"]
ARMAS = [f"{ZC}:sfz_qiangjiazi", f"{ZC}:sfz_qiangguizi", f"{DD}:weapon_rack", f"{DD}:weapon_rack_2", f"{DD}:weapon_rack_3"]
CAJAS_ARMAS = [f"{ZC}:sfz_lvsewuqixiang", f"{ZC}:sfz_daxingwuqixiang", f"{ZC}:sfz_wqx_11", f"{DD}:weaponbox"]
NARCO = [f"{DD}:drug", f"{DD}:scale"]
DINERO = ["imcraftprof:fajos_billetes", f"{ZC}:sfz_gongwenbao"]
LAB = [f"{DD}:centrifuge", f"{DD}:microscope", f"{DD}:testtuberack", f"{DD}:testtuberack_2", f"{DD}:testtuberack_3",
       f"{DD}:constanttemperatureincubator", f"{DD}:laboratoryreport", f"{DD}:flask", f"{DD}:jar", f"{DD}:spectrophotometer",
       f"{DD}:petridish", f"{DD}:beaker"]
TRAJES = [f"{DD}:chemicalprotectiveclothing", f"{DD}:chemicalprotectiveclothing_2"]
HOSPITAL = [f"{ZC}:yi_liao_chuang", f"{ZC}:yi_hu_chuang_1", f"{ZC}:yi_hu_chuanga_2", f"{HE}:hospital_bed", f"{DD}:stretcher",
            f"{DD}:medical_bed", f"{ZC}:sfz_xuejibed"]
HOSP_EQUIPO = [f"{ZC}:sfz_diaozhen", f"{ZC}:sfz_diaozhen_1", f"{ZC}:yi_liao_gui_1", f"{ZC}:yi_liao_gui_2", f"{DD}:wheelchair"]
CORTINAS = [f"{ZC}:ping_zhang_1", f"{ZC}:ping_zhang_2"]
MEDICINA = [f"{ZC}:sfz_sanluoyaopin", f"{ZC}:sfz_sanluoyaopin_2", f"{ZC}:sfz_sanluoyaopin_3", f"{ZC}:sfz_dishangyiliaobao",
            f"{TLD}:medicinebox", f"{TLD}:usedmedicine", f"{ZC}:sfz_dakaideyiliaoxiang", f"{DD}:medicalbox"]
BOTIQUINES = [f"{ZC}:yi_yao_gui_1", f"{ZC}:yi_yao_gui_2", f"{ZC}:yao_xiang_1", f"{ZC}:yao_xiang_2", f"{ZC}:sfz_yaojiazi", f"{ZC}:sfz_qiangshangyiliaoxiang"]
DESPENSA = [f"{ZC}:sfz_sanluodeshiwu", f"{ZC}:sfz_dishangguantou_1", f"{ZC}:sfz_dishangguantou_2", f"{ZC}:sfz_dishangguantou_3",
            f"{TLD}:cannedbeaf", f"{TLD}:cannedpea", f"{TLD}:cannedmilk", f"{TLD}:purewater", f"{TLD}:waterbottle", f"{TLD}:mre"]
RADIO = [f"{ZC}:sfz_shouyinji", f"{ZC}:sfz_laoshishouyinji", f"{DD}:radio"]
MILITAR = [f"{ZC}:wu_zi_xiang_1", f"{ZC}:wu_zi_xiang_2", f"{ZC}:sfz_micaibao"]
POLICIA = [f"{ZC}:sfz_jcqb", f"{ZC}:sfz_jingdeng", f"{ZC}:sfz_buliangdejingdeng"]
TROFEOS = [f"{DD}:trophy"]
FRASCOS = [f"{DD}:jar", f"{DD}:flask"]


def _rng(bd, salt):
    return random.Random(zlib.crc32((bd.s.key + salt).encode()))


def _level(bd, idx):
    return bd.levels_by_idx[idx]


def _free(bd, lv, x, z, h=1):
    if (x, z) in lv.walls or (x, z) in lv.stair_cells or lv.room.get((x, z)) is None:
        return False
    for (dx, dz, _) in getattr(bd, "door_marks", {}).get(lv.idx, []):
        if abs(dx - x) + abs(dz - z) <= 1:
            return False
    if (x, z) in getattr(bd, "reserved", set()):
        return False
    return all(bd.g.get(x, lv.b + k, z) is None for k in range(h))


def _facing(bd, lv, x, z):
    """Mirando hacia dentro: lejos del muro más cercano."""
    for d, (dx, dz) in DIRS.items():
        if (x - dx, z - dz) in lv.walls:
            return d
    return random.Random(x * 31 + z).choice(["north", "south", "east", "west"])


def marker(bd, x, y, z, block, facing="north", table=None):
    """Marcador de FurniturePlacer: barril que se cambia por el bloque (de un mod o nuestro)."""
    bd.g.set(x, y, z, st("barrel", facing=facing, open="false"),
             cond_id(f"poner/{block.replace(':', '/')}/{table or '-'}"))


def put(bd, idx, x, z, block, facing=None, table=None, dy=0):
    lv = _level(bd, idx)
    if not _free(bd, lv, x, z) and dy == 0:
        return False
    marker(bd, x, lv.b + dy, z, block, facing or _facing(bd, lv, x, z), table)
    return True


def scatter(bd, idx, blocks, n, salt, rooms=None, kinds=None, wall=False):
    """n bloques al azar (de la lista) en celdas libres de esos cuartos/tipos; wall=True solo junto a un muro."""
    lv = _level(bd, idx)
    r = _rng(bd, salt + str(idx))
    names = {i: bd.room_name(lv, i) for i in set(lv.room.values())}
    cells = []
    for (x, z), ri in lv.room.items():
        if rooms and names.get(ri) not in rooms:
            continue
        if kinds and lv.kinds.get(ri) not in kinds:
            continue
        if wall and not any((x + dx, z + dz) in lv.walls for dx, dz in DIRS.values()):
            continue
        if _free(bd, lv, x, z):
            cells.append((x, z))
    r.shuffle(cells)
    for (x, z) in cells[:n]:
        marker(bd, x, lv.b, z, r.choice(blocks), _facing(bd, lv, x, z))


def barricade_windows(bd, idx, chance=1.0, salt="v"):
    """Ventanas de ese piso tapadas con barricadas de madera (Horror Elements) puestas por dentro."""
    lv = _level(bd, idx)
    r = _rng(bd, salt + str(idx))
    for (x, z) in sorted(lv.walls):
        if not bd.perimeter(x, z):
            continue
        glass = [y for y in range(lv.b, lv.top + 1) if "glass" in (bd.g.get(x, y, z) or "")]
        if not glass or r.random() > chance:
            continue
        for d, (dx, dz) in DIRS.items():
            ix, iz = x + dx, z + dz
            if lv.room.get((ix, iz)) is not None and _free(bd, lv, ix, iz, h=2):
                marker(bd, ix, glass[0], iz, r.choice(BARRICADA), d)
                break


def tunnel(bd, idx, path, room="Cueva", seed="t"):
    """Túnel mal hecho en el sótano: rellena de tierra todo el cuarto 'room' menos el camino (lista de puntos en L),
    techo bajo, ademes de madera cada 4 pasos, focos colgando y algo de grava suelta."""
    lv = _level(bd, idx)
    g = bd.g
    r = _rng(bd, seed)
    ri = [i for i in set(lv.room.values()) if bd.room_name(lv, i) == room]
    if not ri:
        return
    cave = {c for c, i in lv.room.items() if i == ri[0]}
    cells = []
    for (a, b) in zip(path, path[1:]):
        (x0, z0), (x1, z1) = a, b
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                if (x, z) not in cells:
                    cells.append((x, z))
    ring = {(x + dx, z + dz) for (x, z) in lv.stair_cells for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
    keep = set(cells) | ring | set(getattr(bd, "reserved", set()))
    soil = ["dirt", "coarse_dirt", "dirt", "gravel", "stone", "coarse_dirt", "andesite"]
    for (x, z) in cave:
        for y in range(lv.b, lv.top + 1):
            if (x, z) in keep and y < lv.b + 3:
                continue
            if g.get(x, y, z) is None:
                g.set(x, y, z, st(r.choice(soil)))
    for i, (x, z) in enumerate(cells):
        g.set(x, lv.b - 1, z, st(r.choice(["coarse_dirt", "gravel", "dirt", "rooted_dirt"])))
        if i % 4 == 2:
            for (dx, dz) in DIRS.values():
                nx, nz = x + dx, z + dz
                if (nx, nz) in cave and (nx, nz) not in keep:
                    g.set(nx, lv.b, nz, st("stripped_spruce_log", axis="y"))
                    g.set(nx, lv.b + 1, nz, st("stripped_spruce_log", axis="y"))
            g.set(x, lv.b + 3, z, st("spruce_planks"))
        if i % 6 == 4:
            g.set(x, lv.b + 2, z, st("lantern", hanging="true"))
        if i % 9 == 7 and r.random() < 0.6:
            g.set(x, lv.b, z, st("rail", shape="north_south" if any(c[0] == x for c in cells[i - 1:i + 2] if c != (x, z)) else "east_west"))


def junta(*posts):
    def post(bd):
        for p in posts:
            p(bd)
    return post


def style(wall, corner, stripe, inner="white_concrete", **over):
    floors = over.pop("floors", {})
    d = dict(wall=wall, corner=corner, stripe=stripe, glass="glass_pane", inner=inner, door="spruce_door", wood="spruce",
             kcolor="white", step="stone_brick_stairs", stair="stone_brick_stairs", storefront=False)
    d.update(over)
    f = {"publico": "oak_planks", "servicio": "white_concrete", "dormir": "oak_planks", "bodega": "gray_concrete",
         "pasillo": "polished_andesite", "oficina": "oak_planks", "clinico": "white_concrete", "especial": "gray_concrete",
         "exterior": "coarse_dirt"}
    f.update(floors)
    return make_style(floors=f, **d)


def _casa_pb(f, door_x=4, stairs=True):
    """Planta baja de casa 1x1 con clóset (bajada escondida al sótano en (11,8)-(12,11))."""
    f.room(1, 1, 7, 6, "Sala-comedor", "publico").room(8, 1, 12, 6, "Cocina", "servicio")
    f.room(1, 7, 6, 11, "Recámara", "dormir").room(7, 7, 9, 11, "Baño", "servicio").room(10, 7, 12, 11, "Clóset", "bodega")
    f.door(door_x, 0, "N").door(7, 3, "E").door(3, 6, "S").door(8, 6, "S").door(11, 6, "S")
    if stairs:
        f.stair(11, 8, 12, 11)
    f.fd("S", "e", (1, 2), (1, 3)).fd("T", "w", (6, 2)).f("m", (4, 5)).fd("s", "n", (4, 6))
    f.fd("k", "w", (12, 1)).fd("f", "w", (12, 2)).fd("E", "s", (9, 1)).f("m", (10, 5))
    f.f("b", (1, 10), (2, 10)).fd("C", "s", (5, 7)).f("w", (7, 11)).f("l", (8, 9))


# ============================================================================================== PUEBLO

def narco():
    b = B("esp_narco", "Rancho del narco", 2, 1, "Rara", "", "Casa grande, bodega y túnel a la bodega escondida.", "")
    f = b.floor("Sótano: túnel y bodega escondida")
    f.room(1, 1, 22, 11, "Cueva", "bodega").room(23, 1, 28, 11, "Bodega escondida", "especial")
    f.door(22, 9, "E")
    f.stair(12, 2, 13, 6)
    f.fd("A", "w", (28, 2), (28, 4)).fd("B", "n", (24, 11), (25, 11), (26, 11)).fd("R", "w", (28, 8)).fd("C", "e", (23, 2))
    f = b.floor("Planta baja: casa y bodega")
    f.room(1, 1, 10, 6, "Sala", "publico").room(1, 7, 6, 11, "Recámara", "dormir").room(7, 7, 10, 11, "Baño", "servicio")
    f.room(11, 1, 14, 7, "Clóset", "bodega").room(11, 8, 14, 11, "Cocina", "servicio").room(15, 1, 28, 11, "Bodega", "bodega")
    f.door(5, 0, "N").door(21, 0, "N").door(22, 0, "N").door(10, 3, "E").door(3, 6, "S").door(8, 6, "S").door(12, 7, "S")
    f.door(14, 9, "E")
    f.stair(12, 2, 13, 6)
    f.fd("S", "e", (1, 2), (1, 3), (1, 4)).fd("T", "w", (9, 2)).f("m", (5, 4)).fd("s", "n", (5, 5))
    f.f("b", (1, 10), (2, 10)).fd("C", "s", (5, 7)).f("w", (10, 11)).f("l", (8, 11))
    f.fd("k", "w", (14, 10)).fd("f", "n", (12, 11))
    f.row("x", 16, 2, 20, 2).row("x", 24, 2, 27, 2).fd("B", "n", (16, 11), (17, 11), (26, 11), (27, 11)).f("V", (20, 6), (21, 6), (23, 6))

    def deco(bd):
        tunnel(bd, -1, [(12, 7), (12, 9), (5, 9), (5, 3), (17, 3), (17, 9), (22, 9)])
        scatter(bd, -1, NARCO + DINERO, 6, "n1", rooms=("Bodega escondida",))
        scatter(bd, -1, CAJAS_ARMAS, 2, "n2", rooms=("Bodega escondida",), wall=True)
        scatter(bd, 0, CAJAS_ARMAS + MUNICION, 3, "n3", rooms=("Bodega",), wall=True)
        scatter(bd, 0, NARCO, 2, "n4", rooms=("Bodega",))
        scatter(bd, -1, CADAVERES[:3] + SANGRE, 2, "n5", rooms=("Cueva",))
    s = style("white_terracotta", "stripped_dark_oak_log", "brown_terracotta", inner="white_terracotta", door="dark_oak_door",
              wood="dark_oak", floors={"publico": "polished_andesite", "especial": "gray_concrete"},
              techo="dos_aguas", techo_escalera="imcraftprof:teja_escalera", techo_losa="imcraftprof:teja_losa",
              techo_lleno="imcraftprof:teja", marca="rf")
    return Spec(b, s, [1], dict(CASA, A="casa/armeria", R="edificio/armas", **{"B@especial": "edificio/armas", "C@especial": "casa/armeria"}),
                0, cellar=0, post=deco)


def curandera():
    b = B("esp_curandera", "Casa de la curandera", 1, 1, "Rara", "", "Cuarto de limpias con altar, frascos y hierbas.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 7, 11, "Cuarto de limpias", "especial").room(8, 1, 12, 6, "Cocina", "servicio")
    f.room(8, 7, 12, 9, "Recámara", "dormir").room(8, 10, 12, 11, "Baño", "servicio")
    f.door(3, 0, "N").door(7, 3, "E").door(10, 6, "S").door(9, 9, "S")
    f.row("Q", 2, 9, 5, 9).fd("E", "e", (1, 2), (1, 4)).fd("k", "w", (12, 1)).fd("f", "w", (12, 2)).f("m", (10, 4))
    f.f("b", (11, 7), (12, 7)).f("w", (12, 11)).f("l", (11, 11))

    def deco(bd):
        lv = _level(bd, 0)
        put(bd, 0, 4, 11, "imcraftprof:altar_flores", "north")
        for (x, z) in ((2, 6), (5, 6), (3, 3), (6, 4)):
            bd.g.set(x, lv.top, z, st("barrel", facing="north", open="false"), cond_id("poner/imcraftprof/hierbas_colgando/-"))
        scatter(bd, 0, FRASCOS, 4, "c1", rooms=("Cuarto de limpias",), wall=True)
        for (x, z) in ((2, 10), (6, 10)):
            bd.g.set(x, lv.b, z, st("candle", candles="4", lit="false"))
        for (x, z) in ((1, 7), (7, 7)):
            bd.g.set(x, lv.b, z, st("potted_orange_tulip"))
    s = style("mud_bricks", "stripped_oak_log", "mud_bricks", inner="mud_bricks", door="oak_door", wood="oak",
              floors={"especial": "packed_mud", "servicio": "terracotta", "dormir": "oak_planks"},
              techo="una_caida", techo_escalera="imcraftprof:teja_escalera", techo_losa="imcraftprof:teja_losa",
              techo_lleno="imcraftprof:teja", marca="rf")
    return Spec(b, s, [0], dict(CASA, E="casa/consultorio"), 0, post=deco)


def boticario():
    b = B("esp_boticario", "Botica del boticario", 1, 1, "Rara", "", "Botica, casa y trastienda escondida en el sótano.", "")
    f = b.floor("Sótano: túnel a la trastienda")
    f.room(1, 1, 8, 11, "Cueva", "bodega").room(9, 1, 12, 11, "Trastienda", "clinico")
    f.door(9, 3, "W")
    f.stair(1, 7, 2, 11)
    f.fd("E", "w", (12, 2), (12, 4), (12, 6)).fd("B", "n", (10, 11))
    f = b.floor("Planta baja: botica")
    f.room(1, 1, 12, 6, "Botica", "clinico").room(1, 7, 4, 11, "Bodega", "bodega").room(5, 7, 9, 11, "Recámara", "dormir")
    f.room(10, 7, 12, 11, "Baño", "servicio")
    f.door(6, 0, "N").door(3, 6, "S").door(7, 6, "S").door(11, 6, "S")
    f.stair(1, 7, 2, 11)
    f.row("M", 3, 4, 9, 4).f("K", (6, 4)).fd("E", "s", *[(x, 1) for x in range(1, 13) if x not in (5, 6, 7)])
    f.f("b", (8, 10), (9, 10)).fd("C", "s", (5, 7)).f("w", (12, 11)).f("l", (10, 11)).fd("B", "e", (4, 10))

    def deco(bd):
        tunnel(bd, -1, [(1, 6), (4, 6), (4, 2), (7, 2), (7, 3), (8, 3)])
        scatter(bd, 0, MEDICINA, 3, "b1", rooms=("Botica",))
        scatter(bd, -1, BOTIQUINES + MEDICINA, 4, "b2", rooms=("Trastienda",))
    s = style("white_concrete", "white_concrete", "green_terracotta", door="dark_oak_door", wood="dark_oak", storefront=True,
              techo="dos_aguas", techo_escalera="imcraftprof:teja_escalera", techo_losa="imcraftprof:teja_losa",
              techo_lleno="imcraftprof:teja", marca="rf")
    return Spec(b, s, [1], {"E": "edificio/hospital_farmacia", "M": "edificio/hospital_farmacia", "B": "casa/bodega",
                            "C": "casa/recamara", "E@clinico": "edificio/hospital_farmacia"}, 0, cellar=0, post=deco)


def cazador():
    b = B("esp_cazador", "Cabaña del cazador", 1, 1, "Rara", "", "Trofeos, armero y cuarto de destazar.", "")
    f = b.floor("Planta única")
    f.room(1, 1, 8, 7, "Sala de trofeos", "publico").room(9, 1, 12, 7, "Armería", "especial")
    f.room(1, 8, 6, 11, "Recámara", "dormir").room(7, 8, 12, 11, "Destazadero", "servicio")
    f.door(4, 0, "N").door(8, 4, "E").door(3, 7, "S").door(9, 7, "S")
    f.fd("S", "s", (2, 1), (3, 1)).f("m", (4, 4)).fd("s", "e", (3, 4)).fd("R", "w", (12, 2)).fd("A", "w", (12, 5))
    f.f("b", (1, 10), (2, 10)).fd("C", "n", (5, 11)).fd("k", "n", (11, 11)).f("h", (8, 10))

    def deco(bd):
        scatter(bd, 0, TROFEOS, 3, "z1", rooms=("Sala de trofeos",), wall=True)
        scatter(bd, 0, ARMAS, 1, "z2", rooms=("Armería",), wall=True)
        scatter(bd, 0, MUNICION, 2, "z3", rooms=("Armería",))
        scatter(bd, 0, SANGRE[:6], 2, "z4", rooms=("Destazadero",))
    s = style("spruce_planks", "spruce_log", "dark_oak_planks", inner="spruce_planks", door="spruce_door",
              floors={"publico": "spruce_planks", "especial": "spruce_planks", "servicio": "coarse_dirt"},
              techo="dos_aguas", techo_escalera="spruce_stairs", techo_losa="spruce_slab", techo_lleno="spruce_planks", marca="rf")
    return Spec(b, s, [0], dict(CASA, A="casa/armeria", R="casa/armeria"), 0, post=deco)


# ============================================================================================== CIUDAD

def prepper():
    b = B("esp_prepper", "Casa del prepper", 1, 1, "Rara", "", "Casa normal con búnker bajo el clóset.", "")
    f = b.floor("Sótano: búnker")
    f.room(1, 1, 9, 11, "Búnker", "especial").room(10, 1, 12, 11, "", "pasillo")
    f.door(10, 4, "W")
    f.stair(11, 8, 12, 11)
    f.fd("A", "e", (1, 2), (1, 3)).fd("B", "s", (3, 1), (4, 1), (5, 1)).fd("C", "n", (2, 11)).fd("E", "w", (9, 6), (9, 7))
    f.f("m", (5, 6)).fd("s", "e", (4, 6))
    _casa_pb(b.floor("Planta baja: casa normal"))

    def deco(bd):
        scatter(bd, -1, DESPENSA, 6, "p1", rooms=("Búnker",), wall=True)
        scatter(bd, -1, [f"{ZC}:sfz_tiejiachuang", f"{ZC}:sfz_tiejiachuang_2", f"{TLD}:ironbed"], 2, "p2", rooms=("Búnker",), wall=True)
        scatter(bd, -1, RADIO + [f"{ZC}:sfz_fadianji"], 2, "p3", rooms=("Búnker",))
        scatter(bd, -1, ARMAS, 1, "p4", rooms=("Búnker",), wall=True)
    s = style("light_gray_concrete", "white_concrete", "gray_concrete", floors={"especial": "gray_concrete"})
    return Spec(b, s, [1], dict(CASA, A="casa/armeria", **{"B@especial": "edificio/reten", "C@especial": "casa/armeria",
                                                           "E@especial": "casa/cocina"}), 0, cellar=0, post=deco)


def barricada():
    b = B("esp_barricada", "Casa barricada", 1, 1, "Rara", "", "Tapiada por dentro; la familia se escondía abajo.", "")
    f = b.floor("Sótano: escondite")
    f.room(1, 1, 8, 11, "Cueva", "bodega").room(9, 1, 12, 11, "Escondite", "dormir")
    f.door(9, 3, "W")
    f.stair(1, 7, 2, 11)
    f.fd("C", "w", (12, 2)).fd("B", "w", (12, 4)).f("b", (11, 9), (12, 9))
    f = b.floor("Planta baja: tapiada")
    f.room(1, 1, 7, 6, "Sala", "publico").room(8, 1, 12, 6, "Cocina", "servicio")
    f.room(1, 7, 4, 11, "Clóset", "bodega").room(5, 7, 9, 11, "Recámara", "dormir").room(10, 7, 12, 11, "Baño", "servicio")
    f.door(4, 0, "N").door(7, 3, "E").door(3, 6, "S").door(7, 6, "S").door(11, 6, "S")
    f.stair(1, 7, 2, 11)
    f.fd("S", "n", (3, 1), (4, 1)).fd("k", "w", (12, 1)).fd("f", "w", (12, 2)).fd("E", "s", (9, 1))
    f.f("b", (8, 10), (9, 10)).fd("C", "s", (5, 7)).f("w", (12, 11)).f("l", (10, 11))

    def deco(bd):
        barricade_windows(bd, 0, 1.0)
        tunnel(bd, -1, [(1, 6), (5, 6), (5, 3), (8, 3)])
        scatter(bd, 0, CADAVERES, 2, "r1")
        scatter(bd, 0, SANGRE, 4, "r2")
        scatter(bd, 0, BASURA, 3, "r3")
        scatter(bd, -1, DESPENSA, 3, "r4", rooms=("Escondite",), wall=True)
        scatter(bd, -1, CADAVERES[18:28], 1, "r5", rooms=("Escondite",))
    s = style("white_terracotta", "bricks", "red_terracotta", inner="white_terracotta")
    return Spec(b, s, [1], dict(CASA), 0, cellar=0, post=deco)


def veterano():
    b = B("esp_veterano", "Casa del veterano", 1, 1, "Rara", "", "Recuerdos militares, armero y caja de municiones.", "")
    _casa_pb(b.floor("Planta baja"), stairs=False)
    s = style("light_gray_concrete", "green_terracotta", "green_concrete")

    def deco(bd):
        put(bd, 0, 1, 5, "imcraftprof:vitrina_medallas", "east")
        scatter(bd, 0, MILITAR, 2, "v1", rooms=("Sala-comedor",), wall=True)
        scatter(bd, 0, ARMAS + CAJAS_ARMAS, 2, "v2", rooms=("Recámara", "Clóset"), wall=True)
        scatter(bd, 0, MUNICION, 2, "v3", rooms=("Clóset",))
    return Spec(b, s, [0], dict(CASA, C="casa/armeria", E="casa/armeria"), 0, post=deco)


def policia():
    b = B("esp_policia", "Casa del policía", 1, 1, "Rara", "", "Casa con cochera; caja fuerte y equipo de policía.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 5, 11, "Cochera", "bodega").room(6, 1, 12, 6, "Sala-cocina", "servicio")
    f.room(6, 7, 9, 11, "Recámara", "dormir").room(10, 7, 12, 11, "Baño", "servicio")
    f.door(3, 0, "N").door(8, 0, "N").door(5, 3, "E").door(7, 6, "S").door(11, 6, "S")
    f.f("V", (2, 3), (3, 3), (2, 6), (3, 6)).fd("A", "e", (1, 10)).fd("O", "e", (1, 1))
    f.fd("k", "s", (12, 1)).fd("f", "s", (11, 1)).fd("S", "w", (12, 4), (12, 5)).f("m", (8, 3))
    f.f("b", (6, 10), (7, 10)).fd("C", "n", (9, 11)).f("w", (12, 11)).f("l", (10, 11))

    def deco(bd):
        put(bd, 0, 9, 8, "imcraftprof:esposas")
        put(bd, 0, 1, 8, "imcraftprof:escudo_antimotin", "east")
        scatter(bd, 0, POLICIA, 2, "q1", rooms=("Cochera",), wall=True)
        scatter(bd, 0, RADIO[:1], 1, "q2", rooms=("Sala-cocina",))
    s = style("light_blue_terracotta", "white_concrete", "blue_concrete")
    return Spec(b, s, [0], dict(CASA, A="edificio/policia_armeria", C="edificio/policia", O="casa/cochera"), 0, post=deco)


# ============================================================================================== METRÓPOLI

def laboratorio():
    b = B("esp_laboratorio", "Laboratorio del científico", 1, 1, "Rara", "", "Oficinas arriba, laboratorio en el sótano.", "")
    f = b.floor("Sótano: laboratorio")
    f.room(1, 1, 10, 7, "Laboratorio", "clinico").room(1, 8, 6, 11, "Contención", "especial").room(7, 8, 10, 11, "Vestidor", "servicio")
    f.room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 4, "E").door(3, 7, "S").door(8, 7, "S")
    f.stair(11, 2, 12, 7)
    f.row("X", 2, 3, 6, 3).row("X", 2, 6, 6, 6).fd("E", "w", (10, 1), (10, 2)).fd("d", "n", (8, 11), (9, 11)).f("i", (1, 8), (2, 8), (4, 8), (5, 8), (6, 8))
    for n in ("Planta baja: recepción", "Piso tipo: oficinas"):
        f = b.floor(n)
        f.room(1, 1, 10, 11, "Oficina", "oficina").room(11, 1, 12, 11, "", "pasillo")
        if n.startswith("Planta"):
            f.door(5, 0, "N").door(6, 0, "N")
        f.door(10, 9, "E")
        f.stair(11, 2, 12, 7)
        f.fd("D", "s", (2, 2), (3, 2), (6, 2), (7, 2)).fd("s", "n", (2, 3), (6, 3)).fd("E", "w", (10, 2), (10, 3)).f("C", (1, 11))

    def deco(bd):
        scatter(bd, -1, LAB, 6, "l1", rooms=("Laboratorio",))
        scatter(bd, -1, TRAJES, 2, "l2", rooms=("Vestidor",), wall=True)
        scatter(bd, -1, [f"{HE}:dead_experiment", f"{HE}:scientist_body"], 2, "l3", rooms=("Contención",))
        scatter(bd, -1, [f"{HE}:green_blood_1", f"{HE}:green_blood_2"] + SANGRE[:4], 3, "l4")
    s = style("white_concrete", "light_gray_concrete", "lime_concrete", glass="glass", storefront=True)
    return Spec(b, s, [1, 2, 2], {"E": "casa/laboratorio", "X": "casa/laboratorio", "d": "casa/laboratorio",
                                  "D": "casa/oficina", "C": "casa/oficina", "E@oficina": "casa/oficina"}, 0, cellar=0, post=deco)


def francotirador():
    b = B("esp_francotirador", "Nido del francotirador", 1, 1, "Rara", "", "Departamentos; el último piso es un nido.", "")
    for n in ("Planta baja", "Piso tipo"):
        f = b.floor(n)
        f.room(1, 1, 4, 6, "Depto A", "servicio").room(1, 7, 4, 11, "Recámara A", "dormir").room(5, 1, 8, 11, "", "pasillo")
        f.room(9, 1, 12, 6, "Depto B", "servicio").room(9, 7, 12, 11, "Recámara B", "dormir")
        if n == "Planta baja":
            f.door(6, 0, "N").door(7, 0, "N")
        f.door(4, 3, "E").door(8, 3, "E").door(2, 6, "S").door(10, 6, "S")
        f.stair(5, 4, 6, 9)
        f.fd("k", "e", (1, 1)).fd("f", "e", (1, 2)).f("b", (1, 10), (2, 10)).fd("k", "w", (12, 1)).f("b", (11, 10), (12, 10))
    f = b.floor("Último piso: nido")
    f.room(1, 1, 4, 11, "Nido", "especial").room(5, 1, 8, 11, "", "pasillo").room(9, 1, 12, 11, "Armería", "especial")
    f.door(4, 3, "E").door(8, 3, "E")
    f.stair(5, 4, 6, 9)
    f.fd("A", "w", (12, 2), (12, 4)).fd("R", "w", (12, 8)).fd("B", "e", (9, 10))

    def deco(bd):
        top = max(lv.idx for lv in bd.levels)
        barricade_windows(bd, top, 0.75, "f")
        scatter(bd, top, COSTALES, 5, "f1", rooms=("Nido",), wall=True)
        scatter(bd, top, CASQUILLOS, 4, "f2", rooms=("Nido",))
        scatter(bd, top, MUNICION, 3, "f3", rooms=("Nido", "Armería"))
        scatter(bd, top, CADAVERES, 1, "f4", rooms=("Nido",))
        scatter(bd, 0, CADAVERES + SANGRE, 3, "f5")
    s = style("light_gray_concrete", "gray_concrete", "orange_terracotta", glass="glass", floors={"especial": "gray_concrete"})
    return Spec(b, s, [0, 1, 1, 1, 1, 1, 1, 2], dict(CASA, A="casa/armeria", R="edificio/armas", B="edificio/reten"), 0, post=deco)


def penthouse():
    b = B("esp_penthouse", "Torre con penthouse", 1, 1, "Rara", "", "Torre de oficinas; arriba el penthouse del millonario.", "")
    f = b.floor("Planta baja")
    f.room(1, 1, 10, 11, "Vestíbulo", "publico").room(11, 1, 12, 11, "", "pasillo")
    f.door(5, 0, "N").door(6, 0, "N").door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    f.row("M", 3, 4, 6, 4).fd("S", "e", (1, 2), (1, 3)).f("P", (1, 10), (9, 1))
    f = b.floor("Piso tipo: oficinas")
    f.room(1, 1, 10, 11, "Oficina", "oficina").room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 9, "E")
    f.stair(11, 2, 12, 7)
    for z in (2, 5, 8):
        f.fd("D", "s", (2, z), (3, z), (6, z), (7, z)).fd("s", "n", (2, z + 1), (6, z + 1))
    f = b.floor("Penthouse")
    f.room(1, 1, 10, 6, "Sala", "publico").room(1, 7, 5, 11, "Recámara principal", "dormir").room(6, 7, 8, 11, "Baño", "servicio")
    f.room(9, 7, 10, 11, "Bóveda", "especial").room(11, 1, 12, 11, "", "pasillo")
    f.door(10, 3, "E").door(3, 6, "S").door(7, 6, "S").door(10, 6, "S")
    f.stair(11, 2, 12, 7)
    f.fd("S", "s", (2, 1), (3, 1), (4, 1)).fd("T", "n", (3, 6)).f("m", (8, 3)).fd("s", "w", (9, 3)).f("P", (1, 6), (10, 1))
    f.f("b", (1, 10), (2, 10)).fd("C", "n", (5, 11)).f("w", (8, 11)).f("l", (6, 11)).fd("A", "w", (10, 8), (10, 10))

    def deco(bd):
        top = max(lv.idx for lv in bd.levels)
        scatter(bd, top, DINERO, 3, "m1", rooms=("Bóveda", "Sala"))
        scatter(bd, top, [f"{ZC}:safe_1", f"{ZC}:safebox", f"{DD}:safe"], 1, "m2", rooms=("Recámara principal",), wall=True)
        lv = _level(bd, top)
        for (x, z) in ((9, 9),):
            if _free(bd, lv, x, z):
                bd.g.set(x, lv.b, z, st("gold_block"))
    s = style("black_stained_glass", "black_concrete", "gold_block", glass="gray_stained_glass", storefront=True,
              floors={"publico": "polished_diorite", "dormir": "dark_oak_planks", "especial": "polished_blackstone"})
    return Spec(b, s, [0] + [1] * 9 + [2], dict(CASA, A="casa/armeria", D="casa/oficina", C="casa/recamara"), 0, post=deco)


def hospital_improvisado():
    b = B("esp_hospital", "Hospital improvisado", 1, 1, "Rara", "", "Edificio convertido en hospital de cuarentena.", "")
    for n in ("Planta baja: triaje", "Piso tipo: sala de enfermos"):
        f = b.floor(n)
        f.room(1, 1, 10, 11, "Sala", "clinico").room(11, 1, 12, 11, "", "pasillo")
        if n.startswith("Planta"):
            f.door(5, 0, "N").door(6, 0, "N")
        f.door(10, 9, "E")
        f.stair(11, 2, 12, 7)
        f.fd("E", "w", (10, 1), (10, 2)).fd("C", "n", (1, 11))

    def deco(bd):
        for lv in bd.levels:
            scatter(bd, lv.idx, HOSPITAL, 5, f"h1{lv.idx}", rooms=("Sala",), wall=True)
            scatter(bd, lv.idx, HOSP_EQUIPO + CORTINAS, 4, f"h2{lv.idx}", rooms=("Sala",))
            scatter(bd, lv.idx, CADAVERES + RESTOS, 2, f"h3{lv.idx}", rooms=("Sala",))
            scatter(bd, lv.idx, SANGRE + MEDICINA, 4, f"h4{lv.idx}", rooms=("Sala",))
        barricade_windows(bd, 0, 0.6, "hb")
    s = style("white_concrete", "light_gray_concrete", "red_concrete", glass="glass")
    return Spec(b, s, [0, 1, 1, 1], {"E": "edificio/hospital_farmacia", "C": "edificio/hospital"}, 0, post=deco)


# ============================================================================================== BANDIDOS

def bandidos():
    b = B("esp_bandidos", "Edificio tomado por bandidos", 2, 2, "Rara", "", "Tapiado, con nidos en la azotea y bodega.", "")
    f = b.floor("Sótano: bodega del botín")
    f.room(1, 1, 20, 26, "Cueva", "bodega").room(21, 1, 28, 26, "Bodega del botín", "especial")
    f.door(21, 14, "W")
    f.stair(13, 22, 14, 26)
    f.fd("A", "w", (28, 3), (28, 6), (28, 9)).fd("B", "n", (22, 26), (23, 26), (24, 26), (25, 26)).fd("R", "w", (28, 20))
    f = b.floor("Planta baja: tapiada")
    f.room(1, 1, 12, 26, "Patio de fogatas", "publico").room(13, 1, 16, 26, "", "pasillo").room(17, 1, 28, 12, "Comedor", "servicio")
    f.room(17, 13, 28, 26, "Cárcel", "especial")
    f.door(14, 0, "N").door(12, 6, "E").door(16, 6, "W").door(16, 20, "W")
    f.stair(13, 22, 14, 26)
    f.f("m", (20, 4), (24, 4), (20, 8), (24, 8)).fd("k", "n", (27, 12)).fd("f", "n", (28, 12))
    f.row("i", 17, 19, 27, 19).row("i", 22, 20, 22, 26)
    for n in ("Piso tipo: dormitorios", "Último piso: el jefe"):
        f = b.floor(n)
        f.room(1, 1, 12, 26, "Dormitorio" if "dormi" in n else "Oficina del jefe", "dormir" if "dormi" in n else "oficina")
        f.room(13, 1, 16, 26, "", "pasillo").room(17, 1, 28, 26, "Almacén" if "dormi" in n else "Armería", "bodega" if "dormi" in n else "especial")
        f.door(12, 6, "E").door(16, 6, "W")
        f.stair(13, 22, 14, 26)
        if "dormi" in n:
            f.fd("B", "w", (28, 2), (28, 5), (28, 8)).fd("E", "e", (17, 2), (17, 4))
        else:
            f.fd("D", "s", (6, 5)).fd("s", "n", (6, 6)).fd("A", "e", (1, 2), (1, 4)).fd("C", "n", (11, 26))
            f.fd("A", "w", (28, 3), (28, 6)).fd("R", "w", (28, 12)).fd("B", "n", (20, 26), (21, 26))

    def deco(bd):
        tunnel(bd, -1, [(13, 21), (13, 14), (6, 14), (6, 5), (18, 5), (18, 14), (20, 14)])
        barricade_windows(bd, 0, 1.0, "b0")
        top = max(lv.idx for lv in bd.levels)
        for lv in bd.levels:
            if lv.idx < 0:
                continue
            if 0 < lv.idx < top:
                barricade_windows(bd, lv.idx, 0.5, f"b{lv.idx}")
                scatter(bd, lv.idx, [f"{ZC}:sfz_tiejiachuang", f"{ZC}:sfz_tiejiachuang_2", f"{TLD}:ironbed"], 6, f"d{lv.idx}", rooms=("Dormitorio",), wall=True)
                scatter(bd, lv.idx, BASURA + FOGATA, 6, f"t{lv.idx}", rooms=("Dormitorio",))
            scatter(bd, lv.idx, SANGRE + BASURA, 4, f"s{lv.idx}")
        scatter(bd, 0, FOGATA, 4, "fg", rooms=("Patio de fogatas",))
        scatter(bd, 0, COSTALES + ALAMBRE, 8, "cs", rooms=("Patio de fogatas",), wall=True)
        scatter(bd, 0, CADAVERES, 4, "cd", rooms=("Cárcel",))
        scatter(bd, top, COSTALES, 6, "nj", rooms=("Oficina del jefe",), wall=True)
        scatter(bd, top, DINERO + NARCO, 3, "dj", rooms=("Oficina del jefe",))
        scatter(bd, top, MUNICION + CAJAS_ARMAS, 5, "aj", rooms=("Armería",))
        scatter(bd, -1, NARCO + DINERO + CAJAS_ARMAS, 6, "bb", rooms=("Bodega del botín",))
    s = style("gray_concrete", "stone_bricks", "black_concrete", inner="light_gray_concrete", glass="glass", azotea_viva=True,
              floors={"publico": "gray_concrete", "especial": "gray_concrete", "oficina": "dark_oak_planks"})
    return Spec(b, s, [1, 2, 2, 2, 3], dict(CASA, A="edificio/armas", R="edificio/armas", **{"B@especial": "edificio/armas",
                                                                                         "B@bodega": "edificio/reten"}),
                0, cellar=0, post=deco)


PUEBLO = (narco, curandera, boticario, cazador)
CIUDAD = (prepper, barricada, veterano, policia, bandidos)
METRO = (laboratorio, francotirador, penthouse, hospital_improvisado)


def specs():
    out = []
    for fn in PUEBLO:
        sp = fn()
        sp.style["sidewalk"] = "grass_block"
        sp.style["curb"] = "dirt_path"
        out.append(sp)
    for fn in CIUDAD + METRO:
        out.append(fn())
    return out
