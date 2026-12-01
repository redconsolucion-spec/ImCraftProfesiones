package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Severo = ya no puedes: bloques y objetos de cualquier mod que dejas de poder usar ("bloqueos_severo"). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class BloqueoSevero {

    private static final Map<UUID, Long> AVISO = new ConcurrentHashMap<>();

    private static boolean coincide(String pattern, String id) {
        if (pattern == null || pattern.isBlank()) return false;
        if (!pattern.contains("*")) return id.equals(pattern);
        return id.matches(Pattern.quote(pattern).replace("*", "\\E.*\\Q"));
    }

    private static boolean bloqueCoincide(String pattern, BlockState st) {
        if (pattern.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(pattern.substring(1));
            return tag != null && st.is(TagKey.create(Registries.BLOCK, tag));
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        return id != null && coincide(pattern, id.toString());
    }

    private static List<KitConfig.BloqueoSevero> reglas() {
        List<KitConfig.BloqueoSevero> l = KitConfig.get().bloqueos_severo;
        return l != null ? l : List.of();
    }

    /** El padecimiento severo que te impide usar este bloque, o null. */
    @Nullable
    public static Padecimientos.Tipo bloque(Player p, BlockState st) {
        if (!Riesgos.activos() || p.getAbilities().instabuild) return null;
        for (KitConfig.BloqueoSevero r : reglas()) {
            if (r.bloques == null || SaludEvents.etapa(p, r.tipo) < Padecimientos.SEVERO) continue;
            for (String pat : r.bloques) if (bloqueCoincide(pat, st)) return Padecimientos.get(r.tipo);
        }
        return null;
    }

    /** El padecimiento severo que te impide usar este objeto, o null. */
    @Nullable
    public static Padecimientos.Tipo objeto(Player p, ItemStack stack) {
        if (stack.isEmpty() || !Riesgos.activos() || p.getAbilities().instabuild) return null;
        for (KitConfig.BloqueoSevero r : reglas()) {
            if (r.objetos == null || SaludEvents.etapa(p, r.tipo) < Padecimientos.SEVERO) continue;
            for (String pat : r.objetos) if (RecipeLock.matches(pat, stack)) return Padecimientos.get(r.tipo);
        }
        return null;
    }

    private static void avisar(Player p, @Nullable Padecimientos.Tipo t) {
        if (t == null || p.level().isClientSide) return;
        long now = p.level().getGameTime();
        Long last = AVISO.get(p.getUUID());
        if (last != null && now - last < 20 && last <= now) return;
        AVISO.put(p.getUUID(), now);
        p.displayClientMessage(Component.literal(t.nombre() + " (severo): ya no puedes usar esto.").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlock(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        Padecimientos.Tipo t = objeto(p, e.getItemStack());
        if (t != null) {
            e.setUseItem(Event.Result.DENY);
            avisar(p, t);
        }
        Padecimientos.Tipo b = bloque(p, e.getLevel().getBlockState(e.getPos()));
        if (b != null) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            avisar(p, b);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onItem(PlayerInteractEvent.RightClickItem e) {
        Padecimientos.Tipo t = objeto(e.getEntity(), e.getItemStack());
        if (t != null) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            avisar(e.getEntity(), t);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntity(PlayerInteractEvent.EntityInteract e) {
        Padecimientos.Tipo t = objeto(e.getEntity(), e.getItemStack());
        if (t != null) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            avisar(e.getEntity(), t);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntitySpecific(PlayerInteractEvent.EntityInteractSpecific e) {
        Padecimientos.Tipo t = objeto(e.getEntity(), e.getItemStack());
        if (t != null) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            avisar(e.getEntity(), t);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Padecimientos.Tipo t = objeto(p, e.getItem());
        if (t != null) {
            e.setCanceled(true);
            avisar(p, t);
        }
    }

    public static void forget(UUID id) {
        AVISO.remove(id);
    }

    private BloqueoSevero() {}
}
