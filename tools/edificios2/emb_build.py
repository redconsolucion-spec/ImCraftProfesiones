import sys, os, traceback
import emblemas as E
import casa_auto, comercio
os.makedirs("out_emb", exist_ok=True)
CON_INTERIOR = ["catedral", "parroquia", "palacio_gobierno", "palacio_municipal", "museo", "teatro", "cine", "centro_comercial",
                "mercado_abastos", "hotel_lujo", "terminal_autobuses", "estacion_tren", "torre_mirador"]
ABIERTAS = ["estadio", "glorieta"]
sel = sys.argv[1:] or CON_INTERIOR + ABIERTAS
for n in sel:
    try:
        fn = getattr(E, n)
        r = fn()
        O = r[0] if isinstance(r, tuple) else r
        if n in ABIERTAS:
            print(n, O.save("out_emb")); continue
        casa_auto.SHELL_PATHS[O.name] = O.guardar_cascaron()
        c, f = comercio.hacer(O.name, "out_emb", verbose=False)
        print(f"{O.name:<20} pisos {c.sh.levels} núcleo {'sí' if c.core else 'no'} escaleras {len(c.stairs)} {'OK' if not f else 'FALLA ' + str(f[:6])}")
    except Exception as e:
        print(n, "ERROR", repr(e)); traceback.print_exc(limit=4)
