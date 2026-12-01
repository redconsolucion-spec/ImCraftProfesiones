"""Íconos de los moodles (padecimientos en pantalla, como en Project Zomboid): 16x16, un ícono por tipo.
Salida: src/main/resources/assets/imcraftprof/textures/gui/moodles/<tipo>.png
Con --vista salida.png dibuja cómo se verían en la pantalla.
Uso: python3 tools/moodles.py [--vista salida.png]"""
import os, sys
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof',
                   'textures', 'gui', 'moodles')
N = (20, 16, 14, 255)          # contorno
B = (245, 242, 232, 255)       # blanco hueso
PIEL, PIEL_O = (226, 170, 128, 255), (176, 120, 86, 255)
ROJO, ROJO_O = (206, 40, 36, 255), (130, 18, 18, 255)


def lienzo():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def ojos():
    im, g = lienzo()
    g.polygon([(1, 8), (5, 4), (11, 4), (15, 8), (11, 12), (5, 12)], fill=B, outline=N)
    g.ellipse((5, 5, 11, 11), fill=(70, 120, 180, 255), outline=N)
    g.ellipse((7, 7, 9, 9), fill=N)
    g.line((4, 13, 7, 10), fill=ROJO); g.line((12, 3, 10, 6), fill=ROJO)
    return im


def pulmones():
    im, g = lienzo()
    g.line((8, 1, 8, 6), fill=N, width=2)
    g.ellipse((1, 4, 8, 15), fill=(214, 120, 130, 255), outline=N)
    g.ellipse((8, 4, 15, 15), fill=(214, 120, 130, 255), outline=N)
    g.point([(4, 9), (5, 11), (11, 8), (12, 11)], fill=(90, 70, 70, 255))
    return im


def mano(color=PIEL, borde=PIEL_O):
    im, g = lienzo()
    g.rectangle((4, 7, 12, 15), fill=color, outline=N)
    for x in (4, 6, 8, 10):
        g.rectangle((x, 2 + (x == 4) * 2, x + 2, 8), fill=color, outline=N)
    g.rectangle((1, 8, 4, 11), fill=color, outline=N)
    return im, g


def manos():
    im, g = mano()
    g.ellipse((6, 9, 11, 13), fill=ROJO)
    g.line((7, 0, 6, 2), fill=(255, 150, 40, 255)); g.line((10, 0, 11, 2), fill=(255, 150, 40, 255))
    return im


def oidos():
    im, g = lienzo()
    g.arc((3, 1, 13, 15), 200, 160, fill=N, width=2)
    g.pieslice((4, 2, 12, 14), 270, 90, fill=PIEL, outline=N)
    g.arc((6, 5, 10, 11), 280, 80, fill=PIEL_O)
    g.line((1, 4, 3, 12), fill=ROJO, width=1); g.line((14, 2, 2, 14), fill=ROJO, width=2)
    return im


def intoxicacion():
    im, g = lienzo()
    g.ellipse((3, 1, 13, 11), fill=B, outline=N)
    g.rectangle((5, 10, 11, 14), fill=B, outline=N)
    g.ellipse((5, 4, 7, 7), fill=N); g.ellipse((9, 4, 11, 7), fill=N)
    g.line((6, 12, 6, 14), fill=N); g.line((8, 12, 8, 14), fill=N); g.line((10, 12, 10, 14), fill=N)
    g.rectangle((0, 12, 3, 15), fill=(120, 190, 60, 255))
    return im


def infeccion():
    im, g = lienzo()
    g.ellipse((3, 3, 13, 13), fill=(110, 170, 60, 255), outline=N)
    for x, y in ((8, 0), (8, 16), (0, 8), (16, 8), (2, 2), (14, 2), (2, 14), (14, 14)):
        g.line((8, 8, x, y), fill=N)
        g.ellipse((x - 1, y - 1, x + 1, y + 1), fill=(110, 170, 60, 255))
    g.ellipse((4, 4, 12, 12), fill=(110, 170, 60, 255), outline=N)
    g.point([(6, 7), (9, 6), (10, 10), (7, 10)], fill=(60, 100, 30, 255))
    return im


def espalda():
    im, g = lienzo()
    for i, y in enumerate(range(1, 16, 3)):
        g.rounded_rectangle((5, y, 11, y + 2), 1, fill=B, outline=N)
    g.line((3, 6, 13, 10), fill=ROJO, width=1)
    g.line((12, 4, 14, 2), fill=ROJO); g.line((3, 12, 1, 14), fill=ROJO)
    return im


def dedos():
    im, g = mano()
    g.rectangle((8, 2, 10, 6), fill=B, outline=N)        # dedo vendado
    g.line((8, 4, 10, 4), fill=(190, 180, 160, 255))
    g.point((11, 3), fill=ROJO)
    return im


def nervios():
    im, g = lienzo()
    g.polygon([(9, 0), (3, 9), (7, 9), (5, 16), (13, 6), (9, 6), (11, 0)], fill=(250, 210, 50, 255), outline=N)
    return im


def piel():
    im, g = lienzo()
    g.polygon([(8, 1), (13, 8), (13, 12), (8, 15), (3, 12), (3, 8)], fill=(255, 140, 30, 255), outline=N)
    g.polygon([(8, 6), (11, 10), (8, 14), (5, 10)], fill=(255, 220, 80, 255))
    return im


def cabeza():
    im, g = lienzo()
    g.ellipse((3, 4, 13, 15), fill=PIEL, outline=N)
    g.rectangle((5, 6, 6, 7), fill=N); g.rectangle((10, 6, 11, 7), fill=N)
    g.ellipse((10, 9, 13, 12), fill=(180, 80, 160, 255))   # chichón
    for x, y in ((2, 1), (8, 0), (14, 2)):
        g.line((x - 1, y + 1, x + 1, y + 1), fill=(250, 210, 50, 255)); g.line((x, y, x, y + 2), fill=(250, 210, 50, 255))
    return im


def estres():
    im, g = lienzo()
    g.ellipse((2, 2, 14, 14), fill=(240, 220, 120, 255), outline=N)
    g.ellipse((5, 5, 7, 8), fill=B, outline=N); g.ellipse((9, 5, 11, 8), fill=B, outline=N)
    g.ellipse((6, 10, 10, 13), fill=N)
    g.polygon([(13, 3), (15, 7), (12, 7)], fill=(120, 190, 240, 255))  # gota de sudor
    return im


ICONOS = {'ojos': ojos, 'pulmones': pulmones, 'manos': manos, 'oidos': oidos, 'intoxicacion': intoxicacion,
          'infeccion': infeccion, 'espalda': espalda, 'dedos': dedos, 'nervios': nervios, 'piel': piel,
          'cabeza': cabeza, 'estres': estres}
# Fondo por etapa (leve, moderado, grave, severo), igual que en client/Moodles.java
FONDO = [(200, 180, 50), (210, 122, 30), (176, 42, 42), (60, 10, 10)]


def vista(salida):
    from PIL import ImageFont
    W, H = 860, 480
    im = Image.new('RGB', (W, H), (120, 160, 200))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 300, W, H), fill=(96, 140, 60)); d.rectangle((0, 300, W, 316), fill=(110, 80, 50))
    ejemplo = [('ojos', 3), ('pulmones', 4), ('manos', 2), ('oidos', 1), ('estres', 3)]
    esc = 2
    x0 = W - 4 - 22 * esc
    y = H // 2 - len(ejemplo) * 24 * esc // 2
    f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    for tipo, e in ejemplo:
        c = FONDO[e - 1]
        d.rectangle((x0, y, x0 + 20 * esc, y + 20 * esc), fill=c, outline=(255, 60, 60) if e == 4 else (20, 16, 14))
        ic = ICONOS[tipo]().resize((16 * esc, 16 * esc), Image.NEAREST)
        im.paste(ic, (x0 + 2 * esc, y + 2 * esc), ic)
        y += 24 * esc
    # tooltip del inventario
    tx, ty = 470, 170
    lineas = [('Pulmones dañados (severo)', (255, 85, 85)), ('Toses sangre y te quedas sin aire al correr;', (200, 200, 200)),
              ('la tos atrae zombies.', (200, 200, 200)), ('Ya no se quita.', (170, 0, 0))]
    d.rectangle((tx, ty, tx + 330, ty + 16 * len(lineas) + 10), fill=(16, 0, 16), outline=(80, 0, 200))
    for i, (t, c) in enumerate(lineas): d.text((tx + 8, ty + 6 + i * 16), t, fill=c, font=f)
    d.text((10, 10), 'Moodles a la derecha (vista ilustrativa, escala 2)', fill=(255, 255, 255), font=f)
    im.save(salida)


def main():
    os.makedirs(OUT, exist_ok=True)
    for k, f in ICONOS.items(): f().save(os.path.join(OUT, k + '.png'))
    if '--vista' in sys.argv: vista(sys.argv[sys.argv.index('--vista') + 1])
    print(len(ICONOS), 'íconos')


if __name__ == '__main__':
    main()
