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
    public static final byte ABRIR = 0, BEBER = 1;

    public static void accion(ServerPlayer p, byte accion) {
        if (accion == ABRIR) {
            MochilaMenu.abrir(p, MochilaMenu.ESPALDA, null);
        } else if (accion == BEBER) {
            beber(p);
        }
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

    // ------------------------------------------------------------------ hidratación

    private static void beber(ServerPlayer p) {
        ItemStack m = MochilaItem.puesta(p);
        Mochilas.Mochila d = MochilaItem.def(m);
        if (d == null || !d.id().equals("hidratacion")) {
            p.displayClientMessage(Component.literal("No traes puesta la mochila de hidratación.").withStyle(ChatFormatting.GRAY), true);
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
