package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Aceite para el biodiésel (5.15.3a): de qué sale ({@code aceite_fuentes}: objetos por litro con la prensa eléctrica),
 * aceite usado de las estufas (clic con botellas vacías; una vez por estufa, más en las cocinas de restaurante) y la
 * glicerina que sale al hacer biodiésel.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Aceite {

    private static List<String> fuentesDe;
    private static Map<String, Double> fuentes = new HashMap<>();
    private static List<String> estufasDe;
    private static List<Pattern> estufas = List.of();

    private Aceite() {}

    /** Objetos que hacen falta para 1 L con la prensa eléctrica (0 = no da aceite). */
    public static double porLitro(ItemStack st) {
        if (st.isEmpty()) return 0;
        List<String> l = KitConfig.settings().aceite_fuentes;
        if (l != fuentesDe) {
            fuentesDe = l;
            Map<String, Double> m = new HashMap<>();
            if (l != null) for (String x : l) {
                int i = x.lastIndexOf('=');
                if (i <= 0) continue;
                try {
                    m.put(x.substring(0, i).trim(), Double.parseDouble(x.substring(i + 1).trim()));
                } catch (NumberFormatException ignored) {}
            }
            fuentes = m;
        }
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        Double n = rl == null ? null : fuentes.get(rl.toString());
        return n == null || n <= 0 ? 0 : n;
    }

    /** ¿Es estufa, horno, parrilla o freidora (según {@code aceite_estufas})? */
    public static boolean esEstufa(Block b) {
        List<String> l = KitConfig.settings().aceite_estufas;
        if (l != estufasDe) {
            estufasDe = l;
            List<Pattern> ps = new ArrayList<>();
            if (l != null) for (String x : l) {
                try {
                    ps.add(Pattern.compile(x.trim()));
                } catch (Exception ignored) {}
            }
            estufas = ps;
        }
        ResourceLocation rl = ForgeRegistries.BLOCKS.getKey(b);
        if (rl == null || rl.getNamespace().equals("chipped") || rl.getPath().contains("hood") || rl.getPath().contains("grille")) return false;
        String s = rl.toString();
        for (Pattern p : estufas) if (p.matcher(s).matches()) return true;
        return false;
    }

    // ------------------------------------------------------------------ aceite usado de las estufas

    @SubscribeEvent
    public static void onClic(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel l)) return;
        ItemStack mano = e.getItemStack();
        if (!mano.is(Items.GLASS_BOTTLE)) return;
        BlockPos pos = e.getPos();
        if (!esEstufa(l.getBlockState(pos).getBlock())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        KitConfig.Ajustes a = KitConfig.settings();
        Estufas d = Estufas.get(l);
        double queda;
        if (d.queda.containsKey(pos.asLong())) queda = d.queda.get(pos.asLong());
        else {
            boolean restaurante = vecinas(l, pos) >= 2;
            queda = restaurante ? a.aceite_restaurante_min + l.random.nextInt(Math.max(1, a.aceite_restaurante_max - a.aceite_restaurante_min + 1))
                    : a.aceite_casa_min + l.random.nextInt(Math.max(1, a.aceite_casa_max - a.aceite_casa_min + 1));
            if (restaurante) p.displayClientMessage(Component.literal("Cocina de restaurante: aquí hay más aceite usado.").withStyle(ChatFormatting.GRAY), false);
        }
        int n = (int) Math.min(Math.floor(queda), mano.getCount());
        if (n <= 0) {
            d.poner(pos, 0);
            p.displayClientMessage(Component.literal("Esta estufa ya no tiene aceite que raspar.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!p.getAbilities().instabuild) mano.shrink(n);
        var usado = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID, "aceite_usado"));
        if (usado != null) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(usado, n));
        d.poner(pos, queda - n);
        l.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
        p.displayClientMessage(Component.literal("Juntaste " + n + " L de aceite usado" + (queda - n >= 1 ? " (aún queda)." : ".")).withStyle(ChatFormatting.YELLOW), true);
    }

    /** Otras estufas a 6 bloques (2 o más = cocina de restaurante). */
    private static int vecinas(ServerLevel l, BlockPos pos) {
        int n = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -6; dx <= 6; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -6; dz <= 6; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    q.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (l.isLoaded(q) && esEstufa(l.getBlockState(q).getBlock()) && ++n >= 2) return n;
                }
        return n;
    }

    /** Lo que le queda a cada estufa (las que no están aquí no se han raspado). */
    public static final class Estufas extends SavedData {
        static final String NAME = "imcraftprof_estufas";
        final Map<Long, Double> queda = new HashMap<>();

        static Estufas get(ServerLevel l) {
            return l.getDataStorage().computeIfAbsent(Estufas::load, Estufas::new, NAME);
        }

        static Estufas load(CompoundTag t) {
            Estufas e = new Estufas();
            long[] p = t.getLongArray("p");
            int[] q = t.getIntArray("q");
            for (int i = 0; i < Math.min(p.length, q.length); i++) e.queda.put(p[i], q[i] / 100.0);
            return e;
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            long[] p = new long[queda.size()];
            int[] q = new int[queda.size()];
            int i = 0;
            for (var en : queda.entrySet()) {
                p[i] = en.getKey();
                q[i++] = (int) Math.round(en.getValue() * 100);
            }
            t.putLongArray("p", p);
            t.putIntArray("q", q);
            return t;
        }

        void poner(BlockPos pos, double v) {
            queda.put(pos.asLong(), v);
            setDirty();
        }
    }

    // ------------------------------------------------------------------ biodiésel: glicerina y la botella que sobra

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ItemStack hecho = e.getCrafting();
        if (hecho.isEmpty()) return;   // salió mal (Conocimiento lo deja en 0)
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(hecho.getItem());
        if (rl == null || !rl.toString().equals("imcraftprof:biodiesel")) return;
        var gli = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID, "glicerina"));
        if (gli != null) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(gli));
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.GLASS_BOTTLE));   // 6 botellas entran, salen 4 + glicerina
    }

    // ------------------------------------------------------------------ ayuda en la descripción

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        double n = porLitro(e.getItemStack());
        if (n <= 0) return;
        e.getToolTip().add(Component.literal(String.format(Locale.ROOT, "Aceite: %s por litro (prensa eléctrica; a mano el doble)",
                n == Math.floor(n) ? String.valueOf((int) n) : String.format(Locale.ROOT, "%.1f", n))).withStyle(ChatFormatting.DARK_GREEN));
    }

    @Nullable
    public static net.minecraft.world.item.Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID, id));
    }
}
