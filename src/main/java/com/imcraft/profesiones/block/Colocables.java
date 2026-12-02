package com.imcraft.profesiones.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Qué objetos se pueden dejar puestos en el mundo (agachado + clic derecho arriba de un bloque) y cómo se dibujan.
 * GRANDE: uno solo por bloque, asentado como está modelado (batería, alternador, kits...).
 * PILA: se apilan hasta {@link #MAX_PILA} en el mismo bloque (libros, revistas, VHS, libritos, moldes, celdas).
 * MONTON: piezas chicas sueltas; cada clic agrega {@link #porClic} y el montón crece en 3 tamaños
 * (modelos models/item/monton/&lt;id&gt;_1..3, de tools/forja3d.py).
 * Para agregar un objeto nuevo basta con sumarlo en {@link #de(ItemStack)}.
 */
public final class Colocables {

    public static final int MAX_PILA = 6;
    public static final int MAX_MONTON = 64;

    public enum Tipo { GRANDE, PILA, MONTON }

    /** Piezas que se ponen en montoncito (deben tener sus 3 modelos en models/item/monton/). */
    public static final java.util.List<String> MONTONES = java.util.List.of("clavos", "remaches", "electrodos", "fundente", "varilla_delgada",
            "boquilla",
            // medicinas (4.20.3, modelos de tools/medicina3d.py)
            "analgesicos", "antibioticos", "complejo_b", "carbon_activado", "ferula", "gotas_oidos", "gotas_ojos",
            "inhalador", "pomada_quemaduras", "te_tila",
            // materiales y química (4.20.4, modelos de tools/materiales3d.py): polvos, pedacería, envases y piezas
            "azufre", "cal_viva", "salitre", "ceniza", "carburo_calcio", "escoria", "chatarra",
            "etanol", "lejia", "solvente", "resortes", "refacciones");

    /** Lo más que cabe en un montón de este objeto (su pila, hasta 64). */
    public static int maxMonton(ItemStack st) {
        return Math.min(MAX_MONTON, st.getMaxStackSize());
    }

    /** Cuántas piezas se ponen por clic: 1/8 del montón lleno (8 de 64, 2 de 16). */
    public static int porClic(ItemStack st) {
        return Math.max(1, maxMonton(st) / 8);
    }

    /** Tamaño del montón (1, 2 o 3) según qué tan lleno está (hasta 1/4, hasta 5/8, más). */
    public static int tam(ItemStack st) {
        float f = st.getCount() / (float) maxMonton(st);
        return f <= 0.25F ? 1 : f <= 0.625F ? 2 : 3;
    }

    public static ResourceLocation modeloMonton(ItemStack st) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return new ResourceLocation("imcraftprof", "item/monton/" + (id == null ? "clavos" : id.getPath()) + "_" + tam(st));
    }

    /**
     * escala: tamaño con que se dibuja (1 = el modelo ocupa un bloque).
     * acostar: el modelo está de pie en el plano XY (libros, revistas) y se acuesta girándolo 90° en X.
     * grosor: alto que ocupa ya puesto, en píxeles del modelo (antes de escalar).
     * base: donde empieza el modelo (px) para que toque el piso: la Y más baja, o la Z más baja si se acuesta.
     */
    public record Spec(Tipo tipo, float escala, boolean acostar, float grosor, float base, boolean papel) {
        public float alto() { return grosor * escala / 16F; }
    }

    private static final Spec ENERGIA = new Spec(Tipo.GRANDE, 0.5F, false, 14F, 1F, false);
    private static final Spec KIT = new Spec(Tipo.GRANDE, 0.55F, false, 13F, 1F, false);
    private static final Spec LIBRO = new Spec(Tipo.PILA, 0.6F, true, 4F, 6F, true);
    private static final Spec REVISTA = new Spec(Tipo.PILA, 0.6F, true, 1F, 7.5F, true);
    private static final Spec LIBRITO = new Spec(Tipo.PILA, 0.6F, true, 0.8F, 7.6F, true);
    private static final Spec VHS = new Spec(Tipo.PILA, 0.6F, true, 2.5F, 6.75F, false);
    // herramientas y tanques (4.20.2, modelos de tools/herramientas3d.py)
    private static final Spec TANQUE = new Spec(Tipo.GRANDE, 1F, false, 15F, 0F, false);
    private static final java.util.Map<String, Spec> SUELTOS = java.util.Map.ofEntries(
            java.util.Map.entry("atizador", new Spec(Tipo.PILA, 1F, true, 0.8F, 7.6F, false)),
            java.util.Map.entry("cepillo_alambre", new Spec(Tipo.PILA, 0.6F, true, 3.15F, 5.6F, false)),
            java.util.Map.entry("cizalla", new Spec(Tipo.PILA, 1F, true, 1.4F, 7.3F, false)),
            java.util.Map.entry("desarmador", new Spec(Tipo.PILA, 0.5F, true, 2.8F, 6.6F, false)),
            java.util.Map.entry("soplete", new Spec(Tipo.PILA, 0.75F, true, 2.2F, 6.9F, false)),
            java.util.Map.entry("aguja", new Spec(Tipo.PILA, 0.45F, true, 0.4F, 7.8F, false)),
            java.util.Map.entry("hoja_sierra", new Spec(Tipo.PILA, 0.75F, true, 0.6F, 7.7F, false)),
            java.util.Map.entry("quemador", new Spec(Tipo.PILA, 0.7F, false, 3F, 0F, false)),
            java.util.Map.entry("instrumental", new Spec(Tipo.PILA, 0.8F, false, 0.9F, 0F, false)),
            java.util.Map.entry("agujas_maquina", new Spec(Tipo.PILA, 0.6F, false, 0.85F, 0F, true)),
            // materiales en pila (4.20.4, modelos de tools/materiales3d.py)
            java.util.Map.entry("placas_acero", new Spec(Tipo.PILA, 0.9F, false, 1.1F, 0F, false)),
            java.util.Map.entry("varillas_oxidadas", new Spec(Tipo.PILA, 1F, false, 1.5F, 0F, false)),
            java.util.Map.entry("ladrillo_refractario", new Spec(Tipo.PILA, 0.7F, false, 2.65F, 0F, false)),
            java.util.Map.entry("cemento", new Spec(Tipo.PILA, 0.9F, false, 3.9F, 0F, true)),
            java.util.Map.entry("alambre_cobre", new Spec(Tipo.PILA, 0.7F, false, 2.4F, 0F, false)),
            java.util.Map.entry("cables", new Spec(Tipo.PILA, 0.7F, false, 1.8F, 0F, false)),
            java.util.Map.entry("manguera", new Spec(Tipo.PILA, 0.8F, false, 1.8F, 0F, false)),
            java.util.Map.entry("jabon", new Spec(Tipo.PILA, 0.6F, false, 2.25F, 0F, false)),
            java.util.Map.entry("sebo", new Spec(Tipo.PILA, 0.6F, false, 3.4F, 0F, false)),
            java.util.Map.entry("trapo", new Spec(Tipo.PILA, 0.7F, false, 1.4F, 0F, true)),
            // refuerzos de auto y chasis (4.20.5, modelos de tools/refuerzos3d.py; el frente -z mira al jugador)
            java.util.Map.entry("defensa_vigas", new Spec(Tipo.GRANDE, 1F, false, 6.5F, 0F, false)),
            java.util.Map.entry("defensa_lamina", new Spec(Tipo.GRANDE, 1F, false, 5.3F, 0F, false)),
            java.util.Map.entry("pala_v", new Spec(Tipo.GRANDE, 1F, false, 7.3F, 0F, false)),
            java.util.Map.entry("defensa_tubo", new Spec(Tipo.GRANDE, 1F, false, 8F, 0F, false)),
            java.util.Map.entry("puas_acero", new Spec(Tipo.GRANDE, 0.9F, false, 5.4F, 0F, false)),
            java.util.Map.entry("estacas", new Spec(Tipo.GRANDE, 1F, false, 2.4F, 0F, false)),
            java.util.Map.entry("chasis_compacto", new Spec(Tipo.GRANDE, 1F, false, 2F, 0F, false)),
            java.util.Map.entry("chasis_deportivo", new Spec(Tipo.GRANDE, 1F, false, 1.8F, 0F, false)),
            java.util.Map.entry("chasis_todoterreno", new Spec(Tipo.GRANDE, 1F, false, 2.6F, 0F, false)),
            java.util.Map.entry("chasis_minibus", new Spec(Tipo.GRANDE, 1F, false, 2.2F, 0F, false)),
            java.util.Map.entry("ventanas_madera", new Spec(Tipo.PILA, 0.9F, false, 1.75F, 0F, true)),
            java.util.Map.entry("costados_madera", new Spec(Tipo.PILA, 0.9F, false, 1.75F, 0F, true)),
            java.util.Map.entry("ventanas_lamina", new Spec(Tipo.PILA, 0.9F, false, 0.65F, 0F, false)),
            java.util.Map.entry("costados_lamina", new Spec(Tipo.PILA, 0.9F, false, 0.95F, 0F, false)),
            java.util.Map.entry("reja_ventanas", new Spec(Tipo.PILA, 0.9F, false, 1.05F, 0F, false)));
    private static final Spec MOLDE = new Spec(Tipo.PILA, 0.8F, false, 3.2F, 0F, false);
    private static final Spec MONTON = new Spec(Tipo.MONTON, 1F, false, 4F, 0F, false);
    private static final Spec CELDA = new Spec(Tipo.PILA, 0.8F, false, 1.3F, 0F, false);

    @Nullable
    public static Spec de(ItemStack st) {
        if (st.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (id == null || !id.getNamespace().equals("imcraftprof")) return null;
        String p = id.getPath();
        switch (p) {
            case "alternador", "bateria_auto", "inversor", "regulador_carga": return ENERGIA;
            case "celda_solar": return CELDA;
            default: break;
        }
        if (MONTONES.contains(p)) return MONTON;
        if (p.startsWith("tanque_")) return TANQUE;
        Spec suelto = SUELTOS.get(p);
        if (suelto != null) return suelto;
        if (p.startsWith("kit_")) return KIT;
        if (p.startsWith("libro_")) return LIBRO;
        if (p.startsWith("revista_")) return REVISTA;
        if (p.startsWith("diy_")) return LIBRITO;
        if (p.startsWith("vhs_")) return VHS;
        if (p.startsWith("molde_")) return MOLDE;
        return null;
    }

    private Colocables() {}
}
