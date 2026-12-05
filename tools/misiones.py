#!/usr/bin/env python3
"""Misiones de FTB Quests (5.20): genera los SNBT de config/ftbquests/quests/ para el modpack.

Formato verificado en el código de FTB Quests 2001.4.22 (BaseQuestFile.writeDataFull / readDataFull): data.snbt,
chapter_groups.snbt y chapters/<archivo>.snbt; el texto va directo en el SNBT (esta versión no usa archivos de idioma).
Los ids salen de un hash del nombre de cada misión: no cambian entre corridas, así el progreso de los jugadores se
conserva al regenerar.

- «Tus oficios»: una llave por habilidad y nivel (tarea «Stage» con la etiqueta imcraft_<habilidad>_<n> que pone el mod,
  5.19.0), encadenadas y ocultas hasta tener el nivel anterior. De cada llave cuelgan, ocultas, las misiones de lo duro de
  ese nivel (sacado de server/Requisitos.java, la tabla requisitos_nivel) con tarea «tenlo» (no se lo quita). Sin premios.
  Lo suave (solo fallas) va en el texto de la llave.
- «Primeros pasos» y los capítulos guía (La despensa, Oficios y mesas, Fragua y yunque, Defenderse, Lo que cargas,
  Salud, La ciudad, Luz propia, Bodega, El campo): sacados de la maqueta aprobada; ocultos hasta cumplir lo que los abre;
  premios chicos de supervivencia.
- «???» (secreto): Maestro y Leyenda, invisibles hasta cumplirlas (etiquetas imcraft_maestro e imcraft_leyenda, 5.20.1).

Uso: python3 tools/misiones.py            -> escribe modpack/config/ftbquests/quests/ y modpack/ftbquests_misiones.zip
"""
import hashlib
import os
import re
import shutil
import sys
import zipfile

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SALIDA = os.path.join(RAIZ, "modpack", "config", "ftbquests", "quests")
ZIP = os.path.join(RAIZ, "modpack", "ftbquests_misiones.zip")
REQUISITOS = os.path.join(RAIZ, "src/main/java/com/imcraft/profesiones/server/Requisitos.java")
MODELOS = os.path.join(RAIZ, "src/main/resources/assets/imcraftprof/models/item")
IDS_JUEGO = [os.path.join(RAIZ, "tools", f) for f in ("ids_juego.txt", "ids_extra.txt")]

AVISOS = []

# ---------------------------------------------------------------- ids del juego (para no poner objetos que no existen)

def ids_conocidos():
    s = set()
    for f in IDS_JUEGO:
        if os.path.exists(f):
            for linea in open(f, encoding="utf-8"):
                for m in re.findall(r"\b([a-z0-9_.-]+:[a-z0-9_/.-]+)", linea):
                    s.add(m)
    for f in os.listdir(MODELOS):
        if f.endswith(".json"):
            s.add("imcraftprof:" + f[:-5])
    return s


IDS = ids_conocidos()


# La exportación del juego no trae los ids vanilla: estos se dan por buenos (revisados a mano).
VANILLA_COMODIN = {"minecraft:netherite_*": "minecraft:netherite_ingot"}


def existe(i):
    return i in IDS or i.startswith("minecraft:")


def resolver(patron):
    """Un id concreto para un patrón con comodines (el primero que exista), o None."""
    if patron in VANILLA_COMODIN:
        return VANILLA_COMODIN[patron]
    if "*" not in patron:
        return patron if existe(patron) else None
    rx = re.compile("^" + re.escape(patron).replace(r"\*", ".*") + "$")
    for i in sorted(IDS):
        if rx.match(i):
            return i
    return None


# ---------------------------------------------------------------- SNBT

def q(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'


def snbt(v, ind=0):
    p = "\t" * ind
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, int):
        return str(v)
    if isinstance(v, float):
        return repr(v) + "d"
    if isinstance(v, str):
        return q(v)
    if isinstance(v, list):
        if not v:
            return "[ ]"
        if all(isinstance(x, str) for x in v):
            return "[\n" + "".join(p + "\t" + q(x) + "\n" for x in v) + p + "]"
        return "[\n" + "".join(p + "\t" + snbt(x, ind + 1) + "\n" for x in v) + p + "]"
    if isinstance(v, dict):
        if not v:
            return "{ }"
        return "{\n" + "".join(p + "\t" + k + ": " + snbt(x, ind + 1) + "\n" for k, x in v.items()) + p + "}"
    raise TypeError(v)


def hid(*partes):
    h = int(hashlib.sha1("|".join(partes).encode()).hexdigest()[:16], 16) & 0x7FFFFFFFFFFFFFFF
    if h < 2:
        h += 2
    return "%016X" % h


# ---------------------------------------------------------------- piezas de misión

def t_stage(clave, etiqueta, titulo):
    return {"id": hid("t", clave), "type": "gamestage", "stage": etiqueta, "title": titulo}


def t_item(clave, item, titulo=None):
    t = {"id": hid("t", clave), "type": "item", "item": item, "consume_items": False}
    if titulo:
        t["title"] = titulo
    return t


def t_check(clave, titulo):
    return {"id": hid("t", clave), "type": "checkmark", "title": titulo}


def r_item(clave, item, n=1):
    if not existe(item):
        AVISOS.append("premio con id que no existe: " + item)
    r = {"id": hid("r", clave), "type": "item", "item": item}
    if n > 1:
        r["count"] = n
    return r


def r_xp(clave, niveles):
    return {"id": hid("r", clave), "type": "xp_levels", "xp_levels": niveles}


def mision(clave, titulo, x, y, desc, tareas, deps=(), oculta=False, premios=(), icono=None, forma=None, tam=None,
           subtitulo=None):
    m = {"id": hid("q", clave), "title": titulo, "x": float(x), "y": float(y)}
    if subtitulo:
        m["subtitle"] = subtitulo
    if icono:
        m["icon"] = icono
    if forma:
        m["shape"] = forma
    if tam:
        m["size"] = float(tam)
    if desc:
        m["description"] = desc
    if deps:
        m["dependencies"] = [hid("q", d) for d in deps]
    if oculta:
        m["hide_until_deps_complete"] = True
    m["tasks"] = tareas
    if premios:
        m["rewards"] = list(premios)
    return m


def capitulo(archivo, titulo, icono, orden, misiones, subtitulo=None, ocultas=False):
    c = {
        "id": hid("c", archivo),
        "group": "",
        "order_index": orden,
        "filename": archivo,
        "title": titulo,
        "icon": icono,
        "default_quest_shape": "",
        "default_hide_dependency_lines": False,
    }
    if subtitulo:
        c["subtitle"] = subtitulo
    if ocultas:
        c["hide_quest_until_deps_complete"] = True
    c["quests"] = misiones
    c["quest_links"] = []
    return c


# ---------------------------------------------------------------- habilidades

HAB = {  # id: (nombre, ícono)
    "carpinteria": ("Carpintería", "minecraft:oak_planks"),
    "costura": ("Costura", "imcraftprof:aguja"),
    "cocina": ("Cocina", "minecraft:bread"),
    "quimica": ("Química", "imcraftprof:jabon"),
    "primeros_auxilios": ("Primeros auxilios", "firstaid:bandage"),
    "albanileria": ("Albañilería", "minecraft:bricks"),
    "herreria": ("Herrería", "minecraft:iron_ingot"),
    "mecanica": ("Mecánica", "imcraftprof:taller_mecanico"),
    "electronica": ("Electrónica", "minecraft:redstone"),
    "agricultura": ("Agricultura", "minecraft:wheat"),
    "tala": ("Tala", "minecraft:oak_log"),
    "pesca": ("Pesca", "minecraft:fishing_rod"),
    "punteria": ("Puntería", "minecraft:bow"),
    "mineria": ("Minería", "minecraft:iron_pickaxe"),
    "combate": ("Combate", "minecraft:iron_sword"),
}

# Lo suave (solo fallas; se puede antes, pero sale mal seguido): PROPUESTA_NIVELES §7 y §8, sin números.
SUAVE = {
    "carpinteria": {
        1: "mangos y cabezas de madera, garrote, lanza de madera, vara, escaleras, losas, cercas, letreros, tazón, cofre, barril, muebles sencillos",
        2: "puertas, trampillas, portones, andamio, huacal, escudo, recolector de lluvia, muebles grandes",
        3: "refuerzos de madera del auto, barcos, librero, atril",
        4: "duela, culata, mesa de flechas",
        6: "mesa de cartografía, soporte de armaduras",
    },
    "costura": {
        1: "parches, aguja, bolsa de trapos, sábana, camas, alfombras, cantimplora de cuero",
        2: "morral, mochila de lona, cosas de cuero, correas acolchadas, bolsillos extra, telar",
        3: "mandil, manopla, orejeras, delantal, gorro, bata, bolsa térmica, mosquetones, ghillie",
        4: "mochila de cuero, forros y correas de armaduras, forro impermeable, bolsa MOLLE, portaarma, portaplacas ligero",
        5: "forro silencioso, camuflaje, reflejantes",
        6: "ropa completa, candado de mochila",
    },
    "cocina": {
        1: "pan, salar, fogata, jugos",
        2: "secar, ahumar, sopas y guisos",
        3: "enlatar, frascos, ahumador",
        4: "repostería: pastel, pay, galletas",
        5: "zanahoria y manzana doradas",
        6: "los platillos más elaborados",
    },
    "quimica": {
        1: "sebo, lejía, jabón",
        2: "etanol, hule",
        3: "biodiésel a mano, glicerina, máscaras de gas y filtros",
        4: "salitre, pólvora negra, pociones",
        6: "fuegos artificiales",
    },
    "primeros_auxilios": {
        1: "vendas, curitas, té de tila",
        2: "férula, pomada para quemaduras, gotas",
        3: "analgésicos, complejo B, carbón activado, inhalador",
        4: "antibióticos, morfina, medicinas de botiquín",
    },
    "albanileria": {
        1: "ladrillos, piedra, cabezas de pedernal",
        2: "hornos, ladrillo refractario, estufa",
        3: "vidrio y paneles",
        4: "cal viva, cemento, concreto",
        6: "piedra labrada fina",
    },
    "herreria": {
        1: "moldes de barro, pepitas, lingotes, clavos, remaches, cadena, cubeta",
        2: "escuadras, moldes de metal, electrodos, cuchillo, machete, lanza de hierro, barrotes, faroles, olla y sartén, cantimploras de metal",
        3: "herramientas de hierro, cizalla, desarmador, tijeras, yunque, caldero, tolva, marco de varillas, catalejo, caja fuerte básica",
        4: "armaduras de hierro y cota",
        5: "lámina acanalada, esquinero, acero, placa de blindaje",
        6: "diamante, mesa de herrería",
    },
    "mecanica": {
        1: "juntas, refacciones, resortes, generador de pedal, llave, martillo, gato",
        2: "llave, martillo, bidón, rieles y vagoneta",
        3: "contador de rodillos, ruedas, rieles con energía, llaves y puertas con llave",
        4: "motores de autos, radiador, filtro de aire, motor diésel, bomba y tuberías",
        5: "turbo, prefiltro",
        6: "freno de tormenta, volante de inercia, aspas de fibra, agitador del reactor",
    },
    "electronica": {
        1: "multímetro, termopar, antorcha de redstone, palanca, botón, gancho, termómetro",
        2: "anemómetros, repetidor, comparador, lámpara, brújula, reloj, pinzas de batería, focos",
        3: "regulador, celda solar, pistones, observador, dispensador, aparatos de la casa",
        4: "seguidor solar, devanado, ventilador eléctrico, pistón pegajoso, sensores",
        5: "arranque eléctrico",
        6: "sensores",
    },
    "agricultura": {1: "harina de hueso", 2: "abono, tintes"},
    "tala": {1: "carbón vegetal"},
    "pesca": {1: "caña", 2: "trampas y redes"},
    "punteria": {1: "arco y flechas", 3: "flechas especiales", 4: "munición y accesorios de armas", 6: "armas de fuego"},
    "mineria": {1: "cobre", 2: "hierro y cuarzo", 3: "oro, redstone y lapislázuli", 5: "diamante y esmeralda", 7: "netherita"},
    "combate": {2: "armas de hierro", 4: "armas de diamante", 6: "armas de netherita"},
}

# Lo duro de cada nivel: se lee de Requisitos.porDefecto() (misma tabla que usa el mod).
EXTRA_DURO = [  # las mochilas se arman en un ciclo en Java
    ("Mochila de herramientas", "costura", 2, ["imcraftprof:mochila_herramientas"]),
    ("Mochila de excursionista", "costura", 3, ["imcraftprof:mochila_excursionista"]),
    ("Mochila de montañismo", "costura", 5, ["imcraftprof:mochila_montanismo"]),
]
ICONO_ACCION = {"accion:desarmar_auto": "imcraftprof:desarmador", "accion:refuerzo_acero": "imcraftprof:soplete"}
ICONO_TACZ = "tacz:gun_smith_table"


def duros():
    src = open(REQUISITOS, encoding="utf-8").read()
    src = src.replace('P + "', '"imcraftprof:')
    out = []
    for m in re.finditer(r'l\.add\(r\("([^"]+)",\s*"([^"]+)",(.*?)\)\);', src, re.S):
        nombre, niveles, resto = m.group(1), m.group(2), m.group(3)
        if niveles == "imposible":
            continue
        objetos = re.findall(r'"([^"]+)"', resto)
        hab, n = niveles.split(",")[0].strip().split(" ")
        otros = [x.strip() for x in niveles.split(",")[1:]]
        out.append((nombre, hab, int(n), objetos, otros))
    for nombre, hab, n, objetos in EXTRA_DURO:
        out.append((nombre, hab, n, objetos, []))
    return out


def nombre_req(texto):
    h, n = texto.split(" ")
    return HAB.get(h, (h,))[0] + " " + n


# ---------------------------------------------------------------- capítulo «Tus oficios»

def tus_oficios():
    misiones = []
    por = {}
    for nombre, hab, n, objetos, otros in duros():
        por.setdefault((hab, n), []).append((nombre, objetos, otros))
    y = 0.0
    for hab, (hnombre, hicono) in HAB.items():
        niveles = sorted(set(list(SUAVE.get(hab, {}).keys()) + [n for (h, n) in por if h == hab]))
        if not niveles:
            continue
        top = max(niveles)
        if top < 7 and hab not in ("tala", "pesca", "agricultura"):
            top = 7
        alto = 1
        anterior = None
        for n in range(1, top + 1):
            clave = "llave|%s|%d" % (hab, n)
            suave = SUAVE.get(hab, {}).get(n)
            duro = por.get((hab, n), [])
            desc = []
            if suave:
                desc.append("Ya puedes intentar: " + suave + ".")
                desc.append("Al principio sale mal seguido y pierdes material; con práctica, revistas o libritos sale mejor.")
            if duro:
                desc.append("")
                desc.append("Ahora sí se puede: " + ", ".join(d[0].lower() for d in duro) + ".")
            if n == 7:
                desc.append("")
                desc.append("Del 7 en adelante ya no se trata de poder, sino de hacerlo bien: menos fallas y mejor calidad. "
                            "La primera habilidad que llega aquí te da el título de Maestro.")
            if not desc:
                desc.append("Sigue practicando: lo que ya sabes sale mejor y más seguido.")
            misiones.append(mision(
                clave, "%s %d" % (hnombre, n), (n - 1) * 2.0, y, desc,
                [t_stage(clave, "imcraft_%s_%d" % (hab, n), "Llega a %s %d" % (hnombre, n))],
                deps=[anterior] if anterior else (), oculta=anterior is not None,
                icono=hicono, forma="gear" if n == 7 else "rsquare", tam=1.25 if n == 7 else None))
            for i, (dn, objetos, otros) in enumerate(duro):
                dclave = "hito|%s|%d|%s" % (hab, n, dn)
                item = None
                for o in objetos:
                    if o.startswith(("accion:", "tacz_tipo:", "tacz_arma:")):
                        continue
                    item = resolver(o)
                    if item:
                        break
                d = [("También pide " + ", ".join(nombre_req(o) for o in otros) + ".") if otros else
                     "Pide " + hnombre + " " + str(n) + "."]
                if any(o.startswith("accion:") for o in objetos):
                    d.insert(0, "No es fabricar: se hace con la herramienta en la mano.")
                    tarea = t_check(dclave, "Ya lo hice")
                    icono = ICONO_ACCION.get(objetos[0])
                elif any(o.startswith("tacz_tipo:") for o in objetos):
                    d.insert(0, "Se arma en la mesa de armero.")
                    tarea = t_check(dclave, "Ya la armé")
                    icono = ICONO_TACZ
                elif item:
                    tarea = t_item(dclave, item, "Tenlo")
                    icono = None
                else:
                    AVISOS.append("sin objeto para: %s (%s)" % (dn, ", ".join(objetos)))
                    tarea = t_check(dclave, "Ya lo hice")
                    icono = hicono
                misiones.append(mision(dclave, dn, (n - 1) * 2.0, y + 1.0 + i, d, [tarea], deps=[clave], oculta=True,
                                       icono=icono, forma="circle"))
                alto = max(alto, 2 + i)
            anterior = clave
        y += alto + 0.5
    return capitulo("tus_oficios", "Tus oficios", "imcraftprof:mesa_trabajo", 1, misiones,
                    subtitulo=["Lo que abre cada nivel. Aparece al llegar."])


# ---------------------------------------------------------------- capítulos guía (maqueta aprobada, 4-dic)
# Cada misión: (clave, título, ícono, col, fila, deps, pista, tarea, abre)
#   tarea: ("i", id, texto) = tenerlo; ("c", texto) = palomita (no hay forma de revisarlo).
# Las dependencias pueden ser de otro capítulo. Premios chicos de supervivencia (PREMIOS), nunca algo que salte el progreso.

I = "imcraftprof:"
PREMIOS = [("firstaid:bandage", 2), ("imcraftprof:trapo", 2), ("toughasnails:purified_water_bottle", 1),
           ("firstaid:plaster", 2), None]   # None = 1 nivel de XP

CAPS = [
    ("primeros_pasos", "Primeros pasos", "Sobrevivir el primer día", I + "diario", [
        ("pp1", "¿Quién eres?", I + "diario", 0, 1, [], "Antes de salir, mírate bien.\nTu profesión y tus rasgos deciden con qué empiezas y qué se te da mejor.", ("c", "Abre «Mi personaje» (tecla K)"), None),
        ("pp2", "Lo que pesa", I + "bascula", 1, 0, ["pp1"], "Todo lo que cargas pesa. Cargar de más cansa y hace torpe.\nPasa el ratón por las cosas antes de echarlas a la bolsa. Una mochila en la mano pesa algo menos que en el inventario.", ("c", "Revisa tu carga en «Mi personaje»"), None),
        ("pp3", "Un trapo para todo", I + "trapo", 1, 2, ["pp1"], "La ropa vieja todavía sirve.\nCon algo de filo sale mejor que a mano.", ("i", I + "trapo", "Consigue un trapo"), None),
        ("pp8", "Agua que no enferme", "toughasnails:purified_water_bottle", 0, 3, ["pp1"], "El agua de río o de charco enferma.\nHiérvela o purifícala. Con la N bebes de lo que traigas.", ("i", "toughasnails:purified_water_bottle", "Consigue agua purificada"), None),
        ("pp4", "Tu primera herramienta", I + "cabeza_pedernal_hacha", 2, 2, ["pp3"], "Una cabeza, un mango y algo que la amarre.\nNo todo necesita una mesa.", ("c", "Arma una herramienta"), None),
        ("pp5", "Leer también es trabajar", I + "revista_carpinteria", 3, 0, ["pp2"], "Hay revistas y libritos tirados por ahí.\nLo que lees, después te sale mejor.", ("c", "Lee una revista o un librito"), "Oficios y mesas"),
        ("pp6", "Algo te oye", I + "garrote", 3, 2, ["pp4"], "El ruido atrae cosas. Las latas sueltas en la bolsa también hacen ruido.\nTen algo a la mano.", ("c", "Ten un arma en la mano"), "Defenderse"),
        ("pp7", "Mañana también hay que comer", I + "comida_echada_a_perder", 2, 1, ["pp1"], "Lo que juntas hoy no estará igual en unos días.", ("c", "Junta comida"), "La despensa"),
        ("pp9", "Con esmero", "minecraft:experience_bottle", 4, 0, ["pp5"], "Mayúsculas + clic en el resultado de una mesa: gastas niveles de experiencia y te sale bien, y mejor.\nLo difícil cuesta más. Si no te alcanzan, se hace normal.", ("c", "Entendido"), None),
        ("pp10", "Escribe lo que sabes", "minecraft:writable_book", 5, 0, ["pp9"], "Cuando dominas un oficio puedes escribirlo: libro y pluma con una muestra de lo que sabes hacer.\nCon dos papeles más sale una revista. La muestra se te devuelve; escribir cuesta experiencia.", ("c", "Entendido"), None),
        ("pp11", "Tus oficios", I + "mesa_trabajo", 4, 1, ["pp5"], "En «Tus oficios» aparece lo que abre cada nivel de cada habilidad, cuando llegas a él.", ("c", "Ya lo vi"), None),
    ]),
    ("la_despensa", "La despensa", "Que la comida dure", I + "lata_llena", [
        ("d1", "Huele raro", I + "comida_echada_a_perder", 0, 1, ["pp7"], "La comida no dura para siempre.\nSu descripción te dice cómo va.", ("c", "Revisa la descripción de algo de comer"), None),
        ("d2", "Sal de la tierra", I + "brujula_sal", 1, 0, ["d1"], "Bajo tierra hay sal, si sabes dónde buscar.\nAlguien inventó algo para eso.", ("c", "Consigue sal"), None),
        ("d3", "Al aire", I + "secadero", 2, 0, ["d2"], "El sol y el viento también conservan.\nLa lluvia no ayuda.", ("c", "Seca algo de comer"), None),
        ("d4", "Humo", I + "ahumador", 3, 0, ["d3"], "El humo cambia el sabor y lo que dura.\nNo lo dejes de más.", ("c", "Ahuma algo de comer"), None),
        ("d5", "Bien cerrada", I + "lata_llena", 1, 2, ["d1"], "Una lata mal sellada es peor que no tener lata.\nSi se ve abombada, no la abras.", ("i", I + "lata_llena", "Enlata algo de comer"), None),
        ("d6", "En frasco", I + "frasco_lleno", 2, 2, ["d5"], "El vidrio deja ver lo que hay adentro.\nTambién se puede romper.", ("i", I + "frasco_lleno", "Llena un frasco"), None),
        ("d7", "El frío", I + "camara_fria", 4, 1, ["d4", "d6"], "El frío guarda mejor que todo lo demás.\nPero sin luz no hay frío.", ("c", "Guarda comida en algo que enfríe"), "Luz propia"),
    ]),
    ("oficios_y_mesas", "Oficios y mesas", "Cada mesa sabe hacer lo suyo", I + "mesa_trabajo", [
        ("o1", "La mesa de trabajo", I + "mesa_trabajo", 0, 1, ["pp5"], "Casi todo se hace en una mesa.\nLo que no sale aquí, sale en otra. Lo que necesita nivel te avisa arriba de la ventana.", ("i", I + "mesa_trabajo", "Haz una mesa de trabajo"), None),
        ("o2", "Madera", I + "banco_carpintero", 1, 0, ["o1"], "Hay quien sabe tratar la madera.\nCon práctica, tú también.", ("i", I + "banco_carpintero", "Haz un banco de carpintero"), "Fragua y yunque"),
        ("o3", "Fallar enseña", I + "libro_carpinteria_1", 1, 2, ["o1"], "Si algo sale mal, no todo se pierde.\nAlgo aprendiste.", ("c", "Falla al hacer algo"), None),
        ("o4", "Taller", I + "taller_mecanico", 2, 0, ["o2"], "Desarmar también es un oficio.", ("i", I + "taller_mecanico", "Haz un taller mecánico"), None),
        ("o5", "Chispas", I + "soldadura", 3, 0, ["o4"], "El metal se une con calor.\nCuídate los ojos.", ("i", I + "soldadura", "Haz una mesa de soldadura"), None),
        ("o6", "Circuitos", I + "banco_electronica", 3, 2, ["o4"], "Lo que se enciende también se arma.", ("i", I + "banco_electronica", "Haz un banco de electrónica"), None),
        ("o7", "Cuidar la mesa", I + "mejora_tornillo_banco", 2, 2, ["o3"], "Lo que le pones a una mesa la mejora.\nNada dura para siempre.", ("c", "Ponle una mejora a una mesa"), None),
    ]),
    ("fragua_y_yunque", "Fragua y yunque", "Fuego, moldes y metal", I + "fragua", [
        ("f1", "Fuego que funde", I + "fragua", 0, 1, ["o2"], "Un crisol, combustible y paciencia.", ("i", I + "fragua", "Haz una fragua"), None),
        ("f2", "Primero barro", I + "molde_hacha_barro", 1, 1, ["f1"], "Antes del metal, la forma.", ("c", "Haz un molde"), None),
        ("f3", "El mango cuenta", I + "mango_forrado", 2, 0, ["f2"], "Una buena cabeza en un mal mango no sirve de mucho.", ("c", "Haz un mango"), None),
        ("f4", "Filo", I + "cuchillo_hierro", 2, 2, ["f2"], "Un cuchillo sirve para más que pelear.", ("c", "Haz un cuchillo de metal"), None),
        ("f5", "Algo distinto", I + "mazo_oro", 3, 1, ["f3", "f4"], "A veces sale algo mejor de lo que esperabas.\nMíralo bien.", ("c", "Fabrica una pieza poco común"), None),
    ]),
    ("defenderse", "Defenderse", "Lo que haya a mano", I + "garrote", [
        ("e1", "Lo que haya a mano", I + "garrote", 0, 1, ["pp6"], "Un palo bien hecho ya es algo.", ("i", I + "garrote", "Ten un garrote"), None),
        ("e2", "Distancia", I + "lanza_hierro", 1, 0, ["e1"], "Mientras más lejos, mejor.", ("c", "Haz una lanza"), None),
        ("e3", "Abrir camino", I + "machete_acero", 1, 2, ["e1"], "Corta maleza y lo que no es maleza.", ("c", "Haz un machete"), None),
        ("e4", "Arco propio", I + "duela", 2, 0, ["e2"], "La madera correcta, bien tallada.", ("i", "minecraft:bow", "Haz un arco"), None),
        ("e5", "Cubrirse", I + "escudo_antimotin", 2, 2, ["e3"], "No todo se esquiva.", ("c", "Consigue un escudo"), None),
    ]),
    ("lo_que_cargas", "Lo que cargas", "Ropa, retales y mochilas", I + "mochila_excursionista", [
        ("c1", "Retales", I + "retal_cuero", 0, 1, ["pp3"], "Cada tela tiene su uso.\nNo es lo mismo cuero que mezclilla.", ("c", "Consigue un retal"), None),
        ("c2", "La primera mochila", I + "mochila_bolsa_trapos", 1, 1, ["c1"], "Algo es mejor que nada.\nCon la B abres la que traes puesta.", ("c", "Ponte una mochila"), None),
        ("c3", "Coser", I + "costura", 2, 0, ["c2"], "Lo roto se arregla.\nCon hilo y paciencia.", ("i", I + "costura", "Haz una mesa de costura"), None),
        ("c4", "Agua a la espalda", I + "mochila_hidratacion", 2, 2, ["c2"], "Beber sin detenerte.", ("i", I + "mochila_hidratacion", "Consigue una mochila de hidratación"), None),
        ("c5", "Lo tuyo es tuyo", I + "candado_almacen", 3, 0, ["c3"], "Algunas cosas mejor bajo llave.", ("c", "Ponle un candado a tu mochila"), None),
        ("c6", "Más espacio, más peso", I + "mochila_militar_grande", 3, 2, ["c4"], "Una mochila grande no te hace más fuerte.", ("i", I + "mochila_militar_grande", "Consigue una mochila grande"), None),
    ]),
    ("salud", "Salud", "Golpes, heridas y lo que comes", I + "antibioticos", [
        ("s0", "Herido", "firstaid:bandage", 0, 0, ["pp1"], "Las heridas se vendan. Una venda a tiempo evita lo peor.", ("i", "firstaid:bandage", "Ten una venda"), None),
        ("s1", "Duele", I + "analgesicos", 0, 2, ["pp1"], "El dolor avisa. Callarlo no lo cura.", ("c", "Toma algo para el dolor"), None),
        ("s2", "Inmovilizar", I + "ferula", 1, 1, ["s1"], "Lo roto necesita estar quieto.", ("c", "Usa una férula"), None),
        ("s3", "Herida sucia", I + "antibioticos", 1, 3, ["s1"], "Una herida que no se cuida se complica.", ("c", "Cura una infección"), None),
        ("s4", "Manos firmes", I + "instrumental", 2, 2, ["s2", "s3"], "Algunas cosas solo se arreglan con lo adecuado.", ("i", I + "instrumental", "Consigue instrumental"), None),
        ("s5", "Lo que comes, pesa", I + "bascula", 3, 2, ["s4"], "No solo importa cuánto comes.", ("c", "Pésate en una báscula"), None),
    ]),
    ("la_ciudad", "La ciudad", "Botín y edificios", I + "cizalla", [
        ("ci1", "Cada lugar tiene lo suyo", I + "revista_almacenes", 0, 1, ["pp6"], "No buscas lo mismo en una farmacia que en una ferretería.", ("c", "Saquea tres tipos de edificio"), None),
        ("ci2", "Lo cerrado", I + "cizalla", 1, 0, ["ci1"], "Algunas cosas están cerradas por algo.\nAbrirlas hace ruido.", ("i", I + "cizalla", "Consigue una cizalla"), None),
        ("ci3", "Combustible", I + "garrafa_diesel", 1, 2, ["ci1"], "Donde hubo autos, hubo combustible.", ("i", I + "garrafa_diesel", "Consigue combustible"), None),
    ]),
    ("luz_propia", "Luz propia", "Cuando se va la luz", I + "panel_solar", [
        ("l1", "Se fue la luz", I + "multimetro", 0, 1, ["d7"], "Tarde o temprano, la luz de la ciudad se acaba.\nMide antes de confiar.", ("i", I + "multimetro", "Consigue un multímetro"), None),
        ("l2", "Sol", I + "panel_solar", 1, 0, ["l1"], "De día da. De noche no. Nublado, poco.", ("i", I + "panel_solar", "Pon un panel solar"), None),
        ("l3", "Viento", I + "molino_viento", 1, 2, ["l1"], "No sopla igual en todos lados.", ("i", I + "molino_viento", "Pon un molino de viento"), None),
        ("l4", "Guardar la luz", I + "banco_baterias", 2, 1, ["l2", "l3"], "Lo que sobra de día sirve de noche.", ("i", I + "banco_baterias", "Haz un banco de baterías"), None),
        ("l5", "Motor", I + "generador", 3, 0, ["l4"], "Pieza por pieza.\nHace ruido, y el ruido atrae.", ("i", I + "generador", "Arma un generador"), None),
        ("l6", "Aceite que mueve", I + "garrafa_biodiesel", 4, 0, ["l5"], "Lo que sale de las semillas también quema.", ("i", I + "garrafa_biodiesel", "Consigue biodiésel"), None),
        ("l7", "El río también", I + "turbina_rio", 3, 2, ["l4"], "El agua que corre empuja.", ("i", I + "turbina_rio", "Pon una turbina de río"), None),
        ("l8", "Vapor", I + "caldera_vapor", 4, 2, ["l7"], "Fuego, agua y presión.\nCuidado con la presión.", ("i", I + "caldera_vapor", "Haz una caldera de vapor"), None),
    ]),
    ("bodega", "Bodega", "Guardar, cuidar y encontrar", I + "arcon_chico", [
        ("b1", "Guardar", I + "arcon_chico", 0, 1, ["o1"], "Un cofre se llena pronto.", ("c", "Haz un contenedor"), None),
        ("b2", "Encontrar", I + "terminal_directa", 1, 1, ["b1"], "Guardar es fácil. Encontrar, no tanto.", ("i", I + "terminal_directa", "Pégale una terminal"), None),
        ("b3", "Bajo llave", I + "candado_almacen", 2, 0, ["b2"], "Lo que guardas, alguien más lo quiere.", ("c", "Ponle candado a un contenedor"), None),
        ("b4", "Ruido en la bodega", I + "rata", 2, 2, ["b2"], "Algo roe en la madera.\nLa comida atrae.", ("c", "Encuentra señas de ratas"), None),
        ("b5", "Una trampa", I + "trampa_ratas", 3, 2, ["b4"], "Con cebo funciona mejor.", ("c", "Atrapa una rata"), None),
        ("b6", "Frío", I + "camara_fria", 3, 0, ["b3", "l4"], "Una bodega fría guarda más tiempo.\nTambién gasta.", ("i", I + "camara_fria", "Instala una cámara fría"), None),
        ("b7", "Tubos", I + "tubo_vidrio", 4, 1, ["b6"], "Lo que viaja por un tubo no lo cargas tú.", ("c", "Une dos contenedores con tubos"), None),
        ("b8", "Aire", I + "compresor_aire", 5, 0, ["b7"], "Sin aire, nada se mueve.", ("c", "Pon un compresor o un fuelle"), None),
        ("b9", "Todo a la mano", I + "terminal_red", 5, 2, ["b8"], "Desde un solo lugar, todo.", ("i", I + "terminal_red", "Haz una terminal de red"), None),
    ]),
    ("el_campo", "El campo", "Tierra, molino y sal", I + "composta", [
        ("k1", "Nada se tira", I + "compostera", 0, 1, ["d1"], "Lo que se echó a perder todavía sirve.", ("i", I + "compostera", "Haz una compostera"), None),
        ("k2", "Tierra buena", I + "composta", 1, 1, ["k1"], "La tierra cansada pide algo de vuelta.", ("c", "Abona la tierra"), None),
        ("k3", "Piedras que muelen", I + "molino", 2, 0, ["k2"], "El grano entero no se come igual.", ("i", I + "molino", "Haz un molino"), None),
        ("k4", "Sal de mina", I + "roca_salina_rica", 2, 2, ["k2"], "No toda la piedra es piedra.", ("i", I + "roca_salina_rica", "Consigue roca salina"), None),
    ]),
]


def capitulos_guia():
    out = []
    for orden, (archivo, titulo, sub, icono, qs) in enumerate(CAPS):
        ms = []
        for clave, t, ic, col, fila, deps, pista, tarea, abre in qs:
            k = "g|" + clave
            desc = pista.split("\n")
            if abre:
                desc += ["", "Se abre el capítulo «" + abre + "»."]
            if tarea[0] == "i":
                tk = t_item(k, tarea[1], tarea[2])
            else:
                tk = t_check(k, tarea[1])
            pr = PREMIOS[int(hid(k), 16) % len(PREMIOS)]
            premio = r_xp(k, 1) if pr is None else r_item(k, pr[0], pr[1])
            ms.append(mision(k, t, col * 2.0, fila * 1.5, desc, [tk], deps=["g|" + d for d in deps],
                             icono=ic, premios=[premio], forma="gear" if not deps else None, tam=1.25 if not deps else None))
        # el capítulo primero se ve entero; los demás aparecen al cumplir lo que los abre
        out.append(capitulo(archivo, titulo, icono, orden if orden == 0 else orden + 1, ms, subtitulo=[sub],
                            ocultas=orden > 0))
    return out


# ---------------------------------------------------------------- capítulo secreto: la leyenda

def la_leyenda():
    k1, k2 = "ley|maestro", "ley|leyenda"
    m = [
        mision(k1, "Maestro", 0, 0, [
            "Llegaste lejos en un oficio antes que en ningún otro.",
            "El título es tuyo mientras tengas el nivel. Una leyenda pesa más que un maestro.",
        ], [t_stage(k1, "imcraft_maestro", "Sé Maestro de un oficio")], icono="minecraft:enchanted_book", forma="gear", tam=1.5),
        mision(k2, "Leyenda", 3, 0, [
            "Nadie sabía que se podía llegar aquí.",
            "Solo hay una leyenda viva por oficio. Lo que hagas llevará tu nombre.",
            "Si mueres, el lugar queda libre y nadie sabrá cuándo lo ocupe otro.",
        ], [t_stage(k2, "imcraft_leyenda", "Sé leyenda")], icono="minecraft:nether_star", forma="gear", tam=2.0),
    ]
    for x in m:
        x["invisible"] = True   # no se ve hasta cumplirla (el capítulo tampoco)
    return capitulo("la_leyenda", "???", "minecraft:nether_star", 99, m, subtitulo=["Pocos llegan."])


# ---------------------------------------------------------------- todo

def data_snbt():
    return {
        "version": 13,
        "title": "ImCraft",
        "default_reward_team": False,
        "default_consume_items": False,
        "default_autoclaim_rewards": "disabled",
        "default_quest_shape": "circle",
        "default_quest_disable_jei": False,
        "emergency_items_cooldown": 300,
        "drop_loot_crates": False,
        "disable_gui": False,
        "grid_scale": 0.5,
        "pause_game": False,
        "lock_message": "",
        "progression_mode": "linear",
        "detection_delay": 20,
        "drop_book_on_death": False,
        "show_lock_icons": True,
        "hide_excluded_quests": False,
    }


def revisar(caps):
    vistos = set()
    todas = {mq["id"] for c in caps for mq in c["quests"]}
    for c in caps:
        ids = set()
        for mq in c["quests"]:
            for x in [mq["id"]] + [t["id"] for t in mq["tasks"]] + [r["id"] for r in mq.get("rewards", [])]:
                if x in vistos:
                    sys.exit("id repetido: " + x)
                vistos.add(x)
            ids.add(mq["id"])
            for t in mq["tasks"]:
                if t["type"] == "item" and not existe(t["item"]):
                    AVISOS.append("tarea con id que no existe: " + t["item"])
            if "icon" in mq and not existe(mq["icon"]):
                AVISOS.append("ícono que no existe: " + mq["icon"])
        for mq in c["quests"]:
            for d in mq.get("dependencies", []):
                if d not in todas:
                    sys.exit("dependencia rota en " + mq["title"])


def main():
    guia = capitulos_guia()
    caps = [guia[0], tus_oficios()] + guia[1:] + [la_leyenda()]
    revisar(caps)
    if os.path.exists(SALIDA):
        shutil.rmtree(SALIDA)
    os.makedirs(os.path.join(SALIDA, "chapters"))
    with open(os.path.join(SALIDA, "data.snbt"), "w", encoding="utf-8") as f:
        f.write(snbt(data_snbt()) + "\n")
    with open(os.path.join(SALIDA, "chapter_groups.snbt"), "w", encoding="utf-8") as f:
        f.write(snbt({"chapter_groups": []}) + "\n")
    for c in caps:
        with open(os.path.join(SALIDA, "chapters", c["filename"] + ".snbt"), "w", encoding="utf-8") as f:
            f.write(snbt(c) + "\n")
    with zipfile.ZipFile(ZIP, "w", zipfile.ZIP_DEFLATED) as z:
        for base, _, archivos in os.walk(SALIDA):
            for a in sorted(archivos):
                p = os.path.join(base, a)
                z.write(p, os.path.relpath(p, os.path.join(RAIZ, "modpack")))
    total = sum(len(c["quests"]) for c in caps)
    print("capítulos:", len(caps), "misiones:", total)
    for c in caps:
        print("  ", c["title"], len(c["quests"]))
    for a in sorted(set(AVISOS)):
        print("AVISO:", a)


if __name__ == "__main__":
    main()
