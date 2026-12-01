"""Íconos de las mejoras de las mesas (16x16). Cada mesa tiene 3 mejoras.
Salida: src/main/resources/assets/imcraftprof/textures/item/mejora_<id>.png
Con --hoja salida.png dibuja todas juntas por mesa.
Uso: python3 tools/mejoras.py [--hoja salida.png]"""
import os, sys
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof', 'textures', 'item')
N = (24, 20, 18, 255)
FE, FE_O, FE_C = (170, 174, 180, 255), (96, 100, 106, 255), (215, 218, 222, 255)
MAD, MAD_O = (176, 132, 80, 255), (110, 76, 42, 255)
ROJO, AMAR, NAR, VERDE, AZUL = (200, 40, 36, 255), (240, 200, 50, 255), (240, 130, 40, 255), (70, 160, 80, 255), (60, 110, 200, 255)
BLANCO, NEGRO = (240, 240, 236, 255), (40, 40, 44, 255)


def L():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)


# ---------------------------------------------------------------- piezas reutilizables
def extintor():
    im, g = L()
    g.rounded_rectangle((5, 4, 11, 15), 2, fill=ROJO, outline=N)
    g.rectangle((7, 1, 9, 4), fill=NEGRO); g.line((9, 2, 13, 4), fill=NEGRO); g.line((13, 4, 13, 8), fill=NEGRO)
    g.rectangle((6, 8, 10, 10), fill=BLANCO)
    return im


def extractor():
    im, g = L()
    g.polygon([(2, 9), (14, 9), (11, 3), (5, 3)], fill=FE, outline=N)
    g.rectangle((6, 0, 10, 3), fill=FE_O, outline=N)
    g.rectangle((2, 9, 14, 11), fill=FE_O, outline=N)
    for x in (4, 7, 10): g.line((x, 12, x + 1, 15), fill=(160, 160, 160, 255))
    return im


def lampara(col=AMAR):
    im, g = L()
    g.line((3, 15, 3, 9), fill=NEGRO, width=2); g.line((3, 9, 8, 4), fill=NEGRO, width=2)
    g.polygon([(7, 2), (14, 5), (11, 9)], fill=FE_O, outline=N)
    g.polygon([(11, 8), (14, 5), (15, 9)], fill=col)
    g.rectangle((1, 14, 6, 15), fill=NEGRO)
    return im


def bascula():
    im, g = L()
    g.rectangle((2, 10, 14, 14), fill=FE_C, outline=N)
    g.rectangle((5, 11, 11, 13), fill=(120, 200, 140, 255))
    g.ellipse((4, 6, 12, 9), fill=FE, outline=N)
    g.line((8, 9, 8, 10), fill=N)
    return im


def multimetro():
    im, g = L()
    g.rounded_rectangle((3, 1, 13, 15), 2, fill=AMAR, outline=N)
    g.rectangle((5, 3, 11, 6), fill=(180, 220, 190, 255), outline=N)
    g.ellipse((6, 8, 10, 12), fill=NEGRO)
    g.line((4, 15, 1, 12), fill=ROJO); g.line((12, 15, 15, 12), fill=NEGRO)
    return im


# ---------------------------------------------------------------- por mesa
ICONOS = {}


def ic(id):
    def deco(f):
        ICONOS[id] = f; return f
    return deco


@ic('tornillo_banco')
def _():
    im, g = L()
    g.rectangle((2, 5, 7, 12), fill=FE_O, outline=N); g.rectangle((9, 5, 14, 12), fill=FE_O, outline=N)
    g.line((1, 8, 15, 8), fill=FE_C, width=2); g.rectangle((0, 6, 1, 10), fill=NEGRO)
    g.rectangle((3, 12, 13, 14), fill=NEGRO)
    return im


@ic('juego_herramientas')
def _():
    im, g = L()
    g.rounded_rectangle((1, 6, 15, 14), 1, fill=ROJO, outline=N)
    g.line((5, 6, 5, 3), fill=N); g.line((11, 6, 11, 3), fill=N); g.line((5, 3, 11, 3), fill=N)
    g.line((3, 9, 13, 9), fill=(150, 30, 28, 255))
    g.rectangle((7, 10, 9, 11), fill=FE_C)
    return im


ICONOS['lampara_trabajo'] = lambda: lampara()


@ic('guarda_sierra')
def _():
    im, g = L()
    g.ellipse((3, 5, 13, 15), fill=FE_C, outline=N); g.ellipse((7, 9, 9, 11), fill=N)
    g.pieslice((1, 2, 15, 16), 180, 360, fill=(240, 200, 50, 220), outline=N)
    return im


ICONOS['extractor_aserrin'] = extractor


@ic('sierra_electrica')
def _():
    im, g = L()
    g.rounded_rectangle((1, 4, 10, 11), 2, fill=AZUL, outline=N)
    g.ellipse((8, 4, 15, 11), fill=FE_C, outline=N); g.ellipse((11, 7, 12, 8), fill=N)
    g.rectangle((3, 11, 6, 15), fill=NEGRO)
    return im


@ic('crisol')
def _():
    im, g = L()
    g.polygon([(2, 3), (14, 3), (12, 14), (4, 14)], fill=(120, 120, 128, 255), outline=N)
    g.polygon([(3, 5), (13, 5), (12, 9), (4, 9)], fill=NAR)
    g.line((3, 5, 13, 5), fill=(255, 220, 120, 255))
    return im


@ic('fuelle')
def _():
    im, g = L()
    g.polygon([(1, 8), (10, 2), (10, 14)], fill=MAD_O, outline=N)
    g.polygon([(3, 8), (9, 4), (9, 12)], fill=(150, 90, 60, 255))
    g.rectangle((10, 6, 15, 10), fill=FE_O, outline=N)
    return im


ICONOS['campana'] = extractor


@ic('soldadora_inversora')
def _():
    im, g = L()
    g.rectangle((2, 4, 14, 14), fill=AZUL, outline=N)
    g.rectangle((4, 6, 10, 9), fill=(40, 60, 80, 255)); g.rectangle((5, 7, 8, 8), fill=(120, 255, 160, 255))
    g.ellipse((11, 10, 13, 12), fill=AMAR); g.line((5, 4, 11, 4), fill=NEGRO); g.line((5, 2, 11, 2), fill=NEGRO)
    return im


ICONOS['extractor_humo'] = extractor


@ic('mesa_sujecion')
def _():
    im, g = L()
    g.rectangle((1, 8, 15, 10), fill=FE_O, outline=N)
    g.line((3, 10, 3, 15), fill=N); g.line((13, 10, 13, 15), fill=N)
    g.polygon([(5, 2), (11, 2), (11, 4), (9, 4), (9, 8), (7, 8), (7, 4), (5, 4)], fill=FE_C, outline=N)
    return im


@ic('gato_hidraulico')
def _():
    im, g = L()
    g.rectangle((1, 12, 15, 15), fill=ROJO, outline=N)
    g.rectangle((5, 6, 9, 12), fill=FE_C, outline=N); g.rectangle((3, 4, 11, 6), fill=FE_O, outline=N)
    g.line((10, 12, 15, 8), fill=NEGRO, width=1)
    return im


@ic('compresor')
def _():
    im, g = L()
    g.rounded_rectangle((1, 6, 13, 13), 3, fill=ROJO, outline=N)
    g.ellipse((3, 12, 6, 15), fill=NEGRO); g.ellipse((9, 12, 12, 15), fill=NEGRO)
    g.ellipse((9, 2, 14, 7), fill=BLANCO, outline=N); g.line((11, 4, 12, 5), fill=N)
    return im


ICONOS['extintor'] = extintor
ICONOS['campana_cocina'] = extractor
ICONOS['extintor_cocina'] = extintor


@ic('olla_expres')
def _():
    im, g = L()
    g.rounded_rectangle((2, 6, 14, 14), 2, fill=FE_C, outline=N)
    g.rectangle((1, 5, 15, 7), fill=FE_O, outline=N)
    g.rectangle((7, 2, 9, 5), fill=NEGRO); g.line((14, 8, 15, 8), fill=NEGRO)
    g.line((6, 1, 6, 0), fill=(220, 220, 220, 255)); g.line((10, 1, 10, 0), fill=(220, 220, 220, 255))
    return im


@ic('juego_agujas')
def _():
    im, g = L()
    g.rounded_rectangle((2, 9, 14, 15), 2, fill=ROJO, outline=N)
    for x in (4, 7, 10, 13): g.line((x, 1, x - 1, 10), fill=FE_C); g.point((x, 2), fill=N)
    return im


@ic('carrete_grande')
def _():
    im, g = L()
    g.rectangle((3, 1, 13, 3), fill=MAD, outline=N); g.rectangle((3, 13, 13, 15), fill=MAD, outline=N)
    g.rectangle((5, 3, 11, 13), fill=(60, 110, 200, 255))
    for y in range(4, 13, 2): g.line((5, y, 11, y), fill=(40, 80, 160, 255))
    return im


@ic('maquina_coser')
def _():
    im, g = L()
    g.rectangle((1, 12, 15, 14), fill=MAD_O, outline=N)
    g.rectangle((2, 3, 5, 12), fill=BLANCO, outline=N); g.rectangle((2, 3, 13, 6), fill=BLANCO, outline=N)
    g.line((11, 6, 11, 11), fill=FE_O); g.ellipse((12, 1, 15, 5), fill=NEGRO)
    return im


@ic('autoclave')
def _():
    im, g = L()
    g.rounded_rectangle((1, 3, 15, 14), 2, fill=FE_C, outline=N)
    g.ellipse((4, 5, 12, 12), fill=FE, outline=N); g.ellipse((6, 7, 10, 10), fill=(120, 200, 230, 255))
    g.rectangle((12, 4, 14, 6), fill=ROJO)
    return im


ICONOS['lampara_quirurgica'] = lambda: lampara((200, 240, 255, 255))
ICONOS['bascula_precision'] = bascula


@ic('lupa_luz')
def _():
    im, g = L()
    g.ellipse((2, 1, 12, 11), fill=(190, 225, 240, 255), outline=N, width=2)
    g.line((10, 10, 15, 15), fill=NEGRO, width=3)
    g.point([(5, 4), (6, 3)], fill=BLANCO)
    return im


ICONOS['multimetro'] = multimetro
ICONOS['extractor_humo_elec'] = extractor


@ic('pared_antiexplosion')
def _():
    im, g = L()
    g.rectangle((1, 2, 15, 14), fill=(110, 120, 90, 255), outline=N)
    for x, y in ((3, 4), (12, 4), (3, 11), (12, 11)): g.point((x, y), fill=FE_C)
    g.line((1, 8, 15, 8), fill=(80, 90, 60, 255))
    g.polygon([(6, 5), (10, 5), (8, 7)], fill=AMAR)
    return im


ICONOS['bascula_polvora'] = bascula


@ic('prensa_progresiva')
def _():
    im, g = L()
    g.rectangle((2, 13, 14, 15), fill=FE_O, outline=N)
    g.rectangle((6, 2, 10, 13), fill=FE, outline=N)
    g.ellipse((3, 5, 13, 9), fill=FE_O, outline=N)
    g.line((10, 3, 15, 1), fill=NEGRO, width=2)
    for x in (4, 8, 12): g.rectangle((x - 1, 9, x, 10), fill=AMAR)
    return im


@ic('equipo_oxiacetileno')
def _():
    im, g = L()
    g.rounded_rectangle((2, 3, 6, 15), 2, fill=(60, 130, 70, 255), outline=N)     # oxígeno (verde)
    g.rounded_rectangle((8, 3, 12, 15), 2, fill=(170, 40, 36, 255), outline=N)    # acetileno (rojo)
    g.rectangle((3, 1, 5, 3), fill=FE_O); g.rectangle((9, 1, 11, 3), fill=FE_O)
    g.line((5, 2, 14, 6), fill=NEGRO); g.line((14, 6, 15, 8), fill=AMAR)
    return im


@ic('quemador_gas')
def _():
    im, g = L()
    g.rounded_rectangle((1, 6, 7, 15), 2, fill=(220, 220, 220, 255), outline=N)    # tanque LP
    g.rectangle((3, 4, 5, 6), fill=FE_O)
    g.line((5, 5, 11, 9), fill=NEGRO)
    g.rectangle((9, 9, 15, 12), fill=FE_O, outline=N)
    g.polygon([(10, 9), (12, 4), (14, 9)], fill=(80, 140, 255, 255))
    return im


# mesa -> (id de mejora, nombre, efecto)
MEJORAS = {
    'Mesa de trabajo': [('tornillo_banco', 'Tornillo de banco', '−50 % accidentes'), ('juego_herramientas', 'Juego de herramientas', '−40 % desgaste'),
                        ('lampara_trabajo', 'Lámpara de trabajo', '−50 % fallas')],
    'Banco de carpintero': [('guarda_sierra', 'Guarda de sierra', '−50 % accidentes'), ('extractor_aserrin', 'Extractor de aserrín', '−40 % suciedad'),
                            ('sierra_electrica', 'Sierra eléctrica', '20 %: rinde 1 más')],
    'Fragua y yunque': [('crisol', 'Crisol de alta temperatura', 'Netherita'), ('fuelle', 'Fuelle mecánico', '−40 % desgaste'),
                        ('campana', 'Campana extractora', '−40 % escoria y humo')],
    'Soldadura': [('soldadora_inversora', 'Soldadora inverter', '−50 % fallas'), ('extractor_humo', 'Extractor de humo', '−40 % suciedad'),
                  ('mesa_sujecion', 'Mesa de sujeción', '−50 % accidentes')],
    'Taller mecánico': [('gato_hidraulico', 'Gato hidráulico', '−40 % desgaste'), ('compresor', 'Compresor', '−50 % fallas'),
                        ('extintor', 'Extintor', '−70 % fuego')],
    'Cocina': [('campana_cocina', 'Campana', '−40 % suciedad'), ('extintor_cocina', 'Extintor', '−70 % accidentes'),
               ('olla_expres', 'Olla exprés', '20 %: rinde 1 más')],
    'Costura': [('juego_agujas', 'Juego de agujas', '−50 % fallas'), ('carrete_grande', 'Carrete grande', '−40 % desgaste'),
                ('maquina_coser', 'Máquina de coser', 'Recetas de nivel alto')],
    'Medicina': [('autoclave', 'Autoclave', '−50 % accidentes, −40 % suciedad'), ('lampara_quirurgica', 'Lámpara quirúrgica', '−50 % fallas'),
                 ('bascula_precision', 'Báscula de precisión', '20 %: rinde 1 más')],
    'Banco de electrónica': [('lupa_luz', 'Lupa con luz', '−50 % accidentes'), ('multimetro', 'Multímetro digital', '−50 % fallas'),
                             ('extractor_humo_elec', 'Extractor de humo', '−40 % suciedad')],
    'Banco de munición': [('pared_antiexplosion', 'Pared antiexplosión', '−70 % accidentes'), ('bascula_polvora', 'Báscula de pólvora', '−50 % fallas'),
                          ('prensa_progresiva', 'Prensa progresiva', '20 %: rinde 1 más')],
}


# Versiones alternativas de un espacio (mismo espacio que la de MEJORAS con ese índice)
ALT_MEJORAS = {
    'Soldadura': [(0, 'equipo_oxiacetileno', 'Equipo de oxiacetileno', 'Suelda sin corriente, gasta gas')],
    'Fragua y yunque': [(1, 'quemador_gas', 'Quemador de gas', 'Calienta con gas LP, −50 % escoria')],
}


def hoja(salida):
    esc = 4
    f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    fb = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14)
    col_w, row_h = 300, 104
    W, H = col_w * 2 + 20, row_h * 5 + 20
    im = Image.new('RGB', (W, H), (40, 38, 36)); d = ImageDraw.Draw(im)
    for i, (mesa, mej) in enumerate(MEJORAS.items()):
        x0, y0 = 10 + (i % 2) * col_w, 10 + (i // 2) * row_h
        d.text((x0, y0), mesa, fill=(255, 215, 150), font=fb)
        for j, (mid, nom, efe) in enumerate(mej):
            x = x0 + j * 96
            d.rectangle((x, y0 + 20, x + 16 * esc + 4, y0 + 20 + 16 * esc + 4), fill=(139, 139, 139), outline=(55, 55, 55))
            ico = ICONOS[mid]().resize((16 * esc, 16 * esc), Image.NEAREST)
            im.paste(ico, (x + 2, y0 + 22), ico)
            d.text((x, y0 + 88), nom[:15], fill=(230, 230, 230), font=f)
    im.save(salida)


def main():
    os.makedirs(OUT, exist_ok=True)
    for mesa, mej in MEJORAS.items():
        for mid, _, _ in mej:
            ICONOS[mid]().save(os.path.join(OUT, 'mejora_' + mid + '.png'))
    for mesa, alts in ALT_MEJORAS.items():
        for _, mid, _, _ in alts:
            ICONOS[mid]().save(os.path.join(OUT, 'mejora_' + mid + '.png'))
    if '--hoja' in sys.argv: hoja(sys.argv[sys.argv.index('--hoja') + 1])
    print(sum(len(m) for m in MEJORAS.values()), 'mejoras')


if __name__ == '__main__':
    main()
