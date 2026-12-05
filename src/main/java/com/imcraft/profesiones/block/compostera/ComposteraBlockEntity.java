package com.imcraft.profesiones.block.compostera;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Verdes (comida, restos, plantas) y secos (palos, papel, hojas, paja, ceniza, tablones) en puntos (tope {@code composta_capacidad}).
 * Madura en {@code composta_ticks} si está bien mezclada (mitad y mitad); desbalanceada solo va más lenta. Lluvia o agua
 * (dura un día) la adelantan; voltearla con pala, una vez al día, la adelanta un cuarto. Lista: composta (5.10) con calidad
 * según cómo se cuidó (mezcla promedio, volteos, humedad, variedad); más calidad = más composta por punto. Sin riesgo.
 */
public class ComposteraBlockEntity extends BlockEntity {

    private int verdes, secos;
    private long progreso, mojadaHasta, volteada = -24000;
    private boolean lista;
    /** 5.10: para la calidad: suma de la mezcla y de la humedad por segundo, segundos, volteos y lo distinto que se echó. */
    private double sumaMezcla, sumaHumeda;
    private int segundos, volteos;
    private final java.util.Set<String> variedad = new java.util.HashSet<>();

    public ComposteraBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.COMPOSTERA_BE.get(), pos, st);
    }

    /** Puntos de seco que da un objeto (0 = no es seco). */
    static int seco(ItemStack st) {
        if (st.is(Items.STICK) || st.is(Items.PAPER) || st.is(Items.DEAD_BUSH) || st.is(ModItems.CENIZA.get())) return 1;
        if (st.is(ItemTags.LEAVES) || st.is(ItemTags.PLANKS) || st.is(Items.WHEAT) || st.is(Items.BAMBOO) || st.is(Items.SUGAR_CANE)) return 2;
        if (st.is(Items.HAY_BLOCK)) return 9;
        var id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String p = id == null ? "" : id.getPath();
        return p.contains("sawdust") || p.contains("aserrin") || p.contains("straw") || p.contains("paja") || p.contains("cardboard")
                || p.contains("carton") || p.contains("bark") || p.contains("corteza") ? 1 : 0;
    }

    /** Puntos de verde que da un objeto (0 = no es verde). */
    static int verde(ItemStack st) {
        if (st.is(ModItems.COMIDA_PODRIDA.get())) return 4;
        if (st.is(Items.ROTTEN_FLESH)) return 3;
        if (st.is(Items.BONE)) return 2;
        if (st.is(Items.BONE_MEAL)) return 0;
        float c = ComposterBlock.COMPOSTABLES.getFloat(st.getItem());
        if (c > 0) return Math.max(1, Math.round(c * 4));
        if (st.isEdible()) return 2;
        var id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String p = id == null ? "" : id.getPath();
        return p.contains("peel") || p.contains("cascara") || p.contains("scrap") || p.contains("rotten") ? 1 : 0;
    }

    private int total() {
        return verdes + secos;
    }

    /** 1 = bien mezclada; baja hasta 0.4 si es puro verde o puro seco. */
    private double mezcla() {
        if (total() == 0) return 0;
        double r = verdes / (double) total();
        return Math.max(0.4, 1 - Math.abs(r - 0.5) * 1.2);
    }

    /** 0 pobre … 3 excelente. */
    int calidad() {
        double mez = segundos == 0 ? mezcla() : sumaMezcla / segundos;
        double hum = segundos == 0 ? 0 : sumaHumeda / segundos;
        double score = 0.4 * mez + 0.25 * Math.min(1, volteos / 3.0) + 0.15 * hum + 0.2 * Math.min(1, variedad.size() / 6.0);
        return score < 0.45 ? 0 : score < 0.65 ? 1 : score < 0.82 ? 2 : 3;
    }

    private void reiniciar() {
        verdes = secos = 0;
        progreso = 0;
        lista = false;
        sumaMezcla = sumaHumeda = 0;
        segundos = volteos = 0;
        variedad.clear();
    }

    void usar(Player p) {
        if (!(level instanceof ServerLevel sl)) return;
        KitConfig.Ajustes a = KitConfig.settings();
        ItemStack mano = p.getMainHandItem();
        long ahora = sl.getGameTime();
        if (lista) {
            if (!mano.isEmpty()) {
                msg(p, "Ya está lista: saca el abono con la mano vacía.", ChatFormatting.YELLOW);
                return;
            }
            int cal = calidad();
            java.util.List<Integer> pc = a.composta_puntos_calidad;
            int por = pc == null || pc.isEmpty() ? 4 : pc.get(Math.min(pc.size() - 1, cal));
            int n = Math.max(1, total() / Math.max(1, por));
            ItemStack ab = com.imcraft.profesiones.item.CompostaItem.crear(cal, n);
            if (!p.getInventory().add(ab)) p.drop(ab, false);
            reiniciar();
            sl.playSound(null, worldPosition, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1F, 1F);
            if (p instanceof ServerPlayer sp) Conocimiento.intento(sp, "huerto", 0);
            msg(p, "Sacaste " + n + " de composta " + com.imcraft.profesiones.item.CompostaItem.CALIDAD[cal] + ".", ChatFormatting.GREEN);
            cambio();
            return;
        }
        if (mano.isEmpty()) {
            if (total() == 0) {
                msg(p, "Está vacía: échale restos de comida, plantas, palos, papel u hojas.", ChatFormatting.GRAY);
                return;
            }
            double r = verdes / (double) total();
            String mez = r > 0.7 ? "muy verde (échale secos: palos, papel, hojas, paja)" : r < 0.3 ? "muy seca (échale verdes: restos, plantas)" : "bien mezclada";
            long meta = Math.max(1200, a.composta_ticks);
            msg(p, "Composta: " + total() + " de " + a.composta_capacidad + " · " + mez + " · va al " + Math.min(99, progreso * 100 / meta) + " %"
                    + (ahora < mojadaHasta || sl.isRainingAt(worldPosition.above()) ? " · húmeda" : "")
                    + (total() < a.composta_minimo ? " · le falta para empezar" : " · calidad: " + com.imcraft.profesiones.item.CompostaItem.CALIDAD[calidad()]),
                    ChatFormatting.GRAY);
            return;
        }
        if (mano.getItem() instanceof ShovelItem) {
            if (total() < a.composta_minimo) {
                msg(p, "Todavía no hay qué voltear.", ChatFormatting.GRAY);
                return;
            }
            if (ahora - volteada < com.imcraft.profesiones.server.Tiempo.dia()) {
                msg(p, "Ya la volteaste hoy.", ChatFormatting.GRAY);
                return;
            }
            volteada = ahora;
            volteos++;
            progreso += Math.max(1200, a.composta_ticks) / 4;
            mano.hurtAndBreak(1, p, x -> {});
            sl.playSound(null, worldPosition, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1F, 0.8F);
            msg(p, "Volteaste la composta: se airea, madura más rápido y sale mejor.", ChatFormatting.GREEN);
            revisar(sl);
            cambio();
            return;
        }
        if (mano.is(Items.WATER_BUCKET)) {
            mojadaHasta = ahora + com.imcraft.profesiones.server.Tiempo.dia();
            if (!p.getAbilities().instabuild) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            sl.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1F, 1F);
            msg(p, "La mojaste: madura más rápido un día.", ChatFormatting.GREEN);
            cambio();
            return;
        }
        int s = seco(mano), v = s > 0 ? 0 : verde(mano);
        if (v == 0 && s == 0) {
            msg(p, "Eso no sirve para composta.", ChatFormatting.GRAY);
            return;
        }
        int cabe = a.composta_capacidad - total();
        if (cabe < Math.max(v, s)) {
            msg(p, "Ya no cabe más.", ChatFormatting.GRAY);
            return;
        }
        // con mayúsculas echa todo lo que quepa de la pila
        int n = p.isShiftKeyDown() ? Math.min(mano.getCount(), cabe / Math.max(v, s)) : 1;
        verdes += v * n;
        secos += s * n;
        var idEchado = ForgeRegistries.ITEMS.getKey(mano.getItem());
        if (idEchado != null && variedad.size() < 12) variedad.add(idEchado.toString());
        if (!p.getAbilities().instabuild) {
            ItemStack resto = mano.hasCraftingRemainingItem() ? mano.getCraftingRemainingItem().copyWithCount(n) : ItemStack.EMPTY;
            mano.shrink(n);
            if (!resto.isEmpty() && !p.getInventory().add(resto)) p.drop(resto, false);
        }
        sl.playSound(null, worldPosition, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1F, 1F);
        cambio();
    }

    void tick() {
        if (!(level instanceof ServerLevel sl) || sl.getGameTime() % 20 != 0 || lista) return;
        KitConfig.Ajustes a = KitConfig.settings();
        if (total() < a.composta_minimo) return;
        double vel = mezcla();
        boolean humeda = sl.getGameTime() < mojadaHasta || sl.isRainingAt(worldPosition.above());
        if (humeda) vel *= 1.25;
        sumaMezcla += mezcla();
        if (humeda) sumaHumeda++;
        segundos++;
        progreso += Math.round(20 * vel);
        if (!revisar(sl)) setChanged();
    }

    private boolean revisar(ServerLevel sl) {
        if (progreso < Math.max(1200, KitConfig.settings().composta_ticks)) return false;
        lista = true;
        sl.playSound(null, worldPosition, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1F, 1F);
        cambio();
        return true;
    }

    private static void msg(Player p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }

    private void cambio() {
        setChanged();
        if (level == null) return;
        int cap = Math.max(1, KitConfig.settings().composta_capacidad);
        int nivel = lista ? 8 : total() == 0 ? 0 : Math.min(7, 1 + total() * 7 / cap);
        BlockState st = getBlockState();
        if (st.hasProperty(ComposteraBlock.NIVEL) && st.getValue(ComposteraBlock.NIVEL) != nivel)
            level.setBlock(worldPosition, st.setValue(ComposteraBlock.NIVEL, nivel), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("verdes", verdes);
        t.putInt("secos", secos);
        t.putLong("progreso", progreso);
        t.putLong("mojada", mojadaHasta);
        t.putLong("volteada", volteada);
        t.putBoolean("lista", lista);
        t.putDouble("sm", sumaMezcla);
        t.putDouble("sh", sumaHumeda);
        t.putInt("seg", segundos);
        t.putInt("vol", volteos);
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (String x : variedad) l.add(net.minecraft.nbt.StringTag.valueOf(x));
        t.put("var", l);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        verdes = t.getInt("verdes");
        secos = t.getInt("secos");
        progreso = t.getLong("progreso");
        mojadaHasta = t.getLong("mojada");
        volteada = t.contains("volteada") ? t.getLong("volteada") : -24000;
        lista = t.getBoolean("lista");
        sumaMezcla = t.getDouble("sm");
        sumaHumeda = t.getDouble("sh");
        segundos = t.getInt("seg");
        volteos = t.getInt("vol");
        variedad.clear();
        net.minecraft.nbt.ListTag l = t.getList("var", 8);
        for (int i = 0; i < l.size(); i++) variedad.add(l.getString(i));
    }
}
