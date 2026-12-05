"""Íconos realistas de las heridas para la silueta de «Mi personaje» (5.22.0).

Uno por tipo (32×32, fondo transparente), pintados a 4× con sombreado, relieve y textura de piel/sangre y
reducidos con suavizado: mordida, bala, fractura, laceración, quemadura, flecha, cortada, rasguño y golpe.
Además `venda.png` (gasa con trama) y `venda_sucia.png` para las entregas siguientes.

Uso: python3 tools/heridas_iconos.py   → escribe en src/main/resources/assets/imcraftprof/textures/gui/heridas/
"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter, ImageChops

S = 128          # lienzo de trabajo (4×)
OUT = 32
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                    'imcraftprof', 'textures', 'gui', 'heridas')


def lienzo():
    return Image.new('RGBA', (S, S), (0, 0, 0, 0))


def ruido(im, amp, semilla, mascara=None):
    """Grano de piel/costra: varía el brillo píxel a píxel sobre lo pintado."""
    rng = random.Random(semilla)
    px = im.load()
    for y in range(S):
        for x in range(S):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            d = rng.uniform(-amp, amp)
            px[x, y] = (max(0, min(255, int(r + d))), max(0, min(255, int(g + d * 0.8))), max(0, min(255, int(b + d * 0.7))), a)
    return im


def mancha(d, cx, cy, rx, ry, color, pasos=10, brillo=0.35):
    """Elipse con degradado radial (centro más claro u oscuro según brillo) para dar volumen."""
    for i in range(pasos, 0, -1):
        t = i / pasos
        c = tuple(int(min(255, max(0, color[k] * (1 + brillo * (1 - t) - 0.15 * t)))) for k in range(3)) + (color[3] if len(color) > 3 else 255,)
        d.ellipse((cx - rx * t, cy - ry * t, cx + rx * t, cy + ry * t), fill=c)


def sombra(im, desplaz=(3, 4), radio=4, opac=110):
    """Sombra suave abajo a la derecha para que se vea encima de la silueta."""
    a = im.split()[3]
    s = Image.new('RGBA', im.size, (0, 0, 0, 0))
    s.putalpha(a.point(lambda v: v * opac // 255))
    s = s.filter(ImageFilter.GaussianBlur(radio))
    base = Image.new('RGBA', im.size, (0, 0, 0, 0))
    base.alpha_composite(s, desplaz)
    base.alpha_composite(im)
    return base


def gota(d, x, y, r, color=(120, 8, 10, 255)):
    d.ellipse((x - r, y - r, x + r, y + r), fill=color)
    d.polygon([(x - r * 0.8, y - r * 0.3), (x, y - r * 2.4), (x + r * 0.8, y - r * 0.3)], fill=color)
    d.ellipse((x - r * 0.45, y - r * 0.55, x - r * 0.05, y - r * 0.15), fill=(230, 120, 120, 200))  # brillo


def piel_irritada(d, cx, cy, rx, ry):
    mancha(d, cx, cy, rx, ry, (196, 96, 84, 150), 12, -0.2)


# ---------------------------------------------------------------- tipos

def mordida():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 64, 64, 56, 50)
    mancha(d, 64, 64, 40, 34, (150, 40, 44, 210), 10, -0.25)       # moretón alrededor
    # arcada de dientes: dos arcos de pinchazos
    for arriba in (True, False):
        for i in range(7):
            ang = math.radians(200 + i * 20) if arriba else math.radians(20 + i * 20)
            x = 64 + math.cos(ang) * 34
            y = 64 + math.sin(ang) * 24
            mancha(d, x, y, 6.5, 7.5, (70, 4, 8, 255), 6, 0.6)
            d.ellipse((x - 2.5, y - 3, x + 1, y), fill=(40, 0, 2, 255))
    gota(d, 46, 98, 6); gota(d, 78, 104, 5); gota(d, 62, 112, 4)
    return sombra(ruido(im, 18, 1))


def bala():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 64, 64, 46, 46)
    mancha(d, 64, 64, 30, 30, (130, 30, 30, 235), 10, -0.3)        # anillo de contusión
    mancha(d, 64, 64, 15, 15, (30, 6, 6, 255), 8, 0.1)             # orificio
    d.ellipse((57, 55, 67, 63), fill=(12, 0, 0, 255))
    # tatuaje de pólvora
    rng = random.Random(7)
    for _ in range(40):
        a = rng.uniform(0, 6.283); r = rng.uniform(18, 34)
        x, y = 64 + math.cos(a) * r, 64 + math.sin(a) * r
        d.ellipse((x - 1.4, y - 1.4, x + 1.4, y + 1.4), fill=(40, 30, 30, 220))
    gota(d, 70, 100, 7); gota(d, 58, 114, 4)
    return sombra(ruido(im, 14, 2))


def fractura():
    im = lienzo(); d = ImageDraw.Draw(im)
    mancha(d, 64, 66, 56, 34, (98, 60, 112, 190), 12, -0.2)        # hematoma morado
    # hueso partido en dos con astillas
    for lado in (-1, 1):
        x0 = 64 + lado * 6
        x1 = 64 + lado * 52
        d.rounded_rectangle((min(x0, x1), 54, max(x0, x1), 74), 8, fill=(226, 218, 196, 255))
        d.ellipse((x1 - 13, 44, x1 + 13, 66), fill=(232, 224, 204, 255))
        d.ellipse((x1 - 13, 62, x1 + 13, 84), fill=(232, 224, 204, 255))
        d.line((min(x0, x1) + 4, 58, max(x0, x1) - 4, 58), fill=(250, 246, 232, 255), width=3)   # brillo
        d.line((min(x0, x1) + 4, 72, max(x0, x1) - 4, 72), fill=(176, 166, 142, 255), width=3)   # sombra
    # borde astillado
    d.polygon([(58, 52), (66, 62), (56, 66), (64, 76), (54, 76), (50, 52)], fill=(208, 196, 170, 255))
    d.polygon([(70, 52), (62, 60), (72, 66), (64, 76), (78, 76), (76, 52)], fill=(214, 202, 176, 255))
    d.line((60, 50, 68, 80), fill=(120, 20, 20, 255), width=3)
    return sombra(ruido(im, 10, 3))


def laceracion():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 64, 64, 58, 34)
    pts = [(10, 70), (26, 58), (38, 68), (52, 54), (66, 66), (80, 52), (94, 64), (106, 54), (118, 62)]
    d.line(pts, fill=(90, 10, 12, 255), width=16, joint='curve')
    d.line(pts, fill=(150, 26, 30, 255), width=9, joint='curve')
    d.line([(x, y - 2) for x, y in pts], fill=(206, 80, 80, 255), width=2)
    for x, y in pts[1:-1:2]:
        d.line((x, y + 6, x + 2, y + 16), fill=(120, 8, 10, 255), width=4)
    gota(d, 54, 92, 6); gota(d, 88, 88, 5)
    return sombra(ruido(im, 16, 4))


def quemadura():
    im = lienzo(); d = ImageDraw.Draw(im)
    mancha(d, 64, 64, 58, 52, (214, 96, 70, 220), 14, -0.15)       # eritema
    mancha(d, 60, 66, 40, 34, (150, 44, 28, 240), 12, -0.2)
    mancha(d, 56, 68, 22, 18, (40, 22, 18, 255), 8, 0.15)          # carbonizado
    for x, y, r in ((86, 50, 10), (88, 80, 8), (40, 44, 7), (74, 96, 6)):   # ampollas
        mancha(d, x, y, r, r * 0.85, (246, 214, 170, 235), 6, 0.45)
        d.ellipse((x - r * 0.5, y - r * 0.6, x - r * 0.1, y - r * 0.2), fill=(255, 250, 236, 230))
    return sombra(ruido(im, 20, 5))


def flecha():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 70, 74, 36, 32)
    mancha(d, 70, 74, 14, 13, (60, 6, 8, 255), 6, 0.2)
    # astil de madera saliendo en diagonal con plumas
    d.line((70, 74, 22, 22), fill=(92, 62, 34, 255), width=9)
    d.line((70, 74, 22, 22), fill=(146, 104, 62, 255), width=5)
    d.line((68, 70, 24, 24), fill=(186, 146, 100, 255), width=1)
    for k in (0, 1):
        o = k * 10
        d.polygon([(32 - o, 32 - o), (12 - o, 30 - o), (18 - o, 22 - o)], fill=(220, 220, 214, 255))
        d.polygon([(32 - o, 32 - o), (30 - o, 12 - o), (22 - o, 18 - o)], fill=(186, 186, 180, 255))
    gota(d, 78, 102, 6)
    return sombra(ruido(im, 12, 6))


def cortada():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 64, 64, 56, 22)
    d.line((14, 82, 114, 46), fill=(110, 10, 14, 255), width=8)
    d.line((14, 82, 114, 46), fill=(176, 34, 38, 255), width=4)
    d.line((16, 79, 112, 43), fill=(226, 120, 120, 255), width=1)
    for x in (40, 62, 86):
        y = 82 - (x - 14) * 0.36
        d.line((x, y + 4, x + 1, y + 16), fill=(120, 8, 10, 255), width=3)
    gota(d, 64, 100, 5)
    return sombra(ruido(im, 12, 7))


def rasguno():
    im = lienzo(); d = ImageDraw.Draw(im)
    piel_irritada(d, 64, 64, 54, 40)
    for k in range(3):
        o = (k - 1) * 18
        pts = [(28 + o, 22), (44 + o, 52), (58 + o, 80), (70 + o, 104)]
        d.line(pts, fill=(170, 40, 42, 255), width=6, joint='curve')
        d.line(pts, fill=(230, 120, 116, 255), width=2, joint='curve')
    return sombra(ruido(im, 14, 8))


def golpe():
    im = lienzo(); d = ImageDraw.Draw(im)
    mancha(d, 64, 64, 54, 48, (176, 150, 70, 120), 12, -0.1)       # borde amarillo verdoso
    mancha(d, 64, 64, 44, 38, (96, 54, 120, 220), 12, -0.15)       # morado
    mancha(d, 60, 62, 24, 20, (60, 28, 86, 240), 8, -0.1)
    return sombra(ruido(im, 16, 9))


def venda(sucia=False):
    im = lienzo(); d = ImageDraw.Draw(im)
    d.rounded_rectangle((8, 40, 120, 88), 10, fill=(236, 234, 226, 255))
    for x in range(10, 120, 6):                                   # trama de gasa
        d.line((x, 42, x, 86), fill=(214, 210, 200, 255), width=1)
    for y in range(42, 88, 6):
        d.line((10, y, 118, y), fill=(218, 214, 204, 255), width=1)
    d.line((12, 44, 116, 44), fill=(252, 252, 248, 255), width=3)
    d.line((12, 85, 116, 85), fill=(190, 186, 176, 255), width=3)
    if sucia:
        mancha(d, 62, 64, 26, 16, (150, 30, 30, 200), 10, -0.2)
        mancha(d, 90, 70, 14, 10, (120, 90, 50, 160), 8, -0.1)
    return sombra(ruido(im, 8, 10 + sucia))


ICONOS = {'mordida': mordida, 'bala': bala, 'fractura': fractura, 'laceracion': laceracion, 'quemadura': quemadura,
          'flecha': flecha, 'cortada': cortada, 'rasguno': rasguno, 'golpe': golpe,
          'venda': venda, 'venda_sucia': lambda: venda(True)}


def main():
    os.makedirs(RAIZ, exist_ok=True)
    for nombre, f in ICONOS.items():
        f().resize((OUT, OUT), Image.LANCZOS).save(os.path.join(RAIZ, nombre + '.png'))
    print(len(ICONOS), 'íconos en', os.path.normpath(RAIZ))


if __name__ == '__main__':
    main()
