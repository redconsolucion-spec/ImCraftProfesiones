package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.item.ArmaItem;
import com.imcraft.profesiones.item.EnlatadoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 5.8: enlatar. Frasco (reusable) o lata (de la fragua) + 1-4 de la misma comida + cubeta de agua, en la mesa de cocina
 * con fuego cerca (baño maría). Lo cerrado no se echa a perder. Si fallas (Cocina), lleva botulismo escondido; a veces se nota
 * después (lata abombada, tapa botada). Las latas se abollan con golpes (y se pueden contaminar) y se oxidan en el agua.
 * Se abren con abrelatas o cuchillo (el cuchillo puede cortarte); el frasco a mano.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Enlatar {

    private static final String BOTU = "imcraftprof_botulismo", BOTU_E = "imcraftprof_botulismo_e";
    private static final TagKey<Item> CUCHILLOS = ItemTags.create(new ResourceLocation("forge", "tools/knives"));
    private static final Pattern CALOR = Pattern.compile("(stove|oven|cooker|estufa|horno|grill|furnace)");
    /** Lo que traen las latas del botín (solo las que existen). */
    private static final String[] BOTIN = {"minecraft:cooked_beef", "minecraft:cooked_porkchop", "minecraft:cooked_chicken",
            "minecraft:cooked_salmon", "minecraft:cooked_cod", "minecraft:carrot", "minecraft:baked_potato", "minecraft:beetroot",
            "minecraft:sweet_berries", "minecraft:apple", "minecraft:melon_slice", "farmersdelight:beef_stew",
            "farmersdelight:vegetable_soup", "farmersdelight:fish_stew", "farmersdelight:tomato_sauce", "farmersdelight:baked_cod_stew",
            "farmersdelight:chicken_soup", "farmersdelight:pumpkin_soup"};

    // ------------------------------------------------------------------ partes

    public static boolean esEnvase(ItemStack st) {
        return st.is(ModItems.FRASCO.get()) || st.is(ModItems.LATA_VACIA.get());
    }

    public static boolean esCuchillo(ItemStack st) {
        if (st.isEmpty()) return false;
        if (st.is(CUCHILLOS) || (st.getItem() instanceof ArmaItem a && a.tipo.equals("cuchillo"))) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return id != null && (id.getPath().contains("knife") || id.getPath().contains("cuchillo"));
    }

    /** ¿En la cuadrícula se está abriendo un frasco o lata? (no es fabricar: sin mesa, sin experiencia ni fallas). */
    public static boolean esAbrir(List<ItemStack> grid) {
        for (ItemStack st : grid) if (st.getItem() instanceof EnlatadoItem) return true;
        return false;
    }

    // ------------------------------------------------------------------ calor (baño maría)

    /** Fuego prendido a 3 bloques de la mesa: fogata, estufa u horno prendidos, fuego, lava o magma. */
    public static boolean hayCalor(Level lvl, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            BlockState s = lvl.getBlockState(q);
            if (s.isAir()) continue;
            if (s.hasProperty(BlockStateProperties.LIT)) {
                if (s.getValue(BlockStateProperties.LIT)) return true;
                continue;
            }
            if (s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK)) return true;
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
            // estufas y hornos de muebles (sin propiedad de prendido): cuentan como cocina
            if (id != null && !id.getNamespace().equals("minecraft") && CALOR.matcher(id.getPath()).find()) return true;
        }
        return false;
    }

    /** 5.8.1: aviso si se va a sellar sin baño María (sin fuego cerca o sin cubeta de agua), o null. */
    public static String sinBano(Player p, BlockPos mesa, List<ItemStack> grid) {
        boolean agua = false;
        for (ItemStack g : grid) if (g.is(net.minecraft.world.item.Items.WATER_BUCKET)) agua = true;
        if (!agua) return "sin cubeta de agua no hay baño María: mucho más riesgo de botulismo.";
        if (!hayCalor(p.level(), mesa)) return "sin fuego cerca (a 3 bloques) no hay baño María: mucho más riesgo de botulismo.";
        return null;
    }

    // ------------------------------------------------------------------ 5.8.1: revista y librito de conservas

    public static final String REVISTA = "conservas", CATEGORIA = "conservas";

    /** Teoría de enlatar: 3 con la revista «Conservas caseras», 1 con el librito. */
    public static int teoria(Player p) {
        return Math.max(Conocimiento.teoriaCat(p, CATEGORIA), PlayerData.hasMagazine(p, REVISTA) ? 3 : 0);
    }

    /** Lo que enseña la revista (el proceso correcto). */
    public static final String[] PASOS = {
            "1. Hierve los frascos y las tapas antes de llenarlos.",
            "2. Llena con comida en buen estado; deja un dedo de espacio arriba.",
            "3. Baño María: cubeta de agua y fuego prendido junto a la cocina. Sin eso, la conserva se echa a perder por dentro.",
            "4. Al enfriar, la tapa debe quedar sumida. Si se bota, o la lata se abomba, tírala.",
            "5. Las latas abolladas u oxidadas se contaminan con el tiempo: cómelas pronto.",
            "6. El botulismo no huele ni se ve. Hervir la comida 10 minutos antes de comerla destruye la toxina."};

    public static void ensenar(ServerPlayer p, boolean revista) {
        p.sendSystemMessage(Component.literal(revista ? "Conservas caseras, paso a paso:" : "Lo básico de las conservas:").withStyle(ChatFormatting.GOLD));
        for (int i = 0; i < PASOS.length; i++)
            if (revista || i == 2 || i == 3) p.sendSystemMessage(Component.literal(PASOS[i]).withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ al fabricar (sellar o abrir)

    public static void alFabricar(ItemStack st, ServerPlayer p) {
        List<ItemStack> grid = new ArrayList<>();
        if (p.containerMenu != null)
            for (Slot s : p.containerMenu.slots) if (s.container instanceof CraftingContainer && s.hasItem()) grid.add(s.getItem());
        if (st.getItem() instanceof EnlatadoItem ei) sellar(st, ei, p, grid);
        else if (st.isEdible() && esAbrir(grid)) abierto(p, grid);
    }

    private static void sellar(ItemStack st, EnlatadoItem ei, ServerPlayer p, List<ItemStack> grid) {
        CompoundTag t = EnlatadoItem.datos(st);
        if (t == null || !t.contains("cont") || t.getLong("t") != 0) return;
        KitConfig.Ajustes a = KitConfig.settings();
        ServerLevel lvl = p.serverLevel();
        long ahora = lvl.getGameTime();
        double peor = -1;
        for (ItemStack g : grid) if (g.isEdible()) peor = Math.max(peor, Comida.fraccion(g, ahora));
        ItemStack cont = EnlatadoItem.contenido(st);
        List<ItemStack> sobras = new ArrayList<>();
        cont = Comida.revisarYa(lvl, cont, sobras);
        Comida.congelar(cont, ahora, peor);
        t.put("cont", cont.save(new CompoundTag()));
        t.putLong("t", ahora);
        t.putLong("ud", ahora);
        // 5.8.1: sin fuego cerca o sin agua no hay baño María: se puede, pero con mucho más riesgo
        boolean agua = false;
        for (ItemStack g : grid) if (g.is(net.minecraft.world.item.Items.WATER_BUCKET)) agua = true;
        BlockPos donde = p.containerMenu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm ? mm.pos : p.blockPosition();
        boolean bano = agua && hayCalor(lvl, donde);
        if (!bano) t.putBoolean("sb", true);
        // falla de Cocina = botulismo escondido (sin mensaje: no se sabe si quedó bien); la revista y el librito de conservas la bajan
        boolean fallo = Conocimiento.intento(p, "cocina", Conocimiento.falla(p, "cocina", teoria(p)));
        double base = bano ? a.enlatar_botulismo_base : a.enlatar_sin_bano_riesgo;
        boolean bo = fallo || p.getRandom().nextDouble() < base;
        if (bo) contaminar(t, ahora, p.getRandom());
    }

    private static void abierto(ServerPlayer p, List<ItemStack> grid) {
        boolean lata = false, abrelatas = false, cuchillo = false;
        for (ItemStack g : grid) {
            if (g.is(ModItems.LATA_LLENA.get())) lata = true;
            if (g.is(ModItems.ABRELATAS.get())) abrelatas = true;
            if (esCuchillo(g)) cuchillo = true;
        }
        if (lata && cuchillo && !abrelatas && p.getRandom().nextDouble() < KitConfig.settings().enlatar_cuchillo_corta) {
            Salud.sumar(p, "dedos", 1, true);
            p.hurt(p.damageSources().generic(), 1F);
            p.displayClientMessage(Component.literal("Se te resbaló el cuchillo con la lata: te cortaste.").withStyle(ChatFormatting.RED), true);
        }
    }

    /** Le pone botulismo (oculto) y decide si algún día se va a notar. */
    private static void contaminar(CompoundTag t, long ahora, RandomSource r) {
        t.putBoolean("bo", true);
        if (r.nextDouble() < KitConfig.settings().enlatar_botulismo_aviso)
            t.putLong("rv", ahora + com.imcraft.profesiones.server.Tiempo.dia() + (long) (r.nextDouble() * 3 * com.imcraft.profesiones.server.Tiempo.dia()));
    }

    // ------------------------------------------------------------------ con el tiempo: abombarse, contaminarse

    /** Revisa una pila; true si cambió. */
    private static boolean actualizar(ServerLevel lvl, ItemStack st) {
        if (!(st.getItem() instanceof EnlatadoItem ei)) return false;
        KitConfig.Ajustes a = KitConfig.settings();
        RandomSource r = lvl.random;
        long ahora = lvl.getGameTime();
        CompoundTag t = st.getOrCreateTagElement(EnlatadoItem.TAG);
        if (!t.contains("cont")) {
            llenarBotin(lvl, t, ei, r);
            return true;
        }
        boolean cambio = false;
        if (t.getLong("t") == 0) {
            t.putLong("t", ahora);
            t.putLong("ud", ahora);
            cambio = true;
        }
        if (t.getBoolean("bo") && t.getLong("rv") > 0 && ahora >= t.getLong("rv") && t.getByte("e") != EnlatadoItem.ABOMBADA) {
            t.putByte("e", EnlatadoItem.ABOMBADA);
            cambio = true;
        }
        long ud = t.getLong("ud");
        long dias = Math.min(30, (ahora - ud) / com.imcraft.profesiones.server.Tiempo.dia());
        if (dias > 0) {
            t.putLong("ud", ud + dias * com.imcraft.profesiones.server.Tiempo.dia());
            cambio = true;
            byte e = t.getByte("e");
            double p = e == EnlatadoItem.ABOLLADA ? a.enlatar_abollada_contamina : e == EnlatadoItem.OXIDADA ? a.enlatar_oxidada_contamina : 0;
            for (int i = 0; i < dias && p > 0 && !t.getBoolean("bo"); i++)
                if (r.nextDouble() < p) contaminar(t, ahora, r);
        }
        return cambio;
    }

    /** Lata o frasco del botín: comida al azar, ya con tiempo, y su estado. */
    private static void llenarBotin(ServerLevel lvl, CompoundTag t, EnlatadoItem ei, RandomSource r) {
        List<Item> posibles = new ArrayList<>();
        for (String id : BOTIN) {
            Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
            if (it != null && it != net.minecraft.world.item.Items.AIR) posibles.add(it);
        }
        ItemStack cont = new ItemStack(posibles.get(r.nextInt(posibles.size())), 1 + r.nextInt(3));
        cont.setCount(Math.min(cont.getCount(), cont.getMaxStackSize()));
        long ahora = lvl.getGameTime();
        List<ItemStack> sobras = new ArrayList<>();
        cont = Comida.revisarYa(lvl, cont, sobras);
        // 5.8.1: mientras más días lleva el mundo, peor salen (tope en enlatar_botin_dias_peor)
        double k = Math.min(1, ahora / (double) com.imcraft.profesiones.server.Tiempo.dia() / Math.max(1, KitConfig.settings().enlatar_botin_dias_peor));
        Comida.congelar(cont, ahora, 0.3 * k + r.nextDouble() * (0.5 + 0.1 * k));
        t.put("cont", cont.save(new CompoundTag()));
        t.putLong("t", ahora);
        t.putLong("ud", ahora);
        double x = r.nextDouble();
        double pa = 0.25 + 0.15 * k, po = 0.15 + 0.20 * k;
        byte e = !ei.lata ? EnlatadoItem.BUENA : x < pa ? EnlatadoItem.ABOLLADA : x < pa + po ? EnlatadoItem.OXIDADA : EnlatadoItem.BUENA;
        t.putByte("e", e);
        double bo = e == EnlatadoItem.ABOLLADA ? 0.08 + 0.17 * k : e == EnlatadoItem.OXIDADA ? 0.05 + 0.15 * k : 0.03 + 0.12 * k;
        if (r.nextDouble() < bo) {
            t.putBoolean("bo", true);
            // la mitad de las contaminadas del botín ya se notan (más con los días)
            if (r.nextDouble() < 0.5 + 0.2 * k) t.putByte("e", EnlatadoItem.ABOMBADA);
        }
    }

    private static void actualizarTodo(ServerLevel lvl, Container c) {
        boolean cambio = false;
        for (int i = 0; i < c.getContainerSize(); i++) cambio |= actualizar(lvl, c.getItem(i));
        if (cambio) c.setChanged();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 40 == 0) botulismo(p);
        if (p.tickCount % 100 != 7) return;
        actualizarTodo(p.serverLevel(), p.getInventory());
        // las latas se oxidan si andas en el agua
        if (p.isInWater() && p.getRandom().nextDouble() < KitConfig.settings().enlatar_oxidar_agua) {
            int i = buscarLata(p.getInventory(), p.getRandom());
            if (i >= 0) cambiarUna(p, i, EnlatadoItem.OXIDADA, null);
        }
    }

    @SubscribeEvent
    public static void onAbrir(PlayerContainerEvent.Open e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getContainer() == p.inventoryMenu) return;
        boolean cambio = false;
        for (Slot s : e.getContainer().slots)
            if (!(s.container instanceof Inventory) && actualizar(p.serverLevel(), s.getItem())) {
                s.setChanged();
                cambio = true;
            }
        if (cambio) e.getContainer().broadcastChanges();
    }

    /** Golpes fuertes (caída o pelea) abollan una lata buena. */
    @SubscribeEvent
    public static void onGolpe(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() < 3) return;
        if (!e.getSource().is(DamageTypeTags.IS_FALL) && e.getSource().getEntity() == null && !e.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        if (p.getRandom().nextDouble() >= KitConfig.settings().enlatar_golpe_abolla) return;
        int i = buscarLata(p.getInventory(), p.getRandom());
        if (i >= 0) cambiarUna(p, i, EnlatadoItem.ABOLLADA, "Se te abolló una lata con el golpe.");
    }

    /** Una lata (no frasco) en buen estado, al azar; -1 si no hay. */
    private static int buscarLata(Inventory inv, RandomSource r) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof EnlatadoItem ei && ei.lata && EnlatadoItem.estado(st) == EnlatadoItem.BUENA
                    && EnlatadoItem.datos(st) != null && EnlatadoItem.datos(st).contains("cont")) l.add(i);
        }
        return l.isEmpty() ? -1 : l.get(r.nextInt(l.size()));
    }

    /** Cambia el estado de una sola lata de la pila (la separa si hay más). */
    private static void cambiarUna(ServerPlayer p, int i, byte estado, String msg) {
        Inventory inv = p.getInventory();
        ItemStack st = inv.getItem(i);
        ItemStack una = st.copyWithCount(1);
        una.getOrCreateTagElement(EnlatadoItem.TAG).putByte("e", estado);
        if (st.getCount() == 1) inv.setItem(i, una);
        else {
            st.shrink(1);
            if (!inv.add(una)) p.drop(una, false);
        }
        if (msg != null) p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
    }

    // ------------------------------------------------------------------ botulismo

    @SubscribeEvent
    public static void onComer(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag t = e.getItem().getTagElement(Comida.TAG);
        if (t == null || !t.getBoolean("bo") || !e.getItem().isEdible()) return;
        if (!p.getPersistentData().contains(BOTU)) {
            p.getPersistentData().putLong(BOTU, p.level().getGameTime());
            p.getPersistentData().putByte(BOTU_E, (byte) 0);
        }
    }

    /** Avanza el botulismo: unos minutos sin nada, luego náusea, debilidad y torpeza que suben y bajan; nunca mata. */
    private static void botulismo(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(BOTU)) return;
        long dur = Math.max(2400, KitConfig.settings().enlatar_botulismo_ticks);
        long t = p.level().getGameTime() - pd.getLong(BOTU);
        if (t < 0 || t >= dur) {
            pd.remove(BOTU);
            pd.remove(BOTU_E);
            p.displayClientMessage(Component.literal("Ya se te está pasando: puedes moverte bien otra vez.").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        if (t < dur * 0.05) return;
        int etapa = t < dur * 0.3 ? 1 : t < dur * 0.75 ? 2 : 3;
        if (pd.getByte(BOTU_E) != etapa) {
            pd.putByte(BOTU_E, (byte) etapa);
            String msg = switch (etapa) {
                case 1 -> "Te sientes mal: se te nubla la vista y te pesan los párpados.";
                case 2 -> "Te cuesta mover los brazos y respirar: algo que comiste estaba muy mal.";
                default -> "Poco a poco recuperas la fuerza.";
            };
            p.displayClientMessage(Component.literal(msg).withStyle(etapa == 3 ? ChatFormatting.YELLOW : ChatFormatting.RED), false);
        }
        int amp = etapa == 2 ? 1 : 0;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, amp, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, amp, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, amp, false, false, true));
        if (etapa < 3 && p.getRandom().nextFloat() < 0.15F) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, false, true));
        if (etapa == 2) {
            if (p.getRandom().nextFloat() < 0.08F) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
            // cada ~minuto, un poco de daño, sin bajar de medio corazón
            if (p.getRandom().nextFloat() < 0.033F && p.getHealth() > 1.5F) {
                p.hurt(p.damageSources().starve(), Math.min(1F, p.getHealth() - 1F));
            }
        }
    }

    private Enlatar() {}
}
