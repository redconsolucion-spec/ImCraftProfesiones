package com.imcraft.profesiones.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.RestosItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.*;

/**
 * Temperamentos de las épicas (4.21.5). El 30 % de las épicas nace con un temperamento; solo puede existir 1 objeto de cada
 * temperamento en el servidor (registro en SavedData). El lugar se libera si el objeto se rompe o se destruye; si despierta
 * (legendario) queda ocupado para siempre. Todo es oculto: nada sale en la descripción.
 * Tiempo de juego = tiempo conectado (se cuenta revisando cada 5 s a los jugadores conectados).
 *
 * Promesa: +5 daño (armadura: −15 % del daño recibido). Nace con 5 usos; su vida máxima = durabilidad ÷ desgaste ×
 * (Irrompibilidad + 1). Gana 0.5 % de su máximo cada 10 min encima. No se repara con nada. Llena = despierta legendaria.
 * Rota = «Restos de <nombre>». Tristeza: 10 min fuera del inventario de su portador (conectado) → sollozos, sin poder ni
 * crecimiento. Consuelo: 3 h seguidas encima.
 *
 * Codicia (4.21.6): +4 daño oculto y 10 000 de vida oculta; no se repara. Habilidad (R) «Generosidad»: cura 3 corazones y
 * 3 de comida (con saturación) por 40 de su vida, sin espera. Codicia oculta: +1 por uso (+3 si ya tenías >80 % de vida o la
 * comida llena), −1 cada 2 min. A 100 se revela («<Nombre>, Hambre de Oro», rojo oscuro), se liga al alma (reglas de burla) y
 * cada 30 s encima te quita 1 corazón y 1 de comida (nunca de medio corazón para abajo) y lo suma a su vida; la tecla ya no hace
 * nada. Redención: 20 h encima sin golpear con ella → despierta legendaria («<Nombre>, Corazón Redimido»; ligada buena).
 *
 * 4.21.7 (solo objetos de mano, no armaduras):
 *  - Celos: traicionarla = usar otra herramienta o arma teniéndola encima. Fiel: +0.5 daño por hora seguida encima (máx. +4);
 *    muy engañada (10+) la otra se gasta al doble. 20 h encima sin traicionarla → despierta («<Nombre>, Lazo Eterno»).
 *  - Cobardía: de noche, en cuevas hondas o con poca vida tiembla (−25 % velocidad de ataque, 4 % de resbalarse al pegar).
 *    25 jefes o mobs grandes con ella → Valiente (ya no tiembla, +30 % contra ellos). Ya Valiente, matar al Wither o al Dragón
 *    → despierta («<Nombre>, Corazón de León»).
 *  - Rencor: recuerda qué te mató (traiéndola encima); +50 % contra ese tipo. 2 h encima sin vengarte → se amarga (−30 % contra
 *    lo demás) hasta vengarte. 25 venganzas → despierta («<Nombre>, Juicio Final»).
 *  - Vanidad: impecable (>80 % de durabilidad) y con jugadores a 16 bloques: +20 % velocidad de ataque y de minado. Gastada
 *    (<50 %): no pica tierra, grava, lodo ni barro, y pega −25 %. No despierta.
 * 4.21.8:
 *  - Sed de sangre: +0.05 daño por muerte (máx. +4). Un día de juego (20 min encima) sin matar → susurra «Tengo sed…»; dos →
 *    muerde al sacarla (1 corazón). 20+ muertes recientes (−1 cada 2 min) → a veces golpea sola a un animal cercano. No despierta.
 *  - Pereza: cuando trabaja, pica al triple y pega +50 %; a veces se toma 5 s de descanso (no pica, pega al 25 %), más seguido
 *    si la usas sin parar. No despierta.
 *  - Nostalgia: recuerda el bioma donde nació. Ahí rinde +20 % (daño y minado); lejos −15 % y suspira; de vuelta tras 10 min
 *    fuera se pone feliz 10 min (+35 %). Armadura: −10 % / +10 % / −20 % de daño recibido. No despierta.
 *  - Lealtad: con otro jugador a 16 bloques, +20 % de daño (armadura: −15 % recibido) y 30 % de no gastarse. Si un jugador
 *    muere cerca de quien la trae, +25 % permanente contra lo que lo mató. 300 muertes con alguien cerca → despierta
 *    («<Nombre>, Alma Compañera»).
 *
 * NBT del objeto "imcraft_temple" {t, id, nombre, desc, vida, max, rasgo, despierto, revelada, ren, bioma, feliz, descanso, cansa}.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Temperamentos {

    public static final String TAG = "imcraft_temple";
    /** Todos los temperamentos del diseño (§8b). */
    public static final List<String> TODOS = List.of("promesa", "codicia", "celos", "cobardia", "rencor", "vanidad",
            "sed_sangre", "pereza", "nostalgia", "lealtad");
    /** Los que ya están hechos (los demás llegan en 4.21.6-4.21.8). */
    public static final Set<String> HECHOS = Set.copyOf(TODOS);
    /** Los que solo nacen en objetos de mano (no en armaduras). */
    public static final Set<String> SOLO_MANO = Set.of("celos", "cobardia", "rencor", "vanidad", "sed_sangre", "pereza");
    public static final List<String> RASGOS = List.of("renacer", "brasa", "sangre_viva", "inquebrantable", "ojos_buho");

    private static final double PROB = 0.30;
    private static final int REVISAR = 100;            // cada 5 s
    private static final int DIEZ_MIN = 12000;
    private static final int TRES_HORAS = 216000;
    private static final double CRECE = 0.005;          // 0.5 % del máximo cada 10 min
    private static final int USOS_INICIALES = 5;
    private static final int RENACER = 600;             // 1 punto cada 30 s
    private static final int CODICIA_VIDA = 10000, CODICIA_COSTO = 40, CODICIA_REVELA = 100;
    private static final int DOS_MIN = 2400, MEDIO_MIN = 600, VEINTE_HORAS = 1440000;
    private static final int UNA_HORA = 72000, MEDIA_HORA = 36000;
    private static final int CELOS_ENGANO = 10, COBARDIA_VALIENTE = 25, RENCOR_DESPIERTA = 25, RENCOR_AMARGA = 2 * UNA_HORA;
    private static final int LEALTAD_DESPIERTA = 300;
    private static final UUID VELOCIDAD = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e61");

    // ------------------------------------------------------------------ datos del objeto

    public static CompoundTag temple(ItemStack st) {
        return st.isEmpty() ? null : st.getTagElement(TAG);
    }

    public static String tipo(ItemStack st) {
        CompoundTag t = temple(st);
        return t == null ? "" : t.getString("t");
    }

    public static boolean despierto(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.getBoolean("despierto");
    }

    /** Promesa que todavía no despierta (la que lleva la vida oculta). */
    public static boolean promesaViva(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && "promesa".equals(t.getString("t")) && !t.getBoolean("despierto");
    }

    /** Codicia que todavía no despierta. */
    public static boolean codiciaViva(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && "codicia".equals(t.getString("t")) && !t.getBoolean("despierto");
    }

    /** Lleva la vida oculta (Promesa o Codicia sin despertar): no se repara con nada. */
    public static boolean vidaOculta(ItemStack st) {
        return promesaViva(st) || codiciaViva(st);
    }

    private static UUID id(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.hasUUID("id") ? t.getUUID("id") : null;
    }

    /** Rasgo único, solo si ya despertó. */
    public static String rasgo(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.getBoolean("despierto") ? t.getString("rasgo") : "";
    }

    /** Nunca se parte ni se zafa (rasgo Inquebrantable). */
    public static boolean inquebrantable(ItemStack st) {
        return "inquebrantable".equals(rasgo(st));
    }

    // ------------------------------------------------------------------ registro del servidor

    public static final class Data extends SavedData {
        /** temperamento -> {estado: vivo|despierto, id, portador, fuera, triste, consuelo, crece} */
        final Map<String, CompoundTag> lugares = new HashMap<>();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_temperamentos");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag l = tag.getCompound("l");
            for (String k : l.getAllKeys()) d.lugares.put(k, l.getCompound(k));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag l = new CompoundTag();
            lugares.forEach(l::put);
            tag.put("l", l);
            return tag;
        }

        CompoundTag de(UUID id) {
            if (id == null) return null;
            for (CompoundTag c : lugares.values()) if (c.hasUUID("id") && c.getUUID("id").equals(id)) return c;
            return null;
        }

        /** Libera el lugar del objeto (solo si sigue vivo; el de uno despierto queda ocupado para siempre). */
        void liberar(UUID id) {
            if (id == null) return;
            if (lugares.entrySet().removeIf(e -> e.getValue().hasUUID("id") && e.getValue().getUUID("id").equals(id)
                    && "vivo".equals(e.getValue().getString("estado")))) setDirty();
        }
    }

    private static boolean triste(MinecraftServer s, ItemStack st) {
        if (s == null) return false;
        CompoundTag l = Data.get(s).de(id(st));
        return l != null && l.getBoolean("triste");
    }

    // ------------------------------------------------------------------ nacer

    /** Lo llama Rareza al salir una épica (antes de avisar, para que el aviso ya lleve el nombre). */
    static void alNacer(ItemStack st, ServerPlayer p) {
        if (p.getServer() == null || temple(st) != null || Alma.burla(st)) return;
        RandomSource r = p.getRandom();
        if (r.nextDouble() >= PROB) return;
        Data d = Data.get(p.getServer());
        List<String> libres = new ArrayList<>();
        boolean armadura = st.getItem() instanceof ArmorItem;
        for (String t : TODOS)
            if (HECHOS.contains(t) && !d.lugares.containsKey(t) && !(armadura && SOLO_MANO.contains(t))) libres.add(t);
        if (libres.isEmpty()) return;
        String t = libres.get(r.nextInt(libres.size()));

        CompoundTag tg = st.getOrCreateTagElement(TAG);
        UUID id = UUID.randomUUID();
        tg.putString("t", t);
        tg.putUUID("id", id);
        tg.putString("rasgo", RASGOS.get(r.nextInt(RASGOS.size())));
        String[] nom = elegirNombre(t, r);
        tg.putString("nombre", nom[0]);
        tg.putString("desc", nom[1]);
        if (t.equals("promesa")) {
            tg.putInt("max", vidaMaxima(st));
            tg.putInt("vida", USOS_INICIALES);
            barra(st);
        } else if (t.equals("nostalgia")) {
            tg.putString("bioma", bioma(p));
        } else if (t.equals("codicia")) {
            tg.putInt("max", CODICIA_VIDA);
            tg.putInt("vida", CODICIA_VIDA);
            barra(st);
        }
        Rareza.ponerNombreFijo(st, nom[1].isEmpty() ? nom[0] : nom[0] + ", " + nom[1]);

        CompoundTag l = new CompoundTag();
        l.putString("estado", "vivo");
        l.putUUID("id", id);
        l.putUUID("portador", p.getUUID());
        d.lugares.put(t, l);
        d.setDirty();
    }

    /** Durabilidad del metal ÷ desgaste total (componentes × rareza) × (Irrompibilidad + 1). */
    private static int vidaMaxima(ItemStack st) {
        CompoundTag c = st.getTagElement(Componentes.TAG);
        double desg = (c == null ? 1.0 : Componentes.desgaste(c)) * Rareza.desgaste(st);
        int irr = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, st);
        return Math.max(USOS_INICIALES * 2, (int) Math.round(st.getMaxDamage() / Math.max(0.05, desg) * (irr + 1)));
    }

    // ------------------------------------------------------------------ nombres (nombres_rareza.json → "temperamentos")

    private static JsonObject sec(String t) {
        JsonObject o = Rareza.nombresJson();
        if (!o.has("temperamentos")) return null;
        JsonObject ts = o.getAsJsonObject("temperamentos");
        return ts.has(t) ? ts.getAsJsonObject(t) : null;
    }

    private static String[] elegirNombre(String t, RandomSource r) {
        JsonObject s = sec(t);
        if (s != null && s.has("nombres")) {
            JsonArray a = s.getAsJsonArray("nombres");
            if (!a.isEmpty()) {
                JsonArray par = a.get(r.nextInt(a.size())).getAsJsonArray();
                return new String[]{par.get(0).getAsString(), par.size() > 1 ? par.get(1).getAsString() : ""};
            }
        }
        return new String[]{"Vael'thira", "Eco del Alba"};
    }

    private static String texto(String t, String clave, String porDefecto) {
        JsonObject s = sec(t);
        return s != null && s.has(clave) ? s.get(clave).getAsString() : porDefecto;
    }

    public static String nombreRasgo(String rasgo) {
        JsonObject o = Rareza.nombresJson();
        if (o.has("rasgos") && o.getAsJsonObject("rasgos").has(rasgo)) return o.getAsJsonObject("rasgos").get(rasgo).getAsString();
        return rasgo;
    }

    private static String sollozo(RandomSource r) {
        JsonElement el = Rareza.nombresJson().get("sollozos");
        if (el != null && el.isJsonArray() && !el.getAsJsonArray().isEmpty()) {
            JsonArray a = el.getAsJsonArray();
            return a.get(r.nextInt(a.size())).getAsString();
        }
        return "Escuchaste un sollozo a lo lejos…";
    }

    // ------------------------------------------------------------------ vida de la Promesa

    /** La barra de durabilidad muestra vida / máximo (la única pista). */
    private static void barra(ItemStack st) {
        CompoundTag t = temple(st);
        int m = st.getMaxDamage();
        if (t == null || m <= 0) return;
        double f = t.getInt("vida") / (double) Math.max(1, t.getInt("max"));
        st.setDamageValue(Math.max(0, Math.min(m - 1, (int) Math.round(m * (1 - f)))));
    }

    /**
     * Lo llama el mixin de ItemStack.hurt. Para una Promesa viva: gasta 1 uso por golpe (la Irrompibilidad y el desgaste ya
     * van en su máximo) y devuelve si se rompe. null = no es Promesa (sigue lo normal).
     */
    public static Boolean alGastar(ItemStack st, int cantidad, ServerPlayer p) {
        if ("lealtad".equals(tipo(st)) && cantidad > 0 && p != null && amigos(p)
                && p.getRandom().nextFloat() < 0.3f) return false; // con amigos cerca se gasta menos
        if (!vidaOculta(st)) return null;
        if (cantidad <= 0) return false;
        CompoundTag t = temple(st);
        int vida = t.getInt("vida") - 1;
        t.putInt("vida", Math.max(0, vida));
        if (vida > 0) {
            barra(st);
            return false;
        }
        romper(st, p);
        st.setDamageValue(st.getMaxDamage());
        return true;
    }

    /** Se partió (hoja frágil) o se rompió: quedan los restos y se libera su lugar. */
    public static void romper(ItemStack st, ServerPlayer p) {
        CompoundTag t = temple(st);
        if (t == null || t.getBoolean("despierto")) return;
        if (p != null && p.getServer() != null) Data.get(p.getServer()).liberar(id(st));
        if (p != null && "codicia".equals(t.getString("t")))
            p.displayClientMessage(Component.literal("«" + t.getString("nombre") + "» se consumió hasta no dejar nada.")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), false);
        if (!"promesa".equals(t.getString("t")) || p == null) return;
        ItemStack restos = restos(st);
        ItemHandlerHelper.giveItemToPlayer(p, restos);
        p.displayClientMessage(Component.literal("«" + t.getString("nombre") + "» se hizo pedazos.")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), false);
        t.putBoolean("roto", true);
    }

    private static ItemStack restos(ItemStack st) {
        CompoundTag t = temple(st);
        String clave = Rareza.tipoClave(st);
        if (clave.isEmpty()) clave = st.getItem() instanceof ArmorItem a ? switch (a.getEquipmentSlot()) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            default -> "boots";
        } : "sword";
        Item it = ModItems.RESTOS.containsKey(clave) ? ModItems.RESTOS.get(clave).get() : ModItems.RESTOS.get("sword").get();
        ItemStack out = new ItemStack(it);
        CompoundTag r = out.getOrCreateTagElement(RestosItem.TAG);
        r.putString("nombre", t.getString("nombre"));
        String[] tg = Rareza.tipoGeneroPublico(st);
        r.putString("tipo", tg[0].toLowerCase(Locale.ROOT));
        r.putString("genero", tg[1]);
        r.putInt("usos", t.getInt("max"));
        r.putString("rasgo", nombreRasgo(t.getString("rasgo")));
        if (st.getItem() instanceof ArmorItem a) {
            r.putDouble("armadura", sumar(st, a.getEquipmentSlot(), true));
        } else {
            r.putDouble("dano", 1 + sumar(st, EquipmentSlot.MAINHAND, false) + 5);
        }
        out.setHoverName(Component.literal("Restos de " + t.getString("nombre"))
                .withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false)));
        return out;
    }

    private static double sumar(ItemStack st, EquipmentSlot slot, boolean armadura) {
        double v = 0;
        for (AttributeModifier m : st.getAttributeModifiers(slot).get(armadura ? Attributes.ARMOR : Attributes.ATTACK_DAMAGE))
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) v += m.getAmount();
        return v;
    }

    // ------------------------------------------------------------------ despertar

    private static void despertar(MinecraftServer s, ServerPlayer p, ItemStack st, Data d) {
        CompoundTag t = temple(st);
        String tp = t.getString("t");
        t.putBoolean("despierto", true);
        CompoundTag l = d.lugares.get(tp);
        if (l != null) {
            l.putString("estado", "despierto");
            l.putBoolean("triste", false);
        }
        d.setDirty();
        Rareza.hacerLegendaria(st, p.getRandom());
        if (tp.equals("codicia")) {
            t.remove("revelada");
            Alma.redimir(st);
        }
        String nombre = t.getString("nombre") + ", " + texto(tp, "despierta", "Despierta");
        Rareza.ponerNombreFijo(st, nombre);
        st.setDamageValue(0);
        p.sendSystemMessage(Component.literal(texto(tp, "mensaje", "…")).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        String anuncio = texto(tp, "anuncio", "{jugador}: «{nombre}» despertó legendaria.")
                .replace("{jugador}", p.getGameProfile().getName()).replace("{nombre}", nombre);
        s.getPlayerList().broadcastSystemMessage(Component.literal(anuncio).withStyle(ChatFormatting.GOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
    }

    // ------------------------------------------------------------------ cada 5 s

    private record Hallado(ServerPlayer p, ItemStack st, boolean puesto) {}

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        if (s.overworld().getGameTime() % REVISAR != 0) return;
        Data d = Data.get(s);

        Map<UUID, Hallado> hallados = new HashMap<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Inventory inv = p.getInventory();
            for (List<ItemStack> lista : List.of(inv.items, inv.armor, inv.offhand)) {
                for (int i = 0; i < lista.size(); i++) {
                    ItemStack st = lista.get(i);
                    UUID id = id(st);
                    if (id == null) continue;
                    boolean puesto = lista == inv.armor || lista == inv.offhand || (lista == inv.items && i == inv.selected);
                    hallados.putIfAbsent(id, new Hallado(p, st, puesto));
                    if (despierto(st)) rasgosEnInventario(p, st, puesto);
                    CompoundTag tt = temple(st);
                    if ("pereza".equals(tt.getString("t")) && tt.getInt("cansa") > 0) tt.putInt("cansa", Math.max(0, tt.getInt("cansa") - 3));
                }
            }
            velocidad(p);
        }

        for (Map.Entry<String, CompoundTag> en : d.lugares.entrySet()) {
            CompoundTag l = en.getValue();
            if (!"vivo".equals(l.getString("estado"))) continue;
            Hallado h = hallados.get(l.getUUID("id"));
            switch (en.getKey()) {
                case "promesa" -> {
                    if (h != null) promesaEncima(s, d, l, h);
                    else promesaFuera(s, d, l);
                }
                case "codicia" -> codicia(s, d, l, h);
                case "celos" -> celos(s, d, l, h);
                case "rencor" -> rencor(d, l, h);
                case "sed_sangre" -> sed(d, l, h);
                case "nostalgia" -> nostalgia(d, l, h);
                default -> {}
            }
        }
    }

    private static void promesaEncima(MinecraftServer s, Data d, CompoundTag l, Hallado h) {
        ItemStack st = h.st();
        l.putUUID("portador", h.p().getUUID());
        l.putInt("fuera", 0);
        if (l.getBoolean("triste")) {
            int c = l.getInt("consuelo") + REVISAR;
            if (c >= TRES_HORAS) {
                l.putBoolean("triste", false);
                c = 0;
                h.p().displayClientMessage(Component.literal("Sientes un calorcito en el pecho.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
            l.putInt("consuelo", c);
        } else {
            int cr = l.getInt("crece") + REVISAR;
            if (cr >= DIEZ_MIN) {
                cr -= DIEZ_MIN;
                CompoundTag t = temple(st);
                int max = Math.max(1, t.getInt("max"));
                int vida = Math.min(max, t.getInt("vida") + Math.max(1, (int) Math.round(max * CRECE)));
                t.putInt("vida", vida);
                if (vida >= max) {
                    l.putInt("crece", 0);
                    despertar(s, h.p(), st, d);
                    return;
                }
            }
            l.putInt("crece", cr);
        }
        barra(st); // por si algo le tocó la durabilidad (no se repara con nada)
        d.setDirty();
    }

    private static void promesaFuera(MinecraftServer s, Data d, CompoundTag l) {
        ServerPlayer port = l.hasUUID("portador") ? s.getPlayerList().getPlayer(l.getUUID("portador")) : null;
        if (port == null) return; // solo cuenta el tiempo conectado del portador
        l.putInt("consuelo", 0);
        int f = l.getInt("fuera") + REVISAR;
        l.putInt("fuera", f);
        if (f >= DIEZ_MIN && !l.getBoolean("triste")) l.putBoolean("triste", true);
        if (l.getBoolean("triste") && port.getRandom().nextInt(96) == 0) // ~1 cada 8 min
            port.displayClientMessage(Component.literal(sollozo(port.getRandom())).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        d.setDirty();
    }

    // ------------------------------------------------------------------ Codicia

    private static void codicia(MinecraftServer s, Data d, CompoundTag l, Hallado h) {
        // la codicia baja 1 cada 2 min (siempre)
        int baja = l.getInt("baja") + REVISAR;
        if (baja >= DOS_MIN) {
            baja -= DOS_MIN;
            if (l.getInt("codicia") > 0 && !l.getBoolean("revelada")) l.putInt("codicia", l.getInt("codicia") - 1);
        }
        l.putInt("baja", baja);
        d.setDirty();
        if (h == null) return;
        ItemStack st = h.st();
        ServerPlayer p = h.p();
        l.putUUID("portador", p.getUUID());
        CompoundTag t = temple(st);
        if (!t.getBoolean("revelada")) {
            barra(st);
            return;
        }
        // revelada: reclama lo suyo cada 30 s
        int dr = l.getInt("drena") + REVISAR;
        if (dr >= MEDIO_MIN) {
            dr -= MEDIO_MIN;
            boolean tomo = false;
            if (p.getHealth() > 1f) {
                p.setHealth(Math.max(1f, p.getHealth() - 2f));
                tomo = true;
            }
            var fd = p.getFoodData();
            if (fd.getFoodLevel() > 0) {
                fd.setFoodLevel(Math.max(0, fd.getFoodLevel() - 2));
                tomo = true;
            }
            if (tomo) {
                t.putInt("vida", Math.min(t.getInt("max"), t.getInt("vida") + CODICIA_COSTO));
                p.displayClientMessage(Component.literal("Alguien está reclamando lo que le pertenece.")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
            }
        }
        l.putInt("drena", dr);
        // redención: 20 h encima sin golpear con ella (golpear reinicia, en onHurt)
        int rd = l.getInt("redime") + REVISAR;
        l.putInt("redime", rd);
        if (rd >= VEINTE_HORAS) {
            l.putInt("redime", 0);
            despertar(s, p, st, d);
            return;
        }
        barra(st);
    }

    /** Generosidad: cura por su propia vida; suma codicia; a 100 se revela. */
    private static void generosidad(ServerPlayer p, ItemStack st) {
        MinecraftServer s = p.getServer();
        CompoundTag t = temple(st);
        if (s == null || t == null) return;
        if (t.getBoolean("revelada")) {
            p.displayClientMessage(Component.literal("No te escucha.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
            return;
        }
        Data d = Data.get(s);
        CompoundTag l = d.de(id(st));
        boolean sobrado = p.getHealth() > p.getMaxHealth() * 0.8f || !p.getFoodData().needsFood();
        p.heal(6f);
        p.getFoodData().eat(6, 0.6f);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
        int vida = t.getInt("vida") - CODICIA_COSTO;
        if (vida <= 0) {
            t.putInt("vida", 0);
            romper(st, p);
            st.shrink(1);
            return;
        }
        t.putInt("vida", vida);
        barra(st);
        if (l == null) return;
        int c = l.getInt("codicia") + (sobrado ? 3 : 1);
        l.putInt("codicia", c);
        d.setDirty();
        if (c >= CODICIA_REVELA) revelar(p, st, l);
    }

    private static void revelar(ServerPlayer p, ItemStack st, CompoundTag l) {
        CompoundTag t = temple(st);
        t.putBoolean("revelada", true);
        l.putBoolean("revelada", true);
        l.putInt("redime", 0);
        l.putInt("drena", 0);
        Rareza.ponerNombreFijo(st, t.getString("nombre") + ", " + texto("codicia", "revelada", "Hambre de Oro"), ChatFormatting.DARK_RED);
        Alma.ligarBurla(st, p);
        p.sendSystemMessage(Component.literal("Ya no das. Ahora solo tomas.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        p.level().playSound(null, p.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6f, 0.6f);
    }

    // ------------------------------------------------------------------ 4.21.7: Celos, Cobardía, Rencor, Vanidad

    private static CompoundTag lugar(MinecraftServer s, ItemStack st) {
        return s == null || temple(st) == null ? null : Data.get(s).de(id(st));
    }

    private static String nombreCorto(ItemStack st) {
        CompoundTag t = temple(st);
        return t == null ? st.getHoverName().getString() : t.getString("nombre");
    }

    /** El primero de un temperamento que trae encima (inventario, armadura u otra mano). */
    private static ItemStack buscar(Player p, String tp) {
        Inventory inv = p.getInventory();
        for (List<ItemStack> l : List.of(inv.items, inv.armor, inv.offhand))
            for (ItemStack st : l) if (tp.equals(tipo(st))) return st;
        return ItemStack.EMPTY;
    }

    // ---- Celos

    private static void celos(MinecraftServer s, Data d, CompoundTag l, Hallado h) {
        if (h == null) return;
        int fiel = l.getInt("fiel") + REVISAR;
        l.putInt("fiel", fiel);
        int sin = l.getInt("sin_engano") + REVISAR;
        if (sin >= MEDIA_HORA) {
            sin = 0;
            l.putInt("engano", Math.max(0, l.getInt("engano") - 1));
        }
        l.putInt("sin_engano", sin);
        d.setDirty();
        if (fiel >= VEINTE_HORAS) despertar(s, h.p(), h.st(), d);
    }

    private static final String[] CELOSA = {
            "Sientes una mirada fría a tus espaldas.",
            "Algo en tu mochila se removió, molesto.",
            "Por un instante, tu inventario pesa más de la cuenta.",
            "Juras que oíste un chasquido de lengua."};

    /** Usó otra herramienta o arma teniéndola encima. */
    private static void traicion(ServerPlayer p, ItemStack otra) {
        if (otra.isEmpty() || !otra.isDamageableItem() || otra.getItem() instanceof ArmorItem || "celos".equals(tipo(otra))) return;
        ItemStack celosa = buscar(p, "celos");
        if (celosa.isEmpty() || despierto(celosa)) return;
        CompoundTag l = lugar(p.getServer(), celosa);
        if (l == null) return;
        l.putInt("fiel", 0);
        l.putInt("sin_engano", 0);
        int eng = l.getInt("engano") + 1;
        l.putInt("engano", eng);
        Data.get(p.getServer()).setDirty();
        if (eng >= CELOS_ENGANO) otra.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        if (p.getRandom().nextInt(6) == 0)
            p.displayClientMessage(Component.literal(CELOSA[p.getRandom().nextInt(CELOSA.length)])
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    @SubscribeEvent
    public static void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p && !p.isCreative()) {
            traicion(p, p.getMainHandItem());
            perezaUso(p, p.getMainHandItem());
        }
    }

    // ---- Cobardía

    private static boolean grande(LivingEntity le) {
        return le.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)
                || (le instanceof net.minecraft.world.entity.monster.Enemy && (le.getMaxHealth() >= 60 || le.getBbWidth() >= 1.3f));
    }

    private static boolean tiembla(ServerPlayer p, ItemStack st) {
        if (!"cobardia".equals(tipo(st)) || despierto(st)) return false;
        CompoundTag l = lugar(p.getServer(), st);
        if (l != null && l.getBoolean("valiente")) return false;
        boolean noche = p.level().dimensionType().hasSkyLight() && p.level().isNight();
        boolean cueva = p.getY() < 0 && !p.level().canSeeSky(p.blockPosition());
        return noche || cueva || p.getHealth() < p.getMaxHealth() * 0.3f;
    }

    private static final Set<UUID> TEMBLANDO = new HashSet<>();

    // ---- Vanidad (sin registro: también la calcula el cliente para el minado)

    private static double vidaRestante(ItemStack st) {
        return st.getMaxDamage() <= 0 ? 1 : 1 - st.getDamageValue() / (double) st.getMaxDamage();
    }

    private static boolean luce(Player p, ItemStack st) {
        if (!"vanidad".equals(tipo(st)) || vidaRestante(st) <= 0.8) return false;
        return p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(16), o -> o != p && !o.isSpectator()).size() > 0;
    }

    private static boolean avergonzada(ItemStack st) {
        return "vanidad".equals(tipo(st)) && vidaRestante(st) < 0.5;
    }

    private static boolean sucio(net.minecraft.world.level.block.state.BlockState b) {
        return b.is(net.minecraft.tags.BlockTags.DIRT) || b.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                || b.is(net.minecraft.world.level.block.Blocks.CLAY) || b.is(net.minecraft.world.level.block.Blocks.MUD)
                || b.is(net.minecraft.world.level.block.Blocks.SOUL_SOIL);
    }

    private static final Map<UUID, Long> AVISO = new HashMap<>();

    @SubscribeEvent
    public static void onBreakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        ItemStack st = p.getMainHandItem();
        if (!"vanidad".equals(tipo(st))) return;
        if (avergonzada(st) && sucio(e.getState())) {
            e.setNewSpeed(0f);
            if (p instanceof ServerPlayer sp) {
                long t = sp.serverLevel().getGameTime();
                if (t - AVISO.getOrDefault(sp.getUUID(), -1000L) > 100) {
                    AVISO.put(sp.getUUID(), t);
                    sp.displayClientMessage(Component.literal("«" + nombreCorto(st) + "» se niega a ensuciarse.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), true);
                }
            }
        } else if (luce(p, st)) {
            e.setNewSpeed(e.getNewSpeed() * 1.2f);
        }
    }

    // ---- velocidad de ataque (modificador del jugador, para que no salga en la descripción)

    private static void velocidad(ServerPlayer p) {
        var at = p.getAttribute(Attributes.ATTACK_SPEED);
        if (at == null) return;
        ItemStack st = p.getMainHandItem();
        double m = 0;
        boolean t = tiembla(p, st);
        if (t) m = -0.25;
        else if (luce(p, st)) m = 0.2;
        if (t && TEMBLANDO.add(p.getUUID()))
            p.displayClientMessage(Component.literal("«" + nombreCorto(st) + "» tiembla en tu mano.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        if (!t) TEMBLANDO.remove(p.getUUID());
        AttributeModifier ya = at.getModifier(VELOCIDAD);
        if (ya != null && ya.getAmount() == m) return;
        if (ya != null) at.removeModifier(VELOCIDAD);
        if (m != 0) at.addTransientModifier(new AttributeModifier(VELOCIDAD, "imcraft_temple", m, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    @SubscribeEvent
    public static void onEquipo(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent e) {
        if (e.getSlot() != EquipmentSlot.MAINHAND || !(e.getEntity() instanceof ServerPlayer p)) return;
        velocidad(p);
        ItemStack st = e.getTo();
        if ("sed_sangre".equals(tipo(st))) {
            CompoundTag l = lugar(p.getServer(), st);
            if (l != null && l.getBoolean("muerde")) {
                p.hurt(p.damageSources().magic(), 2f);
                p.displayClientMessage(Component.literal("«" + nombreCorto(st) + "» te mordió.")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
            }
        }
    }

    // ---- Rencor

    private static void rencor(Data d, CompoundTag l, Hallado h) {
        if (h == null || !l.contains("enemigo") || l.getBoolean("amarga")) return;
        int sin = l.getInt("sin") + REVISAR;
        l.putInt("sin", sin);
        d.setDirty();
        if (sin >= RENCOR_AMARGA) {
            l.putBoolean("amarga", true);
            h.p().displayClientMessage(Component.literal("«" + nombreCorto(h.st()) + "» se siente pesada en tu mano.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        }
    }

    private static String tipoDe(Entity e) {
        var k = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return k == null ? "" : k.toString();
    }

    // ---- 4.21.8: Sed de sangre

    private static void sed(Data d, CompoundTag l, Hallado h) {
        int baja = l.getInt("baja") + REVISAR;
        if (baja >= DOS_MIN) {
            baja -= DOS_MIN;
            if (l.getInt("recientes") > 0) l.putInt("recientes", l.getInt("recientes") - 1);
        }
        l.putInt("baja", baja);
        d.setDirty();
        if (h == null) return;
        ServerPlayer p = h.p();
        int sin = l.getInt("sin") + REVISAR;
        l.putInt("sin", sin);
        if (sin >= 2 * com.imcraft.profesiones.server.Tiempo.dia()) l.putBoolean("muerde", true);
        if (sin >= com.imcraft.profesiones.server.Tiempo.dia() && p.getRandom().nextInt(24) == 0)
            p.displayClientMessage(Component.literal("Tengo sed…").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
        // mató demasiado: a veces golpea sola a un animal cercano
        if (l.getInt("recientes") >= 20 && p.getMainHandItem() == h.st() && p.getRandom().nextInt(6) == 0) {
            var cerca = p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, p.getBoundingBox().inflate(4));
            if (!cerca.isEmpty()) {
                var a = cerca.get(p.getRandom().nextInt(cerca.size()));
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                a.hurt(p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                p.displayClientMessage(Component.literal("«" + nombreCorto(h.st()) + "» se movió sola.")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
            }
        }
    }

    // ---- Pereza

    private static boolean descansa(Level lv, ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && lv.getGameTime() < t.getLong("descanso");
    }

    /** Cada uso: a veces se toma un descanso de 5 s (más seguido si no para). */
    private static void perezaUso(ServerPlayer p, ItemStack st) {
        if (!"pereza".equals(tipo(st)) || descansa(p.level(), st)) return;
        CompoundTag t = temple(st);
        int c = t.getInt("cansa") + 1;
        if (p.getRandom().nextFloat() < 1 / 200f + c / 2000f) {
            t.putLong("descanso", p.level().getGameTime() + 100);
            t.putInt("cansa", 0);
            p.displayClientMessage(Component.literal("«" + nombreCorto(st) + "» bosteza y se toma un descanso.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        } else {
            t.putInt("cansa", c);
        }
    }

    // ---- Nostalgia

    private static String bioma(Player p) {
        return p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("");
    }

    /** Multiplicador por el bioma: en casa 1.2 (feliz 1.35), lejos 0.85. */
    private static float nostalgia(Player p, ItemStack st) {
        CompoundTag t = temple(st);
        if (t == null || !"nostalgia".equals(t.getString("t"))) return 1f;
        if (!bioma(p).equals(t.getString("bioma"))) return 0.85f;
        return p.level().getGameTime() < t.getLong("feliz") ? 1.35f : 1.2f;
    }

    private static void nostalgia(Data d, CompoundTag l, Hallado h) {
        if (h == null) return;
        ServerPlayer p = h.p();
        CompoundTag t = temple(h.st());
        if (bioma(p).equals(t.getString("bioma"))) {
            if (l.getInt("lejos") >= DIEZ_MIN) {
                t.putLong("feliz", p.level().getGameTime() + DIEZ_MIN);
                p.displayClientMessage(Component.literal("«" + nombreCorto(h.st()) + "» está feliz de volver a casa.")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC), true);
            }
            l.putInt("lejos", 0);
        } else {
            l.putInt("lejos", l.getInt("lejos") + REVISAR);
            if (p.getRandom().nextInt(96) == 0)
                p.displayClientMessage(Component.literal("«" + nombreCorto(h.st()) + "» suspira.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        }
        d.setDirty();
    }

    // ---- Lealtad

    private static boolean amigos(Player p) {
        return !p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(16), o -> o != p && !o.isSpectator() && o.isAlive()).isEmpty();
    }

    private static boolean tieneBono(CompoundTag l, String tipo) {
        for (net.minecraft.nbt.Tag x : l.getList("bonos", net.minecraft.nbt.Tag.TAG_STRING)) if (x.getAsString().equals(tipo)) return true;
        return false;
    }

    // ---- minado (Pereza y Nostalgia; lo calcula también el cliente)

    @SubscribeEvent
    public static void onBreakSpeed8(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        ItemStack st = p.getMainHandItem();
        switch (tipo(st)) {
            case "pereza" -> e.setNewSpeed(descansa(p.level(), st) ? 0f : e.getNewSpeed() * 3f);
            case "nostalgia" -> e.setNewSpeed(e.getNewSpeed() * nostalgia(p, st));
            default -> {}
        }
    }

    // ---- golpes y muertes

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt4(LivingHurtEvent e) {
        LivingEntity victima = e.getEntity();
        MinecraftServer s = victima.getServer();
        if (s == null) return;
        if (victima instanceof Player pv) armadura8(e, pv);
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        ItemStack st = p.getMainHandItem();
        boolean directo = e.getSource().getDirectEntity() == p;
        if (directo) traicion(p, st);
        String tp = tipo(st);
        if (tp.isEmpty()) return;
        CompoundTag l = lugar(s, st);
        float a = e.getAmount();
        switch (tp) {
            case "celos" -> {
                if (l != null) a += (float) Math.min(4.0, l.getInt("fiel") / (double) UNA_HORA * 0.5);
            }
            case "cobardia" -> {
                if (l != null && l.getBoolean("valiente") && grande(victima)) a *= 1.3f;
                if (directo && tiembla(p, st) && p.getRandom().nextInt(25) == 0) {
                    ItemStack c = st.copy();
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    p.drop(c, true);
                    p.displayClientMessage(Component.literal("«" + nombreCorto(c) + "» se te resbaló de las manos.")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                }
            }
            case "rencor" -> {
                if (l != null && l.contains("enemigo")) {
                    if (tipoDe(victima).equals(l.getString("enemigo"))) a *= 1.5f;
                    else if (l.getBoolean("amarga") && !despierto(st)) a *= 0.7f;
                }
            }
            case "vanidad" -> {
                if (avergonzada(st)) a *= 0.75f;
            }
            case "sed_sangre" -> {
                if (l != null) a += (float) Math.min(4.0, l.getInt("total") * 0.05);
            }
            case "pereza" -> {
                if (directo) {
                    a *= descansa(p.level(), st) ? 0.25f : 1.5f;
                    perezaUso(p, st);
                }
            }
            case "nostalgia" -> a *= nostalgia(p, st);
            case "lealtad" -> {
                if (amigos(p)) a *= 1.2f;
                if (l != null && tieneBono(l, tipoDe(victima))) a *= 1.25f;
            }
            default -> {}
        }
        if (a != e.getAmount()) e.setAmount(a);
    }

    /** Nostalgia y Lealtad puestas como armadura: cambian el daño recibido. */
    private static void armadura8(LivingHurtEvent e, Player pv) {
        float m = 1f;
        for (ItemStack st : enUso(pv)) {
            if (!(st.getItem() instanceof ArmorItem)) continue;
            switch (tipo(st)) {
                case "nostalgia" -> {
                    float f = nostalgia(pv, st);
                    m *= f > 1.3f ? 0.8f : f > 1f ? 0.9f : 1.1f;
                }
                case "lealtad" -> {
                    if (amigos(pv)) m *= 0.85f;
                }
                default -> {}
            }
        }
        if (m != 1f) e.setAmount(e.getAmount() * m);
    }

    @SubscribeEvent
    public static void onDeath4(LivingDeathEvent e) {
        LivingEntity muerto = e.getEntity();
        MinecraftServer s = muerto.getServer();
        if (s == null) return;
        // Rencor: recuerda qué te mató
        if (muerto instanceof ServerPlayer vic && e.getSource().getEntity() instanceof LivingEntity asesino && asesino != vic) {
            ItemStack r = buscar(vic, "rencor");
            CompoundTag l = r.isEmpty() ? null : lugar(s, r);
            if (l != null) {
                l.putString("enemigo", tipoDe(asesino));
                l.putInt("sin", 0);
                l.putBoolean("amarga", false);
                Data.get(s).setDirty();
            }
        }
        // Lealtad: un jugador murió cerca de quien la trae
        if (muerto instanceof ServerPlayer amigo && e.getSource().getEntity() instanceof LivingEntity culpa && culpa != amigo) {
            for (Player o : amigo.level().getEntitiesOfClass(Player.class, amigo.getBoundingBox().inflate(16), x -> x != amigo)) {
                ItemStack lt = buscar(o, "lealtad");
                CompoundTag ll = lt.isEmpty() ? null : lugar(s, lt);
                if (ll == null || tieneBono(ll, tipoDe(culpa))) continue;
                var lista = ll.getList("bonos", net.minecraft.nbt.Tag.TAG_STRING);
                lista.add(net.minecraft.nbt.StringTag.valueOf(tipoDe(culpa)));
                ll.put("bonos", lista);
                Data.get(s).setDirty();
                o.displayClientMessage(Component.literal("«" + nombreCorto(lt) + "» no olvidará esto.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        // Lealtad puesta como armadura también cuenta las muertes
        for (ItemStack ar : enUso(p)) if (ar.getItem() instanceof ArmorItem && "lealtad".equals(tipo(ar))) lealtadMuerte(s, p, ar);
        ItemStack st = p.getMainHandItem();
        CompoundTag l = lugar(s, st);
        if (l == null) return;
        Data d = Data.get(s);
        switch (tipo(st)) {
            case "sed_sangre" -> {
                l.putInt("sin", 0);
                l.putBoolean("muerde", false);
                l.putInt("total", l.getInt("total") + 1);
                l.putInt("recientes", l.getInt("recientes") + 1);
                d.setDirty();
            }
            case "lealtad" -> lealtadMuerte(s, p, st);
            case "cobardia" -> {
                if (despierto(st)) return;
                if (l.getBoolean("valiente")) {
                    if (muerto instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                            || muerto instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) despertar(s, p, st, d);
                } else if (grande(muerto)) {
                    int n = l.getInt("jefes") + 1;
                    l.putInt("jefes", n);
                    if (n >= COBARDIA_VALIENTE) {
                        l.putBoolean("valiente", true);
                        p.displayClientMessage(Component.literal("Ya no tiemblo.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
                    }
                    d.setDirty();
                }
            }
            case "rencor" -> {
                if (despierto(st) || !l.contains("enemigo") || !tipoDe(muerto).equals(l.getString("enemigo"))) return;
                int n = l.getInt("venganzas") + 1;
                l.putInt("venganzas", n);
                l.putInt("sin", 0);
                l.putBoolean("amarga", false);
                d.setDirty();
                p.displayClientMessage(Component.literal("«" + nombreCorto(st) + "» parece satisfecha.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                if (n >= RENCOR_DESPIERTA) despertar(s, p, st, d);
            }
            default -> {}
        }
    }

    private static void lealtadMuerte(MinecraftServer s, ServerPlayer p, ItemStack st) {
        CompoundTag l = lugar(s, st);
        if (l == null || despierto(st) || !amigos(p)) return;
        int n = l.getInt("muertes") + 1;
        l.putInt("muertes", n);
        Data d = Data.get(s);
        d.setDirty();
        if (n >= LEALTAD_DESPIERTA) despertar(s, p, st, d);
    }

    // ------------------------------------------------------------------ rasgos del legendario

    /** ¿Lo trae puesto o en la mano (armadura puesta; lo demás en la mano)? */
    private static boolean enUso(LivingEntity le, ItemStack st) {
        if (st.getItem() instanceof ArmorItem a) return le.getItemBySlot(a.getEquipmentSlot()) == st;
        return le.getMainHandItem() == st || le.getOffhandItem() == st;
    }

    private static void rasgosEnInventario(ServerPlayer p, ItemStack st, boolean puesto) {
        String r = rasgo(st);
        if (r.equals("ojos_buho") && puesto && enUso(p, st))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
        if (r.equals("renacer") && st.isDamaged()) {
            CompoundTag t = temple(st);
            int n = t.getInt("ren") + REVISAR;
            if (n >= RENACER) {
                n -= RENACER;
                st.setDamageValue(st.getDamageValue() - 1);
            }
            t.putInt("ren", n);
        }
    }

    /** Los que traen puestos o en la mano (para golpes y muertes). */
    private static List<ItemStack> enUso(LivingEntity le) {
        List<ItemStack> l = new ArrayList<>();
        for (EquipmentSlot s : EquipmentSlot.values()) {
            ItemStack st = le.getItemBySlot(s);
            if (temple(st) == null) continue;
            boolean armadura = st.getItem() instanceof ArmorItem;
            if (armadura == (s.getType() == EquipmentSlot.Type.ARMOR) || (!armadura && s == EquipmentSlot.MAINHAND)) l.add(st);
        }
        return l;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victima = e.getEntity();
        MinecraftServer s = victima.getServer();
        if (s == null) return;
        // la Promesa en la mano: +5 de daño (si no está triste)
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p) {
            ItemStack st = p.getMainHandItem();
            if ("promesa".equals(tipo(st)) && !(st.getItem() instanceof ArmorItem) && (despierto(st) || !triste(s, st)))
                e.setAmount(e.getAmount() + 5);
            if ("codicia".equals(tipo(st)) && !(st.getItem() instanceof ArmorItem)) {
                e.setAmount(e.getAmount() + 4);
                CompoundTag l = codiciaViva(st) ? Data.get(s).de(id(st)) : null;
                if (l != null && l.getBoolean("revelada")) l.putInt("redime", 0); // golpear con ella reinicia la redención
            }
            if (rasgo(st).equals("brasa") && victima.getMobType() == MobType.UNDEAD) victima.setSecondsOnFire(5);
        }
        // la Promesa puesta (armadura): −15 % por pieza; Brasa prende al no muerto que te pegue
        if (victima instanceof Player) {
            float mult = 1f;
            for (ItemStack st : enUso(victima)) {
                if (!(st.getItem() instanceof ArmorItem)) continue;
                if ("promesa".equals(tipo(st)) && (despierto(st) || !triste(s, st))) mult *= 0.85f;
                if (rasgo(st).equals("brasa") && e.getSource().getEntity() instanceof LivingEntity at
                        && at.getMobType() == MobType.UNDEAD) at.setSecondsOnFire(5);
            }
            if (mult < 1f) e.setAmount(e.getAmount() * mult);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        for (ItemStack st : enUso(p)) {
            if (rasgo(st).equals("sangre_viva")) {
                p.heal(4f);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ no se repara; destruido = se libera

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent e) {
        if (vidaOculta(e.getLeft()) && !e.getRight().isEmpty()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent e) {
        if (!(e.getEntity() instanceof ItemEntity ie) || !(e.getLevel() instanceof ServerLevel lv)) return;
        ItemStack st = ie.getItem();
        if (temple(st) == null || despierto(st)) return;
        Entity.RemovalReason r = ie.getRemovalReason();
        boolean destruido = r == Entity.RemovalReason.KILLED
                || (r == Entity.RemovalReason.DISCARDED && (ie.getY() < lv.getMinBuildHeight() || ie.getAge() >= ie.lifespan));
        if (destruido) Data.get(lv.getServer()).liberar(id(st));
    }

    // ------------------------------------------------------------------ habilidad (tecla R)

    /** El jugador apretó la tecla de habilidad: usa la del objeto en la mano (por ahora solo la Codicia). */
    public static void habilidad(ServerPlayer p) {
        if (!p.isAlive()) return;
        for (ItemStack st : List.of(p.getMainHandItem(), p.getOffhandItem())) {
            if (codiciaViva(st)) {
                generosidad(p, st);
                return;
            }
        }
    }

    private Temperamentos() {}
}
