package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.PesoPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 5.4: peso corporal. La barra de hambre vanilla es el estómago (hambre del momento); por debajo, el cuerpo:
 * <ul>
 *   <li><b>sube</b> con lo que comes de más (lo que no cabe en la barra), más si la comida es grasosa;</li>
 *   <li><b>baja</b> con lo que gastas teniendo hambre (barra en 6 o menos; vacía, el doble);</li>
 *   <li>hay hambre en reposo (cansancio vanilla por tick) para que la barra baje aunque no hagas nada.</li>
 * </ul>
 * Macros por grupo de comida: la proteína con actividad hace músculo (más daño y vida), poca proteína lo pierde;
 * los carbohidratos dan energía (te cansas menos un rato); la grasa engorda más. Comer siempre lo mismo llena menos.
 * NBT del jugador {@code imcraftprof_peso}: kg, bal (kcal pendientes), musc (-0.5 a 1), ener (kcal de energía),
 * dia, dk/dp/da (kcal, kcal de proteína y cansancio del día), ayer (kg al empezar el día), tend, rango, hist.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Peso {

    private static final String KEY = ImcraftProfesiones.MODID + "_peso";
    public static final String[] RANGOS = {"Desnutrido", "Bajo de peso", "Normal", "Sobrepeso", "Obesidad"};
    public static final int DESNUTRIDO = 0, BAJO = 1, NORMAL = 2, SOBREPESO = 3, OBESO = 4;

    private static final UUID VIDA_ID = UUID.fromString("3c5e1f0a-7d2b-4e61-9a3f-5b8c2d4e6f71");
    private static final UUID DANO_ID = UUID.fromString("3c5e1f0a-7d2b-4e61-9a3f-5b8c2d4e6f72");
    private static final UUID VEL_ID = UUID.fromString("3c5e1f0a-7d2b-4e61-9a3f-5b8c2d4e6f73");

    /** Fracción de calorías de proteína, carbohidratos y grasa por grupo de comida. */
    private static final Map<String, double[]> MACROS = Map.of(
            "carne", new double[]{0.50, 0.00, 0.50},
            "pescado", new double[]{0.65, 0.00, 0.35},
            "guiso", new double[]{0.25, 0.45, 0.30},
            "pan", new double[]{0.12, 0.75, 0.13},
            "dulce", new double[]{0.05, 0.75, 0.20},
            "fruta", new double[]{0.04, 0.92, 0.04},
            "verdura", new double[]{0.15, 0.80, 0.05},
            "otro", new double[]{0.20, 0.50, 0.30});

    /** Cansancio vanilla del tick anterior y barra de hambre al empezar a comer. */
    private static final Map<UUID, Float> PREV = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> BARRA_ANTES = new ConcurrentHashMap<>();

    public static boolean activo() {
        return KitConfig.settings().peso_activo;
    }

    private static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) {
            KitConfig.Ajustes a = KitConfig.settings();
            CompoundTag t = new CompoundTag();
            java.util.List<String> rasgos = p.level().isClientSide ? java.util.List.of() : PlayerData.traits(p);
            double min = a.peso_inicial_min, max = a.peso_inicial_max;
            if (rasgos.contains("bajo_peso")) {
                min = 58;
                max = 63;
            } else if (rasgos.contains("sobrepeso")) {
                min = 88;
                max = 95;
            } else if (rasgos.contains("obeso")) {
                min = 102;
                max = 110;
            }
            double kg = min + p.getRandom().nextDouble() * Math.max(0, max - min);
            t.putDouble("kg", Math.round(kg * 10) / 10.0);
            // músculo inicial según la forma
            double musc = rasgos.contains("atletico") || rasgos.contains("en_forma") ? 0.4
                    : rasgos.contains("fuerte") || rasgos.contains("robusto") ? 0.3
                    : rasgos.contains("sedentario") ? -0.3 : rasgos.contains("fuera_de_forma") || rasgos.contains("debil") ? -0.15 : 0;
            if (musc != 0) t.putDouble("musc", musc);
            t.putDouble("ayer", t.getDouble("kg"));
            t.putLong("dia", p.level().getGameTime() / com.imcraft.profesiones.server.Tiempo.dia());
            t.putInt("rango", rangoDe(t.getDouble("kg")));
            t.putBoolean("ini", true);
            root.put(KEY, t);
        }
        return root.getCompound(KEY);
    }

    /** Personaje nuevo (al elegir profesión): peso nuevo. */
    public static void inicio(ServerPlayer p) {
        p.getPersistentData().remove(KEY);
        tag(p);
        aplicar(p);
        sync(p);
    }

    public static double kg(Player p) {
        return tag(p).getDouble("kg");
    }

    public static int rango(Player p) {
        return rangoDe(kg(p));
    }

    private static int rangoDe(double kg) {
        KitConfig.Ajustes a = KitConfig.settings();
        if (kg < a.peso_desnutrido) return DESNUTRIDO;
        if (kg < a.peso_bajo) return BAJO;
        if (kg < a.peso_sobrepeso) return NORMAL;
        if (kg < a.peso_obeso) return SOBREPESO;
        return OBESO;
    }

    // ------------------------------------------------------------------ comer

    @SubscribeEvent
    public static void onEmpezarAComer(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().isEdible()) BARRA_ANTES.put(p.getUUID(), p.getFoodData().getFoodLevel());
    }

    /**
     * Comer siempre lo mismo: desde la 3.ª vez en las últimas 10 comidas, 15 % menos por vez (máx. 60 %).
     * Devuelve qué parte se pierde.
     */
    private static double harto(Player p, ItemStack st) {
        if (!KitConfig.settings().peso_cansancio_comida) return 0;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (id == null) return 0;
        ListTag h = tag(p).getList("hist", Tag.TAG_STRING);
        int n = 0;
        for (int i = 0; i < h.size(); i++) if (h.getString(i).equals(id.toString())) n++;
        return n >= 2 ? Math.min(0.6, 0.15 * (n - 1)) : 0;
    }

    @SubscribeEvent
    public static void onComer(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activo()) return;
        ItemStack st = e.getItem();
        if (!st.isEdible()) return;
        FoodProperties fp = st.getFoodProperties(p);
        Integer antes = BARRA_ANTES.remove(p.getUUID());
        if (fp == null) return;
        KitConfig.Ajustes a = KitConfig.settings();
        CompoundTag t = tag(p);

        double h = harto(p, st);
        if (h > 0) {
            FoodData fd = p.getFoodData();
            fd.setFoodLevel(Math.max(0, fd.getFoodLevel() - (int) Math.round(fp.getNutrition() * h)));
            fd.setSaturation((float) Math.max(0, fd.getSaturationLevel() - fp.getNutrition() * fp.getSaturationModifier() * 2F * h));
            p.displayClientMessage(Component.literal(h >= 0.45 ? "Ya no soportas comer esto." : "Ya estás harto de comer lo mismo.")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (id != null) {
            ListTag hist = t.getList("hist", Tag.TAG_STRING);
            hist.add(StringTag.valueOf(id.toString()));
            while (hist.size() > 10) hist.remove(0);
            t.put("hist", hist);
        }

        double pen = Math.min(0.95, h + Comida.penalizacion(st, p.level().getGameTime()));
        double puntos = fp.getNutrition() * (1 - pen);
        double kcal = puntos * a.peso_kcal_por_punto;
        double[] m = MACROS.getOrDefault(Comida.grupo(p.serverLevel(), st), MACROS.get("otro"));
        t.putDouble("dk", t.getDouble("dk") + kcal);
        t.putDouble("dp", t.getDouble("dp") + kcal * m[0]);
        // carbohidratos: energía para un rato (tope 1500 kcal)
        t.putDouble("ener", Math.min(1500, t.getDouble("ener") + kcal * m[1] * 0.5));
        // lo que no cabe en la barra se guarda en el cuerpo; la grasa engorda más
        int barra = antes != null ? antes : Math.max(0, p.getFoodData().getFoodLevel() - (int) Math.round(puntos));
        double sobra = Math.max(0, barra + puntos - 20);
        if (sobra > 0) t.putDouble("bal", t.getDouble("bal") + sobra * a.peso_kcal_por_punto * (1 + 0.6 * m[2]));
    }

    // ------------------------------------------------------------------ gastar

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !activo()) return;
        if (p.isCreative() || p.isSpectator()) {
            PREV.remove(p.getUUID());
            return;
        }
        KitConfig.Ajustes a = KitConfig.settings();
        CompoundTag t = tag(p);
        FoodData fd = p.getFoodData();
        if (a.peso_hambre_basal > 0 && p.level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL)
            p.causeFoodExhaustion((float) a.peso_hambre_basal);

        float ex = fd.getExhaustionLevel();
        Float prev = PREV.put(p.getUUID(), ex);
        if (prev != null) {
            float d = ex - prev;
            boolean vuelta = d < 0;
            if (vuelta) d += 4F;
            if (d > 0 && d < 40) {
                int r = rango(p);
                double factor = r == OBESO ? 1.3 : r == SOBREPESO ? 1.15 : 1.0;
                double ener = t.getDouble("ener");
                if (ener > 0) factor *= 0.75;
                float nd = (float) (d * factor);
                if (!vuelta && nd != d) {
                    float nuevo = Math.max(0, ex + (nd - d));
                    fd.setExhaustion(nuevo);
                    PREV.put(p.getUUID(), nuevo);
                }
                double kcal = nd / 4.0 * a.peso_kcal_por_punto;
                if (ener > 0) t.putDouble("ener", Math.max(0, ener - kcal));
                t.putDouble("da", t.getDouble("da") + nd);
                if (fd.getFoodLevel() <= a.peso_hambre_desde) t.putDouble("bal", t.getDouble("bal") - kcal * (fd.getFoodLevel() == 0 ? 2 : 1));
            }
        }

        if (p.tickCount % 20 != 0) return;
        double bal = t.getDouble("bal");
        if (bal != 0) {
            double kg = Math.max(35, Math.min(160, t.getDouble("kg") + bal / a.peso_kcal_por_kg));
            t.putDouble("kg", kg);
            t.putDouble("bal", 0);
        }
        long dia = p.level().getGameTime() / com.imcraft.profesiones.server.Tiempo.dia();
        if (dia != t.getLong("dia")) finDelDia(p, t, dia);
        int r = rango(p);
        if (r != t.getInt("rango")) {
            boolean sube = r > t.getInt("rango");
            t.putInt("rango", r);
            p.displayClientMessage(Component.literal(mensaje(r, sube)).withStyle(r == NORMAL ? ChatFormatting.GREEN : ChatFormatting.GOLD), false);
            sync(p);
        }
        if (p.tickCount % 100 == 0) aplicar(p);
    }

    private static String mensaje(int r, boolean sube) {
        return switch (r) {
            case DESNUTRIDO -> "Estás desnutrido: te sientes débil y sin fuerzas.";
            case BAJO -> sube ? "Ya recuperaste algo de peso, pero sigues bajo." : "Estás bajando de peso: la ropa te queda floja.";
            case NORMAL -> "Tu peso ya es normal.";
            case SOBREPESO -> sube ? "Subiste de peso: te cansas más rápido." : "Bajaste algo, pero sigues con sobrepeso.";
            default -> "Tienes obesidad: te mueves lento y te cansas mucho.";
        };
    }

    /** Cada día: músculo según la proteína y la actividad, y tendencia del peso. */
    private static void finDelDia(ServerPlayer p, CompoundTag t, long dia) {
        double dk = t.getDouble("dk"), dp = t.getDouble("dp"), da = t.getDouble("da");
        double musc = t.getDouble("musc");
        double kg = t.getDouble("kg"), ayer = t.getDouble("ayer");
        if (dk > 0) {
            double prot = dp / dk;
            if (prot >= 0.25 && da >= 30) musc += 0.05;
            else if (prot < 0.10) musc -= 0.03;
        } else {
            musc -= 0.03;
        }
        if (kg < ayer - 0.3) musc -= 0.02; // bajar rápido también se come el músculo
        t.putDouble("musc", Math.max(-0.5, Math.min(1, musc)));
        t.putInt("tend", kg > ayer + 0.05 ? 1 : kg < ayer - 0.05 ? -1 : 0);
        t.putDouble("ayer", kg);
        t.putLong("dia", dia);
        t.putDouble("dk", 0);
        t.putDouble("dp", 0);
        t.putDouble("da", 0);
        sync(p);
    }

    // ------------------------------------------------------------------ efectos

    public static void aplicar(ServerPlayer p) {
        double vida = 0, dano = 0, vel = 0;
        if (activo()) {
            int r = rango(p);
            double musc = tag(p).getDouble("musc");
            switch (r) {
                case DESNUTRIDO -> {
                    vida -= 4;
                    dano -= 0.20;
                    vel -= 0.05;
                }
                case BAJO -> dano -= 0.08;
                case SOBREPESO -> vel -= 0.05;
                case OBESO -> vel -= 0.12;
                default -> {
                }
            }
            vida += Math.round(musc * 2);
            dano += musc * 0.10;
        }
        set(p, Attributes.MAX_HEALTH, VIDA_ID, vida, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_DAMAGE, DANO_ID, dano, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.MOVEMENT_SPEED, VEL_ID, vel, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void set(Player p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        AttributeModifier old = inst.getModifier(id);
        if (old != null && old.getAmount() == amount) return;
        inst.removeModifier(id);
        if (amount != 0) inst.addPermanentModifier(new AttributeModifier(id, "imcraftprof_peso", amount, op));
    }

    /** Desnutrido: sana a la mitad. */
    @SubscribeEvent
    public static void onSanar(LivingHealEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && activo() && rango(p) == DESNUTRIDO) e.setAmount(e.getAmount() * 0.5F);
    }

    /** Obesidad: las caídas duelen más. */
    @SubscribeEvent
    public static void onCaida(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && activo() && rango(p) == OBESO) e.setDamageMultiplier(e.getDamageMultiplier() * 1.3F);
    }

    // ------------------------------------------------------------------ relevo y sincronía

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        // al morir es otro personaje (peso nuevo al elegir profesión); al volver del End se conserva
        if (!e.isWasDeath() && e.getOriginal().getPersistentData().contains(KEY))
            e.getEntity().getPersistentData().put(KEY, e.getOriginal().getPersistentData().getCompound(KEY).copy());
    }

    @SubscribeEvent
    public static void onEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            // 5.4.1: los pesos hechos en 5.4.0 no veían los rasgos; se rehacen una vez
            CompoundTag root = p.getPersistentData();
            if (root.contains(KEY) && !root.getCompound(KEY).getBoolean("ini") && PlayerData.hasChosen(p)) root.remove(KEY);
            aplicar(p);
            sync(p);
        }
    }

    @SubscribeEvent
    public static void onReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            PREV.remove(p.getUUID());
            aplicar(p);
            sync(p);
        }
    }

    @SubscribeEvent
    public static void onSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        PREV.remove(e.getEntity().getUUID());
        BARRA_ANTES.remove(e.getEntity().getUUID());
    }

    public static void sync(ServerPlayer p) {
        CompoundTag t = tag(p);
        Network.sendTo(p, new PesoPacket(activo() ? rangoDe(t.getDouble("kg")) : -1, t.getInt("tend")));
    }

    /** Báscula: el peso exacto. */
    public static String leer(Player p) {
        CompoundTag t = tag(p);
        double musc = t.getDouble("musc");
        String m = musc >= 0.3 ? ", con buena masa muscular" : musc <= -0.2 ? ", con poco músculo" : "";
        return String.format(java.util.Locale.ROOT, "Pesas %.1f kg (%s%s).", t.getDouble("kg"), RANGOS[rangoDe(t.getDouble("kg"))].toLowerCase(), m);
    }

    private Peso() {}
}
