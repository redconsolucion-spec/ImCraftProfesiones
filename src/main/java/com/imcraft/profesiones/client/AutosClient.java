package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.RefuerzoItem;
import com.imcraft.profesiones.server.Autos;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Vehicle Restored recoge el vehículo con agachado + clic derecho (lo manda desde el cliente, antes de que el servidor vea
 * el clic). Si traes en la mano algo que sirve para el auto (refuerzo, desarmador, soplete, manguera, vidrio), no se recoge:
 * el clic va a RefuerzosAuto como clic normal.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
public final class AutosClient {

    private static boolean sirveParaAuto(ItemStack st) {
        return st.getItem() instanceof RefuerzoItem || st.is(ModItems.DESARMADOR.get()) || st.is(ModItems.SOPLETE.get())
                || st.is(ModItems.MANGUERA.get()) || st.is(Items.GLASS_PANE);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUsar(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || !mc.player.isShiftKeyDown()) return;
        HitResult hr = mc.hitResult;
        if (!(hr instanceof EntityHitResult ehr) || hr.getType() != HitResult.Type.ENTITY) return;
        Entity auto = ehr.getEntity();
        if (!Autos.es(auto) || !sirveParaAuto(mc.player.getMainHandItem())) return;
        // nosotros mandamos el clic al servidor y nadie más lo ve (así no se recoge el auto)
        e.setCanceled(true);
        e.setSwingHand(false);
        mc.gameMode.interact(mc.player, auto, InteractionHand.MAIN_HAND);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    /** Del lado del cliente, que nadie más reaccione a ese clic (el servidor lo recibe igual: el paquete ya salió). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClicAuto(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) {
        bloquear(e, e.getTarget());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClicAutoPunto(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific e) {
        bloquear(e, e.getTarget());
    }

    private static void bloquear(net.minecraftforge.event.entity.player.PlayerInteractEvent e, Entity auto) {
        if (!e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        if (!e.getEntity().isShiftKeyDown() || !Autos.es(auto) || !sirveParaAuto(e.getEntity().getMainHandItem())) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
    }

    private AutosClient() {}
}
