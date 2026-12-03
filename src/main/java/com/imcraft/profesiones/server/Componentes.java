package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Herramientas por componentes (4.21, entrega 1). El objeto recuerda de qué está hecho en el NBT "imcraft_comp":
 * hoja {mat, cal, temple}, mango {tipo, madera, cal, palos}, amarre {tipo, zafado}.
 * Lo que no tiene estos datos (botín, vanilla) queda igual que en vanilla.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Componentes {

    public static final String TAG = "imcraft_comp";
    /** 1 de cada N golpes o bloques minados una hoja frágil se parte. */
    public static final int PARTIR = 300;
    private static final UUID VELOCIDAD = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e41");
    private static final UUID DANO = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e42");

    /** Madera de un mango tallado: velocidad de ataque (fracción), multiplicador de desgaste y daño extra. */
    public record Madera(String nombre, double vel, double desg, double dano, String efecto) {}

    private static final java.util.Map<String, Madera> MADERAS = java.util.Map.ofEntries(
            java.util.Map.entry("roble", new Madera("roble", 0, 1, 0, "")),
            java.util.Map.entry("abedul", new Madera("abedul", 0.05, 1.1, 0, "Ligera: ataque +5 %, desgaste ×1.1")),
            java.util.Map.entry("abeto", new Madera("abeto", 0, 0.9, 0, "Resistente: desgaste ×0.9")),
            java.util.Map.entry("roble_oscuro", new Madera("roble oscuro", -0.05, 1, 0.5, "Pesada: daño +0.5, ataque −5 %")),
            java.util.Map.entry("acacia", new Madera("acacia", 0, 0.85, 0, "Dura: desgaste ×0.85")),
            java.util.Map.entry("jungla", new Madera("jungla", 0, 1, 0, "Aguanta la humedad")),
            java.util.Map.entry("mangle", new Madera("mangle", 0, 1, 0, "Aguanta la humedad")),
            java.util.Map.entry("cerezo", new Madera("cerezo", 0, 1, 0, "Se ve bonita")),
            java.util.Map.entry("bambu", new Madera("bambú", 0.10, 1.3, 0, "Ligero y frágil: ataque +10 %, desgaste ×1.3")),
            java.util.Map.entry("carmesi", new Madera("carmesí", 0, 1, 0, "")),
            java.util.Map.entry("distorsionada", new Madera("madera distorsionada", 0, 1, 0, "")),
            java.util.Map.entry("otra", new Madera("madera", 0, 1, 0, "")),
            java.util.Map.entry("hueso", new Madera("hueso", 0, 1, 0, "Hueso: no se pudre"))); // 5.2: mango de hueso

    public static Madera madera(String id) {
        return MADERAS.getOrDefault(id == null ? "" : id, MADERAS.get("roble"));
    }

    // ---------- datos ----------

    /** Tipo de amarre de un objeto, o null si no sirve para amarrar. */
    public static String amarreDe(ItemStack st) {
        if (st.isEmpty()) return null;
        if (st.is(Items.LEATHER)) return "cuero";
        if (st.is(Items.STRING)) return "hilo";
        if (ModItems.CUERDA_FIBRA != null && st.is(ModItems.CUERDA_FIBRA.get())) return "fibra"; // 5.2
        if (st.is(ModItems.TRAPO.get())) return "trapo";
        if (ModItems.ALAMBRE_COBRE != null && st.is(ModItems.ALAMBRE_COBRE.get())) return "alambre";
        return null;
    }

    public static CompoundTag datos(ItemStack st) {
        return st.isEmpty() ? null : st.getTagElement(TAG);
    }

    /** Escribe los componentes de una herramienta recién ensamblada con mango improvisado de palos. */
    public static void escribir(ItemStack out, String metal, int calHoja, String temple, int palos, String amarre) {
        escribir(out, metal, calHoja, temple, "improvisado", "", 2, palos, amarre);
    }

    /** Escribe los componentes de una herramienta (mango: improvisado, tallado o forrado). */
    public static void escribir(ItemStack out, String metal, int calHoja, String temple, String mangoTipo, String madera,
                                int calMango, int palos, String amarre) {
        CompoundTag c = new CompoundTag();
        CompoundTag h = new CompoundTag();
        h.putString("mat", metal);
        h.putInt("cal", Math.max(0, Math.min(4, calHoja)));
        h.putString("temple", temple);
        c.put("hoja", h);
        CompoundTag m = new CompoundTag();
        m.putString("tipo", mangoTipo);
        m.putString("madera", madera);
        m.putInt("cal", Math.max(0, Math.min(4, calMango)));
        m.putInt("palos", palos);
        c.put("mango", m);
        CompoundTag a = new CompoundTag();
        a.putString("tipo", amarre == null ? "nada" : amarre);
        a.putBoolean("zafado", false);
        c.put("amarre", a);
        out.getOrCreateTag().put(TAG, c);
    }

    private static String mango(CompoundTag c) { return c.getCompound("mango").getString("tipo"); }
    private static String amarre(CompoundTag c) { return c.getCompound("amarre").getString("tipo"); }
    private static boolean zafado(CompoundTag c) { return c.getCompound("amarre").getBoolean("zafado"); }
    private static boolean tallado(CompoundTag c) { return !"improvisado".equals(mango(c)) && !mango(c).isEmpty(); }
    private static Madera maderaDe(CompoundTag c) { return tallado(c) ? madera(c.getCompound("mango").getString("madera")) : MADERAS.get("roble"); }
    private static boolean fragil(CompoundTag c) { return "fragil".equals(c.getCompound("hoja").getString("temple")); }

    // ---------- efectos ----------

    /** Cambio de la velocidad de ataque (fracción: −0.10 = −10 %). */
    public static double velocidad(CompoundTag c) {
        double v = switch (mango(c)) {
            case "improvisado" -> -0.10;
            case "forrado" -> 0.05;
            default -> 0;
        };
        v += maderaDe(c).vel();
        if ("alambre".equals(amarre(c))) v -= 0.05;
        if (zafado(c)) v -= 0.20;
        return v;
    }

    /** Multiplicador de desgaste (1.4 = se gasta 40 % más rápido). */
    public static double desgaste(CompoundTag c) {
        double d = switch (mango(c)) {
            case "improvisado" -> 1.4;
            case "forrado" -> 0.8;
            case "hueso" -> 0.9;
            default -> 1.0;
        };
        if (!"improvisado".equals(mango(c))) {
            int cm = c.getCompound("mango").getInt("cal");
            d *= 1 - (cm - 2) * 0.075; // calidad del mango: ±15 %
            d *= maderaDe(c).desg();
        }
        d *= Armas.desgasteRefuerzo(c.getCompound("hoja").getString("refuerzo")); // 4.24: garrote con clavos o púas
        return d;
    }

    public static double danoMadera(CompoundTag c) {
        return maderaDe(c).dano();
    }

        /** Multiplicador de velocidad de minado según la calidad de la hoja (−20 % a +20 %). */
    public static double minado(CompoundTag c) {
        return 1 + (c.getCompound("hoja").getInt("cal") - 2) * 0.10;
    }

    /** 1 de cada N usos se zafa el amarre (0 = nunca). */
    public static int zafa(CompoundTag c) {
        int n = switch (amarre(c)) {
            case "cuero", "alambre" -> 0;
            case "hilo" -> 200;
            case "fibra" -> 120;
            case "trapo" -> 50;
            default -> tallado(c) ? 0 : 40; // sin amarre: con palos se zafa seguido; tallado y ajustado no
        };
        if (n > 0 && !"improvisado".equals(mango(c))) n *= 3;
        return n;
    }

    /** Lo llama el mixin de ItemStack.hurt: con >1 a veces gasta 1 de más; con <1 a veces no gasta. */
    public static int ajustarDesgaste(ItemStack st, int cantidad) {
        if (cantidad <= 0) return cantidad;
        CompoundTag c = datos(st);
        if (c != null && c.getInt("filo") > 0) c.putInt("filo", Math.max(0, c.getInt("filo") - cantidad)); // 5.2: el filo se gasta
        double m = (c == null ? Tiro.desgaste(st) * Armaduras.desgaste(st) : desgaste(c)) * Rareza.desgaste(st); // 5.0: arcos, ballestas y escudos
        if (m == 1.0) return cantidad;
        double v = cantidad * m;
        int n = (int) Math.floor(v);
        if (ThreadLocalRandom.current().nextDouble() < v - n) n++;
        return n;
    }

    // ---------- eventos ----------

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent e) {
        if (e.getSlotType() != EquipmentSlot.MAINHAND) return;
        ItemStack st = e.getItemStack();
        if (st.getItem() instanceof ArmorItem) return;
        CompoundTag c = datos(st);
        if (c == null) return;
        double dano = maderaDe(c).dano() + (c.getInt("filo") > 0 ? FILO_DANO : 0); // 5.2: afilada
        if (dano != 0) e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DANO, "imcraft_comp", dano,
                AttributeModifier.Operation.ADDITION));
        double v = velocidad(c);
        if (v != 0) e.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(VELOCIDAD, "imcraft_comp", v,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack st = e.getEntity().getMainHandItem();
        CompoundTag c = datos(st);
        if (c == null || st.getDestroySpeed(e.getState()) <= 1f) return;
        e.setNewSpeed((float) (e.getNewSpeed() * minado(c) * (c.getInt("filo") > 0 ? 1.1 : 1)));
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p && !p.isCreative()) usar(p);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p && !p.isCreative()) usar(p);
    }

    /** Cada golpe o bloque minado: la hoja frágil se puede partir y el amarre se puede zafar. */
    private static void usar(ServerPlayer p) {
        ItemStack st = p.getMainHandItem();
        CompoundTag c = datos(st);
        if (c == null || Temperamentos.inquebrantable(st)) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (fragil(c) && r.nextInt(PARTIR) == 0) {
            Temperamentos.romper(st, p);
            int palos = Math.max(1, c.getCompound("mango").getInt("palos"));
            p.broadcastBreakEvent(EquipmentSlot.MAINHAND);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
            st.shrink(1);
            if ("improvisado".equals(mango(c))) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.STICK, palos));
            p.displayClientMessage(Component.literal("¡La hoja frágil se partió! Te quedaste con el mango.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        int n = zafa(c);
        if (!zafado(c) && n > 0 && r.nextInt(n) == 0) {
            c.getCompound("amarre").putBoolean("zafado", true);
            Rareza.actualizarNombre(st);
            p.level().playSound(null, p.blockPosition(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
            p.displayClientMessage(Component.literal("Se zafó el amarre: la herramienta baila en el mango. Re-amárrala.")
                    .withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Re-amarrar: amarre en una mano y la herramienta zafada en la otra, clic derecho. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        Player p = e.getEntity();
        ItemStack esta = e.getItemStack();
        ItemStack otra = p.getItemInHand(e.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        ItemStack amarreSt, herr;
        if (amarreDe(esta) != null && datos(otra) != null) { amarreSt = esta; herr = otra; }
        else if (amarreDe(otra) != null && datos(esta) != null) { amarreSt = otra; herr = esta; }
        else return;
        CompoundTag c = datos(herr);
        if (!zafado(c)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (p.level().isClientSide) return;
        if (p instanceof ServerPlayer sp && Alma.resiste(sp, herr)) return;
        CompoundTag a = c.getCompound("amarre");
        a.putString("tipo", amarreDe(amarreSt));
        a.putBoolean("zafado", false);
        Rareza.actualizarNombre(herr);
        if (!p.isCreative()) amarreSt.shrink(1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 0.8f, 1f);
        p.displayClientMessage(Component.literal("Re-amarraste la herramienta."), true);
    }

    /**
     * Al tallar un mango (lo llama el mixin de Item.onCraftedBy): su calidad sale de la habilidad de carpintería
     * (nivel 0 → mala, 3 → normal, 6 → buena, 9 → excelente) ± suerte.
     */
    public static void alFabricar(ItemStack st, ServerPlayer p) {
        if (st.getItem() instanceof com.imcraft.profesiones.item.CabezaItem ci) {
            cabezaFabricada(st, ci, p);
            return;
        }
        if (st.isEmpty() || !(st.getItem() instanceof com.imcraft.profesiones.item.MangoItem
                || st.getItem() instanceof com.imcraft.profesiones.item.TallaItem)) return; // 5.0: duela y culata igual
        if (com.imcraft.profesiones.item.MangoItem.calidad(st) >= 0) return;
        int nivel = SkillData.level(p, "carpinteria");
        int r = p.getRandom().nextInt(10);
        int cal = 1 + nivel / 3 + (r < 2 ? -1 : r >= 8 ? 1 : 0);
        if (Leyenda.es(p, "carpinteria")) cal = Math.max(cal, 3); // 4.22: la leyenda nunca talla peor que «buena»
        com.imcraft.profesiones.item.MangoItem.poner(st, com.imcraft.profesiones.item.MangoItem.madera(st), cal);
    }

    /**
     * 4.23: calidad de una cabeza al fabricarla. Madera tallada: carpintería, como los mangos. Pedernal desbastado:
     * albañilería, una calidad abajo de la piedra labrada. La leyenda del oficio nunca la hace peor que «buena».
     */
    private static void cabezaFabricada(ItemStack st, com.imcraft.profesiones.item.CabezaItem ci, ServerPlayer p) {
        if (com.imcraft.profesiones.item.CabezaItem.calidad(st) >= 0) return;
        String hab = ci.mat.equals("madera") ? "carpinteria" : "albanileria";
        int nivel = SkillData.level(p, hab);
        int r = p.getRandom().nextInt(10);
        int cal = 1 + nivel / 3 + (r < 2 ? -1 : r >= 8 ? 1 : 0);
        if (ci.mat.equals("pedernal")) cal -= 1;
        if (Leyenda.es(p, hab)) cal = Math.max(cal, 3);
        com.imcraft.profesiones.item.CabezaItem.poner(st, null, Math.max(0, Math.min(4, cal)));
    }

    /** Nombre del material de la hoja o cabeza. */
    private static String nombreHoja(CompoundTag h) {
        String mat = h.getString("mat");
        return switch (mat) {
            case "madera" -> "madera de " + madera(h.getString("madera")).nombre();
            case "pedernal" -> "pedernal desbastado";
            case "piedra" -> "piedra labrada";
            default -> {
                Fragua.Metal met = Fragua.METALES.get(mat);
                yield met == null ? mat : met.nombre();
            }
        };
    }

    // ---------- descripción ----------

    private static String pct(double v) {
        long n = Math.round(v * 100);
        return (n > 0 ? "+" : "−") + Math.abs(n) + " %";
    }

    /** Líneas de la descripción (las agrega CalidadEvents después de la calidad). */
    public static void descripcion(ItemStack st, List<Component> out) {
        CompoundTag c = datos(st);
        if (c == null) return;
        CompoundTag h = c.getCompound("hoja");
        int ch = Math.max(0, Math.min(4, h.getInt("cal")));
        String temple = h.getString("temple");
        com.imcraft.profesiones.item.ArmaItem arma = st.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a ? a : null;
        if (arma != null && (arma.tipo.equals("garrote") || arma.mat.equals("madera"))) {
            // 4.24: garrote y lanza de madera: todo es el mismo palo
            out.add(Component.literal((arma.tipo.equals("garrote") ? "Garrote" : "Estaca") + " de " + nombreHoja(h) + ", " + Fragua.CALIDAD[ch])
                    .withStyle(ChatFormatting.GRAY));
            String ref = h.getString("refuerzo");
            if (!ref.isEmpty()) out.add(Component.literal("Con " + (ref.equals("puas") ? "púas" : "clavos") + ": daño +"
                    + Armas.danoRefuerzo(ref) + ", desgaste ×" + Armas.desgasteRefuerzo(ref)).withStyle(ChatFormatting.GRAY));
            Madera md = maderaDe(c);
            if (!md.efecto().isEmpty()) out.add(Component.literal(md.efecto()).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        String parte = arma != null ? arma.parte() : Fragua.METALES.containsKey(h.getString("mat")) ? "Hoja" : "Cabeza";
        String hoja = parte + ": " + ("cuchillo".equals(h.getString("forma")) ? "cuchillo amarrado de " + nombreHoja(h).toLowerCase() : nombreHoja(h)) + ", "
                + Fragua.CALIDAD[ch] + ("templada".equals(temple) ? ", templada" : "");
        if (!(st.getItem() instanceof SwordItem) && ch != 2) hoja += " (minado " + pct((ch - 2) * 0.10) + ")";
        out.add(Component.literal(hoja).withStyle(ChatFormatting.GRAY));
        if (fragil(c)) out.add(Component.literal("  Frágil: se puede partir al usarla").withStyle(ChatFormatting.RED));

        String mt = mango(c);
        String mango = switch (mt) {
            case "improvisado" -> "Mango improvisado (" + Math.max(1, c.getCompound("mango").getInt("palos")) + " palos)";
            case "tallado" -> "Mango tallado de " + maderaDe(c).nombre() + " (" + Fragua.CALIDAD[Math.max(0, Math.min(4, c.getCompound("mango").getInt("cal")))] + ")";
            case "forrado" -> "Mango forrado de " + maderaDe(c).nombre() + " (" + Fragua.CALIDAD[Math.max(0, Math.min(4, c.getCompound("mango").getInt("cal")))] + ")";
            case "largo" -> "Mango largo de " + maderaDe(c).nombre() + " (" + Fragua.CALIDAD[Math.max(0, Math.min(4, c.getCompound("mango").getInt("cal")))] + ")";
            case "hueso" -> "Mango de hueso";
            default -> "Mango: " + mt;
        };
        double vm = switch (mt) { case "improvisado" -> -0.10; case "forrado" -> 0.05; default -> 0; } + maderaDe(c).vel();
        double dm = maderaDe(c).dano();
        double d = desgaste(c);
        mango += ":" + (dm != 0 ? " daño +" + dm + "," : "") + (Math.abs(vm) > 1e-9 ? " ataque " + pct(vm) + "," : "") + " desgaste ×" + String.format(java.util.Locale.ROOT, "%.2f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        out.add(Component.literal(mango).withStyle(ChatFormatting.GRAY));

        String at = amarre(c);
        String amarre = switch (at) {
            case "cuero" -> "Amarre de cuero (firme)";
            case "alambre" -> "Amarre de alambre (firme, ataque −5 %)";
            case "hilo" -> "Amarre de hilo";
            case "fibra" -> "Amarre de cuerda de fibra (a veces se zafa)";
            case "trapo" -> "Amarre de trapo (se zafa seguido)";
            default -> tallado(c) ? "Sin amarre (mango ajustado)" : "Sin amarre (se zafa seguido)";
        };
        out.add(Component.literal(amarre).withStyle(ChatFormatting.GRAY));
        if (zafado(c)) out.add(Component.literal("¡Amarre zafado! Ataque −20 %. Re-amárrala: amarre en una mano, ella en la otra y clic derecho.")
                .withStyle(ChatFormatting.GOLD));
        if (c.getInt("filo") > 0) out.add(Component.literal("Afilada: daño +" + FILO_DANO + ", minado +10 % (" + c.getInt("filo") + " usos)")
                .withStyle(ChatFormatting.AQUA));
    }

    /** 5.2: afilar con la piedra de afilar da este daño extra (y minado +10 %) durante {@link #FILO_USOS} usos. */
    public static final double FILO_DANO = 0.5;
    public static final int FILO_USOS = 100;

    private Componentes() {}
}
