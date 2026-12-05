package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Refuerzos;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.RefuerzoItem;
import com.imcraft.profesiones.item.TanqueItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Refuerzos de autos (fase 1, sin dibujo todavía):
 *  - Instalar: clic derecho al auto vacío con la pieza en la mano; barra de tiempo. Madera con martillo en el inventario;
 *    lámina y acero con soplete (gas) o soldadora inverter (electrodos y corriente); acero pide Mecánica 3.
 *  - Quitar: agachado + clic derecho con desarmador (madera) o soplete (metal). Sin nada que quitar, muestra el estado.
 *  - Ventanas: los zombies no alcanzan a quien va adentro mientras aguanten (sin refuerzo, el vidrio aguanta poco).
 *    El vidrio roto se repone con 2 paneles de vidrio.
 *  - Costados: los golpes de los zombies pegados al auto le bajan vida a la pieza y no al auto.
 *  - Defensa: atropellar hace más daño y no le baja vida al auto. La pala en V avienta a los lados.
 *  - Extra (estacas, varillas, púas): lastima a los que se pegan.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class RefuerzosAuto {

    private static final String TAG = "imcraft_refuerzos";
    /** Unidades de corriente por cada refuerzo soldado con la inverter. */
    private static final int GASTO_SOLDADORA = 10;

    // ------------------------------------------------------------------ datos en el auto

    private static CompoundTag datos(Entity auto) {
        CompoundTag p = auto.getPersistentData();
        if (!p.contains(TAG)) p.put(TAG, new CompoundTag());
        return p.getCompound(TAG);
    }

    @Nullable
    public static Refuerzos.Pieza pieza(Entity auto, String lugar) {
        CompoundTag d = datos(auto);
        return d.contains(lugar) ? Refuerzos.PIEZAS.get(d.getCompound(lugar).getString("id")) : null;
    }

    private static int vida(Entity auto, String lugar) {
        CompoundTag d = datos(auto);
        return d.contains(lugar) ? d.getCompound(lugar).getInt("vida") : 0;
    }

    private static void poner(Entity auto, String lugar, String id, int vida) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putInt("vida", vida);
        datos(auto).put(lugar, t);
        sync(auto);
    }

    private static void quitar(Entity auto, String lugar) {
        datos(auto).remove(lugar);
        sync(auto);
    }

    private static com.imcraft.profesiones.network.RefuerzosPacket paquete(Entity auto) {
        java.util.Map<String, String> m = new java.util.HashMap<>();
        for (String l : Refuerzos.LUGARES) {
            Refuerzos.Pieza p = pieza(auto, l);
            if (p != null) m.put(l, p.id());
        }
        return new com.imcraft.profesiones.network.RefuerzosPacket(auto.getId(), m);
    }

    /** Avisa a los que ven el auto qué piezas lleva. */
    private static void sync(Entity auto) {
        com.imcraft.profesiones.network.Network.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> auto), paquete(auto));
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && Autos.es(event.getTarget())
                && event.getTarget().getPersistentData().contains(TAG)) {
            com.imcraft.profesiones.network.Network.sendTo(sp, paquete(event.getTarget()));
        }
    }

    private static int vidrio(Entity auto) {
        CompoundTag d = datos(auto);
        return d.contains("vidrio") ? d.getInt("vidrio") : Refuerzos.VIDRIO;
    }

    /** Le baja vida a la pieza; si se rompe, avisa a quien va adentro. */
    private static void gastar(Entity auto, String lugar, int n) {
        Refuerzos.Pieza p = pieza(auto, lugar);
        if (p == null) return;
        int v = vida(auto, lugar) - n;
        if (v > 0) {
            datos(auto).getCompound(lugar).putInt("vida", v);
            return;
        }
        quitar(auto, lugar);
        auto.level().playSound(null, auto.blockPosition(), p.nivel() == 1 ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.ANVIL_BREAK,
                SoundSource.BLOCKS, 1F, 1F);
        avisar(auto, Component.literal("¡Se rompió: " + p.nombre().toLowerCase() + "!").withStyle(ChatFormatting.RED));
    }

    private static void avisar(Entity auto, Component msg) {
        for (Entity e : auto.getPassengers()) if (e instanceof ServerPlayer sp) sp.displayClientMessage(msg, true);
    }

    // ------------------------------------------------------------------ instalar y quitar

    private record Trabajo(UUID auto, boolean quitar, String lugar, @Nullable String id, int total, Vec3 desde, Item mano, int[] hecho) {}

    private static final Map<UUID, Trabajo> TRABAJOS = new ConcurrentHashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND) return;
        Entity auto = event.getTarget();
        if (!Autos.es(auto)) return;
        ItemStack mano = p.getMainHandItem();
        boolean quitar = p.isShiftKeyDown() && (mano.is(ModItems.DESARMADOR.get()) || mano.is(ModItems.SOPLETE.get()));
        boolean poner = mano.getItem() instanceof RefuerzoItem;
        boolean vidrio = mano.is(Items.GLASS_PANE) && vidrio(auto) < Refuerzos.VIDRIO && pieza(auto, "ventanas") == null
                && Refuerzos.VEHICULOS.getOrDefault(Autos.tipo(auto), Set.of()).contains("ventanas");
        boolean sifon = mano.is(ModItems.MANGUERA.get());
        if (!quitar && !poner && !vidrio && !sifon) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (TRABAJOS.containsKey(p.getUUID())) return;
        if (sifon) {
            String falta = DesguaceAuto.faltaSifon(p, auto);
            if (falta != null) {
                p.displayClientMessage(Component.literal(falta).withStyle(ChatFormatting.GOLD), true);
                return;
            }
            int total = Math.max(60, (int) (8 * 20 * (1 - SkillData.level(p, "mecanica") * 0.04)));
            TRABAJOS.put(p.getUUID(), new Trabajo(auto.getUUID(), false, "sifon", null, total, p.position(), mano.getItem(), new int[]{0}));
            return;
        }
        Set<String> lugares = Refuerzos.VEHICULOS.getOrDefault(Autos.tipo(auto), Set.of());
        if (lugares.isEmpty() && !(quitar && mano.is(ModItems.SOPLETE.get()))) {
            p.displayClientMessage(Component.literal("A este vehículo no se le pueden poner refuerzos.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (vidrio) {
            if (mano.getCount() < 2 && !p.getAbilities().instabuild) {
                p.displayClientMessage(Component.literal("Necesitas 2 paneles de vidrio.").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            if (!p.getAbilities().instabuild) mano.shrink(2);
            datos(auto).putInt("vidrio", Refuerzos.VIDRIO);
            p.level().playSound(null, auto.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1F, 1F);
            p.displayClientMessage(Component.literal("Pusiste vidrios nuevos.").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        if (!auto.getPassengers().isEmpty()) {
            p.displayClientMessage(Component.literal("Que se bajen todos del auto primero.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        int meca = SkillData.level(p, "mecanica");
        if (poner) {
            Refuerzos.Pieza pz = ((RefuerzoItem) mano.getItem()).pieza;
            if (!lugares.contains(pz.lugar()) || (pz.id().equals("pala_v") && !Autos.tipo(auto).equals("mini_bus"))) {
                p.displayClientMessage(Component.literal("Esta pieza no le queda a este vehículo.").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            Refuerzos.Pieza ya = pieza(auto, pz.lugar());
            if (ya != null) {
                p.displayClientMessage(Component.literal("Ya tiene " + ya.nombre().toLowerCase() + ". Quítala primero (agachado + "
                        + (ya.nivel() == 1 ? "desarmador" : "soplete") + ").").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            String falta = faltaParaPoner(p, auto, pz, meca);
            if (falta != null) {
                p.displayClientMessage(Component.literal(falta).withStyle(ChatFormatting.GOLD), true);
                return;
            }
            int seg = pz.nivel() == 1 ? 8 : pz.nivel() == 2 ? 12 : 16;
            int total = Math.max(40, (int) (seg * 20 * (1 - meca * 0.04)));
            TRABAJOS.put(p.getUUID(), new Trabajo(auto.getUUID(), false, pz.lugar(), pz.id(), total, p.position(), mano.getItem(), new int[]{0}));
            return;
        }
        // quitar: la primera pieza que esa herramienta pueda quitar
        boolean soplete = mano.is(ModItems.SOPLETE.get());
        for (String l : List.of("extra", "defensa", "costados", "ventanas")) {
            Refuerzos.Pieza pz = pieza(auto, l);
            if (pz == null || (pz.nivel() == 1) == soplete) continue;
            if (soplete && !hayGas(p.getInventory())) {
                p.displayClientMessage(Component.literal("El soplete necesita oxígeno y acetileno.").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            int total = Math.max(40, (int) (6 * 20 * (1 - meca * 0.04)));
            TRABAJOS.put(p.getUUID(), new Trabajo(auto.getUUID(), true, l, pz.id(), total, p.position(), mano.getItem(), new int[]{0}));
            return;
        }
        if (soplete) {
            // Sin refuerzos de metal: desarmar el auto completo (hay que confirmar con otro clic)
            String falta = DesguaceAuto.confirmar(p, auto);
            if (falta != null) {
                if (!falta.isEmpty()) p.displayClientMessage(Component.literal(falta).withStyle(ChatFormatting.GOLD), true);
                return;
            }
            int total = Math.max(200, (int) (30 * 20 * (1 - meca * 0.04)));
            TRABAJOS.put(p.getUUID(), new Trabajo(auto.getUUID(), true, "desguace", null, total, p.position(), mano.getItem(), new int[]{0}));
            return;
        }
        estado(p, auto);
    }

    /** Qué te falta para instalar, o null. */
    @Nullable
    private static String faltaParaPoner(ServerPlayer p, Entity auto, Refuerzos.Pieza pz, int meca) {
        if (p.getAbilities().instabuild) return null;
        Inventory inv = p.getInventory();
        if (pz.nivel() == 1) {
            return tiene(inv, "vehicle_restored:hammer") || tiene(inv, "imcraftprof:martillo") ? null : "Necesitas un martillo en el inventario.";
        }
        if (pz.nivel() == 3) {
            String faltaNivel = Requisitos.faltaAccion(p, "refuerzo_acero");   // 5.19.1: requisitos_nivel
            if (faltaNivel != null) return "Para el acero " + faltaNivel;
        }
        if (tiene(inv, "imcraftprof:soplete") && hayGas(inv)) return null;
        if (tiene(inv, "imcraftprof:mejora_soldadora_inversora")) {
            if (!tiene(inv, "imcraftprof:electrodos")) return "Te faltan electrodos para la soldadora.";
            if (!Energia.hay(p.serverLevel(), auto.blockPosition(), com.imcraft.profesiones.config.KitConfig.settings().energia_soldadora_auto)) return "Sin corriente para la soldadora: red, generador o baterías/fuente casera a 12 bloques.";
            return null;
        }
        return "Necesitas un soplete con oxígeno y acetileno, o la soldadora inverter con electrodos.";
    }

    private static void estado(ServerPlayer p, Entity auto) {
        StringBuilder sb = new StringBuilder("Refuerzos: ");
        Set<String> lugares = Refuerzos.VEHICULOS.getOrDefault(Autos.tipo(auto), Set.of());
        boolean alguno = false;
        for (String l : Refuerzos.LUGARES) {
            if (!lugares.contains(l)) continue;
            Refuerzos.Pieza pz = pieza(auto, l);
            if (alguno) sb.append(" · ");
            alguno = true;
            sb.append(Refuerzos.NOMBRE_LUGAR.get(l)).append(": ");
            if (pz != null) sb.append(pz.nombre().toLowerCase()).append(" (").append(vida(auto, l)).append("/").append(pz.vida()).append(")");
            else if (l.equals("ventanas")) sb.append(vidrio(auto) > 0 ? "vidrio" : "vidrio roto");
            else sb.append("nada");
        }
        sb.append(" · Auto: ").append((int) Autos.vida(auto)).append("/").append((int) Autos.vidaMax(auto));
        p.displayClientMessage(Component.literal(sb.toString()).withStyle(ChatFormatting.YELLOW), false);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Entity va = p.getVehicle();
        if (Autos.es(va)) tickAuto(p.serverLevel(), va);
        Trabajo t = TRABAJOS.get(p.getUUID());
        if (t == null) return;
        Entity auto = p.serverLevel().getEntity(t.auto);
        String corte = null;
        if (auto == null || !auto.isAlive()) corte = "Ya no está el auto.";
        else if (!auto.getPassengers().isEmpty()) corte = "Alguien se subió: se cortó.";
        else if (p.position().distanceToSqr(t.desde) > 1.0) corte = "Te moviste: se cortó.";
        else if (p.distanceToSqr(auto) > 36) corte = "Estás muy lejos del auto.";
        else if (!p.getMainHandItem().is(t.mano)) corte = "Cambiaste lo que traes en la mano: se cortó.";
        if (corte != null) {
            TRABAJOS.remove(p.getUUID());
            p.displayClientMessage(Component.literal(corte).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int hecho = ++t.hecho[0];
        ServerLevel lvl = p.serverLevel();
        Refuerzos.Pieza pz = t.id == null ? null : Refuerzos.PIEZAS.get(t.id);
        boolean metal = (pz != null && pz.nivel() > 1) || t.lugar.equals("desguace");
        if (t.lugar.equals("sifon")) metal = false;
        if (hecho % 8 == 0) {
            p.swing(InteractionHand.MAIN_HAND, true);
            lvl.playSound(null, auto.blockPosition(), metal ? SoundEvents.FIRE_AMBIENT : SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.9F,
                    0.8F + p.getRandom().nextFloat() * 0.4F);
            if (metal) lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, auto.getX(), auto.getY() + 0.8, auto.getZ(), 12, 0.6, 0.3, 0.6, 0.1);
        }
        if (hecho % 40 == 0 && !t.lugar.equals("sifon")) Sintomas.atraer(p, metal ? 20 : 16);
        if (t.lugar.equals("desguace") && hecho % 60 == 0) {
            if (!DesguaceAuto.hayGas(p.getInventory()) && !p.getAbilities().instabuild) {
                TRABAJOS.remove(p.getUUID());
                p.displayClientMessage(Component.literal("Se acabó el gas del soplete.").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            gastarGas(p.getInventory());
        }
        if (hecho % 5 == 0) {
            int pct = Math.min(100, hecho * 100 / t.total);
            String que = t.lugar.equals("sifon") ? "Sacando gasolina" : t.lugar.equals("desguace") ? "Desarmando el auto"
                    : (t.quitar ? "Quitando " : "Instalando ") + (pz == null ? "" : pz.nombre().toLowerCase());
            p.displayClientMessage(Component.literal(que + "  ")
                    .append(Component.literal("■".repeat(pct / 10)).withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("■".repeat(10 - pct / 10)).withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal("  " + pct + " %")), true);
        }
        if (hecho < t.total) return;
        TRABAJOS.remove(p.getUUID());
        if (t.lugar.equals("sifon")) {
            DesguaceAuto.sifon(p, auto);
            return;
        }
        if (t.lugar.equals("desguace")) {
            // devuelve los refuerzos que tenga y luego lo desarma
            for (String l : Refuerzos.LUGARES) {
                Refuerzos.Pieza x = pieza(auto, l);
                if (x != null) quitarListo(p, auto, l, x);
            }
            DesguaceAuto.desarmar(p, auto);
            return;
        }
        if (pz == null) return;
        if (t.quitar) quitarListo(p, auto, t.lugar, pz);
        else ponerListo(p, auto, pz);
    }

    private static void ponerListo(ServerPlayer p, Entity auto, Refuerzos.Pieza pz) {
        ItemStack mano = p.getMainHandItem();
        if (!(mano.getItem() instanceof RefuerzoItem ri) || ri.pieza != pz || pieza(auto, pz.lugar()) != null) return;
        if (!p.getAbilities().instabuild && faltaParaPoner(p, auto, pz, SkillData.level(p, "mecanica")) != null) {
            p.displayClientMessage(Component.literal(faltaParaPoner(p, auto, pz, SkillData.level(p, "mecanica"))).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        int vida = mano.getMaxDamage() - mano.getDamageValue();
        int meca = SkillData.level(p, "mecanica");
        boolean chueco = p.getRandom().nextFloat() < Math.max(0.03F, 0.25F - meca * 0.03F);
        if (chueco) vida = Math.max(1, vida * 3 / 4);
        poner(auto, pz.lugar(), pz.id(), vida);
        if (!p.getAbilities().instabuild) {
            mano.shrink(1);
            gastarHerramienta(p, pz.nivel() == 1, pz.nivel());
        }
        if (pz.nivel() == 1) Riesgos.tirar(p, "dedos", 0.06 * Riesgos.factorHabilidad(p, "mecanica"), 1,
                List.of("imcraftprof:guantes_cuero"), "martillo");
        else Riesgos.tirar(p, "ojos", 0.08 * Riesgos.factorHabilidad(p, "mecanica"), 1,
                List.of("imcraftprof:careta_soldar", "imcraftprof:gafas_soldador"), "soldar");
        SkillData.addXp(p, "mecanica", 10 + 10 * pz.nivel());
        p.displayClientMessage(Component.literal(chueco ? "Quedó chueco: aguantará menos (" + vida + ")."
                : "Instalaste: " + pz.nombre().toLowerCase() + ".").withStyle(chueco ? ChatFormatting.GOLD : ChatFormatting.GREEN), true);
    }

    private static void quitarListo(ServerPlayer p, Entity auto, String lugar, Refuerzos.Pieza pz) {
        if (pieza(auto, lugar) != pz) return;
        int vida = vida(auto, lugar);
        quitar(auto, lugar);
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID, pz.id()));
        if (it != null) {
            ItemStack st = new ItemStack(it);
            st.setDamageValue(Math.max(0, st.getMaxDamage() - vida));
            if (!p.getInventory().add(st)) p.drop(st, false);
        }
        if (!p.getAbilities().instabuild) {
            if (pz.nivel() > 1) gastarGas(p.getInventory());
            ItemStack mano = p.getMainHandItem();
            if (mano.isDamageableItem()) mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
        SkillData.addXp(p, "mecanica", 8);
        p.displayClientMessage(Component.literal("Quitaste: " + pz.nombre().toLowerCase() + ".").withStyle(ChatFormatting.GREEN), true);
    }

    private static void gastarHerramienta(ServerPlayer p, boolean madera, int nivel) {
        Inventory inv = p.getInventory();
        if (madera) {
            for (String id : List.of("vehicle_restored:hammer", "imcraftprof:martillo")) {
                int i = buscar(inv, id);
                if (i >= 0) {
                    ItemStack h = inv.getItem(i);
                    if (h.isDamageableItem()) h.hurtAndBreak(2, p, x -> {});
                    return;
                }
            }
            return;
        }
        int s = buscar(inv, "imcraftprof:soplete");
        if (s >= 0 && hayGas(inv)) {
            for (int k = 0; k < nivel; k++) gastarGas(inv);
            inv.getItem(s).hurtAndBreak(2, p, x -> {});
            Soldar.ruidoYChispas(p, p.blockPosition(), true);
            return;
        }
        // soldadora inverter: corriente y electrodos
        Energia.gastar(p.serverLevel(), p.blockPosition(), com.imcraft.profesiones.config.KitConfig.settings().energia_soldadora_auto);
        for (int k = 0; k < nivel * 2; k++) {
            int e = buscar(inv, "imcraftprof:electrodos");
            if (e >= 0) inv.getItem(e).shrink(1);
        }
        Soldar.ruidoYChispas(p, p.blockPosition(), false);
    }

    // ------------------------------------------------------------------ en uso

    /** Un auto se procesa una vez por tick aunque lleve varios jugadores. */
    private static final Map<UUID, Long> ULTIMO = new ConcurrentHashMap<>();

    private static void tickAuto(ServerLevel lvl, Entity auto) {
        long ahora = lvl.getGameTime();
        Long ult = ULTIMO.put(auto.getUUID(), ahora);
        if (ult != null && ult == ahora) return;
        ServerPlayer chofer = null;
        for (Entity e : auto.getPassengers()) if (e instanceof ServerPlayer sp) { chofer = sp; break; }
        if (chofer == null) return;

        // Atropellar
        double dx = auto.getX() - auto.xo, dz = auto.getZ() - auto.zo;
        double vel = Math.sqrt(dx * dx + dz * dz);
        if (vel > 0.12) {
            Refuerzos.Pieza def = pieza(auto, "defensa");
            float mult = def != null ? def.mult() : 1F;
            AABB caja = auto.getBoundingBox().inflate(0.4, 0, 0.4);
            for (LivingEntity m : lvl.getEntitiesOfClass(LivingEntity.class, caja,
                    x -> x instanceof Enemy && x.isAlive() && !x.isPassengerOfSameVehicle(auto) && x.invulnerableTime <= 0)) {
                float dano = (float) (vel * 20 * 1.1 * mult);
                m.hurt(lvl.damageSources().playerAttack(chofer), dano);
                Vec3 lado = m.position().subtract(auto.position()).multiply(1, 0, 1);
                if (lado.lengthSqr() < 1.0E-4) lado = new Vec3(dx, 0, dz);
                lado = lado.normalize();
                double fuerza = vel * 2 + (def != null && def.id().equals("pala_v") ? 1.2 : 0);
                m.push(lado.x * fuerza, 0.25 + vel, lado.z * fuerza);
                if (def != null) gastar(auto, "defensa", 1 + (int) (dano / 8));
                else Autos.danar(auto, dano / 5);
            }
        }

        // Zombies pegados al auto: cada segundo golpean (costados) y se clavan (extra)
        if (ahora % 20 == 0) {
            Refuerzos.Pieza extra = pieza(auto, "extra");
            AABB cerca = auto.getBoundingBox().inflate(1.0, 0.5, 1.0);
            List<Mob> pegados = lvl.getEntitiesOfClass(Mob.class, cerca, x -> x instanceof Enemy && x.isAlive());
            for (Mob z : pegados) {
                if (extra != null) {
                    z.hurt(lvl.damageSources().thorns(chofer), extra.mult());
                    gastar(auto, "extra", 1);
                    extra = pieza(auto, "extra");
                }
                // 4.23.2: si no trae a nadie, se le antoja quien va adentro (si lo ve)
                if (z.getTarget() == null && z.hasLineOfSight(chofer) && !chofer.isCreative() && !chofer.isSpectator()) z.setTarget(chofer);
                LivingEntity obj = z.getTarget();
                if (obj != null && obj.getVehicle() == auto) {
                    lvl.playSound(null, auto.blockPosition(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 0.6F, 1F);
                    if (pieza(auto, "costados") != null) gastar(auto, "costados", 1);
                    else Autos.danar(auto, 1F);
                    // El auto es ancho y el que va sentado queda fuera de su alcance: el golpe se lo damos aquí.
                    // Pasa por onAttack: primero las ventanas (refuerzo o vidrio) y luego a quien va adentro.
                    if (obj.isAlive() && !(obj instanceof Player pl && (pl.isCreative() || pl.isSpectator()))) {
                        z.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        z.doHurtTarget(obj);
                    }
                }
            }
        }
    }

    /** Los zombies le pegan a quien va adentro: primero tienen que romper las ventanas. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide) return;
        Entity auto = p.getVehicle();
        if (!Autos.es(auto)) return;
        Entity atacante = event.getSource().getEntity();
        if (!(atacante instanceof Enemy) || event.getSource().getDirectEntity() != atacante) return;
        if (!Refuerzos.VEHICULOS.getOrDefault(Autos.tipo(auto), Set.of()).contains("ventanas")) return;
        int golpe = Math.max(1, (int) Math.ceil(event.getAmount()));
        if (pieza(auto, "ventanas") != null) {
            event.setCanceled(true);
            gastar(auto, "ventanas", golpe);
            auto.level().playSound(null, auto.blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.7F, 1F);
            return;
        }
        int v = vidrio(auto);
        if (v > 0) {
            event.setCanceled(true);
            v = Math.max(0, v - golpe);
            datos(auto).putInt("vidrio", v);
            if (v == 0) {
                auto.level().playSound(null, auto.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1F, 1F);
                avisar(auto, Component.literal("¡Rompieron el vidrio!").withStyle(ChatFormatting.RED));
            } else {
                auto.level().playSound(null, auto.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 1F, 1F);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && TRABAJOS.remove(p.getUUID()) != null) {
            p.displayClientMessage(Component.literal("¡Te pegaron! Dejaste el trabajo.").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRABAJOS.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ inventario

    private static boolean tiene(Inventory inv, String id) {
        return buscar(inv, id) >= 0;
    }

    private static int buscar(Inventory inv, String id) {
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
        if (it == null || it == Items.AIR) return -1;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(it)) return i;
        return -1;
    }

    private static boolean hayGas(Inventory inv) {
        boolean o = false, a = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof TanqueItem t) {
                if (t.gas.equals("oxigeno")) o = true;
                if (t.gas.equals("acetileno")) a = true;
            }
        }
        return o && a;
    }

    private static void gastarGas(Inventory inv) {
        boolean o = false, a = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof TanqueItem t) {
                if (!o && t.gas.equals("oxigeno")) {
                    inv.setItem(i, TanqueItem.gastar(inv.getItem(i), 1));
                    o = true;
                } else if (!a && t.gas.equals("acetileno")) {
                    inv.setItem(i, TanqueItem.gastar(inv.getItem(i), 1));
                    a = true;
                }
            }
        }
    }

    private RefuerzosAuto() {}
}
