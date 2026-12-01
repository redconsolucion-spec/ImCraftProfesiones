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

    private static double falla(Player p, String tema, int teoriaUsada) {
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
        String tema = Temas.de(hecho);
        Temas.Tema t = Temas.tema(tema);
        double f = falla(p, hecho);
        // XP a la habilidad del tema (y a la segunda)
        if (!t.habilidad.isEmpty()) SkillData.addXp(p, t.habilidad, 3 + 2 * t.dificultad);
        if (!t.habilidad2.isEmpty()) SkillData.addXp(p, t.habilidad2, 2 + t.dificultad);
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
            hecho.setDamageValue(Math.min(hecho.getMaxDamage() - 1, dano));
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
            hecho.setCount(0);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
            p.displayClientMessage(Component.literal("Te salió mal: no sabes bien cómo (" + nombre(tema) + ")."
                    + (devueltos > 0 ? " Algo se salvó." : " Se perdió todo.")).withStyle(ChatFormatting.RED), true);
        }
        accidente(p, tema, t);
    }

    private static void accidente(ServerPlayer p, String tema, Temas.Tema t) {
        if (t.riesgo.isEmpty()) return;
        Riesgos.tirar(p, t.riesgo, t.riesgo_prob, 1, t.proteccion, "aprender " + nombre(tema).toLowerCase());
        if (tema.equals("explosivos") && p.getRandom().nextFloat() < 0.3F) {
            p.level().explode(null, p.getX(), p.getY() + 0.5, p.getZ(), 1.2F, false, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
            Sintomas.atraer(p, 32);
        }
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
