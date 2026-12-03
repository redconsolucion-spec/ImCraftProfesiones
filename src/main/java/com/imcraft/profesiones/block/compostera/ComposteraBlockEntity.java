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
 * (dura un día) la adelantan; voltearla con pala, una vez al día, la adelanta un cuarto. Lista: 1 abono (polvo de hueso)
 * por cada {@code composta_puntos_abono} puntos. Sin riesgo.
 */
public class ComposteraBlockEntity extends BlockEntity {

    private static final long DIA = 24000;
    private int verdes, secos;
    private long progreso, mojadaHasta, volteada = -DIA;
    private boolean lista;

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
            int n = Math.max(1, total() / Math.max(1, a.composta_puntos_abono));
            ItemStack ab = new ItemStack(Items.BONE_MEAL, n);
            if (!p.getInventory().add(ab)) p.drop(ab, false);
            verdes = secos = 0;
            progreso = 0;
            lista = false;
            sl.playSound(null, worldPosition, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1F, 1F);
            if (p instanceof ServerPlayer sp) Conocimiento.intento(sp, "huerto", 0);
            msg(p, "Sacaste " + n + " de abono.", ChatFormatting.GREEN);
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
                    + (total() < a.composta_minimo ? " · le falta para empezar" : ""), ChatFormatting.GRAY);
            return;
        }
        if (mano.getItem() instanceof ShovelItem) {
            if (total() < a.composta_minimo) {
                msg(p, "Todavía no hay qué voltear.", ChatFormatting.GRAY);
                return;
            }
            if (ahora - volteada < DIA) {
                msg(p, "Ya la volteaste hoy.", ChatFormatting.GRAY);
                return;
            }
            volteada = ahora;
            progreso += Math.max(1200, a.composta_ticks) / 4;
            mano.hurtAndBreak(1, p, x -> {});
            sl.playSound(null, worldPosition, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1F, 0.8F);
            msg(p, "Volteaste la composta: se airea y madura más rápido.", ChatFormatting.GREEN);
            revisar(sl);
            cambio();
            return;
        }
        if (mano.is(Items.WATER_BUCKET)) {
            mojadaHasta = ahora + DIA;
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
        if (sl.getGameTime() < mojadaHasta || sl.isRainingAt(worldPosition.above())) vel *= 1.25;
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
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        verdes = t.getInt("verdes");
        secos = t.getInt("secos");
        progreso = t.getLong("progreso");
        mojadaHasta = t.getLong("mojada");
        volteada = t.contains("volteada") ? t.getLong("volteada") : -DIA;
        lista = t.getBoolean("lista");
    }
}
