package com.imcraft.profesiones.server;

import com.imcraft.profesiones.data.Padecimientos;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Síntomas que se repiten mientras tengas un padecimiento (cada segundo se revisa). */
public final class Sintomas {

    private static final DustParticleOptions SANGRE = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.02F), 1.0F);

    /** Se llama una vez por segundo por jugador. */
    public static void segundo(ServerPlayer p) {
        RandomSource r = p.getRandom();
        int pulmones = Salud.efectiva(p, "pulmones");
        int intox = Salud.efectiva(p, "intoxicacion");
        int infec = Salud.efectiva(p, "infeccion");
        int cabeza = Salud.efectiva(p, "cabeza");
        int piel = Salud.efectiva(p, "piel");
        int estres = Salud.efectiva(p, "estres");

        // Tos: moderado cada ~5 min, grave ~2 min, severo ~45 s (con sangre)
        if (pulmones >= Padecimientos.MODERADO) {
            int cada = pulmones == Padecimientos.MODERADO ? 300 : pulmones == Padecimientos.GRAVE ? 120 : 45;
            if (r.nextInt(cada) == 0) toser(p, pulmones >= Padecimientos.SEVERO);
        }
        // Correr con los pulmones mal cansa mucho
        if (pulmones >= Padecimientos.GRAVE && p.isSprinting()) {
            p.causeFoodExhaustion(pulmones >= Padecimientos.SEVERO ? 0.6F : 0.25F);
        }

        // Intoxicación: náuseas
        if (intox >= Padecimientos.GRAVE) {
            int cada = intox == Padecimientos.GRAVE ? 180 : 90;
            if (r.nextInt(cada) == 0) {
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 0, false, false, true));
                p.displayClientMessage(Component.literal("Te dan náuseas.").withStyle(ChatFormatting.DARK_GREEN), true);
            }
        } else if (intox == Padecimientos.MODERADO && r.nextInt(400) == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0, false, false, true));
        }

        // Infección: debilidad (fiebre)
        if (infec >= Padecimientos.GRAVE && !p.hasEffect(MobEffects.WEAKNESS)) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, true));
        }

        // Golpe en la cabeza: mareos
        if (cabeza >= Padecimientos.GRAVE) {
            int cada = cabeza == Padecimientos.GRAVE ? 240 : 120;
            if (r.nextInt(cada) == 0) {
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
                p.displayClientMessage(Component.literal("Todo te da vueltas.").withStyle(ChatFormatting.GRAY), true);
            }
        }

        // Piel severa: la armadura pesada lastima
        if (piel >= Padecimientos.SEVERO && r.nextInt(60) == 0 && armaduraPesada(p)) {
            p.hurt(p.damageSources().generic(), 1.0F);
            p.displayClientMessage(Component.literal("La armadura te lastima la piel.").withStyle(ChatFormatting.RED), true);
        }

        // Estrés severo: pánico con 3 o más monstruos cerca
        if (estres >= Padecimientos.SEVERO && !p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && r.nextInt(5) == 0) {
            List<Monster> cerca = p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(8), m -> m.isAlive());
            if (cerca.size() >= 3) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
                p.displayClientMessage(Component.literal("¡Te entra el pánico!").withStyle(ChatFormatting.DARK_RED), true);
            }
        }
    }

    private static boolean armaduraPesada(ServerPlayer p) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS}) {
            ItemStack st = p.getItemBySlot(s);
            if (st.getItem() instanceof ArmorItem a && a.getDefense() >= 5) return true;
        }
        return false;
    }

    /** Tos: suena, se oye lejos (atrae zombies) y en severo escupes sangre. */
    public static void toser(ServerPlayer p, boolean sangre) {
        p.level().playSound(null, p.blockPosition(), SoundEvents.PANDA_SNEEZE, SoundSource.PLAYERS, 1.0F, 0.55F + p.getRandom().nextFloat() * 0.1F);
        if (sangre && p.level() instanceof ServerLevel sl) {
            var look = p.getLookAngle();
            sl.sendParticles(SANGRE, p.getX() + look.x * 0.5, p.getEyeY() - 0.2, p.getZ() + look.z * 0.5, 8, 0.15, 0.1, 0.15, 0.02);
        }
        p.displayClientMessage(Component.literal(sangre ? "Toses sangre." : "Te da un ataque de tos.").withStyle(ChatFormatting.GRAY), true);
        atraer(p, 16);
    }

    /** El ruido atrae a los zombies cercanos que no tienen a quién perseguir. */
    public static void atraer(ServerPlayer p, double radio) {
        for (Zombie z : p.level().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(radio), z -> z.isAlive() && z.getTarget() == null)) {
            z.getNavigation().moveTo(p, 1.0);
        }
    }

    /** Al despertar: estrés grave descansa mal; cabeza severa olvida parte de lo aprendido. */
    public static void despertar(ServerPlayer p) {
        if (Salud.efectiva(p, "estres") >= Padecimientos.GRAVE) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2400, 0, false, false, true));
            p.displayClientMessage(Component.literal("Dormiste mal: pesadillas toda la noche.").withStyle(ChatFormatting.GRAY), true);
        }
        if (Salud.efectiva(p, "cabeza") >= Padecimientos.SEVERO) {
            Map<String, Double> xp = new HashMap<>(SkillData.xpMap(p));
            List<String> con = xp.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();
            if (!con.isEmpty()) {
                String id = con.get(p.getRandom().nextInt(con.size()));
                xp.put(id, xp.get(id) * 0.97);
                SkillData.setAll(p, xp);
                PlayerData.invalidate(p);
                PlayerData.applyAttributes(p);
                PlayerData.sync(p);
                Skills.Skill s = Skills.get(id);
                p.sendSystemMessage(Component.literal("Despiertas confundido: olvidaste algo de " + (s != null ? s.name() : id) + ".")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private Sintomas() {}
}
