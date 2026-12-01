"""Íconos de libritos DIY, casetes VHS y revistas nuevas de cada tema. Uso: python3 tools/conocimiento_recursos.py"""
import json, os, colorsys
from PIL import Image
from forja_recursos import A, w, L, gen, N
from autos_recursos import revista

TEMAS = ['huerto', 'carbon', 'carpinteria', 'costura', 'pesca_caza', 'cocina', 'cocina_elaborada', 'albanileria', 'herreria',
         'herreria_avanzada', 'mecanica', 'quimica', 'electronica', 'medicina', 'explosivos', 'armas']
COLOR = {'huerto': (90, 160, 60), 'carbon': (60, 60, 60), 'carpinteria': (160, 110, 60), 'costura': (200, 90, 150),
         'pesca_caza': (60, 130, 170), 'cocina': (220, 140, 40), 'cocina_elaborada': (230, 180, 60), 'albanileria': (170, 80, 60),
         'herreria': (130, 130, 140), 'herreria_avanzada': (80, 200, 200), 'mecanica': (200, 60, 50), 'quimica': (150, 200, 60),
         'electronica': (220, 200, 40), 'medicina': (230, 230, 230), 'explosivos': (200, 40, 40), 'armas': (90, 100, 60)}


def librito(c):
    im, g = L()
    g.rectangle((3, 2, 12, 14), fill=c + (255,), outline=N)
    g.rectangle((4, 3, 11, 6), fill=(245, 240, 220, 255))
    g.text = None
    g.line((5, 4, 10, 4), fill=(40, 40, 40, 255))
    g.rectangle((5, 8, 10, 12), fill=(250, 250, 250, 255), outline=(60, 60, 60, 255))
    g.line((6, 10, 9, 10), fill=c + (255,))
    g.line((12, 3, 12, 14), fill=(30, 30, 30, 255))
    return im


def vhs(c):
    im, g = L()
    g.rectangle((1, 4, 14, 12), fill=(30, 30, 32, 255), outline=N)
    g.rectangle((3, 5, 12, 8), fill=c + (255,))
    g.ellipse((3, 8, 6, 11), fill=(70, 70, 74, 255)); g.ellipse((9, 8, 12, 11), fill=(70, 70, 74, 255))
    g.point([(4, 9), (10, 9)], fill=(200, 200, 200, 255))
    return im


def main():
    for t in TEMAS:
        gen('vhs_' + t, vhs(COLOR[t]))
    # libritos DIY por categoría (color de su tema)
    for linea in open(os.path.join(os.path.dirname(__file__), 'categorias.txt')) if os.path.exists(os.path.join(os.path.dirname(__file__), 'categorias.txt')) else []:
        cat, _, tema = linea.strip().split('|')
        gen('diy_' + cat, librito(COLOR[tema]))
    tonos = {'huerto': 0.3, 'carbon': 0.0, 'carpinteria': 0.1, 'costura': 0.85, 'albanileria': 0.02, 'quimica': 0.22}
    for k, tono in tonos.items(): gen('revista_' + k, revista('revista_mecanica', tono))
    nombres = {'item.imcraftprof.revista_huerto': 'Revista: El huerto en casa', 'item.imcraftprof.revista_carbon': 'Revista: Fuego y carbón',
               'item.imcraftprof.revista_carpinteria': 'Revista: Carpintería práctica', 'item.imcraftprof.revista_costura': 'Revista: Costura fácil',
               'item.imcraftprof.revista_albanileria': 'Revista: Albañilería para todos', 'item.imcraftprof.revista_quimica': 'Revista: Química casera'}
    for lf in ('en_us', 'es_es', 'es_mx'):
        p = os.path.join(A, 'lang', lf + '.json')
        d = json.load(open(p, encoding='utf-8'))
        d.update(nombres)
        w(p, d)
    print(len(TEMAS) * 2 + len(tonos), 'íconos')


if __name__ == '__main__':
    main()
