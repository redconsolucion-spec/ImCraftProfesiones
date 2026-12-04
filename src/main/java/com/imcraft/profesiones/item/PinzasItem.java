package com.imcraft.profesiones.item;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.server.Autos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Pinzas de batería (5.15.5): clic a un auto de Vehicle Restored y luego a un banco de baterías (6 bloques). El auto queda en
 * ralentí cargándolas con su gasolina; se sueltan si el auto se aleja, se le acaba la gasolina o con Shift + mano vacía en el banco.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public class PinzasItem extends Item {

    public PinzasItem(Properties p) {
        super(p);
    }

    @SubscribeEvent
    public static void onAuto(PlayerInteractEvent.EntityInteract e) {
        ItemStack st = e.getItemStack();
        if (!(st.getItem() instanceof PinzasItem) || !Autos.es(e.getTarget())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Entity auto = e.getTarget();
        float g = Autos.gasolina(auto);
        if (g < 0) {
            p.displayClientMessage(Component.literal("Este vehículo no tiene motor.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        st.getOrCreateTag().putUUID("imcraft_auto", auto.getUUID());
        p.serverLevel().playSound(null, auto.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.4F);
        p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "Pinzas en la batería del auto (%.1f L de gasolina): ahora clic al banco de baterías.",
                g / 1000)).withStyle(ChatFormatting.YELLOW), true);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (l.isClientSide || !(ctx.getPlayer() instanceof ServerPlayer p) || !(l instanceof ServerLevel sl)) return InteractionResult.sidedSuccess(l.isClientSide);
        ItemStack st = ctx.getItemInHand();
        if (!(l.getBlockEntity(ctx.getClickedPos()) instanceof EnergiaBlockEntity b) || b.tipo() != EnergiaTipo.BANCO_BATERIAS) return InteractionResult.PASS;
        String r;
        if (st.getTag() == null || !st.getTag().hasUUID("imcraft_auto")) r = "Primero da clic con las pinzas a un auto.";
        else if (b.auto != null) r = "Este banco ya tiene un auto conectado (Shift + mano vacía para soltarlo).";
        else {
            Entity auto = sl.getEntity(st.getTag().getUUID("imcraft_auto"));
            if (auto == null) r = "Ese auto ya no está.";
            else if (auto.distanceToSqr(ctx.getClickedPos().getCenter()) > 36) r = "El auto está muy lejos: acércalo a 6 bloques.";
            else if (Autos.gasolina(auto) <= 0) r = "El auto no tiene gasolina.";
            else {
                b.conectarAuto(auto);
                if (!p.getAbilities().instabuild) st.shrink(1);
                l.playSound(null, ctx.getClickedPos(), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                r = "Conectaste el auto: queda en ralentí cargando las baterías con su gasolina.";
            }
        }
        p.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Clic a un auto y luego a un banco de baterías: el auto las carga en ralentí.").withStyle(ChatFormatting.GRAY));
    }
}
