package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Ligado al alma (4.21). El objeto no se pierde al morir: reaparece en el inventario de su dueño.
 *  - Burla: una mala con poco daño (bajo la base) y mucha dureza (desgaste ≤ ×0.7). Nombre de «los que nunca te abandonan»;
 *    si la tiras, al minuto regresa sola (config alma_regresa_sola).
 *  - Buena: 5 % de los épicos (y un rasgo posible del legendario, más adelante). No regresa sola si la tiras.
 * NBT "imcraft_alma" {dueno (UUID), burla}. Los objetos de quien muere se guardan en un SavedData hasta que el dueño reaparezca o entre.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Alma {

    public static final String TAG = "imcraft_alma";
    private static final int REGRESA = 1200; // 1 minuto

    public static boolean ligada(ItemStack st) {
        return !st.isEmpty() && st.getTagElement(TAG) != null;
    }

    private static void ligar(ItemStack st, ServerPlayer dueno, boolean burla) {
        CompoundTag a = st.getOrCreateTagElement(TAG);
        a.putUUID("dueno", dueno.getUUID());
        a.putBoolean("burla", burla);
    }

    /** Al fabricar: caso de burla. */
    static void alFabricarBurla(ItemStack st, ServerPlayer p) {
        if (ligada(st) || st.getItem() instanceof ArmorItem) return;
        if (!(st.getItem() instanceof SwordItem) && !(st.getItem() instanceof DiggerItem)) return;
        if (!Rareza.esMala(st) || Rareza.danoNeto(st) >= 0) return;
        CompoundTag c = st.getTagElement(Componentes.TAG);
        double desg = (c == null ? 1.0 : Componentes.desgaste(c)) * Rareza.desgaste(st);
        if (desg > 0.7) return;
        ligar(st, p, true);
        Rareza.ponerNombreAlma(st, p.getRandom());
        p.displayClientMessage(Component.literal("«" + st.getHoverName().getString() + "» se te pegó al alma. No hay forma de perderla.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    /** Al fabricar un épico: 5 % sale ligado al alma. */
    static void alFabricarEpico(ItemStack st, ServerPlayer p) {
        if (ligada(st) || p.getRandom().nextFloat() >= 0.05F) return;
        ligar(st, p, false);
    }

    // ------------------------------------------------------------------ guardado

    public static final class Data extends SavedData {
        final Map<UUID, ListTag> pendientes = new HashMap<>();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_alma");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag p = tag.getCompound("p");
            for (String k : p.getAllKeys()) d.pendientes.put(UUID.fromString(k), p.getList(k, Tag.TAG_COMPOUND));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag p = new CompoundTag();
            pendientes.forEach((k, v) -> p.put(k.toString(), v));
            tag.put("p", p);
            return tag;
        }

        void guardar(UUID dueno, ItemStack st) {
            pendientes.computeIfAbsent(dueno, k -> new ListTag()).add(st.save(new CompoundTag()));
            setDirty();
        }
    }

    private static UUID dueno(ItemStack st) {
        CompoundTag a = st.getTagElement(TAG);
        return a != null && a.hasUUID("dueno") ? a.getUUID("dueno") : null;
    }

    /** Lo pone en el inventario; si está lleno tira al piso la última ranura ocupada que no sea otra ligada. */
    static void dar(ServerPlayer p, ItemStack st) {
        Inventory inv = p.getInventory();
        if (inv.add(st) && st.isEmpty()) return;
        for (int i = inv.items.size() - 1; i >= 0; i--) {
            ItemStack x = inv.items.get(i);
            if (x.isEmpty() || ligada(x)) continue;
            p.drop(x.copy(), false);
            inv.items.set(i, st.copy());
            st.setCount(0);
            return;
        }
        p.drop(st.copy(), false);
    }

    private static void reconocer(ServerPlayer p, ItemStack st) {
        CompoundTag cr = st.getTag() == null ? null : st.getTag().getCompound(Rareza.CREADOR);
        String de;
        if (cr == null || !cr.contains("nombre")) de = "un herrero olvidado";
        else if (cr.hasUUID("uuid") && cr.getUUID("uuid").equals(p.getUUID())) de = "tu vida pasada";
        else de = cr.getString("nombre");
        p.sendSystemMessage(Component.literal("«" + st.getHoverName().getString() + "» te reconoció como descendiente de " + de
                + " y se quedará contigo para la eternidad.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Entrega lo pendiente de este jugador. */
    private static void entregar(ServerPlayer p) {
        if (p.getServer() == null) return;
        Data d = Data.get(p.getServer());
        ListTag l = d.pendientes.remove(p.getUUID());
        if (l == null) return;
        d.setDirty();
        for (Tag t : l) {
            ItemStack st = ItemStack.of((CompoundTag) t);
            if (st.isEmpty()) continue;
            ItemStack copia = st.copy();
            dar(p, st);
            reconocer(p, copia);
        }
    }

    // ------------------------------------------------------------------ eventos

    /** Al morir: lo ligado no se suelta; se guarda para su dueño. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.getServer() == null) return;
        if (p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Data d = Data.get(p.getServer());
        Iterator<ItemEntity> it = e.getDrops().iterator();
        List<UUID> otros = new ArrayList<>();
        while (it.hasNext()) {
            ItemEntity ie = it.next();
            ItemStack st = ie.getItem();
            UUID du = dueno(st);
            if (du == null) continue;
            d.guardar(du, st.copy());
            it.remove();
            if (!du.equals(p.getUUID())) otros.add(du);
        }
        // si el dueño es otro y está conectado, le llega ya
        for (UUID u : otros) {
            ServerPlayer o = p.getServer().getPlayerList().getPlayer(u);
            if (o != null && o.isAlive()) entregar(o);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered()) entregar(p);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) entregar(p);
    }

    // ------------------------------------------------------------------ tirarla

    private record Tirada(ItemEntity ent, UUID dueno, long cuando) {}

    private static final List<Tirada> TIRADAS = new ArrayList<>();

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p)) return;
        ItemStack st = e.getEntity().getItem();
        CompoundTag a = st.getTagElement(TAG);
        if (a == null || !a.getBoolean("burla") || !KitConfig.settings().alma_regresa_sola) return;
        UUID du = dueno(st);
        if (du == null) return;
        TIRADAS.add(new Tirada(e.getEntity(), du, p.serverLevel().getGameTime() + REGRESA));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TIRADAS.isEmpty()) return;
        MinecraftServer s = e.getServer();
        long ahora = s.overworld().getGameTime();
        Iterator<Tirada> it = TIRADAS.iterator();
        while (it.hasNext()) {
            Tirada t = it.next();
            if (t.ent().isRemoved()) { it.remove(); continue; } // la levantaron o se perdió
            if (ahora < t.cuando()) continue;
            it.remove();
            ItemStack st = t.ent().getItem().copy();
            t.ent().discard();
            ServerPlayer o = s.getPlayerList().getPlayer(t.dueno());
            if (o != null && o.isAlive()) {
                dar(o, st);
                o.displayClientMessage(Component.literal("Ya regresó, como siempre.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            } else {
                Data.get(s).guardar(t.dueno(), st);
            }
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        CompoundTag a = e.getItemStack().getTagElement(TAG);
        if (a == null) return;
        e.getToolTip().add(Component.literal(a.getBoolean("burla") ? "Ligada al alma (regresa sola si la tiras)" : "Ligada al alma")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private Alma() {}
}
