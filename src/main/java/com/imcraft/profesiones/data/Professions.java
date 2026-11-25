package com.imcraft.profesiones.data;

import com.imcraft.profesiones.data.Stats.Flag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lista de profesiones, basada en las de Project Zomboid. */
public final class Professions {

    private static final Map<String, Profession> ALL = new LinkedHashMap<>();

    private static Profession add(Profession p) {
        ALL.put(p.id, p);
        return p;
    }

    private static ItemStack s(net.minecraft.world.level.ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    static {
        add(new Profession("desempleado", "Desempleado", 8,
                "Sin habilidades especiales, pero con muchos puntos para rasgos.")
                .kit("2 panes", () -> List.of(s(Items.BREAD, 2))));

        add(new Profession("bombero", "Bombero", 0,
                "-50% de daño por fuego y lava. +1 corazón.")
                .fire(-0.5).health(2)
                .kit("Hacha de piedra, cubeta de agua",
                        () -> List.of(s(Items.STONE_AXE, 1), s(Items.WATER_BUCKET, 1))));

        add(new Profession("policia", "Policía", -4,
                "+20% de daño con arcos y ballestas.")
                .projectile(0.20)
                .kit("Ballesta y 16 flechas",
                        () -> List.of(s(Items.CROSSBOW, 1), s(Items.ARROW, 16))));

        add(new Profession("guardabosques", "Guardabosques", -4,
                "+30% velocidad talando con hacha. Los monstruos te detectan un poco menos.")
                .axe(0.30).visibility(-0.15)
                .kit("Hacha de piedra, brújula, 4 panes",
                        () -> List.of(s(Items.STONE_AXE, 1), s(Items.COMPASS, 1), s(Items.BREAD, 4))));

        add(new Profession("obrero", "Obrero de construcción", -2,
                "+20% velocidad minando con pico. -10% daño recibido.")
                .pick(0.20).damageTaken(-0.10)
                .kit("Pico de piedra, 16 antorchas",
                        () -> List.of(s(Items.STONE_PICKAXE, 1), s(Items.TORCH, 16))));

        add(new Profession("guardia", "Guardia de seguridad", -2,
                "Acostumbrado al turno de noche.")
                .free("ojos_de_gato")
                .kit("Escudo, 16 antorchas",
                        () -> List.of(s(Items.SHIELD, 1), s(Items.TORCH, 16))));

        add(new Profession("carpintero", "Carpintero", 2,
                "+40% velocidad rompiendo bloques de madera con hacha.")
                .axe(0.40)
                .kit("32 tablones de roble, mesa de crafteo",
                        () -> List.of(s(Items.OAK_PLANKS, 32), s(Items.CRAFTING_TABLE, 1))));

        add(new Profession("ladron", "Ladrón", -6,
                "Sabe moverse sin ser visto. +5% velocidad.")
                .free("discreto").speed(0.05)
                .kit("4 manzanas", () -> List.of(s(Items.APPLE, 4))));

        add(new Profession("chef", "Chef", -4,
                "Toda la comida te llena +2 de hambre extra.")
                .food(2)
                .kit("Ahumador, 4 filetes crudos",
                        () -> List.of(s(Items.SMOKER, 1), s(Items.BEEF, 4))));

        add(new Profession("reparador", "Reparador", -4,
                "+15% velocidad para romper cualquier bloque.")
                .mining(0.15)
                .kit("6 lingotes de hierro", () -> List.of(s(Items.IRON_INGOT, 6))));

        add(new Profession("granjero", "Granjero", 2,
                "35% de probabilidad de cosecha doble en cultivos maduros.")
                .crops(0.35)
                .kit("Azada de piedra, 16 semillas, 8 polvo de hueso",
                        () -> List.of(s(Items.STONE_HOE, 1), s(Items.WHEAT_SEEDS, 16), s(Items.BONE_MEAL, 8))));

        add(new Profession("pescador", "Pescador", -2,
                "Vive del río.")
                .free("pescador_aficionado").luck(0.5)
                .kit("Caña de pescar, 2 bacalaos cocinados",
                        () -> List.of(s(Items.FISHING_ROD, 1), s(Items.COOKED_COD, 2))));

        add(new Profession("doctor", "Doctor", 2,
                "Te curas un 25% más rápido.")
                .healing(0.25)
                .kit("1 manzana dorada", () -> List.of(s(Items.GOLDEN_APPLE, 1))));

        add(new Profession("enfermero", "Enfermero/a", 2,
                "Te curas un 15% más rápido.")
                .healing(0.15)
                .kit("2 pociones de curación", () -> {
                    List<ItemStack> l = new ArrayList<>();
                    for (int i = 0; i < 2; i++) l.add(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.HEALING));
                    return l;
                }));

        add(new Profession("veterano", "Veterano", -8,
                "+15% daño cuerpo a cuerpo. Ya nada le asusta.")
                .free("valiente").damage(0.15)
                .kit("Espada de hierro", () -> List.of(s(Items.IRON_SWORD, 1))));

        add(new Profession("lenador", "Leñador", 0,
                "Taladores profesionales.")
                .free("hachero").damage(0.05)
                .kit("Hacha de hierro", () -> List.of(s(Items.IRON_AXE, 1))));

        add(new Profession("instructor", "Instructor de fitness", -6,
                "+8% velocidad y te da hambre un 15% más lento.")
                .speed(0.08).hunger(-0.15)
                .kit("4 manzanas", () -> List.of(s(Items.APPLE, 4))));

        add(new Profession("hamburguesas", "Volteador de hamburguesas", 2,
                "La comida te llena +1 de hambre extra.")
                .food(1)
                .kit("4 filetes cocinados", () -> List.of(s(Items.COOKED_BEEF, 4))));

        add(new Profession("electricista", "Electricista", -4,
                "Inmune a los rayos.")
                .flag(Flag.LIGHTNING_IMMUNE)
                .kit("32 redstone, 4 repetidores",
                        () -> List.of(s(Items.REDSTONE, 32), s(Items.REPEATER, 4))));

        add(new Profession("ingeniero", "Ingeniero", -4,
                "-50% de daño por explosiones.")
                .explosion(-0.5)
                .kit("4 pistones, 16 redstone, 2 TNT",
                        () -> List.of(s(Items.PISTON, 4), s(Items.REDSTONE, 16), s(Items.TNT, 2))));

        add(new Profession("herrero", "Herrero", -6,
                "+25% velocidad minando con pico.")
                .pick(0.25)
                .kit("8 lingotes de hierro", () -> List.of(s(Items.IRON_INGOT, 8))));

        add(new Profession("mecanico", "Mecánico", -4,
                "+10% velocidad para romper bloques.")
                .mining(0.10)
                .kit("Vagoneta, 16 rieles",
                        () -> List.of(s(Items.MINECART, 1), s(Items.RAIL, 16))));
    }

    public static Profession get(String id) {
        return id == null ? null : ALL.get(id);
    }

    public static Collection<Profession> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Profession> list() {
        return new ArrayList<>(ALL.values());
    }

    private Professions() {}
}
