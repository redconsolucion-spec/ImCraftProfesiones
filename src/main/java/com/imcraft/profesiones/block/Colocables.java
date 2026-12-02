package com.imcraft.profesiones.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Qué objetos se pueden dejar puestos en el mundo (agachado + clic derecho arriba de un bloque) y cómo se dibujan.
 * GRANDE: uno solo por bloque, asentado como está modelado (batería, alternador, kits...).
 * PILA: se apilan hasta {@link #MAX_PILA} en el mismo bloque (libros, revistas, VHS, libritos, moldes, celdas).
 * MONTON: piezas chicas sueltas; cada clic agrega {@link #POR_CLIC} y el montón crece en 3 tamaños
 * (modelos models/item/monton/&lt;id&gt;_1..3, de tools/forja3d.py).
 * Para agregar un objeto nuevo basta con sumarlo en {@link #de(ItemStack)}.
 */
public final class Colocables {

    public static final int MAX_PILA = 6;
    public static final int POR_CLIC = 8, MAX_MONTON = 64;

    public enum Tipo { GRANDE, PILA, MONTON }

    /** Piezas que se ponen en montoncito (deben tener sus 3 modelos en models/item/monton/). */
    public static final java.util.List<String> MONTONES = java.util.List.of("clavos", "remaches", "electrodos", "fundente", "varilla_delgada");

    /** Tamaño del montón (1, 2 o 3) según cuántas piezas tiene. */
    public static int tam(int cuantos) {
        return cuantos <= 16 ? 1 : cuantos <= 40 ? 2 : 3;
    }

    public static ResourceLocation modeloMonton(ItemStack st) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return new ResourceLocation("imcraftprof", "item/monton/" + (id == null ? "clavos" : id.getPath()) + "_" + tam(st.getCount()));
    }

    /**
     * escala: tamaño con que se dibuja (1 = el modelo ocupa un bloque).
     * acostar: el modelo está de pie en el plano XY (libros, revistas) y se acuesta girándolo 90° en X.
     * grosor: alto que ocupa ya puesto, en píxeles del modelo (antes de escalar).
     * base: altura (px del modelo) donde empieza el modelo; se baja para que toque el piso.
     */
    public record Spec(Tipo tipo, float escala, boolean acostar, float grosor, float base, boolean papel) {
        public float alto() { return grosor * escala / 16F; }
    }

    private static final Spec ENERGIA = new Spec(Tipo.GRANDE, 0.5F, false, 14F, 1F, false);
    private static final Spec KIT = new Spec(Tipo.GRANDE, 0.55F, false, 13F, 1F, false);
    private static final Spec LIBRO = new Spec(Tipo.PILA, 0.6F, true, 4F, 0F, true);
    private static final Spec REVISTA = new Spec(Tipo.PILA, 0.6F, true, 1F, 0F, true);
    private static final Spec LIBRITO = new Spec(Tipo.PILA, 0.6F, true, 0.8F, 0F, true);
    private static final Spec VHS = new Spec(Tipo.PILA, 0.6F, true, 2.5F, 0F, false);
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
