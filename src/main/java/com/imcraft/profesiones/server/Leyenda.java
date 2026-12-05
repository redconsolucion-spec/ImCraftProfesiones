package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Nivel secreto 11: Leyenda (4.22). Nadie lo ve hasta que lo alcanza, ni siquiera después de que muere una leyenda.
 *  - La experiencia por encima del nivel 10 se junta aparte (en este SavedData, no en el jugador) hasta "experiencia_leyenda".
 *  - Solo 1 leyenda viva por habilidad. Al nombrarse, el progreso hacia el 11 de todos en esa habilidad se borra y nadie
 *    avanza mientras ella viva. Al morir pierde el 11 y el título; el lugar queda libre (oculto) y todos arrancan de 0.
 *  - Título en el chat y en la lista de jugadores; anuncio a todo el servidor.
 *  - Sus obras: 2 encantamientos propios +1, nunca peor que «buena», «Obra de la leyenda <nombre>» (ver Rareza).
 * Las leyendas muertas quedan en "pasadas" (para el diario y el sucesor, 4.22.1).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Leyenda {

    /** NBT en el objeto: nombre de la leyenda que lo hizo. */
    public static final String OBRA = "imcraft_leyenda";

    // ------------------------------------------------------------------ registro del servidor

    public static final class Data extends SavedData {
        /** habilidad -> {uuid, nombre, desde} (solo leyendas vivas). */
        final Map<String, CompoundTag> vivas = new HashMap<>();
        /** habilidad -> jugador -> experiencia por encima del 10. */
        final Map<String, Map<UUID, Double>> progreso = new HashMap<>();
        /** Leyendas que ya murieron: {habilidad, uuid, nombre, desde, murio}. */
        final ListTag pasadas = new ListTag();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_leyendas");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag v = tag.getCompound("vivas");
            for (String k : v.getAllKeys()) d.vivas.put(k, v.getCompound(k));
            CompoundTag p = tag.getCompound("progreso");
            for (String k : p.getAllKeys()) {
                Map<UUID, Double> m = new HashMap<>();
                for (Tag x : p.getList(k, Tag.TAG_COMPOUND)) {
                    CompoundTag c = (CompoundTag) x;
                    if (c.hasUUID("u")) m.put(c.getUUID("u"), c.getDouble("xp"));
                }
                d.progreso.put(k, m);
            }
            d.pasadas.addAll(tag.getList("pasadas", Tag.TAG_COMPOUND));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag v = new CompoundTag();
            vivas.forEach(v::put);
            tag.put("vivas", v);
            CompoundTag p = new CompoundTag();
            progreso.forEach((k, m) -> {
                ListTag l = new ListTag();
                m.forEach((u, xp) -> {
                    CompoundTag c = new CompoundTag();
                    c.putUUID("u", u);
                    c.putDouble("xp", xp);
                    l.add(c);
                });
                p.put(k, l);
            });
            tag.put("progreso", p);
            tag.put("pasadas", pasadas.copy());
            return tag;
        }
    }

    private static Data data(ServerPlayer p) {
        return p.getServer() == null ? null : Data.get(p.getServer());
    }

    // ------------------------------------------------------------------ consultas

    /** ¿Es la leyenda viva de esa habilidad? */
    public static boolean es(ServerPlayer p, String habilidad) {
        Data d = data(p);
        if (d == null || habilidad == null) return false;
        CompoundTag c = d.vivas.get(habilidad);
        return c != null && c.hasUUID("uuid") && c.getUUID("uuid").equals(p.getUUID());
    }

    /** Habilidades de las que el jugador es leyenda (en el orden de Skills). */
    public static List<String> habilidadesDe(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        Data d = data(p);
        if (d == null) return out;
        for (Skills.Skill s : Skills.SKILLS) {
            CompoundTag c = d.vivas.get(s.id());
            if (c != null && c.hasUUID("uuid") && c.getUUID("uuid").equals(p.getUUID())) out.add(s.id());
        }
        return out;
    }

    /** «de la herrería», «del combate», «de los primeros auxilios». */
    public static String de(String habilidad) {
        return switch (habilidad) {
            case "combate" -> "del combate";
            case "atletismo" -> "del atletismo";
            case "primeros_auxilios" -> "de los primeros auxilios";
            default -> {
                Skills.Skill s = Skills.get(habilidad);
                yield "de la " + (s == null ? habilidad : s.name().toLowerCase(Locale.ROOT));
            }
        };
    }

    // ------------------------------------------------------------------ experiencia por encima del 10

    /** Lo llama SkillData.addXp cuando la habilidad ya está en 10 (cantidad ya multiplicada, sin libro). */
    public static void addXp(ServerPlayer p, String habilidad, double cantidad) {
        Data d = data(p);
        if (d == null || cantidad <= 0 || Skills.get(habilidad) == null) return;
        if (d.vivas.containsKey(habilidad)) return; // congelado mientras viva la leyenda (ella incluida)
        Map<UUID, Double> m = d.progreso.computeIfAbsent(habilidad, k -> new HashMap<>());
        double v = m.getOrDefault(p.getUUID(), 0.0) + cantidad;
        double meta = Math.max(1, KitConfig.settings().experiencia_leyenda);
        if (v >= meta) {
            ascender(p, d, habilidad);
        } else {
            m.put(p.getUUID(), v);
            d.setDirty();
        }
    }

    private static void ascender(ServerPlayer p, Data d, String habilidad) {
        CompoundTag c = new CompoundTag();
        c.putUUID("uuid", p.getUUID());
        c.putString("nombre", p.getGameProfile().getName());
        c.putLong("desde", System.currentTimeMillis());
        d.vivas.put(habilidad, c);
        d.progreso.remove(habilidad); // el progreso de todos se borra y se congela
        d.setDirty();

        String nombreHab = Skills.get(habilidad).name();
        MinecraftServer s = p.getServer();
        s.getPlayerList().broadcastSystemMessage(Component.literal("✦ " + p.getGameProfile().getName() + " es una leyenda "
                + de(habilidad) + " ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (ServerPlayer o : s.getPlayerList().getPlayers()) {
            o.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
        }
        p.sendSystemMessage(Component.literal(nombreHab + " sube a nivel 11: Leyenda. Mientras vivas, nadie más podrá alcanzarlo. "
                + "Tus obras llevarán tu nombre.").withStyle(ChatFormatting.GOLD));
        refrescarNombre(p);
        refrescarComandos(p);
        PlayerData.sync(p);
    }

    // ------------------------------------------------------------------ muerte

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMuerte(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) alMorir(p);
    }

    /** Pierde el nivel 11 y el título; el lugar queda libre (y oculto). */
    public static void alMorir(ServerPlayer p) {
        Data d = data(p);
        if (d == null) return;
        List<String> suyas = habilidadesDe(p);
        if (suyas.isEmpty()) return;
        for (String h : suyas) {
            CompoundTag c = d.vivas.remove(h);
            CompoundTag pas = c.copy();
            pas.putString("habilidad", h);
            pas.putLong("murio", System.currentTimeMillis());
            d.pasadas.add(pas);
            d.progreso.remove(h); // todos arrancan de 0
            p.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Ha muerto " + c.getString("nombre")
                    + ", la leyenda " + de(h) + ".").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        }
        d.setDirty();
        refrescarNombre(p);
        refrescarComandos(p);
    }

    // ------------------------------------------------------------------ títulos

    /** Título del jugador (null si no tiene): la leyenda manda; si no, sucesor o discípulo. */
    public static MutableComponent titulo(ServerPlayer p) {
        List<String> suyas = habilidadesDe(p);
        if (suyas.isEmpty()) {
            String m = PlayerData.root(p).getString(MAESTRO_DE);   // 5.19.3: Leyenda > Maestro > Sucesor > Discípulo
            if (!m.isEmpty()) return Component.literal("[Maestro " + de(m) + "]").withStyle(ChatFormatting.AQUA);
            String a = tituloAprendiz(p);
            return a == null ? null : Component.literal("[" + a + "]").withStyle(ChatFormatting.YELLOW);
        }
        StringBuilder sb = new StringBuilder("Leyenda ");
        for (int i = 0; i < suyas.size(); i++) {
            if (i > 0) sb.append(i == suyas.size() - 1 ? " y " : ", ");
            sb.append(de(suyas.get(i)));
        }
        return Component.literal("[" + sb + "]").withStyle(ChatFormatting.GOLD);
    }

    // ------------------------------------------------------------------ 5.19.3: Maestro de <oficio>

    /** Habilidad de la que el jugador es Maestro (la PRIMERA que llegó a 7; uno por personaje). */
    public static final String MAESTRO_DE = "maestro_de";
    public static final int NIVEL_MAESTRO = 7;

    /** SkillData.addXp: una habilidad acaba de llegar a 7. */
    public static void alSubir(ServerPlayer p, String habilidad, int antes, int ahora) {
        if (antes >= NIVEL_MAESTRO || ahora < NIVEL_MAESTRO) return;
        CompoundTag root = PlayerData.root(p);
        if (!root.getString(MAESTRO_DE).isEmpty()) return;
        root.putString(MAESTRO_DE, habilidad);
        PlayerData.saveRoot(p, root);
        refrescarNombre(p);
        if (!habilidadesDe(p).isEmpty()) return;   // ya es Leyenda: su título manda
        Component msg = Component.literal(p.getGameProfile().getName() + " ahora es «Maestro " + de(habilidad) + "».")
                .withStyle(ChatFormatting.AQUA);
        p.server.getPlayerList().broadcastSystemMessage(msg, false);
    }

    /** SkillData.setAll (profesión nueva, muerte, diario): el título sigue a los niveles. */
    public static void revisarMaestro(ServerPlayer p) {
        CompoundTag root = PlayerData.root(p);
        CompoundTag sk = root.getCompound("skills");
        String m = root.getString(MAESTRO_DE);
        String antes = m;
        if (!m.isEmpty() && Skills.level(sk.getDouble(m)) < NIVEL_MAESTRO) m = "";
        if (m.isEmpty()) {
            int mejor = NIVEL_MAESTRO - 1;
            for (String k : sk.getAllKeys()) {
                int n = Skills.level(sk.getDouble(k));
                if (n > mejor) {
                    mejor = n;
                    m = k;
                }
            }
        }
        if (m.equals(antes)) return;
        if (m.isEmpty()) root.remove(MAESTRO_DE);
        else root.putString(MAESTRO_DE, m);
        PlayerData.saveRoot(p, root);
        refrescarNombre(p);
    }

    public static void refrescarNombre(ServerPlayer p) {
        p.refreshDisplayName();
        p.refreshTabListName();
        FtbCompat.etiquetasTitulo(p); // 5.20.1: misiones secretas (imcraft_maestro, imcraft_leyenda)
    }

    @SubscribeEvent
    public static void onNombre(PlayerEvent.NameFormat e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MutableComponent t = titulo(p);
        if (t != null) e.setDisplayname(t.append(" ").append(e.getDisplayname()));
    }

    @SubscribeEvent
    public static void onNombreLista(PlayerEvent.TabListNameFormat e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MutableComponent t = titulo(p);
        if (t == null) return;
        Component base = e.getDisplayName() != null ? e.getDisplayName() : p.getName();
        e.setDisplayName(t.append(" ").append(base.copy()));
    }

    @SubscribeEvent
    public static void onEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) refrescarNombre(p);
    }

    @SubscribeEvent
    public static void onReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            refrescarNombre(p);
            refrescarComandos(p);
        }
    }

    // ------------------------------------------------------------------ diario de la leyenda (4.22.1)

    /** Al escribir: la leyenda deja en el diario de qué es leyenda (se suma; no se borra lo de reinados anteriores). */
    public static void anotarEnDiario(ServerPlayer p, CompoundTag diario) {
        Data d = data(p);
        if (d == null) return;
        ListTag l = diario.getList("Leyenda", Tag.TAG_COMPOUND);
        for (String h : habilidadesDe(p)) {
            long desde = d.vivas.get(h).getLong("desde");
            boolean ya = false;
            for (Tag x : l) {
                CompoundTag c = (CompoundTag) x;
                if (c.getString("habilidad").equals(h) && c.getLong("desde") == desde) ya = true;
            }
            if (ya) continue;
            CompoundTag c = new CompoundTag();
            c.putString("habilidad", h);
            c.putLong("desde", desde);
            l.add(c);
        }
        if (!l.isEmpty()) diario.put("Leyenda", l);
    }

    /** ¿Es el diario de una leyenda? (también lo usa el cliente para dejarlo leer). */
    public static boolean esDiarioDeLeyenda(CompoundTag diario) {
        return diario != null && !diario.getList("Leyenda", Tag.TAG_COMPOUND).isEmpty();
    }

    /** ¿Sigue viva la leyenda de ese reinado? */
    private static boolean vive(Data d, String habilidad, UUID dueno, long desde) {
        CompoundTag c = d.vivas.get(habilidad);
        return c != null && c.hasUUID("uuid") && c.getUUID("uuid").equals(dueno) && c.getLong("desde") == desde;
    }

    /**
     * Al leer el diario de una leyenda: no da su experiencia; da el título. El dueño, ya en otra vida (la leyenda murió),
     * es su descendiente: «Sucesor». Cualquier otro: «Discípulo» (viva o muerta). Una vez por diario por jugador.
     * Devuelve true si el lector no es el dueño (entonces no se recupera nada más).
     */
    public static boolean leerDiario(ServerPlayer lector, CompoundTag diario) {
        Data d = data(lector);
        if (d == null || !esDiarioDeLeyenda(diario) || !diario.hasUUID("Owner")) return false;
        UUID dueno = diario.getUUID("Owner");
        String nombre = diario.getString("OwnerName");
        boolean esDueno = dueno.equals(lector.getUUID());
        ListTag lectores = diario.getList("Lectores", Tag.TAG_STRING);
        net.minecraft.nbt.StringTag yo = net.minecraft.nbt.StringTag.valueOf(lector.getUUID().toString());
        if (lectores.contains(yo)) {
            if (!esDueno) lector.displayClientMessage(Component.literal("Ya leíste el diario de " + nombre
                    + ". Lo que había que aprender ya lo aprendiste.").withStyle(ChatFormatting.GRAY), true);
            return !esDueno;
        }
        List<String> sucesor = new ArrayList<>(), discipulo = new ArrayList<>();
        for (Tag x : diario.getList("Leyenda", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            String h = c.getString("habilidad");
            if (Skills.get(h) == null) continue;
            boolean vive = vive(d, h, dueno, c.getLong("desde"));
            if (esDueno) {
                if (!vive && !sucesor.contains(h)) sucesor.add(h);
            } else if (!discipulo.contains(h)) {
                discipulo.add(h);
            }
        }
        if (sucesor.isEmpty() && discipulo.isEmpty()) return !esDueno; // el dueño, aún leyenda: solo lo de siempre
        lectores.add(yo);
        diario.put("Lectores", lectores);
        for (String h : sucesor) darTitulo(lector, "sucesor", h, nombre);
        for (String h : discipulo) darTitulo(lector, "discipulo", h, nombre);
        lector.level().playSound(null, lector.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.2F);
        refrescarNombre(lector);
        return !esDueno;
    }

    private static void darTitulo(ServerPlayer p, String tipo, String habilidad, String leyenda) {
        CompoundTag root = PlayerData.root(p);
        ListTag l = root.getList("titulos", Tag.TAG_COMPOUND);
        for (Tag x : l) {
            CompoundTag c = (CompoundTag) x;
            if (c.getString("tipo").equals(tipo) && c.getString("habilidad").equals(habilidad) && c.getString("leyenda").equals(leyenda)) return;
        }
        CompoundTag c = new CompoundTag();
        c.putString("tipo", tipo);
        c.putString("habilidad", habilidad);
        c.putString("leyenda", leyenda);
        l.add(c);
        root.put("titulos", l);
        PlayerData.saveRoot(p, root);
        boolean suc = tipo.equals("sucesor");
        String hab = Skills.get(habilidad).name();
        p.sendSystemMessage(Component.literal(suc
                ? "Reconoces tu propia letra de otra vida. Ahora eres «Sucesor de " + leyenda + "»: +20 % de experiencia en " + hab + "."
                : "Las páginas de " + leyenda + " te enseñan a mirar el oficio de otra forma. Ahora eres «Discípulo de " + leyenda
                        + "»: +10 % de experiencia en " + hab + ".").withStyle(ChatFormatting.GOLD));
    }

    /** Multiplicador de experiencia por los títulos (el mejor de la habilidad: discípulo ×1.1, sucesor ×1.2). */
    public static double bono(ServerPlayer p, String habilidad) {
        double b = 1;
        for (Tag x : PlayerData.root(p).getList("titulos", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            if (!c.getString("habilidad").equals(habilidad)) continue;
            b = Math.max(b, c.getString("tipo").equals("sucesor") ? 1.2 : 1.1);
        }
        return b;
    }

    /** Título de discípulo o sucesor para el nombre (el sucesor manda; el más reciente). */
    private static String tituloAprendiz(ServerPlayer p) {
        String suc = null, dis = null;
        for (Tag x : PlayerData.root(p).getList("titulos", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            if (c.getString("tipo").equals("sucesor")) suc = "Sucesor de " + c.getString("leyenda");
            else dis = "Discípulo de " + c.getString("leyenda");
        }
        return suc != null ? suc : dis;
    }

    // ------------------------------------------------------------------ bautizar obras (4.22.2)

    /** NBT en el objeto: ya lo bautizó su leyenda (una vez por objeto). */
    public static final String BAUTIZO = "imcraft_bautizo";

    /** Solo la ven las leyendas vivas (el comando no aparece para nadie más: el 11 sigue oculto). */
    @SubscribeEvent
    public static void onComandos(net.minecraftforge.event.RegisterCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("bautizar")
                .requires(src -> src.getEntity() instanceof ServerPlayer sp && !habilidadesDe(sp).isEmpty())
                .then(net.minecraft.commands.Commands.argument("nombre", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            bautizar(sp, com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "nombre"));
                            return 1;
                        })));
    }

    /** Vuelve a mandar los comandos (para que aparezca o desaparezca /bautizar). */
    private static void refrescarComandos(ServerPlayer p) {
        if (p.getServer() != null) p.getServer().getCommands().sendCommands(p);
    }

    /**
     * La leyenda bautiza una obra suya (en la mano): nombre propio dorado «<nombre> — obra de <leyenda>», legendaria
     * (3 propiedades mayores, Rareza.hacerLegendaria) y 1 rasgo único (los de Temperamentos.RASGOS). Una vez por objeto;
     * "leyenda_bautizos" por reinado. No con objetos que tengan temperamento.
     */
    public static void bautizar(ServerPlayer p, String nombre) {
        bautizar(p, p.getMainHandItem(), nombre);
    }

    /**
     * 5.2: bautizar también en el yunque: si una leyenda le cambia el nombre a una obra suya de su oficio (sin bautizar y sin
     * temperamento), ese nombre la bautiza. Si no se puede, el yunque solo le cambia el nombre, como siempre.
     */
    @SubscribeEvent
    public static void onYunque(net.minecraftforge.event.entity.player.AnvilRepairEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ItemStack out = e.getOutput();
        CompoundTag tag = out.getTag();
        if (out.isEmpty() || tag == null || !tag.contains(OBRA) || tag.getBoolean(BAUTIZO) || Temperamentos.temple(out) != null) return;
        String antes = e.getLeft().getHoverName().getString(), ahora = out.getHoverName().getString();
        if (!out.hasCustomHoverName() || antes.equals(ahora)) return;
        CompoundTag cr = tag.getCompound(Rareza.CREADOR);
        if (!cr.hasUUID("uuid") || !cr.getUUID("uuid").equals(p.getUUID())) return;
        if (!es(p, com.imcraft.profesiones.data.Temas.tema(com.imcraft.profesiones.data.Temas.de(out)).habilidad)) return;
        bautizar(p, out, ahora);
    }

    public static void bautizar(ServerPlayer p, ItemStack st, String nombre) {
        CompoundTag tag = st.getTag();
        String n = nombre == null ? "" : nombre.replace("§", "").trim();
        if (st.isEmpty() || tag == null || !tag.contains(OBRA)) {
            aviso(p, "Toma en la mano una obra tuya para bautizarla.");
            return;
        }
        CompoundTag cr = tag.getCompound(Rareza.CREADOR);
        if (!cr.hasUUID("uuid") || !cr.getUUID("uuid").equals(p.getUUID())) {
            aviso(p, "Solo puedes bautizar tus propias obras.");
            return;
        }
        String hab = com.imcraft.profesiones.data.Temas.tema(com.imcraft.profesiones.data.Temas.de(st)).habilidad;
        if (!es(p, hab)) {
            aviso(p, "Esta obra es de un oficio del que no eres leyenda.");
            return;
        }
        if (tag.getBoolean(BAUTIZO)) {
            aviso(p, "Esta obra ya tiene nombre.");
            return;
        }
        if (Temperamentos.temple(st) != null) {
            aviso(p, "Esta obra no se deja bautizar.");
            return;
        }
        if (n.isEmpty() || n.length() > 32) {
            aviso(p, "El nombre debe tener de 1 a 32 letras.");
            return;
        }
        Data d = data(p);
        CompoundTag reino = d.vivas.get(hab);
        int max = Math.max(0, KitConfig.settings().leyenda_bautizos);
        if (reino.getInt("bautizos") >= max) {
            aviso(p, "Ya bautizaste las " + max + " obras que te tocan como leyenda " + de(hab) + ".");
            return;
        }
        reino.putInt("bautizos", reino.getInt("bautizos") + 1);
        d.setDirty();

        net.minecraft.util.RandomSource r = p.getRandom();
        Rareza.hacerLegendaria(st, r);
        CompoundTag tg = st.getOrCreateTagElement(Temperamentos.TAG);
        tg.putString("t", "leyenda"); // sin temperamento: solo lleva el rasgo (despierto = activo)
        tg.putUUID("id", UUID.randomUUID());
        tg.putBoolean("despierto", true);
        // 5.2: «ligada al alma» también puede ser el rasgo del legendario
        int k = r.nextInt(Temperamentos.RASGOS.size() + 1);
        String rasgo = k == Temperamentos.RASGOS.size() ? "alma" : Temperamentos.RASGOS.get(k);
        tg.putString("rasgo", rasgo);
        if (rasgo.equals("alma")) Alma.ligarSeria(st, p);
        tg.putString("nombre", n);
        tag.putBoolean(BAUTIZO, true);
        String completo = n + " — obra de " + p.getGameProfile().getName();
        Rareza.ponerNombreFijo(st, completo, ChatFormatting.GOLD);

        MinecraftServer s = p.getServer();
        s.getPlayerList().broadcastSystemMessage(Component.literal("✦ " + p.getGameProfile().getName()
                + " bautizó su obra: «" + n + "» ✦").withStyle(ChatFormatting.GOLD), false);
        for (ServerPlayer o : s.getPlayerList().getPlayers())
            o.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.2F);
        int quedan = max - reino.getInt("bautizos");
        p.sendSystemMessage(Component.literal("«" + n + "» despierta legendaria. "
                + (quedan > 0 ? "Te quedan " + quedan + " bautizos." : "Ya no te quedan bautizos.")).withStyle(ChatFormatting.YELLOW));
    }

    private static void aviso(ServerPlayer p, String m) {
        p.sendSystemMessage(Component.literal(m).withStyle(ChatFormatting.YELLOW));
    }

    /** Rasgo del legendario para la descripción de las obras bautizadas (en los temperamentos sigue oculto). Sirve en el cliente. */
    public static String textoRasgo(String rasgo) {
        return switch (rasgo) {
            case "renacer" -> "Renacer — se repara sola, muy despacio";
            case "brasa" -> "Brasa — prende fuego a los no muertos";
            case "sangre_viva" -> "Sangre viva — te cura al matar";
            case "inquebrantable" -> "Inquebrantable — nunca se parte ni se zafa";
            case "ojos_buho" -> "Ojos de búho — visión nocturna al usarla";
            case "alma" -> "Ligada al alma — vuelve a ti si la pierdes o mueres";
            default -> "";
        };
    }

    /** Para la pantalla «Mi personaje»: claves «leyenda:<habilidad>» que se mandan solo a la leyenda. */
    public static void agregarAlSync(ServerPlayer p, Map<String, Double> xp) {
        for (String h : habilidadesDe(p)) xp.put("leyenda:" + h, 1.0);
    }

    private Leyenda() {}
}
