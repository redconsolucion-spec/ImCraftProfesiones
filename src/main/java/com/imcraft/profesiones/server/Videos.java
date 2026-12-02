package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Temas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Ver un video VHS en una tele: 30 s con corriente; al terminar, todos los que están cerca (6 bloques) ganan teoría. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Videos {

    public static final int DURA = 600;
    /** Unidades de corriente cada 2 s de video. */
    public static final int GASTO = 2;

    private record Video(BlockPos tele, String tema, int[] t) {}

    private static final Map<UUID, Video> VIENDO = new ConcurrentHashMap<>();

    public static boolean esTele(BlockState st) {
        ResourceLocation rl = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (rl == null) return false;
        String p = "_" + rl.getPath() + "_";
        return p.contains("television") || p.contains("_tv_") || p.contains("_tv") || p.contains("monitor") || p.contains("computer")
                || p.contains("laptop");
    }

    public static void poner(ServerPlayer p, BlockPos tele, String tema) {
        if (!Energia.hay(p.serverLevel(), tele, GASTO)) {
            p.displayClientMessage(Component.literal("La tele no tiene corriente: red, generador o baterías/fuente casera a 12 bloques.")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        VIENDO.put(p.getUUID(), new Video(tele.immutable(), tema, new int[]{0}));
        p.displayClientMessage(Component.literal("Pusiste el video de " + Temas.tema(tema).nombre + ". Quédense cerca de la tele.")
                .withStyle(ChatFormatting.GREEN), true);
    }

    /** Antes que la tele haga lo suyo (prender, cambiar canal): con un casete en la mano, se pone el video. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void onClick(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof com.imcraft.profesiones.item.VhsItem vhs)) return;
        if (!esTele(event.getLevel().getBlockState(event.getPos()))) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer p) poner(p, event.getPos(), vhs.tema);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Video v = VIENDO.get(p.getUUID());
        if (v == null) return;
        ServerLevel lvl = p.serverLevel();
        if (!esTele(lvl.getBlockState(v.tele)) || p.distanceToSqr(Vec3.atCenterOf(v.tele)) > 49) {
            VIENDO.remove(p.getUUID());
            p.displayClientMessage(Component.literal("Dejaste de ver el video.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int t = ++v.t[0];
        if (t % 40 == 0) {
            if (!Energia.gastar(lvl, v.tele, GASTO)) {
                VIENDO.remove(p.getUUID());
                p.displayClientMessage(Component.literal("Se fue la luz: se cortó el video.").withStyle(ChatFormatting.RED), true);
                return;
            }
            lvl.playSound(null, v.tele, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.4F, 0.6F + p.getRandom().nextFloat() * 0.8F);
            lvl.sendParticles(ParticleTypes.NOTE, v.tele.getX() + 0.5, v.tele.getY() + 1.1, v.tele.getZ() + 0.5, 1, 0.2, 0, 0.2, 0.5);
        }
        if (t % 20 == 0) {
            int pct = Math.min(100, t * 100 / DURA);
            p.displayClientMessage(Component.literal("Viendo el video: " + pct + " %").withStyle(ChatFormatting.AQUA), true);
        }
        if (t < DURA) return;
        VIENDO.remove(p.getUUID());
        String nombre = Temas.tema(v.tema).nombre;
        for (ServerPlayer o : lvl.players()) {
            if (o.distanceToSqr(Vec3.atCenterOf(v.tele)) > 36) continue;
            boolean nuevo = Conocimiento.aprenderTeoria(o, v.tema, 2);
            o.sendSystemMessage(Component.literal(nuevo ? "Del video aprendiste bastante de " + nombre + ". Falta practicar."
                    : "Ya sabías lo que dice el video de " + nombre + ".").withStyle(nuevo ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        VIENDO.remove(event.getEntity().getUUID());
    }

    private Videos() {}
}
