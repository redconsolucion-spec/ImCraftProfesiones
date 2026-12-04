package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Desguace;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.PiezaItem;
import com.imcraft.profesiones.item.TanqueItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Desguazar: agachado + clic derecho con la herramienta sobre un mueble, aparato o máquina.
 * Barra de tiempo; si te mueves, cambias de herramienta o te pegan, se corta. Al terminar el bloque desaparece
 * (lo que guardaba cae al piso) y sueltas sus materiales.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Desarmar {

    private record Trabajo(BlockPos pos, BlockState estado, Desguace.Grupo grupo, String herramienta, int total, Vec3 desde,
                           int[] hecho) {}

    private static final Map<UUID, Trabajo> TRABAJOS = new ConcurrentHashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND || !p.isShiftKeyDown()) return;
        ItemStack mano = p.getMainHandItem();
        if (!Desguace.esHerramienta(mano)) return;
        BlockPos pos = event.getPos();
        BlockState st = p.level().getBlockState(pos);
        Desguace.Grupo g = Desguace.de(st);
        // cizalla, desarmador o soplete agachado sobre algo que no se desarma: se deja puesto (ObjetoPuestoBlock)
        if (g == null && com.imcraft.profesiones.block.Colocables.de(mano) != null
                && (event.getFace() == net.minecraft.core.Direction.UP || st.is(com.imcraft.profesiones.block.ModBlocks.OBJETO_PUESTO.get()))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (g == null) {
            p.displayClientMessage(Component.literal("Esto no se desarma; pícalo normal.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (p.level().getBlockEntity(pos) instanceof com.imcraft.profesiones.almacen.AlmacenBlockEntity alm0 && !alm0.puede(p)) {
            p.displayClientMessage(Component.literal(g.nombre + ": tiene candado; fuérzalo primero.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (p.level().getBlockEntity(pos) instanceof com.imcraft.profesiones.almacen.AlmacenBlockEntity alm && !alm.vacio()) {
            // 5.14.1: un contenedor se desarma vacío (si no, se perdería lo de adentro)
            p.displayClientMessage(Component.literal(g.nombre + ": vacíalo antes de desarmarlo.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        Trabajo actual = TRABAJOS.get(p.getUUID());
        if (actual != null && actual.pos.equals(pos)) return;
        String h = Desguace.herramienta(g, mano);
        if (h == null) {
            StringBuilder sb = new StringBuilder();
            for (String x : g.herramientas) sb.append(sb.length() == 0 ? "" : " o ").append(Desguace.nombreHerramienta(x));
            p.displayClientMessage(Component.literal(g.nombre + ": necesitas " + sb + ".").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (h.equals("soplete") && !hayGas(p.getInventory())) {
            p.displayClientMessage(Component.literal("El soplete necesita un tanque de oxígeno y uno de acetileno.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        int nivel = SkillData.level(p, g.habilidad);
        double rapidez = (1 - nivel * 0.04) * (h.equals("soplete") ? 0.6 : 1.0);
        int total = Math.max(20, (int) Math.round(g.segundos * 20 * rapidez));
        TRABAJOS.put(p.getUUID(), new Trabajo(pos.immutable(), st, g, h, total, p.position(), new int[]{0}));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Trabajo t = TRABAJOS.get(p.getUUID());
        if (t == null) return;
        ServerLevel lvl = p.serverLevel();
        String corte = null;
        if (lvl.getBlockState(t.pos) != t.estado) corte = "Ya no está.";
        else if (!p.isAlive()) corte = "";
        else if (p.position().distanceToSqr(t.desde) > 1.0) corte = "Te moviste: se cortó el desarmado.";
        else if (p.distanceToSqr(Vec3.atCenterOf(t.pos)) > 25) corte = "Estás muy lejos.";
        else if (!t.herramienta.equals(Desguace.herramienta(t.grupo, p.getMainHandItem()))) corte = "Cambiaste de herramienta: se cortó.";
        if (corte != null) {
            TRABAJOS.remove(p.getUUID());
            if (!corte.isEmpty()) p.displayClientMessage(Component.literal(corte).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int hecho = ++t.hecho[0];
        if (hecho % 8 == 0) {
            p.swing(InteractionHand.MAIN_HAND, true);
            lvl.playSound(null, t.pos, sonido(t.herramienta), SoundSource.BLOCKS, 0.8F, 0.8F + p.getRandom().nextFloat() * 0.4F);
            lvl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t.estado), t.pos.getX() + 0.5, t.pos.getY() + 0.6,
                    t.pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
            if (t.herramienta.equals("soplete")) lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.pos.getX() + 0.5, t.pos.getY() + 0.6,
                    t.pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.1);
        }
        if (hecho % 40 == 0) Sintomas.atraer(p, t.grupo.ruido);
        if (hecho % 5 == 0 || hecho >= t.total) {
            int pct = Math.min(100, hecho * 100 / t.total);
            int llenos = pct / 10;
            p.displayClientMessage(Component.literal("Desarmando " + t.grupo.nombre.toLowerCase() + "  ")
                    .append(Component.literal("■".repeat(llenos)).withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("■".repeat(10 - llenos)).withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal("  " + pct + " %")), true);
        }
        if (hecho >= t.total) {
            TRABAJOS.remove(p.getUUID());
            terminar(p, lvl, t);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && TRABAJOS.remove(p.getUUID()) != null) {
            p.displayClientMessage(Component.literal("¡Te pegaron! Dejaste de desarmar.").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRABAJOS.remove(event.getEntity().getUUID());
    }

    private static void terminar(ServerPlayer p, ServerLevel lvl, Trabajo t) {
        Desguace.Grupo g = t.grupo;
        ResourceLocation rl = ForgeRegistries.BLOCKS.getKey(t.estado.getBlock());
        String idBloque = rl == null ? "minecraft:air" : rl.toString();
        // 5.14.5: los equipos de frío se devuelven
        if (lvl.getBlockEntity(t.pos) instanceof com.imcraft.profesiones.almacen.AlmacenBlockEntity alm) {
            if (alm.camara()) Block.popResource(lvl, t.pos, new ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.CAMARA_FRIA.get()));
            if (alm.congelador()) Block.popResource(lvl, t.pos, new ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.CONGELADOR.get()));
        }
        // Lo que guardaba cae al piso (onRemove de cada mod); el bloque en sí no se suelta
        lvl.destroyBlock(t.pos, false, p);

        int nivel = SkillData.level(p, g.habilidad);
        for (Desguace.Salida s : g.salidas) {
            if (s.prob < 1 && p.getRandom().nextFloat() >= s.prob) continue;
            int n = s.min + (s.max > s.min ? p.getRandom().nextInt(s.max - s.min + 1) : 0);
            if (p.getRandom().nextFloat() < nivel * 0.05F) n++;
            if (nivel < 2 && n > s.min && p.getRandom().nextFloat() < 0.3F) n--;
            if (n <= 0) continue;
            ItemStack st = crear(Desguace.objeto(s.objeto, idBloque), n);
            if (!st.isEmpty()) Block.popResource(lvl, t.pos, st);
        }

        // Desgaste de la herramienta (o gas del soplete)
        if (t.herramienta.equals("soplete")) {
            gastarGas(p.getInventory());
            Soldar.ruidoYChispas(p, t.pos, true);
        }
        ItemStack mano = p.getMainHandItem();
        if (mano.isDamageableItem()) mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(InteractionHand.MAIN_HAND));

        // Riesgo
        List<String> prot = switch (g.riesgo) {
            case "ojos" -> List.of("imcraftprof:gafas_seguridad", "imcraftprof:gafas_soldador", "imcraftprof:careta_soldar",
                    "imcraftprof:careta_esmerilar");
            case "manos", "dedos" -> List.of("imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo", "imcraftprof:guantes_latex");
            case "infeccion" -> List.of("imcraftprof:guantes_nitrilo", "imcraftprof:guantes_latex", "imcraftprof:cubrebocas");
            default -> List.of();
        };
        double prob = g.riesgo_prob * Riesgos.factorHabilidad(p, g.habilidad);
        Riesgos.tirar(p, g.riesgo, prob, 1, prot, "desarmar");

        SkillData.addXp(p, g.habilidad, 2.0 * g.segundos);
        p.displayClientMessage(Component.literal("Desarmaste: " + g.nombre.toLowerCase() + ".").withStyle(ChatFormatting.GREEN), true);
    }

    /** "pieza:placa" = placa de hierro normal; lo demás por id. Si el objeto no existe (mod quitado), nada. */
    private static ItemStack crear(String id, int n) {
        if (id.startsWith("pieza:")) {
            var ro = ModItems.PIEZAS.get(id.substring(6));
            if (ro == null || !(ro.get() instanceof PiezaItem pi)) return ItemStack.EMPTY;
            return PiezaItem.crear(pi, "hierro", Math.random() < 0.4 ? 2 : 1, 0, n);
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return ItemStack.EMPTY;
        Item it = ForgeRegistries.ITEMS.getValue(rl);
        if (it == null) return ItemStack.EMPTY;
        ItemStack st = new ItemStack(it, Math.min(n, it.getMaxStackSize()));
        // Tanque de gas recuperado: con lo que le quedaba
        if (it instanceof TanqueItem) st.setDamageValue(st.getMaxDamage() / 2 + (int) (Math.random() * st.getMaxDamage() / 2.5));
        return st;
    }

    private static SoundEvent sonido(String h) {
        return switch (h) {
            case "martillo" -> SoundEvents.WOOD_HIT;
            case "llave", "desarmador" -> SoundEvents.CHAIN_HIT;
            case "cizalla" -> SoundEvents.SHEEP_SHEAR;
            case "soplete" -> SoundEvents.FIRE_AMBIENT;
            default -> SoundEvents.STONE_HIT;
        };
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

    private Desarmar() {}
}
