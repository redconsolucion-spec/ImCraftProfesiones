"""Recursos de los refuerzos de autos y chasis: íconos, recetas con cantidades, revistas «Reforzando tu nave»,
paquete "chasis" (recetas de la mesa de vehículos de Vehicle Restored con el chasis) e idiomas.
Uso: python3 tools/autos_recursos.py"""
import json, os, colorsys
from PIL import Image
from forja_recursos import A, R, RES, w, L, gen, N

MAD, MAD2 = (150, 105, 60, 255), (110, 75, 40, 255)
LAM, LAM2 = (150, 110, 80, 255), (110, 70, 50, 255)      # lámina oxidada
ACE, ACE2 = (170, 176, 186, 255), (110, 116, 126, 255)   # acero
CL = (60, 60, 64, 255)


def ventanas(c, c2, tipo):
    im, g = L()
    g.rectangle((1, 3, 14, 12), fill=(120, 170, 200, 255), outline=N)
    if tipo == 'tablas':
        for y in (4, 7, 10): g.rectangle((1, y, 14, y + 1), fill=c, outline=c2)
    elif tipo == 'mirilla':
        g.rectangle((1, 3, 14, 12), fill=c, outline=c2); g.rectangle((5, 6, 10, 7), fill=(20, 20, 20, 255))
        g.point([(2, 4), (13, 4), (2, 11), (13, 11)], fill=CL)
    else:
        for x in (3, 6, 9, 12): g.line((x, 3, x, 12), fill=c)
        g.line((1, 7, 14, 7), fill=c2)
    return im


def costados(c, c2, rem):
    im, g = L()
    g.rectangle((1, 4, 14, 12), fill=c, outline=c2)
    for x in (5, 10): g.line((x, 4, x, 12), fill=c2)
    if rem: g.point([(2, 5), (13, 5), (2, 11), (13, 11), (7, 5), (7, 11)], fill=CL)
    return im


def defensa(c, c2, forma):
    im, g = L()
    if forma == 'vigas':
        g.rectangle((1, 5, 14, 7), fill=c, outline=c2); g.rectangle((1, 9, 14, 11), fill=c, outline=c2)
        g.line((3, 4, 3, 12), fill=c2); g.line((12, 4, 12, 12), fill=c2)
    elif forma == 'v':
        g.polygon([(1, 5), (8, 11), (15, 5), (15, 8), (8, 14), (1, 8)], fill=c, outline=c2)
    elif forma == 'tubo':
        g.rounded_rectangle((1, 6, 14, 9), 2, fill=c, outline=c2); g.line((4, 9, 4, 13), fill=c2, width=2); g.line((11, 9, 11, 13), fill=c2, width=2)
    else:  # pala
        g.polygon([(0, 3), (8, 12), (15, 3), (15, 7), (8, 15), (0, 7)], fill=c, outline=c2); g.line((8, 12, 8, 15), fill=CL)
    return im


def extra(c, c2, forma):
    im, g = L()
    g.rectangle((1, 11, 14, 13), fill=c2)
    xs = (2, 5, 8, 11, 14)
    for x in xs:
        if forma == 'estacas': g.polygon([(x - 1, 11), (x, 3), (x + 1, 11)], fill=c, outline=c2)
        elif forma == 'varillas': g.line((x, 11, x - 1, 4), fill=c)
        else: g.polygon([(x - 1, 11), (x, 5), (x + 1, 11)], fill=c); g.point([(x, 4)], fill=(235, 235, 240, 255))
    return im


def chasis(largo):
    im, g = L()
    g.rectangle((1, 6, 1 + largo, 7), fill=ACE, outline=ACE2); g.rectangle((1, 10, 1 + largo, 11), fill=ACE, outline=ACE2)
    for x in range(2, 1 + largo, 3): g.line((x, 7, x, 10), fill=ACE2)
    g.ellipse((1, 11, 4, 14), fill=CL); g.ellipse((largo - 3, 11, largo, 14), fill=CL)
    return im


def revista(base, tono):
    im = Image.open(os.path.join(A, 'textures', 'item', base + '.png')).convert('RGBA')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g_, b, a = px[x, y]
            if a == 0: continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g_ / 255, b / 255)
            if s > 0.15: h = (h + tono) % 1.0
            r2, g2, b2 = colorsys.hls_to_rgb(h, l, s)
            px[x, y] = (int(r2 * 255), int(g2 * 255), int(b2 * 255), a)
    return im


PL, LOG, ST, STR = {'tag': 'minecraft:planks'}, {'tag': 'minecraft:logs'}, {'item': 'minecraft:stick'}, {'item': 'minecraft:string'}
CLAV, REM, EL = {'item': 'imcraftprof:clavos'}, {'item': 'imcraftprof:remaches'}, {'item': 'imcraftprof:electrodos'}


def pz(f, metal=None):
    d = {'pieza': f}
    if metal: d['metal'] = metal
    return d


def c(ing, n):
    d = dict(ing); d['count'] = n; return d


RECETAS = {
    'ventanas_madera': [c(PL, 6), c(ST, 4), c(CLAV, 24)],
    'costados_madera': [c(PL, 8), c(ST, 4), c(CLAV, 32)],
    'defensa_vigas': [c(LOG, 3), c(PL, 2), c(CLAV, 12), c(STR, 6)],
    'estacas': [c(ST, 12), c(PL, 2), c(CLAV, 16), c(STR, 4)],
    'ventanas_lamina': [c(pz('placa'), 4), c(pz('varilla'), 2), c(REM, 24)],
    'costados_lamina': [c(pz('placa'), 8), c(REM, 48)],
    'defensa_lamina': [c(pz('placa'), 6), c(pz('varilla'), 4), c(REM, 36)],
    'varillas_oxidadas': [c(pz('varilla'), 8), c(pz('placa'), 2), c(REM, 12)],
    'reja_ventanas': [c(pz('varilla', 'acero'), 12), c(pz('tubo', 'acero'), 2), c(EL, 8)],
    'placas_acero': [c(pz('placa', 'acero'), 8), c(REM, 32), c(EL, 4)],
    'defensa_tubo': [c(pz('tubo', 'acero'), 4), c(pz('placa', 'acero'), 2), c(REM, 8), c(EL, 8)],
    'puas_acero': [c(pz('pua', 'acero'), 12), c(pz('placa', 'acero'), 2), c(EL, 6)],
    'pala_v': [c(pz('placa', 'acero'), 10), c(pz('tubo', 'acero'), 4), c(REM, 16), c(EL, 16)],
    'chasis_compacto': [c(pz('tubo', 'acero'), 8), c(pz('placa', 'acero'), 6), c(EL, 24)],
    'chasis_deportivo': [c(pz('tubo', 'acero'), 10), c(pz('placa', 'acero'), 8), c(EL, 32)],
    'chasis_todoterreno': [c(pz('tubo', 'acero'), 14), c(pz('placa', 'acero'), 10), c(EL, 40)],
    'chasis_minibus': [c(pz('tubo', 'acero'), 20), c(pz('placa', 'acero'), 16), c(EL, 56)],
}

NOMBRES = {
    'ventanas_madera': 'Tablones para ventanas', 'costados_madera': 'Tablones para costados', 'defensa_vigas': 'Defensa de vigas',
    'estacas': 'Estacas afiladas', 'ventanas_lamina': 'Lámina con mirilla para ventanas', 'costados_lamina': 'Lámina para costados',
    'defensa_lamina': 'Defensa de lámina en V', 'varillas_oxidadas': 'Varillas oxidadas', 'reja_ventanas': 'Reja soldada para ventanas',
    'placas_acero': 'Placas de acero con remaches', 'defensa_tubo': 'Defensa de tubo de acero', 'puas_acero': 'Púas de acero',
    'pala_v': 'Pala en V (minibús)', 'chasis_compacto': 'Chasis de compacto', 'chasis_deportivo': 'Chasis de deportivo',
    'chasis_todoterreno': 'Chasis de todoterreno', 'chasis_minibus': 'Chasis de minibús',
    'revista_refuerzos_1': 'Revista: Reforzando tu nave I', 'revista_refuerzos_2': 'Revista: Reforzando tu nave II',
}

# materiales originales de Vehicle Restored (2.0) + el chasis
VR = {
    'smart_car': ('chasis_compacto', 80, 'black_wool', 8, 6, 8, 16),
    'sports_car': ('chasis_deportivo', 128, 'black_wool', 8, 8, 16, 28),
    'off_roader': ('chasis_todoterreno', 128, 'black_wool', 8, 6, 12, 24),
    'mini_bus': ('chasis_minibus', 128, 'gray_wool', 5, 9, 12, 16),
}


def main():
    icon = {
        'ventanas_madera': ventanas(MAD, MAD2, 'tablas'), 'costados_madera': costados(MAD, MAD2, False),
        'defensa_vigas': defensa(MAD, MAD2, 'vigas'), 'estacas': extra(MAD, MAD2, 'estacas'),
        'ventanas_lamina': ventanas(LAM, LAM2, 'mirilla'), 'costados_lamina': costados(LAM, LAM2, True),
        'defensa_lamina': defensa(LAM, LAM2, 'v'), 'varillas_oxidadas': extra(LAM, LAM2, 'varillas'),
        'reja_ventanas': ventanas(ACE, ACE2, 'reja'), 'placas_acero': costados(ACE, ACE2, True),
        'defensa_tubo': defensa(ACE, ACE2, 'tubo'), 'puas_acero': extra(ACE, ACE2, 'puas'), 'pala_v': defensa(ACE, ACE2, 'pala'),
        'chasis_compacto': chasis(9), 'chasis_deportivo': chasis(11), 'chasis_todoterreno': chasis(12), 'chasis_minibus': chasis(14),
        'revista_refuerzos_1': revista('revista_mecanica', 0.08), 'revista_refuerzos_2': revista('revista_mecanica', 0.55),
    }
    for k, im in icon.items(): gen(k, im)
    for k, ings in RECETAS.items():
        assert sum(1 for _ in ings) <= 9
        w(os.path.join(R, k + '.json'), {'type': 'imcraftprof:con_cantidades', 'ingredientes': ings, 'result': {'item': 'imcraftprof:' + k}})
    # paquete chasis
    base = os.path.join(RES, 'chasis')
    w(os.path.join(base, 'pack.mcmeta'), {'pack': {'pack_format': 15, 'description': 'ImCraft: chasis para autos de Vehicle Restored'}})
    for veh, (ch, hierro, lana, nl, vidrio, red, panel) in VR.items():
        w(os.path.join(base, 'data', 'vehicle_restored', 'recipes', veh + '_crafting.json'), {
            'type': 'vehicle_restored:workstation', 'vehicle': 'vehicle_restored:' + veh, 'materials': [
                {'item': 'imcraftprof:' + ch, 'count': 1}, {'tag': 'forge:ingots/iron', 'count': hierro},
                {'item': 'minecraft:' + lana, 'count': nl}, {'tag': 'forge:glass_panes', 'count': vidrio},
                {'item': 'minecraft:redstone', 'count': red}, {'item': 'vehicle_restored:panel', 'count': panel}]})
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        for k, v in NOMBRES.items(): d['item.imcraftprof.' + k] = v
        w(p, d)
    print(len(icon), 'íconos,', len(RECETAS), 'recetas')


if __name__ == '__main__':
    main()
    import materiales3d   # materiales y química en 3D (4.20.4): no dejar los 2D
    materiales3d.main()
    import refuerzos3d   # refuerzos, chasis, mallas y diario en 3D (4.20.5): no dejar los 2D
    refuerzos3d.main()
