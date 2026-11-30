import casa_auto, sys, traceback
CASAS = "casa01 casa02 casa03 casa04 casa05 casa06 casa07 casa08 casa09 casa10 casa11 casa12 casa13 casa14 casa15 casa16 casa17 casa18 casa19 casa20 casa_chica casa_cochera casa_moderna ciudad_duplex campo_casa campo_jacal campo_adobe pueblo_casa_cura pueblo_una_caida pueblo_adobe_corral".split()
for n in (sys.argv[1:] or CASAS):
    try:
        c, f = casa_auto.hacer(n, 'out_casas', verbose=False)
        print(f"{n:<20} pisos {c.sh.levels} esc {len(c.stairs)} cuartos {len(c.rooms):>2}  {'OK' if not f else 'FALLA '+str(f)}", flush=True)
    except Exception as e:
        print(n, 'ERROR', repr(e)); traceback.print_exc(limit=3)
