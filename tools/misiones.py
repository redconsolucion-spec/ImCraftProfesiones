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
- «Primeros pasos»: guía de arranque con premios chicos de supervivencia.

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


# ---------------------------------------------------------------- capítulo «Primeros pasos»

def primeros_pasos():
    P = "pp|"
    m = []
    m.append(mision(P + "bienvenida", "Otro día más", 0, 0, [
        "Abre «Mi personaje» con la K: ahí están tu profesión, tus habilidades y tus rasgos.",
        "Cada profesión empieza sabiendo algo de su oficio. Lo demás se aprende haciendo.",
    ], [t_check(P + "bienvenida", "Ya lo vi")], icono="minecraft:compass", forma="gear", tam=1.5,
        premios=[r_item(P + "bienvenida", "firstaid:bandage", 2)]))
    m.append(mision(P + "agua", "Agua que no enferme", 2, -1.5, [
        "El agua de río o de charco enferma. Hiérvela o purifícala antes de tomarla.",
        "Con la N bebes de lo que traigas.",
    ], [t_item(P + "agua", "toughasnails:purified_water_bottle", "Consigue agua purificada")], deps=[P + "bienvenida"],
        premios=[r_item(P + "agua", "imcraftprof:trapo", 2)]))
    m.append(mision(P + "comida", "Lo que se echa a perder", 2, 0, [
        "La comida se pudre con el tiempo, más rápido con calor.",
        "Salar, secar, ahumar o enlatar la hace durar. Lo frío también ayuda.",
    ], [t_check(P + "comida", "Entendido")], deps=[P + "bienvenida"], icono="imcraftprof:lata_vacia",
        premios=[r_item(P + "comida", "toughasnails:purified_water_bottle", 1)]))
    m.append(mision(P + "herido", "Herido", 2, 1.5, [
        "Las heridas se vendan. Una venda a tiempo evita lo peor.",
        "El doctor sabe más; los demás aprenden poco a poco con Primeros auxilios.",
    ], [t_item(P + "herido", "firstaid:bandage", "Ten una venda")], deps=[P + "bienvenida"],
        premios=[r_item(P + "herido", "firstaid:plaster", 2)]))
    m.append(mision(P + "mesa", "Una mesa propia", 4, -1.5, [
        "Casi todo se hace en mesas: cada oficio tiene la suya.",
        "Si no sabes, a veces sale mal y pierdes el material. Lo que necesita nivel te avisa arriba de la ventana.",
    ], [t_item(P + "mesa", "imcraftprof:mesa_trabajo", "Ten una mesa de trabajo")], deps=[P + "bienvenida"],
        premios=[r_xp(P + "mesa", 1)]))
    m.append(mision(P + "carga", "Lo que cargas", 4, 1.5, [
        "Todo pesa. Pasado tu límite vas más lento y te cansas.",
        "Una mochila puesta carga mejor; en la mano pesa un poco menos que en el inventario, pero no te ahorra lo de sus mejoras.",
        "Con la B abres la mochila que traes puesta.",
    ], [t_check(P + "carga", "Entendido")], deps=[P + "bienvenida"], icono="imcraftprof:mochila_lona",
        premios=[r_item(P + "carga", "imcraftprof:trapo", 2)]))
    m.append(mision(P + "aprender", "Aprender sin romper", 4, 0, [
        "Revistas, libritos y casetes enseñan: leerlos baja las fallas de su tema.",
        "Fabricar también enseña, aunque salga mal.",
    ], [t_check(P + "aprender", "Entendido")], deps=[P + "mesa"], icono="minecraft:book", premios=[r_xp(P + "aprender", 1)]))
    m.append(mision(P + "esmero", "Con esmero", 6, -1.5, [
        "Mayúsculas + clic en el resultado de una mesa: gastas niveles de experiencia y te sale bien, y mejor.",
        "Lo difícil cuesta más niveles. Si no te alcanzan, se hace normal.",
    ], [t_check(P + "esmero", "Entendido")], deps=[P + "mesa"], icono="minecraft:experience_bottle",
        premios=[r_xp(P + "esmero", 2)]))
    m.append(mision(P + "escribir", "Escribe lo que sabes", 6, 0, [
        "Cuando dominas un oficio puedes escribirlo: libro y pluma con una muestra de lo que sabes hacer.",
        "Con dos papeles más sale una revista. La muestra se te devuelve; escribir cuesta experiencia.",
    ], [t_check(P + "escribir", "Entendido")], deps=[P + "aprender", P + "esmero"], oculta=True,
        icono="minecraft:writable_book"))
    m.append(mision(P + "oficios", "Tus oficios", 6, 1.5, [
        "En «Tus oficios» aparece lo que abre cada nivel de cada habilidad, cuando llegas a él.",
    ], [t_check(P + "oficios", "Ya lo vi")], deps=[P + "aprender"], icono="imcraftprof:mesa_trabajo"))
    return capitulo("primeros_pasos", "Primeros pasos", "minecraft:compass", 0, m,
                    subtitulo=["Lo que hay que saber para no morir el primer día."])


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
                if d not in ids:
                    sys.exit("dependencia rota en " + mq["title"])


def main():
    caps = [primeros_pasos(), tus_oficios()]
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
