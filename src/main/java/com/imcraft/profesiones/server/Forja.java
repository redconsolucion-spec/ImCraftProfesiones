package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.data.Mesas;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.MoldeItem;
import com.imcraft.profesiones.item.PiezaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Vaciar el metal fundido de la fragua en el molde. */
public final class Forja {

    /** Cuánto tiempo sigue al rojo vivo la pieza (30 s). */
    public static final long CALIENTE = 600;

    public static void vaciar(ServerPlayer p, MesaBlockEntity be) {
        ItemStack molde = be.horno.getItem(4);
        if (!(molde.getItem() instanceof MoldeItem mi)) {
            p.displayClientMessage(Component.literal("Pon un molde.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!be.horno.getItem(5).isEmpty()) {
            p.displayClientMessage(Component.literal("Saca primero la pieza anterior.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        int costo = Fragua.FORMAS.getOrDefault(mi.forma, 100);
        if (be.metal.isEmpty() || be.fundido < costo) {
            p.displayClientMessage(Component.literal("No hay suficiente metal fundido (" + costo / 100.0 + " lingotes).")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Fragua.Metal metal = Fragua.METALES.get(be.metal);
        if (metal == null || be.temperatura < metal.fusion()) {
            p.displayClientMessage(Component.literal(be.solido
                    ? "El metal se solidificó en el crisol: echa combustible para volver a fundirlo (saldrá más escoria)."
                    : "El metal se está enfriando: sube la temperatura.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        ItemStack salida;
        Fragua.Simple simple = Fragua.SIMPLE.get(mi.forma);
        if (simple != null) {
            if (!simple.metales().contains(be.metal)) {
                p.displayClientMessage(Component.literal("Con " + metal.nombre().toLowerCase() + " no se hacen "
                        + Fragua.NOMBRE_FORMA.get(mi.forma) + ".").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            String id = simple.item();
            if (mi.forma.equals("lingote")) id = Fragua.LINGOTE.getOrDefault(be.metal, "minecraft:iron_ingot");
            else if (mi.forma.equals("pepitas")) id = Fragua.PEPITA.getOrDefault(be.metal, "minecraft:iron_nugget");
            Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
            if (it == null || it == Items.AIR) it = mi.forma.equals("pepitas") ? Items.IRON_NUGGET : Items.IRON_INGOT;
            salida = new ItemStack(it, simple.cantidad());
        } else {
            boolean herramienta = Fragua.HERRAMIENTA.containsKey(mi.forma);
            if (herramienta && Fragua.PREFIJO.getOrDefault(be.metal, "").isEmpty()) {
                p.displayClientMessage(Component.literal("Con " + metal.nombre().toLowerCase() + " no se hacen herramientas.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            int calidad = Fragua.calidad(be.suciedad, SkillData.level(p, "herreria"), p.getRandom().nextDouble());
            if (Leyenda.es(p, "herreria")) calidad = Math.max(calidad, 3); // 4.22: la leyenda nunca cuela peor que «buena»
            if (be.mult("fallas") < 1 && calidad < 4 && p.getRandom().nextDouble() < 0.25) calidad++;
            PiezaItem pieza = (PiezaItem) ModItems.PIEZAS.get(mi.forma).get();
            salida = PiezaItem.crear(pieza, be.metal, calidad, p.level().getGameTime() + CALIENTE, Fragua.PIEZA.getOrDefault(mi.forma, 1));
        }
        // Conocimiento: sin saber, el colado sale mal (pieza mala o se riega y queda escoria)
        String temaF = be.metal.equals("netherita") || be.metal.equals("diamante") ? "herreria_avanzada" : "herreria";
        if (Conocimiento.intento(p, temaF, -1)) {
            if (salida.getItem() instanceof PiezaItem pi && p.getRandom().nextBoolean()) {
                salida = PiezaItem.crear(pi, be.metal, 1, p.level().getGameTime() + CALIENTE, salida.getCount());
                p.displayClientMessage(Component.literal("Salió con burbujas y grietas: pieza mala (no sabes bien cómo colar).")
                        .withStyle(ChatFormatting.GOLD), true);
            } else {
                salida = new ItemStack(ModItems.ESCORIA.get(), 1 + p.getRandom().nextInt(2));
                p.displayClientMessage(Component.literal("Se te regó el metal: solo quedó escoria (no sabes bien cómo colar).")
                        .withStyle(ChatFormatting.RED), true);
                Riesgos.tirar(p, "manos", 0.25, 1, java.util.List.of("imcraftprof:guantes_cuero"), "metal regado");
            }
        }
        be.fundido -= costo;
        if (be.fundido <= 0) {
            be.fundido = 0;
            be.metal = "";
        }
        be.horno.setItem(5, salida);
        molde.hurtAndBreak(1, p, pl -> { });
        if (molde.isEmpty()) be.horno.setItem(4, ItemStack.EMPTY);
        be.horno.setChanged();
        p.level().playSound(null, be.getBlockPos(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.0F, 0.8F);
        p.level().playSound(null, be.getBlockPos(), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.4F, 1.4F);
        Sintomas.atraer(p, 20);
        SkillData.addXp(p, "herreria", 15);
        // Riesgos de la herrería y uso de la mesa (accidentes, desgaste)
        Riesgos.fabricar(p, new ItemStack(be.metal.equals("netherita") ? Items.NETHERITE_SWORD : Items.IRON_SWORD));
        MesaEvents.usar(p, be, Mesas.get("fragua"), ItemStack.EMPTY, null);
    }

    private Forja() {}
}
