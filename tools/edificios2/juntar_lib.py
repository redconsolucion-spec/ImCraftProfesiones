from redeco import nm
IMC = {"caja_militar": "mueble_animado", "caja_municion": "mueble_animado", "taquilla_militar": "mueble_animado",
       "taquilla_personal": "mueble_animado", "anaquel_metalico": "mueble", "cajas_carton": "mueble",
       "estanteria_libros": "mueble", "caja_herramientas": "herramientas", "gabinete_herramientas": "herramientas"}


def be_id(block):
    ns, n = nm(block).split(":")
    if ns == "minecraft": return f"minecraft:{n}"
    if ns == "handcrafted": return "handcrafted:container"
    if ns == "imcraftprof": return "imcraftprof:" + IMC.get(n, "mueble")
    if ns == "refurbished_furniture":
        for k, v in (("kitchen_drawer", "kitchen_drawer"), ("storage_cabinet", "cabinet"), ("freezer", "freezer"),
                     ("fridge", "fridge"), ("crate", "crate"), ("kitchen_sink", "kitchen_sink"), ("_drawer", "drawer")):
            if k in n: return f"refurbished_furniture:{v}"
    return nm(block)


