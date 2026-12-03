package com.imcraft.profesiones.block.ahumador;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Comida;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo crudo sale cocido y ahumado (se echa a perder muy lento). Gasta 1 de leña cada {@link #TICKS_LENA} ticks prendido;
 * sin leña se apaga y se queda donde iba. La falla de Cocina al prender: a veces sale mal ahumado o quemado.
 * Mientras está prendido el humo atrae zombies.
 */
public class AhumadorBlockEntity extends BlockEntity {

    public static final int LUGARES = 8, MAX_PIEZAS = 16, MAX_LENA = 32, TICKS_LENA = 1200;
    private final NonNullList<ItemStack> items = NonNullList.withSize(LUGARES, ItemStack.EMPTY);
    private int lena, progreso, quemando;
    private float falla;
    private boolean listo;

    public AhumadorBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.AHUMADOR_BE.get(), pos, st);
    }

    private boolean prendido() {
        return getBlockState().getValue(AhumadorBlock.PRENDIDO);
    }

    private void prender(boolean si) {
        if (level != null) level.setBlock(worldPosition, getBlockState().setValue(AhumadorBlock.PRENDIDO, si), 3);
    }

    private int piezas() {
        int n = 0;
        for (ItemStack x : items) n += x.getCount();
        return n;
    }

    private static int valorLena(ItemStack st) {
        if (st.is(ItemTags.LOGS_THAT_BURN)) return 4;
        if (st.is(Items.CHARCOAL)) return 4;
        if (st.is(ItemTags.PLANKS)) return 1;
        return 0;
    }

    private int meta() {
        return Math.max(200, KitConfig.settings().comida_ahumado_ticks);
    }

    private String estado() {
        if (prendido()) return "Ahumando: " + Math.min(99, progreso * 100 / meta()) + " % · leña: " + lena;
        if (listo) return "Listo: saca lo ahumado con la mano vacía.";
        if (piezas() == 0) return "Ahumador vacío: mete carne o pescado (hasta " + MAX_PIEZAS + "), leña y préndelo con encendedor.";
        return "Piezas: " + piezas() + " · leña: " + lena + (progreso > 0 ? " · va en " + progreso * 100 / meta() + " %" : "")
                + ". Préndelo con encendedor.";
    }

    void usar(Player p) {
        if (!(level instanceof ServerLevel sl)) return;
        ItemStack mano = p.getMainHandItem();
        int v = valorLena(mano);
        if (v > 0) {
            if (lena + v > MAX_LENA) {
                p.displayClientMessage(Component.literal("Ya no cabe más leña.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            lena += v;
            if (!p.getAbilities().instabuild) mano.shrink(1);
            sl.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1F, 0.9F);
            setChanged();
            p.displayClientMessage(Component.literal(estado()).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (mano.is(Items.FLINT_AND_STEEL) || mano.is(Items.FIRE_CHARGE)) {
            if (prendido()) {
                p.displayClientMessage(Component.literal(estado()).withStyle(ChatFormatting.GRAY), true);
            } else if (piezas() == 0 || listo) {
                p.displayClientMessage(Component.literal(listo ? "Primero saca lo que ya está listo." : "No tiene nada que ahumar.")
                        .withStyle(ChatFormatting.GRAY), true);
            } else if (lena <= 0) {
                p.displayClientMessage(Component.literal("Le falta leña (troncos, tablones o carbón).").withStyle(ChatFormatting.GRAY), true);
            } else {
                if (p instanceof ServerPlayer sp) {
                    double f = Conocimiento.falla(sp, "cocina");
                    Conocimiento.intento(sp, "cocina", f);
                    falla = (float) f;
                    if (f > 0) sp.displayClientMessage(Component.literal("No sabes bien cómo ahumar: algo puede salir mal ("
                            + Math.round(f * 100) + " %).").withStyle(ChatFormatting.GOLD), false);
                }
                if (mano.is(Items.FIRE_CHARGE)) {
                    if (!p.getAbilities().instabuild) mano.shrink(1);
                } else {
                    mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
                }
                sl.playSound(null, worldPosition, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, 1F);
                prender(true);
                setChanged();
            }
            return;
        }
        if (!mano.isEmpty() && Comida.esCarneOPescado(mano)) {
            if (prendido() || listo) {
                p.displayClientMessage(Component.literal(prendido() ? "Está prendido: espera a que termine." : "Primero saca lo que ya está listo.")
                        .withStyle(ChatFormatting.GRAY), true);
                return;
            }
            if (Comida.ahumada(mano)) {
                p.displayClientMessage(Component.literal("Eso ya está ahumado.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            int cabe = MAX_PIEZAS - piezas();
            for (int i = 0; i < LUGARES && cabe > 0 && !mano.isEmpty(); i++) {
                ItemStack x = items.get(i);
                if (x.isEmpty()) {
                    int n = Math.min(cabe, mano.getCount());
                    items.set(i, mano.split(n));
                    cabe -= n;
                } else if (ItemStack.isSameItemSameTags(x, mano)) {
                    int n = Math.min(cabe, Math.min(mano.getCount(), x.getMaxStackSize() - x.getCount()));
                    x.grow(n);
                    mano.shrink(n);
                    cabe -= n;
                }
            }
            progreso = 0;
            setChanged();
            p.displayClientMessage(Component.literal(estado()).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (mano.isEmpty() && !prendido() && piezas() > 0) {
            for (int i = 0; i < LUGARES; i++) {
                ItemStack x = items.get(i);
                if (x.isEmpty()) continue;
                if (!p.getInventory().add(x)) p.drop(x, false);
                items.set(i, ItemStack.EMPTY);
            }
            listo = false;
            progreso = 0;
            setChanged();
            return;
        }
        p.displayClientMessage(Component.literal(estado()).withStyle(ChatFormatting.GRAY), true);
    }

    void soltar() {
        if (level == null) return;
        for (ItemStack x : items) if (!x.isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), x);
        items.clear();
    }

    void tick() {
        if (!(level instanceof ServerLevel sl) || !prendido() || sl.getGameTime() % 20 != 0) return;
        if (lena <= 0) {
            prender(false);
            sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1F);
            setChanged();
            return;
        }
        progreso += 20;
        quemando += 20;
        if (quemando >= TICKS_LENA) {
            quemando = 0;
            lena--;
        }
        // el humo se ve de lejos: los zombies sin presa vienen a ver
        if (sl.getGameTime() % 200 == 0) {
            for (Zombie z : sl.getEntitiesOfClass(Zombie.class, new AABB(worldPosition).inflate(40), z -> z.isAlive() && z.getTarget() == null))
                z.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, 0.9);
        }
        if (progreso >= meta()) terminar(sl);
        setChanged();
    }

    private void terminar(ServerLevel sl) {
        List<ItemStack> sobras = new ArrayList<>();
        int mal = 0, quemadas = 0;
        for (int i = 0; i < LUGARES; i++) {
            ItemStack x = items.get(i);
            if (x.isEmpty()) continue;
            ItemStack out = cocido(sl, x);
            Comida.heredar(sl, out, List.of(x));
            float r = sl.random.nextFloat();
            if (r < falla * 0.25F) {
                Comida.marcar(out, "qm");
                quemadas += out.getCount();
            } else if (r < falla * 0.6F) {
                mal += out.getCount();
            } else {
                Comida.marcar(out, "ah");
            }
            items.set(i, Comida.revisarYa(sl, out, sobras));
        }
        for (ItemStack s : sobras) Containers.dropItemStack(sl, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), s);
        prender(false);
        listo = true;
        progreso = 0;
        sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.2F);
        if (mal + quemadas > 0) {
            for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(16)))
                p.displayClientMessage(Component.literal("El ahumado salió disparejo: " + (quemadas > 0 ? quemadas + " quemadas" : "")
                        + (quemadas > 0 && mal > 0 ? ", " : "") + (mal > 0 ? mal + " mal ahumadas" : "") + ".").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Lo crudo se cocina (receta del ahumador o del horno); lo ya cocido se queda igual. */
    private static ItemStack cocido(ServerLevel sl, ItemStack x) {
        SimpleContainer c = new SimpleContainer(x.copyWithCount(1));
        ItemStack r = sl.getRecipeManager().getRecipeFor(RecipeType.SMOKING, c, sl).map(rc -> rc.getResultItem(sl.registryAccess()))
                .or(() -> sl.getRecipeManager().getRecipeFor(RecipeType.SMELTING, c, sl).map(rc -> rc.getResultItem(sl.registryAccess())))
                .orElse(ItemStack.EMPTY);
        if (r.isEmpty() || !r.isEdible()) {
            ItemStack out = x.copy();
            return out;
        }
        ItemStack out = r.copy();
        out.setCount(Math.min(out.getMaxStackSize(), r.getCount() * x.getCount()));
        // conserva la sal
        if (Comida.salada(x)) Comida.marcar(out, "sa");
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        ContainerHelper.saveAllItems(t, items);
        t.putInt("lena", lena);
        t.putInt("progreso", progreso);
        t.putInt("quemando", quemando);
        t.putFloat("falla", falla);
        t.putBoolean("listo", listo);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        items.clear();
        ContainerHelper.loadAllItems(t, items);
        lena = t.getInt("lena");
        progreso = t.getInt("progreso");
        quemando = t.getInt("quemando");
        falla = t.getFloat("falla");
        listo = t.getBoolean("listo");
    }
}
