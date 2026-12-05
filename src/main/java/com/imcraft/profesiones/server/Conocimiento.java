package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Temas;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.brewing.PlayerBrewedPotionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Conocimiento: teoría (revistas; luego libritos, videos y enseñar) + práctica (intentos y nivel de la habilidad).
 * Sin saber, casi todo sale mal al principio: pierdes material y te puedes lastimar; cada intento enseña.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Conocimiento {

    private static final String KEY = "temas";

    // ------------------------------------------------------------------ datos del jugador

    private static CompoundTag datos(Player p) {
        CompoundTag root = PlayerData.root(p);
        return root.getCompound(KEY);
    }

    private static void guardar(Player p, CompoundTag t) {
        CompoundTag root = PlayerData.root(p);
        root.put(KEY, t);
        PlayerData.saveRoot(p, root);
    }

    public static int intentos(Player p, String tema) {
        return datos(p).getCompound(tema).getInt("p");
    }

    /** Teoría: 0 nada, 1 librito / te enseñaron, 2 video, 3 revista. */
    public static int teoria(Player p, String tema) {
        int t = datos(p).getCompound(tema).getInt("t");
        for (String rev : Temas.tema(tema).revistas) if (PlayerData.hasMagazine(p, rev)) return 3;
        return t;
    }

    /** Sube la teoría (no la baja). Devuelve true si subió. */
    public static boolean aprenderTeoria(Player p, String tema, int nivel) {
        CompoundTag d = datos(p);
        CompoundTag t = d.getCompound(tema);
        if (t.getInt("t") >= nivel) return false;
        t.putInt("t", nivel);
        d.put(tema, t);
        guardar(p, d);
        return true;
    }

    private static void sumarIntento(Player p, String tema) {
        CompoundTag d = datos(p);
        CompoundTag t = d.getCompound(tema);
        t.putInt("p", t.getInt("p") + 1);
        d.put(tema, t);
        guardar(p, d);
    }

    /** Cuenta un intento (procesos: horno, carbonera, fragua...). */
    public static void practicar(Player p, String tema) {
        if (falla(p, tema) > 0) sumarIntento(p, tema);
    }

    /**
     * Un proceso de un tema: ¿sale mal? Cuenta el intento, da XP y deja que otros aprendan viendo.
     * f: la falla ya calculada (para usar la de un objeto concreto); &lt;0 = calcular la del tema.
     */
    public static boolean intento(ServerPlayer p, String tema, double f) {
        if (f < 0) f = falla(p, tema);
        Temas.Tema t = Temas.tema(tema);
        if (!t.habilidad.isEmpty()) SkillData.addXp(p, t.habilidad, 2 + t.dificultad);
        observar(p, tema);
        if (f <= 0) return false;
        sumarIntento(p, tema);
        return p.getRandom().nextDouble() < f;
    }

    // ------------------------------------------------------------------ aprender viendo

    private static final java.util.Map<java.util.UUID, Long> AVISO_VER = new java.util.concurrent.ConcurrentHashMap<>();

    /** Los que están cerca (6 bloques), mirando y sin pared en medio, ganan "vistas" del tema; 5 vistas = teoría 1. */
    public static void observar(ServerPlayer actor, String tema) {
        Temas.Tema t = Temas.tema(tema);
        if (t.dificultad <= 0) return;
        boolean sabe = falla(actor, tema) <= 0;
        for (ServerPlayer o : actor.serverLevel().players()) {
            if (o == actor || o.isSpectator() || o.distanceToSqr(actor) > 36) continue;
            var hacia = actor.getEyePosition().subtract(o.getEyePosition()).normalize();
            if (o.getLookAngle().dot(hacia) < 0.6 || !o.hasLineOfSight(actor)) continue;
            if (teoria(o, tema) >= 1 || falla(o, tema) <= 0) continue;
            CompoundTag d = datos(o);
            CompoundTag tt = d.getCompound(tema);
            int vistas = tt.getInt("v") + (sabe ? 2 : 1);
            tt.putInt("v", vistas);
            d.put(tema, tt);
            guardar(o, d);
            if (vistas >= 10) {
                aprenderTeoria(o, tema, 1);
                o.sendSystemMessage(Component.literal("Viendo a " + actor.getName().getString() + " aprendiste lo básico de " + t.nombre + ".")
                        .withStyle(ChatFormatting.GREEN));
            } else {
                long ahora = o.level().getGameTime();
                Long antes = AVISO_VER.get(o.getUUID());
                if (antes == null || ahora - antes > 200) {
                    AVISO_VER.put(o.getUUID(), ahora);
                    o.displayClientMessage(Component.literal("Miras cómo trabaja " + actor.getName().getString() + ": aprendes algo de "
                            + t.nombre + (sabe ? "" : " (aunque tampoco sabe mucho)") + ".").withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ enseñar a propósito

    /** Enseñar un tema que dominas a otro (a 4 bloques). Una vez por día de juego por tema y alumno. */
    public static String ensenar(ServerPlayer maestro, ServerPlayer alumno, String tema) {
        Temas.Tema t = Temas.get().temas.get(tema);
        if (t == null || t.dificultad <= 0) return "Ese tema no existe.";
        if (maestro == alumno) return "No te puedes enseñar a ti mismo.";
        if (falla(maestro, tema) > 0) return "Todavía no dominas " + t.nombre + ": no lo puedes enseñar.";
        if (maestro.distanceToSqr(alumno) > 16) return alumno.getName().getString() + " está muy lejos (4 bloques máximo).";
        if (teoria(alumno, tema) >= 1 || falla(alumno, tema) <= 0) return alumno.getName().getString() + " ya sabe eso.";
        long dia = maestro.level().getDayTime() / 24000L;
        CompoundTag d = datos(alumno);
        CompoundTag tt = d.getCompound(tema);
        if (tt.getLong("dia_ensenado") == dia + 1) return "Hoy ya le enseñaste eso. Mañana.";
        tt.putLong("dia_ensenado", dia + 1);
        d.put(tema, tt);
        guardar(alumno, d);
        ENSENANDO.put(alumno.getUUID(), new Clase(maestro.getUUID(), tema, new int[]{0}));
        maestro.sendSystemMessage(Component.literal("Le enseñas " + t.nombre + " a " + alumno.getName().getString()
                + ". Quédense juntos 10 segundos.").withStyle(ChatFormatting.GREEN));
        alumno.sendSystemMessage(Component.literal(maestro.getName().getString() + " te está enseñando " + t.nombre
                + ". Quédate cerca 10 segundos.").withStyle(ChatFormatting.GREEN));
        return null;
    }

    private record Clase(java.util.UUID maestro, String tema, int[] t) {}

    private static final java.util.Map<java.util.UUID, Clase> ENSENANDO = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || !(event.player instanceof ServerPlayer al)) return;
        Clase c = ENSENANDO.get(al.getUUID());
        if (c == null) return;
        ServerPlayer m = al.server.getPlayerList().getPlayer(c.maestro());
        if (m == null || m.distanceToSqr(al) > 25) {
            ENSENANDO.remove(al.getUUID());
            al.displayClientMessage(Component.literal("Se separaron: se cortó la clase.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (++c.t()[0] % 20 == 0) al.displayClientMessage(Component.literal("Aprendiendo " + nombre(c.tema()) + ": "
                + (c.t()[0] * 100 / 200) + " %").withStyle(ChatFormatting.AQUA), true);
        if (c.t()[0] < 200) return;
        ENSENANDO.remove(al.getUUID());
        aprenderTeoria(al, c.tema(), 1);
        sumarIntento(al, c.tema());
        al.sendSystemMessage(Component.literal(m.getName().getString() + " te enseñó lo básico de " + nombre(c.tema())
                + ". Ahora a practicar.").withStyle(ChatFormatting.GREEN));
        m.sendSystemMessage(Component.literal("Terminaste de enseñarle a " + al.getName().getString() + ".").withStyle(ChatFormatting.GRAY));
        SkillData.addXp(m, Temas.tema(c.tema()).habilidad.isEmpty() ? "atletismo" : Temas.tema(c.tema()).habilidad, 10);
    }

    public static boolean porProfesion(Player p, String tema) {
        List<String> l = Temas.get().profesiones.get(PlayerData.profession(p));
        return l != null && l.contains(tema);
    }

    /** Teoría de una categoría (librito DIY): 0 o 1. */
    public static int teoriaCat(Player p, String cat) {
        return cat == null || cat.isEmpty() ? 0 : datos(p).getCompound("cat_" + cat).getInt("t");
    }

    public static boolean aprenderCategoria(Player p, String cat, int nivel) {
        return aprenderTeoria(p, "cat_" + cat, nivel);
    }

    /** Falla para un objeto concreto: la teoría es la mejor entre la del tema y la de su categoría (librito). */
    public static double falla(Player p, ItemStack st) {
        String tema = Temas.de(st);
        return falla(p, tema, Math.max(teoria(p, tema), teoriaCat(p, Temas.categoria(st))));
    }

    /** Probabilidad de que salga mal (0 = lo dominas). */
    public static double falla(Player p, String tema) {
        return falla(p, tema, teoria(p, tema));
    }

    /** Falla con una teoría dada (5.8.1: enlatar usa la de su revista o librito). */
    public static double falla(Player p, String tema, int teoriaUsada) {
        Temas.Data d = Temas.get();
        if (!d.activo || p.getAbilities().instabuild) return 0;
        Temas.Tema t = Temas.tema(tema);
        if (t.dificultad <= 0 || porProfesion(p, tema)) return 0;
        int dif = Math.min(3, t.dificultad);
        int teo = Math.max(0, Math.min(3, teoriaUsada));
        double base = d.falla_inicial.get(dif - 1).get(teo);
        double baja = d.baja_por_intento.get(dif - 1);
        int nivel = t.habilidad.isEmpty() ? 0 : SkillData.level(p, t.habilidad);
        double practica = intentos(p, tema) + nivel * d.intentos_por_nivel;
        double f = base * Math.pow(baja, practica * (1 + 0.5 * teo));
        return f < 0.02 ? 0 : f;
    }

    public static String nombre(String tema) {
        return Temas.tema(tema).nombre;
    }

    // ------------------------------------------------------------------ al fabricar

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack hecho = event.getCrafting();
        if (hecho.isEmpty()) return;
        boolean esmero = Esmero.consumir(p);   // 5.19.3 (cierra la decisión de esta pieza aunque no sea fabricar)
        boolean rapido = Esmero.rapido(p);     // Mayúsculas + clic: lo hecho ya está en el inventario (esto es una copia)
        if (EnsambleRecipe.esCambioMango(event.getInventory())) return;
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < event.getInventory().getContainerSize(); i++) grid.add(event.getInventory().getItem(i));
        if (Armaduras.aplica(hecho) && ArmaduraRecipe.esAjuste(grid)) return; // 5.1: forro, correas o reajuste no es fabricar
        // 5.8: abrir no es fabricar; sellar ya tiró su falla (botulismo escondido) en Enlatar.alFabricar
        if (hecho.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem || Enlatar.esAbrir(grid)) return;
        if (com.imcraft.profesiones.mochila.MochilaRecipe.es(grid)) { // 5.13.1: parchar o llenar no es fabricar
            SkillData.addXp(p, "costura", 2);
            return;
        }
        if (com.imcraft.profesiones.almacen.AmpliarRecipe.es(grid)) { // 5.14.1: ampliar no falla (no se pierde lo de adentro)
            SkillData.addXp(p, "mecanica", 6);
            return;
        }
        if (Retales.esCortar(grid)) { // 5.13.0: cortar ropa no es fabricar; da un poco de costura
            SkillData.addXp(p, "costura", 4);
            return;
        }
        String taller = TallerRecipe.tipo(grid); // 5.2: desarmar, afilar y enmangar no es fabricar
        if (taller != null) {
            if (taller.equals("desarmar")) {
                for (ItemStack x : TallerRecipe.extras(grid)) if (!p.getInventory().add(x.copy())) p.drop(x.copy(), false);
                SkillData.addXp(p, "mecanica", 2);
            }
            return;
        }
        if (EscribirRecipe.es(grid)) { // 5.19.3: escribir un librito o revista (cobra niveles; no falla)
            EscribirRecipe.cobrar(p, grid);
            return;
        }
        String tema = Temas.de(hecho);
        Temas.Tema t = Temas.tema(tema);
        double f = falla(p, hecho);
        if (esmero) {
            if (f > 0) sumarIntento(p, tema);
            f = 0;
            p.displayClientMessage(Component.literal("Con esmero: " + nombre(tema) + " te salió bien.").withStyle(ChatFormatting.AQUA), true);
        }
        // XP a la habilidad del tema (y a la segunda)
        if (!t.habilidad.isEmpty()) SkillData.addXp(p, t.habilidad, 3 + 2 * t.dificultad);
        if (!t.habilidad2.isEmpty()) SkillData.addXp(p, t.habilidad2, 2 + t.dificultad);
        observar(p, tema);
        if (f <= 0) return;
        sumarIntento(p, tema);
        if (p.getRandom().nextDouble() >= f) {
            double despues = falla(p, hecho);
            p.displayClientMessage(Component.literal("¡Te salió! " + nombre(tema) + (despues <= 0 ? ": ya le agarraste la onda."
                    : ": aún puede salir mal (" + Math.round(despues * 100) + " %).")).withStyle(ChatFormatting.GREEN), true);
            return;
        }
        // Salió mal
        if (hecho.isDamageableItem() && p.getRandom().nextFloat() < 0.4F) {
            int dano = (int) (hecho.getMaxDamage() * (0.4 + p.getRandom().nextFloat() * 0.3));
            ItemStack real = rapido ? recienHecho(p, hecho) : hecho;   // 5.19.3: con Mayúsculas + clic, el del inventario
            if (real != null) real.setDamageValue(Math.min(real.getMaxDamage() - 1, dano));
            p.displayClientMessage(Component.literal("Salió, pero chafa: no sabes bien cómo (" + nombre(tema) + ").")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            Container inv = event.getInventory();
            int devueltos = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack in = inv.getItem(i);
                if (!in.isEmpty() && p.getRandom().nextFloat() < 0.3F) {
                    ItemHandlerHelper.giveItemToPlayer(p, in.copyWithCount(1));
                    devueltos++;
                }
            }
            if (rapido) quitarHecho(p, hecho); // 5.19.3: con Mayúsculas + clic ya estaba en el inventario
            hecho.setCount(0);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
            p.displayClientMessage(Component.literal("Te salió mal: no sabes bien cómo (" + nombre(tema) + ")."
                    + (devueltos > 0 ? " Algo se salvó." : " Se perdió todo.")).withStyle(ChatFormatting.RED), true);
        }
        accidente(p, tema, t);
    }

    /** 5.19.3: ¿es fabricar de verdad (no parchar, ampliar, cortar, desarmar, abrir, escribir…)? Para el esmero. */
    public static boolean esFabricar(List<ItemStack> grid, ItemStack hecho) {
        if (hecho.isEmpty()) return false;
        if (Armaduras.aplica(hecho) && ArmaduraRecipe.esAjuste(grid)) return false;
        if (hecho.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem || Enlatar.esAbrir(grid)) return false;
        if (com.imcraft.profesiones.mochila.MochilaRecipe.es(grid) || com.imcraft.profesiones.almacen.AmpliarRecipe.es(grid)) return false;
        if (Retales.esCortar(grid) || TallerRecipe.tipo(grid) != null || EscribirRecipe.es(grid)) return false;
        return true;
    }

    /** El objeto recién hecho que ya entró al inventario con Mayúsculas + clic (el último igual, sin daño). */
    private static ItemStack recienHecho(ServerPlayer p, ItemStack copia) {
        var inv = p.getInventory().items;
        for (int i = inv.size() - 1; i >= 0; i--) {
            ItemStack x = inv.get(i);
            if (x.is(copia.getItem()) && x.getDamageValue() == 0 && x.getTag() != null && x.getTag().contains(Rareza.TIRADA)) return x;
        }
        for (int i = inv.size() - 1; i >= 0; i--) if (inv.get(i).is(copia.getItem()) && inv.get(i).getDamageValue() == 0) return inv.get(i);
        return null;
    }

    /** Quita del inventario lo que salió mal con Mayúsculas + clic (ya se había movido ahí). */
    private static void quitarHecho(ServerPlayer p, ItemStack copia) {
        int falta = copia.getCount();
        var inv = p.getInventory().items;
        for (int i = inv.size() - 1; i >= 0 && falta > 0; i--) {
            ItemStack x = inv.get(i);
            if (!x.is(copia.getItem())) continue;
            int q = Math.min(falta, x.getCount());
            x.shrink(q);
            falta -= q;
        }
    }

    private static void accidente(ServerPlayer p, String tema, Temas.Tema t) {
        if (t.riesgo.isEmpty()) return;
        Riesgos.tirar(p, t.riesgo, t.riesgo_prob, 1, t.proteccion, "aprender " + nombre(tema).toLowerCase());
        if (tema.equals("explosivos") && p.getRandom().nextFloat() < 0.3F) {
            p.level().explode(null, p.getX(), p.getY() + 0.5, p.getZ(), 1.2F, false, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
            Sintomas.atraer(p, 32);
        }
    }

    /** Horno, ahumador o alto horno: sin saber, parte de lo que sale se echa a perder (el carbón vegetal sale como ceniza). */
    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack st = event.getSmelting();
        if (st.isEmpty()) return;
        String tema = Temas.de(st);
        double f = falla(p, st);
        Temas.Tema t = Temas.tema(tema);
        if (!t.habilidad.isEmpty()) SkillData.addXp(p, t.habilidad, 1 + t.dificultad);
        observar(p, tema);
        if (f <= 0) return;
        sumarIntento(p, tema);
        int malos = 0;
        for (int i = 0; i < st.getCount(); i++) if (p.getRandom().nextDouble() < f) malos++;
        if (malos == 0) return;
        boolean carbon = st.is(net.minecraft.world.item.Items.CHARCOAL);
        st.shrink(malos);
        if (carbon) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(com.imcraft.profesiones.item.ModItems.CENIZA.get(), malos));
        p.displayClientMessage(Component.literal((carbon ? "Se te hizo ceniza " : "Se te echó a perder ") + malos + " (no sabes bien: "
                + nombre(tema) + ").").withStyle(ChatFormatting.GOLD), true);
    }

    /** Química: preparar pociones cuenta. */
    @SubscribeEvent
    public static void onBrew(PlayerBrewedPotionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SkillData.addXp(p, "quimica", 6);
    }

    // ------------------------------------------------------------------ texto para la mesa y el diario

    /** Aviso para la mesa, o null si lo dominas. */
    public static String aviso(Player p, ItemStack st) {
        String tema = Temas.de(st);
        double f = falla(p, st);
        if (f <= 0) return null;
        String cat = Temas.categoria(st);
        Temas.Categoria c = cat.isEmpty() ? null : Temas.cat(cat);
        return (c != null ? c.nombre + " (" + nombre(tema) + ")" : nombre(tema)) + ": " + Math.round(f * 100) + " % de que salga mal ("
                + intentos(p, tema) + " intentos" + (teoria(p, tema) >= 3 ? ", con revista" : teoriaCat(p, cat) > 0 ? ", con librito" : "") + ").";
    }

    /** Líneas de avance por tema (para el comando y el diario). */
    public static List<String> resumen(Player p) {
        List<String> out = new ArrayList<>();
        for (var e : Temas.get().temas.entrySet()) {
            if (e.getValue().dificultad <= 0) continue;
            double f = falla(p, e.getKey());
            String s = e.getValue().nombre + ": " + (f <= 0 ? "lo dominas" : Math.round(f * 100) + " % de fallar, " + intentos(p, e.getKey())
                    + " intentos");
            String[] teo = {"", ", leíste algo", ", viste un video", ", leíste la revista"};
            if (f > 0) s += teo[Math.max(0, Math.min(3, teoria(p, e.getKey())))];
            out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ reporte de recetas

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        Temas.reload();
        reporte(event.getServer());
    }

    /** Escribe config/imcraftprof-recetas-temas.txt: cada receta con su tema, para revisarlo. */
    public static void reporte(MinecraftServer server) {
        Map<String, List<String>> por = new TreeMap<>();
        for (CraftingRecipe r : server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack res = r.getResultItem(server.registryAccess());
            if (res.isEmpty()) continue;
            var id = ForgeRegistries.ITEMS.getKey(res.getItem());
            por.computeIfAbsent(Temas.de(res), k -> new ArrayList<>()).add(id + "   (" + r.getId() + ")");
        }
        try (Writer w = Files.newBufferedWriter(FMLPaths.CONFIGDIR.get().resolve("imcraftprof-recetas-temas.txt"), StandardCharsets.UTF_8)) {
            w.write("Recetas por tema (se cambian en imcraftprof-temas.json y /profesion recargar)\n\n");
            for (var e : por.entrySet()) w.write(Temas.tema(e.getKey()).nombre + " [" + e.getKey() + "]: " + e.getValue().size() + "\n");
            for (var e : por.entrySet()) {
                w.write("\n== " + Temas.tema(e.getKey()).nombre + " [" + e.getKey() + "] ==\n");
                e.getValue().sort(String::compareTo);
                for (String s : e.getValue()) w.write(s + "\n");
            }
        } catch (Exception ex) {
            ImcraftProfesiones.LOGGER.warn("[ImCraft] No se pudo escribir el reporte de temas", ex);
        }
    }

    private Conocimiento() {}
}
