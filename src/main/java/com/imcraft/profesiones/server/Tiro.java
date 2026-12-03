package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Fragua;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Arcos, ballestas, flechas y escudos por componentes (5.0, PROPUESTA §1C y §1D). Son los objetos vanilla con el NBT
 * "imcraft_tiro"; los arma {@link TiroRecipe}.
 * - Arco {tipo arco, madera, cal, cuerda}: la tensión (madera, cuerda y calidad) sube el daño y el alcance y tarda más en tensar.
 * - Ballesta {tipo ballesta, madera, cal, metal, calArco, cuerda}: la tensión sale del metal del arco.
 * - Flecha {tipo flecha, punta, metal, astil, plumas}: daño, desvío y probabilidad de recuperarla (al recogerla conserva todo).
 * - Escudo {tipo escudo, madera, cal, refuerzo, correa}: desgaste al bloquear y tiempo para volver a cubrirse tras un hachazo.
 * 5.1 (PROPUESTA §1F, los arma {@link UtilRecipe}):
 * - Caña {tipo cana, madera, cal, metal, calAnzuelo}: picada más rápida (como Atracción) y desgaste.
 * - Tijeras {tipo tijeras, metal, cal} y encendedor {tipo encendedor, metal, cal}: desgaste; el encendedor a veces no prende.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Tiro {

    public static final String TAG = "imcraft_tiro";

    private static final Map<String, Double> TENSION_MADERA = Map.ofEntries(Map.entry("roble", 1.0), Map.entry("abeto", 1.0),
            Map.entry("abedul", 0.95), Map.entry("jungla", 1.0), Map.entry("acacia", 1.05), Map.entry("roble_oscuro", 1.1),
            Map.entry("mangle", 1.05), Map.entry("cerezo", 0.95), Map.entry("bambu", 0.9), Map.entry("carmesi", 1.05),
            Map.entry("distorsionada", 1.05));
    /** Metales del arco de la ballesta (varilla forjada). */
    public static final Map<String, Double> TENSION_METAL = Map.of("cobre", 1.0, "hierro", 1.1, "acero", 1.25, "oro", 0.9, "netherita", 1.35);
    private static final Map<String, Double> DESGASTE_METAL = Map.of("cobre", 0.8, "hierro", 0.7, "acero", 0.6, "oro", 1.0, "netherita", 0.5);
    /** Tijeras y encendedor: desgaste por metal. */
    private static final Map<String, Double> DESGASTE_HERR = Map.of("cobre", 1.3, "hierro", 1.0, "acero", 0.7, "oro", 1.5, "netherita", 0.5);
    /** Encendedor: probabilidad de no prender por metal (−5 % por nivel de calidad arriba de normal). */
    private static final Map<String, Double> FALLA_CHISPA = Map.of("cobre", 0.35, "hierro", 0.2, "acero", 0.05, "oro", 0.45, "netherita", 0.0);
    private static final Map<String, Double> CUBRIRSE_METAL = Map.of("cobre", 0.85, "hierro", 0.8, "acero", 0.7, "oro", 0.9, "netherita", 0.6);
    /** Daño extra de la punta forjada por metal (la flecha vanilla hace 2). */
    private static final Map<String, Double> PUNTA_METAL = Map.of("cobre", 0.5, "hierro", 1.0, "acero", 1.5, "oro", 0.5, "netherita", 2.0);

    public static CompoundTag datos(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t == null || t.getString("tipo").isEmpty() ? null : t;
    }

    private static int cal(CompoundTag t, String k) {
        return Math.max(0, Math.min(4, t.contains(k) ? t.getInt(k) : 2));
    }

    private static String nombreMadera(CompoundTag t) {
        return Componentes.madera(t.getString("madera")).nombre();
    }

    private static String metal(String m) {
        Fragua.Metal met = Fragua.METALES.get(m);
        return met == null ? m : met.nombre().toLowerCase();
    }

    // ---------- números ----------

    /** Tensión del arco o la ballesta (1 = vanilla). */
    public static double tension(CompoundTag t) {
        String cu = t.getString("cuerda");
        double tendon = "tendon".equals(cu) ? 1 : 0, fibra = "fibra".equals(cu) ? 1 : 0; // 5.2: cuerda de fibra, más floja
        if ("ballesta".equals(t.getString("tipo")))
            return TENSION_METAL.getOrDefault(t.getString("metal"), 1.0) * (1 + (cal(t, "calArco") - 2) * 0.05) * (1 + 0.05 * tendon - 0.05 * fibra);
        if ("arco".equals(t.getString("tipo")))
            return TENSION_MADERA.getOrDefault(t.getString("madera"), 1.0) * (1 + (cal(t, "cal") - 2) * 0.05) * (1 + 0.1 * tendon - 0.1 * fibra);
        return 1;
    }

    /** Multiplicador de desgaste (lo usa {@link Componentes#ajustarDesgaste}). */
    public static double desgaste(ItemStack st) {
        CompoundTag t = datos(st);
        if (t == null) return 1;
        double calF = 1 - (cal(t, "cal") - 2) * 0.075;
        return switch (t.getString("tipo")) {
            case "arco" -> Componentes.madera(t.getString("madera")).desg() * calF * cuerdaDesg(t);
            case "ballesta" -> calF * cuerdaDesg(t) * Map.of("cobre", 1.0, "hierro", 0.9, "acero", 0.8, "oro", 1.2, "netherita", 0.7)
                    .getOrDefault(t.getString("metal"), 1.0);
            case "escudo" -> Componentes.madera(t.getString("madera")).desg() * calF
                    * DESGASTE_METAL.getOrDefault(t.getString("refuerzo"), 1.0) * ("trapo".equals(t.getString("correa")) ? 1.15 : 1);
            case "cana" -> Componentes.madera(t.getString("madera")).desg() * calF
                    * Map.of("acero", 0.85, "netherita", 0.75).getOrDefault(t.getString("metal"), 1.0);
            case "tijeras", "encendedor" -> calF * DESGASTE_HERR.getOrDefault(t.getString("metal"), 1.0);
            // 5.2: atizador, desarmador o cizalla con mango
            case "enmangado" -> 0.85 * calF * Componentes.madera(t.getString("madera")).desg() * switch (t.getString("mango")) {
                case "forrado" -> 0.8;
                case "hueso" -> 0.9;
                default -> 1.0;
            };
            default -> 1;
        };
    }

    private static double cuerdaDesg(CompoundTag t) {
        return switch (t.getString("cuerda")) {
            case "tendon" -> 0.9;
            case "fibra" -> 1.2;
            default -> 1;
        };
    }

    /** Escudo: multiplicador del tiempo para volver a cubrirse tras un hachazo (vanilla 5 s). */
    public static double cubrirse(CompoundTag t) {
        return CUBRIRSE_METAL.getOrDefault(t.getString("refuerzo"), 1.0) * (1 - (cal(t, "cal") - 2) * 0.05)
                * ("trapo".equals(t.getString("correa")) ? 1.1 : 1);
    }

    /** Caña: niveles de Atracción extra (anzuelo de acero, oro o netherita +1; vara buena o mejor +1; defectuosa −1). */
    public static int picada(ItemStack st) {
        CompoundTag t = datos(st);
        if (t == null || !"cana".equals(t.getString("tipo"))) return 0;
        int b = switch (t.getString("metal")) {
            case "acero", "oro", "netherita" -> 1;
            default -> 0;
        };
        int c = cal(t, "cal");
        if (c >= 3) b++;
        else if (c == 0) b--;
        return b;
    }

    public static double fallaChispa(CompoundTag t) {
        return Math.max(0, FALLA_CHISPA.getOrDefault(t.getString("metal"), 0.2) - (cal(t, "cal") - 2) * 0.05);
    }

    public static double danoFlecha(CompoundTag t) {
        return switch (t.getString("punta")) {
            case "hierro" -> 0.5;
            case "forjada" -> PUNTA_METAL.getOrDefault(t.getString("metal"), 1.0);
            default -> 0;
        };
    }

    /** Desvío extra (en unidades de "inexactitud" vanilla; 1 = lo que tira un esqueleto en difícil, aprox.). */
    public static double desvio(CompoundTag t) {
        return ("tallado".equals(t.getString("astil")) ? 0 : 1.0) + (t.getBoolean("plumas") ? 0 : 3.0);
    }

    public static double recuperar(CompoundTag t) {
        double r = switch (t.getString("punta")) {
            case "hierro" -> 0.75;
            case "forjada" -> 0.9;
            default -> 0.6;
        };
        if ("tallado".equals(t.getString("astil"))) r += 0.1;
        return Math.min(1, r);
    }

    private static String pct(double m) {
        return String.format("×%.2f", m);
    }

    // ---------- descripción ----------

    public static void descripcion(ItemStack st, List<Component> out) {
        CompoundTag t = datos(st);
        if (t == null) return;
        String cuerda = switch (t.getString("cuerda")) {
            case "tendon" -> "tendón";
            case "fibra" -> "fibra";
            default -> "hilo";
        };
        switch (t.getString("tipo")) {
            case "arco" -> {
                linea(out, "Duela de " + nombreMadera(t) + " (" + Fragua.CALIDAD[cal(t, "cal")] + "), cuerda de " + cuerda);
                linea(out, "Tensión " + pct(tension(t)) + " (daño y alcance; más tensión, más tarda en tensar)");
            }
            case "ballesta" -> {
                linea(out, "Culata de " + nombreMadera(t) + " (" + Fragua.CALIDAD[cal(t, "cal")] + "), arco de " + metal(t.getString("metal"))
                        + " (" + Fragua.CALIDAD[cal(t, "calArco")] + "), cuerda de " + cuerda);
                linea(out, "Tensión " + pct(tension(t)) + " (daño y alcance; más tensión, más tarda en cargar)");
            }
            case "flecha" -> {
                String punta = switch (t.getString("punta")) {
                    case "hierro" -> "pepita de hierro";
                    case "forjada" -> "punta forjada de " + metal(t.getString("metal"));
                    default -> "pedernal";
                };
                double d = danoFlecha(t);
                linea(out, "Punta: " + punta + (d > 0 ? " (daño +" + d + ")" : ""));
                linea(out, "Astil " + ("tallado".equals(t.getString("astil")) ? "tallado" : "crudo") + ", "
                        + (t.getBoolean("plumas") ? "con plumas" : "sin plumas") + (desvio(t) > 0 ? " (se desvía)" : " (derecha)"));
                linea(out, "Se recupera: " + Math.round(recuperar(t) * 100) + " %");
            }
            case "escudo" -> {
                String ref = t.getString("refuerzo");
                linea(out, "Tablas de " + nombreMadera(t) + (ref.isEmpty() ? ", sin borde" : ", borde de " + metal(ref)) + ", correa de "
                        + ("trapo".equals(t.getString("correa")) ? "trapo" : "cuero"));
                linea(out, "Tras un hachazo te cubres en " + String.format("%.1f", 5 * cubrirse(t)) + " s");
            }
            case "cana" -> {
                linea(out, "Vara de " + nombreMadera(t) + " (" + Fragua.CALIDAD[cal(t, "cal")] + "), anzuelo de " + metal(t.getString("metal"))
                        + " (" + Fragua.CALIDAD[cal(t, "calAnzuelo")] + ")");
                int p = picada(st);
                if (p != 0) linea(out, "Picada " + (p > 0 ? "más rápida (+" + p + ")" : "más lenta (" + p + ")"));
            }
            case "tijeras" -> linea(out, "Hojas de " + metal(t.getString("metal")) + " (" + Fragua.CALIDAD[cal(t, "cal")] + ")");
            case "enmangado" -> linea(out, ("hueso".equals(t.getString("mango")) ? "Mango de hueso"
                    : ("forrado".equals(t.getString("mango")) ? "Mango forrado de " : "Mango tallado de ") + nombreMadera(t))
                    + " (" + Fragua.CALIDAD[cal(t, "cal")] + ")");
            case "encendedor" -> {
                linea(out, "Eslabón de " + metal(t.getString("metal")) + " (" + Fragua.CALIDAD[cal(t, "cal")] + ")");
                double f = fallaChispa(t);
                linea(out, f <= 0 ? "Siempre prende" : "No prende " + Math.round(f * 100) + " % de las veces");
            }
            default -> {
                return;
            }
        }
        double d = desgaste(st);
        if (Math.abs(d - 1) > 0.01) linea(out, "Desgaste " + pct(d));
    }

    private static void linea(List<Component> out, String s) {
        out.add(Component.literal(s).withStyle(ChatFormatting.GRAY));
    }

    // ---------- eventos ----------

    /** Más tensión, más tarda en tensar el arco (la carga cuenta menos). */
    @SubscribeEvent
    public static void onSoltar(ArrowLooseEvent e) {
        CompoundTag t = datos(e.getBow());
        if (t == null) return;
        double ten = tension(t);
        if (ten != 1) e.setCharge((int) Math.round(e.getCharge() / ten));
    }

    /** Al salir la flecha: tensión del arma y punta, astil y plumas de la flecha. */
    @SubscribeEvent
    public static void onFlecha(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getEntity() instanceof AbstractArrow a)) return;
        if (!(a.getOwner() instanceof Player p)) return;
        CompoundTag pd = a.getPersistentData();
        if (pd.getBoolean("imcraft_tiro_ok")) return;
        pd.putBoolean("imcraft_tiro_ok", true);
        ItemStack arma = arma(p);
        if (arma.isEmpty()) return;
        CompoundTag ta = datos(arma);
        double ten = (ta != null ? tension(ta) : 1) * (1 + Rareza.valor(arma, "tension")); // 5.2: rareza
        if (ten != 1) a.setDeltaMovement(a.getDeltaMovement().scale(ten));
        double prec = Math.min(0.9, Rareza.valor(arma, "precision"));
        if (prec > 0) {
            // 5.2: precisión de la rareza: acerca la flecha a donde miras (no a las de los lados del multitiro)
            Vec3 v = a.getDeltaMovement(), mira = p.getLookAngle();
            double len = v.length();
            if (len > 0 && v.normalize().dot(mira) > 0.995)
                a.setDeltaMovement(v.normalize().scale(1 - prec).add(mira.scale(prec)).normalize().scale(len));
        }
        ItemStack mun = municion(p, arma);
        CompoundTag tf = mun.isEmpty() ? null : datos(mun);
        if (tf == null) return;
        a.setBaseDamage(a.getBaseDamage() + danoFlecha(tf));
        double dv = desvio(tf);
        if (dv > 0) {
            RandomSource r = a.level().getRandom();
            Vec3 v = a.getDeltaMovement();
            double k = 0.0075 * dv * v.length();
            a.setDeltaMovement(v.add(r.triangle(0, 1.7) * k, r.triangle(0, 1.7) * k, r.triangle(0, 1.7) * k));
        }
        if (a.pickup == AbstractArrow.Pickup.ALLOWED) {
            if (a.level().getRandom().nextDouble() >= recuperar(tf)) a.pickup = AbstractArrow.Pickup.DISALLOWED;
            else pd.put(TAG, tf.copy()); // la recoge con sus componentes (FlechaRecogidaMixin)
        }
    }

    private static ItemStack arma(Player p) {
        if (p.getUseItem().getItem() instanceof BowItem) return p.getUseItem();
        for (ItemStack st : List.of(p.getMainHandItem(), p.getOffhandItem()))
            if (st.getItem() instanceof CrossbowItem || st.getItem() instanceof BowItem) return st;
        return ItemStack.EMPTY;
    }

    /** Flecha que se está tirando: la de la ballesta (aún cargada) o la que el arco va a gastar. */
    private static ItemStack municion(Player p, ItemStack arma) {
        if (arma.getItem() instanceof CrossbowItem) {
            CompoundTag tag = arma.getTag();
            if (tag == null) return ItemStack.EMPTY;
            ListTag l = tag.getList("ChargedProjectiles", Tag.TAG_COMPOUND);
            return l.isEmpty() ? ItemStack.EMPTY : ItemStack.of(l.getCompound(0));
        }
        return p.getProjectile(arma);
    }

    /** Encendedor: a veces solo saca chispas. */
    @SubscribeEvent
    public static void onEncender(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        ItemStack st = e.getItemStack();
        if (e.getLevel().isClientSide() || !st.is(Items.FLINT_AND_STEEL)) return;
        CompoundTag t = datos(st);
        if (t == null || !"encendedor".equals(t.getString("tipo"))) return;
        if (e.getLevel().getRandom().nextDouble() >= fallaChispa(t)) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        e.getLevel().playSound(null, e.getPos(), net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE, net.minecraft.sounds.SoundSource.BLOCKS,
                0.6F, 0.6F + e.getLevel().getRandom().nextFloat() * 0.3F);
        st.hurtAndBreak(1, e.getEntity(), pl -> pl.broadcastBreakEvent(e.getHand()));
    }

    private static final Set<UUID> AJUSTADO = new HashSet<>();

    /** Escudo: tras un hachazo (vanilla 5 s sin cubrirse), el borde, la correa y la calidad cambian el tiempo. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        float pct = p.getCooldowns().getCooldownPercent(Items.SHIELD, 0);
        if (pct <= 0) {
            AJUSTADO.remove(p.getUUID());
            return;
        }
        if (pct < 0.97f || !AJUSTADO.add(p.getUUID())) return;
        ItemStack esc = p.getOffhandItem().getItem() instanceof ShieldItem ? p.getOffhandItem() : p.getMainHandItem();
        CompoundTag t = esc.getItem() instanceof ShieldItem ? datos(esc) : null;
        if (t == null) return;
        double m = cubrirse(t);
        if (Math.abs(m - 1) > 0.01) p.getCooldowns().addCooldown(Items.SHIELD, Math.max(10, (int) Math.round(100 * m)));
    }

    private Tiro() {}
}
