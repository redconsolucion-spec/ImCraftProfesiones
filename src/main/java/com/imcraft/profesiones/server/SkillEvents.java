package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cómo se gana experiencia de habilidad y qué pasa si no tienes el nivel ("se puede pero mal").
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class SkillEvents {

    private static final Map<TagKey<Block>, Integer> ORE_TAGS = new LinkedHashMap<>();

    static {
        Skills.ORE_LEVELS.forEach((tag, lvl) ->
                ORE_TAGS.put(TagKey.create(Registries.BLOCK, new ResourceLocation(tag)), lvl));
    }

    private static boolean gates() {
        return KitConfig.settings().bloqueos_por_nivel;
    }

    /** Nivel de Minería que pide este bloque (0 si no es un mineral conocido). */
    public static int requiredMining(BlockState state) {
        int req = 0;
        for (var e : ORE_TAGS.entrySet()) {
            if (state.is(e.getKey())) req = Math.max(req, e.getValue());
        }
        return req;
    }

    private static boolean isOre(BlockState state) {
        for (var key : ORE_TAGS.keySet()) if (state.is(key)) return true;
        return false;
    }

    /** Nivel de Combate que pide un arma según su material (hierro 2, diamante 4, netherita 6). */
    public static int requiredCombat(ItemStack weapon) {
        if (!(weapon.getItem() instanceof TieredItem tiered)) return 0;
        int tier = tiered.getTier().getLevel();
        if (tier >= 4) return 6;
        if (tier == 3) return 4;
        if (tier == 2) return 2;
        return 0;
    }

    private static void hint(Player p, String text) {
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW), true);
    }

    // ------------------------------------------------------------ minar, talar, cosechar

    /** Picar minerales sin nivel es muy lento (cliente y servidor). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!gates()) return;
        int req = requiredMining(event.getState());
        if (req > 0 && SkillData.level(event.getEntity(), "mineria") < req) {
            event.setNewSpeed(event.getNewSpeed() * 0.15F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        ItemStack tool = player.getMainHandItem();

        // Minería
        if (isOre(state)) {
            int req = requiredMining(state);
            int lvl = SkillData.level(player, "mineria");
            if (gates() && lvl < req) {
                event.setCanceled(true);
                level.destroyBlock(event.getPos(), false, player);
                tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                hint(player, "Tu Minería (" + lvl + ") no alcanza (necesitas " + req + "): no sacaste nada");
                SkillData.addXp(player, "mineria", 1);
                return;
            }
            SkillData.addXp(player, "mineria", 5 + 3 * req);
        } else if (tool.getItem() instanceof PickaxeItem && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            SkillData.addXp(player, "mineria", 0.5);
        }

        // Tala
        if (state.is(BlockTags.LOGS)) {
            SkillData.addXp(player, "tala", tool.getItem() instanceof net.minecraft.world.item.AxeItem ? 2 : 1);
        }

        // Agricultura: con poco nivel a veces arruinas la cosecha
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            int lvl = SkillData.level(player, "agricultura");
            double ruin = Math.max(0, 0.35 - 0.1 * lvl);
            SkillData.addXp(player, "agricultura", 3);
            if (gates() && player.getRandom().nextDouble() < ruin) {
                event.setCanceled(true);
                level.destroyBlock(event.getPos(), false, player);
                hint(player, "Arruinaste la cosecha (Agricultura " + lvl + ")");
            }
        }
    }

    // ------------------------------------------------------------ pescar y cocinar

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int lvl = SkillData.level(player, "pesca");
        SkillData.addXp(player, "pesca", 8);
        if (gates() && player.getRandom().nextDouble() < Math.max(0, 0.3 - 0.1 * lvl)) {
            event.setCanceled(true);
            hint(player, "Se escapó (Pesca " + lvl + ")");
        }
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSmelting().isEdible()) {
            SkillData.addXp(player, "cocina", 2.0 * event.getSmelting().getCount());
        }
    }

    // ------------------------------------------------------------ pelear y disparar

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        if (event.getEntity() instanceof Player) return; // no se entrena peleando con jugadores
        Entity direct = source.getDirectEntity();
        float amount = event.getAmount();

        if (direct instanceof Projectile) {
            int lvl = SkillData.level(player, "punteria");
            if (gates()) amount *= Math.min(1.0F, 0.7F + 0.1F * lvl); // poca puntería = peores impactos
            SkillData.addXp(player, "punteria", Math.min(amount, 20) * 0.6);
        } else if (direct == player) {
            int lvl = SkillData.level(player, "combate");
            int req = requiredCombat(player.getMainHandItem());
            if (gates() && lvl < req) {
                amount *= 0.5F;
                if (player.getRandom().nextFloat() < 0.2F) {
                    hint(player, "No sabes usar bien esta arma (Combate " + lvl + ", necesitas " + req + ")");
                }
            }
            SkillData.addXp(player, "combate", Math.min(amount, 20) * 0.5);
        }
        event.setAmount(amount);
    }

    // ------------------------------------------------------------ curarse y correr

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getHealth() < player.getMaxHealth()) {
            SkillData.addXp(player, "primeros_auxilios", Math.min(event.getAmount(), 10) * 0.5);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.isSprinting() && player.onGround()) {
            SkillData.addXp(player, "atletismo", 0.05);
        }
        if (player.tickCount % 100 == 0) {
            SkillData.flush(player);
        }
    }

    private SkillEvents() {}
}
