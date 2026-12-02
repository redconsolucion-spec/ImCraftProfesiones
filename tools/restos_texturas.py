"""Texturas de los «Restos» de la Promesa (4.21.5): una por tipo de objeto, 16x16, contorno automático.

Uso: python3 tools/restos_texturas.py  (escribe src/main/resources/assets/imcraftprof/textures/item/restos_*.png)
Cada mapa usa letras de PALETA; '.' es transparente. El contorno oscuro se agrega solo alrededor de lo relleno.
"""
import os
from PIL import Image

PALETA = {
    'a': (230, 230, 232), 'b': (178, 180, 184), 'c': (122, 124, 130), 'd': (82, 84, 90),      # metal
    'w': (160, 124, 75), 'v': (110, 82, 51), 'x': (78, 58, 36),                                 # madera
    'l': (138, 90, 52), 'L': (92, 58, 32),                                                      # cuero
    's': (222, 214, 192), 'r': (140, 76, 42),                                                   # cuerda, óxido
}
CONTORNO = (30, 28, 30)

MAPAS = {
    "sword": [  # Hoja partida: espada con la hoja rota y la punta suelta
        "................",
        ".............ab.",
        "............abk.",
        "...........abb..",
        "............b...",
        "................",
        ".........a......",
        "........abd.....",
        ".......abb......",
        "...c..abb.......",
        "....cabb........",
        ".....cb.........",
        "....v.c.........",
        "...wv..c........",
        "..cw............",
        "................",
    ],
    "axe": [  # Hacha astillada: cabeza mellada y mango partido con astillas
        "................",
        "................",
        "........ab......",
        ".......abbc.....",
        "......abbcvw....",
        ".......bc.vw....",
        "........cvw.....",
        ".........w......",
        "........w.......",
        ".......w.v......",
        "......v.........",
        ".....wv.........",
        "....wv..........",
        "...wv...........",
        "...v............",
        "................",
    ],
    "pickaxe": [  # Pico quebrado: un brazo de la cabeza roto y tirado aparte
        "................",
        "....abbb........",
        "...ab..cc.......",
        "..ab....vc......",
        "..b....vw.c.....",
        "......vw........",
        ".....vw.........",
        "....vw..........",
        "...vw...........",
        "..vw............",
        "..w.............",
        "................",
        "..........bc....",
        ".........abcc...",
        "................",
        "................",
    ],
    "shovel": [  # Pala doblada: la hoja torcida a un lado
        "................",
        "................",
        ".........ab.....",
        "........abbc....",
        ".......abbbc....",
        ".......bbcc.....",
        "........cv......",
        ".......vw.......",
        "......vw........",
        ".....vw.........",
        "....vw..........",
        "...vw...........",
        "..vw............",
        "..w.............",
        "................",
        "................",
    ],
    "hoe": [  # Azada rota: hoja partida y mango quebrado
        "................",
        "................",
        "......abbc......",
        ".....ab..cvw....",
        "..........vw....",
        ".........vw.....",
        "........vw......",
        ".........w......",
        "................",
        "......w.........",
        ".....vw.........",
        "....vw..........",
        "...vw...........",
        "...w........bc..",
        "...........abc..",
        "................",
    ],
    "helmet": [  # Casco abollado: hundido de un lado y con grieta
        "................",
        "................",
        "................",
        ".....abbbbc.....",
        "....abbbbccc....",
        "...abbbdbbccd...",
        "...abb.d.bcc....",
        "...ab....cc.....",
        "...ab.....cd....",
        "...ab.....cd....",
        "...c......dd....",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    "chestplate": [  # Peto desgarrado: con un boquete y una hombrera caída
        "................",
        "................",
        "..ab.......cd...",
        "..abbb..bccd....",
        "..abbbbbbcccd...",
        "...abbbbbccd....",
        "....abb..cc.....",
        "....ab....c.....",
        "....abb.dbc.....",
        "....abbbbbc.....",
        "....abbbbcc.....",
        "....abbbccd.....",
        ".............bc.",
        "............bcd.",
        "................",
        "................",
    ],
    "leggings": [  # Grebas rotas: una pierna arrancada
        "................",
        "................",
        "....abbbbbcc....",
        "....abbbbbcc....",
        "....abb..bcc....",
        "....abb..bcc....",
        "....abb..bcd....",
        "....abb..b......",
        "....abb...d.....",
        "....abb.........",
        "....abc.........",
        "....abc.....bc..",
        "....dd.....bcd..",
        "................",
        "................",
        "................",
    ],
    "boots": [  # Botas deshechas: una con la suela despegada
        "................",
        "................",
        "................",
        "................",
        "...lll....lll...",
        "...llL....llL...",
        "...llL....llL...",
        "...llL....llL...",
        "...llLL...llLLL.",
        "..lllLLL..llLLLL",
        "..xxxxxx..lLLLLL",
        "............xxx.",
        "..........xx....",
        "................",
        "................",
        "................",
    ],
    "bow": [  # Arco partido: el arco en dos y la cuerda suelta
        "................",
        "...wvv..........",
        "..w...v.........",
        "......vs........",
        ".......v.s......",
        ".......w..s.....",
        "........w..s....",
        "...........s....",
        "....s......s....",
        "....s..........",
        ".....s..w.......",
        "......s..w......",
        ".......s..v.....",
        "........s.v.....",
        "..........vw....",
        "................",
    ],
    "crossbow": [  # Ballesta destrozada: culata partida y un brazo roto
        "................",
        "................",
        "..vw............",
        "...vw...........",
        "....vws.........",
        ".....v.s........",
        "......cbbbbbbc..",
        "......cwwwwwv...",
        ".......vw.......",
        "........vw......",
        ".........v......",
        "................",
        "..........vw....",
        "...........vw...",
        "............vx..",
        "................",
    ],
    "shield": [  # Escudo hecho astillas: con un pedazo arrancado y grieta
        "................",
        "...cbbbbbbbc....",
        "...cwwwvwwwc....",
        "...cwwwvwww.....",
        "...cvvvvvw......",
        "...cwwwv.....w..",
        "...cwwwvw...wv..",
        "...cwwwvw.......",
        "...cvvvvv.......",
        "...cwwwvw.......",
        "....cwwvwc......",
        ".....cwvc.......",
        "......cc........",
        "................",
        "................",
        "................",
    ],
    "fishing_rod": [  # Caña rota: vara partida y sedal enredado
        "................",
        "................",
        "............vw..",
        "...........vw...",
        "..........vws...",
        ".........vw..s..",
        "..............s.",
        "...........sss..",
        "...........s.s..",
        "......w.....s...",
        ".....vw.........",
        "....vw..........",
        "...vw...........",
        "..xw............",
        "..x.............",
        "................",
    ],
}


def dibujar(mapa):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    lleno = set()
    for y, fila in enumerate(mapa):
        for x, ch in enumerate(fila[:16]):
            if ch in PALETA:
                px[x, y] = PALETA[ch] + (255,)
                lleno.add((x, y))
            elif ch == 'k':
                px[x, y] = CONTORNO + (255,)
                lleno.add((x, y))
    for (x, y) in list(lleno):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in lleno and px[nx, ny][3] == 0:
                px[nx, ny] = CONTORNO + (255,)
    return img


def main():
    raiz = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "imcraftprof", "textures", "item")
    for nombre, mapa in MAPAS.items():
        assert len(mapa) == 16, nombre
        dibujar(mapa).save(os.path.join(raiz, f"restos_{nombre}.png"))
    print(f"{len(MAPAS)} texturas de restos")


if __name__ == "__main__":
    main()
