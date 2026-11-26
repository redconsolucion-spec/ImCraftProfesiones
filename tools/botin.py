"""Tablas de botín propias de cada edificio (solo objetos vanilla; los de otros mods se agregan en ModLoot.java).

Uso: python3 tools/botin.py
"""
import json
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "imcraftprof",
                   "loot_tables", "edificio")


def item(name, weight, lo=1, hi=1, nbt=None):
    e = {"type": "minecraft:item", "name": "minecraft:" + name, "weight": weight}
    fns = []
    if hi > 1:
        fns.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if nbt:
        fns.append({"function": "minecraft:set_nbt", "tag": nbt})
    if fns:
        e["functions"] = fns
    return e


def table(rolls, *entries, empty=0):
    ents = list(entries)
    if empty:
        ents.append({"type": "minecraft:empty", "weight": empty})
    return {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]},
                                                  "entries": ents}]}


WATER = '{Potion:"minecraft:water"}'
T = {
    "ferreteria": table((2, 4),
                        item("iron_nugget", 6, 2, 8), item("string", 4, 1, 4), item("chain", 3, 1, 3), item("shears", 2),
                        item("bucket", 2), item("flint_and_steel", 1), item("iron_shovel", 1), item("iron_axe", 1),
                        item("stone_axe", 2), item("lead", 2), item("ladder", 3, 2, 6), item("torch", 4, 2, 8),
                        item("lantern", 1), item("iron_ingot", 1, 1, 2), item("tripwire_hook", 2), item("oak_planks", 3, 2, 8),
                        empty=4),
    "supermercado": table((2, 5),
                          item("bread", 6, 1, 3), item("apple", 5, 1, 3), item("carrot", 4, 1, 4), item("potato", 4, 1, 4),
                          item("baked_potato", 3, 1, 2), item("cookie", 4, 2, 6), item("melon_slice", 3, 1, 4),
                          item("sugar", 3, 1, 3), item("honey_bottle", 2), item("dried_kelp", 3, 2, 6), item("beetroot", 2, 1, 3),
                          item("pumpkin_pie", 1), item("mushroom_stew", 1), item("glass_bottle", 2, 1, 2), item("potion", 2, nbt=WATER),
                          empty=3),
    "supermercado_refri": table((1, 3),
                                item("cooked_beef", 3, 1, 2), item("cooked_porkchop", 3, 1, 2), item("cooked_chicken", 3, 1, 2),
                                item("cooked_salmon", 2), item("milk_bucket", 2), item("egg", 3, 1, 4), item("rotten_flesh", 4, 1, 3),
                                item("potion", 3, nbt=WATER), empty=4),
    "gasolinera": table((1, 4),
                        item("cookie", 5, 1, 4), item("bread", 3), item("honey_bottle", 2), item("sugar", 2), item("paper", 3, 1, 4),
                        item("map", 2), item("compass", 1), item("potion", 3, nbt=WATER), item("glass_bottle", 2), item("torch", 2, 1, 4),
                        empty=4),
    "escuela": table((1, 4),
                     item("paper", 6, 2, 8), item("book", 4, 1, 2), item("writable_book", 2), item("feather", 3, 1, 3),
                     item("ink_sac", 3, 1, 2), item("map", 2), item("compass", 1), item("apple", 3), item("cookie", 2, 1, 3),
                     item("string", 2), empty=4),
    "iglesia": table((1, 3),
                     item("white_candle", 5, 1, 3), item("candle", 4, 1, 3), item("bread", 4, 1, 2), item("honey_bottle", 2),
                     item("book", 2), item("paper", 2, 1, 3), item("potion", 2, nbt=WATER), item("golden_apple", 1), empty=5),
    "bar": table((1, 4),
                 item("bread", 4, 1, 2), item("cooked_beef", 3), item("cooked_chicken", 3), item("baked_potato", 3, 1, 2),
                 item("potion", 4, nbt=WATER), item("glass_bottle", 4, 1, 3), item("sugar", 2), item("melon_slice", 2, 1, 3),
                 item("bowl", 2), item("rotten_flesh", 2), empty=4),
    "motel": table((1, 3),
                   item("string", 3, 1, 3), item("leather", 2), item("paper", 3, 1, 3), item("bread", 2), item("apple", 2),
                   item("glass_bottle", 2), item("white_wool", 2), item("book", 1), item("compass", 1), item("map", 1), empty=6),
    "bomberos": table((1, 4),
                      item("iron_axe", 2), item("stone_axe", 2), item("bucket", 3), item("water_bucket", 1), item("shears", 1),
                      item("lead", 2), item("torch", 3, 2, 6), item("bread", 2), item("ladder", 2, 1, 4),
                      item("potion", 1, nbt='{Potion:"minecraft:fire_resistance"}'), empty=4),
    "granja": table((2, 4),
                    item("wheat_seeds", 6, 2, 8), item("beetroot_seeds", 3, 1, 6), item("pumpkin_seeds", 2, 1, 4),
                    item("melon_seeds", 2, 1, 4), item("carrot", 3, 1, 4), item("potato", 3, 1, 4), item("bone_meal", 4, 2, 6),
                    item("wheat", 4, 2, 6), item("egg", 3, 1, 4), item("stone_hoe", 2), item("iron_hoe", 1), item("shears", 1),
                    item("lead", 2), item("saddle", 1), item("bucket", 1), empty=3),
    "videoclub": table((1, 3),
                       item("paper", 4, 1, 4), item("cookie", 3, 1, 3), item("sugar", 1), item("music_disc_cat", 1),
                       item("music_disc_13", 1), item("music_disc_blocks", 1), item("music_disc_chirp", 1),
                       item("music_disc_mall", 1), item("music_disc_stal", 1), item("glass_bottle", 2), empty=6),
    "libreria": table((1, 3),
                      item("book", 6, 1, 3), item("paper", 5, 2, 6), item("writable_book", 2), item("ink_sac", 2, 1, 2),
                      item("feather", 2, 1, 2), item("map", 1), empty=4),
    "carcel": table((1, 3),
                    item("bread", 3), item("rotten_flesh", 4, 1, 3), item("bone", 3, 1, 2), item("stick", 3, 1, 3),
                    item("string", 2, 1, 2), item("iron_nugget", 2, 1, 4), item("paper", 2, 1, 2), item("bowl", 2), empty=6),
    "reten": table((2, 4),
                   item("iron_ingot", 2, 1, 2), item("gunpowder", 3, 1, 3), item("bread", 3, 1, 2), item("cooked_beef", 2),
                   item("compass", 1), item("map", 2), item("potion", 3, nbt=WATER), item("iron_helmet", 1), item("shield", 1),
                   item("torch", 2, 2, 6), empty=3),
    "armas": table((1, 3),
                   item("arrow", 4, 4, 12), item("bow", 2), item("crossbow", 1), item("iron_sword", 1), item("gunpowder", 3, 1, 3),
                   item("iron_nugget", 3, 2, 6), item("leather", 2), item("shield", 1), empty=4),
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, t in T.items():
        with open(os.path.join(OUT, name + ".json"), "w") as f:
            json.dump(t, f, indent=1)
    print(len(T), "tablas")
