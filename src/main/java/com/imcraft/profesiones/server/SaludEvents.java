package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Eventos de los riesgos de trabajo y de los padecimientos. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class SaludEvents {

    private static final List<String> AIRE = List.of("imcraftprof:respirador", "imcraftprof:cubrebocas");
    private static final List<String> CASCO = List.of("imcraftprof:casco_minero", "#forge:armors/helmets");
    private static final List<String> VISTA = List.of("imcraftprof:gafas_seguridad", "imcraftprof:careta_esmerilar",
            "imcraftprof:careta_soldar", "imcraftprof:gafas_soldador");
    private static final List<String> GUANTES = List.of("imcraftprof:guantes_cuero");
    private static final List<String> OREJERAS = List.of("imcraftprof:orejeras");

    /** Último susto por jugador (el estrés por casi morir sube máximo una vez por minuto). */
    private static final Map<UUID, Long> SUSTO = new ConcurrentHashMap<>();

    /** Etapa en el lado correcto (el cliente usa la copia sincronizada). */
    public static int etapa(Player p, String id) {
        if (p.level().isClientSide) return ClientCache.salud(id);
        return Salud.etapa(p, id);
    }

    /** Etapa para los síntomas (con alivio por medicina, a lo más moderado). */
    public static int efecto(Player p, String id) {
        if (p.level().isClientSide) return ClientCache.efecto(id);
        return Salud.efectiva(p, id);
    }

    private static boolean actividades() {
        KitConfig.Ajustes a = KitConfig.settings();
        return a.riesgos_activos && a.riesgos_actividades;
    }

    // ------------------------------------------------------------ tiempo

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer p) || !p.isAlive()) return;
        long t = p.level().getGameTime() + p.getId();
        if (t % 20 == 0) Sintomas.segundo(p);
        if (t % 200 == 0) Salud.bajar(p);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Salud.aplicar(p);
            Salud.sync(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Salud.aplicar(p);
            Salud.sync(p);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Riesgos.forget(event.getEntity().getUUID());
        BloqueoSevero.forget(event.getEntity().getUUID());
        SUSTO.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------ fabricar

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Riesgos.fabricar(p, event.getCrafting());
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Riesgos.fabricar(p, event.getSmelting());
    }

    // ------------------------------------------------------------ actividades

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || !actividades() || p.getAbilities().instabuild) return;
        BlockState st = event.getState();
        if (st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(Tags.Blocks.ORES) || st.is(Tags.Blocks.STONE)) {
            double f = Riesgos.factorHabilidad(p, "mineria");
            Riesgos.tirar(p, "pulmones", 0.004 * f, 1, AIRE, "picar");
            Riesgos.tirar(p, "cabeza", 0.0015 * f, 1, CASCO, "picar");
        } else if (st.is(BlockTags.LOGS)) {
            double f = Riesgos.factorHabilidad(p, "tala");
            Riesgos.tirar(p, "ojos", 0.003 * f, 1, VISTA, "talar");
            Riesgos.tirar(p, "dedos", 0.002 * f, 1, GUANTES, "talar");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled() || !actividades()) return;
        float amount = event.getAmount();
        if (amount <= 0) return;
        var src = event.getSource();
        if (src.is(DamageTypeTags.IS_FALL)) {
            if (amount >= 4) Riesgos.tirar(p, "espalda", 0.35, 1, null, "caída");
            if (amount >= 6) Riesgos.tirar(p, "cabeza", 0.30, 1, CASCO, "caída");
        } else if (src.is(DamageTypeTags.IS_EXPLOSION)) {
            Riesgos.tirar(p, "oidos", 1.0, 2, OREJERAS, "explosión");
            Riesgos.tirar(p, "cabeza", 0.5, 1, CASCO, "explosión");
        }
        // Casi morir: estrés
        float after = p.getHealth() - amount;
        if (after > 0 && after <= p.getMaxHealth() * 0.2F) {
            long now = p.level().getGameTime();
            Long last = SUSTO.get(p.getUUID());
            if (last == null || now - last > 1200 || last > now) {
                SUSTO.put(p.getUUID(), now);
                Riesgos.lastimar(p, "estres", 1, false);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead) || !actividades()) return;
        // Ver morir a un compañero
        for (ServerPlayer other : dead.serverLevel().getPlayers(o -> o != dead && o.isAlive() && o.distanceToSqr(dead) < 32 * 32)) {
            Riesgos.lastimar(other, "estres", 2, false);
            other.sendSystemMessage(Component.literal("Viste morir a " + dead.getGameProfile().getName() + ".")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }

    @SubscribeEvent
    public static void onWake(PlayerWakeUpEvent event) {
        // Solo al despertar por la mañana (no al levantarse a media noche)
        if (event.getEntity() instanceof ServerPlayer p && !event.wakeImmediately()) Sintomas.despertar(p);
    }

    // ------------------------------------------------------------ efectos de las etapas

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        int piel = Salud.efectiva(p, "piel");
        if (piel == Padecimientos.GRAVE) event.setAmount(event.getAmount() * 0.75F);
        else if (piel >= Padecimientos.SEVERO) event.setAmount(event.getAmount() * 0.5F);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        int manos = efecto(event.getEntity(), "manos");
        if (manos == Padecimientos.GRAVE) event.setNewSpeed(event.getNewSpeed() * 0.85F);
        else if (manos >= Padecimientos.SEVERO) event.setNewSpeed(event.getNewSpeed() * 0.7F);
        // Pulmones severos: picar piedra te deja sin aire
        BlockState st = event.getState();
        if (efecto(event.getEntity(), "pulmones") >= Padecimientos.SEVERO
                && (st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(Tags.Blocks.ORES) || st.is(Tags.Blocks.STONE))) {
            event.setNewSpeed(event.getNewSpeed() * 0.5F);
        }
    }

    /** Manos severas: a veces se te cae lo que traes en la mano al golpear. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (Salud.efectiva(p, "manos") >= Padecimientos.SEVERO && p.getRandom().nextFloat() < 0.04F) {
            ItemStack held = p.getMainHandItem();
            if (!held.isEmpty()) {
                p.drop(held.copy(), true);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.displayClientMessage(Component.literal("Se te resbaló de las manos.").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    /** Dedos severos: sin escudo, arco ni ballesta. */
    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player p)) return;
        var item = event.getItem().getItem();
        if (!(item instanceof ShieldItem) && !(item instanceof BowItem) && !(item instanceof CrossbowItem)) return;
        if (etapa(p, "dedos") >= Padecimientos.SEVERO) {
            event.setCanceled(true);
            if (!p.level().isClientSide) {
                p.displayClientMessage(Component.literal("Con los dedos así ya no puedes usar eso.").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    private SaludEvents() {}
}
