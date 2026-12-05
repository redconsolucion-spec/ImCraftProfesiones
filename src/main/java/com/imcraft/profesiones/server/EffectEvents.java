package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Stats;
import com.imcraft.profesiones.data.Stats.Flag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Todos los efectos de profesiones y rasgos que no son atributos. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class EffectEvents {

    /** Último nivel de agotamiento visto, para escalar el hambre. */
    private static final Map<UUID, Float> LAST_EXHAUSTION = new ConcurrentHashMap<>();

    public static void forget(Player p) {
        LAST_EXHAUSTION.remove(p.getUUID());
    }

    // ------------------------------------------------------------ cada tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
        Stats s = PlayerData.stats(player);
        if (s == Stats.EMPTY) return;

        handleHunger(player, s);

        if (s.has(Flag.FREEZE_IMMUNE) && player.getTicksFrozen() > 0) {
            player.setTicksFrozen(0);
        }

        if (player.tickCount % 20 != 0) return;

        if (s.has(Flag.NIGHT_VISION)
                && player.level().getMaxLocalRawBrightness(player.blockPosition()) < 7) {
            quietEffect(player, MobEffects.NIGHT_VISION, 300, 0);
        }
        if (s.has(Flag.ADRENALINE) && player.getHealth() < player.getMaxHealth() * 0.3F) {
            quietEffect(player, MobEffects.MOVEMENT_SPEED, 40, 1);
        }
        if (s.has(Flag.WEAK_STOMACH) && player.hasEffect(MobEffects.HUNGER)
                && !player.hasEffect(MobEffects.CONFUSION)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
        }
    }

    private static void quietEffect(ServerPlayer p, MobEffect effect, int duration, int amplifier) {
        p.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, false));
    }

    /** Escala el agotamiento (lo que vacía la barra de hambre) según los rasgos. */
    private static void handleHunger(ServerPlayer player, Stats s) {
        FoodData food = player.getFoodData();
        if (s.has(Flag.ASTHMA) && player.isSprinting()) {
            food.addExhaustion(0.03F);
        }
        float current = food.getExhaustionLevel();
        Float last = LAST_EXHAUSTION.get(player.getUUID());
        double hambre = s.hunger - Rareza.cansancio(player); // 5.2: armaduras con «menos cansancio»
        if (last != null && hambre != 0) {
            float delta = current - last;
            if (delta < 0) {
                // El agotamiento llegó a 4 y se convirtió en hambre: se reinicia restando 4.
                delta = current + 4.0F - last;
            }
            if (delta > 0 && delta < 4.0F) {
                float extra = (float) (delta * hambre);
                if (current + extra < 0) extra = -current;
                food.addExhaustion(extra);
                current = food.getExhaustionLevel();
            }
        }
        LAST_EXHAUSTION.put(player.getUUID(), current);
    }

    // ------------------------------------------------------------ daño

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource source = event.getSource();
        float amount = event.getAmount();

        // Jugador que recibe daño
        if (victim instanceof ServerPlayer player) {
            Stats s = PlayerData.stats(player);
            if (s.has(Flag.LIGHTNING_IMMUNE) && source.is(DamageTypes.LIGHTNING_BOLT)) {
                event.setCanceled(true);
                return;
            }
            if (s.has(Flag.FREEZE_IMMUNE) && source.is(DamageTypeTags.IS_FREEZING)) {
                event.setCanceled(true);
                return;
            }
            amount *= Stats.mulProteccion(s.damageTaken);
            if (source.is(DamageTypeTags.IS_FIRE)) amount *= Stats.mulProteccion(s.fireDamage);
            if (source.is(DamageTypeTags.IS_EXPLOSION)) amount *= Stats.mulProteccion(s.explosionDamage);
            if (s.has(Flag.COWARD) && source.getEntity() instanceof Enemy) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            }
        }

        // Jugador que hace daño
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer player && attacker != victim) {
            Stats s = PlayerData.stats(player);
            Entity direct = source.getDirectEntity();
            if (direct instanceof Projectile) {
                amount *= Stats.mul(s.projectileDamage);
            }
            if (!(victim instanceof Player)) {
                amount *= Stats.mul(s.damageVsMobs);
            }
        }

        event.setAmount(Math.max(0F, amount));
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Stats s = PlayerData.stats(player);
            event.setDamageMultiplier(event.getDamageMultiplier() * Stats.mulProteccion(s.fallDamage));
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Stats s = PlayerData.stats(player);
            event.setAmount(event.getAmount() * Stats.mul(s.healing));
        }
    }

    // ------------------------------------------------------------ efectos de poción

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Stats s = PlayerData.stats(player);
        MobEffect effect = event.getEffectInstance().getEffect();
        if (s.has(Flag.IRON_GUT) && effect == MobEffects.HUNGER) {
            event.setResult(Event.Result.DENY);
        }
        if (s.has(Flag.BRAVE) && (effect == MobEffects.BLINDNESS || effect == MobEffects.DARKNESS)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && PlayerData.stats(player).has(Flag.INSOMNIA)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 1200, 0));
        }
    }

    // ------------------------------------------------------------ experiencia y comida

    @SubscribeEvent
    public static void onXp(PlayerXpEvent.XpChange event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getAmount() <= 0) return;
        // 5.19.3: los rasgos (Aprendiz rápido/lento) solo cambian la XP de habilidades, no la vanilla
        double mul = com.imcraft.profesiones.config.KitConfig.settings().multiplicador_experiencia_minecraft;
        if (mul == 1.0) return;
        double value = event.getAmount() * mul;
        int whole = (int) Math.floor(value);
        if (player.getRandom().nextDouble() < value - whole) whole++;
        event.setAmount(whole);
    }

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack item = event.getItem();
        if (!item.isEdible()) return;
        int extra = PlayerData.stats(player).extraFood;
        if (extra > 0) {
            player.getFoodData().eat(extra, 0.3F);
        }
    }

    // ------------------------------------------------------------ minar, cultivar, pescar

    /** Se ejecuta en cliente y servidor: ambos usan las mismas estadísticas. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        Stats s = PlayerData.stats(player);
        if (s == Stats.EMPTY) return;
        BlockState state = event.getState();
        ItemStack tool = player.getMainHandItem();
        double bonus = s.mining;
        if (tool.getItem() instanceof PickaxeItem && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) bonus += s.pickSpeed;
        if (tool.getItem() instanceof AxeItem && state.is(BlockTags.MINEABLE_WITH_AXE)) bonus += s.axeSpeed;
        if (bonus != 0) {
            event.setNewSpeed(event.getNewSpeed() * Stats.mul(bonus));
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        Stats s = PlayerData.stats(player);
        if (s.cropChance <= 0) return;
        BlockState state = event.getState();
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
                && player.getRandom().nextDouble() < s.cropChance) {
            Block.dropResources(state, level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Stats s = PlayerData.stats(player);
        if (s.fishChance <= 0) return;
        for (ItemStack stack : event.getDrops()) {
            if (player.getRandom().nextDouble() < s.fishChance) {
                ItemHandlerHelper.giveItemToPlayer(player, stack.copy());
            }
        }
    }

    // ------------------------------------------------------------ sigilo

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Stats s = PlayerData.stats(player);
            if (s.visibility != 0) {
                event.modifyVisibility(Math.max(0.1, 1.0 + s.visibility));
            }
        }
    }

    private EffectEvents() {}
}
