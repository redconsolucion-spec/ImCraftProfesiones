package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.world.WorldServices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SuspiciousStewItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * 5.3: la comida se echa a perder (fresca → pasada → echada a perder), con cualquier mod de comida.
 * <p>
 * NBT {@code imcraft_com}: {@code c} = creación «normalizada» (gameTime, redondeada a {@link #CUBETA} para que se apile),
 * {@code v} = vida en ticks a ritmo normal, {@code m} = ritmo actual (falta = 1), {@code s} = dónde está
 * (falta = ambiente), {@code d} = veces que se ha descongelado, {@code n} = nutrientes perdidos por sus ingredientes
 * (platillos), {@code r} = riesgo escondido de intoxicar por ingredientes pasados (platillos), {@code u} = última revisión dentro de un refri/congelador.
 * Edad = (ahora − c) × m; se echa a perder cuando edad ≥ v. Al cambiar de lugar se recalcula {@code c} con el nuevo ritmo.
 * Todo es perezoso: se revisa en el inventario (cada 2 s) y en los contenedores al abrirlos y cerrarlos.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Comida {

    public static final String TAG = "imcraft_com";
    public static final byte AMBIENTE = 0, REFRI = 1, CONGELADOR = 2, HIELERA = 3, FRIO = 4;
    private static final long CUBETA = 1200;
    private static final String VISTO = "imcraftprof_comida_vista";

    private static final Pattern CRUDO = Pattern.compile("(^|_)(raw|crud[oa]s?)(_|$)");
    private static final Pattern PESCADO = Pattern.compile("(fish|cod|salmon|tuna|shrimp|prawn|squid|crab|clam|oyster|mussel|(^|_)eel|trout|(^|_)bass|carp(_|$)|calamari|fillet|sashimi|sushi|pescado|camaron)");
    private static final Pattern CARNE = Pattern.compile("(beef|pork|mutton|lamb|chicken|rabbit|meat|steak|bacon|(^|_)ham(_|$)|sausage|venison|(^|_)chop|(^|_)ribs?(_|$)|loin|liver|(^|_)heart(_|$)|brisket|tongue|kidney|tripe|giblet|carne|goat|duck|turkey|patty|veal|cutlet|drumstick|(^|_)wings?(_|$)|breast|thigh|shank|flank|sirloin|kebab|(^|_)legs?(_|$)|blood|intestin|lung|stomach|mince|belly|shoulder|chunk|hoglin|organ)");
    private static final Pattern GUISO = Pattern.compile("(stew|soup|chili|curry|salad|pasta|noodle|risotto|porridge|sopa|guiso|caldo|ratatouille|goulash|(^|_)rice|platter|plate|_bowl|feast|casserole|omelet|(^|_)eggs?(_|$))");
    private static final Pattern PAN = Pattern.compile("(bread|(^|_)buns?(_|$)|toast|(^|_)pie(_|$)|cake|muffin|pancake|waffle|tortilla|pizza|sandwich|burger|wrap|dumpling|empanada|bagel|croissant|(^|_)rolls?(_|$)|baguette)");
    private static final Pattern DULCE = Pattern.compile("(cookie|biscuit|candy|chocolate|cracker|(^|_)jam(_|$)|jelly|syrup|honey|caramel|fudge|sweet|dulce|marshmallow|gumm|lollipop|sugar)");
    private static final Pattern FRUTA = Pattern.compile("(apple|berry|berries|melon|fruit|cherry|grape|orange|lemon|(^|_)lime|banana|peach|(^|_)pear(_|$)|plum|mango|coconut|pineapple|kiwi|(^|_)fig(_|$)|apricot|avocado|citrus|pomegranate|papaya|fruta)");
    private static final Pattern VERDURA = Pattern.compile("(carrot|potato|beet|cabbage|tomato|onion|pumpkin|corn|lettuce|pepper|cucumber|garlic|bean|(^|_)peas?(_|$)|squash|eggplant|radish|turnip|leek|celery|spinach|broccoli|cauliflower|kelp|mushroom|hongo|verdura|(^|_)papa|zanahoria)");

    private static final net.minecraft.tags.TagKey<Item> FRUTAS = ItemTags.create(new ResourceLocation("forge", "fruits"));
    private static final net.minecraft.tags.TagKey<Item> CARNE_CRUDA = ItemTags.create(new ResourceLocation("forge", "raw_meat"));
    private static final net.minecraft.tags.TagKey<Item> PESCADO_CRUDO = ItemTags.create(new ResourceLocation("forge", "raw_fishes"));
    private static final net.minecraft.tags.TagKey<Item> VERDURAS = ItemTags.create(new ResourceLocation("forge", "vegetables"));

    private record Info(int vida, boolean carne, String grupo) {}

    private static final Map<Item, Info> INFO = new ConcurrentHashMap<>();
    private static final Map<Block, Byte> BLOQUES = new ConcurrentHashMap<>();
    private static final Map<String, Pattern> PATRONES = new ConcurrentHashMap<>();
    private static volatile KitConfig.Ajustes cacheDe;

    /** Último clic a un bloque (para saber qué contenedor se abrió) y contenedor abierto por jugador. */
    private static final Map<UUID, long[]> CLIC = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ABIERTO = new ConcurrentHashMap<>();

    public static boolean activa() {
        return KitConfig.settings().comida_se_echa_a_perder;
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 0 || !activa()) return;
        ServerLevel lvl = p.serverLevel();
        List<ItemStack> sobras = new ArrayList<>();
        int podridas = revisarTodo(lvl, p.getInventory(), AMBIENTE, false, false, sobras);
        juntar(p.getInventory());
        for (ItemStack s : sobras) if (!p.getInventory().add(s)) p.drop(s, false);
        if (podridas > 0) p.displayClientMessage(Component.literal("Algo de tu comida se echó a perder.").withStyle(ChatFormatting.GOLD), true);
    }

    @SubscribeEvent
    public static void onClic(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide()) return;
        CLIC.put(e.getEntity().getUUID(), new long[]{e.getPos().asLong(), e.getLevel().getGameTime()});
        if (e.getLevel() instanceof ServerLevel sl && esOlla(sl.getBlockEntity(e.getPos()))) anotarOlla(sl, e.getPos());
    }

    @SubscribeEvent
    public static void onAbrir(PlayerContainerEvent.Open e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activa() || e.getContainer() == p.inventoryMenu) return;
        long[] c = CLIC.remove(p.getUUID());
        if (c == null || p.level().getGameTime() - c[1] > 2) return;
        ABIERTO.put(p.getUUID(), c[0]);
        procesar(p.serverLevel(), BlockPos.of(c[0]));
    }

    @SubscribeEvent
    public static void onCerrar(PlayerContainerEvent.Close e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Long pos = ABIERTO.remove(p.getUUID());
        if (pos != null && activa()) procesar(p.serverLevel(), BlockPos.of(pos));
    }

    @SubscribeEvent
    public static void onSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        CLIC.remove(e.getEntity().getUUID());
        ABIERTO.remove(e.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ 5.8: enlatar

    /**
     * Congela la edad de la comida (al enlatarla): guarda qué parte de su vida ya pasó en {@code fz} y quita la fecha.
     * {@code peor} = la peor fracción entre las piezas que se juntaron (-1 = usar la de esta pila).
     */
    public static void congelar(ItemStack st, long ahora, double peor) {
        double f = Math.max(peor, fraccion(st, ahora));
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || f < 0 || t.getInt("v") <= 0) return;
        t.putDouble("fz", Math.round(Math.min(f, 0.999) * 100) / 100.0);
        for (String k : new String[]{"c", "u", "s", "m", "rc"}) t.remove(k);
    }

    // ------------------------------------------------------------------ 5.6: salar, desalar y secar

    public static boolean salada(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.getBoolean("sa");
    }

    public static boolean ahumada(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && (t.getBoolean("ah") || t.getBoolean("qm"));
    }

    /** Pone una bandera (sa salada, se seca, ah ahumada, qm quemada) y pide volver a calcular. */
    public static void marcar(ItemStack st, String bandera) {
        CompoundTag t = st.getOrCreateTagElement(TAG);
        t.putBoolean(bandera, true);
        t.putBoolean("rc", true);
    }

    /** Revisa ya (aplica banderas pendientes); devuelve la pila o lo que la reemplaza si se echó a perder. */
    public static ItemStack revisarYa(ServerLevel lvl, ItemStack st, List<ItemStack> sobras) {
        return revisar(lvl, st, AMBIENTE, -1, false, sobras);
    }

    public static boolean seca(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.getBoolean("se");
    }

    /** Carne o pescado (sin necesitar el mundo, para las recetas). */
    public static boolean esCarneOPescado(ItemStack st) {
        if (!st.isEdible()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String path = id == null ? "" : id.getPath();
        if (path.contains("rotten")) return false;
        FoodProperties fp = st.getFoodProperties(null);
        return st.is(ItemTags.FISHES) || PESCADO.matcher(path).find() || (fp != null && fp.isMeat()) || CARNE.matcher(path).find();
    }

    /** Marca la comida como salada (o le quita la sal); el ritmo se vuelve a calcular en la siguiente revisión. */
    public static void marcarSal(ItemStack st, boolean salar) {
        CompoundTag t = st.getOrCreateTagElement(TAG);
        if (salar) t.putBoolean("sa", true);
        else t.remove("sa");
        t.putBoolean("rc", true);
    }

    /** Seca la comida ya (secadero): devuelve la misma pila o lo que la reemplaza si ya estaba echada a perder. */
    public static ItemStack secar(ServerLevel lvl, ItemStack st, List<ItemStack> sobras) {
        ItemStack antes = revisar(lvl, st, AMBIENTE, -1, false, sobras);
        if (antes != st || !st.isEdible()) return antes;
        CompoundTag t = st.getOrCreateTagElement(TAG);
        t.putBoolean("se", true);
        t.putBoolean("rc", true);
        return revisar(lvl, st, AMBIENTE, -1, false, sobras);
    }

    /** ¿Se puede poner a secar? (comida que se echa a perder y que no está seca ya). */
    public static boolean secable(ServerLevel lvl, ItemStack st) {
        return st.isEdible() && !seca(st) && (st.getTagElement(TAG) != null || info(lvl, st).vida > 0);
    }

    /**
     * 5.16.2: a dónde la manda el reparto de la red de tubos: 0 normal, 1 refri, 2 congelador. Primero las listas de los
     * ajustes ({@code reparto_normal}, {@code reparto_congelador}, {@code reparto_refri}); luego: lo que no es comida, lo
     * salado, seco o ahumado y lo que no se echa a perder → normal; carne y pescado crudos → congelador; lo demás → refri.
     */
    public static byte reparto(ServerLevel lvl, ItemStack st) {
        KitConfig.Ajustes a = KitConfig.settings();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String full = id == null ? "" : id.toString(), path = id == null ? "" : id.getPath();
        if (enLista(a.reparto_normal, st, full)) return 0;
        if (enLista(a.reparto_congelador, st, full)) return 2;
        if (enLista(a.reparto_refri, st, full)) return 1;
        if (!st.isEdible() || salada(st) || seca(st) || ahumada(st) || path.contains("rotten")) return 0;
        Info i = info(lvl, st);
        if (i.vida <= 0) return 0;
        if (i.carne) {
            boolean crudo = CRUDO.matcher(path).find() || st.is(CARNE_CRUDA) || st.is(PESCADO_CRUDO) || seCocina(lvl, st);
            return crudo ? (byte) 2 : (byte) 1;
        }
        return 1;
    }

    private static boolean enLista(List<String> l, ItemStack st, String full) {
        if (l == null) return false;
        for (String pat : l) {
            if (pat == null || pat.isBlank()) continue;
            pat = pat.trim();
            if (pat.startsWith("#") ? st.is(ItemTags.create(new ResourceLocation(pat.substring(1)))) : coincide(full, pat)) return true;
        }
        return false;
    }

    /** Grupo de la comida (carne, pescado, guiso, pan, dulce, fruta, verdura, otro), para las calorías y macros del peso. */
    public static String grupo(ServerLevel lvl, ItemStack st) {
        return info(lvl, st).grupo;
    }

    /** Qué parte de lo que llena se pierde por estar pasada o descongelada (sin efectos). */
    public static double penalizacion(ItemStack st, long ahora) {
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || !activa()) return 0;
        KitConfig.Ajustes a = KitConfig.settings();
        double f = fraccion(st, ahora);
        boolean pasada = f >= a.comida_pasada_desde;
        return Math.min(0.9, Math.max(0, t.getByte("d") - 1) * a.comida_descongelada_llena_menos + t.getDouble("n")
                + (pasada ? a.comida_pasada_llena_menos : 0) + (t.getBoolean("qm") ? 0.4 : 0));
    }

    /** Comer: lo pasado llena menos y puede intoxicar; lo descongelado perdió nutrientes. */
    @SubscribeEvent
    public static void onComer(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activa()) return;
        ItemStack st = e.getItem();
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || !st.isEdible()) return;
        KitConfig.Ajustes a = KitConfig.settings();
        if (t.getBoolean("sa")) {
            net.minecraft.world.effect.MobEffect sed = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("toughasnails", "thirst"));
            if (sed != null) p.addEffect(new MobEffectInstance(sed, 600, 0));
            p.displayClientMessage(Component.literal("Está muy salado: te da sed.").withStyle(ChatFormatting.GOLD), true);
        }
        double f = fraccion(st, p.level().getGameTime());
        if (f < 0) return;
        boolean pasada = f >= a.comida_pasada_desde;
        // la primera descongelada no quita nada; desde la segunda, cada una le quita nutrientes
        double pen = penalizacion(st, p.level().getGameTime());
        FoodProperties fp = st.getFoodProperties(p);
        if (fp != null && pen > 0) {
            FoodData fd = p.getFoodData();
            fd.setFoodLevel(Math.max(0, fd.getFoodLevel() - (int) Math.round(fp.getNutrition() * pen)));
            fd.setSaturation((float) Math.max(0, fd.getSaturationLevel() - fp.getNutrition() * fp.getSaturationModifier() * 2F * pen));
        }
        double prob = a.comida_pasada_intoxicacion * ((pasada ? (f >= 1 ? 2.5 : 1) : 0) + t.getDouble("r"));
        // rasgos: estómago de hierro no se intoxica con comida pasada; estómago débil, el doble de riesgo
        com.imcraft.profesiones.data.Stats ps = PlayerData.stats(p);
        if (ps.has(com.imcraft.profesiones.data.Stats.Flag.IRON_GUT)) prob = 0;
        else if (ps.has(com.imcraft.profesiones.data.Stats.Flag.WEAK_STOMACH)) prob *= 2;
        if (prob <= 0) {
            if (pasada) p.displayClientMessage(Component.literal("Sabía raro, pero tu estómago aguanta todo.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (p.getRandom().nextDouble() < prob) {
            Salud.sumar(p, "intoxicacion", f >= 1 ? 2 : 1, true);
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 0));
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0, false, false, true));
            p.displayClientMessage(Component.literal("Algo no te cayó bien: la comida estaba pasada.").withStyle(ChatFormatting.RED), true);
        } else if (pasada) {
            p.displayClientMessage(Component.literal("Sabía raro: estaba pasada.").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /**
     * Horno y fogata (un ingrediente): lo que sale hereda lo pasado y las veces descongelado del peor ingrediente.
     * Si la salida ya traía fecha (pila del horno que crece), se queda la peor de las dos.
     */
    public static void heredar(ServerLevel lvl, ItemStack out, List<ItemStack> fuentes) {
        if (!activa() || out.isEmpty() || !out.isEdible()) return;
        long ahora = lvl.getGameTime();
        double f = 0;
        int d = 0;
        for (ItemStack in : fuentes) {
            CompoundTag ti = in.getTagElement(TAG);
            if (ti == null) continue;
            f = Math.max(f, fraccion(in, ahora));
            d = Math.max(d, ti.getByte("d"));
        }
        CompoundTag t = out.getTagElement(TAG);
        if (t != null) {
            f = Math.max(f, Math.max(0, fraccion(out, ahora)));
            d = Math.max(d, t.getByte("d"));
        }
        if (f <= 0 && d == 0) return;
        Info in = info(lvl, out);
        if (in.vida <= 0) return;
        t = out.getOrCreateTagElement(TAG);
        t.putInt("v", in.vida);
        guardar(t, ahora, Math.min(f, 0.999) * in.vida, AMBIENTE, ritmo(AMBIENTE, d), d);
    }

    /**
     * Platillos (varios ingredientes): lo pasado es el promedio de sus ingredientes de comida (lo que no es comida no cuenta);
     * los nutrientes perdidos por descongelar también se promedian ({@code n}); y cada ingrediente que ya estaba pasado
     * deja un riesgo escondido de intoxicar según cuánto ocupa ({@code r}: 1 por pasado, 2.5 por echado a perder, entre el total).
     */
    public static void heredarPlatillo(ServerLevel lvl, ItemStack out, List<ItemStack> fuentes) {
        if (!activa() || out.isEmpty() || !out.isEdible()) return;
        KitConfig.Ajustes a = KitConfig.settings();
        long ahora = lvl.getGameTime();
        double sf = 0, sn = 0, sr = 0;
        int cuantos = 0;
        for (ItemStack in : fuentes) {
            if (in.isEmpty() || !in.isEdible()) continue;
            CompoundTag ti = in.getTagElement(TAG);
            if (ti == null && info(lvl, in).vida <= 0) continue;
            cuantos++;
            if (ti == null) continue;
            double f = Math.max(0, fraccion(in, ahora));
            sf += Math.min(1, f);
            sn += Math.max(0, ti.getByte("d") - 1) * a.comida_descongelada_llena_menos + ti.getDouble("n");
            sr += (f >= 1 ? 2.5 : f >= a.comida_pasada_desde ? 1 : 0) + ti.getDouble("r");
        }
        if (cuantos == 0 || (sf <= 0 && sn <= 0 && sr <= 0)) return;
        Info in = info(lvl, out);
        if (in.vida <= 0) return;
        double f = sf / cuantos, n = sn / cuantos, rr = sr / cuantos;
        CompoundTag t = out.getTagElement(TAG);
        if (t != null) {
            // la pila ya traía porciones (olla): se queda lo peor de las dos
            f = Math.max(f, Math.max(0, fraccion(out, ahora)));
            n = Math.max(n, t.getDouble("n"));
            rr = Math.max(rr, t.getDouble("r"));
        }
        t = out.getOrCreateTagElement(TAG);
        t.putInt("v", in.vida);
        guardar(t, ahora, Math.min(f, 0.999) * in.vida, AMBIENTE, 1.0, 0);
        if (n > 0) t.putDouble("n", Math.round(n * 100) / 100.0);
        if (rr > 0) t.putDouble("r", Math.round(rr * 100) / 100.0);
    }

    /** Mesa de trabajo (y cualquier menú con cuadrícula de fabricar): hereda de los ingredientes, que aún están puestos. */
    public static void alFabricar(ItemStack st, ServerPlayer p) {
        if (!activa() || !st.isEdible() || p.containerMenu == null) return;
        List<ItemStack> fuentes = new ArrayList<>();
        for (net.minecraft.world.inventory.Slot s : p.containerMenu.slots)
            if (s.container instanceof net.minecraft.world.inventory.CraftingContainer && s.hasItem()) fuentes.add(s.getItem());
        if (!fuentes.isEmpty()) heredarPlatillo(p.serverLevel(), st, fuentes);
    }

    // ------------------------------------------------------------------ Farmer's Delight y otros (sin depender del mod)

    /** Bloques de otros mods que cocinan o cortan y sueltan el resultado como ítem (tabla de cortar, estufa, sartén). */
    private static final Pattern ES_COCINA = Pattern.compile("(CuttingBoard|Stove|Skillet|Grill|Griddle)BlockEntity");
    private static final Map<Class<?>, java.lang.reflect.Method> METODO = new ConcurrentHashMap<>();
    private static final java.lang.reflect.Method NINGUNO;
    static {
        try {
            NINGUNO = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Lo que guarda un bloque de otro mod, por reflexión: getStoredItem / getStoredStack / getInventory / getItems. */
    private static List<ItemStack> contenido(BlockEntity be) {
        java.lang.reflect.Method m = METODO.computeIfAbsent(be.getClass(), k -> {
            for (String n : List.of("getStoredItem", "getStoredStack", "getInventory", "getItems")) {
                try {
                    java.lang.reflect.Method x = k.getMethod(n);
                    if (x.getParameterCount() == 0) return x;
                } catch (Exception ignored) {
                }
            }
            return NINGUNO;
        });
        List<ItemStack> out = new ArrayList<>();
        if (m == NINGUNO) return out;
        try {
            Object o = m.invoke(be);
            if (o instanceof ItemStack st) out.add(st);
            else if (o instanceof net.minecraftforge.items.IItemHandler h) for (int i = 0; i < h.getSlots(); i++) out.add(h.getStackInSlot(i));
            else if (o instanceof List<?> l) for (Object x : l) if (x instanceof ItemStack st) out.add(st);
        } catch (Exception ignored) {
        }
        return out;
    }

    /**
     * Olla de Farmer's Delight: casillas 0-5 ingredientes, 6 el platillo y 8 la salida (`CookingPotBlockEntity.getInventory()`).
     * Se fotografía al empezar el tick del servidor y se compara al terminar (los bloques cocinan en medio):
     * si creció el platillo, hereda de lo que se gastó.
     */
    private static final Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, java.util.Set<BlockPos>> OLLAS = new ConcurrentHashMap<>();
    private record Foto(ServerLevel lvl, BlockPos pos, ItemStack[] ingredientes, int platillo, int salida) {}
    private static final List<Foto> FOTOS = new ArrayList<>();
    private static final int OLLA_INGREDIENTES = 6, OLLA_PLATILLO = 6, OLLA_SALIDA = 8;

    private static boolean esOlla(BlockEntity be) {
        return be != null && be.getClass().getSimpleName().equals("CookingPotBlockEntity");
    }

    private static void anotarOlla(ServerLevel lvl, BlockPos pos) {
        OLLAS.computeIfAbsent(lvl.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    @Nullable
    private static net.minecraftforge.items.IItemHandler inventarioOlla(BlockEntity be) {
        try {
            Object o = be.getClass().getMethod("getInventory").invoke(be);
            if (o instanceof net.minecraftforge.items.IItemHandler h && h.getSlots() > OLLA_SALIDA) return h;
        } catch (Exception ignored) {
        }
        return null;
    }

    @SubscribeEvent
    public static void onChunk(net.minecraftforge.event.level.ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk lc)) return;
        for (BlockEntity be : lc.getBlockEntities().values()) if (esOlla(be)) anotarOlla(sl, be.getBlockPos());
    }

    @SubscribeEvent
    public static void onServidor(TickEvent.ServerTickEvent e) {
        if (OLLAS.isEmpty() || !activa()) return;
        if (e.phase == TickEvent.Phase.START) {
            FOTOS.clear();
            for (ServerLevel lvl : e.getServer().getAllLevels()) {
                java.util.Set<BlockPos> ps = OLLAS.get(lvl.dimension());
                if (ps == null || ps.isEmpty()) continue;
                for (java.util.Iterator<BlockPos> it = ps.iterator(); it.hasNext(); ) {
                    BlockPos pos = it.next();
                    if (!lvl.isLoaded(pos)) continue;
                    BlockEntity be = lvl.getBlockEntity(pos);
                    net.minecraftforge.items.IItemHandler h = esOlla(be) ? inventarioOlla(be) : null;
                    if (h == null) {
                        it.remove();
                        continue;
                    }
                    ItemStack[] ing = new ItemStack[OLLA_INGREDIENTES];
                    boolean hay = false;
                    for (int i = 0; i < OLLA_INGREDIENTES; i++) {
                        ing[i] = h.getStackInSlot(i).copy();
                        hay |= !ing[i].isEmpty();
                    }
                    if (hay) FOTOS.add(new Foto(lvl, pos, ing, h.getStackInSlot(OLLA_PLATILLO).getCount(), h.getStackInSlot(OLLA_SALIDA).getCount()));
                }
            }
        } else {
            for (Foto f : FOTOS) {
                    ServerLevel lvl = f.lvl();
                    BlockEntity be = lvl.getBlockEntity(f.pos());
                    net.minecraftforge.items.IItemHandler h = esOlla(be) ? inventarioOlla(be) : null;
                    if (h == null) continue;
                    // el platillo crece en su casilla; si había tazones, la olla lo pasa a la salida en el mismo tick
                    ItemStack platillo = h.getStackInSlot(OLLA_PLATILLO);
                    if (platillo.isEmpty() || platillo.getCount() <= f.platillo()) {
                        platillo = h.getStackInSlot(OLLA_SALIDA);
                        if (platillo.isEmpty() || platillo.getCount() <= f.salida()) continue;
                    }
                    List<ItemStack> gastado = new ArrayList<>();
                    for (int i = 0; i < OLLA_INGREDIENTES; i++) {
                        int antes = f.ingredientes()[i].getCount(), ahora = h.getStackInSlot(i).getCount();
                        if (h.getStackInSlot(i).isEmpty() || !ItemStack.isSameItem(h.getStackInSlot(i), f.ingredientes()[i])) ahora = 0;
                        if (ahora < antes) gastado.add(f.ingredientes()[i].copyWithCount(1));
                    }
                    if (!gastado.isEmpty()) {
                        heredarPlatillo(lvl, platillo, gastado);
                        be.setChanged();
                    }
            }
            FOTOS.clear();
        }
    }

    /** Fogata (y tabla, estufa o sartén de otros mods): lo cocido cae como ítem junto a ella; mientras cae, lo crudo sigue ahí. */
    @SubscribeEvent
    public static void onEntidad(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity ie) || !activa()) return;
        ItemStack out = ie.getItem();
        if (!out.isEdible()) return;
        List<ItemStack> fuentes = new ArrayList<>();
        for (BlockPos q : List.of(ie.blockPosition(), ie.blockPosition().below())) {
            BlockEntity be = sl.getBlockEntity(q);
            if (be instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity cf) {
                for (ItemStack x : cf.getItems()) if (!x.isEmpty()) fuentes.add(x);
            } else if (be != null && ES_COCINA.matcher(be.getClass().getSimpleName()).find()) {
                fuentes.addAll(contenido(be));
            }
            if (!fuentes.isEmpty()) break;
        }
        fuentes.removeIf(x -> x.isEmpty() || !x.isEdible());
        if (fuentes.isEmpty()) return;
        heredar(sl, out, fuentes);
        ie.setItem(out);
    }

    // ------------------------------------------------------------------ contenedores

    /** Revisa el contenedor en {@code pos} (y la otra mitad de un cofre doble) según qué tan frío es. */
    private static void procesar(ServerLevel lvl, BlockPos pos) {
        BlockState st = lvl.getBlockState(pos);
        List<BlockPos> ps = new ArrayList<>(List.of(pos));
        if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            ps.add(pos.relative(ChestBlock.getConnectedDirection(st)));
        for (BlockPos q : ps) {
            BlockEntity be = lvl.getBlockEntity(q);
            if (!(be instanceof Container c)) continue;
            byte tipo = tipoBloque(lvl.getBlockState(q).getBlock());
            byte ambiente = esFrio(lvl, q) ? FRIO : AMBIENTE;
            byte nuevo = tipo == AMBIENTE ? ambiente : tipo;
            boolean sinLuz = (tipo == REFRI || tipo == CONGELADOR)   // 5.15.0: el refri se cuenta en la red
                    && !RedElectrica.usarMueble(lvl, q, lvl.getBlockState(q), true);
            if (sinLuz) nuevo = ambiente;
            boolean primera = !be.getPersistentData().getBoolean(VISTO);
            List<ItemStack> sobras = new ArrayList<>();
            int n = revisarTodo(lvl, c, nuevo, sinLuz, primera, sobras);
            juntar(c);
            for (ItemStack s : sobras) {
                for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) {
                    if (c.getItem(i).isEmpty()) {
                        c.setItem(i, s);
                        s = ItemStack.EMPTY;
                    }
                }
                if (!s.isEmpty()) Block.popResource(lvl, q, s);
            }
            if (primera) be.getPersistentData().putBoolean(VISTO, true);
            if (n >= 0) be.setChanged();
        }
    }

    /** Revisa cada casilla; devuelve cuántas se echaron a perder. */
    /** 5.13.1: la comida dentro de una mochila (la térmica es como hielera). Devuelve cuántas se echaron a perder. */
    public static int revisarMochila(ServerLevel lvl, com.imcraft.profesiones.mochila.MochilaInventario inv, boolean termica,
                                     List<ItemStack> sobras) {
        if (!activa()) return 0;
        int podridas = 0;
        boolean comida = false;
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack it = inv.getStackInSlot(i);
            if (it.isEmpty() || !it.isEdible()) continue;
            comida = true;
            boolean frio = termica || inv.tipo(i) == com.imcraft.profesiones.data.Mochilas.Esp.TERMICA; // 5.13.4: bolsa térmica
            ItemStack r = revisar(lvl, it, frio ? HIELERA : AMBIENTE, -1, false, sobras);
            if (r != it) {
                inv.setStackInSlot(i, r);
                podridas++;
            }
        }
        if (comida) inv.guardar();
        return podridas;
    }

    /**
     * 5.14.5: comida guardada en los contenedores del almacenamiento. {@code nuevo} = dónde está ahora (ambiente, refri o
     * congelador), {@code corte} ≥ 0 = la cámara se quedó sin luz desde entonces, {@code extra} = ticks de más que envejece
     * (contenedor en mal estado). Devuelve la misma pila (con el NBT al día) o la que la reemplaza si se echó a perder.
     */
    public static ItemStack revisarGuardada(ServerLevel lvl, ItemStack st, byte nuevo, long corte, double extra, List<ItemStack> sobras) {
        if (!activa() || st.isEmpty() || !st.isEdible()) return st;
        ItemStack r = revisar(lvl, st, nuevo, corte, false, sobras);
        if (r != st || extra < 1) return r;
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || t.getInt("v") <= 0) return st;
        t.putLong("c", t.getLong("c") - (long) extra);
        double m = t.contains("m") ? t.getDouble("m") : 1.0;
        if ((lvl.getGameTime() - t.getLong("c")) * m >= t.getInt("v")) return podrir(lvl, st, sobras);
        return st;
    }

    private static int revisarTodo(ServerLevel lvl, Container c, byte nuevo, boolean sinLuz, boolean botin, List<ItemStack> sobras) {
        int podridas = 0;
        long corte = sinLuz ? WorldServices.powerOutSince(lvl) : -1;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack it = c.getItem(i);
            if (it.isEmpty()) continue;
            ItemStack r = revisar(lvl, it, nuevo, corte, botin, sobras);
            if (r != it) {
                c.setItem(i, r);
                podridas++;
            }
        }
        return podridas;
    }

    /**
     * Pone o pone al día el NBT de una comida. Devuelve la misma pila o, si ya se echó a perder, la que la reemplaza.
     * {@code corte} ≥ 0: el refri o congelador se quedó sin luz desde ese momento (o desde la última revisión, lo más tarde).
     */
    private static ItemStack revisar(ServerLevel lvl, ItemStack st, byte nuevo, long corte, boolean botin, List<ItemStack> sobras) {
        if (st.isEmpty() || !st.isEdible()) return st;
        long ahora = lvl.getGameTime();
        CompoundTag t = st.getTagElement(TAG);
        if (t == null) {
            Info in = info(lvl, st);
            if (in.vida <= 0) return st;
            double edad = botin && KitConfig.settings().comida_botin_vieja ? in.vida * (0.1 + lvl.random.nextDouble() * 1.1) : 0;
            if (edad >= in.vida) return podrir(lvl, st, sobras);
            t = st.getOrCreateTagElement(TAG);
            t.putInt("v", in.vida);
            guardar(t, ahora, edad, nuevo, ritmo(nuevo, 0), 0);
            return st;
        }
        if (t.contains("fz")) {
            // 5.8: salió de un frasco o lata: la edad estaba congelada; vuelve a correr desde ahora
            double fz = t.getDouble("fz");
            t.remove("fz");
            t.remove("rc");
            if (t.getInt("v") <= 0) {
                Info in = info(lvl, st);
                if (in.vida <= 0) return st;
                t.putInt("v", in.vida);
            }
            guardar(t, ahora, Math.min(fz, 0.999) * t.getInt("v"), nuevo, ritmo(nuevo, t.getByte("d")), t.getByte("d"));
            return st;
        }
        if (t.getBoolean("rc")) {
            // 5.6: se saló, desaló o secó: se vuelve a calcular con el nuevo ritmo
            t.remove("rc");
            if (t.getInt("v") <= 0) {
                Info in = info(lvl, st);
                if (in.vida <= 0) return st;
                t.putInt("v", in.vida);
            }
            double mv = t.contains("m") ? t.getDouble("m") : 1.0;
            long cv = t.contains("c") ? t.getLong("c") : ahora;
            double edadv = Math.max(0, (ahora - cv) * mv);
            if (edadv >= t.getInt("v")) return podrir(lvl, st, sobras);
            guardar(t, ahora, edadv, nuevo, ritmo(nuevo, t.getByte("d")), t.getByte("d"));
            return st;
        }
        int v = t.getInt("v");
        if (v <= 0) return st;
        byte s0 = t.getByte("s");
        int d = t.getByte("d");
        double m0 = t.contains("m") ? t.getDouble("m") : 1.0;
        long c = t.getLong("c");
        if (s0 == nuevo) {
            if ((ahora - c) * m0 >= v) return podrir(lvl, st, sobras);
            if (nuevo != AMBIENTE && t.getLong("u") != ahora) t.putLong("u", ahora);
            return st;
        }
        long fin = ahora;
        if (corte >= 0 && (s0 == REFRI || s0 == CONGELADOR)) fin = Math.max(corte, t.getLong("u"));
        fin = Math.max(c, Math.min(ahora, fin));
        int d2 = Math.min(100, d + (s0 == CONGELADOR && nuevo != CONGELADOR ? 1 : 0));
        double m1 = ritmo(nuevo, d2);
        double edad = (fin - c) * m0 + (ahora - fin) * m1;
        if (edad >= v) return podrir(lvl, st, sobras);
        guardar(t, ahora, edad, nuevo, m1, d2);
        return st;
    }

    /** 5.6: salada y seca se echan a perder mucho más lento, estén donde estén. */
    private static double factor(CompoundTag t) {
        KitConfig.Ajustes a = KitConfig.settings();
        double f = 1;
        if (t.getBoolean("sa")) f *= a.comida_ritmo_salada;
        if (t.getBoolean("se")) f *= a.comida_ritmo_seca;
        if (t.getBoolean("ah")) f *= a.comida_ritmo_ahumada;
        return Math.max(1e-4, f);
    }

    private static void guardar(CompoundTag t, long ahora, double edad, byte s, double mBase, int d) {
        double m = Math.max(1e-5, mBase * factor(t));
        long c = ahora - (long) Math.ceil(edad / m);
        t.putLong("c", Math.floorDiv(c, CUBETA) * CUBETA);
        if (s != AMBIENTE) {
            t.putByte("s", s);
            t.putLong("u", ahora);
        } else {
            t.remove("s");
            t.remove("u");
        }
        if (m != 1.0) t.putDouble("m", m);
        else t.remove("m");
        if (d > 0) t.putByte("d", (byte) d);
        else t.remove("d");
    }

    private static ItemStack podrir(ServerLevel lvl, ItemStack st, List<ItemStack> sobras) {
        Info in = info(lvl, st);
        int n = st.getCount();
        ItemStack resto = st.hasCraftingRemainingItem() ? st.getCraftingRemainingItem()
                : (st.getItem() instanceof BowlFoodItem || st.getItem() instanceof SuspiciousStewItem) ? new ItemStack(Items.BOWL) : ItemStack.EMPTY;
        if (!resto.isEmpty() && !resto.is(st.getItem())) {
            resto = resto.copy();
            resto.setCount(Math.min(resto.getMaxStackSize(), n));
            sobras.add(resto);
        }
        return new ItemStack(in.carne ? Items.ROTTEN_FLESH : ModItems.COMIDA_PODRIDA.get(), n);
    }

    /** Junta pilas de la misma comida que solo difieren en la fecha (se queda la más vieja). */
    private static void juntar(Container c) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack a = c.getItem(i);
            if (a.isEmpty() || a.getTagElement(TAG) == null || a.getCount() >= a.getMaxStackSize()) continue;
            for (int j = i + 1; j < c.getContainerSize() && a.getCount() < a.getMaxStackSize(); j++) {
                ItemStack b = c.getItem(j);
                if (b.isEmpty() || !mismos(a, b)) continue;
                int q = Math.min(b.getCount(), a.getMaxStackSize() - a.getCount());
                CompoundTag ta = a.getTagElement(TAG), tb = b.getTagElement(TAG);
                ta.putLong("c", Math.min(ta.getLong("c"), tb.getLong("c")));
                a.grow(q);
                b.shrink(q);
                if (b.isEmpty()) c.setItem(j, ItemStack.EMPTY);
                c.setChanged();
            }
        }
    }

    private static boolean mismos(ItemStack a, ItemStack b) {
        if (a.getItem() != b.getItem() || a.getTag() == null || b.getTag() == null) return false;
        CompoundTag ca = a.getTag().copy(), cb = b.getTag().copy();
        if (!ca.contains(TAG) || !cb.contains(TAG)) return false;
        for (CompoundTag x : List.of(ca.getCompound(TAG), cb.getCompound(TAG))) {
            x.remove("c");
            x.remove("u");
        }
        return ca.equals(cb);
    }

    // ------------------------------------------------------------------ clasificación

    private static void revisarCache() {
        KitConfig.Ajustes a = KitConfig.settings();
        if (cacheDe != a) {
            INFO.clear();
            BLOQUES.clear();
            cacheDe = a;
        }
    }

    private static double ritmo(byte s, int descongelada) {
        KitConfig.Ajustes a = KitConfig.settings();
        double m = switch (s) {
            case REFRI -> a.comida_ritmo_refri;
            case CONGELADOR -> a.comida_ritmo_congelador;
            case HIELERA -> a.comida_ritmo_hielera;
            case FRIO -> a.comida_ritmo_frio;
            default -> 1.0;
        };
        if (descongelada > 0 && s != CONGELADOR) m *= a.comida_ritmo_descongelada;
        return Math.max(1e-4, m);
    }

    private static boolean esFrio(ServerLevel lvl, BlockPos pos) {
        return lvl.getBiome(pos).value().getBaseTemperature() < 0.15F || pos.getY() < lvl.getSeaLevel() - 5;
    }

    private static byte tipoBloque(Block b) {
        revisarCache();
        return BLOQUES.computeIfAbsent(b, k -> {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(k);
            if (id == null) return AMBIENTE;
            String s = id.toString();
            KitConfig.Ajustes a = KitConfig.settings();
            if (algunoCoincide(s, a.comida_bloques_congelador)) return CONGELADOR;
            if (algunoCoincide(s, a.comida_bloques_refri)) return REFRI;
            if (algunoCoincide(s, a.comida_bloques_hielera)) return HIELERA;
            return AMBIENTE;
        });
    }

    private static boolean algunoCoincide(String id, List<String> patrones) {
        if (patrones == null) return false;
        for (String p : patrones) if (coincide(id, p)) return true;
        return false;
    }

    private static boolean coincide(String id, String patron) {
        try {
            return PATRONES.computeIfAbsent(patron, Pattern::compile).matcher(id).matches();
        } catch (Exception ex) {
            return false;
        }
    }

    /** 5.11: grupo de una comida solo por su id y etiquetas (sirve en el cliente: etiqueta de las latas y color de los frascos). */
    public static String grupoBasico(ItemStack st) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String path = id == null ? "" : id.getPath();
        FoodProperties fp = st.getFoodProperties(null);
        boolean pescado = st.is(ItemTags.FISHES) || PESCADO.matcher(path).find();
        boolean carne = !pescado && ((fp != null && fp.isMeat()) || CARNE.matcher(path).find());
        return pescado ? "pescado" : carne ? "carne"
                : (st.getItem() instanceof BowlFoodItem || st.getItem() instanceof SuspiciousStewItem || GUISO.matcher(path).find()) ? "guiso"
                : PAN.matcher(path).find() ? "pan" : DULCE.matcher(path).find() ? "dulce"
                : (st.is(FRUTAS) || FRUTA.matcher(path).find()) ? "fruta"
                : (st.is(VERDURAS) || VERDURA.matcher(path).find()) ? "verdura" : "otro";
    }

    private static Info info(ServerLevel lvl, ItemStack st) {
        revisarCache();
        return INFO.computeIfAbsent(st.getItem(), it -> clasificar(lvl, st));
    }

    private static Info clasificar(ServerLevel lvl, ItemStack st) {
        KitConfig.Ajustes a = KitConfig.settings();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String full = id == null ? "" : id.toString(), path = id == null ? "" : id.getPath();
        FoodProperties fp = st.getFoodProperties(null);
        boolean pescado = st.is(ItemTags.FISHES) || PESCADO.matcher(path).find();
        boolean carne = !pescado && ((fp != null && fp.isMeat()) || CARNE.matcher(path).find());
        String grupo = grupoBasico(st);
        if (a.comida_dias_excepciones != null) {
            for (String r : a.comida_dias_excepciones) {
                int k = r.lastIndexOf('=');
                if (k <= 0) continue;
                String pat = r.substring(0, k).trim();
                boolean ok = pat.startsWith("#") ? st.is(ItemTags.create(new ResourceLocation(pat.substring(1)))) : coincide(full, pat);
                if (!ok) continue;
                try {
                    return new Info((int) Math.round(Double.parseDouble(r.substring(k + 1).trim()) * com.imcraft.profesiones.server.Tiempo.dia()), pescado || carne, grupo);
                } catch (NumberFormatException ex) {
                    return new Info(0, false, grupo);
                }
            }
        }
        double dias;
        if (pescado || carne) {
            boolean crudo = CRUDO.matcher(path).find() || st.is(CARNE_CRUDA) || st.is(PESCADO_CRUDO) || seCocina(lvl, st);
            dias = pescado ? (crudo ? a.comida_dias_pescado_crudo : a.comida_dias_pescado_cocido)
                    : (crudo ? a.comida_dias_carne_cruda : a.comida_dias_carne_cocida);
        } else if (st.getItem() instanceof BowlFoodItem || st.getItem() instanceof SuspiciousStewItem || GUISO.matcher(path).find()) {
            dias = a.comida_dias_guiso;
        } else if (PAN.matcher(path).find()) {
            dias = a.comida_dias_pan;
        } else if (DULCE.matcher(path).find()) {
            dias = a.comida_dias_dulce;
        } else if (st.is(FRUTAS) || FRUTA.matcher(path).find()) {
            dias = a.comida_dias_fruta;
        } else if (st.is(VERDURAS) || VERDURA.matcher(path).find()) {
            dias = a.comida_dias_verdura;
        } else {
            dias = a.comida_dias_otro;
        }
        return new Info((int) Math.round(dias * com.imcraft.profesiones.server.Tiempo.dia()), pescado || carne, grupo);
    }

    /** ¿Se puede cocinar en el horno y sale comida? (así se sabe que está cruda, para cualquier mod). */
    private static boolean seCocina(ServerLevel lvl, ItemStack st) {
        try {
            return lvl.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(st.copyWithCount(1)), lvl)
                    .map(r -> r.getResultItem(lvl.registryAccess()).isEdible()).orElse(false);
        } catch (Exception ex) {
            return false;
        }
    }

    // ------------------------------------------------------------------ descripción (cliente)

    /** Parte de su vida que ya pasó (0 = recién hecha, 1 = echada a perder); -1 si no se echa a perder. */
    public static double fraccion(ItemStack st, long ahora) {
        CompoundTag t = st.getTagElement(TAG);
        if (t == null) return -1;
        if (t.contains("fz")) return t.getDouble("fz");
        int v = t.getInt("v");
        if (v <= 0) return -1;
        double m = t.contains("m") ? t.getDouble("m") : 1.0;
        return Math.max(0, (ahora - t.getLong("c")) * m / v);
    }

    public static void descripcion(ItemStack st, List<Component> out, long ahora) {
        double f = fraccion(st, ahora);
        if (f < 0) return;
        CompoundTag t = st.getTagElement(TAG);
        double desde = KitConfig.settings().comida_pasada_desde;
        String txt;
        ChatFormatting col;
        if (f >= 1) {
            txt = "Echada a perder";
            col = ChatFormatting.DARK_RED;
        } else if (f >= desde) {
            txt = "Pasada";
            col = ChatFormatting.GOLD;
        } else if (f >= desde * 0.6) {
            txt = "Todavía buena";
            col = ChatFormatting.YELLOW;
        } else {
            txt = "Fresca";
            col = ChatFormatting.GREEN;
        }
        String donde = switch (t.getByte("s")) {
            case REFRI -> " · en el refri";
            case CONGELADOR -> " · congelada";
            case HIELERA -> " · en la hielera";
            case FRIO -> " · en lugar fresco";
            default -> "";
        };
        out.add(Component.literal(txt).withStyle(col)
                .append(Component.literal((t.getBoolean("sa") ? " · salada" : "") + (t.getBoolean("se") ? " · seca" : "") + (t.getBoolean("ah") ? " · ahumada" : "") + (t.getBoolean("qm") ? " · quemada" : "")
                        + donde + descongelada(t.getByte("d"))).withStyle(ChatFormatting.GRAY)));
    }

    private static String descongelada(int d) {
        return d <= 0 ? "" : d == 1 ? " · descongelada" : " · descongelada " + d + " veces";
    }

    /** La comida echada a perder sirve para la composta. */
    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Arranque {
        @SubscribeEvent
        public static void onSetup(FMLCommonSetupEvent e) {
            e.enqueueWork(() -> ComposterBlock.COMPOSTABLES.put(ModItems.COMIDA_PODRIDA.get(), 0.65F));
        }

        private Arranque() {}
    }

    private Comida() {}
}
