package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Magazines;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.network.LockHintPacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Recetas bloqueadas al estilo PZ: en la mesa de crafteo y en el inventario, si no conoces la receta
 * el resultado no aparece. Se aprende leyendo la revista o subiendo la habilidad.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class RecipeLock {

    /** Último aviso por jugador (para no llenar la pantalla de mensajes). */
    private static final Map<UUID, Long> LAST_HINT = new ConcurrentHashMap<>();

    // ------------------------------------------------------------ coincidencias

    /** ¿Este patrón ("mod:item", "mod:*_engine" o "#tag") coincide con el objeto? */
    public static boolean matches(String pattern, ItemStack stack) {
        if (pattern == null || pattern.isBlank()) return false;
        if (pattern.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(pattern.substring(1));
            return tag != null && stack.is(TagKey.create(Registries.ITEM, tag));
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String full = id.toString();
        if (!pattern.contains("*")) return full.equals(pattern);
        String regex = Pattern.quote(pattern).replace("*", "\\E.*\\Q");
        return full.matches(regex);
    }

    /** La regla que impide a este jugador fabricar este objeto, o null si lo puede fabricar. */
    @Nullable
    public static KitConfig.RecipeRule blocking(Player player, ItemStack result) {
        if (!KitConfig.settings().recetas_bloqueadas_activas || player.getAbilities().instabuild) return null;
        List<KitConfig.RecipeRule> rules = KitConfig.get().recetas_bloqueadas;
        if (rules == null) return null;
        for (KitConfig.RecipeRule rule : rules) {
            boolean applies = false;
            for (String pattern : rule.objetos) {
                if (matches(pattern, result)) {
                    applies = true;
                    break;
                }
            }
            if (applies && !knows(player, rule)) return rule;
        }
        return null;
    }

    public static boolean knows(Player player, KitConfig.RecipeRule rule) {
        boolean hasMagazine = rule.revista != null && !rule.revista.isBlank() && PlayerData.hasMagazine(player, rule.revista);
        boolean hasSkill = rule.habilidad != null && !rule.habilidad.isBlank()
                && SkillData.level(player, rule.habilidad) >= rule.nivel;
        boolean needsMagazine = rule.revista != null && !rule.revista.isBlank();
        boolean needsSkill = rule.habilidad != null && !rule.habilidad.isBlank();
        if (!needsMagazine && !needsSkill) return true;
        if (rule.necesita_ambos) return (!needsMagazine || hasMagazine) && (!needsSkill || hasSkill);
        return hasMagazine || hasSkill;
    }

    /** "la revista «Herrería básica» o Minería 3". */
    public static String requirementText(KitConfig.RecipeRule rule) {
        List<String> parts = new ArrayList<>();
        if (rule.revista != null && !rule.revista.isBlank()) {
            Magazines.Magazine m = Magazines.get(rule.revista);
            parts.add("la revista «" + (m != null ? m.name() : rule.revista) + "»");
        }
        if (rule.habilidad != null && !rule.habilidad.isBlank()) {
            Skills.Skill s = Skills.get(rule.habilidad);
            parts.add((s != null ? s.name() : rule.habilidad) + " " + rule.nivel);
        }
        return String.join(rule.necesita_ambos ? " y " : " o ", parts);
    }

    /** Reglas que desbloquea una revista (para su descripción). */
    public static List<KitConfig.RecipeRule> rulesFor(String magazineId) {
        List<KitConfig.RecipeRule> out = new ArrayList<>();
        List<KitConfig.RecipeRule> rules = KitConfig.get().recetas_bloqueadas;
        if (rules == null) return out;
        for (KitConfig.RecipeRule r : rules) if (magazineId.equals(r.revista)) out.add(r);
        return out;
    }

    // ------------------------------------------------------------ bloqueo en la mesa

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        AbstractContainerMenu menu = player.containerMenu;
        if (menu instanceof net.minecraft.world.inventory.SmithingMenu sm) {
            herreria(player, sm);   // 5.19.1: mejora a netherita y demás
            return;
        }
        if (!(menu instanceof CraftingMenu) && !(menu instanceof InventoryMenu)) return;
        if (menu.slots.isEmpty()) return;
        Slot resultSlot = menu.getSlot(0);
        if (!(resultSlot.container instanceof ResultContainer result)) return;
        ItemStack stack = result.getItem(0);
        if (stack.isEmpty()) {
            // 5.10.1: el molino sigue girando la tanda anterior
            int faltan = MolerRecipe.faltan(menu, player);
            if (faltan == 0) menu.slotsChanged(menu.getSlot(1).container); // ya terminó: que vuelva a salir el polvo
            if (faltan > 0) {
                long now = player.level().getGameTime();
                Long last = LAST_HINT.get(player.getUUID());
                if (last == null || now - last >= 10) {
                    LAST_HINT.put(player.getUUID(), now);
                    Network.sendTo(player, new LockHintPacket("Molino", "faltan " + faltan + " s para la siguiente tanda.", "Moliendo… "));
                }
            }
            return;
        }

        // 5.8: abrir un frasco o lata no es fabricar (en cualquier lado, sin avisos)
        java.util.List<ItemStack> grid58 = new java.util.ArrayList<>();
        for (int i = 1; i <= (menu instanceof InventoryMenu ? 4 : 9) && i < menu.slots.size(); i++) grid58.add(menu.getSlot(i).getItem());
        if (!(stack.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem) && Enlatar.esAbrir(grid58)) return;
        if (Retales.esCortar(grid58)) return; // 5.13.0: cortar ropa
        String mochilaTipo = com.imcraft.profesiones.mochila.MochilaRecipe.tipo(grid58); // 5.13.1: parchar o llenar la mochila
        if (mochilaTipo != null && !mochilaTipo.equals("mejora")) return;

        com.imcraft.profesiones.data.Mesas.Mesa otraMesa = MesaReglas.noAqui(menu, stack);
        KitConfig.RecipeRule rule = otraMesa == null ? blocking(player, stack) : null;
        com.imcraft.profesiones.data.Padecimientos.Tipo impide = otraMesa == null && rule == null ? Riesgos.impide(player, stack) : null;
        String soldar = null;
        if (otraMesa == null && rule == null && impide == null && menu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm
                && mm.mesa.equals("soldadura")) {
            var be = com.imcraft.profesiones.block.mesa.MesaBlock.datos(player.level(), mm.pos);
            if (be != null) soldar = Soldar.problema(player, be, stack);
        }

        if (otraMesa == null && rule == null && impide == null && soldar == null && !player.getAbilities().instabuild
                && stack.getItem() instanceof com.imcraft.profesiones.mochila.MochilaItem mi) {
            // 5.13.1: algunas mochilas piden la máquina de coser (y algunas mejoras); el nivel va en requisitos_nivel (5.19.1)
            var mj = com.imcraft.profesiones.mochila.MochilaRecipe.mejoraACoser(grid58);
            if (mj != null ? mj.maquina() : mi.def.maquina()) {
                var be = menu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm2
                        ? com.imcraft.profesiones.block.mesa.MesaBlock.datos(player.level(), mm2.pos) : null;
                if (be == null || !be.tieneEspecial("nivel_alto")) soldar = "necesitas la máquina de coser puesta en la mesa de costura.";
            }
            if (soldar == null && mj != null) {
                // coser una mejora: el requisito es el de la mejora, no el de la mochila
                var reg = com.imcraft.profesiones.mochila.MochilaRegistro.MEJORAS.get(mj.clave());
                if (reg != null) soldar = Requisitos.falta(player, new ItemStack(reg.get()));
                if (soldar == null) soldar = "";   // ya revisado
            }
        }
        if (otraMesa == null && rule == null && impide == null && soldar == null)
            soldar = Requisitos.falta(player, stack);   // 5.19.1: tabla única requisitos_nivel
        if (otraMesa == null && rule == null && impide == null && soldar == null && EscribirRecipe.es(grid58))
            soldar = EscribirRecipe.falta(player, grid58);   // 5.19.3: escribir libritos y revistas
        if ("".equals(soldar)) soldar = null;
        if (otraMesa == null && rule == null && impide == null && soldar == null) {
            // No está bloqueada, pero si no sabes bien el tema, avisa (sin quitar el resultado)
            String aviso = Conocimiento.aviso(player, stack);
            // 5.8.1: sellar sin baño María se puede, pero avisa del riesgo
            String sinBano = stack.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem
                    ? Enlatar.sinBano(player, menu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm3 ? mm3.pos : player.blockPosition(), grid58) : null;
            if (sinBano != null) {
                long now = player.level().getGameTime();
                Long last = LAST_HINT.get(player.getUUID());
                if (last == null || now - last >= 10) {
                    LAST_HINT.put(player.getUUID(), now);
                    Network.sendTo(player, new LockHintPacket(stack.getHoverName().getString(), sinBano, "Ojo: "));
                }
                return;
            }
            if (aviso != null) {
                long now = player.level().getGameTime();
                Long last = LAST_HINT.get(player.getUUID());
                if (last == null || now - last >= 10) {
                    LAST_HINT.put(player.getUUID(), now);
                    Network.sendTo(player, new LockHintPacket(stack.getHoverName().getString(), aviso, "Sin saber bien: "));
                }
            }
            return;
        }
        String nombre = otraMesa != null || soldar != null ? stack.getHoverName().getString()
                : rule != null ? rule.nombre : Riesgos.regla(stack).nombre;
        result.setItem(0, ItemStack.EMPTY);
        menu.broadcastChanges();

        // El aviso se dibuja dentro de la ventana de la mesa (ver ClientEvents); se repite cada medio segundo.
        long now = player.level().getGameTime();
        Long last = LAST_HINT.get(player.getUUID());
        if (last == null || now - last >= 10) {
            LAST_HINT.put(player.getUUID(), now);
            if (soldar != null) {
                Network.sendTo(player, new LockHintPacket(stack.getHoverName().getString(), soldar,
                        Requisitos.imposible(stack) ? "No se fabrica: "
                                : Requisitos.regla(stack) != null || EscribirRecipe.es(grid58) || stack.getItem() instanceof com.imcraft.profesiones.mochila.MochilaItem
                                ? "Todavía no: " : "No puedes soldar: "));
            } else Network.sendTo(player, otraMesa != null
                    ? new LockHintPacket(nombre, "Se hace en: " + otraMesa.nombre() + ".", "Aquí no se hace: ")
                    : rule != null
                    ? new LockHintPacket(nombre, requirementText(rule))
                    : new LockHintPacket(nombre, impide.nombre() + " (severo): " + impide.severo(), "Ya no puedes fabricar: "));
        }
    }

    /** 5.19.1: la mesa de herrería vanilla también revisa requisitos_nivel (netherita). */
    private static void herreria(ServerPlayer player, net.minecraft.world.inventory.SmithingMenu sm) {
        Slot res = sm.getSlot(sm.getResultSlot());
        ItemStack stack = res.getItem();
        if (stack.isEmpty()) return;
        String falta = Requisitos.falta(player, stack);
        if (falta == null) return;
        res.container.setItem(res.getContainerSlot(), ItemStack.EMPTY);
        sm.broadcastChanges();
        long now = player.level().getGameTime();
        Long last = LAST_HINT.get(player.getUUID());
        if (last == null || now - last >= 10) {
            LAST_HINT.put(player.getUUID(), now);
            Network.sendTo(player, new LockHintPacket(stack.getHoverName().getString(), falta,
                    Requisitos.imposible(stack) ? "No se fabrica: " : "Todavía no: "));
        }
    }

    public static void forget(Player p) {
        LAST_HINT.remove(p.getUUID());
    }

    private RecipeLock() {}
}
