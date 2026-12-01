"""Pictogramas de 12x12 (arte de píxel) para portadas de libros, revistas, libritos y casetes."""
PAL = {'k': (25, 25, 28), 'w': (245, 245, 240), 'g': (160, 160, 165), 'G': (90, 90, 96), 'r': (210, 45, 40), 'R': (130, 25, 25),
       'y': (245, 205, 50), 'o': (230, 130, 40), 'b': (150, 100, 55), 'B': (95, 60, 30), 'n': (90, 180, 60), 'N': (40, 110, 40),
       'u': (70, 120, 210), 'U': (35, 60, 130), 'c': (90, 210, 220), 'p': (230, 120, 170), 's': (200, 205, 215), 't': (225, 190, 140),
       'm': (140, 70, 170), 'h': (255, 255, 255)}

G = {
 'panel_sol': ["y..y........",".yy.........","yyyy...kkkkk",".yy...kuuuuk","y..y.kuUuUk.","....kuuuuuk.","...kuUuUuk..","..kuuuuuk...","..kkkkkkk...",".....kk.....","....kggk....","...kkkkkk..."],
 'yunque': ["............","............","kkkkkkkkkk..","kssssssssskk",".kssssssssk.","..kGGGGGGk..","...kGGGGk...","...kGGGGk...","..kGGGGGGk..",".kkkkkkkkkk.",".kGGGGGGGGk.",".kkkkkkkkkk."],
 'llave': ["...kk..kk...","..ksk..ksk..","..kssksssk..","...kssssk...","....kssk....","....kssk....","....kssk....","....kssk....","...kssssk...","..kssksssk..","..ksk..ksk..","...kk..kk..."],
 'serrucho': ["............","kkk.........","kbbk........","kbbbkkkkkkk.","kbbksssssssk","kbbkssssssk.",".kkkssssssk.","...kksssssk.","...k.k.k.kk.","............","............","............"],
 'martillo': ["..kkkkk.....",".kGGGGGk....",".kGGGGGGk...","..kkkbkkk...","....kbk.....","....kbk.....","....kbk.....","....kbk.....","....kbk.....","....kbk.....","....kbk.....","....kkk....."],
 'ladrillos': ["............","kkkkkkkkkkkk","krrrrkrrrrrk","kkkkkkkkkkkk","krrkrrrrkrrk","kkkkkkkkkkkk","krrrrkrrrrrk","kkkkkkkkkkkk","krrkrrrrkrrk","kkkkkkkkkkkk","............","............"],
 'rayo': ["......kkkk..",".....kyyk...","....kyyk....","...kyyk.....","..kyyyyyyk..","..kkkkyyk...",".....kyk....","....kyk.....","....kyk.....","...kyk......","...kk.......","............"],
 'matraz': ["....kkkk....","....kwwk....","....kwwk....","....kwwk....","...kwwwwk...","..kwwwwwwk..",".knnnnnnnnk.","knnnnnnnnnnk","knnhnnnnnnnk","knnnnnnnnnnk",".kkkkkkkkkk.","............"],
 'espada': ["..........kk",".........kwk","........kwk.",".......kwk..","......kwk...",".....kwk....","..k.kwk.....","..kkwk......","...kkk......","..kbkkk.....",".kbk........","kkk........."],
 'diana': ["...kkkkkk...","..krrrrrrk..",".krrwwwwrrk.","krrwrrrrwrrk","krwrrkkrrwrk","krwrkkkkrwrk","krwrkkkkrwrk","krwrrkkrrwrk","krrwrrrrwrrk",".krrwwwwrrk.","..krrrrrrk..","...kkkkkk..."],
 'pico': ["..kkkkkkkk..",".ksssssssskk","kssk.kk..ksk","kk...kb...kk",".....kb.....",".....kb.....",".....kb.....",".....kb.....",".....kb.....",".....kb.....",".....kb.....",".....kk....."],
 'hacha': ["...kkkk.....","..kssssk....",".kssssssk...",".kssskbbk...",".ksskkbk....","..kk.kbk....",".....kbk....",".....kbk....",".....kbk....",".....kbk....",".....kbk....",".....kkk...."],
 'trigo': [".....kk.....","....kyyk....","...kykkyk...","....kyyk....","...kykkyk...","....kyyk....","...kykkyk...","....kyyk....",".....kn.....",".....kn.....",".....kn.....",".....kk....."],
 'pez': ["............","............","...kkkkk....","..kuuuuuk.kk",".kuuwkuuukuk","kuuuuuuuuuuk","kuuuuuuuuuuk",".kuuuuuuukuk","..kuuuuuk.kk","...kkkkk....","............","............"],
 'sarten': ["............","..kkkkkk....",".kGGGGGGk...","kGGGGGGGGk..","kGGGGGGGGkkk","kGGGGGGGkbbk","kGGGGGGGkkkk",".kGGGGGGk...","..kkkkkk....","............","............","............"],
 'cruz': ["............","....kkkk....","....krrk....","....krrk....",".kkkkrrkkkk.",".krrrrrrrrk.",".krrrrrrrrk.",".kkkkrrkkkk.","....krrk....","....krrk....","....kkkk....","............"],
 'zapato': ["............","............","..kkkk......","..kuuuk.....","..kuwuk.....","..kuuuukk...","..kuuuuuukk.",".kuuuuuuuuuk","kkkkkkkkkkkk","kwwwwwwwwwwk","kkkkkkkkkkkk","............"],
 'carrete': ["..kkkkkkkk..","..kbbbbbbk..","...kppppk...","...kppppk...","...kppppk...","...kppppk...","...kppppk...","...kppppk...","...kppppk..k","..kbbbbbbkk.","..kkkkkkkk..","............"],
 'planta': ["............","...kk..kk...","..knnkknnk..","..knnnnnnk..","...kknnkk...",".....kn.....",".....kn.....","...kkkkkk...","..kbbbbbbk..","...kbbbbk...","...kbbbbk...","....kkkk...."],
 'llama': [".....k......","....kok.....","....kook....","...koook.k..","...kooyok.k.","..koooyyok..","..kooyyyok..",".kooyywyyok.",".koyywwyyok.",".koyywwyyok.","..kooyyook..","...kkkkkk..."],
 'pastel': ["............","............","..k..k..k...","..r..r..r...",".kkkkkkkkkk.","kwwwwwwwwwwk","kppppppppppk","kttttttttttk","kppppppppppk","kttttttttttk","kkkkkkkkkkkk","............"],
 'diamante': ["............","..kkkkkkkk..",".kccwwcccck.","kccwcccccck.","kcccccccccck",".kcccccccck.","..kcccccck..","...kcccck...","....kcck....",".....kk.....","............","............"],
 'dinamita': ["........k...",".......k.k..","......k..y..","..kkkkkkk...",".krrrrrrrk..",".krrrrrrrk..",".kwwwwwwwk..",".krrrrrrrk..",".krrrrrrrk..",".krrrrrrrk..",".kkkkkkkkk..","............"],
 'bala': ["............","....kk......","...kyyk.....","...kyyk.....","...kyyk.....","..koooook...","..koooook...","..koooook...","..koooook...","..koooook...","..kkkkkkk...","............"],
 'pistola': ["............","............","kkkkkkkkkkk.","kGGGGGGGGGGk","kGGGGGGGGGGk","kkkkkGGGkkk.","....kGkGk...","....kGGGk...","...kGGGk....","...kGGGk....","...kkkkk....","............"],
 'arco': ["..kk........","..kbk.......","...kbk......","...k.bk.....","...k..bk....","...k...bk...","...k...bk...","...k..bk....","...k.bk.....","...kbk......","..kbk.......","..kk........"],
 'auto': ["............","............","...kkkkkk...","..kuuuuuuk..","..kucuucuk..",".kkkkkkkkkk.","kuuuuuuuuuuk","kuuGGGGGGuuk","kkkkkkkkkkkk",".kGk....kGk.",".kkk....kkk.","............"],
 'hueso': ["............",".kk......kk.","kwwk....kwwk","kwwwkkkkkwwk",".kwwwwwwwwk.","..kwwwwwwk..",".kwwwwwwwwk.","kwwwkkkkkwwk","kwwk....kwwk",".kk......kk.","............","............"],
 'flor': ["............","....kkkk....","...kppppk...","..kppyypk...","..kppyypk...","...kppppk...","....kkkk....",".....kn.....","...kknkk....","..knnknnk...",".....kn.....",".....kk....."],
 'carbon': ["............","............","....kkkk....","..kkGGGGkk..",".kGGkGGGGGk.",".kGGGGGkGGk.","kGkGGGGGGGGk","kGGGGkGGGkGk",".kGGGGGGGGk.","..kkGGGkkk..","....kkk.....","............"],
 'engrane': ["....kkkk....","..kkkssskk..",".kskssssksk.",".kssskkksk..","kssskwwksssk","kssk.ww.kssk","kssk....kssk","kssskkkksssk",".ksssssssk..",".ksksssskssk","..kkksskkk..","....kkkk...."],
 'riel': ["..k......k..","kkkkkkkkkkkk","kbbbbbbbbbbk","kkkkkkkkkkkk","..k......k..","kkkkkkkkkkkk","kbbbbbbbbbbk","kkkkkkkkkkkk","..k......k..","kkkkkkkkkkkk","kbbbbbbbbbbk","kkkkkkkkkkkk"],
 'peto': ["............","..kk....kk..",".kssk..kssk.","kssssksssssk","kssssssssssk",".kssssssssk.",".kssssssssk.",".kssssssssk.",".kssssssssk.",".kssssssssk.",".kkkkkkkkkk.","............"],
 'cubeta': ["............","..kkkkkkkk..",".k........k.","kkkkkkkkkkkk","kssuuuuuussk",".kssssssssk.",".kssssssssk.",".kssssssssk.","..kssssssk..","..kssssssk..","..kkkkkkkk..","............"],
 'silla': ["..kk....kk..","..kbk...kbk.","..kbk...kbk.","..kbkkkkkbk.","..kbbbbbbbk.","..kbk...kbk.",".kkkkkkkkkk.",".kbbbbbbbbk.",".kkkkkkkkkk.",".kbk....kbk.",".kbk....kbk.",".kkk....kkk."],
 'puerta': ["..kkkkkkkk..","..kbbbbbbk..","..kbkkkkbk..","..kbkttkbk..","..kbkkkkbk..","..kbbbbbbk..","..kbbbbkbk..","..kbbbbkbk..","..kbkkkkbk..","..kbkttkbk..","..kbkkkkbk..","..kkkkkkkk.."],
 'barco': ["............",".....k......",".....kwk....",".....kwwk...",".....kwwwk..",".....kkkkk..","kkkkkkkkkkkk","kbbbbbbbbbbk",".kbbbbbbbbk.","..kkkkkkkk..",".uuuuuuuuuu.","............"],
 'escalera': [".k......k...",".kbk...kbk..",".kkkkkkkkk..",".kbk...kbk..",".kkkkkkkkk..",".kbk...kbk..",".kkkkkkkkk..",".kbk...kbk..",".kkkkkkkkk..",".kbk...kbk..",".kbk...kbk..",".kk.....kk.."],
 'barril': ["...kkkkkk...","..kbbbbbbk..",".kkkkkkkkkk.",".kbbbbbbbbk.","kbbbbbbbbbbk","kkkkkkkkkkkk","kbbbbbbbbbbk","kbbbbbbbbbbk",".kkkkkkkkkk.",".kbbbbbbbbk.","..kbbbbbbk..","...kkkkkk..."],
 'bota': ["............","...kkkkk....","...kbbbk....","...kbbbk....","...kbbbk....","...kbbbk....","...kbbbbkk..","..kbbbbbbbk.","..kbbbbbbbbk","..kkkkkkkkkk","..kBBBBBBBBk","..kkkkkkkkkk"],
 'tela': ["............","..kkkkkkkk..",".kppppppppk.","kpppwppppppk","kppwppppwppk","kppppppwpppk","kpppwpppppk.","kppppppppk..",".kppppppk...","..kkkkkk....","............","............"],
 'cana': ["..........kk",".........kbk","........kbk.",".......kbk.k","......kbk..k",".....kbk...k","....kbk....k","...kbk.....k","..kbk.....kk",".kbk......k.","kbk.......kk","kk.........."],
 'pan': ["............","............","...kkkkkk...","..kttttttk..",".ktbttbttbk.","kttttttttttk","kbttbttbttbk","kttttttttttk",".kkkkkkkkkk.","............","............","............"],
 'tazon': ["............","............","..k..k..k...","..g..g..g...","kkkkkkkkkkkk","kooooooooook","kbbbbbbbbbbk",".kbbbbbbbbk.","..kbbbbbbk..","...kkkkkk...","............","............"],
 'vidrio': ["kkkkkkkkkkkk","kcccccccchck","kccccccchcck","kcccccchccck","kccccchcccck","kcccchccccck","kccchcccccck","kcchccccccck","kchcccccccck","khccccccccck","kcccccccccck","kkkkkkkkkkkk"],
 'cemento': ["...kkkkkk...","..ktttttttk.",".kttkttktttk","kttttttttttk","kttkkkkkkttk","kttkwwwwkttk","kttkwGGwkttk","kttkwwwwkttk","kttkkkkkkttk","kttttttttttk",".kttttttttk.","..kkkkkkkk.."],
 'horno': ["kkkkkkkkkkkk","kGGGGGGGGGGk","kGkkkkkkkkGk","kGkGGGGGGkGk","kGkkkkkkkkGk","kGGGGGGGGGGk","kGkkkkkkkkGk","kGkooyyookGk","kGkoyyyyokGk","kGkkkkkkkkGk","kGGGGGGGGGGk","kkkkkkkkkkkk"],
 'jabon': ["......kk.k..",".....kwwkwk.","..kk..kk.k..",".kwwk.......",".kwwk.kkkk..","..kkkkppppk.",".kkppppppppk","kpppwwppppk.","kppwwppppppk","kppppppppppk",".kkkkkkkkkk.","............"],
 'botella': ["....kkk.....","....kbk.....","....kwk.....","....kwk.....","...kwwwk....","..kwwwwwk...","..kccccck...","..kcchcck...","..kccccck...","..kccccck...","..kkkkkkk...","............"],
 'pocion': ["....kkkk....",".....kk.....","....kwwk....","....kwwk....","...kwwwwk...","..kmmmmmmk..",".kmmhmmmmmk.",".kmmmmmmmmk.",".kmmmmmmmmk.","..kmmmmmmk..","...kkkkkk...","............"],
 'polvora': ["............","............","............",".....kk.....","....kGGk....","...kGgGGk...","..kGGGGgGk..",".kGgGGGGGGk.","kGGGGGgGGGGk","kkkkkkkkkkkk","............","............"],
 'cohete': [".....kk.....","....krrk....","...krrrrk...","...kwwwwk...","...krrrrk...","...kwwwwk...","...krrrrk...","..kkrrrrkk..","..kk.kk.kk..",".....bb.....","....y..y....","............"],
 'palanca': ["............","........kk..",".......krrk.",".......krrk.","......kbkk..",".....kbk....","....kbk.....","..kkkbkkkk..",".kGGGGGGGGk.",".kGGGGGGGGk.",".kkkkkkkkkk.","............"],
 'piston': ["kkkkkkkkkkkk","kbbbbbbbbbbk","kkkkkkkkkkkk",".....kk.....",".....ks.....","kkkkkkkkkkkk","kGGGGGGGGGGk","kGGGGkkGGGGk","kGGGGkkGGGGk","kGGGGGGGGGGk","kGGGGGGGGGGk","kkkkkkkkkkkk"],
 'venda': ["............","..kkkkkkkk..",".kwwwwwwwwk.","kwwwwwwwwwwk","kwwwwkkwwwwk","kwwwkrrkwwwk","kwwwkrrkwwwk","kwwwwkkwwwwk","kwwwwwwwwwwk",".kwwwwwwwwk.","..kkkkkkkk..","............"],
 'pastilla': ["............","...kkkkkk...","..kwwwwwwk..","..kkkkkkkk..","..kuuuuuuk..","..kuwwwwuk..","..kuwrrwuk..","..kuwrrwuk..","..kuwwwwuk..","..kuuuuuuk..","..kkkkkkkk..","............"],
 'piedra': ["kkkkkkkkkkkk","kgggGgggggGk","kgGgggggGggk","kggggGgggggk","kGgggggggGgk","kgggggGggggk","kggGgggggggk","kgggggggGggk","kgGggGgggggk","kgggggggggGk","kggGggggGggk","kkkkkkkkkkkk"],
 'casco': ["............","............","....kkkk....","..kkyyyykk..",".kyyyyyyyyk.",".kyyyyyyyyk.","kyyyyyyyyyyk","kkkkkkkkkkkk","............","............","............","............"],
}

TEMA = {'huerto': 'planta', 'carbon': 'llama', 'carpinteria': 'martillo', 'costura': 'carrete', 'pesca_caza': 'pez', 'cocina': 'sarten',
        'cocina_elaborada': 'pastel', 'albanileria': 'ladrillos', 'herreria': 'yunque', 'herreria_avanzada': 'diamante', 'mecanica': 'llave',
        'quimica': 'matraz', 'electronica': 'rayo', 'medicina': 'cruz', 'explosivos': 'dinamita', 'armas': 'pistola'}
REVISTA = dict(TEMA, caza='arco', armas='pistola', refuerzos_1='auto', refuerzos_2='auto')
HABILIDAD = {'combate': 'espada', 'punteria': 'diana', 'mineria': 'pico', 'tala': 'hacha', 'agricultura': 'trigo', 'pesca': 'pez',
             'cocina': 'sarten', 'primeros_auxilios': 'cruz', 'atletismo': 'zapato', 'costura': 'carrete', 'herreria': 'yunque',
             'mecanica': 'llave', 'carpinteria': 'martillo', 'albanileria': 'ladrillos', 'electronica': 'rayo', 'quimica': 'matraz'}
CATEGORIA = {'abono': 'hueso', 'tintes': 'flor', 'carbon_vegetal': 'carbon', 'refuerzos_auto': 'auto', 'motores': 'engrane', 'rieles': 'riel',
             'diamante_netherita': 'diamante', 'armaduras': 'peto', 'herramientas_metal': 'pico', 'cubetas': 'cubeta', 'municion': 'bala',
             'armas_fuego': 'pistola', 'muebles': 'silla', 'puertas': 'puerta', 'barcos': 'barco', 'escaleras': 'escalera', 'cajas': 'barril',
             'cuero': 'bota', 'telas': 'tela', 'pesca': 'cana', 'arcos': 'arco', 'pan': 'pan', 'guisos': 'tazon', 'ladrillos': 'ladrillos',
             'vidrio': 'vidrio', 'cemento': 'cemento', 'hornos': 'horno', 'jabon': 'jabon', 'etanol': 'botella', 'pociones': 'pocion',
             'polvora': 'polvora', 'dinamita': 'dinamita', 'cohetes': 'cohete', 'redstone': 'palanca', 'pistones': 'piston', 'vendas': 'venda',
             'medicamentos': 'pastilla', 'piedra': 'piedra', 'energia': 'panel_sol'}


def pegar(im, nombre, x, y):
    filas = G[nombre]
    px = im.load()
    for j, fila in enumerate(filas):
        for i, ch in enumerate(fila[:12]):
            if ch != '.' and ch in PAL:
                px[x + i, y + j] = PAL[ch] + (255,)
