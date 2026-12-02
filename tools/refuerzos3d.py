"""Refuerzos de auto, chasis, barricadas de malla y diario en 3D realista (4.20.5). Paleta: textures/item/ref3d/paleta.png.
Mismo sistema que tools/materiales3d.py (cajas en espacio de bloque, centradas en (8, 8), apoyadas en y=0;
el frente de las defensas mira a -z, que es hacia el jugador al ponerlas).
- Colocables (block/Colocables): defensas, pala en V, púas, estacas y chasis GRANDE; tablones, láminas y reja en PILA.
- Malla ciclónica, malla con púas y portón: solo el ítem (ya son bloques). Diario: solo el ítem (agachado se lee).
Uso: python3 tools/refuerzos3d.py   (lo llaman al final autos_recursos.py y barricadas.py para no dejar los 2D)."""
from materiales3d import B, cil, girar, escribir

MAD, MAD_O, MAD_C = (150, 108, 64), (112, 78, 44), (176, 134, 86)
LAM, LAM_O, OXI = (156, 160, 160), (116, 120, 122), (150, 86, 50)
ACE, ACE_O, ACE_C = (110, 114, 122), (72, 74, 80), (160, 164, 172)
CLAVO, NEGRO = (60, 60, 64), (34, 34, 36)
GALV, GALV_O = (178, 184, 188), (140, 146, 150)


def puntos(x0, x1, z, y, n, c=CLAVO, t=0.3):
    """n cabezas de clavo/remache en fila de x0 a x1."""
    return [B((x0 + (x1 - x0) * i / max(1, n - 1) - t, y, z - t), (x0 + (x1 - x0) * i / max(1, n - 1) + t, y + 0.15, z + t), c)
            for i in range(n)]


# ------------------------------------------------------------------ paneles (PILA)
def tablones(n, ancho):
    """n tablones a lo largo de X sobre dos travesaños, con clavos."""
    m, z0 = [], 8 - n * ancho / 2
    for i in range(n):
        z = z0 + i * ancho
        m.append(B((1, 0, z + 0.1), (15, 0.8, z + ancho - 0.1), MAD if i % 2 else MAD_C))
    for x in (3, 12):   # travesaños encima
        m.append(B((x, 0.8, z0), (x + 1.6, 1.6, z0 + n * ancho), MAD_O))
        for i in range(n): m += puntos(x + 0.8, x + 0.8, z0 + i * ancho + ancho / 2, 1.6, 1)
    return m


def ventanas_madera(): return tablones(3, 3)


def costados_madera(): return tablones(4, 3)


def lamina(largo, ancho, mirilla=False, ondas=False):
    x0, x1, z0, z1 = 8 - largo / 2, 8 + largo / 2, 8 - ancho / 2, 8 + ancho / 2
    m = [B((x0, 0, z0), (x1, 0.5, z1), LAM)]
    if ondas:   # corrugado
        m += [B((x0, 0.5, z), (x1, 0.8, z + 0.6), LAM_O) for z in [z0 + 1 + 1.8 * i for i in range(int((ancho - 1.5) / 1.8))]]
    if mirilla:
        m.append(B((x0 + 3, 0.5, 8 - 0.6), (x1 - 3, 0.55, 8 + 0.6), NEGRO))
    m += [B((x0 + 2, 0.5, z1 - 2.5), (x0 + 4, 0.55, z1 - 1.2), OXI), B((x1 - 3.5, 0.5, z0 + 1), (x1 - 2.5, 0.55, z0 + 2), OXI)]  # óxido
    for z in (z0 + 0.6, z1 - 0.6):
        m += puntos(x0 + 0.8, x1 - 0.8, z, 0.5 if not ondas else 0.8, 6, ACE_C, 0.25)
    return m


def ventanas_lamina(): return lamina(12, 9, mirilla=True)


def costados_lamina(): return lamina(14, 12, ondas=True)


def reja_ventanas():
    m = [B((2, 0, 3), (14, 0.8, 4), ACE), B((2, 0, 12), (14, 0.8, 13), ACE),
         B((2, 0, 4), (3, 0.8, 12), ACE), B((13, 0, 4), (14, 0.8, 12), ACE)]
    m += [B((x, 0.1, 4), (x + 0.5, 0.6, 12), ACE_C) for x in (4.5, 6.5, 8.5, 10.5)]
    m += [B((3, 0.6, 7.8), (13, 1.0, 8.3), ACE_C)]
    m += [B((x - 0.3, 0.6, 7.7), (x + 0.8, 1.05, 8.4), ACE_O) for x in (4.5, 6.5, 8.5, 10.5)]   # puntos de soldadura
    return m


# ------------------------------------------------------------------ defensas y extras (GRANDE)
def defensa_vigas():
    m = [B((1, 0.6, 6), (15, 3.2, 9), MAD), B((1.5, 3.4, 6.3), (14.5, 6, 9.2), MAD_C),
         B((0.8, 0.8, 5.9), (1.2, 3, 9.1), MAD_O), B((14.8, 0.8, 5.9), (15.2, 3, 9.1), MAD_O)]   # cortes del tronco
    for x in (4, 11):   # soportes y amarres
        m += [B((x, 0, 9), (x + 1.4, 6.5, 11), MAD_O), B((x - 0.2, 1.6, 5.8), (x + 1.6, 2.1, 9.2), (190, 170, 120)),
              B((x - 0.2, 4.4, 6.1), (x + 1.6, 4.9, 9.3), (190, 170, 120))]
    return m


def v(color, borde, alto, largo, grosor=0.8):
    """Dos placas en V con la punta hacia -z."""
    izq = girar([B((8 - largo, 0, 7), (8, alto, 7 + grosor), color)], 22.5, 8, 7)    # brazos hacia atrás (+z)
    der = girar([B((8, 0, 7), (8 + largo, alto, 7 + grosor), color)], -22.5, 8, 7)
    m = izq + der + [B((7.4, 0, 6.6), (8.6, alto + 0.3, 7.8), borde)]
    return m


def defensa_lamina():
    m = v(LAM, LAM_O, 5, 6.5)
    m += [B((3, 0, 9.6), (13, 1, 10.6), ACE_O), B((4, 1, 9.6), (5, 4, 10.6), ACE_O), B((11, 1, 9.6), (12, 4, 10.6), ACE_O),
          B((5.5, 2, 6.8), (6.5, 3, 7.6), OXI)]
    return m


def pala_v():
    m = v(ACE, ACE_C, 7, 7.5, 1.0)
    m += [B((2.5, 0, 10), (13.5, 1.2, 11.5), ACE_O),                                  # barra trasera
          B((4.5, 1.2, 10), (5.7, 5.5, 11.5), ACE_O), B((10.3, 1.2, 10), (11.5, 5.5, 11.5), ACE_O),
          B((7.4, 0, 7.8), (8.6, 1.2, 11.5), ACE_O)]                                    # puntal central
    return m


def defensa_tubo():
    t = 0.9
    m = [B((1.5, 3, 7.5), (14.5, 3 + 2 * t, 7.5 + 2 * t), ACE), B((1.5, 6, 7.5), (14.5, 6 + 2 * t, 7.5 + 2 * t), ACE),
         B((3.5, 0, 7.5), (3.5 + 2 * t, 8, 7.5 + 2 * t), ACE_C), B((10.7, 0, 7.5), (10.7 + 2 * t, 8, 7.5 + 2 * t), ACE_C),
         B((3.5, 0, 9.3), (5.3, 1, 12), ACE_O), B((10.7, 0, 9.3), (12.5, 1, 12), ACE_O)]   # pies
    return m


def puas_acero():
    m = [B((1, 0, 9), (15, 1, 12), ACE_O), B((1, 1, 9.5), (15, 1.4, 11.5), ACE)]
    for i in range(6):
        x = 2.2 + i * 2.3
        m += [B((x - 0.6, 1.4, 9.9), (x + 0.6, 3, 11.1), ACE_C), B((x - 0.4, 3, 9.6), (x + 0.4, 4.4, 10.6), ACE_C),
              B((x - 0.2, 4.4, 9.2), (x + 0.2, 5.4, 9.8), ACE_C)]   # púa que se inclina al frente
    return m


def estacas():
    m = [B((1, 0, 10.5), (15, 1.4, 12.5), MAD_O), B((1, 0, 3.5), (15, 1, 5), MAD_O)]   # travesaños
    for i in range(5):
        x = 2.4 + i * 2.8
        m += [B((x - 0.6, 1.0, 3), (x + 0.6, 2.2, 13), MAD if i % 2 else MAD_C),     # estaca
              B((x - 0.4, 1.2, 1.8), (x + 0.4, 2.0, 3), MAD_C), B((x - 0.2, 1.4, 0.8), (x + 0.2, 1.8, 1.8), (200, 170, 120))]
        m += [B((x - 0.7, 2.2, 11), (x + 0.7, 2.4, 12), (190, 170, 120))]           # amarre
    return m


def chasis(largo, alto=1.4, ancho=8):
    z0, z1, x0, x1 = 8 - largo / 2, 8 + largo / 2, 8 - ancho / 2, 8 + ancho / 2
    m = [B((x0, 0, z0), (x0 + 1, alto, z1), ACE), B((x1 - 1, 0, z0), (x1, alto, z1), ACE)]   # largueros
    n = max(3, int(largo / 3.5))
    for i in range(n):
        z = z0 + 0.5 + (largo - 1.6) * i / (n - 1)
        m.append(B((x0 + 1, 0.2, z), (x1 - 1, alto - 0.2, z + 0.9), ACE_O))                     # travesaños
    for z in (z0 + 2, z1 - 3):   # bases de suspensión
        m += [B((x0 - 1, 0, z), (x0, alto + 0.6, z + 1.2), ACE_C), B((x1, 0, z), (x1 + 1, alto + 0.6, z + 1.2), ACE_C)]
    m += [B((x0 + 0.2, alto, z0 + 1), (x0 + 0.8, alto + 0.05, z0 + 2), OXI), B((x1 - 0.8, alto, z1 - 3), (x1 - 0.2, alto + 0.05, z1 - 2), OXI)]
    return m


# ------------------------------------------------------------------ mallas, portón y diario (solo ítem)
def malla(puas=False, poste=True):
    m = []
    if poste:
        m += [B((1, 0, 7.2), (2.6, 15, 8.8), GALV_O), B((13.4, 0, 7.2), (15, 15, 8.8), GALV_O)]
    for x in [2.6 + 1.35 * i for i in range(9)]:
        m.append(B((x, 0, 7.85), (x + 0.3, 13, 8.15), GALV))
    for y in [0.5 + 1.5 * i for i in range(9)]:
        m.append(B((2.6, y, 7.85), (13.4, y + 0.3, 8.15), GALV))
    m.append(B((1, 13, 7.6), (15, 13.8, 8.4), GALV_O))                                  # tubo de arriba
    if puas:
        for y in (14.4, 15.4):
            m.append(B((1, y, 7.9), (15, y + 0.2, 8.1), ACE_O))
            m += [B((x, y - 0.3, 7.7), (x + 0.4, y + 0.5, 8.3), ACE_O) for x in (2.5, 5.5, 8.5, 11.5, 14)]
    return m


def malla_ciclonica(): return malla()


def malla_puas(): return malla(True)


def porton_malla():
    m = [B((1.5, 0, 7.4), (2.7, 15, 8.6), GALV_O), B((13.3, 0, 7.4), (14.5, 15, 8.6), GALV_O),
         B((1.5, 0, 7.4), (14.5, 1.2, 8.6), GALV_O), B((1.5, 13.8, 7.4), (14.5, 15, 8.6), GALV_O)]
    for x in [2.7 + 1.32 * i for i in range(9)]:
        m.append(B((x, 1.2, 7.85), (x + 0.3, 13.8, 8.15), GALV))
    for y in [2.5 + 1.6 * i for i in range(7)]:
        m.append(B((2.7, y, 7.85), (13.3, y + 0.3, 8.15), GALV))
    m += [B((0.8, 3, 7.6), (1.5, 4.5, 8.4), NEGRO), B((0.8, 10.5, 7.6), (1.5, 12, 8.4), NEGRO),   # bisagras
          B((14.5, 7, 7.3), (15.4, 8.2, 8.7), ACE_C)]                                           # pasador
    return m


def diario():
    cuero, hojas = (110, 66, 40), (232, 222, 196)
    return [B((3.5, 1, 6.5), (12.5, 14, 9.5), cuero), B((3.7, 1.3, 6.8), (12.4, 13.7, 9.2), hojas),
            B((3.5, 1, 6.5), (12.5, 14, 6.9), cuero), B((3.5, 1, 9.1), (12.5, 14, 9.5), cuero),
            B((10, 1, 6.35), (10.6, 14, 9.65), (40, 40, 40)),          # liga
            B((5, 9, 6.4), (8, 11, 6.5), (200, 170, 90))]                # etiqueta


GRANDES = {'defensa_vigas': defensa_vigas, 'defensa_lamina': defensa_lamina, 'pala_v': pala_v, 'defensa_tubo': defensa_tubo,
           'puas_acero': puas_acero, 'estacas': estacas,
           'chasis_compacto': lambda: chasis(10), 'chasis_deportivo': lambda: chasis(11, 1.2),
           'chasis_todoterreno': lambda: chasis(12, 2), 'chasis_minibus': lambda: chasis(14.5, 1.6, 9)}
PILAS = {'ventanas_madera': ventanas_madera, 'costados_madera': costados_madera, 'ventanas_lamina': ventanas_lamina,
         'costados_lamina': costados_lamina, 'reja_ventanas': reja_ventanas}
SOLO_ITEM = {'malla_ciclonica': malla_ciclonica, 'malla_puas': malla_puas, 'porton_malla': porton_malla, 'diario': diario}


def main():
    t = {}
    for d in (GRANDES, PILAS, SOLO_ITEM):
        for k, fn in d.items(): t[k] = (fn(), True)
    escribir(t, 'ref3d')
    for k in list(GRANDES) + list(PILAS):   # alto real (para Colocables.Spec.grosor)
        print(f'  {k}: alto {max(c["b"][1] for c in t[k][0]):.2f}')


if __name__ == '__main__':
    main()
