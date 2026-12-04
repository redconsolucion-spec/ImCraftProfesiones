package com.imcraft.profesiones.data;

import java.util.List;

/**
 * Revistas al estilo Project Zomboid: al leerlas aprendes recetas.
 * Qué recetas desbloquea cada una se define en config/imcraftprof-kits.json ("recetas_bloqueadas").
 */
public final class Magazines {

    public record Magazine(String id, String name, String desc) {}

    public static final List<Magazine> ALL = List.of(
            new Magazine("herreria", "Herrería básica", "Herramientas, armas y armadura de hierro"),
            new Magazine("herreria_avanzada", "Herrería avanzada", "Herramientas, armas y armadura de diamante y netherita"),
            new Magazine("explosivos", "Manual de explosivos", "TNT y cargas de fuego"),
            new Magazine("electronica", "Electrónica para todos", "Repetidores, comparadores, pistones y otros mecanismos"),
            new Magazine("cocina", "Buena cocina", "Pasteles, tartas, galletas y comida dorada"),
            new Magazine("caza", "Revista de caza", "Ballestas y flechas especiales"),
            new Magazine("mecanica", "Mecánica automotriz", "Vagonetas, rieles y piezas de vehículos"),
            new Magazine("medicina", "Manual de medicina", "Medicinas e inyecciones de First Aid"),
            new Magazine("armas", "Revista de armas", "Mesas para fabricar armas y munición de TaCZ"),
            new Magazine("huerto", "El huerto en casa", "Abono, composta y huerto"),
            new Magazine("carbon", "Fuego y carbón", "Carbón vegetal, carbonera y ceniza"),
            new Magazine("carpinteria", "Carpintería práctica", "Muebles, puertas, escaleras y barcos"),
            new Magazine("costura", "Costura fácil", "Telas, lana, cuero y ropa"),
            new Magazine("albanileria", "Albañilería para todos", "Ladrillo, piedra, vidrio, cal, cemento y concreto"),
            new Magazine("quimica", "Química casera", "Jabón, lejía, salitre, alambique y pociones"),
            new Magazine("refuerzos_1", "Reforzando tu nave I", "Refuerzos improvisados para autos: madera y lámina"),
            new Magazine("conservas", "Conservas caseras", "Enlatar bien: frascos, latas y baño María (menos botulismo)"),
            new Magazine("refuerzos_2", "Reforzando tu nave II", "Refuerzos de acero para autos: reja, placas, tubo, púas y pala en V"),
            new Magazine("almacenes", "Bodegas y almacenes", "Contenedores, terminal y sus piezas; ampliar sin vaciar")
    );

    public static Magazine get(String id) {
        for (Magazine m : ALL) if (m.id().equals(id)) return m;
        return null;
    }

    private Magazines() {}
}
