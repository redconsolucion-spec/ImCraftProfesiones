package com.imcraft.profesiones.world;

import net.minecraft.server.level.ServerLevel;

/**
 * Nombre de cada ciudad según su CENTRO de Lost Cities (el mismo que decide el radio y los edificios). Siempre sale
 * igual para el mismo mundo y el mismo centro. Con Lost Cities, nombres inventados con sabor mexicano; con el
 * plano propio, el nombre que le dio el plano (estilo Knox Country).
 */
public final class CityNames {

    /** Lugar: nombre, zona y centro (en chunks) de la ciudad de Lost Cities. */
    public record Place(String name, Zones.Zone zone, int centerX, int centerZ, float radius, String style) {
        public long key() {
            return ((long) centerX << 32) ^ (centerZ & 0xffffffffL);
        }

        public String kind() {
            return switch (zone) {
                case PUEBLO -> "Pueblo";
                case METROPOLI -> "Metrópoli";
                default -> "Ciudad";
            };
        }

        /** "Pueblo San Mateo…", "Ciudad Villa Herrera", pero "Ciudad Ocampo" (sin repetir "Ciudad"). */
        public String label() {
            return name.startsWith(kind() + " ") ? name : kind() + " " + name;
        }

        public int blockX() {
            return centerX * 16 + 8;
        }

        public int blockZ() {
            return centerZ * 16 + 8;
        }
    }

    private static final String[] SANTOS = {"San Andrés", "San Isidro", "Santa Rosa", "San Miguel", "Santa Lucía", "San Rafael",
            "Santa Inés", "San Felipe", "San Bartolo", "Santa Clara", "San Lorenzo", "San Mateo", "San Juanito", "Santa Teresa",
            "San Nicolás", "Santa Ana", "San Pedro", "Santa Catarina", "San Simón", "San Gabriel", "Santo Tomás", "San Agustín"};
    private static final String[] DE = {"de las Ánimas", "del Río", "de la Loma", "del Encino", "de los Arcos", "de la Cruz",
            "del Valle", "de Abajo", "el Alto", "de las Flores", "del Mezquite", "de la Sierra", "de los Pinos", "del Ojo de Agua",
            "de las Piedras", "del Llano", "de la Cañada", "de los Sauces", "del Carrizal", "de la Presa"};
    private static final String[] PREFIJO_CIUDAD = {"Villa", "Ciudad", "Villa", "Ciudad", "Real de", "Puerto"};
    private static final String[] APELLIDOS = {"Arredondo", "Belmonte", "Cervera", "Duarte", "Escalante", "Fuentes", "Galindo",
            "Ibarra", "Lazcano", "Mondragón", "Navarrete", "Olvera", "Quintero", "Robledo", "Saldívar", "Treviño", "Urrutia",
            "Valdivia", "Zamora", "Altamira", "Bustamante", "Cárdenas", "Elizondo", "Garibay", "Herrera", "Larrañaga", "Medrano",
            "Ocampo", "Peralta", "Rentería", "Solórzano", "Villaseñor"};
    private static final String[] PREFIJO_METRO = {"Nueva", "Gran", "Nueva", "Ciudad Nueva de"};

    /** Lugar en el que está el punto (x, z) de bloque, o null si no es ciudad o no se sabe. */
    public static Place at(ServerLevel level, int x, int z) {
        if (!LostCitiesCompat.present()) return null;
        return of(level, LostCitiesCompat.chunk(level, x >> 4, z >> 4));
    }

    public static Place of(ServerLevel level, LostCitiesCompat.Chunk c) {
        if (c == null || !c.hasCenter()) return null;
        Zones.Zone zone = Zones.of(c);
        var propio = PlanoMundo.deEstilo(level, c.style());
        if (propio != null) {
            return new Place(propio.nombre, zone, c.centerX(), c.centerZ(), c.radius(), c.style());
        }
        return new Place(name(level.getSeed(), c.centerX(), c.centerZ(), zone), zone, c.centerX(), c.centerZ(), c.radius(), c.style());
    }

    /** Lugar de una mancha de ciudad del mapa: mira su centro y, si ahí no hay ciudad, alrededor. */
    public static Place near(ServerLevel level, int x, int z) {
        Place p = at(level, x, z);
        for (int r = 1; p == null && r <= 4; r++)
            for (int i = -r; i <= r && p == null; i++)
                for (int j = -r; j <= r && p == null; j++)
                    if (Math.max(Math.abs(i), Math.abs(j)) == r) p = at(level, x + i * 16, z + j * 16);
        return p;
    }

    public static String name(long seed, int cx, int cz, Zones.Zone zone) {
        long h = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        int a = (int) Math.floorMod(h, 1000003L), b = (int) Math.floorMod(h >>> 20, 1000003L);
        return switch (zone) {
            case PUEBLO -> SANTOS[a % SANTOS.length] + " " + DE[b % DE.length];
            case METROPOLI -> PREFIJO_METRO[b % PREFIJO_METRO.length] + " " + APELLIDOS[a % APELLIDOS.length];
            default -> PREFIJO_CIUDAD[b % PREFIJO_CIUDAD.length] + " " + APELLIDOS[a % APELLIDOS.length];
        };
    }

    private CityNames() {}
}
