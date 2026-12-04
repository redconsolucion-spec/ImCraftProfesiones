package com.imcraft.profesiones.block.quimica;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.TanqueItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Biodigestor: se le echan desechos orgánicos (todo lo que va en una composta). Con el tiempo hace gas (para llenar
 * tanques vacíos o de gas) y abono (polvo de hueso). Muy lleno y con fuego cerca puede explotar.
 * Alambique: papas, trigo, caña, betabel, manzanas, moras, melón o zanahorias + una cubeta de agua; con fuego debajo
 * (fogata, fuego, magma) fermenta y destila etanol. Se saca con botellas de vidrio.
 */
public class ProcesoBlockEntity extends BlockEntity {

    public static final int MAX_MATERIA = 128, MAX_GAS = 64, MAX_ABONO = 32, MAX_CARGA = 32, MAX_ETANOL = 16;
    private static final Set<Item> FERMENTA = Set.of(Items.POTATO, Items.WHEAT, Items.SUGAR_CANE, Items.BEETROOT, Items.APPLE,
            Items.SWEET_BERRIES, Items.MELON_SLICE, Items.CARROT, Items.GLOW_BERRIES);

    /** Biodigestor: materia (en "puntos" de composta), gas, abono. Alambique: carga, agua, etanol. */
    int materia, gas, abono, carga, etanol, progreso;
    boolean agua;

    public ProcesoBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.PROCESO_BE.get(), pos, st);
    }

    private boolean alambique() {
        return getBlockState().getBlock() instanceof ProcesoBlock pb && pb.tipo.equals("alambique");
    }

    void usar(Player p, InteractionHand hand) {
        ItemStack mano = p.getItemInHand(hand);
        boolean crea = p.getAbilities().instabuild;
        if (alambique()) {
            if (FERMENTA.contains(mano.getItem())) {
                int n = Math.min(MAX_CARGA - carga, mano.getCount());
                if (n <= 0) { msg(p, "Ya está lleno (" + MAX_CARGA + ")."); return; }
                carga += n;
                if (!crea) mano.shrink(n);
                setChanged();
                msg(p, "Mosto: " + carga + " de " + MAX_CARGA + (agua ? "" : ". Falta una cubeta de agua."));
                return;
            }
            if (mano.is(Items.WATER_BUCKET) && !agua) {
                agua = true;
                if (!crea) p.setItemInHand(hand, new ItemStack(Items.BUCKET));
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1F, 1F);
                setChanged();
                msg(p, "Le pusiste agua.");
                return;
            }
            if (mano.is(Items.GLASS_BOTTLE) && etanol > 0) {
                etanol--;
                if (!crea) mano.shrink(1);
                ItemStack et = new ItemStack(ModItems.ETANOL.get());
                if (p instanceof net.minecraft.server.level.ServerPlayer sp
                        && com.imcraft.profesiones.server.Conocimiento.intento(sp, "quimica", com.imcraft.profesiones.server.Conocimiento.falla(sp, et))) {
                    et.getOrCreateTag().putBoolean("malo", true);
                    msg(p, "Este salió malo (con metanol): mejor no te lo tomes.");
                }
                if (!p.getInventory().add(et)) p.drop(et, false);
                level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1F, 1F);
                setChanged();
                return;
            }
            msg(p, "Mosto: " + carga + " · agua: " + (agua ? "sí" : "no") + " · etanol: " + etanol + " (sácalo con botellas)"
                    + (calor() ? "" : " · necesita fuego debajo (fogata, fuego o magma)"));
            return;
        }
        // Biodigestor
        float valor = ComposterBlock.COMPOSTABLES.getFloat(mano.getItem());
        if (valor <= 0 && (mano.is(Items.ROTTEN_FLESH) || mano.is(Items.SPIDER_EYE) || mano.is(Items.POISONOUS_POTATO))) valor = 0.65F;
        if (valor > 0) {
            int cabe = (int) ((MAX_MATERIA - materia) / Math.max(1, Math.round(valor * 4)));
            int n = Math.min(cabe, mano.getCount());
            if (n <= 0) { msg(p, "Ya está lleno de desechos."); return; }
            materia += n * Math.max(1, Math.round(valor * 4));
            if (!crea) mano.shrink(n);
            if (p instanceof net.minecraft.server.level.ServerPlayer sp && com.imcraft.profesiones.server.Conocimiento.intento(sp, "huerto",
                    com.imcraft.profesiones.server.Conocimiento.falla(sp, new ItemStack(Items.BONE_MEAL))) && sp.getRandom().nextFloat() < 0.4F) {
                materia /= 2;
                level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1F, 0.6F);
                setChanged();
                msg(p, "Le echaste algo mal y se agrió la mitad (no sabes bien cómo funciona).");
                return;
            }
            level.playSound(null, worldPosition, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1F, 0.8F);
            setChanged();
            msg(p, "Desechos: " + materia + " de " + MAX_MATERIA + " · gas: " + gas + " · abono: " + abono);
            return;
        }
        if ((mano.is(ModItems.TANQUE_VACIO.get()) || (mano.getItem() instanceof TanqueItem t && t.gas.equals("gas"))) && gas > 0) {
            ItemStack tq = mano.is(ModItems.TANQUE_VACIO.get()) ? new ItemStack(ModItems.TANQUE_GAS.get()) : mano;
            if (mano.is(ModItems.TANQUE_VACIO.get())) tq.setDamageValue(tq.getMaxDamage());
            int falta = tq.getDamageValue();
            int pasa = Math.min(falta, gas);
            if (pasa <= 0) { msg(p, "El tanque ya está lleno."); return; }
            tq.setDamageValue(falta - pasa);
            gas -= pasa;
            if (mano.is(ModItems.TANQUE_VACIO.get())) {
                if (!crea) mano.shrink(1);
                if (!p.getInventory().add(tq)) p.drop(tq, false);
            }
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
            setChanged();
            msg(p, "Llenaste el tanque con " + pasa + " de gas. Quedan " + gas + ".");
            return;
        }
        if (mano.isEmpty() && abono > 0) {
            ItemStack ab = new ItemStack(Items.BONE_MEAL, abono);
            if (!p.getInventory().add(ab)) p.drop(ab, false);
            msg(p, "Sacaste " + abono + " de abono.");
            abono = 0;
            setChanged();
            return;
        }
        msg(p, "Desechos: " + materia + " · gas: " + gas + " de " + MAX_GAS + " (llena tanques vacíos o de gas) · abono: " + abono
                + " (mano vacía)");
    }

    private static void msg(Player p, String s) {
        p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.GRAY), true);
    }

    private boolean calor() {
        if (level == null) return false;
        BlockState b = level.getBlockState(worldPosition.below());
        return (b.getBlock() instanceof CampfireBlock && b.getValue(CampfireBlock.LIT)) || b.is(BlockTags.FIRE) || b.is(Blocks.MAGMA_BLOCK)
                || b.is(Blocks.LAVA);
    }

    /** 5.15.5: el generador de biogás pegado saca gas del biodigestor. */
    public int sacarGas(int n) {
        if (alambique()) return 0;
        int q = Math.min(n, gas);
        gas -= q;
        if (q > 0) setChanged();
        return q;
    }

    public static void tick(Level lvl, BlockPos pos, BlockState st, ProcesoBlockEntity be) {
        boolean activo;
        if (be.alambique()) {
            activo = be.agua && be.carga >= 4 && be.etanol < MAX_ETANOL && be.calor();
            if (activo && ++be.progreso >= 400) {      // 20 s por botella
                be.progreso = 0;
                be.carga -= 4;
                be.etanol++;
                if (be.carga < 4 && lvl.random.nextFloat() < 0.5F) be.agua = false;   // se gasta el agua
                be.setChanged();
            }
        } else {
            activo = be.materia >= 4 && (be.gas < MAX_GAS || be.abono < MAX_ABONO);
            if (activo && ++be.progreso >= 300) {      // 15 s
                be.progreso = 0;
                be.materia -= 4;
                if (be.gas < MAX_GAS) be.gas++;
                if (lvl.random.nextInt(3) == 0 && be.abono < MAX_ABONO) be.abono++;
                be.setChanged();
            }
            // Fuga: muy lleno y con fuego cerca
            if (be.gas >= 48 && lvl.getGameTime() % 20 == 0 && hayFuego(lvl, pos) && lvl.random.nextFloat() < 0.01F) {
                lvl.removeBlock(pos, false);
                lvl.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5F, true, Level.ExplosionInteraction.BLOCK);
                return;
            }
        }
        if (st.getValue(ProcesoBlock.ACTIVO) != activo) lvl.setBlock(pos, st.setValue(ProcesoBlock.ACTIVO, activo), 3);
    }

    private static boolean hayFuego(Level lvl, BlockPos pos) {
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 2, 3))) {
            BlockState s = lvl.getBlockState(b);
            if (s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT))) return true;
        }
        return false;
    }

    void soltar() {
        if (level == null) return;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5;
        if (abono > 0) Containers.dropItemStack(level, x, y, z, new ItemStack(Items.BONE_MEAL, abono));
        if (etanol > 0) Containers.dropItemStack(level, x, y, z, new ItemStack(ModItems.ETANOL.get(), etanol));
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("materia", materia);
        t.putInt("gas", gas);
        t.putInt("abono", abono);
        t.putInt("carga", carga);
        t.putInt("etanol", etanol);
        t.putInt("progreso", progreso);
        t.putBoolean("agua", agua);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        materia = t.getInt("materia");
        gas = t.getInt("gas");
        abono = t.getInt("abono");
        carga = t.getInt("carga");
        etanol = t.getInt("etanol");
        progreso = t.getInt("progreso");
        agua = t.getBoolean("agua");
    }
}
