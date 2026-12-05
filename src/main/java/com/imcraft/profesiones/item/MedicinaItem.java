package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Padecimientos;
import com.imcraft.profesiones.data.Tratamientos;
import com.imcraft.profesiones.server.Salud;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Medicina para un padecimiento: clic derecho sostenido para tomarla, o clic derecho sobre otro jugador para curarlo.
 * Quita puntos (el severo no baja) y da alivio de síntomas unos minutos. Primeros auxilios la hace rendir más.
 */
public class MedicinaItem extends Item {

    /** Medio día del juego entre dosis del mismo padecimiento. */
    private static final long ENTRE_DOSIS = 12000;

    public final Tratamientos.Medicina med;

    public MedicinaItem(Tratamientos.Medicina med, Properties props) {
        super(props);
        this.med = med;
    }

    /** Qué padecimientos de esta medicina tiene el paciente y se pueden tratar ahora; o el motivo si ninguno. */
    private List<String> tratables(Player paciente, StringBuilder motivo) {
        List<String> out = new ArrayList<>();
        boolean alguno = false;
        for (String t : med.tipos()) {
            if (Salud.etapa(paciente, t) < Padecimientos.LEVE) continue;
            alguno = true;
            long ult = Salud.ultimoTrato(paciente, t);
            long ahora = paciente.level().getGameTime();
            if (ult > 0 && ult <= ahora && ahora - ult < ENTRE_DOSIS) continue;
            out.add(t);
        }
        if (out.isEmpty()) motivo.append(alguno ? "Todavía hace efecto la dosis anterior." : "No lo necesita.");
        return out;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            StringBuilder motivo = new StringBuilder();
            if (tratables(player, motivo).isEmpty()) {
                player.displayClientMessage(Component.literal(motivo.toString().replace("No lo necesita", "No lo necesitas"))
                        .withStyle(ChatFormatting.YELLOW), true);
                return InteractionResultHolder.fail(stack);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return med.id().equals("ferula") || med.id().equals("pomada_quemaduras") ? UseAnim.BOW : UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p)) return stack;
        if (aplicar(p, p)) {
            if (!p.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }

    /** Curar a otro jugador: clic derecho sobre él. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer medico) || !(target instanceof ServerPlayer paciente)) return InteractionResult.PASS;
        if (aplicar(medico, paciente)) {
            if (!medico.getAbilities().instabuild) stack.shrink(1);
            paciente.sendSystemMessage(Component.literal(medico.getGameProfile().getName() + " te dio " + med.nombre().toLowerCase() + ".")
                    .withStyle(ChatFormatting.GREEN));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.FAIL;
    }

    /** 5.21.1: tomarla desde «Mi personaje» (la pila puede estar en cualquier lugar del inventario). */
    public static void tomarDesdeMenu(ServerPlayer p, String tipo) {
        ItemStack mejor = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.getItem() instanceof MedicinaItem m && m.med.tipos().contains(tipo)
                    && (mejor.isEmpty() || m.med.puntos() > ((MedicinaItem) mejor.getItem()).med.puntos())) mejor = st;
        }
        if (mejor.isEmpty()) {
            p.displayClientMessage(Component.literal("No traes medicina para eso.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (((MedicinaItem) mejor.getItem()).aplicar(p, p) && !p.getAbilities().instabuild) mejor.shrink(1);
    }

    private boolean aplicar(ServerPlayer medico, ServerPlayer paciente) {
        StringBuilder motivo = new StringBuilder();
        List<String> tipos = tratables(paciente, motivo);
        if (tipos.isEmpty()) {
            medico.displayClientMessage(Component.literal(medico == paciente ? motivo.toString().replace("No lo necesita", "No lo necesitas")
                    : paciente.getGameProfile().getName() + ": " + motivo).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        int nivel = SkillData.level(medico, "primeros_auxilios");
        int puntos = med.puntos() + nivel / 4;
        long alivio = (long) (med.alivio() * 1200L * (1 + nivel * 0.05));
        for (String t : tipos) Salud.tratar(paciente, t, puntos, alivio);
        SkillData.addXp(medico, "primeros_auxilios", medico == paciente ? 10 : 20);
        paciente.level().playSound(null, paciente.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.7F, 1.1F);
        medico.displayClientMessage(Component.literal((medico == paciente ? "Te " : "Le ") + "hizo efecto: "
                + med.nombre().toLowerCase() + ".").withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        List<String> nombres = new ArrayList<>();
        for (String t : med.tipos()) {
            Padecimientos.Tipo info = Padecimientos.get(t);
            if (info != null) nombres.add(info.nombre().toLowerCase());
        }
        tooltip.add(Component.literal("Trata: " + String.join(", ", nombres)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Baja " + med.puntos() + " puntos y quita los síntomas " + med.alivio() + " min")
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.literal("El severo no se cura: solo se alivia").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Clic derecho: tomar · sobre otro jugador: dársela").withStyle(ChatFormatting.DARK_GRAY));
    }
}
