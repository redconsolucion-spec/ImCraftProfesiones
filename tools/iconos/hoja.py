"""Hojas de vista previa de los íconos (libros, revistas, VHS, DIY). Uso: python3 tools/iconos/hoja.py carpeta_salida"""
import sys, os, re
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import plantillas
from PIL import Image, ImageDraw, ImageFont
AQUI = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(AQUI, '../../src/main/java/com/imcraft/profesiones/data/Magazines.java')).read()
revs = dict(re.findall(r'new Magazine\("([a-z_0-9]+)", "([^"]+)"', src))
ims = plantillas.todos()
cats = {l.split('|')[0]: l.split('|')[1] for l in open(os.path.join(AQUI, '../categorias.txt')).read().split('\n') if l}
temas = {'huerto': 'Huerto y abono', 'carbon': 'Carbón y fuego', 'carpinteria': 'Carpintería', 'costura': 'Costura', 'pesca_caza': 'Pesca y caza',
         'cocina': 'Cocina', 'cocina_elaborada': 'Cocina elaborada', 'albanileria': 'Albañilería', 'herreria': 'Herrería',
         'herreria_avanzada': 'Herrería avanzada', 'mecanica': 'Mecánica', 'quimica': 'Química casera', 'electronica': 'Electrónica',
         'medicina': 'Medicina', 'explosivos': 'Explosivos', 'armas': 'Armas'}
habs = {'combate': 'Combate', 'punteria': 'Puntería', 'mineria': 'Minería', 'tala': 'Tala', 'agricultura': 'Agricultura', 'pesca': 'Pesca',
        'cocina': 'Cocina', 'primeros_auxilios': 'Primeros auxilios', 'atletismo': 'Atletismo', 'costura': 'Costura', 'herreria': 'Herrería',
        'mecanica': 'Mecánica', 'carpinteria': 'Carpintería', 'albanileria': 'Albañilería', 'electronica': 'Electrónica', 'quimica': 'Química'}
font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
fb = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 20)
CW, CH, IC = 124, 122, 64


def bloque(tit, items, cols):
    rows = (len(items) + cols - 1) // cols
    out = Image.new('RGB', (cols * CW + 20, 40 + rows * CH), (245, 243, 238)); g = ImageDraw.Draw(out)
    g.text((12, 8), f'{tit} ({len(items)})', fill=(30, 30, 30), font=fb)
    for i, (k, n) in enumerate(items):
        x = 10 + (i % cols) * CW; y = 40 + (i // cols) * CH
        g.rectangle((x + (CW - IC) // 2 - 6, y - 2, x + (CW + IC) // 2 + 6, y + IC + 8), fill=(139, 139, 139))
        im = ims[k].resize((IC, IC), Image.NEAREST); out.paste(im, (x + (CW - IC) // 2, y + 3), im)
        l1 = l2 = ''
        for p in n.split():
            if not l2 and g.textlength((l1 + ' ' + p).strip(), font=font) < CW - 6: l1 = (l1 + ' ' + p).strip()
            else: l2 = (l2 + ' ' + p).strip()
        g.text((x + CW // 2, y + IC + 14), l1, fill=(20, 20, 20), font=font, anchor='ma')
        if l2: g.text((x + CW // 2, y + IC + 29), l2, fill=(20, 20, 20), font=font, anchor='ma')
    return out


if __name__ == '__main__':
    sal = sys.argv[1] if len(sys.argv) > 1 else '.'
    bloque('Libros de habilidad (volumen I a V)', [(f'libro_{h}_{v}', f'{n} {plantillas.ROMANO[v]}') for h, n in habs.items()
                                                  for v in range(1, 6)], 10).save(os.path.join(sal, 'iconos_libros.png'))
    b1 = bloque('Revistas', [(f'revista_{r}', n) for r, n in revs.items() if f'revista_{r}' in ims], 9)
    b2 = bloque('Videos VHS (por tema)', [(f'vhs_{t}', n) for t, n in temas.items()], 8)
    b = Image.new('RGB', (max(b1.width, b2.width), b1.height + b2.height), (245, 243, 238)); b.paste(b1, (0, 0)); b.paste(b2, (0, b1.height))
    b.save(os.path.join(sal, 'iconos_revistas_vhs.png'))
    bloque('Libritos «Hágalo usted mismo» (por categoría)', [(f'diy_{c}', n) for c, n in cats.items()], 8).save(os.path.join(sal, 'iconos_diy.png'))
