package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Armaduras con forro y correas (5.1, PROPUESTA §1E). NBT "imcraft_arm" {forro, correa, uso}. La pieza recién hecha con placas
 * sale sin forro ni correas; se los pone {@link ArmaduraRecipe} en la mesa de costura.
 * - Forro: sin forro −0.5 de armadura y cansa más al correr; acolchado +1 de dureza; lana +0.5 de dureza; cuero desgaste ×0.75.
 * - Correas (cuero, hilo o trapo): se aflojan con los golpes; floja o sin correas, la pieza da 30 % menos armadura hasta
 *   reajustarlas (la pieza sola en cualquier mesa o en el inventario).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Armaduras {

    public static final String TAG = "imcraft_arm";

    /** Golpes que aguantan las correas antes de aflojarse. */
    public static final Map<String, Integer> AGUANTE = Map.of("cuero", 300, "hilo", 180, "trapo", 100);

    private static final Map<EquipmentSlot, UUID> UUIDS = Map.of(
            EquipmentSlot.HEAD, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a101"),
            EquipmentSlot.CHEST, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a102"),
            EquipmentSlot.LEGS, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a103"),
            EquipmentSlot.FEET, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a104"));
    private static final Map<EquipmentSlot, UUID> UUIDS_DUREZA = Map.of(
            EquipmentSlot.HEAD, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a111"),
            EquipmentSlot.CHEST, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a112"),
            EquipmentSlot.LEGS, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a113"),
            EquipmentSlot.FEET, UUID.fromString("0b6f3a52-6c1e-4c51-9a1f-51d0e3c1a114"));

    /** Armaduras que llevan forro y correas: las de metal (no las de cuero ni el caparazón de tortuga). */
    public static boolean aplica(ItemStack st) {
        return st.getItem() instanceof ArmorItem a && a.getMaterial() != ArmorMaterials.LEATHER && a.getMaterial() != ArmorMaterials.TURTLE;
    }

    public static CompoundTag datos(ItemStack st) {
        return st.getTagElement(TAG);
    }

    /** Pieza recién hecha: sin forro ni correas. */
    public static void nueva(ItemStack st) {
        if (!aplica(st)) return;
        CompoundTag t = st.getOrCreateTagElement(TAG);
        t.putString("forro", "");
        t.putString("correa", "");
        t.putInt("uso", 0);
    }

    public static boolean floja(CompoundTag t) {
        String c = t.getString("correa");
        return c.isEmpty() || t.getInt("uso") >= AGUANTE.getOrDefault(c, 100);
    }

    public static double desgaste(ItemStack st) {
        CompoundTag t = datos(st);
        return t != null && "cuero".equals(t.getString("forro")) ? 0.75 : 1;
    }

    public static void descripcion(ItemStack st, List<Component> out) {
        CompoundTag t = datos(st);
        if (t == null || !aplica(st)) return;
        String f = t.getString("forro");
        out.add(Component.literal(switch (f) {
            case "acolchado" -> "Forro de tela acolchada: dureza +1";
            case "lana" -> "Forro de lana: dureza +0.5";
            case "cuero" -> "Forro de cuero: desgaste ×0.75";
            default -> "Sin forro: armadura −0.5 y cansa más al correr";
        }).withStyle(ChatFormatting.GRAY));
        String c = t.getString("correa");
        if (c.isEmpty()) {
            out.add(Component.literal("Sin correas: armadura −30 %").withStyle(ChatFormatting.RED));
        } else if (floja(t)) {
            out.add(Component.literal("Correas de " + c + " flojas: armadura −30 % (reajústalas: la pieza sola en la mesa)")
                    .withStyle(ChatFormatting.RED));
        } else {
            int quedan = AGUANTE.getOrDefault(c, 100) - t.getInt("uso");
            out.add(Component.literal("Correas de " + c + " (aguantan " + quedan + " golpes más)").withStyle(ChatFormatting.GRAY));
        }
        if (f.isEmpty() || c.isEmpty())
            out.add(Component.literal("Forro y correas: en la mesa de costura (pieza + forro y/o correa)").withStyle(ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent e) {
        ItemStack st = e.getItemStack();
        if (!(st.getItem() instanceof ArmorItem a) || e.getSlotType() != a.getEquipmentSlot()) return;
        CompoundTag t = datos(st);
        if (t == null || !aplica(st)) return;
        EquipmentSlot slot = a.getEquipmentSlot();
        double arm = 0, dur = 0;
        switch (t.getString("forro")) {
            case "acolchado" -> dur += 1;
            case "lana" -> dur += 0.5;
            case "cuero" -> {}
            default -> arm -= 0.5;
        }
        if (floja(t)) arm -= a.getDefense() * 0.3;
        if (arm != 0) e.addModifier(Attributes.ARMOR, new AttributeModifier(UUIDS.get(slot), "imcraft_forro_correas", arm,
                AttributeModifier.Operation.ADDITION));
        if (dur != 0) e.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(UUIDS_DUREZA.get(slot), "imcraft_forro", dur,
                AttributeModifier.Operation.ADDITION));
    }

    /** Cada golpe que para la armadura afloja un poco las correas. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        for (ItemStack st : p.getArmorSlots()) {
            CompoundTag t = datos(st);
            if (t == null || !aplica(st) || t.getString("correa").isEmpty() || floja(t)) continue;
            t.putInt("uso", t.getInt("uso") + 1);
            if (floja(t)) p.displayClientMessage(Component.literal("Se aflojaron las correas: " + st.getHoverName().getString()
                    + ". Reajústalas en una mesa.").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Sin forro cansa más al correr. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isSprinting()) return;
        int n = 0;
        for (ItemStack st : p.getArmorSlots()) {
            CompoundTag t = datos(st);
            if (t != null && aplica(st) && t.getString("forro").isEmpty()) n++;
        }
        if (n > 0) p.causeFoodExhaustion(0.04F * n);
    }

    private Armaduras() {}
}
