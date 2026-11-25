package com.imcraft.profesiones.data;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Conjuntos de ropa y qué profesión empieza con cuál. */
public final class Outfits {

    private static final Map<String, Outfit> ALL = new LinkedHashMap<>();

    private static Outfit add(Outfit o) {
        ALL.put(o.id, o);
        return o;
    }

    private static String[] n(String a, String b, String c, String d) {
        return new String[]{a, b, c, d};
    }

    static {
        // ---- Ropa civil (variantes, sin bono o con bonos pequeños) ----
        add(new Outfit("civil", "Sudadera",
                n("Gorra", "Sudadera", "Jeans", "Tenis"),
                new int[]{1, 2, 1, 1}, 0F, 6, 20, ""));
        add(new Outfit("casual", "Casual",
                n("Gorra de béisbol", "Playera blanca", "Jeans claros", "Tenis blancos"),
                new int[]{1, 1, 1, 1}, 0F, 5, 20, ""));
        add(new Outfit("oficinista", "Oficinista",
                n("Sombrero de vestir", "Camisa y corbata", "Pantalón de vestir", "Zapatos de vestir"),
                new int[]{1, 1, 1, 1}, 0F, 5, 14, ""));
        add(new Outfit("deportivo", "Deportivo",
                n("Banda deportiva", "Chamarra deportiva", "Pants deportivo", "Tenis deportivos"),
                new int[]{0, 2, 1, 1}, 0F, 6, 14, ""));
        add(new Outfit("motociclista", "Motociclista",
                n("Casco de moto", "Chamarra de cuero", "Jeans de motociclista", "Botas de motociclista"),
                new int[]{2, 4, 2, 2}, 0.5F, 12, 5,
                "-10% daño recibido")
                .damageTaken(-0.10));
        add(new Outfit("invierno", "Invierno",
                n("Gorro de invierno", "Abrigo de invierno", "Pantalón térmico", "Botas de nieve"),
                new int[]{1, 3, 2, 1}, 0F, 9, 8,
                "No te congelas en la nieve polvo")
                .flag(Stats.Flag.FREEZE_IMMUNE));
        add(new Outfit("hawaiano", "Hawaiano",
                n("Sombrero de playa", "Camisa hawaiana", "Shorts", "Sandalias"),
                new int[]{1, 1, 1, 0}, 0F, 4, 8, ""));
        add(new Outfit("bombero", "Bombero",
                n("Casco de bombero", "Chaquetón de bombero", "Pantalón de bombero", "Botas de bombero"),
                new int[]{2, 4, 3, 2}, 0.5F, 12, 6,
                "-60% daño por fuego y -20% por explosiones")
                .fire(-0.6).explosion(-0.2));
        add(new Outfit("policia", "Policía",
                n("Gorra de policía", "Camisa de policía", "Pantalón de policía", "Botas de policía"),
                new int[]{1, 3, 2, 1}, 0F, 10, 8,
                "+10% daño con proyectiles y -5% daño recibido")
                .projectile(0.10).damageTaken(-0.05));
        add(new Outfit("lenador", "Leñador",
                n("Gorro de lana", "Camisa a cuadros", "Jeans de trabajo", "Botas de trabajo"),
                new int[]{1, 3, 2, 1}, 0F, 9, 8,
                "+15% velocidad talando con hacha")
                .axe(0.15));
        add(new Outfit("chef", "Chef",
                n("Gorro de chef", "Filipina", "Pantalón de cocina", "Zapatos de cocina"),
                new int[]{1, 2, 1, 1}, 0F, 6, 6,
                "La comida te llena +1 extra")
                .food(1));
        add(new Outfit("granjero", "Granjero",
                n("Sombrero de paja", "Camisa de granjero", "Overol", "Botas de hule"),
                new int[]{1, 2, 2, 1}, 0F, 7, 8,
                "+15% probabilidad de cosecha doble")
                .crops(0.15));
        add(new Outfit("obrero", "Obrero",
                n("Casco de obra", "Chaleco reflejante", "Pantalón de obra", "Botas con casquillo"),
                new int[]{2, 3, 2, 2}, 0F, 10, 8,
                "-10% daño recibido y -20% daño por caída")
                .damageTaken(-0.10).fall(-0.20));
        add(new Outfit("mecanico", "Mecánico",
                n("Gorra de mecánico", "Overol de mecánico (parte de arriba)", "Overol de mecánico (pantalón)", "Botas de mecánico"),
                new int[]{1, 3, 2, 1}, 0F, 9, 6,
                "+10% velocidad para romper bloques")
                .mining(0.10));
        add(new Outfit("medico", "Médico",
                n("Gorro quirúrgico", "Bata médica", "Pantalón quirúrgico", "Zapatos clínicos"),
                new int[]{1, 2, 1, 1}, 0F, 6, 6,
                "Te curas un 15% más rápido")
                .healing(0.15));
        add(new Outfit("guardia", "Guardia",
                n("Gorra de guardia", "Camisa de guardia", "Pantalón de guardia", "Botas de guardia"),
                new int[]{1, 3, 2, 1}, 0F, 9, 6,
                "-8% daño recibido")
                .damageTaken(-0.08));
    }

    /** Ropa con la que empieza cada profesión. */
    private static final Map<String, String> BY_PROFESSION = Map.ofEntries(
            Map.entry("desempleado", "casual"),
            Map.entry("bombero", "bombero"),
            Map.entry("policia", "policia"),
            Map.entry("guardabosques", "lenador"),
            Map.entry("obrero", "obrero"),
            Map.entry("guardia", "guardia"),
            Map.entry("carpintero", "obrero"),
            Map.entry("ladron", "deportivo"),
            Map.entry("chef", "chef"),
            Map.entry("reparador", "mecanico"),
            Map.entry("granjero", "granjero"),
            Map.entry("pescador", "lenador"),
            Map.entry("doctor", "medico"),
            Map.entry("enfermero", "medico"),
            Map.entry("veterano", "civil"),
            Map.entry("lenador", "lenador"),
            Map.entry("instructor", "deportivo"),
            Map.entry("hamburguesas", "chef"),
            Map.entry("electricista", "obrero"),
            Map.entry("ingeniero", "obrero"),
            Map.entry("herrero", "mecanico"),
            Map.entry("mecanico", "mecanico")
    );

    public static Outfit get(String id) {
        return id == null ? null : ALL.get(id);
    }

    public static Collection<Outfit> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static Outfit forProfession(String professionId) {
        return get(BY_PROFESSION.getOrDefault(professionId, "civil"));
    }

    private Outfits() {}
}
