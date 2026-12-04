package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.server.Carga;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * 5.13.3: mochila rota envuelta en una bolsa de plástico o en una sábana. Ya no pierde cosas, pero no se abre, solo se
 * carga en las manos (si pesa más que tu límite, en las dos) y pesa completa. Se desenvuelve sola en la cuadrícula.
 */
public class BultoItem extends Item {

    public static final String TAG = "imcraft_bulto";
    /** "bolsa" o "sabana". */
    public final String envoltura;

    public BultoItem(String envoltura, Properties props) {
        super(props.stacksTo(1));
        this.envoltura = envoltura;
    }

    public static ItemStack envolver(ItemStack mochila, BultoItem como) {
        ItemStack b = new ItemStack(como);
        b.getOrCreateTagElement(TAG).put("mochila", mochila.save(new CompoundTag()));
        return b;
    }

    public static ItemStack mochila(ItemStack bulto) {
        CompoundTag t = bulto.getTagElement(TAG);
        return t == null ? ItemStack.EMPTY : ItemStack.of(t.getCompound("mochila"));
    }

    /** Lo que se regresa al desenvolver. */
    public ItemStack envolturaItem() {
        return new ItemStack(envoltura.equals("bolsa") ? MochilaRegistro.BOLSA.get() : MochilaRegistro.SABANA.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (!level.isClientSide) p.displayClientMessage(Component.literal("Está envuelta: desenvuélvela en la cuadrícula del inventario.")
                .withStyle(ChatFormatting.GRAY), true);
        return InteractionResultHolder.pass(p.getItemInHand(hand));
    }

    @Override
    public Component getName(ItemStack st) {
        ItemStack m = mochila(st);
        return m.isEmpty() ? super.getName(st) : Component.translatable(getDescriptionId()).append(": " + m.getHoverName().getString());
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        ItemStack m = mochila(st);
        if (!m.isEmpty()) tip.add(Component.literal("Adentro: " + m.getHoverName().getString() + " rota, con " + MochilaItem.ocupados(m)
                + " cosas").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Solo se carga en las manos; si pesa más que tu límite, en las dos").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("No se abre: ponla sola en la cuadrícula para desenvolverla").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** ¿Pesa más de lo que aguanta este jugador? (entonces ocupa las dos manos) */
    public static boolean pesado(Player p, ItemStack bulto) {
        return Carga.activa() && Carga.kg(bulto) > Carga.limite(p);
    }

    // ------------------------------------------------------------------ se carga abrazado

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return com.imcraft.profesiones.client.mochila.BultoPose.pose();
            }
        });
    }
}
