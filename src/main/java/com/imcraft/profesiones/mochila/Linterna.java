package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 5.13.5: linterna en el tirante (tecla J). Sin un mod de luces dinámicas se simula con un bloque de luz invisible que va
 * delante de ti (se quita al moverse, al apagarla o al salir). Gasta pilas: cada pila dura {@link #CARGA_PILA} ticks.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Linterna {

    public static final int CARGA_PILA = 24000; // 20 min de juego real
    private static final Map<UUID, BlockPos> LUZ = new ConcurrentHashMap<>();

    public static void prender(ServerPlayer p) {
        ItemStack m = MochilaItem.puesta(p);
        if (m.isEmpty() || !MochilaItem.tieneMejora(m, "linterna")) {
            p.displayClientMessage(Component.literal("Tu mochila no tiene linterna.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        CompoundTag t = MochilaItem.datos(m);
        boolean on = !t.getBoolean("luz");
        if (on && t.getInt("carga") <= 0 && !pila(p, t)) {
            p.displayClientMessage(Component.literal("La linterna no tiene pilas.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        t.putBoolean("luz", on);
        if (!on) quitar(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.5f, on ? 1.4f : 1.1f);
        p.displayClientMessage(Component.literal(on ? "Linterna prendida (" + t.getInt("carga") / 1200 + " min de pila)." : "Linterna apagada.")
                .withStyle(ChatFormatting.GRAY), true);
    }

    /** Pone una pila nueva si traes. */
    private static boolean pila(ServerPlayer p, CompoundTag t) {
        for (ItemStack st : p.getInventory().items) {
            if (st.is(MochilaRegistro.PILAS.get())) {
                st.shrink(1);
                t.putInt("carga", CARGA_PILA);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        ItemStack m = MochilaItem.puesta(p);
        CompoundTag t = m.isEmpty() ? null : m.getTagElement(MochilaInventario.TAG);
        if (t == null || !t.getBoolean("luz") || !MochilaItem.tieneMejora(m, "linterna") || !p.isAlive()) {
            quitar(p);
            return;
        }
        if (p.tickCount % 20 == 0) {
            int c = t.getInt("carga") - 20;
            if (c <= 0 && !pila(p, t)) {
                t.putBoolean("luz", false);
                t.putInt("carga", 0);
                quitar(p);
                p.displayClientMessage(Component.literal("Se acabaron las pilas de la linterna.").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            if (c > 0) t.putInt("carga", c);
        }
        // la luz va unos bloques delante, donde pega lo que ves (o 5 bloques)
        ServerLevel lvl = p.serverLevel();
        Vec3 ojo = p.getEyePosition(), fin = ojo.add(p.getLookAngle().scale(6));
        BlockHitResult hit = lvl.clip(new ClipContext(ojo, fin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 punto = hit.getLocation().subtract(p.getLookAngle().scale(0.6));
        BlockPos pos = BlockPos.containing(punto);
        BlockPos antes = LUZ.get(p.getUUID());
        if (pos.equals(antes)) return;
        quitar(p);
        if (lvl.getBlockState(pos).isAir()) {
            lvl.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13), 3);
            LUZ.put(p.getUUID(), pos.immutable());
        }
    }

    private static void quitar(ServerPlayer p) {
        BlockPos b = LUZ.remove(p.getUUID());
        if (b != null && p.level().getBlockState(b).is(Blocks.LIGHT)) p.level().setBlock(b, Blocks.AIR.defaultBlockState(), 3);
    }

    @SubscribeEvent
    public static void onSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) quitar(p);
    }

    @SubscribeEvent
    public static void onCambiarMundo(PlayerEvent.PlayerChangedDimensionEvent e) {
        BlockPos b = LUZ.remove(e.getEntity().getUUID());
        if (b == null || !(e.getEntity() instanceof ServerPlayer p)) return;
        ServerLevel antes = p.server.getLevel(e.getFrom());
        if (antes != null && antes.getBlockState(b).is(Blocks.LIGHT)) antes.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
    }

    private Linterna() {}
}
