package com.imcraft.profesiones.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.data.Temas;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Maestría y rareza (4.21). Al fabricar algo con durabilidad o que se equipa:
 *  - maestría: nivel 9 de la habilidad del oficio = 35 % de 1 encantamiento propio; nivel 10 = 1 seguro y 25 % de otro;
 *  - rareza: común / poco común / raro / épico (legendario: obras bautizadas por una leyenda, 4.22.2, o temperamentos que despiertan), con propiedades
 *    (daño, ataque, desgaste, minado, botín, armadura, empuje, caminar), más experiencia y nombre automático.
 * NBT: "imcraft_rareza" {nivel, props[{t, v, mayor}], serio, burla}, "imcraft_maestro" (nombre), "imcraft_creador" {nombre, uuid},
 * "imcraft_tirada" (ya se tiró; no se vuelve a tirar al incrustar, mejorar o cambiar mango).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Rareza {

    public static final String TAG = "imcraft_rareza", MAESTRO = "imcraft_maestro", CREADOR = "imcraft_creador", TIRADA = "imcraft_tirada";
    public static final String[] NOMBRE = {"Común", "Poco común", "Rara", "Épica", "Legendaria"};
    public static final ChatFormatting[] COLOR = {ChatFormatting.WHITE, ChatFormatting.GREEN, ChatFormatting.BLUE,
            ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD};
    public static final int[] XP = {1, 3, 8, 20, 50};
    /** Probabilidad de poco común, raro y épico por nivel de la habilidad (0 a 10). */
    private static final double[][] PROB = {
            {0, 0, 0}, {0, 0, 0}, {0, 0, 0},
            {.03, .003, 0}, {.03, .003, 0},
            {.05, .01, .001}, {.05, .01, .001},
            {.08, .02, .004}, {.08, .02, .004},
            {.10, .03, .008},
            {.12, .04, .012}};
    /** Valor menor y mayor de cada propiedad. */
    private static final Map<String, double[]> VALOR = Map.ofEntries(
            Map.entry("dano", new double[]{0.5, 1.5}), Map.entry("velocidad", new double[]{0.05, 0.12}), Map.entry("desgaste", new double[]{0.15, 0.35}),
            Map.entry("minado", new double[]{0.10, 0.25}), Map.entry("botin", new double[]{0.05, 0.15}), Map.entry("armadura", new double[]{0.5, 1.0}),
            Map.entry("empuje", new double[]{0.05, 0.10}), Map.entry("caminar", new double[]{0.03, 0.07}),
            // 5.2: arcos y ballestas (tensión = velocidad de la flecha; precisión = menos desvío) y armaduras (menos cansancio)
            Map.entry("tension", new double[]{0.05, 0.12}), Map.entry("precision", new double[]{0.30, 0.70}),
            Map.entry("cansancio", new double[]{0.04, 0.08}));

    // ------------------------------------------------------------------ qué aplica

    /** Lo que tiene durabilidad o se equipa. */
    public static boolean aplica(ItemStack st) {
        return !st.isEmpty() && (st.isDamageableItem() || st.getItem() instanceof ArmorItem);
    }

    private static List<String> propsPosibles(ItemStack st) {
        Item it = st.getItem();
        List<String> l = new ArrayList<>();
        if (it instanceof ArmorItem a) {
            l.addAll(List.of("armadura", "empuje", "desgaste", "cansancio"));
            if (a.getEquipmentSlot() == EquipmentSlot.FEET) l.add("caminar");
        } else if (it instanceof DiggerItem) {
            l.addAll(List.of("dano", "velocidad", "desgaste", "minado", "botin"));
        } else if (it instanceof SwordItem) {
            l.addAll(List.of("dano", "velocidad", "desgaste", "botin"));
        } else if (it instanceof BowItem || it instanceof CrossbowItem) {
            l.addAll(List.of("tension", "precision", "desgaste"));
        } else if (st.isDamageableItem()) {
            l.add("desgaste");
        }
        return l;
    }

    /** Encantamientos propios del objeto (nunca de tesoro, reparación ni maldiciones). */
    private static List<Enchantment> encantamientos(ItemStack st, RandomSource r) {
        Item it = st.getItem();
        if (it instanceof SwordItem) return List.of(Enchantments.SHARPNESS, Enchantments.SWEEPING_EDGE, Enchantments.MOB_LOOTING,
                Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS);
        if (it instanceof DiggerItem) return List.of(Enchantments.BLOCK_EFFICIENCY, Enchantments.UNBREAKING,
                r.nextBoolean() ? Enchantments.BLOCK_FORTUNE : Enchantments.SILK_TOUCH);
        if (it instanceof ArmorItem a) {
            List<Enchantment> l = new ArrayList<>(List.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.FIRE_PROTECTION,
                    Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.THORNS));
            if (a.getEquipmentSlot() == EquipmentSlot.FEET) l.add(Enchantments.FALL_PROTECTION);
            return l;
        }
        if (it instanceof BowItem) return List.of(Enchantments.POWER_ARROWS, Enchantments.PUNCH_ARROWS, Enchantments.FLAMING_ARROWS);
        if (it instanceof CrossbowItem) return List.of(Enchantments.QUICK_CHARGE, Enchantments.PIERCING, Enchantments.MULTISHOT);
        if (it instanceof FishingRodItem) return List.of(Enchantments.FISHING_LUCK, Enchantments.FISHING_SPEED);
        return List.of(Enchantments.UNBREAKING);
    }

    // ------------------------------------------------------------------ al fabricar

    /** Lo llama el mixin de Item.onCraftedBy (también con clic con mayúsculas). Solo en el servidor. */
    public static void alFabricar(ItemStack st, ServerPlayer p) {
        if (!aplica(st)) return;
        CompoundTag tag = st.getOrCreateTag();
        if (tag.getBoolean(TIRADA)) return;
        tag.putBoolean(TIRADA, true);
        String tema = Temas.de(st);
        Temas.Tema t = Temas.tema(tema);
        if (t.habilidad == null || t.habilidad.isEmpty()) return;
        CompoundTag cr = new CompoundTag();
        cr.putString("nombre", p.getGameProfile().getName());
        cr.putUUID("uuid", p.getUUID());
        tag.put(CREADOR, cr);
        int nivel = Math.max(0, Math.min(10, SkillData.level(p, t.habilidad)));
        int cal = CalidadEvents.calidad(st);
        if (cal < 0) cal = 2;
        RandomSource r = p.getRandom();
        boolean leyenda = Leyenda.es(p, t.habilidad);
        if (leyenda) cal = subirABuena(st, cal);

        // Maestría (la leyenda: siempre 2 encantamientos, +1 nivel)
        int encs = 0;
        if (leyenda) {
            encs = 2;
        } else if (cal >= 2) {
            if (nivel >= 10) encs = 1 + (r.nextFloat() < 0.25F ? 1 : 0);
            else if (nivel >= 9 && r.nextFloat() < 0.35F) encs = 1;
        }
        if (encs > 0) {
            List<Enchantment> pos = new ArrayList<>(encantamientos(st, r));
            Collections.shuffle(pos, new Random(r.nextLong()));
            int puestos = 0;
            for (Enchantment e : pos) {
                if (puestos >= encs) break;
                int lvl = switch (cal) {
                    case 2 -> 1;
                    case 3 -> 1 + r.nextInt(2);
                    default -> 2 + r.nextInt(2);
                };
                if (leyenda) lvl++;
                if (encantar(st, e, Math.min(lvl, e.getMaxLevel()))) puestos++;
            }
            if (leyenda) tag.putString(Leyenda.OBRA, p.getGameProfile().getName());
            else if (puestos > 0) tag.putString(MAESTRO, p.getGameProfile().getName());
        }

        // Rareza
        rareza(st, p, t, tema, nivel, cal, r);
        Alma.alFabricarBurla(st, p);
    }

    private static void rareza(ItemStack st, ServerPlayer p, Temas.Tema t, String tema, int nivel, int cal, RandomSource r) {
        CompoundTag tag = st.getOrCreateTag();
        double[] pr = PROB[nivel];
        double mult = cal >= 4 ? 1.5 : cal == 3 ? 1.25 : 1;
        double x = r.nextDouble();
        int niv = 0;
        if (x < pr[2] * mult) niv = 3;
        else if (x < (pr[2] + pr[1]) * mult) niv = 2;
        else if (x < (pr[2] + pr[1] + pr[0]) * mult) niv = 1;
        if (cal <= 1) niv = Math.min(niv, 1);
        if (niv > 0) {
            List<String> posibles = new ArrayList<>(propsPosibles(st));
            Collections.shuffle(posibles, new Random(r.nextLong()));
            int n = Math.min(posibles.size(), niv);
            if (n > 0) {
                CompoundTag rz = new CompoundTag();
                rz.putInt("nivel", niv);
                ListTag props = new ListTag();
                for (int i = 0; i < n; i++) {
                    boolean mayor = niv >= 3 && i == 0;
                    CompoundTag pp = new CompoundTag();
                    pp.putString("t", posibles.get(i));
                    pp.putDouble("v", VALOR.get(posibles.get(i))[mayor ? 1 : 0]);
                    pp.putBoolean("mayor", mayor);
                    props.add(pp);
                }
                rz.put("props", props);
                tag.put(TAG, rz);
                ponerNombres(st, r);
                if (niv >= 3) Temperamentos.alNacer(st, p);
                double base = 3 + 2 * t.dificultad;
                SkillData.addXp(p, t.habilidad, base * (XP[niv] - 1));
                p.displayClientMessage(Component.literal("¡Te salió " + NOMBRE[niv].toLowerCase() + "! «" + st.getHoverName().getString()
                        + "» (experiencia ×" + XP[niv] + ")").withStyle(COLOR[niv]), false);
                if (niv >= 3 && p.getServer() != null) {
                    Alma.alFabricarEpico(st, p);
                    String verbo = switch (tema) {
                        case "herreria", "herreria_avanzada" -> "forjó";
                        case "carpinteria" -> "talló";
                        case "costura" -> "cosió";
                        default -> "hizo";
                    };
                    p.getServer().getPlayerList().broadcastSystemMessage(Component.literal(p.getGameProfile().getName() + " " + verbo
                            + " algo épico: «" + st.getHoverName().getString() + "»").withStyle(COLOR[niv]), false);
                }
            }
        }
    }

    /** Obra de una leyenda: nunca peor que «buena» (objeto, hoja y mango). Devuelve la calidad que queda. */
    private static int subirABuena(ItemStack st, int cal) {
        CompoundTag tag = st.getOrCreateTag();
        if (tag.contains(EnsambleRecipe.CALIDAD) && tag.getInt(EnsambleRecipe.CALIDAD) < 3) tag.putInt(EnsambleRecipe.CALIDAD, 3);
        CompoundTag c = st.getTagElement(Componentes.TAG);
        if (c != null) {
            for (String parte : new String[]{"hoja", "mango"}) {
                if (c.contains(parte, Tag.TAG_COMPOUND)) {
                    CompoundTag x = c.getCompound(parte);
                    if (x.contains("cal") && x.getInt("cal") < 3) x.putInt("cal", 3);
                }
            }
        }
        return Math.max(cal, 3);
    }

    /** Daño neto de calidad + madera + rareza (negativo = bajo la base). */
    public static double danoNeto(ItemStack st) {
        int cal = CalidadEvents.calidad(st);
        double d = cal == 0 ? -1.5 : cal == 1 ? -0.75 : cal == 3 ? 0.75 : cal == 4 ? 1.5 : 0;
        CompoundTag c = st.getTagElement(Componentes.TAG);
        if (c != null) d += Componentes.danoMadera(c);
        return d + valor(st, "dano");
    }

    /** Pone o sube un encantamiento (la maestría suma a la Irrompibilidad de la calidad; no la duplica). */
    private static boolean encantar(ItemStack st, Enchantment e, int lvl) {
        Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(st);
        if (m.containsKey(e)) {
            int nuevo = Math.min(e.getMaxLevel(), Math.max(m.get(e) + 1, lvl));
            if (nuevo <= m.get(e)) return false;
            m.put(e, nuevo);
        } else {
            if (!EnchantmentHelper.isEnchantmentCompatible(m.keySet(), e)) return false;
            m.put(e, Math.max(1, lvl));
        }
        EnchantmentHelper.setEnchantments(m, st);
        return true;
    }

    // ------------------------------------------------------------------ valores

    public static int nivel(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t == null ? 0 : Math.max(0, Math.min(4, t.getInt("nivel")));
    }

    /** Cuántos componentes mal hechos tiene (hoja frágil o mala, mango improvisado o malo, amarre de trapo o zafado). */
    public static int malHechos(ItemStack st) {
        CompoundTag c = st.getTagElement(Componentes.TAG);
        if (c == null) return 0;
        int n = 0;
        CompoundTag h = c.getCompound("hoja"), m = c.getCompound("mango"), a = c.getCompound("amarre");
        if ("fragil".equals(h.getString("temple")) || h.getInt("cal") <= 1) n++;
        if ("improvisado".equals(m.getString("tipo")) || m.getInt("cal") <= 1) n++;
        if ("trapo".equals(a.getString("tipo")) || a.getBoolean("zafado")) n++;
        return n;
    }

    /** Fuerza de las propiedades de la rareza: −25 % por componente mal hecho (mínimo 25 %). */
    public static double fuerza(ItemStack st) {
        return Math.max(0.25, 1 - 0.25 * malHechos(st));
    }

    /** ¿Lleva nombre de burla? Mala si tiene componentes mal hechos o su calidad final es defectuosa o mala. */
    public static boolean esMala(ItemStack st) {
        int cal = CalidadEvents.calidad(st);
        return malHechos(st) > 0 || (cal >= 0 && cal <= 1);
    }

    /** Suma de una propiedad (ya debilitada por los malos componentes). */
    public static double valor(ItemStack st, String tipo) {
        CompoundTag t = st.isEmpty() ? null : st.getTagElement(TAG);
        if (t == null) return 0;
        double v = 0;
        for (Tag x : t.getList("props", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) x;
            if (p.getString("t").equals(tipo)) v += p.getDouble("v");
        }
        return v == 0 ? 0 : v * fuerza(st);
    }

    /** 5.2: menos cansancio de las armaduras puestas (fracción: 0.10 = −10 % de hambre). */
    public static double cansancio(net.minecraft.world.entity.player.Player p) {
        double c = 0;
        for (ItemStack a : p.getArmorSlots()) c += valor(a, "cansancio");
        return Math.min(0.4, c);
    }

    /** Multiplicador de desgaste de la rareza (−15 % = 0.85). */
    public static double desgaste(ItemStack st) {
        return 1 - valor(st, "desgaste");
    }

    // ------------------------------------------------------------------ efectos

    private static UUID uuid(String prop, EquipmentSlot slot) {
        return UUID.nameUUIDFromBytes(("imcraft_rareza:" + prop + ":" + slot.getName()).getBytes(StandardCharsets.UTF_8));
    }

    private static void mod(ItemAttributeModifierEvent e, ItemStack st, String prop, Attribute at, AttributeModifier.Operation op) {
        double v = valor(st, prop);
        if (v != 0) e.addModifier(at, new AttributeModifier(uuid(prop, e.getSlotType()), "imcraft_rareza", v, op));
    }

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent e) {
        ItemStack st = e.getItemStack();
        if (st.getTagElement(TAG) == null) return;
        if (st.getItem() instanceof ArmorItem a) {
            if (a.getEquipmentSlot() != e.getSlotType()) return;
            mod(e, st, "armadura", Attributes.ARMOR, AttributeModifier.Operation.ADDITION);
            mod(e, st, "empuje", Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION);
            mod(e, st, "caminar", Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL);
        } else if (e.getSlotType() == EquipmentSlot.MAINHAND) {
            mod(e, st, "dano", Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION);
            mod(e, st, "velocidad", Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack st = e.getEntity().getMainHandItem();
        double v = valor(st, "minado");
        if (v > 0 && st.getDestroySpeed(e.getState()) > 1f) e.setNewSpeed((float) (e.getNewSpeed() * (1 + v)));
    }

    /** Botín: probabilidad de un extra de lo que suelta el animal o monstruo. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getDrops().isEmpty()) return;
        double v = valor(p.getMainHandItem(), "botin");
        if (v <= 0 || p.getRandom().nextDouble() >= v) return;
        List<ItemEntity> l = new ArrayList<>(e.getDrops());
        ItemEntity ie = l.get(p.getRandom().nextInt(l.size()));
        ItemStack extra = ie.getItem().copyWithCount(1);
        e.getDrops().add(new ItemEntity(ie.level(), ie.getX(), ie.getY(), ie.getZ(), extra));
    }

    // ------------------------------------------------------------------ nombres

    private static JsonObject NOMBRES;

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent e) {
        e.addListener(new SimplePreparableReloadListener<JsonObject>() {
            @Override
            protected JsonObject prepare(ResourceManager rm, ProfilerFiller pf) {
                try {
                    var res = rm.getResource(new ResourceLocation(ImcraftProfesiones.MODID, "nombres_rareza.json"));
                    if (res.isPresent()) try (var rd = res.get().openAsReader()) {
                        return JsonParser.parseReader(rd).getAsJsonObject();
                    }
                } catch (Exception ex) {
                    ImcraftProfesiones.LOGGER.error("[ImCraft] nombres_rareza.json", ex);
                }
                return null;
            }

            @Override
            protected void apply(JsonObject o, ResourceManager rm, ProfilerFiller pf) {
                if (o != null) NOMBRES = o;
            }
        });
    }

    public static JsonObject nombresJson() {
        return nombres();
    }

    private static JsonObject nombres() {
        if (NOMBRES == null) {
            try (var in = Rareza.class.getResourceAsStream("/data/imcraftprof/nombres_rareza.json")) {
                NOMBRES = in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception ex) {
                NOMBRES = new JsonObject();
            }
        }
        return NOMBRES;
    }

    private static String elegir(JsonElement el, RandomSource r, String porDefecto) {
        if (el == null || !el.isJsonArray() || el.getAsJsonArray().isEmpty()) return porDefecto;
        JsonArray a = el.getAsJsonArray();
        return a.get(r.nextInt(a.size())).getAsString();
    }

    /** De un mapa por género {m, f, mp, fp}: la forma del género (o la singular si no hay plural). */
    private static String genero(JsonObject o, String sec, String clave, String g, RandomSource r, String porDefecto) {
        JsonObject s = o.has(sec) ? o.getAsJsonObject(sec) : null;
        if (s == null || !s.has(clave)) return porDefecto;
        JsonObject m = s.getAsJsonObject(clave);
        JsonElement el = m.has(g) ? m.get(g) : m.get(g.substring(0, 1));
        return elegir(el, r, porDefecto);
    }

    public static String tipoClave(ItemStack st) {
        if (st.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a) return a.tipo; // 4.24
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        String p = rl == null ? "" : rl.getPath();
        for (String k : List.of("pickaxe", "sword", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots", "crossbow",
                "bow", "shield", "fishing_rod")) if (p.endsWith(k)) return k;
        return "";
    }

    private static String material(ItemStack st) {
        CompoundTag c = st.getTagElement(Componentes.TAG);
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        String p = rl == null ? "" : rl.getPath();
        if (p.startsWith("diamond_")) return "diamante";
        if (p.startsWith("netherite_")) return "netherita";
        if (c != null && !c.getCompound("hoja").getString("mat").isEmpty()) return c.getCompound("hoja").getString("mat");
        if (p.startsWith("iron_")) return "hierro";
        if (p.startsWith("golden_")) return "oro";
        if (p.startsWith("steel_")) return "acero";
        if (p.startsWith("leather_")) return "cuero";
        if (p.startsWith("chainmail_")) return "malla";
        if (p.startsWith("wooden_")) return "madera";
        if (p.startsWith("stone_")) return "piedra";
        return "";
    }

    /** El peor defecto, para la burla. */
    private static String defecto(ItemStack st) {
        CompoundTag c = st.getTagElement(Componentes.TAG);
        if (c != null) {
            if ("fragil".equals(c.getCompound("hoja").getString("temple"))) return "fragil";
            if ("improvisado".equals(c.getCompound("mango").getString("tipo"))) return "improvisado";
            CompoundTag a = c.getCompound("amarre");
            if ("trapo".equals(a.getString("tipo")) || a.getBoolean("zafado")) return "trapo";
        }
        return "calidad";
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Tipo y género del objeto según el diccionario. */
    private static String[] tipoGenero(ItemStack st) {
        JsonObject o = nombres();
        String clave = tipoClave(st);
        if (o.has("tipos") && o.getAsJsonObject("tipos").has(clave)) {
            JsonArray a = o.getAsJsonObject("tipos").getAsJsonArray(clave);
            return new String[]{a.get(0).getAsString(), a.get(1).getAsString()};
        }
        return new String[]{st.getItem().getDescription().getString(), "m"};
    }

    public static String[] tipoGeneroPublico(ItemStack st) {
        return tipoGenero(st);
    }

    /** Nombre fijo (temperamentos): el mismo para serio y burla, con el color de su rareza. */
    public static void ponerNombreFijo(ItemStack st, String n) {
        ponerNombreFijo(st, n, COLOR[nivel(st)]);
    }

    public static void ponerNombreFijo(ItemStack st, String n, ChatFormatting color) {
        CompoundTag rz = st.getTagElement(TAG);
        if (rz != null) {
            rz.putString("serio", n);
            rz.putString("burla", n);
        }
        st.setHoverName(Component.literal(n).withStyle(s -> s.withColor(color).withItalic(false)));
    }

    /** Legendaria (temperamento que despierta): 3 propiedades mayores. */
    public static void hacerLegendaria(ItemStack st, RandomSource r) {
        CompoundTag rz = st.getOrCreateTagElement(TAG);
        rz.putInt("nivel", 4);
        List<String> posibles = new ArrayList<>(propsPosibles(st));
        Collections.shuffle(posibles, new Random(r.nextLong()));
        ListTag props = new ListTag();
        for (int i = 0; i < Math.min(3, posibles.size()); i++) {
            CompoundTag pp = new CompoundTag();
            pp.putString("t", posibles.get(i));
            pp.putDouble("v", VALOR.get(posibles.get(i))[1]);
            pp.putBoolean("mayor", true);
            props.add(pp);
        }
        rz.put("props", props);
    }

    /** Ligada al alma de burla: nombre de la lista «los que nunca te abandonan» (fijo: no cambia al arreglarla). */
    public static void ponerNombreAlma(ItemStack st, RandomSource r) {
        String[] tg = tipoGenero(st);
        String n = tg[0] + " Lapa";
        JsonObject o = nombres();
        if (o.has("alma")) {
            JsonObject a = o.getAsJsonObject("alma");
            JsonElement el = a.has(tg[1]) ? a.get(tg[1]) : a.get(tg[1].substring(0, 1));
            n = elegir(el, r, tg[0] + " Lapa");
        }
        n = n.replace("{tipo}", tg[0]);
        CompoundTag rz = st.getTagElement(TAG);
        if (rz != null) {
            rz.putString("serio", n);
            rz.putString("burla", n);
        }
        st.setHoverName(nombre(n, nivel(st)));
    }

    /** Arma el nombre serio y el de burla y pone el que toca. */
    private static void ponerNombres(ItemStack st, RandomSource r) {
        CompoundTag rz = st.getTagElement(TAG);
        if (rz == null) return;
        JsonObject o = nombres();
        int niv = rz.getInt("nivel");
        ListTag props = rz.getList("props", Tag.TAG_COMPOUND);
        String p1 = props.isEmpty() ? "desgaste" : props.getCompound(0).getString("t");
        String p2 = props.size() > 1 ? props.getCompound(1).getString("t") : p1;
        String clave = tipoClave(st);
        String tipo = st.getItem().getDescription().getString();
        String g = "m";
        if (o.has("tipos") && o.getAsJsonObject("tipos").has(clave)) {
            JsonArray a = o.getAsJsonObject("tipos").getAsJsonArray(clave);
            tipo = a.get(0).getAsString();
            g = a.get(1).getAsString();
        }
        String mat = material(st);
        String matNom = o.has("materiales") && o.getAsJsonObject("materiales").has(mat)
                ? o.getAsJsonObject("materiales").get(mat).getAsString() : cap(mat);
        String art = o.has("articulos") && o.getAsJsonObject("articulos").has(g) ? o.getAsJsonObject("articulos").get(g).getAsString() : "el";
        String adj1 = genero(o, "adjetivos", p1, g, r, "Especial");
        String adj2 = genero(o, "adjetivos", p2, g, r, adj1);
        String def = defecto(st);
        String burla = genero(o, "burlas", def, g, r, "Chafa");
        String raiz = o.has("raices") ? elegir(o.getAsJsonObject("raices").get(p1), r, tipo) : tipo;
        String deMat = matNom.isEmpty() ? "" : " de " + matNom;
        String serio, malo;
        switch (niv) {
            case 1 -> {
                serio = tipo + " " + adj1;
                malo = tipo + " " + burla;
            }
            case 2 -> {
                serio = tipo + " " + adj1 + deMat;
                malo = def.equals("improvisado") && o.has("palitos")
                        ? serio + " " + o.get("palitos").getAsString() : serio + ", " + art + " " + burla;
            }
            default -> {
                serio = raiz + ", " + art + " " + adj2;
                malo = raiz + ", " + art + " " + burla;
            }
        }
        rz.putString("serio", serio);
        rz.putString("burla", malo);
        st.setHoverName(nombre(esMala(st) ? malo : serio, niv));
    }

    /** Tras arreglar o estropear (re-amarrar, zafarse, cambiar mango): pone el nombre serio o el de burla, si no lo renombraron. */
    public static void actualizarNombre(ItemStack st) {
        CompoundTag rz = st.getTagElement(TAG);
        if (rz == null || !st.hasCustomHoverName()) return;
        String actual = st.getHoverName().getString(), serio = rz.getString("serio"), burla = rz.getString("burla");
        if (!actual.equals(serio) && !actual.equals(burla)) return;
        String toca = esMala(st) ? burla : serio;
        if (!toca.isEmpty() && !toca.equals(actual)) st.setHoverName(nombre(toca, nivel(st)));
    }

    private static Component nombre(String texto, int niv) {
        return Component.literal(texto).withStyle(s -> s.withColor(COLOR[niv]).withItalic(false));
    }

    // ------------------------------------------------------------------ descripción

    private static String fmt(double v) {
        String s = String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    private static String textoProp(String t, double v) {
        long pc = Math.round(v * 100);
        return switch (t) {
            case "dano" -> "+" + fmt(v) + " daño";
            case "velocidad" -> "+" + pc + " % velocidad de ataque";
            case "desgaste" -> "−" + pc + " % desgaste";
            case "minado" -> "+" + pc + " % velocidad de minado";
            case "botin" -> pc + " % de botín extra";
            case "armadura" -> "+" + fmt(v) + " armadura";
            case "empuje" -> "+" + pc + " % resistencia al empuje";
            case "caminar" -> "+" + pc + " % velocidad al caminar";
            case "tension" -> "+" + pc + " % tensión";
            case "precision" -> "+" + pc + " % precisión";
            case "cansancio" -> "−" + pc + " % cansancio";
            default -> t;
        };
    }

    /** Colorea el nombre y agrega las líneas de rareza y maestría (CalidadEvents las acomoda). */
    public static void descripcion(ItemStack st, List<Component> arriba, List<Component> abajo) {
        CompoundTag rz = st.getTagElement(TAG);
        if (rz != null) {
            int niv = nivel(st);
            MutableComponent l = st.getItem().getDescription().copy().append(" · " + NOMBRE[niv]);
            arriba.add(l.withStyle(COLOR[niv]));
            double f = fuerza(st);
            for (Tag x : rz.getList("props", Tag.TAG_COMPOUND)) {
                CompoundTag p = (CompoundTag) x;
                abajo.add(Component.literal(" " + textoProp(p.getString("t"), p.getDouble("v") * f)
                        + (p.getBoolean("mayor") ? " ★" : "")).withStyle(ChatFormatting.BLUE));
            }
            if (f < 1) abajo.add(Component.literal(NOMBRE[niv] + " — materiales deficientes (propiedades al " + Math.round(f * 100) + " %)")
                    .withStyle(ChatFormatting.RED));
        }
        CompoundTag tag = st.getTag();
        CompoundTag tp = st.getTagElement(Temperamentos.TAG);
        if (tp != null && "leyenda".equals(tp.getString("t"))) {
            String rs = tp.getString("rasgo");
            abajo.add(Component.literal("Rasgo: " + Leyenda.textoRasgo(rs))
                    .withStyle(ChatFormatting.GOLD));
        }
        if (tag != null && tag.contains(Leyenda.OBRA))
            abajo.add(Component.literal("Obra de la leyenda " + tag.getString(Leyenda.OBRA)).withStyle(ChatFormatting.GOLD));
        else if (tag != null && tag.contains(MAESTRO))
            abajo.add(Component.literal("Hecho por un maestro: " + tag.getString(MAESTRO)).withStyle(ChatFormatting.GOLD));
    }

    public static ChatFormatting color(ItemStack st) {
        return st.getTagElement(TAG) == null ? null : COLOR[nivel(st)];
    }

    private Rareza() {}
}
