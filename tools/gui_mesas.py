"""Fondos de las ventanas de las mesas (con la forma de cada mesa) y del horno de la fragua.
Salida: src/main/resources/assets/imcraftprof/textures/gui/mesas/<mesa>.png (288x200) y fragua_horno.png (288x256).
Las posiciones de los espacios coinciden con MesaMenu (crafteo de vanilla + panel) y FraguaMenu.
Uso: python3 tools/gui_mesas.py [--vista salida.png]"""
import os, random, sys
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'imcraftprof', 'textures', 'gui', 'mesas')
OX, OY = 8, 16           # la textura empieza en (leftPos - 8, topPos - 16)
PANEL_X = 180
TW, TH = 288, 200


def slot(d, x, y, s=18, fondo=(139, 139, 139)):
    """Marco de espacio estilo Minecraft; (x, y) = esquina del objeto (16x16) en coordenadas de la ventana."""
    x, y = x - 1 + OX, y - 1 + OY
    d.rectangle((x, y, x + s - 1, y + s - 1), fill=fondo)
    d.line((x, y, x + s - 1, y), fill=(55, 55, 55)); d.line((x, y, x, y + s - 1), fill=(55, 55, 55))
    d.line((x + 1, y + s - 1, x + s - 1, y + s - 1), fill=(255, 255, 255)); d.line((x + s - 1, y + 1, x + s - 1, y + s - 1), fill=(255, 255, 255))


def slot_grande(d, x, y):
    x, y = x - 5 + OX, y - 5 + OY
    d.rectangle((x, y, x + 25, y + 25), fill=(139, 139, 139))
    d.line((x, y, x + 25, y), fill=(55, 55, 55)); d.line((x, y, x, y + 25), fill=(55, 55, 55))
    d.line((x + 1, y + 25, x + 25, y + 25), fill=(255, 255, 255)); d.line((x + 25, y + 1, x + 25, y + 25), fill=(255, 255, 255))


def flecha(d, x, y, col):
    x, y = x + OX, y + OY
    d.polygon([(x, y + 5), (x + 14, y + 5), (x + 14, y + 1), (x + 22, y + 8), (x + 14, y + 15), (x + 14, y + 11), (x, y + 11)], fill=col)


def ruido(im, caja, base, var, seed, paso=1):
    r = random.Random(seed); d = ImageDraw.Draw(im)
    x0, y0, x1, y1 = caja
    for y in range(y0, y1, paso):
        for x in range(x0, x1, paso):
            if im.getpixel((x, y))[3] == 0: continue
            v = r.randint(-var, var)
            d.rectangle((x, y, x + paso - 1, y + paso - 1), fill=tuple(max(0, min(255, c + v)) for c in base) + (255,))


def tablas(d, caja, col, borde, alto=7):
    x0, y0, x1, y1 = caja
    for y in range(y0 + alto, y1, alto):
        d.line((x0 + 2, y, x1 - 2, y), fill=borde)


def remaches(d, caja, col=(200, 204, 210)):
    x0, y0, x1, y1 = caja
    for x in range(x0 + 4, x1 - 2, 12):
        for y in (y0 + 4, y1 - 5):
            d.rectangle((x, y, x + 1, y + 1), fill=col)


def base_crafteo(d, fondo_slots=(139, 139, 139)):
    for r in range(3):
        for c in range(3): slot(d, 30 + c * 18, 17 + r * 18, fondo=fondo_slots)
    slot_grande(d, 124, 35)
    for r in range(3):
        for c in range(9): slot(d, 8 + c * 18, 84 + r * 18, fondo=fondo_slots)
    for c in range(9): slot(d, 8 + c * 18, 142, fondo=fondo_slots)


def placa_titulo(d, col, borde):
    x0, x1 = OX + 88 - 44, OX + 88 + 44
    d.rounded_rectangle((x0, 0, x1, 15), 3, fill=col, outline=borde)


def panel(d, estilo):
    x0, y0, x1, y1 = OX + 176 + 2, OY + 14, OX + PANEL_X + 92, OY + 166
    if estilo == 'pizarra':
        d.polygon([(x0, y0 + 4), (x1, y0), (x1, y1), (x0, y1 - 2)], fill=(46, 62, 52), outline=(120, 90, 50))
        d.line((x0, y0 + 4, x1, y0), fill=(140, 104, 60), width=3)
    elif estilo == 'metal':
        d.rectangle((x0, y0, x1, y1), fill=(84, 88, 94), outline=(40, 42, 46)); remaches(d, (x0, y0, x1, y1))
    elif estilo == 'blanco':
        d.rounded_rectangle((x0, y0, x1, y1), 4, fill=(70, 74, 80), outline=(30, 30, 34))
    elif estilo == 'pcb':
        d.rectangle((x0, y0, x1, y1), fill=(24, 70, 40), outline=(12, 40, 22))
        for i in range(6): d.line((x0 + 4, y0 + 20 + i * 22, x1 - 4, y0 + 24 + i * 22), fill=(60, 140, 80))
    elif estilo == 'militar':
        d.rectangle((x0, y0, x1, y1), fill=(70, 78, 52), outline=(36, 40, 26)); remaches(d, (x0, y0, x1, y1), (150, 150, 120))
    else:  # yunque / fierro
        d.rectangle((x0, y0, x1, y1), fill=(52, 50, 50), outline=(20, 20, 20))
    for i in range(3): slot(d, PANEL_X + 8 + i * 22, 98, fondo=(110, 116, 110))
    slot(d, PANEL_X + 8, 142, fondo=(110, 116, 110))


def mesa(id, cuerpo, borde, estilo_panel, deco=None, patas=True, fondo_slots=(139, 139, 139), titulo=None):
    im = Image.new('RGBA', (TW, TH), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if patas:
        d.rectangle((OX + 14, OY + 160, OX + 24, OY + 180), fill=borde); d.rectangle((OX + 152, OY + 160, OX + 162, OY + 180), fill=borde)
    d.rounded_rectangle((OX - 6, OY - 4, OX + 182, OY + 170), 6, fill=cuerpo + (255,), outline=borde)
    ruido(im, (OX - 5, OY - 3, OX + 182, OY + 170), cuerpo, 6, hash(id) % 1000, 2)
    d = ImageDraw.Draw(im)
    if deco: deco(im, d)
    base_crafteo(d, fondo_slots)
    flecha(d, 90, 35, borde)
    placa_titulo(d, *(titulo or (borde, (20, 16, 12))))
    panel(d, estilo_panel)
    return im


# ---------------------------------------------------------------- decoraciones
def deco_madera(im, d):
    tablas(d, (OX - 6, OY - 4, OX + 182, OY + 170), None, (150, 116, 72))


def deco_cocina(im, d):
    for x in (OX + 8, OX + 150):
        d.ellipse((x, OY + 2, x + 18, OY + 12), outline=(60, 60, 64), width=2)
    d.rectangle((OX + 4, OY + 76, OX + 172, OY + 78), fill=(200, 200, 204))


def deco_costura(im, d):
    tablas(d, (OX - 6, OY - 4, OX + 182, OY + 170), None, (150, 116, 72))
    d.rectangle((OX - 6, OY + 160, OX + 182, OY + 168), fill=(60, 110, 170))
    for x in range(OX - 4, OX + 182, 6): d.point((x, OY + 164), fill=(230, 230, 230))


def deco_medicina(im, d):
    d.rectangle((OX + 150, OY + 2, OX + 156, OY + 16), fill=(200, 40, 36)); d.rectangle((OX + 146, OY + 6, OX + 160, OY + 12), fill=(200, 40, 36))


def deco_pcb(im, d):
    r = random.Random(4)
    for _ in range(14):
        x, y = r.randint(OX, OX + 170), r.randint(OY, OY + 160)
        d.line((x, y, x + r.randint(10, 40), y), fill=(200, 170, 60)); d.ellipse((x - 1, y - 1, x + 1, y + 1), fill=(220, 200, 90))


def deco_metal(im, d):
    remaches(d, (OX - 6, OY - 4, OX + 182, OY + 170))


def deco_militar(im, d):
    remaches(d, (OX - 6, OY - 4, OX + 182, OY + 170), (150, 150, 120))
    d.text((OX + 148, OY + 2), '7.62', fill=(220, 200, 60))


def deco_yunque(im, d):
    remaches(d, (OX - 6, OY - 4, OX + 182, OY + 170), (120, 120, 120))


MESAS = {
    'mesa_trabajo': lambda: mesa('mesa_trabajo', (196, 160, 104), (100, 68, 38), 'pizarra', deco_madera, fondo_slots=(160, 130, 90)),
    'banco_carpintero': lambda: mesa('banco_carpintero', (206, 172, 116), (110, 76, 42), 'pizarra', deco_madera, fondo_slots=(165, 135, 95)),
    'fragua': lambda: mesa('fragua', (70, 68, 68), (24, 22, 22), 'fierro', deco_yunque, patas=False, titulo=((90, 40, 25), (255, 170, 90))),
    'soldadura': lambda: mesa('soldadura', (150, 154, 160), (70, 74, 80), 'metal', deco_metal),
    'taller_mecanico': lambda: mesa('taller_mecanico', (176, 52, 46), (100, 24, 20), 'metal', deco_metal),
    'cocina': lambda: mesa('cocina', (232, 232, 228), (110, 112, 118), 'blanco', deco_cocina, patas=False),
    'costura': lambda: mesa('costura', (196, 160, 104), (100, 68, 38), 'pizarra', deco_costura, fondo_slots=(160, 130, 90)),
    'medicina': lambda: mesa('medicina', (236, 238, 240), (150, 156, 164), 'blanco', deco_medicina, patas=False),
    'banco_electronica': lambda: mesa('banco_electronica', (40, 110, 64), (18, 56, 30), 'pcb', deco_pcb),
    'banco_municion': lambda: mesa('banco_municion', (96, 106, 72), (46, 52, 32), 'militar', deco_militar),
}


# ---------------------------------------------------------------- horno de la fragua
def fragua_horno():
    OXF, OYF = 10, 10
    W, H = 288, 256
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    def S(x, y, s=18, f=(139, 139, 139)):
        x, y = x - 1 + OXF, y - 1 + OYF
        d.rectangle((x, y, x + s - 1, y + s - 1), fill=f)
        d.line((x, y, x + s - 1, y), fill=(55, 55, 55)); d.line((x, y, x, y + s - 1), fill=(55, 55, 55))
        d.line((x + 1, y + s - 1, x + s - 1, y + s - 1), fill=(255, 255, 255)); d.line((x + s - 1, y + 1, x + s - 1, y + s - 1), fill=(255, 255, 255))
    # silueta de horno: cuerpo + chimenea
    cuerpo = [(OXF + 2, OYF + 140), (OXF + 2, OYF + 20), (OXF + 40, OYF + 20), (OXF + 40, OYF - 8), (OXF + 70, OYF - 8),
              (OXF + 70, OYF + 20), (OXF + 204, OYF + 20), (OXF + 204, OYF + 142), (OXF + 2, OYF + 142)]
    d.polygon(cuerpo, fill=(150, 70, 52, 255))
    r = random.Random(3)
    for row, y in enumerate(range(OYF - 8, OYF + 142, 6)):
        off = 0 if row % 2 else 6
        for x in range(OXF - off, OXF + 206, 12):
            c = tuple(max(0, min(255, v + r.randint(-14, 14))) for v in (150, 70, 52))
            for yy in range(y + 1, y + 6):
                for xx in range(x + 1, x + 12):
                    if 0 <= xx < W and 0 <= yy < H and im.getpixel((xx, yy))[3] > 0:
                        im.putpixel((xx, yy), c + (255,))
    d.polygon(cuerpo, outline=(40, 20, 15))
    # boca de fuego
    d.pieslice((OXF + 40, OYF + 88, OXF + 100, OYF + 140), 180, 360, fill=(30, 18, 12)); d.rectangle((OXF + 40, OYF + 114, OXF + 100, OYF + 132), fill=(30, 18, 12))
    # crisol
    d.rounded_rectangle((OXF + 104, OYF + 28, OXF + 144, OYF + 118), 8, fill=(40, 30, 28), outline=(16, 10, 8), width=2)
    # barras vacías (temperatura, fundir, escoria, combustible)
    d.rectangle((OXF + 44, OYF + 108, OXF + 100, OYF + 114), fill=(40, 20, 15))
    d.rectangle((OXF + 22, OYF + 66, OXF + 80, OYF + 69), fill=(40, 20, 15))
    d.rectangle((OXF + 132, OYF + 134, OXF + 202, OYF + 139), fill=(40, 20, 15))
    d.rectangle((OXF + 44, OYF + 88, OXF + 56, OYF + 102), fill=(40, 20, 15))
    # flecha del molde a la pieza
    d.polygon([(OXF + 168, OYF + 66), (OXF + 176, OYF + 66), (OXF + 172, OYF + 74)], fill=(255, 140, 30))
    # panel de mejoras
    d.rounded_rectangle((OXF + 206, OYF + 26, OXF + 268, OYF + 142), 5, fill=(70, 64, 60), outline=(30, 25, 22))
    # inventario sobre lámina oscura
    d.rounded_rectangle((OXF + 44, OYF + 136, OXF + 218, OYF + 230), 5, fill=(84, 80, 78), outline=(30, 28, 26))
    for i in range(3): S(22 + i * 20, 46)
    S(22, 86); S(164, 46); S(164, 88, 18, (110, 70, 50)); S(110, 124)
    for i in range(3): S(211 + i * 19, 46, 18, (110, 116, 110))
    for rr in range(3):
        for c in range(9): S(50 + c * 18, 150 + rr * 18)
    for c in range(9): S(50 + c * 18, 208)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    for k, f in MESAS.items(): f().save(os.path.join(OUT, k + '.png'))
    fragua_horno().save(os.path.join(OUT, 'fragua_horno.png'))
    if '--vista' in sys.argv:
        ims = [f() for f in MESAS.values()] + [fragua_horno()]
        hoja = Image.new('RGBA', (TW * 4, 256 * 3), (30, 30, 30, 255))
        for i, im in enumerate(ims): hoja.paste(im, ((i % 4) * TW, (i // 4) * 256), im)
        hoja = hoja.resize((hoja.width * 2, hoja.height * 2), Image.NEAREST)
        hoja.save(sys.argv[sys.argv.index('--vista') + 1])
    print(len(MESAS) + 1, 'fondos')


if __name__ == '__main__':
    main()
