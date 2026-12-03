package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ArmaItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Armas nuevas (4.24): lo que no cabe en el objeto. Refuerzos del garrote (clavos y púas), punta de cuchillo amarrado en la
 * lanza, empujón del mazo y destazar con el cuchillo.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Armas {

    private static final UUID DANO = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e52");

    /** Daño extra del garrote según su refuerzo. */
    public static double danoRefuerzo(String refuerzo) {
        return switch (refuerzo) {
            case "clavos" -> 1.5;
            case "puas" -> 2.5;
            default -> 0;
        };
    }

    /** Desgaste extra del garrote según su refuerzo. */
    public static double desgasteRefuerzo(String refuerzo) {
        return switch (refuerzo) {
            case "clavos" -> 1.3;
            case "puas" -> 1.15;
            default -> 1;
        };
    }

    /** Lanza con un cuchillo amarrado de punta: pega 1 menos que con punta forjada. */
    public static final double CUCHILLO_EN_LANZA = -1;

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent e) {
        if (e.getSlotType() != EquipmentSlot.MAINHAND || !(e.getItemStack().getItem() instanceof ArmaItem)) return;
        CompoundTag c = Componentes.datos(e.getItemStack());
        if (c == null) return;
        CompoundTag h = c.getCompound("hoja");
        double d = danoRefuerzo(h.getString("refuerzo"));
        if ("cuchillo".equals(h.getString("forma"))) d += CUCHILLO_EN_LANZA;
        if (d != 0) e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DANO, "imcraft_arma", d, AttributeModifier.Operation.ADDITION));
    }

    /** El mazo empuja de más. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p) return;
        if (!(p.getMainHandItem().getItem() instanceof ArmaItem a) || !a.tipo.equals("mazo")) return;
        float rad = p.getYRot() * Mth.DEG_TO_RAD;
        e.getEntity().knockback(0.6, Mth.sin(rad), -Mth.cos(rad));
    }

    /** Destazar: con el cuchillo los animales dan 1 más de carne y cuero (buena o mejor: a veces 2) y a veces un tendón. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Animal) || !(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        ItemStack arma = p.getMainHandItem();
        if (!(arma.getItem() instanceof ArmaItem a) || !a.tipo.equals("cuchillo")) return;
        boolean buena = CalidadEvents.calidad(arma) >= 3;
        for (ItemEntity ie : e.getDrops()) {
            ItemStack s = ie.getItem();
            if (!s.isEdible() && !s.is(Items.LEATHER) && !s.is(Items.RABBIT_HIDE)) continue;
            int mas = 1 + (buena && p.getRandom().nextBoolean() ? 1 : 0);
            ItemStack n = s.copy();
            n.grow(mas);
            ie.setItem(n);
        }
        // 5.0: tendón para la cuerda del arco (la mitad de las veces)
        if (p.getRandom().nextBoolean()) {
            var ent = e.getEntity();
            e.getDrops().add(new ItemEntity(ent.level(), ent.getX(), ent.getY(), ent.getZ(),
                    new ItemStack(com.imcraft.profesiones.item.ModItems.TENDON.get())));
        }
    }

    private Armas() {}
}
