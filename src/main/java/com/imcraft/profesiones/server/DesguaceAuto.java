package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.PiezaItem;
import com.imcraft.profesiones.item.TanqueItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Sacar gasolina de un auto (manguera + bidón) y desarmar un auto completo con el soplete. */
public final class DesguaceAuto {

    private static final ResourceLocation FUELIUM = new ResourceLocation("vehicle_restored", "fuelium");

    // ------------------------------------------------------------------ sifón

    @Nullable
    public static String faltaSifon(ServerPlayer p, Entity auto) {
        float g = Autos.gasolina(auto);
        if (g < 0) return "Este vehículo no usa gasolina.";
        if (g < 1) return "No le queda gasolina.";
        if (!auto.getPassengers().isEmpty()) return "Que se bajen todos primero.";
        if (bidon(p.getInventory(), true) < 0) return "Necesitas un bidón (jerry can) con espacio en el inventario.";
        return null;
    }

    /** Índice de un bidón donde quepa gasolina, o -1. */
    private static int bidon(Inventory inv, boolean conEspacio) {
        var fluido = ForgeRegistries.FLUIDS.getValue(FUELIUM);
        if (fluido == null) return -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || st.getCount() != 1) continue;
            var cap = st.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
            if (cap.isEmpty()) continue;
            if (!conEspacio) return i;
            if (cap.get().fill(new FluidStack(fluido, 1000), IFluidHandler.FluidAction.SIMULATE) > 0) return i;
        }
        return -1;
    }

    public static void sifon(ServerPlayer p, Entity auto) {
        var fluido = ForgeRegistries.FLUIDS.getValue(FUELIUM);
        int i = bidon(p.getInventory(), true);
        float g = Autos.gasolina(auto);
        if (fluido == null || i < 0 || g < 1) return;
        ItemStack st = p.getInventory().getItem(i);
        IFluidHandlerItem h = st.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (h == null) return;
        int cuanto = h.fill(new FluidStack(fluido, (int) g), IFluidHandler.FluidAction.EXECUTE);
        p.getInventory().setItem(i, h.getContainer());
        // Algo se tira o se pierde en la manguera
        Autos.ponerGasolina(auto, g - cuanto - Math.min(g - cuanto, cuanto * 0.05F));
        ItemStack mano = p.getMainHandItem();
        if (mano.isDamageableItem()) mano.hurtAndBreak(1, p, x -> {});
        p.level().playSound(null, auto.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1F, 0.8F);
        // Chupar la manguera: a veces te tragas gasolina
        Riesgos.tirar(p, "intoxicacion", 0.15 * Riesgos.factorHabilidad(p, "mecanica"), 1, List.of(), "gasolina");
        SkillData.addXp(p, "mecanica", 6);
        p.displayClientMessage(Component.literal("Sacaste " + cuanto + " mB de gasolina.").withStyle(ChatFormatting.GREEN), true);
    }

    // ------------------------------------------------------------------ desarmar el auto completo

    private static final Map<UUID, Long> CONFIRMA = new ConcurrentHashMap<>();

    /** null = empieza; "" = solo avisó (pide otro clic); texto = qué falta. */
    @Nullable
    public static String confirmar(ServerPlayer p, Entity auto) {
        if (!auto.getPassengers().isEmpty()) return "Que se bajen todos primero.";
        if (!hayGas(p.getInventory()) && !p.getAbilities().instabuild) return "El soplete necesita oxígeno y acetileno.";
        String faltaNivel = Requisitos.faltaAccion(p, "desarmar_auto");   // 5.19.1: requisitos_nivel
        if (faltaNivel != null) return "Para desarmar un auto " + faltaNivel;
        long ahora = p.level().getGameTime();
        Long antes = CONFIRMA.get(p.getUUID());
        if (antes == null || ahora - antes > 100) {
            CONFIRMA.put(p.getUUID(), ahora);
            p.displayClientMessage(Component.literal("¿Desarmar el auto completo? Se pierde lo que traiga adentro. Da otro clic para seguir.")
                    .withStyle(ChatFormatting.YELLOW), true);
            return "";
        }
        CONFIRMA.remove(p.getUUID());
        return null;
    }

    public static void desarmar(ServerPlayer p, Entity auto) {
        String tipo = Autos.tipo(auto);
        int meca = SkillData.level(p, "mecanica");
        boolean grande = tipo.equals("mini_bus") || tipo.equals("off_roader") || tipo.equals("sports_car") || tipo.equals("tractor");
        boolean chico = tipo.contains("bike") || tipo.equals("moped") || tipo.equals("go_kart") || tipo.equals("lawn_mower")
                || tipo.equals("shopping_cart") || tipo.equals("bumper_car");
        float esc = grande ? 1.4F : chico ? 0.4F : 1F;
        String llanta = switch (tipo) {
            case "off_roader", "dune_buggy", "atv", "quad_bike" -> "vehicle_restored:off_road_wheel";
            case "sports_car" -> "vehicle_restored:sports_wheel";
            case "go_kart", "shopping_cart", "lawn_mower" -> "vehicle_restored:plastic_wheel";
            default -> "vehicle_restored:standard_wheel";
        };
        String motor = grande ? "vehicle_restored:iron_large_engine" : "vehicle_restored:iron_small_engine";

        soltar(p, auto, "pieza:placa", n(p, 6, 10, esc, meca));
        soltar(p, auto, "pieza:tubo", n(p, 2, 4, esc, meca));
        soltar(p, auto, "pieza:varilla", n(p, 2, 4, esc, meca));
        soltar(p, auto, "imcraftprof:chatarra", n(p, 4, 8, esc, meca));
        soltar(p, auto, "imcraftprof:alambre_cobre", n(p, 2, 4, esc, meca));
        soltar(p, auto, "imcraftprof:remaches", n(p, 6, 12, esc, meca));
        soltar(p, auto, "vehicle_restored:panel", n(p, 1, 3, esc, meca));
        soltar(p, auto, "vehicle_restored:circuit_board", p.getRandom().nextFloat() < 0.5F ? 1 : 0);
        soltar(p, auto, "vehicle_restored:servo_motor", p.getRandom().nextFloat() < 0.4F ? 1 : 0);
        soltar(p, auto, "minecraft:glass_pane", chico ? 0 : n(p, 1, 4, esc, meca));
        soltar(p, auto, "marbledsarsenal:rubber", n(p, 2, 4, esc, meca));
        soltar(p, auto, llanta, p.getRandom().nextInt(chico ? 3 : 5));
        if (p.getRandom().nextFloat() < 0.25F + meca * 0.03F) soltar(p, auto, motor, 1);
        if (p.getRandom().nextFloat() < 0.3F) soltar(p, auto, "imcraftprof:tanque_vacio", 1);
        // 4.19.0: piezas para la energía casera (las bicis y carritos no traen)
        if (!chico && p.getRandom().nextFloat() < 0.85F) soltar(p, auto, "imcraftprof:alternador", 1);
        if (!chico && p.getRandom().nextFloat() < 0.60F) soltar(p, auto, "imcraftprof:bateria_auto", 1);

        auto.level().playSound(null, auto.blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.BLOCKS, 1F, 0.7F);
        auto.discard();
        Riesgos.tirar(p, "ojos", 0.10 * Riesgos.factorHabilidad(p, "mecanica"), 1,
                List.of("imcraftprof:careta_soldar", "imcraftprof:gafas_soldador"), "soplete");
        Riesgos.tirar(p, "espalda", 0.08, 1, List.of(), "desarmar");
        SkillData.addXp(p, "mecanica", 60);
        p.displayClientMessage(Component.literal("Desarmaste el auto.").withStyle(ChatFormatting.GREEN), true);
    }

    private static int n(ServerPlayer p, int min, int max, float esc, int meca) {
        int k = min + p.getRandom().nextInt(max - min + 1);
        k = Math.round(k * esc);
        if (p.getRandom().nextFloat() < meca * 0.05F) k++;
        return k;
    }

    private static void soltar(ServerPlayer p, Entity auto, String id, int n) {
        if (n <= 0) return;
        ItemStack st;
        if (id.startsWith("pieza:")) {
            var ro = ModItems.PIEZAS.get(id.substring(6));
            if (ro == null || !(ro.get() instanceof PiezaItem pi)) return;
            st = PiezaItem.crear(pi, "hierro", p.getRandom().nextFloat() < 0.4F ? 2 : 1, 0, n);
        } else {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return;
            Item it = ForgeRegistries.ITEMS.getValue(rl);
            if (it == null) return;
            st = new ItemStack(it, Math.min(n, it.getMaxStackSize()));
        }
        auto.spawnAtLocation(st, 0.5F);
    }

    public static boolean hayGas(Inventory inv) {
        boolean o = false, a = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof TanqueItem t) {
                if (t.gas.equals("oxigeno")) o = true;
                if (t.gas.equals("acetileno")) a = true;
            }
        }
        return o && a;
    }

    private DesguaceAuto() {}
}
