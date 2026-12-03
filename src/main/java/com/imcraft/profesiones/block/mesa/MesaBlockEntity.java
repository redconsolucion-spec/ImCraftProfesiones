package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.data.MejorasMesa;
import com.imcraft.profesiones.data.Mesas;
import com.imcraft.profesiones.item.LimpiezaItem;
import com.imcraft.profesiones.item.MejoraItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Datos de una mesa: suciedad y desgaste (0 a 100; desgaste 100 = rota), 3 mejoras y un espacio de limpieza.
 * La fragua además guarda su horno: metal, combustible, molde, pieza, temperatura y crisol.
 */
public class MesaBlockEntity extends BlockEntity {

    public float suciedad = 0, desgaste = 0;

    /** 0-2 mejoras, 3 limpieza (o atizador en la fragua). */
    public final SimpleContainer extras = new SimpleContainer(4) {
        @Override
        public void setChanged() {
            super.setChanged();
            MesaBlockEntity.this.setChanged();
            actualizarMejoras();
        }
    };

    // ---- fragua
    /** 0-2 metal, 3 combustible, 4 molde, 5 pieza. */
    public final SimpleContainer horno = new SimpleContainer(6) {
        @Override
        public void setChanged() {
            super.setChanged();
            MesaBlockEntity.this.setChanged();
        }
    };
    public int temperatura = Fragua.TEMP_AMBIENTE, quema = 0, quemaMax = 0;
    public String metal = "";
    public int fundido = 0;
    /** Carbón mezclado con el hierro fundido (para volverlo acero). */
    public int carbono = 0;
    /** El metal del crisol se enfrió por debajo de su fusión (al recalentarlo suma escoria). */
    public boolean solido = false;
    /** Escoria (suciedad) que suma volver a fundir el metal que se solidificó en el crisol. */
    public static final float RECALENTAR_ESCORIA = 10F;
    public final int[] progreso = new int[3];
    /** Para la ventana: 0 no aplica, 1 con corriente, 2 sin corriente (soldadura con inverter). */
    public int energia = 0;
    /** 5.10.1: molino: hasta cuándo sigue girando la tanda anterior (no se guarda). */
    public long moliendoHasta = 0;
    /** 5.11: animación del molino en el cliente: hasta cuándo gira, velocidad (1 = mano) y ángulo de la muela. */
    public long girandoHasta = 0;
    public float velGiro = 1, anguloMuela = 0, ultimoPt = 0;
    public long ultimoTick = 0;

    /** Lo que ve la ventana: suciedad x10, desgaste x10, temperatura, quema, quemaMax, fundido, metal (índice), progreso. */
    public final ContainerData datos = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> Math.round(suciedad * 10);
                case 1 -> Math.round(desgaste * 10);
                case 2 -> temperatura;
                case 3 -> quema;
                case 4 -> quemaMax;
                case 5 -> fundido;
                case 6 -> indiceMetal(metal);
                case 7 -> Math.max(progreso[0], Math.max(progreso[1], progreso[2]));
                case 8 -> energia;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return 9;
        }
    };

    public static int indiceMetal(String m) {
        int i = 1;
        for (String k : Fragua.METALES.keySet()) {
            if (k.equals(m)) return i;
            i++;
        }
        return 0;
    }

    public static String metalDe(int indice) {
        int i = 1;
        for (String k : Fragua.METALES.keySet()) {
            if (i == indice) return k;
            i++;
        }
        return "";
    }

    public MesaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.MESA_BE.get(), pos, st);
    }

    public Mesas.Mesa mesa() {
        return getBlockState().getBlock() instanceof MesaBlock mb ? mb.mesa : Mesas.get("mesa_trabajo");
    }

    public boolean rota() {
        return desgaste >= 100;
    }

    /** ¿Tiene instalada la mejora del espacio i? */
    public boolean tiene(int i) {
        return activa(i) != null;
    }

    /** 5.11: la mejora del espacio i si está puesta y no está rota (la rota no hace nada). */
    @org.jetbrains.annotations.Nullable
    public net.minecraft.world.item.Item activa(int i) {
        ItemStack st = extras.getItem(i);
        return st.getItem() instanceof MejoraItem mi && !MejoraItem.rota(st) ? mi : null;
    }

    /** 0 vacío, 1 principal, 2 alternativa (para el modelo). */
    private int vista(int i) {
        if (!(extras.getItem(i).getItem() instanceof MejoraItem mi)) return 0;
        return MejorasMesa.principal(mi.mejora) ? 1 : 2;
    }

    public boolean tieneEspecial(String especial) {
        for (int i = 0; i < 3; i++) {
            if (activa(i) instanceof MejoraItem mi && mi.mejora.especial().equals(especial)) return true;
        }
        return false;
    }

    /** Multiplica los efectos de las mejoras instaladas: "accidentes", "fallas", "suciedad", "desgaste". */
    public double mult(String que) {
        double v = 1;
        for (int i = 0; i < 3; i++) {
            if (!(activa(i) instanceof MejoraItem mi)) continue;
            MejorasMesa.Mejora m = mi.mejora;
            if (m.especial().equals("motor") && energia != 1) continue; // 5.10: el motor sin luz no hace nada
            v *= switch (que) {
                case "accidentes" -> m.accidentes();
                case "fallas" -> m.fallas();
                case "suciedad" -> m.suciedad();
                case "desgaste" -> m.desgaste();
                default -> 1;
            };
        }
        return v;
    }

    public double rinde() {
        double r = 0;
        for (int i = 0; i < 3; i++)
            if (activa(i) instanceof MejoraItem mi && !(mi.mejora.especial().equals("motor") && energia != 1)) r += mi.mejora.rinde();
        return r;
    }

    public java.util.Set<String> exentos() {
        java.util.Set<String> s = new java.util.HashSet<>();
        for (int i = 0; i < 3; i++) if (activa(i) instanceof MejoraItem mi) s.addAll(mi.mejora.exentos());
        return s;
    }

    public void cambiar(float dSuciedad, float dDesgaste) {
        suciedad = Math.max(0, Math.min(100, suciedad + dSuciedad));
        desgaste = Math.max(0, Math.min(100, desgaste + dDesgaste));
        setChanged();
        actualizarEstado();
    }

    private void actualizarEstado() {
        if (level == null || level.isClientSide) return;
        BlockState st = getBlockState();
        int e = rota() || suciedad >= 90 ? 2 : suciedad >= 50 ? 1 : 0;
        if (st.hasProperty(MesaBlock.ESTADO) && st.getValue(MesaBlock.ESTADO) != e) {
            level.setBlock(worldPosition, st.setValue(MesaBlock.ESTADO, e), 3);
        }
    }

    /** Las mejoras puestas se ven en el modelo de la mesa (propiedades m0, m1, m2). */
    private void actualizarMejoras() {
        if (level == null || level.isClientSide) return;
        BlockState st = getBlockState();
        if (!st.hasProperty(MesaBlock.M0)) return;
        BlockState n = st.setValue(MesaBlock.M0, vista(0)).setValue(MesaBlock.M1, vista(1)).setValue(MesaBlock.M2, vista(2));
        if (n != st) level.setBlock(worldPosition, n, 3);
    }

    // ------------------------------------------------------------ 5.11: vida de las mejoras

    /** Al fabricar: cada mejora que trabaja gasta 1 uso × (1 + suciedad/100) × (1 + desgaste/100). Avisa al 10 % y al romperse. */
    public void gastarMejoras(@org.jetbrains.annotations.Nullable net.minecraft.server.level.ServerPlayer p) {
        if (!MejoraItem.vidaActiva()) return;
        double mult = Math.max(0, com.imcraft.profesiones.config.KitConfig.settings().mejoras_gasto_multiplicador);
        float n = (float) ((1 + suciedad / 100.0) * (1 + desgaste / 100.0) * mult);
        if (n <= 0) return;
        boolean cambio = false;
        for (int i = 0; i < 3; i++) {
            if (!(activa(i) instanceof MejoraItem mi)) continue;
            if (mi.mejora.especial().equals("motor") && energia != 1) continue; // sin luz no trabaja, no se gasta
            ItemStack st = extras.getItem(i);
            int r = MejoraItem.gastar(st, n);
            cambio = true;
            if (p == null || r == 0) continue;
            Mesas.Mesa m = mesa();
            if (r == 1) p.sendSystemMessage(net.minecraft.network.chat.Component.literal(mi.mejora.nombre() + " (" + m.nombre()
                    + ") ya casi no da: le queda 10 % de vida.").withStyle(net.minecraft.ChatFormatting.GOLD));
            else {
                p.sendSystemMessage(net.minecraft.network.chat.Component.literal(mi.mejora.nombre() + " (" + m.nombre()
                        + ") se rompió. Arréglala con " + LimpiezaItem.nombre(m.repuesto()) + " cuando la mesa no tenga desgaste.")
                        .withStyle(net.minecraft.ChatFormatting.RED));
                if (level != null) level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.8F, 0.9F);
            }
        }
        if (cambio) extras.setChanged();
    }

    /** Arregla la primera mejora rota (vida llena). true si arregló alguna. */
    public boolean arreglarMejora() {
        for (int i = 0; i < 3; i++) {
            ItemStack st = extras.getItem(i);
            if (MejoraItem.rota(st)) {
                MejoraItem.arreglar(st);
                extras.setChanged();
                return true;
            }
        }
        return false;
    }

    /** ¿Hay alguna mejora rota puesta? */
    public boolean hayMejoraRota() {
        for (int i = 0; i < 3; i++) if (MejoraItem.rota(extras.getItem(i))) return true;
        return false;
    }

    // ------------------------------------------------------------ cada tick (servidor)

    public static void tick(Level level, BlockPos pos, BlockState st, MesaBlockEntity be) {
        if (level.isClientSide) return;
        long t = level.getGameTime() + pos.asLong();
        if (t % 40 == 0) be.limpiar();
        if (t % 20 == 0 && level instanceof net.minecraft.server.level.ServerLevel sl) {
            be.energia = be.tieneEspecial("electrica") || be.tieneEspecial("motor") ? (com.imcraft.profesiones.server.Energia.hay(sl, pos) ? 1 : 2) : 0;
        }
        if (be.mesa().id().equals("fragua")) be.hornear();
    }

    /** El espacio de limpieza gasta una unidad cada 2 s mientras haya algo que limpiar o reparar. */
    private void limpiar() {
        ItemStack st = extras.getItem(3);
        if (!(st.getItem() instanceof LimpiezaItem li)) return;
        Mesas.Mesa m = mesa();
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        String id = rl == null ? "" : rl.toString();
        if (li.modo == LimpiezaItem.Modo.LIMPIAR) {
            if (suciedad < 1) return;
            float cuanto = m.limpiadores().contains(id) ? (id.equals("imcraftprof:trapo") ? 20 : 40) : (id.equals("imcraftprof:trapo") ? 12 : 0);
            if (cuanto <= 0) return;
            float antes = suciedad;
            cambiar(-cuanto, 0);
            // El atizador saca la escoria de la fragua como objeto
            if (id.equals("imcraftprof:atizador") && level != null) {
                int n = Math.max(1, Math.round((antes - suciedad) / 10F));
                net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1,
                        worldPosition.getZ() + 0.5, new ItemStack(com.imcraft.profesiones.item.ModItems.ESCORIA.get(), n));
            }
        } else {
            if (!m.repuesto().equals(id)) return;
            if (desgaste >= 1) cambiar(0, -60);
            else if (!arreglarMejora()) return; // 5.11: con la mesa sana, el repuesto arregla una mejora rota
        }
        if (st.isDamageableItem()) {
            if (st.getDamageValue() + 1 >= st.getMaxDamage()) extras.setItem(3, ItemStack.EMPTY);
            else st.setDamageValue(st.getDamageValue() + 1);
        } else {
            st.shrink(1);
        }
        extras.setChanged();
        if (level != null) {
            level.playSound(null, worldPosition, li.modo == LimpiezaItem.Modo.LIMPIAR ? SoundEvents.BRUSH_GENERIC : SoundEvents.ANVIL_USE,
                    SoundSource.BLOCKS, 0.7F, 1.0F);
        }
    }

    /** Horno de la fragua: combustible, temperatura y fundir el metal. */
    private void hornear() {
        boolean fuelle = activa(1) instanceof MejoraItem mi && mi.mejora.id().equals("fuelle");
        int max = tieneEspecial("netherita") ? Fragua.TEMP_MAX_CRISOL : Fragua.TEMP_MAX;
        boolean hayMetal = !horno.getItem(0).isEmpty() || !horno.getItem(1).isEmpty() || !horno.getItem(2).isEmpty();
        // Prende si hay metal por fundir o si hay metal en el crisol (para mantenerlo líquido aunque esté lleno)
        boolean necesita = (hayMetal && fundido < Fragua.CAPACIDAD) || fundido > 0;
        if (quema <= 0 && necesita && tieneEspecial("gas_lp")
                && horno.getItem(3).getItem() instanceof com.imcraft.profesiones.item.TanqueItem ti && ti.gas.equals("gas")) {
            // Quemador de gas: cada unidad del tanque da 10 s de fuego
            ItemStack tq = horno.getItem(3);
            horno.setItem(3, com.imcraft.profesiones.item.TanqueItem.gastar(tq, 1));
            quema = quemaMax = 200;
            fuelle = true;
        }
        if (quema <= 0 && necesita) {
            ItemStack fuel = horno.getItem(3);
            int burn = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, null);
            if (burn > 0) {
                quema = quemaMax = burn / 2;
                ItemStack resto = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                if (fuel.isEmpty() && !resto.isEmpty()) horno.setItem(3, resto);
                horno.setChanged();
            }
        }
        carburo();
        if (quema > 0) {
            quema--;
            temperatura = Math.min(max, temperatura + (fuelle ? 4 : 2));
        } else if (temperatura > Fragua.TEMP_AMBIENTE) {
            temperatura = Math.max(Fragua.TEMP_AMBIENTE, temperatura - 3);
        }
        // Si el metal del crisol se enfría, se solidifica; al volver a fundirlo sale más escoria
        Fragua.Metal enCrisol = fundido > 0 ? Fragua.METALES.get(metal) : null;
        if (enCrisol != null) {
            if (!solido && temperatura < enCrisol.fusion()) {
                solido = true;
                setChanged();
            } else if (solido && temperatura >= enCrisol.fusion()) {
                solido = false;
                cambiar(RECALENTAR_ESCORIA * (float) mult("suciedad"), 0);
                if (level != null) level.playSound(null, worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8F, 0.6F);
            }
        } else if (solido) {
            solido = false;
            setChanged();
        }
        for (int i = 0; i < 3; i++) {
            ItemStack in = horno.getItem(i);
            Fragua.Material mat = material(in);
            if (mat == null) {
                progreso[i] = 0;
                continue;
            }
            if (mat.metal().equals("carbono")) {
                // Solo con hierro fundido y bien caliente
                boolean puedeC = metal.equals("hierro") && fundido > 0 && temperatura >= Fragua.TEMP_ACERO;
                if (!puedeC) {
                    progreso[i] = Math.max(0, progreso[i] - 1);
                    continue;
                }
                if (++progreso[i] >= 60) {
                    progreso[i] = 0;
                    in.shrink(1);
                    horno.setChanged();
                    carbono += mat.cantidad();
                    cambiar((float) (mat.escoria() * mult("suciedad")), 0.05F);
                    if (carbono >= fundido) {
                        metal = "acero";
                        carbono = 0;
                        if (level != null) level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.6F, 0.7F);
                    }
                }
                continue;
            }
            Fragua.Metal m = Fragua.METALES.get(mat.metal());
            boolean mismo = metal.isEmpty() || fundido <= 0 || metal.equals(mat.metal());
            boolean puede = m != null && temperatura >= m.fusion() && mismo && fundido + mat.cantidad() <= Fragua.CAPACIDAD
                    && (!mat.metal().equals("netherita") || tieneEspecial("netherita"));
            if (!puede) {
                progreso[i] = Math.max(0, progreso[i] - 1);
                continue;
            }
            if (++progreso[i] >= 60) {
                progreso[i] = 0;
                in.shrink(1);
                horno.setChanged();
                if (fundido <= 0) metal = mat.metal();
                fundido += mat.cantidad();
                cambiar((float) (mat.escoria() * mult("suciedad") * com.imcraft.profesiones.config.KitConfig.settings().mesas_suciedad_multiplicador), 0.05F);
            }
        }
        if (fundido <= 0) {
            fundido = 0;
            metal = "";
            carbono = 0;
        }
        if (level != null && quema > 0 && level.getGameTime() % 80 == 0) {
            level.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    private int progresoCarburo = 0;

    /** Calcita + carbón en los espacios de metal, con el crisol y a 1800 °C o más: carburo de calcio (para el acetileno). */
    private void carburo() {
        int cal = -1, car = -1;
        for (int i = 0; i < 3; i++) {
            ItemStack st = horno.getItem(i);
            if (st.is(net.minecraft.world.item.Items.CALCITE)) cal = i;
            else if (st.is(net.minecraft.world.item.Items.COAL) || st.is(net.minecraft.world.item.Items.CHARCOAL)) car = i;
        }
        ItemStack sal = horno.getItem(5);
        boolean salida = sal.isEmpty() || (sal.is(com.imcraft.profesiones.item.ModItems.CARBURO.get()) && sal.getCount() < 16);
        if (cal < 0 || car < 0 || !tieneEspecial("netherita") || temperatura < 1800 || !salida || fundido > 0) {
            progresoCarburo = 0;
            return;
        }
        if (++progresoCarburo >= 100) {
            progresoCarburo = 0;
            horno.getItem(cal).shrink(1);
            horno.getItem(car).shrink(1);
            if (sal.isEmpty()) horno.setItem(5, new ItemStack(com.imcraft.profesiones.item.ModItems.CARBURO.get()));
            else sal.grow(1);
            horno.setChanged();
        }
    }

    public static Fragua.Material material(ItemStack st) {
        if (st.isEmpty()) return null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        return rl == null ? null : Fragua.MATERIALES.get(rl.toString());
    }

    // ------------------------------------------------------------ guardar

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("suciedad", suciedad);
        tag.putFloat("desgaste", desgaste);
        tag.put("extras", guardar(extras));
        tag.put("horno", guardar(horno));
        tag.putInt("temp", temperatura);
        tag.putInt("quema", quema);
        tag.putInt("quemaMax", quemaMax);
        tag.putString("metal", metal);
        tag.putInt("fundido", fundido);
        tag.putInt("carbono", carbono);
        tag.putBoolean("solido", solido);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        suciedad = tag.getFloat("suciedad");
        desgaste = tag.getFloat("desgaste");
        cargar(extras, tag.getCompound("extras"));
        cargar(horno, tag.getCompound("horno"));
        temperatura = tag.contains("temp") ? tag.getInt("temp") : Fragua.TEMP_AMBIENTE;
        quema = tag.getInt("quema");
        quemaMax = tag.getInt("quemaMax");
        metal = tag.getString("metal");
        fundido = tag.getInt("fundido");
        carbono = tag.getInt("carbono");
        solido = tag.getBoolean("solido");
    }

    private CompoundTag guardar(SimpleContainer c) {
        NonNullList<ItemStack> l = NonNullList.withSize(c.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < l.size(); i++) l.set(i, c.getItem(i));
        CompoundTag t = new CompoundTag();
        net.minecraft.world.ContainerHelper.saveAllItems(t, l);
        return t;
    }

    private void cargar(SimpleContainer c, CompoundTag t) {
        NonNullList<ItemStack> l = NonNullList.withSize(c.getContainerSize(), ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(t, l);
        for (int i = 0; i < l.size(); i++) c.setItem(i, l.get(i));
    }

    /** Al romper la mesa suelta lo que tenga adentro. */
    public void soltar() {
        if (level == null) return;
        net.minecraft.world.Containers.dropContents(level, worldPosition, extras);
        net.minecraft.world.Containers.dropContents(level, worldPosition, horno);
    }
}
