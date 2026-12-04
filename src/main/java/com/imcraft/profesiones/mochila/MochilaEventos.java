package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.server.Comida;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Lo que pasa con las mochilas en el mundo (5.13.1): golpes, comida adentro, tecla para abrir y beber. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class MochilaEventos {

    /** Tecla (cliente → servidor). */
    public static final byte ABRIR = 0, BEBER = 1, RAPIDO = 2, ARMA = 3, LINTERNA = 4;

    public static void accion(ServerPlayer p, byte accion) {
        switch (accion) {
            case ABRIR -> MochilaMenu.abrir(p, MochilaMenu.ESPALDA, null);
            case BEBER -> beber(p);
            case RAPIDO -> rapido(p);
            case ARMA -> arma(p);
            case LINTERNA -> Linterna.prender(p);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 5.13.5: acceso rápido

    /** V: pasa a la mano el siguiente objeto de la bolsa rápida o de los mosquetones (lo de la mano se guarda en su lugar). */
    private static void rapido(ServerPlayer p) {
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty() || (!MochilaItem.tieneMejora(m, "rapido") && !MochilaItem.tieneMejora(m, "mosquetones"))) {
            aviso(p, "Tu mochila no tiene bolsa rápida ni mosquetones.");
            return;
        }
        if (p.containerMenu instanceof MochilaMenu mm && mm.es(m)) return;
        MochilaInventario inv = MochilaInventario.de(m, null);
        List<Integer> lugares = new ArrayList<>();
        for (int i = 0; i < inv.getSlots(); i++)
            if (inv.tipo(i) == com.imcraft.profesiones.data.Mochilas.Esp.RAPIDO || inv.tipo(i) == com.imcraft.profesiones.data.Mochilas.Esp.MOSQUETON)
                lugares.add(i);
        CompoundTag t = MochilaItem.datos(m);
        int desde = t.getInt("rp");
        ItemStack mano = p.getMainHandItem();
        for (int k = 1; k <= lugares.size(); k++) {
            int i = lugares.get((desde + k) % lugares.size());
            ItemStack x = inv.getStackInSlot(i);
            if (x.isEmpty()) continue;
            if (!mano.isEmpty() && !inv.isItemValid(i, mano)) continue;
            inv.setStackInSlot(i, mano.copy());
            p.setItemInHand(InteractionHand.MAIN_HAND, x.copy());
            MochilaItem.datos(m).putInt("rp", (desde + k) % lugares.size());
            p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.6f, 1.4f);
            return;
        }
        // nada que sacar: guarda lo de la mano si cabe
        if (!mano.isEmpty()) for (int i : lugares) {
            if (inv.getStackInSlot(i).isEmpty() && inv.isItemValid(i, mano)) {
                inv.setStackInSlot(i, mano.copy());
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.6f, 1.2f);
                return;
            }
        }
        aviso(p, "No hay nada en la bolsa rápida.");
    }

    /** H: saca el arma larga del portaarma o guarda la de la mano. */
    private static void arma(ServerPlayer p) {
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty() || !MochilaItem.tieneMejora(m, "portaarma")) {
            aviso(p, "Tu mochila no tiene portaarma.");
            return;
        }
        if (p.containerMenu instanceof MochilaMenu mm && mm.es(m)) return;
        MochilaInventario inv = MochilaInventario.de(m, null);
        for (int i = 0; i < inv.getSlots(); i++) {
            if (inv.tipo(i) != com.imcraft.profesiones.data.Mochilas.Esp.ARMA_LARGA) continue;
            ItemStack x = inv.getStackInSlot(i), mano = p.getMainHandItem();
            if (!mano.isEmpty() && !inv.isItemValid(i, mano)) {
                aviso(p, "Eso no va en el portaarma.");
                return;
            }
            if (x.isEmpty() && mano.isEmpty()) {
                aviso(p, "El portaarma está vacío.");
                return;
            }
            inv.setStackInSlot(i, mano.copy());
            p.setItemInHand(InteractionHand.MAIN_HAND, x.copy());
            p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.7f, 1.1f);
            return;
        }
    }

    /** Sin forro silencioso, una mochila con latas o herramientas suena al correr y atrae a los zombies. */
    private static void sonar(ServerPlayer p, ItemStack m) {
        if (!p.isSprinting() || MochilaItem.tieneMejora(m, "silencioso") || (p.containerMenu instanceof MochilaMenu mm && mm.es(m))) return;
        MochilaInventario inv = MochilaInventario.de(m, null);
        int n = 0;
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack x = inv.getStackInSlot(i);
            if (x.isEmpty()) continue;
            String id = String.valueOf(ForgeRegistries.ITEMS.getKey(x.getItem()));
            if (x.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem || id.contains("lata") || id.contains("_can")
                    || MochilaInventario.esHerramienta(x) || id.contains("ingot") || id.contains("nugget") || id.contains("ammo"))
                n += Math.min(4, x.getCount());
        }
        if (n < 4) return;
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.8f, 0.9f + p.getRandom().nextFloat() * 0.3f);
        ruido(p.level(), p.blockPosition(), Math.min(14, 4 + n / 2.0));
    }

    // ------------------------------------------------------------------ golpes

    @SubscribeEvent
    public static void onGolpe(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() < 2) return;
        var src = e.getSource();
        if (src.is(DamageTypeTags.BYPASSES_ARMOR) && !src.is(DamageTypes.FALL)) return; // hambre, ahogo, magia...
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty()) return;
        // los golpes por la espalda y las caídas fuertes la gastan más
        int n = e.getAmount() >= 8 ? 2 : 1;
        MochilaItem.gastar(m, n, p);
    }

    // ------------------------------------------------------------------ comida adentro (cada 2 s, como el inventario)

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 20 || !Comida.activa()) return;
        List<ItemStack> mochilas = new ArrayList<>();
        ItemStack puesta = MochilaItem.puesta(p);
        if (!puesta.isEmpty()) mochilas.add(puesta);
        for (ItemStack st : p.getInventory().items) if (st.getItem() instanceof MochilaItem) mochilas.add(st);
        for (ItemStack st : p.getInventory().offhand) if (st.getItem() instanceof MochilaItem) mochilas.add(st);
        int podridas = 0;
        List<ItemStack> sobras = new ArrayList<>();
        for (ItemStack st : mochilas) {
            if (p.containerMenu instanceof MochilaMenu mm && mm.es(st)) continue; // abierta: la ventana guarda
            if (MochilaItem.ocupados(st) == 0) continue;
            Mochilas.Mochila d = MochilaItem.def(st);
            podridas += Comida.revisarMochila(p.serverLevel(), MochilaInventario.de(st, null),
                    d != null && d.id().equals("termica"), sobras);
        }
        for (ItemStack s : sobras) if (!p.getInventory().add(s)) p.drop(s, false);
        if (podridas > 0) p.displayClientMessage(Component.literal("Algo de la comida de tu mochila se echó a perder.")
                .withStyle(ChatFormatting.GOLD), true);
    }

    // ------------------------------------------------------------------ 5.13.4: efectos de las mejoras

    /** Candado y doble fondo: la mochila es de quien les cosió la mejora. */
    @SubscribeEvent
    public static void onFabricar(net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent e) {
        ItemStack st = e.getCrafting();
        if (!(st.getItem() instanceof MochilaItem) || e.getEntity().level().isClientSide) return;
        List<String> mej = MochilaItem.mejoras(st);
        if ((mej.contains("candado") || mej.contains("doble_fondo")) && MochilaItem.dueno(st) == null)
            MochilaItem.datos(st).putUUID("dueno", e.getEntity().getUUID());
    }

    /** Camuflaje: te ven menos; reflejantes: te ven más. */
    @SubscribeEvent
    public static void onVisibilidad(net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty()) return;
        if (MochilaItem.tieneMejora(m, "camuflaje")) e.modifyVisibility(0.75);
        if (MochilaItem.tieneMejora(m, "reflejantes")) e.modifyVisibility(p.level().isNight() ? 1.4 : 1.1);
    }

    @SubscribeEvent
    public static void onMejoras(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 10) return;
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty()) return;
        sonar(p, m);
        // reflejantes: de noche te ven (brillan) tus compañeros
        if (MochilaItem.tieneMejora(m, "reflejantes") && p.level().isNight())
            p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 60, 0, false, false));
        // sin forro impermeable, bajo el agua se mojan los papeles
        if (p.isUnderWater() && !MochilaItem.tieneMejora(m, "impermeable") && !(p.containerMenu instanceof MochilaMenu mm && mm.es(m))) {
            MochilaInventario inv = MochilaInventario.de(m, null);
            int n = 0;
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack x = inv.getStackInSlot(i);
                if (!x.isEmpty() && MochilaInventario.esPapel(x) && p.getRandom().nextFloat() < 0.5F) {
                    inv.setStackInSlot(i, ItemStack.EMPTY);
                    n++;
                }
            }
            if (n > 0) p.displayClientMessage(Component.literal("Se mojaron los papeles de tu mochila y se echaron a perder.")
                    .withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Ruido que atrae a los monstruos cercanos (van a ver qué fue). */
    public static void ruido(net.minecraft.world.level.Level lvl, net.minecraft.core.BlockPos pos, double radio) {
        var caja = new net.minecraft.world.phys.AABB(pos).inflate(radio);
        for (var mob : lvl.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, caja)) {
            if (mob.getTarget() == null) mob.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
        }
    }

    // ------------------------------------------------------------------ 5.13.3: rota pierde cosas; el bulto va en las manos

    /** Cada 30 s, 25 % de que a una mochila rota que cargas se le caiga una pila al azar. */
    public static final int PERDIDA_CADA = 600;
    public static final float PERDIDA_PROB = 0.25F;

    @SubscribeEvent
    public static void onPerdidas(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        manos(p);
        if (p.tickCount % PERDIDA_CADA != 300 || p.isCreative() || p.isSpectator()) return;
        List<ItemStack> mochilas = new ArrayList<>();
        ItemStack puesta = MochilaItem.puesta(p);
        if (!puesta.isEmpty()) mochilas.add(puesta);
        for (ItemStack st : p.getInventory().items) if (st.getItem() instanceof MochilaItem) mochilas.add(st);
        for (ItemStack st : p.getInventory().offhand) if (st.getItem() instanceof MochilaItem) mochilas.add(st);
        for (ItemStack st : mochilas) {
            if (!MochilaItem.rota(st) || MochilaItem.ocupados(st) == 0) continue;
            if (p.containerMenu instanceof MochilaMenu mm && mm.es(st)) continue;
            if (p.getRandom().nextFloat() >= PERDIDA_PROB) continue;
            MochilaInventario inv = MochilaInventario.de(st, null);
            List<Integer> llenos = new ArrayList<>();
            for (int i = 0; i < inv.getSlots(); i++) if (!inv.getStackInSlot(i).isEmpty()) llenos.add(i);
            if (llenos.isEmpty()) continue;
            int i = llenos.get(p.getRandom().nextInt(llenos.size()));
            ItemStack cae = inv.getStackInSlot(i).copy();
            inv.setStackInSlot(i, ItemStack.EMPTY);
            // cae detrás de ti
            var atras = p.getLookAngle().multiply(1, 0, 1).normalize().scale(-0.8);
            var ent = new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX() + atras.x, p.getY() + 0.8, p.getZ() + atras.z, cae);
            ent.setDefaultPickUpDelay();
            p.level().addFreshEntity(ent);
            p.displayClientMessage(Component.literal("¡Se te cayó " + cae.getCount() + " × " + cae.getHoverName().getString()
                    + " por el hoyo de la mochila!").withStyle(ChatFormatting.GOLD), false);
        }
    }

    /** El bulto solo va en las manos; si pesa más que tu límite, en la principal y con la otra vacía. */
    private static void manos(ServerPlayer p) {
        var inv = p.getInventory();
        int sel = inv.selected;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack st = inv.items.get(i);
            if (!(st.getItem() instanceof BultoItem) || i == sel) continue;
            if (!BultoItem.pesado(p, st) && inv.offhand.get(0).isEmpty()) {
                inv.offhand.set(0, st);
                inv.items.set(i, ItemStack.EMPTY);
            } else if (!(inv.items.get(sel).getItem() instanceof BultoItem)) {
                // se queda pegado a la mano: lo que tenías ahí pasa a su lugar
                inv.items.set(i, inv.items.get(sel));
                inv.items.set(sel, st);
            } else {
                inv.items.set(i, ItemStack.EMPTY);
                p.drop(st, false);
                aviso(p, "No puedes cargar dos bultos: se te cayó uno.");
            }
        }
        ItemStack mano = inv.items.get(sel), otra = inv.offhand.get(0);
        if (otra.getItem() instanceof BultoItem && BultoItem.pesado(p, otra) && !(mano.getItem() instanceof BultoItem)) {
            inv.offhand.set(0, mano);
            inv.items.set(sel, otra);
            mano = otra;
            otra = inv.offhand.get(0);
        }
        if (mano.getItem() instanceof BultoItem && !otra.isEmpty() && BultoItem.pesado(p, mano)) {
            inv.offhand.set(0, ItemStack.EMPTY);
            if (otra.getItem() instanceof BultoItem || !inv.add(otra)) p.drop(otra, false);
            aviso(p, "El bulto pesa mucho: lo cargas con las dos manos.");
        }
    }

    private static final java.util.Map<java.util.UUID, Long> AVISO = new java.util.concurrent.ConcurrentHashMap<>();

    private static void aviso(ServerPlayer p, String txt) {
        long t = p.level().getGameTime();
        Long antes = AVISO.get(p.getUUID());
        if (antes != null && t - antes < 60) return;
        AVISO.put(p.getUUID(), t);
        p.displayClientMessage(Component.literal(txt).withStyle(ChatFormatting.GRAY), true);
    }

    // ------------------------------------------------------------------ hidratación

    private static void beber(ServerPlayer p) {
        ItemStack m = MochilaItem.puesta(p);
        Mochilas.Mochila d = MochilaItem.def(m);
        if (d == null || !d.id().equals("hidratacion")) {
            if (!m.isEmpty() && MochilaItem.tieneMejora(m, "cantimplora")) {
                cantimplora(p, m);
                return;
            }
            p.displayClientMessage(Component.literal("No traes mochila de hidratación ni portacantimplora.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        CompoundTag t = MochilaItem.datos(m);
        int agua = t.getInt("agua");
        if (agua <= 0) {
            p.displayClientMessage(Component.literal("El depósito está vacío.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        boolean pura = t.getBoolean("pura");
        t.putInt("agua", agua - 1);
        if (agua - 1 == 0) t.putBoolean("pura", false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 1.1f);
        boolean tan = TaN.beber(p, pura ? 3 : 2, pura ? 0.4f : 0.1f);
        if (!pura) {
            MobEffect sed = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("toughasnails", "thirst"));
            if (sed != null && p.getRandom().nextFloat() < 0.5f) p.addEffect(new MobEffectInstance(sed, 600, 0));
        }
        p.displayClientMessage(Component.literal("Bebiste de la manguera (" + (agua - 1) + "/" + Mochilas.TRAGOS + ")"
                + (pura ? "" : " — agua sin purificar") + (tan ? "" : " (sin Tough As Nails no hay sed)"))
                .withStyle(pura ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
    }

    /** N con portacantimplora: te tomas lo que traigas ahí (como si lo bebieras de la mano). */
    private static void cantimplora(ServerPlayer p, ItemStack m) {
        if (p.containerMenu instanceof MochilaMenu mm && mm.es(m)) return;
        MochilaInventario inv = MochilaInventario.de(m, null);
        for (int i = 0; i < inv.getSlots(); i++) {
            if (inv.tipo(i) != com.imcraft.profesiones.data.Mochilas.Esp.CANTIMPLORA) continue;
            ItemStack x = inv.getStackInSlot(i);
            if (x.isEmpty()) {
                aviso(p, "El portacantimplora está vacío.");
                return;
            }
            ItemStack uno = x.copyWithCount(1);
            ItemStack queda = uno.finishUsingItem(p.level(), p);
            ItemStack resto = x.copy();
            resto.shrink(1);
            if (resto.isEmpty()) inv.setStackInSlot(i, queda.isEmpty() || !inv.isItemValid(i, queda) ? ItemStack.EMPTY : queda.copy());
            else {
                inv.setStackInSlot(i, resto);
                if (!queda.isEmpty() && !p.getInventory().add(queda)) p.drop(queda, false);
            }
            if (resto.isEmpty() && !queda.isEmpty() && !inv.isItemValid(i, queda) && !p.getInventory().add(queda)) p.drop(queda, false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 1f);
            return;
        }
    }

    /** Tough As Nails sin depender de él al compilar. */
    static final class TaN {
        private static boolean probado, hay;
        private static java.lang.reflect.Method getThirst, addThirst, addHydration;

        static boolean beber(Player p, int sed, float hidratacion) {
            if (!probado) {
                probado = true;
                try {
                    Class<?> h = Class.forName("toughasnails.api.thirst.ThirstHelper");
                    getThirst = h.getMethod("getThirst", Player.class);
                    Class<?> it = Class.forName("toughasnails.api.thirst.IThirst");
                    addThirst = it.getMethod("addThirst", int.class);
                    addHydration = it.getMethod("addHydration", float.class);
                    hay = true;
                } catch (Throwable ex) {
                    hay = false;
                }
            }
            if (!hay) return false;
            try {
                Object th = getThirst.invoke(null, p);
                addThirst.invoke(th, sed);
                addHydration.invoke(th, hidratacion);
                return true;
            } catch (Throwable ex) {
                return false;
            }
        }
    }

    private MochilaEventos() {}
}
