package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tiradas de riesgo de trabajo: con protección no pasa nada (se gasta la pieza); sin ella puedes lastimarte. */
public final class Riesgos {

    /** Última tirada por jugador y tipo (para que fabricar 64 de golpe no sean 64 tiradas). */
    private static final Map<UUID, Map<String, Long>> ULTIMA = new ConcurrentHashMap<>();
    private static final long ESPERA = 40;

    public static boolean activos() {
        return KitConfig.settings().riesgos_activos;
    }

    /** La regla de riesgo para este objeto, o null. */
    @Nullable
    public static KitConfig.RiesgoRule regla(ItemStack result) {
        List<KitConfig.RiesgoRule> rules = KitConfig.get().riesgos_trabajo;
        if (rules == null || result.isEmpty()) return null;
        for (KitConfig.RiesgoRule r : rules) {
            if (r.objetos == null) continue;
            for (String pat : r.objetos) if (RecipeLock.matches(pat, result)) return r;
        }
        return null;
    }

    /** Padecimiento severo que impide fabricar este objeto, o null. */
    @Nullable
    public static Padecimientos.Tipo impide(ServerPlayer p, ItemStack result) {
        if (!activos() || p.getAbilities().instabuild) return null;
        KitConfig.RiesgoRule r = regla(result);
        if (r == null || r.impide_severo == null) return null;
        for (String id : r.impide_severo) {
            if (Salud.severo(p, id)) return Padecimientos.get(id);
        }
        return null;
    }

    /** Fabricaste (o sacaste del horno) algo: tira los dados de cada daño de su regla. */
    public static void fabricar(ServerPlayer p, ItemStack result) {
        if (!activos() || p.getAbilities().instabuild) return;
        KitConfig.RiesgoRule r = regla(result);
        if (r == null || r.danos == null) return;
        double factor = factorHabilidad(p, r.habilidad);
        java.util.Set<String> exentos = java.util.Set.of();
        if (p.containerMenu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm) {
            var be = com.imcraft.profesiones.block.mesa.MesaBlock.datos(p.level(), mm.pos);
            if (be != null) exentos = be.exentos();
        } else if (p.containerMenu instanceof com.imcraft.profesiones.block.mesa.FraguaMenu fm) {
            var be = com.imcraft.profesiones.block.mesa.MesaBlock.datos(p.level(), fm.pos);
            if (be != null) exentos = be.exentos();
        }
        for (KitConfig.Dano d : r.danos) {
            if (exentos.contains(d.tipo)) continue;
            tirar(p, d.tipo, d.probabilidad * factor, d.puntos, d.proteccion, r.nombre);
        }
    }

    /** Cada nivel de la habilidad baja 7 % la probabilidad, hasta -70 %: sin protección siempre hay riesgo. */
    public static double factorHabilidad(ServerPlayer p, String habilidad) {
        if (habilidad == null || habilidad.isBlank()) return 1.0;
        return Math.max(0.3, 1.0 - 0.07 * SkillData.level(p, habilidad));
    }

    /**
     * Una tirada. Si traes puesta alguna protección de la lista, se gasta y no pasa nada.
     * @return true si te lastimaste
     */
    public static boolean tirar(ServerPlayer p, String tipo, double prob, int puntos, @Nullable List<String> proteccion, String motivo) {
        Padecimientos.Tipo info = Padecimientos.get(tipo);
        if (info == null || prob <= 0) return false;
        long ahora = p.level().getGameTime();
        Map<String, Long> mios = ULTIMA.computeIfAbsent(p.getUUID(), k -> new ConcurrentHashMap<>());
        Long ult = mios.get(tipo);
        if (ult != null && ahora - ult < ESPERA && ult <= ahora) return false;
        mios.put(tipo, ahora);

        if (proteccion != null && !proteccion.isEmpty() && usarProteccion(p, proteccion)) return false;
        double chance = prob * Math.max(0, KitConfig.settings().riesgo_multiplicador);
        if (p.getRandom().nextDouble() >= chance) return false;
        lastimar(p, tipo, puntos, proteccion != null && !proteccion.isEmpty());
        return true;
    }

    /** Te lastimaste: mensaje, efecto inmediato y puntos. */
    public static void lastimar(ServerPlayer p, String tipo, int puntos, boolean habiaProteccion) {
        Padecimientos.Tipo info = Padecimientos.get(tipo);
        if (info == null) return;
        String extra = habiaProteccion ? " (sin protección)" : "";
        p.displayClientMessage(Component.literal(info.exposicion() + extra).withStyle(ChatFormatting.RED), true);
        golpe(p, tipo);
        Salud.sumar(p, tipo, Math.max(1, puntos), true);
    }

    /** Efecto inmediato al lastimarse, para que se sienta. */
    private static void golpe(ServerPlayer p, String tipo) {
        switch (tipo) {
            case "ojos" -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, true));
            case "pulmones" -> Sintomas.toser(p, false);
            case "manos", "dedos", "piel" -> {
                p.hurt(p.damageSources().generic(), 1.0F);
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT_ON_FIRE, SoundSource.PLAYERS, 0.6F, 1.2F);
            }
            case "oidos" -> p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false, true));
            case "intoxicacion", "cabeza" -> p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
            case "infeccion" -> p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0, false, false, true));
            case "espalda" -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1, false, false, true));
            case "nervios", "estres" -> p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, true));
            default -> {
            }
        }
    }

    /** ¿Trae puesta alguna de estas piezas (en Curios o en la armadura)? Si sí, la gasta 1 y devuelve true. */
    public static boolean usarProteccion(ServerPlayer p, List<String> patrones) {
        Optional<SlotResult> found = CuriosApi.getCuriosInventory(p).resolve()
                .flatMap(h -> h.findFirstCurio(st -> coincide(patrones, st)));
        if (found.isPresent()) {
            SlotResult sr = found.get();
            ItemStack st = sr.stack();
            if (st.isDamageableItem()) {
                st.hurtAndBreak(1, p, pl -> CuriosApi.broadcastCurioBreakEvent(sr.slotContext()));
            }
            return true;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = p.getItemBySlot(slot);
            if (!st.isEmpty() && coincide(patrones, st)) {
                if (st.isDamageableItem()) st.hurtAndBreak(1, p, pl -> pl.broadcastBreakEvent(slot));
                return true;
            }
        }
        return false;
    }

    /** ¿Trae puesta alguna de estas piezas? (sin gastarla) */
    public static boolean trae(ServerPlayer p, List<String> patrones) {
        if (CuriosApi.getCuriosInventory(p).resolve().flatMap(h -> h.findFirstCurio(st -> coincide(patrones, st))).isPresent()) return true;
        for (ItemStack st : p.getArmorSlots()) if (!st.isEmpty() && coincide(patrones, st)) return true;
        return false;
    }

    private static boolean coincide(List<String> patrones, ItemStack st) {
        for (String pat : patrones) if (RecipeLock.matches(pat, st)) return true;
        return false;
    }

    public static void forget(UUID id) {
        ULTIMA.remove(id);
    }

    private Riesgos() {}
}
