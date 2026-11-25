package com.imcraft.profesiones.data;

import com.imcraft.profesiones.data.Stats.Flag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lista de profesiones, basada en las de Project Zomboid. Los kits están en config/imcraftprof-kits.json. */
public final class Professions {

    private static final Map<String, Profession> ALL = new LinkedHashMap<>();

    private static Profession add(Profession p) {
        ALL.put(p.id, p);
        return p;
    }

    static {
        add(new Profession("desempleado", "Desempleado", 8,
                "Sin habilidades especiales, pero con muchos puntos para rasgos."));

        add(new Profession("bombero", "Bombero", 0,
                "-50% de daño por fuego y lava. +1 corazón.")
                .fire(-0.5).health(2));

        add(new Profession("policia", "Policía", -4,
                "+20% de daño con arcos y ballestas.")
                .projectile(0.20));

        add(new Profession("guardabosques", "Guardabosques", -4,
                "+30% velocidad talando con hacha. Los monstruos te detectan un poco menos.")
                .axe(0.30).visibility(-0.15));

        add(new Profession("obrero", "Obrero de construcción", -2,
                "+20% velocidad minando con pico. -10% daño recibido.")
                .pick(0.20).damageTaken(-0.10));

        add(new Profession("guardia", "Guardia de seguridad", -2,
                "Acostumbrado al turno de noche.")
                .free("ojos_de_gato"));

        add(new Profession("carpintero", "Carpintero", 2,
                "+40% velocidad rompiendo bloques de madera con hacha.")
                .axe(0.40));

        add(new Profession("ladron", "Ladrón", -6,
                "Sabe moverse sin ser visto. +5% velocidad.")
                .free("discreto").speed(0.05));

        add(new Profession("chef", "Chef", -4,
                "Toda la comida te llena +2 de hambre extra.")
                .food(2));

        add(new Profession("reparador", "Reparador", -4,
                "+15% velocidad para romper cualquier bloque.")
                .mining(0.15));

        add(new Profession("granjero", "Granjero", 2,
                "35% de probabilidad de cosecha doble en cultivos maduros.")
                .crops(0.35));

        add(new Profession("pescador", "Pescador", -2,
                "Vive del río.")
                .free("pescador_aficionado").luck(0.5));

        add(new Profession("doctor", "Doctor", 2,
                "Te curas un 25% más rápido.")
                .healing(0.25));

        add(new Profession("enfermero", "Enfermero/a", 2,
                "Te curas un 15% más rápido.")
                .healing(0.15));

        add(new Profession("veterano", "Veterano", -8,
                "+15% daño cuerpo a cuerpo. Ya nada le asusta.")
                .free("valiente").damage(0.15));

        add(new Profession("lenador", "Leñador", 0,
                "Taladores profesionales.")
                .free("hachero").damage(0.05));

        add(new Profession("instructor", "Instructor de fitness", -6,
                "+8% velocidad y te da hambre un 15% más lento.")
                .speed(0.08).hunger(-0.15));

        add(new Profession("hamburguesas", "Volteador de hamburguesas", 2,
                "La comida te llena +1 de hambre extra.")
                .food(1));

        add(new Profession("electricista", "Electricista", -4,
                "Inmune a los rayos.")
                .flag(Flag.LIGHTNING_IMMUNE));

        add(new Profession("ingeniero", "Ingeniero", -4,
                "-50% de daño por explosiones.")
                .explosion(-0.5));

        add(new Profession("herrero", "Herrero", -6,
                "+25% velocidad minando con pico.")
                .pick(0.25));

        add(new Profession("mecanico", "Mecánico", -4,
                "+10% velocidad para romper bloques.")
                .mining(0.10));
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
