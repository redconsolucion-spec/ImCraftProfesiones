package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.mesa.MesaBlock;
import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.imcraft.profesiones.block.mesa.MesaMenu;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Mesas;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

/** Uso de las mesas propias: se ensucian y gastan; si están sucias fallan y pueden causar accidentes. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class MesaEvents {

    /** La mesa de crafteo de vanilla se cambia por la mesa de trabajo al usarla. */
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!MesaReglas.activas()) return;
        BlockState st = event.getLevel().getBlockState(event.getPos());
        if (!st.is(Blocks.CRAFTING_TABLE)) return;
        if (event.getEntity().isShiftKeyDown() && !event.getEntity().getMainHandItem().isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide) return;
        Direction f = event.getEntity().getDirection().getOpposite();
        BlockState nueva = ModBlocks.MESAS.get("mesa_trabajo").get().defaultBlockState().setValue(MesaBlock.FACING, f);
        event.getLevel().setBlock(event.getPos(), nueva, 3);
        nueva.use(event.getLevel(), event.getEntity(), event.getHand(), event.getHitVec());
    }

    /** Fabricaste en una mesa propia. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(p.containerMenu instanceof MesaMenu menu)) return;
        if (!MesaReglas.activas()) return;
        MesaBlockEntity be = MesaBlock.datos(p.level(), menu.pos);
        Mesas.Mesa m = Mesas.get(menu.mesa);
        if (be == null || m == null) return;
        if (m.id().equals("soldadura")) Soldar.gastar(p, be, event.getCrafting());
        usar(p, be, m, event.getCrafting(), menu);
        if (m.id().equals("fragua")) SkillData.addXp(p, "herreria", 6);
    }

    /**
     * Uso de una mesa: falla o mala calidad si está sucia, accidente si está muy sucia, y se ensucia y gasta.
     * hecho puede ser vacío (vaciar en la fragua: la calidad ya se calculó aparte). menu: para devolver material, o null.
     */
    public static void usar(ServerPlayer p, MesaBlockEntity be, Mesas.Mesa m, ItemStack hecho, @org.jetbrains.annotations.Nullable MesaMenu menu) {
        float s = be.suciedad;
        RandomHolder r = new RandomHolder(p);

        // 1) Mesa sucia (50 % o más): a veces sale mal
        if (s >= 50 && !hecho.isEmpty()) {
            double falla = (s - 50) / 50.0 * 0.30 * be.mult("fallas");
            if (r.next() < falla && menu != null) {
                for (int i = 1; i <= 9 && i < menu.slots.size(); i++) {
                    ItemStack in = menu.getSlot(i).getItem();
                    if (!in.isEmpty() && r.next() < 0.5) ItemHandlerHelper.giveItemToPlayer(p, in.copyWithCount(1));
                }
                hecho.setCount(0);
                p.displayClientMessage(Component.literal("La mesa está tan sucia que te salió mal. Recuperaste parte del material.")
                        .withStyle(ChatFormatting.GOLD), true);
            } else if (hecho.isDamageableItem() && r.next() < 0.5 * be.mult("fallas")) {
                int dano = (int) (hecho.getMaxDamage() * (0.1 + r.next() * 0.2));
                hecho.setDamageValue(Math.min(hecho.getMaxDamage() - 1, Math.max(hecho.getDamageValue(), dano)));
                p.displayClientMessage(Component.literal("Salió de mala calidad por la mesa sucia.").withStyle(ChatFormatting.GOLD), true);
            }
        }
        // Mejoras que rinden más
        if (!hecho.isEmpty() && hecho.isStackable() && hecho.getCount() < hecho.getMaxStackSize() && r.next() < be.rinde()) {
            hecho.grow(1);
            p.displayClientMessage(Component.literal("¡Te rindió una de más!").withStyle(ChatFormatting.GREEN), true);
        }

        // 2) Accidente (75 % o más)
        if (s >= 75 && Riesgos.activos()) {
            double prob = (s >= 90 ? 0.15 : 0.05) * be.mult("accidentes");
            if (r.next() < prob * Math.max(0, KitConfig.settings().riesgo_multiplicador)) accidente(p, m, be, s >= 90);
        }

        // 3) Se ensucia y se gasta
        double mult = Math.max(0, KitConfig.settings().mesas_suciedad_multiplicador);
        float suc = (float) ((m.peligrosa() ? 2.0 : 1.0) * (0.75 + r.next() * 0.5) * mult * be.mult("suciedad"));
        float des = (float) ((m.peligrosa() ? 0.6 : 0.3) * mult * be.mult("desgaste"));
        if (m.id().equals("fragua")) suc *= 0.3F;   // en la fragua la escoria sale al fundir
        int antes = s >= 90 ? 3 : s >= 75 ? 2 : s >= 50 ? 1 : 0;
        if (be.energia == 1 && (be.tieneEspecial("electrica") || be.tieneEspecial("motor")))   // 5.15.0: lo eléctrico gasta al fabricar
            Energia.gastar(p.serverLevel(), be.getBlockPos(), KitConfig.settings().energia_mesa);
        be.gastarMejoras(p); // 5.11: antes de ensuciarse (cuenta como estaba la mesa)
        be.cambiar(suc, des);
        int ahora = be.suciedad >= 90 ? 3 : be.suciedad >= 75 ? 2 : be.suciedad >= 50 ? 1 : 0;
        if (ahora > antes) {
            String aviso = switch (ahora) {
                case 1 -> " ya está sucia: a veces va a salir mal lo que hagas.";
                case 2 -> " está muy sucia: puede pasar un accidente.";
                default -> " está asquerosa: es peligroso usarla y se puede romper.";
            };
            p.sendSystemMessage(Component.literal(m.nombre() + aviso + " Límpiala con "
                    + String.join(" o ", m.limpiadores().stream().map(com.imcraft.profesiones.item.LimpiezaItem::nombre).toList()) + ".")
                    .withStyle(ahora >= 2 ? ChatFormatting.RED : ChatFormatting.GOLD));
        }
        if (be.rota()) {
            p.closeContainer();
            p.sendSystemMessage(Component.literal(m.nombre() + " se rompió de tanto uso. Repárala con "
                    + com.imcraft.profesiones.item.LimpiezaItem.nombre(m.repuesto()) + ".").withStyle(ChatFormatting.RED));
        }
    }

    /** Accidente en la mesa: daña uno o varios sentidos; con la protección baja un escalón (de grave a moderado). */
    static void accidente(ServerPlayer p, Mesas.Mesa m, MesaBlockEntity be, boolean muySucia) {
        ServerLevel lvl = p.serverLevel();
        var c = be.getBlockPos().getCenter();
        switch (m.efecto()) {
            case "explosion" -> {
                lvl.playSound(null, be.getBlockPos(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.2F);
                lvl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.6, c.z, 2, 0.3, 0.2, 0.3, 0);
                Sintomas.atraer(p, 32);
            }
            case "fuego" -> {
                lvl.playSound(null, be.getBlockPos(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
                lvl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.6, c.z, 30, 0.4, 0.3, 0.4, 0.02);
                lvl.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.8, c.z, 12, 0.3, 0.3, 0.3, 0.01);
                p.setSecondsOnFire(2);
            }
            case "chispa" -> {
                lvl.playSound(null, be.getBlockPos(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.5F, 1.8F);
                lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 0.6, c.z, 25, 0.4, 0.3, 0.4, 0.2);
            }
            default -> lvl.playSound(null, be.getBlockPos(), SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        p.sendSystemMessage(Component.literal(m.accidente()).withStyle(ChatFormatting.DARK_RED));
        p.hurt(p.damageSources().generic(), m.peligrosa() ? 3.0F : 1.5F);
        // Uno o dos golpes de la lista
        int n = Math.min(m.golpes().size(), 1 + (muySucia && p.getRandom().nextBoolean() ? 1 : 0));
        java.util.List<Mesas.Golpe> lista = new java.util.ArrayList<>(m.golpes());
        java.util.Collections.shuffle(lista, new java.util.Random(p.getRandom().nextLong()));
        for (int i = 0; i < n; i++) {
            Mesas.Golpe g = lista.get(i);
            boolean protegido = !g.proteccion().isEmpty() && Riesgos.usarProteccion(p, g.proteccion());
            int pts = protegido ? Padecimientos.UMBRAL[1] : (m.peligrosa() ? Padecimientos.UMBRAL[2] : Padecimientos.UMBRAL[1] + 1);
            if (protegido) {
                p.displayClientMessage(Component.literal("La protección aguantó lo peor.").withStyle(ChatFormatting.YELLOW), true);
            }
            Salud.sumar(p, g.tipo(), pts, true);
        }
        // Muy sucia: se puede romper
        if (muySucia && p.getRandom().nextDouble() < 0.3) be.cambiar(0, 100);
    }

    /** Azar del jugador (para no repetir p.getRandom().nextDouble() por todos lados). */
    private record RandomHolder(ServerPlayer p) {
        double next() {
            return p.getRandom().nextDouble();
        }
    }

    private MesaEvents() {}
}
