package com.imcraft.profesiones.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mejoras de las mesas: 3 por mesa, cada una en su espacio (0, 1, 2). Sin clases de cliente. */
public final class MejorasMesa {

    /**
     * Multiplicadores (1 = sin cambio) y extras de una mejora.
     * @param exentos padecimientos que ya no se arriesgan al fabricar en esta mesa (campanas y extractores)
     * @param especial "netherita" (la fragua funde netherita) o "nivel_alto" (recetas de nivel alto de costura)
     */
    public record Mejora(String id, String mesa, int espacio, String nombre, String efecto,
                         double accidentes, double fallas, double suciedad, double desgaste, double rinde,
                         List<String> exentos, String especial) {
        public String itemId() {
            return "mejora_" + id;
        }
    }

    public static final List<Mejora> TODAS = new ArrayList<>();
    private static final Map<String, Mejora> BY_ID = new LinkedHashMap<>();

    private static void m(String mesa, int esp, String id, String nombre, String efecto, double acc, double fal, double suc,
                          double des, double rinde, List<String> exentos, String especial) {
        Mejora x = new Mejora(id, mesa, esp, nombre, efecto, acc, fal, suc, des, rinde, exentos, especial);
        TODAS.add(x);
        BY_ID.put(id, x);
    }

    static {
        List<String> no = List.of();
        m("mesa_trabajo", 0, "tornillo_banco", "Tornillo de banco", "−50 % accidentes", 0.5, 1, 1, 1, 0, no, "");
        m("mesa_trabajo", 1, "juego_herramientas", "Juego de herramientas", "−40 % desgaste", 1, 1, 1, 0.6, 0, no, "");
        m("mesa_trabajo", 2, "lampara_trabajo", "Lámpara de trabajo", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("banco_carpintero", 0, "guarda_sierra", "Guarda de sierra", "−50 % accidentes", 0.5, 1, 1, 1, 0, no, "");
        m("banco_carpintero", 1, "extractor_aserrin", "Extractor de aserrín", "−40 % suciedad", 1, 1, 0.6, 1, 0, List.of("pulmones"), "");
        m("banco_carpintero", 2, "sierra_electrica", "Sierra eléctrica", "20 % de que rinda 1 más", 1, 1, 1, 1, 0.2, no, "");
        m("fragua", 0, "crisol", "Crisol de alta temperatura", "Funde netherita", 1, 1, 1, 1, 0, no, "netherita");
        m("fragua", 1, "fuelle", "Fuelle mecánico", "−40 % desgaste, calienta más rápido", 1, 1, 1, 0.6, 0, no, "");
        m("fragua", 2, "campana", "Campana extractora", "−40 % escoria, sin humo en los pulmones", 1, 1, 0.6, 1, 0, List.of("pulmones"), "");
        m("soldadura", 0, "soldadora_inversora", "Soldadora inverter", "−50 % fallas; necesita corriente y electrodos", 1, 0.5, 1, 1, 0, no, "electrica");
        m("soldadura", 1, "extractor_humo", "Extractor de humo", "−40 % suciedad, sin humo", 1, 1, 0.6, 1, 0, List.of("pulmones", "nervios"), "");
        m("soldadura", 2, "mesa_sujecion", "Mesa de sujeción", "−50 % accidentes", 0.5, 1, 1, 1, 0, no, "");
        m("taller_mecanico", 0, "gato_hidraulico", "Gato hidráulico", "−40 % desgaste", 1, 1, 1, 0.6, 0, List.of("espalda"), "");
        m("taller_mecanico", 1, "compresor", "Compresor", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("taller_mecanico", 2, "extintor", "Extintor", "−70 % accidentes", 0.3, 1, 1, 1, 0, no, "");
        // 5.10: molino (el motor solo sirve con corriente)
        m("molino", 0, "motor_molino", "Motor", "Muele 4 veces más rápido, −70 % accidentes; necesita luz", 0.3, 1, 1, 1, 0, no, "motor");
        m("molino", 1, "criba", "Criba", "−50 % fallas, −30 % suciedad", 1, 0.5, 0.7, 1, 0, no, "");
        m("molino", 2, "muelas_labradas", "Muelas labradas", "Muele 25 % más rápido, −40 % desgaste", 1, 1, 1, 0.6, 0, no, "muelas");
        // 5.10.1: alternativa a las muelas (mismo espacio): más polvo, a velocidad normal
        m("molino", 2, "cuchilla_molino", "Cuchilla", "3 por hueso y 8 por bloque (en vez de 2 y 6)", 1, 1, 1, 1, 0, no, "cuchilla");
        m("cocina", 0, "campana_cocina", "Campana de cocina", "−40 % suciedad, sin humo", 1, 1, 0.6, 1, 0, List.of("pulmones"), "");
        m("cocina", 1, "extintor_cocina", "Extintor de cocina", "−70 % accidentes", 0.3, 1, 1, 1, 0, no, "");
        m("cocina", 2, "olla_expres", "Olla exprés", "20 % de que rinda 1 más", 1, 1, 1, 1, 0.2, no, "");
        m("costura", 0, "juego_agujas", "Juego de agujas", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("costura", 1, "carrete_grande", "Carrete grande", "−40 % desgaste", 1, 1, 1, 0.6, 0, no, "");
        m("costura", 2, "maquina_coser", "Máquina de coser", "Recetas de nivel alto, −50 % accidentes", 0.5, 1, 1, 1, 0, no, "nivel_alto");
        m("medicina", 0, "autoclave", "Autoclave", "−50 % accidentes, −40 % suciedad", 0.5, 1, 0.6, 1, 0, List.of("infeccion"), "");
        m("medicina", 1, "lampara_quirurgica", "Lámpara quirúrgica", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("medicina", 2, "bascula_precision", "Báscula de precisión", "20 % de que rinda 1 más", 1, 1, 1, 1, 0.2, no, "");
        m("banco_electronica", 0, "lupa_luz", "Lupa con luz", "−50 % accidentes", 0.5, 1, 1, 1, 0, List.of("ojos"), "");
        m("banco_electronica", 1, "multimetro", "Multímetro digital", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("banco_electronica", 2, "extractor_humo_elec", "Extractor de humo", "−40 % suciedad, sin humo", 1, 1, 0.6, 1, 0, List.of("pulmones", "nervios"), "");
        m("banco_municion", 0, "pared_antiexplosion", "Pared antiexplosión", "−70 % accidentes", 0.3, 1, 1, 1, 0, no, "");
        m("banco_municion", 1, "bascula_polvora", "Báscula de pólvora", "−50 % fallas", 1, 0.5, 1, 1, 0, no, "");
        m("banco_municion", 2, "prensa_progresiva", "Prensa progresiva", "20 % de que rinda 1 más", 1, 1, 1, 1, 0.2, no, "");
        // Versiones alternativas (mismo espacio que la principal)
        m("soldadura", 0, "equipo_oxiacetileno", "Equipo de oxiacetileno", "Suelda sin corriente: gasta oxígeno, acetileno y varilla de aporte",
                1, 1, 1, 1, 0, no, "gas");
        m("fragua", 1, "quemador_gas", "Quemador de gas", "Calienta con gas LP: −50 % escoria", 1, 1, 0.5, 1, 0, no, "gas_lp");
    }

    public static Mejora get(String id) {
        return BY_ID.get(id);
    }

    /** ¿Es la versión principal de su espacio (la que se ve con m=1) o una alternativa (m=2)? */
    public static boolean principal(Mejora x) {
        Mejora p = de(x.mesa(), x.espacio());
        return p != null && p.id().equals(x.id());
    }

    /** La mejora (principal) del espacio i de esta mesa. */
    public static Mejora de(String mesa, int espacio) {
        for (Mejora x : TODAS) if (x.mesa().equals(mesa) && x.espacio() == espacio) return x;
        return null;
    }

    private MejorasMesa() {}
}
