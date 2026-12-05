package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.mochila.MochilaInventario;
import com.imcraft.profesiones.mochila.MochilaItem;
import com.imcraft.profesiones.network.CargaPacket;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 5.13.2: el peso de lo que cargas (PROPUESTA_MOCHILAS). Cuenta el inventario, la ropa puesta (a la mitad: el cuerpo la
 * reparte) y las mochilas con lo de adentro. La mochila puesta pesa menos con sus mejoras de peso (correas, cinturón,
 * armazón); en la mano pesa el 75 % sin mejoras (5.19.2); en el inventario, rota o en bulto, completa. El límite sale de {@code carga_limite} y cambia con
 * el músculo, el peso corporal y los rasgos. Pasado el límite: más lento, te cansas más, las caídas duelen más y, muy
 * pasado, ya no puedes correr. Números míos para afinar.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Carga {

    public static final String[] NIVELES = {"Ligero", "Cargado", "Muy cargado", "Sobrecargado"};
    private static final double[] VEL = {0, -0.08, -0.20, -0.40};
    private static final float[] CANSANCIO = {0, 0.004F, 0.010F, 0.020F};
    private static final float[] CAIDA = {1F, 1.2F, 1.5F, 2F};
    private static final UUID VEL_ID = UUID.fromString("3c5e1f0a-7d2b-4e61-9a3f-5b8c2d4e6f81");

    private static final Map<UUID, double[]> ULTIMO = new ConcurrentHashMap<>();
    private static final Map<Item, Double> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Pattern> PATRONES = new ConcurrentHashMap<>();
    private static Object cacheDe;

    public static boolean activa() {
        return KitConfig.settings().carga_activa;
    }

    // ------------------------------------------------------------------ peso por objeto

    /** Kilos de una pila (todas sus piezas; las mochilas con lo de adentro, sin descuento). */
    public static double kg(ItemStack st) {
        if (st.isEmpty()) return 0;
        if (st.getItem() instanceof MochilaItem) return mochila(st, false);
        if (st.getItem() instanceof com.imcraft.profesiones.almacen.AlmacenItem) // 5.14.0: el contenedor con lo de adentro
            return com.imcraft.profesiones.almacen.AlmacenItem.kg(st);
        if (st.getItem() instanceof com.imcraft.profesiones.mochila.BultoItem) // 5.13.3: completa, sin descuento
            return 0.2 + mochila(com.imcraft.profesiones.mochila.BultoItem.mochila(st), false);
        return pieza(st) * st.getCount();
    }

    /** Lo que pesa una mochila: ella, lo de adentro y el agua; puesta, con el descuento de sus mejoras de peso. */
    public static double mochila(ItemStack st, boolean puesta) {
        Mochilas.Mochila d = MochilaItem.def(st);
        if (d == null) return 0;
        double kg = d.peso() + MochilaItem.agua(st) * 0.25;
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        if (t != null) {
            CompoundTag inv = t.getCompound("inv");
            for (String k : inv.getAllKeys()) kg += kg(ItemStack.of(inv.getCompound(k)));
        }
        return puesta ? kg * MochilaItem.factorPeso(st) : kg;
    }

    /** Kilos de UNA pieza. */
    public static double pieza(ItemStack st) {
        Item it = st.getItem();
        if ("tacz:modern_kinetic_gun".equals(id(it)))
            return MochilaInventario.esPistola(st) ? 1.0 : 3.5;
        KitConfig.Ajustes a = KitConfig.settings();
        if (cacheDe != a) {
            CACHE.clear();
            cacheDe = a;
        }
        return CACHE.computeIfAbsent(it, k -> calcular(st));
    }

    private static String id(Item it) {
        ResourceLocation r = ForgeRegistries.ITEMS.getKey(it);
        return r == null ? "" : r.toString();
    }

    private static double calcular(ItemStack st) {
        Item it = st.getItem();
        String id = id(it).toLowerCase(Locale.ROOT);
        var lista = KitConfig.settings().carga_pesos;
        if (lista != null) for (String reg : lista) {
            int i = reg.lastIndexOf('=');
            if (i <= 0) continue;
            try {
                if (PATRONES.computeIfAbsent(reg.substring(0, i), Pattern::compile).matcher(id).matches())
                    return Double.parseDouble(reg.substring(i + 1).trim());
            } catch (Exception ignored) {
            }
        }
        if (it instanceof OutfitArmorItem) return 0.4;
        if (it instanceof ArmorItem ar) {
            double[] f = {0.6, 1.2, 1.0, 0.6};
            int pz = switch (ar.getType()) {
                case HELMET -> 0;
                case CHESTPLATE -> 1;
                case LEGGINGS -> 2;
                case BOOTS -> 3;
            };
            ArmorMaterial m = ar.getMaterial();
            double base = m == ArmorMaterials.LEATHER ? 0.6 : m == ArmorMaterials.CHAIN ? 1.8 : m == ArmorMaterials.IRON ? 3.0
                    : m == ArmorMaterials.GOLD ? 3.5 : m == ArmorMaterials.DIAMOND ? 2.5 : m == ArmorMaterials.NETHERITE ? 3.5
                    : m == ArmorMaterials.TURTLE ? 1.0 : 0.4 + m.getDefenseForType(ar.getType()) * 0.4;
            return base * f[pz];
        }
        if (it instanceof TieredItem ti) {
            Tier t = ti.getTier();
            return t == Tiers.WOOD ? 0.6 : t == Tiers.STONE ? 1.1 : t == Tiers.IRON ? 1.3 : t == Tiers.GOLD ? 1.5
                    : t == Tiers.DIAMOND ? 1.1 : t == Tiers.NETHERITE ? 1.7 : 1.2;
        }
        if (it instanceof ShieldItem) return 3.0;
        if (it instanceof CrossbowItem) return 2.0;
        if (it instanceof BowItem) return 0.7;
        if (it instanceof TridentItem) return 2.0;
        if (it instanceof FishingRodItem || it instanceof ShearsItem) return 0.3;
        if (it instanceof BlockItem bi) {
            BlockState bs = bi.getBlock().defaultBlockState();
            SoundType s = bs.getSoundType();
            double kg = s == SoundType.METAL || s == SoundType.ANVIL || s == SoundType.NETHERITE_BLOCK ? 5.0
                    : s == SoundType.STONE || s == SoundType.DEEPSLATE || s == SoundType.DEEPSLATE_BRICKS || s == SoundType.TUFF
                    || s == SoundType.BASALT || s == SoundType.NETHER_BRICKS || s == SoundType.POLISHED_DEEPSLATE ? 2.0
                    : s == SoundType.GRAVEL || s == SoundType.SAND ? 1.5
                    : s == SoundType.WOOD || s == SoundType.BAMBOO_WOOD || s == SoundType.CHERRY_WOOD || s == SoundType.NETHER_WOOD ? 0.8
                    : s == SoundType.WOOL || s == SoundType.GRASS || s == SoundType.CROP || s == SoundType.VINE ? 0.2
                    : s == SoundType.GLASS ? 0.6 : 1.0;
            boolean entero;
            try {
                entero = bs.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            } catch (Exception ex) {
                entero = true;
            }
            return entero ? kg : kg * 0.35;
        }
        if (st.isEdible()) return id.contains("stew") || id.contains("soup") ? 0.6 : 0.3;
        if (it instanceof PotionItem || id.contains("bottle") || id.contains("botella")) return 0.4;
        if (id.contains("nugget") || id.contains("pepita")) return 0.03;
        if (id.contains("ingot") || id.contains("lingote") || id.contains("raw_")) return 0.3;
        if (id.contains("ammo") || id.contains("bullet") || it instanceof ArrowItem) return 0.03;
        if (id.contains("plate") || id.contains("placa") || id.contains("varilla") || id.contains("rod")) return 0.8;
        if (it instanceof BookItem || it instanceof WritableBookItem || it instanceof WrittenBookItem || id.contains("revista")) return 0.4;
        if (id.contains("paper") || id.contains("string") || id.contains("feather") || id.contains("seed") || id.contains("trapo")
                || id.contains("retal")) return 0.02;
        if (id.contains("diamond") || id.contains("emerald") || id.contains("quartz") || id.contains("amethyst")) return 0.05;
        return 0.1;
    }

    // ------------------------------------------------------------------ lo que cargas y lo que aguantas

    public static double total(Player p) {
        double kg = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack st = inv.items.get(i);
            kg += i == inv.selected ? enMano(st) : kg(st);
        }
        for (ItemStack st : inv.offhand) kg += enMano(st);
        for (ItemStack st : p.getInventory().armor) kg += kg(st) * 0.5;
        ItemStack m = MochilaItem.puesta(p);
        if (!m.isEmpty()) kg += mochila(m, true);
        return kg;
    }

    /** 5.19.2: una mochila en la mano pesa el 75 % (carga_mochila_mano), sin sus mejoras; rota, completa. */
    public static double enMano(ItemStack st) {
        if (st.getItem() instanceof MochilaItem && !MochilaItem.rota(st))
            return mochila(st, false) * Math.max(0, Math.min(1, KitConfig.settings().carga_mochila_mano));
        return kg(st);
    }

    public static double limite(Player p) {
        double l = KitConfig.settings().carga_limite;
        java.util.Map<String, Double> prof = KitConfig.settings().carga_profesion;   // 5.19.2: profesiones físicas
        if (prof != null) l += prof.getOrDefault(PlayerData.profession(p), 0.0);
        CompoundTag pt = p.getPersistentData().getCompound("imcraftprof_peso");
        l += pt.getDouble("musc") * 10;
        if (Peso.activo()) l += switch (Peso.rango(p)) {
            case Peso.DESNUTRIDO -> -6;
            case Peso.BAJO -> -3;
            case Peso.OBESO -> -2;
            default -> 0;
        };
        java.util.List<String> r = PlayerData.traits(p);
        if (r.contains("fuerte")) l += 4;
        if (r.contains("robusto")) l += 3;
        if (r.contains("atletico")) l += 3;
        if (r.contains("en_forma")) l += 2;
        if (r.contains("debil")) l -= 4;
        if (r.contains("fuera_de_forma")) l -= 2;
        if (r.contains("sedentario")) l -= 2;
        return Math.max(8, l);
    }

    public static int nivel(double carga, double limite) {
        double r = carga / Math.max(1, limite);
        return r <= 1 ? 0 : r <= 1.5 ? 1 : r <= 2 ? 2 : 3;
    }

    // ------------------------------------------------------------------ efectos

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        double[] u = ULTIMO.get(p.getUUID());
        int nv = u == null ? 0 : (int) u[2];
        boolean creativo = p.isCreative() || p.isSpectator();
        if (!activa() || creativo) nv = 0;
        // cansancio al moverte cargado (cada tick)
        if (nv > 0 && p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4)
            p.causeFoodExhaustion(CANSANCIO[nv] * (p.isSprinting() ? 2 : 1));
        if (nv >= 3 && p.isSprinting()) p.setSprinting(false);
        if (p.tickCount % 20 != 7) return;
        double carga = activa() && !creativo ? total(p) : 0, lim = limite(p);
        int n = activa() && !creativo ? nivel(carga, lim) : 0;
        if (u == null || n != (int) u[2]) {
            if (u != null && activa() && !creativo)
                p.displayClientMessage(Component.literal(n == 0 ? "Ya no vas tan cargado." : "Vas " + NIVELES[n].toLowerCase()
                        + String.format(Locale.ROOT, " (%.1f de %.0f kg).", carga, lim)).withStyle(n == 0 ? ChatFormatting.GREEN
                        : n == 1 ? ChatFormatting.YELLOW : n == 2 ? ChatFormatting.GOLD : ChatFormatting.RED), true);
            AttributeInstance vel = p.getAttribute(Attributes.MOVEMENT_SPEED);
            if (vel != null) {
                vel.removeModifier(VEL_ID);
                if (VEL[n] != 0) vel.addTransientModifier(new AttributeModifier(VEL_ID, "imcraftprof_carga", VEL[n],
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        if (u == null || Math.abs(carga - u[0]) >= 0.1 || Math.abs(lim - u[1]) >= 0.1 || n != (int) u[2]) {
            ULTIMO.put(p.getUUID(), new double[]{carga, lim, n});
            Network.sendTo(p, new CargaPacket((float) carga, (float) lim, activa() ? n : -1));
        }
    }

    @SubscribeEvent
    public static void onCaida(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activa()) return;
        double[] u = ULTIMO.get(p.getUUID());
        if (u != null && u[2] > 0) e.setDamageMultiplier(e.getDamageMultiplier() * CAIDA[(int) u[2]]);
    }

    @SubscribeEvent
    public static void onSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        ULTIMO.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        ULTIMO.remove(e.getEntity().getUUID());
        AttributeInstance vel = e.getEntity().getAttribute(Attributes.MOVEMENT_SPEED);
        if (vel != null) vel.removeModifier(VEL_ID);
    }

    private Carga() {}
}
