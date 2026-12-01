"""Vista previa del equipo de protección (espacios de Curios) puesto en un jugador genérico.
Usa el motor de render de tools/autos_vista (z-buffer, proyección ortográfica). Unidades: píxeles de Minecraft (16 = 1 bloque).
Uso: python3 proteccion.py [salida.png]"""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'autos_vista'))
from autos import caja, dibujar
from PIL import Image

PIEL, PELO, OJO = (196, 146, 108), (70, 46, 30), (40, 40, 60)
OVEROL, BOTA, CINTO = (96, 104, 96), (50, 40, 32), (40, 34, 28)
NEGRO, GRIS = (36, 38, 42), (120, 124, 128)
CUERO, CUERO_OSC = (128, 82, 44), (92, 58, 30)
AMARILLO, BLANCO = (232, 190, 40), (238, 240, 242)

# El frente del jugador mira hacia -z. Cabeza y=16..24, cuerpo y=4..16, piernas y=-8..4.
def jugador():
    c = []
    c += caja((4, 16, 4), (12, 24, 12), PIEL)                      # cabeza
    c += caja((3.9, 22, 3.9), (12.1, 24.1, 12.1), PELO)              # pelo
    c += caja((3.9, 17, 11), (12.1, 22, 12.1), PELO)                 # nuca
    c += caja((5, 19, 3.8), (7, 20.5, 4), BLANCO); c += caja((6, 19, 3.75), (7, 20.5, 3.9), OJO)
    c += caja((9, 19, 3.8), (11, 20.5, 4), BLANCO); c += caja((9, 19, 3.75), (10, 20.5, 3.9), OJO)
    c += caja((6.5, 17, 3.85), (9.5, 17.6, 4), (130, 80, 70))       # boca
    c += caja((4, 4, 6), (12, 16, 10), OVEROL)                      # cuerpo
    c += caja((4, 9, 5.9), (12, 10, 10.1), CINTO)
    for x0 in (0, 12):                                              # brazos: manga y mano
        c += caja((x0, 9, 6), (x0 + 4, 16, 10), OVEROL)
        c += caja((x0, 4, 6), (x0 + 4, 9, 10), PIEL)
    for x0 in (4, 8):                                               # piernas
        c += caja((x0, -5, 6), (x0 + 4, 4, 10), OVEROL)
        c += caja((x0, -8, 6), (x0 + 4, -5, 10), BOTA)
    return c

def careta():
    p = []
    p += caja((3.6, 22.6, 3.6), (12.4, 23.4, 12.4), GRIS)          # diadema
    p += caja((3.5, 15.2, 2.8), (12.5, 24.4, 3.6), (34, 40, 46))   # placa
    p += caja((3.5, 15.2, 3.6), (3.9, 24.4, 8), (34, 40, 46))      # costados
    p += caja((12.1, 15.2, 3.6), (12.5, 24.4, 8), (34, 40, 46))
    p += caja((5, 18.6, 2.6), (11, 21, 2.8), (40, 92, 52))         # visor verde
    p += caja((5.3, 18.9, 2.5), (10.7, 20.7, 2.6), (70, 140, 80))
    return p

def respirador():
    p = []
    p += caja((5.2, 16, 3.1), (10.8, 19.2, 4), (70, 72, 76))       # copa
    p += caja((6.6, 16.4, 2.6), (9.4, 18.2, 3.1), (50, 52, 56))    # válvula
    for x0 in (3.4, 10.6):                                          # filtros
        p += caja((x0, 15.6, 2.9), (x0 + 2, 18.4, 4.6), (150, 70, 150))
        p += caja((x0 + 0.3, 15.9, 2.7), (x0 + 1.7, 18.1, 2.9), (120, 50, 120))
    p += caja((3.7, 18.4, 4), (12.3, 19, 12.3), NEGRO)             # correa
    return p

def gafas():
    p = []
    p += caja((4.4, 18.4, 3.3), (11.6, 21.1, 3.6), NEGRO)          # armazón
    p += caja((4.9, 18.8, 3.2), (7.6, 20.7, 3.3), (170, 215, 235), alpha=110)
    p += caja((8.4, 18.8, 3.2), (11.1, 20.7, 3.3), (170, 215, 235), alpha=110)
    p += caja((3.7, 19.3, 3.6), (12.3, 20.2, 12.3), (60, 60, 64))  # liga
    return p

def orejeras():
    p = []
    for x0, x1 in ((2.6, 4), (12, 13.4)):
        p += caja((x0, 16.6, 6.2), (x1, 21.4, 10.8), AMARILLO)
        p += caja((x0 - 0.3 if x0 < 4 else x1, 17.4, 7), (x0 if x0 < 4 else x1 + 0.3, 20.6, 10), (200, 160, 30))
        p += caja((x0 + 0.4 if x0 < 4 else x0, 21.4, 8), (x1 if x0 < 4 else x1 - 0.4, 24.6, 9), NEGRO)
    p += caja((3, 24.2, 8), (13, 24.8, 9), NEGRO)                   # diadema
    return p

def guantes(color=CUERO, borde=CUERO_OSC, largo=7):
    p = []
    for x0 in (0, 12):
        p += caja((x0 - 0.3, 3.8, 5.7), (x0 + 4.3, 4 + largo, 10.3), color)
        p += caja((x0 - 0.5, 3 + largo, 5.5), (x0 + 4.5, 4.2 + largo, 10.5), borde)
    return p

def mandil():
    p = []
    p += caja((4.4, -3, 5.2), (11.6, 14.5, 5.9), CUERO)            # peto y falda
    p += caja((5.8, 1, 5), (10.2, 4, 5.2), CUERO_OSC)               # bolsa
    p += caja((5, 14.5, 5.5), (6, 16.2, 6), CUERO_OSC)              # tirantes al cuello
    p += caja((10, 14.5, 5.5), (11, 16.2, 6), CUERO_OSC)
    p += caja((3.8, 9, 5.5), (12.2, 10, 10.4), CUERO_OSC)           # cinta a la cintura
    return p

def bata():
    p = []
    p += caja((3.7, -4, 5.6), (12.3, 16.2, 10.4), BLANCO)
    p += caja((7.8, -4, 5.5), (8.2, 15, 5.6), (200, 204, 208))      # abertura
    p += caja((5, 13, 5.4), (7.5, 16.1, 5.6), (215, 218, 222))      # solapas
    p += caja((8.5, 13, 5.4), (11, 16.1, 5.6), (215, 218, 222))
    for x0 in (0, 12): p += caja((x0 - 0.3, 9, 5.7), (x0 + 4.3, 16.2, 10.3), BLANCO)
    return p

def cubrebocas():
    return caja((4.6, 16.2, 3.4), (11.4, 19, 3.9), (150, 200, 225)) + caja((3.7, 18, 3.9), (12.3, 18.5, 12.3), BLANCO)


def casco_minero():
    p = []
    p += caja((3.4, 23, 3.4), (12.6, 26, 12.6), AMARILLO)          # copa
    p += caja((5, 26, 5), (11, 26.8, 11), (214, 172, 30))           # cresta
    p += caja((2.8, 22.6, 2.4), (13.2, 23.2, 13.6), (214, 172, 30)) # ala
    p += caja((6.4, 23.2, 2.4), (9.6, 25.6, 3.4), (60, 62, 66))     # lámpara
    p += caja((6.9, 23.6, 2.2), (9.1, 25.2, 2.4), (255, 246, 190))  # foco
    p += caja((12.6, 20, 9), (13.2, 23, 9.6), NEGRO)                # cable a la batería
    return p

def gafas_soldador():
    p = []
    for x0 in (4.6, 8.4):                                           # dos copas redondas oscuras
        p += caja((x0, 18.4, 2.9), (x0 + 3, 21.2, 3.7), (54, 56, 60))
        p += caja((x0 + 0.4, 18.8, 2.8), (x0 + 2.6, 20.8, 2.9), (30, 70, 45))
    p += caja((7.6, 19.4, 3.1), (8.4, 20.2, 3.6), (54, 56, 60))     # puente
    p += caja((3.7, 19.3, 3.6), (12.3, 20.2, 12.3), (90, 60, 40))   # correa de cuero
    return p

def careta_esmerilar():
    p = []
    p += caja((3.6, 22.8, 3.6), (12.4, 23.6, 12.4), NEGRO)          # arnés
    p += caja((3.6, 23.6, 2.4), (12.4, 24.6, 3.6), (60, 62, 66))    # visera
    p += caja((3.6, 15, 2.4), (12.4, 23.6, 2.8), (200, 225, 235), alpha=90)  # mica transparente
    return p

def manopla():
    return caja((-0.4, 3.4, 5.4), (4.4, 9.6, 10.6), (190, 40, 40)) + caja((-0.6, 9.2, 5.2), (4.6, 10, 10.8), (230, 230, 230))

def delantal_cocina():
    p = caja((4.4, -2, 5.3), (11.6, 12, 5.9), BLANCO)
    p += caja((3.8, 9, 5.5), (12.2, 9.8, 10.4), (200, 204, 208))
    p += caja((7.4, 12, 5.6), (8.6, 16.2, 6), (200, 204, 208))
    return p

def gorro_cocina():
    return caja((4.2, 22.5, 4.2), (11.8, 26.5, 11.8), BLANCO) + caja((3.8, 22.3, 3.8), (12.2, 23.5, 12.2), (225, 228, 232))

def dedal():
    return caja((11.8, 3.6, 5.8), (13, 4.8, 7), (190, 190, 196))

NITRILO, NITRILO_B = (60, 150, 90), (45, 120, 70)

PANELES = [
    ('Careta de soldar (cara)', careta),
    ('Respirador (cara)', respirador),
    ('Gafas de seguridad (ojos)', gafas),
    ('Orejeras (oídos)', orejeras),
    ('Guantes de cuero (manos)', guantes),
    ('Mandil de cuero (delantal)', mandil),
    ('Médico: bata, látex, cubrebocas', lambda: bata() + guantes((235, 225, 170), (215, 200, 140), 5) + cubrebocas()),
    ('Herrero completo', lambda: careta() + orejeras() + guantes() + mandil()),
    ('Casco minero con lámpara (cabeza)', casco_minero),
    ('Gafas de soldador oscuras (ojos)', gafas_soldador),
    ('Careta de esmerilar (cara)', careta_esmerilar),
    ('Guantes de nitrilo (manos)', lambda: guantes(NITRILO, NITRILO_B, 6)),
    ('Manopla de cocina (manos)', manopla),
    ('Dedal de costura (manos)', dedal),
    ('Minero completo', lambda: casco_minero() + respirador() + guantes((150, 120, 70), (120, 95, 55))),
    ('Mecánico: gafas, nitrilo, mandil', lambda: gafas() + guantes(NITRILO, NITRILO_B, 6) + mandil()),
    ('Cocinero: gorro, manopla, delantal', lambda: gorro_cocina() + manopla() + delantal_cocina()),
    ('Leñador: careta de malla, orejeras, guantes', lambda: careta_esmerilar() + orejeras() + guantes()),
]

def voltear(caras):
    """Pasa el frente de -z a +z para que la luz del motor le dé de frente."""
    out = []
    for c in caras:
        q, n = c[0], c[1]
        out.append(([(x, y, 16 - z) for x, y, z in q], (n[0], n[1], -n[2])) + tuple(c[2:]))
    return out

def main(salida):
    W, H = 380, 480
    ims = []
    for titulo, f in PANELES:
        ims.append(dibujar(voltear(jugador()), -30, encima=voltear(f()), pitch=14, esc=11, W=W, H=H, titulo=titulo))
    out = Image.new('RGB', (W * 4, H * ((len(ims) + 3) // 4)), (255, 255, 255))
    for i, im in enumerate(ims): out.paste(im, ((i % 4) * W, (i // 4) * H))
    out.save(salida); print(salida, out.size)

if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'proteccion.png')
