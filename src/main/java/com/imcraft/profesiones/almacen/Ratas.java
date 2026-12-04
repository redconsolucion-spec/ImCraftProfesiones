package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Riesgos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ratas en los contenedores (5.14.4). Entran solo por los de madera (desgastados o con comida, semillas o grano) haciendo
 * un agujero; comen poco a poco comida, semillas, papel, tela y plástico; a veces viene preñada y tiene crías adentro; su
 * orín desgasta el contenedor (más el metal). Señas: rasguños en la terminal y «agujero de rata». Si amplías el contenedor
 * se pasan al nuevo, atrapadas. Se sacan con la trampa o el veneno. Muerden (y pueden infectar).
 * El estado vive en {@link AlmacenBlockEntity}; aquí van las reglas de qué roen, la mordida y el uso de trampa y veneno.
 */
public final class Ratas {

    public static final byte SIN_TRAMPA = 0, ARMADA = 1, CON_CEBO = 2, ATRAPO = 3;
    private static final TagKey<net.minecraft.world.item.Item> SEMILLAS = TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation("forge", "seeds"));
    private static final TagKey<net.minecraft.world.item.Item> GRANOS = TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation("forge", "grain"));
    /** Guantes que protegen de la mordida (y de agarrar la rata muerta). */
    public static final List<String> GUANTES = List.of("imcraftprof:guantes_*", "*:*glove*", "*:*guante*");

    private static String id(ItemStack st) {
        var k = ForgeRegistries.ITEMS.getKey(st.getItem());
        return k == null ? "" : k.getPath();
    }

    /** Lo que atrae ratas (y les sirve de cebo): comida que no esté enlatada, semillas y grano. */
    public static boolean comida(ItemStack st) {
        if (st.isEmpty() || esRata(st)) return false;
        if (st.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem) return false;   // la lata la protege
        if (st.isEdible()) return true;
        if (st.is(SEMILLAS) || st.is(GRANOS) || st.is(net.minecraft.world.item.Items.WHEAT)) return true;
        String p = id(st);
        return p.contains("seed") || p.contains("semilla") || p.contains("grano") || p.contains("grain") || p.contains("flour")
                || p.contains("harina") || p.equals("sugar") || p.contains("azucar") || p.contains("rice") || p.contains("arroz")
                || p.contains("maiz") || p.contains("corn") || p.contains("frijol") || p.contains("bean") || p.contains("avena") || p.contains("oat");
    }

    /** Lo que roen: comida, semillas y grano, papel, tela y plástico. */
    public static boolean roible(ItemStack st) {
        if (st.isEmpty() || esRata(st) || st.getItem() instanceof AlmacenItem) return false;
        if (comida(st)) return true;
        if (st.is(ItemTags.WOOL) || st.is(ItemTags.WOOL_CARPETS)) return true;
        String p = id(st);
        if (p.equals("paper") || p.equals("book") || p.startsWith("revista_") || p.startsWith("diy_") || p.contains("carton")
                || p.contains("cardboard") || p.equals("fichero")) return true;   // papel
        if ((p.startsWith("retal_") && !p.equals("retal_cuero")) || p.equals("trapo") || p.equals("sabana") || p.contains("tela")
                || p.contains("cloth") || p.contains("fabric") || p.contains("algodon") || p.contains("cotton") || p.equals("string")) return true;   // tela
        return p.contains("plastic");   // plástico (y «plástico»)
    }

    public static boolean esRata(ItemStack st) {
        return st.is(AlmacenRegistro.RATA.get()) || st.is(AlmacenRegistro.RATA_MUERTA.get());
    }

    /** Chillido o rasguños desde adentro. */
    public static void chillido(Level lvl, BlockPos pos, boolean fuerte) {
        lvl.playSound(null, pos, fuerte ? SoundEvents.SILVERFISH_HURT : SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE,
                fuerte ? 0.7f : 0.35f, 1.6f + lvl.random.nextFloat() * 0.3f);
    }

    /**
     * Una rata muerde: quita vida y puede infectar (con guantes, menos). prob = probabilidad de que muerda.
     * @return true si mordió
     */
    public static boolean morder(ServerPlayer p, double prob) {
        if (p.getAbilities().instabuild || p.getRandom().nextDouble() >= prob) return false;
        var a = KitConfig.settings();
        p.hurt(p.damageSources().generic(), (float) a.ratas_mordida_dano);
        p.level().playSound(null, p.blockPosition(), SoundEvents.SILVERFISH_HURT, SoundSource.HOSTILE, 0.9f, 1.7f);
        boolean guantes = Riesgos.trae(p, GUANTES);
        double inf = (guantes ? a.ratas_infeccion_guantes : a.ratas_infeccion) * Math.max(0, a.riesgo_multiplicador);
        p.sendSystemMessage(Component.literal("¡Te mordió una rata!" + (guantes ? " (los guantes aguantaron un poco)" : ""))
                .withStyle(ChatFormatting.RED));
        if (p.getRandom().nextDouble() < inf) Riesgos.lastimar(p, "infeccion", 4, false);
        return true;
    }

    /** Agarrar una rata muerta sin guantes: algo de riesgo de infección (los guantes lo evitan y se gastan). */
    public static void agarrarMuerta(ServerPlayer p) {
        Riesgos.tirar(p, "infeccion", KitConfig.settings().ratas_infeccion_muerta, 3, GUANTES, "rata muerta");
    }

    /**
     * Trampa y veneno con clic (en el contenedor o su terminal). Devuelve el resultado si hizo algo, o null para seguir.
     * Trampa en la mano: la pone (con cebo si traes comida o semillas en la otra mano). Veneno en la mano: lo pone.
     * Mano vacía: si la trampa atrapó una rata, la sacas; con Shift (solo en el contenedor) quitas la trampa armada.
     */
    @Nullable
    public static InteractionResult usar(AlmacenBlockEntity be, Player p, InteractionHand hand, Level lvl, BlockPos donde, boolean enTerminal) {
        ItemStack h = p.getItemInHand(hand);
        boolean instant = p.getAbilities().instabuild;
        if (h.is(AlmacenRegistro.TRAMPA.get())) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            be.revisar();
            if (be.trampa() != SIN_TRAMPA) {
                p.displayClientMessage(Component.literal(be.trampa() == ATRAPO ? "La trampa ya atrapó una: sácala con la mano vacía."
                        : "Ya tiene una trampa puesta.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            ItemStack otra = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            boolean cebo = comida(otra);
            if (cebo && !instant) otra.shrink(1);
            if (!instant) h.shrink(1);
            be.ponerTrampa(cebo);
            lvl.playSound(null, donde, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 0.8f, 1.3f);
            p.displayClientMessage(Component.literal(cebo ? "Pusiste la trampa con cebo adentro." : "Pusiste la trampa (con cebo atrapa más rápido: trae comida o semillas en la otra mano).")
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        if (h.is(AlmacenRegistro.VENENO.get())) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            be.revisar();
            if (be.envenenado()) {
                p.displayClientMessage(Component.literal("Ya tiene veneno.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (!instant) h.shrink(1);
            be.ponerVeneno();
            lvl.playSound(null, donde, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6f, 1.4f);
            p.displayClientMessage(Component.literal("Pusiste veneno: si hay ratas, mueren en un día y quedan adentro (sácalas con guantes).")
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        if (!h.isEmpty()) return null;
        if (be.trampa() == ATRAPO) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            be.quitarTrampa();
            dar(p, new ItemStack(AlmacenRegistro.TRAMPA.get()));
            boolean viva = lvl.random.nextDouble() < 0.2;
            if (viva) {
                chillido(lvl, donde, true);
                p.displayClientMessage(Component.literal("¡La rata seguía viva y se te escapó!").withStyle(ChatFormatting.GOLD), true);
                if (p instanceof ServerPlayer sp) morder(sp, 0.5);
            } else {
                dar(p, new ItemStack(AlmacenRegistro.RATA_MUERTA.get()));
                if (p instanceof ServerPlayer sp) agarrarMuerta(sp);
                p.displayClientMessage(Component.literal("Sacaste la trampa con una rata muerta." + (be.ratas() > 0 ? " Todavía se oyen rasguños…" : ""))
                        .withStyle(ChatFormatting.GOLD), true);
            }
            lvl.playSound(null, donde, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.8f, 1.0f);
            return InteractionResult.CONSUME;
        }
        if (!enTerminal && p.isShiftKeyDown() && be.trampa() != SIN_TRAMPA && !be.candado()) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            be.quitarTrampa();
            dar(p, new ItemStack(AlmacenRegistro.TRAMPA.get()));
            lvl.playSound(null, donde, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.8f, 1.0f);
            p.displayClientMessage(Component.literal("Quitaste la trampa (no había atrapado nada).").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        return null;
    }

    private static void dar(Player p, ItemStack st) {
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    /** Línea de ratas para los mensajes (o vacía). */
    public static String senas(AlmacenBlockEntity be) {
        StringBuilder s = new StringBuilder();
        if (be.agujero()) s.append("Tiene un agujero de rata. ");
        if (be.ratas() > 0) s.append("Se oyen rasguños adentro. ");
        if (be.trampa() == ATRAPO) s.append("La trampa atrapó algo. ");
        else if (be.trampa() != SIN_TRAMPA) s.append("Con trampa. ");
        if (be.envenenado()) s.append("Con veneno. ");
        return s.toString();
    }

    private Ratas() {}
}
