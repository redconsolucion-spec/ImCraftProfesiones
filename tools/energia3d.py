"""Fuentes de energía en 3D (cajas en píxeles; 16 = 1 bloque): panel solar, molino de viento casero,
generador de pedal y banco de baterías. Vista: python3 tools/energia3d.py vista salida.html"""
import json, os, sys, math

AQUI = os.path.dirname(os.path.abspath(__file__))


def B(a, b, c, k='base'):
    return {'a': [round(v, 3) for v in a], 'b': [round(v, 3) for v in b], 'c': '#%02x%02x%02x' % c, 'k': k}


ACERO, ACERO_O, OXIDO, OXIDO2 = (150, 154, 160), (96, 100, 106), (140, 82, 48), (166, 104, 60)
NEGRO, GRIS = (32, 32, 36), (70, 70, 76)
MADERA, MADERA_O = (150, 104, 60), (108, 74, 42)
CELDA, CELDA2, MARCO = (40, 70, 130), (60, 100, 170), (190, 192, 196)
ROJO, VERDE, AMARILLO = (200, 40, 36), (60, 200, 80), (230, 190, 40)


def panel():
    p = []
    # patas y travesaños
    for x in (2, 13):
        p.append(B([x, 0, 3], [x + 1, 5, 4], ACERO_O))
        p.append(B([x, 0, 12], [x + 1, 11, 13], ACERO_O))
        p.append(B([x, 4, 3], [x + 1, 5, 13], ACERO))
    # panel inclinado: 6 franjas escalonadas (de adelante-abajo a atrás-arriba)
    for i in range(6):
        z0 = 2 + i * 2; y0 = 5 + i * 1.1
        p.append(B([1, y0, z0], [15, y0 + 1.1, z0 + 2], MARCO))
        for j in range(4):
            x0 = 1.5 + j * 3.4
            p.append(B([x0, y0 + 1.1, z0 + 0.2], [x0 + 3.0, y0 + 1.3, z0 + 1.8], CELDA if (i + j) % 2 else CELDA2))
    # caja de conexión y cable
    p.append(B([7, 2, 12.5], [9, 4, 14], NEGRO))
    p.append(B([7.6, 0, 14], [8.4, 2, 15], NEGRO))
    return p


def molino():
    p = []
    # base de concreto
    p.append(B([1, 0, 1], [15, 2, 15], (130, 130, 128)))
    # torre de 4 patas (3 bloques) que se cierran hacia arriba
    for nivel in range(12):
        y = 2 + nivel * 4; f = nivel * 0.35
        for (x, z) in ((2 + f, 2 + f), (13 - f, 2 + f), (2 + f, 13 - f), (13 - f, 13 - f)):
            p.append(B([x, y, z], [x + 1, y + 4, z + 1], ACERO_O if nivel % 2 else ACERO))
        if nivel % 3 == 1:   # crucetas
            p.append(B([2 + f, y + 2, 2 + f], [14 - f, y + 2.6, 2.6 + f], OXIDO))
            p.append(B([2 + f, y + 2, 13.4 - f], [14 - f, y + 2.6, 14 - f], OXIDO))
            p.append(B([2 + f, y + 2, 2 + f], [2.6 + f, y + 2.6, 14 - f], OXIDO))
            p.append(B([13.4 - f, y + 2, 2 + f], [14 - f, y + 2.6, 14 - f], OXIDO))
    # escalera
    for y in range(4, 48, 3):
        p.append(B([7, y, 1.5], [9, y + 0.5, 2], ACERO_O))
    # cabeza: alternador de auto y cola
    p.append(B([6, 50, 5], [10, 54, 11], GRIS))             # alternador
    p.append(B([6.5, 50.5, 4], [9.5, 53.5, 5], ACERO))       # polea
    p.append(B([7.5, 51.5, 3], [8.5, 52.5, 4], NEGRO))       # eje
    p.append(B([7.6, 52, 11], [8.4, 52.6, 20], ACERO_O))     # brazo de la cola
    p.append(B([7.8, 48, 18], [8.2, 57, 23], OXIDO2))        # veleta
    # aspas de lámina en cruz (frente, plano z=2.5)
    p.append(B([7, 48, 2.2], [9, 56, 3], OXIDO, 'aspa'))             # buje
    p.append(B([7.2, 54, 2.4], [8.8, 72, 2.8], OXIDO2, 'aspa'))      # arriba
    p.append(B([7.2, 32, 2.4], [8.8, 50, 2.8], OXIDO, 'aspa'))       # abajo
    p.append(B([-10, 51.2, 2.4], [7, 52.8, 2.8], OXIDO, 'aspa'))     # izquierda
    p.append(B([9, 51.2, 2.4], [26, 52.8, 2.8], OXIDO2, 'aspa'))     # derecha
    for (a, b) in (([7, 66, 2.3], [9, 67, 2.9]), ([7, 38, 2.3], [9, 39, 2.9]), ([-4, 51, 2.3], [-3, 53, 2.9]), ([19, 51, 2.3], [20, 53, 2.9])):
        p.append(B(a, b, ACERO_O, 'aspa'))                           # remaches de refuerzo
    # cable que baja
    p.append(B([8.8, 2, 10.8], [9.4, 50, 11.4], NEGRO))
    return p


def rueda(cx, cy, z0, z1, r, col, rayos):
    p = []
    for i in range(16):
        a = i * math.pi / 8
        x, y = cx + r * math.cos(a), cy + r * math.sin(a)
        p.append(B([x - 0.8, y - 0.8, z0], [x + 0.8, y + 0.8, z1], col))
    p.append(B([cx - 0.7, cy - 0.7, z0 - 0.3], [cx + 0.7, cy + 0.7, z1 + 0.3], ACERO))
    for i in range(4):
        a = i * math.pi / 4
        for t in (0.35, 0.65):
            x, y = cx + r * t * math.cos(a), cy + r * t * math.sin(a)
            p.append(B([x - 0.2, y - 0.2, (z0 + z1) / 2 - 0.1], [x + 0.2, y + 0.2, (z0 + z1) / 2 + 0.1], rayos))
            x, y = cx - r * t * math.cos(a), cy - r * t * math.sin(a)
            p.append(B([x - 0.2, y - 0.2, (z0 + z1) / 2 - 0.1], [x + 0.2, y + 0.2, (z0 + z1) / 2 + 0.1], rayos))
    return p


def pedal():
    p = []
    # tarima de madera de 2 bloques de largo (x 0..32)
    p.append(B([0, 0, 2], [32, 1.5, 14], MADERA_O))
    for x in range(0, 32, 4): p.append(B([x, 1.5, 2], [x + 3.6, 1.8, 14], MADERA))
    # soporte trasero (la rueda trasera queda levantada)
    for z in (5, 10.5):
        p.append(B([5, 1.8, z], [6, 10, z + 0.6], ACERO_O))
        p.append(B([9, 1.8, z], [10, 10, z + 0.6], ACERO_O))
    # ruedas
    p += rueda(7.5, 10, 7.6, 8.4, 6, NEGRO, ACERO)
    p += rueda(25, 7.5, 7.6, 8.4, 5.5, NEGRO, ACERO)
    # cuadro de la bici (rojo despintado)
    CU = (170, 60, 50)
    p.append(B([7.5, 10, 7.7], [17, 11, 8.3], CU))
    p.append(B([16, 10, 7.7], [17, 19, 8.3], CU))
    p.append(B([17, 18, 7.7], [24, 19, 8.3], CU))
    p.append(B([23.5, 8, 7.7], [24.5, 22, 8.3], CU))
    p.append(B([8, 11, 7.7], [16.5, 12, 8.3], CU))
    p.append(B([14.5, 19, 6.5], [18.5, 20, 9.5], NEGRO))     # asiento
    p.append(B([22.5, 22, 4], [25.5, 23, 12], ACERO))        # manubrio
    p.append(B([22.5, 21.5, 3.5], [23.5, 23.5, 4.5], NEGRO)); p.append(B([22.5, 21.5, 11.5], [23.5, 23.5, 12.5], NEGRO))
    # pedales y plato
    p.append(B([15, 9, 8.4], [18, 12, 9.0], ACERO_O))
    p.append(B([16, 7, 9.0], [17, 14, 9.4], ACERO))
    p.append(B([15.2, 6.5, 9.4], [17.8, 7.3, 11], NEGRO)); p.append(B([15.2, 13.7, 5], [17.8, 14.5, 6.6], NEGRO))
    # alternador de auto pegado a la rueda trasera, banda y cable
    p.append(B([1, 1.8, 9], [5, 6, 13], GRIS))
    p.append(B([1.5, 3, 8.5], [4.5, 5, 9], ACERO))
    p.append(B([4, 4, 8.6], [8, 4.6, 8.9], NEGRO))           # banda
    p.append(B([0, 1.8, 12], [1, 2.4, 13], ROJO))            # cable
    return p


def baterias():
    p = []
    # repisa de metal de 2 niveles
    for (x, z) in ((1, 2), (14, 2), (1, 13), (14, 13)):
        p.append(B([x, 0, z], [x + 1, 16, z + 1], ACERO_O))
    for y in (1, 8.5):
        p.append(B([1, y, 2], [15, y + 0.8, 14], ACERO))
    # 4 baterías de auto (2 por nivel)
    for y in (1.8, 9.3):
        for x in (2, 8.5):
            p.append(B([x, y, 4], [x + 5.5, y + 5, 12], NEGRO))
            p.append(B([x, y + 5, 4], [x + 5.5, y + 5.4, 12], GRIS))
            p.append(B([x + 1, y + 5.4, 5], [x + 2, y + 6.2, 6], ROJO))
            p.append(B([x + 3.5, y + 5.4, 5], [x + 4.5, y + 6.2, 6], (40, 40, 44)))
            p.append(B([x + 0.5, y + 2, 3.9], [x + 5, y + 3, 4], AMARILLO))   # etiqueta
    # cables puente entre baterías
    for y in (7.6, 15.1):
        p.append(B([3, y, 5.3], [12, y + 0.4, 5.7], ROJO))
    # regulador con foquito verde y voltímetro
    p.append(B([10, 16, 4], [15, 19, 9], (210, 210, 205)))
    p.append(B([10.5, 17.5, 3.9], [11.5, 18.5, 4], VERDE, 'luz'))
    p.append(B([12, 17, 3.9], [14.5, 18.6, 4], (30, 30, 30)))
    p.append(B([13.4, 17.2, 3.85], [13.6, 18.4, 3.9], ROJO, 'luz'))
    p.append(B([12, 16, 9], [12.6, 16.6, 14], ROJO))
    return p


def panel_mejorado():
    p = []
    # poste central con base giratoria (sigue al sol)
    p.append(B([5, 0, 5], [11, 1.5, 11], (120, 120, 118)))
    p.append(B([7, 1.5, 7], [9, 12, 9], ACERO_O))
    p.append(B([6, 11, 6], [10, 13, 10], GRIS))                       # motor del seguidor
    p.append(B([6.5, 12.5, 4], [9.5, 13.5, 12], ACERO))               # eje
    # 2x2 paneles grandes inclinados (8 franjas)
    for i in range(8):
        z0 = -4 + i * 3; y0 = 12 + i * 1.3
        p.append(B([-6, y0, z0], [22, y0 + 1.1, z0 + 3], MARCO))
        for j in range(8):
            x0 = -5.6 + j * 3.45
            p.append(B([x0, y0 + 1.1, z0 + 0.25], [x0 + 3.1, y0 + 1.3, z0 + 2.75], CELDA if (i + j) % 2 else CELDA2))
    for i in range(8):                                                # largueros bajo los paneles
        z0 = -4 + i * 3; y0 = 12 + i * 1.3
        p.append(B([7.5, y0 - 0.6, z0], [8.5, y0, z0 + 3], ACERO_O))
    # regulador con foquito y cable
    p.append(B([10, 2, 7], [13, 7, 9], (210, 210, 205)))
    p.append(B([11, 5, 6.9], [12, 6, 7], VERDE, 'luz'))
    p.append(B([11.2, 0, 9], [11.8, 2, 14], NEGRO))
    return p


def molino_mejorado():
    p = []
    p.append(B([0, 0, 0], [16, 2, 16], (130, 130, 128)))
    # torre de tubo de acero, más alta (5 bloques), con tensores
    p.append(B([6, 2, 6], [10, 80, 10], ACERO))
    for y in range(10, 80, 14): p.append(B([5.5, y, 5.5], [10.5, y + 1, 10.5], ACERO_O))
    for (x, z) in ((0, 0), (15, 0), (0, 15), (15, 15)):
        p.append(B([x, 2, z], [x + 1, 3, z + 1], ACERO_O))               # anclas de los tensores
    # góndola con generador de verdad y freno
    p.append(B([4.5, 80, 3], [11.5, 86, 16], (220, 220, 215)))
    p.append(B([5, 86, 12], [11, 87, 15], GRIS))                          # freno
    p.append(B([7.8, 83, 16], [8.2, 84, 26], ACERO_O)); p.append(B([7.9, 79, 23], [8.1, 90, 28], (220, 220, 215)))
    p.append(B([6.5, 81.5, 1], [9.5, 84.5, 3], (220, 220, 215), 'aspa'))         # nariz
    # 3 palas aerodinámicas (aproximadas con escalones)
    cx, cy = 8, 83
    for ang in (90, 210, 330):
        a = math.radians(ang)
        for t in range(2, 26, 2):
            x, y = cx + t * math.cos(a), cy + t * math.sin(a)
            w = 2.2 - t * 0.05
            p.append(B([x - w / 2, y - w / 2, 1.6], [x + w / 2, y + w / 2, 2.2], (235, 235, 232), 'aspa'))
    p.append(B([8.6, 2, 9.8], [9.2, 80, 10.4], NEGRO))
    return p


def pedal_mejorado():
    p = []
    p.append(B([0, 0, 2], [32, 1.5, 14], (90, 90, 96)))
    # bici estática de gimnasio con volante de inercia pesado
    p += rueda(9, 9, 7.2, 8.8, 6, (60, 60, 66), ACERO)                    # volante de inercia
    p.append(B([8, 8, 6.8], [10, 10, 9.2], ACERO))
    CU = (40, 90, 160)
    p.append(B([8, 1.5, 7.4], [26, 3, 8.6], CU))                          # base
    p.append(B([8, 1.5, 4], [10, 2.5, 12], CU)); p.append(B([24, 1.5, 4], [26, 2.5, 12], CU))
    p.append(B([18, 3, 7.4], [19.5, 20, 8.6], CU))                        # tubo del asiento
    p.append(B([16, 20, 6], [21.5, 21.2, 10], NEGRO))                     # asiento
    p.append(B([11, 3, 7.4], [12.5, 22, 8.6], CU))                        # tubo del manubrio
    p.append(B([10, 22, 4], [13, 23, 12], ACERO))
    p.append(B([10.5, 23, 7], [12.5, 25, 9], (30, 30, 30)))              # pantallita
    p.append(B([11, 23.6, 6.95], [12, 24.4, 7], VERDE, 'luz'))
    p.append(B([15, 8, 8.6], [17, 10, 9.0], ACERO_O))                     # pedales
    p.append(B([14.4, 5, 9.0], [17.6, 5.8, 10.6], NEGRO)); p.append(B([14.4, 12.2, 5.4], [17.6, 13, 7.0], NEGRO))
    # generador grande y caja de baterías chica integrada
    p.append(B([0.5, 1.5, 9], [6, 8, 13.5], GRIS))
    p.append(B([1, 3, 8.6], [5, 6, 9], ACERO))
    p.append(B([27, 1.5, 4], [31.5, 7, 12], NEGRO)); p.append(B([28, 5.5, 3.9], [29, 6.5, 4], VERDE, 'luz'))
    return p


def baterias_mejorado():
    p = []
    # gabinete de metal de 2 bloques de ancho, 6 baterías de ciclo profundo
    p.append(B([0, 0, 2], [32, 1, 14], ACERO_O))
    for (x, z) in ((0, 2), (31, 2), (0, 13), (31, 13)):
        p.append(B([x, 0, z], [x + 1, 22, z + 1], ACERO_O))
    for y in (1, 10.5): p.append(B([0, y, 2], [32, y + 0.8, 14], ACERO))
    p.append(B([0, 21, 2], [32, 22, 14], ACERO))
    for y in (1.8, 11.3):
        for x in (1.5, 11.5, 21.5):
            p.append(B([x, y, 4], [x + 8.5, y + 6.5, 12], (40, 60, 120)))   # batería azul (ciclo profundo)
            p.append(B([x, y + 6.5, 4], [x + 8.5, y + 7, 12], GRIS))
            p.append(B([x + 1.5, y + 7, 5], [x + 2.7, y + 8, 6.2], ROJO))
            p.append(B([x + 5.8, y + 7, 5], [x + 7, y + 8, 6.2], (40, 40, 44)))
            p.append(B([x + 1, y + 2.5, 3.9], [x + 7.5, y + 3.5, 4], (230, 230, 230)))
    for y in (9.6, 19.1): p.append(B([2, y, 5.4], [30, y + 0.4, 5.8], ROJO))
    # inversor y pantalla de carga
    p.append(B([18, 22, 4], [31, 28, 10], (210, 210, 205)))
    p.append(B([19.5, 23.5, 3.9], [27, 26.5, 4], (20, 30, 20)))
    for i in range(5): p.append(B([20 + i * 1.3, 24, 3.85], [21 + i * 1.3, 26, 3.9], VERDE if i < 4 else (40, 60, 40), 'luz'))
    p.append(B([28, 25, 3.9], [29.5, 26.5, 4], ROJO, 'luz'))
    p.append(B([2, 22, 6], [12, 26, 9], (60, 60, 66)))                  # caja de fusibles
    return p


MODELOS = [
    ('Panel solar', 'Corriente de día y sin lluvia. Silencioso. Se rescata de techos o se arma con vidrio, placas y circuitos.', panel),
    ('Molino de viento casero', 'Día y noche; más alto, más viento. Aspas de lámina + alternador de auto. Hace ruido. Ocupa 4 bloques de alto.', molino),
    ('Generador de pedal', 'Corriente mientras pedaleas: cansa y sube Atletismo. Bicicleta vieja + alternador. Ocupa 2 bloques de largo.', pedal),
    ('Banco de baterías', 'Guarda la corriente que sobra para la noche. Baterías de auto rescatadas, regulador y voltímetro.', baterias),
    ('Panel solar mejorado', '4 paneles con seguidor que gira con el sol y regulador: unas 4 veces más corriente. Necesita Electrónica.', panel_mejorado),
    ('Molino mejorado', 'Torre de tubo de 5 bloques con tensores, generador de verdad, 3 palas y freno: más corriente y no se rompe con tormenta.', molino_mejorado),
    ('Generador de pedal mejorado', 'Bici estática con volante de inercia: sigue dando corriente un rato al dejar de pedalear, cansa menos y trae su batería.', pedal_mejorado),
    ('Banco de baterías mejorado', '6 baterías de ciclo profundo, inversor y pantalla de carga: unas 3 veces más capacidad y casi no se descarga solo.', baterias_mejorado),
]


def vista(salida):
    orden = [0, 4, 1, 5, 2, 6, 3, 7]
    datos = [{'t': MODELOS[i][0] + (' (básico)' if i < 4 else ''), 'd': MODELOS[i][1], 'p': MODELOS[i][2]()} for i in orden]
    p = open(os.path.join(AQUI, 'mesas_vista', 'plantilla.html'), encoding='utf-8').read()
    p = p.replace('Mesas de trabajo en 3D', 'Energía casera en 3D').replace('<h1>Mesas de trabajo</h1>', '<h1>Energía</h1>')
    p = p.replace('grupo.position.set(-Math.round((mn[0]+mx[0])/32)*16,0,-8);', 'grupo.position.set(-(mn[0]+mx[0])/2,0,-(mn[2]+mx[2])/2);')
    p = p.replace('cam.position.set(-40,44,-74)', 'cam.position.set(-70,60,-110)').replace('ctl.target.set(0,11,0)', 'ctl.target.set(0,22,0)')
    p = p.replace("esc.add(grupo);", "esc.add(grupo);if(typeof ctl!=='undefined'){const h=mx[1]-mn[1],w=Math.max(mx[0]-mn[0],mx[2]-mn[2],h);ctl.target.set(0,h/2,0);cam.position.set(-w*1.6,h*0.6+w*0.9,-w*2.6);}", 1)
    p = p.replace('<label id="suc">', '<label id="suc" style="display:none">').replace('<br><span id="estado"></span>', '<span id="estado" style="display:none"></span>')
    open(salida, 'w', encoding='utf-8').write(p.replace('/*DATOS*/', json.dumps(datos, separators=(',', ':'))))
    print(salida, len(datos))


if __name__ == '__main__':
    vista(sys.argv[2] if len(sys.argv) > 2 else 'energia3d.html')
