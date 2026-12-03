package com.imcraft.profesiones.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Armas nuevas (4.24, entrega 5): garrote, lanza, machete, cuchillo y mazo. Son espadas por dentro (SwordItem), así que
 * la rareza, la maestría, la Leyenda, el alma y los temperamentos las tratan como armas. Los componentes van en el NBT
 * "imcraft_comp" igual que las herramientas.
 * - Machete: corta hojas, enredaderas y plantas rápido; barre como la espada.
 * - Cuchillo: rápido y de poco daño; destaza (más carne y cuero) y talla como el hacha.
 * - Mazo: lento y pesado; rompe escudos y empuja.
 * - Lanza: +0.5 bloques de alcance.
 * - Garrote: de un mango largo; con clavos o púas pega más y se gasta más rápido.
 */
public class ArmaItem extends SwordItem {

    /** Tipos y metales. */
    public static final List<String> TIPOS_METAL = List.of("machete", "cuchillo", "mazo", "lanza");
    public static final List<String> METALES = List.of("hierro", "acero", "oro", "netherita");

    /** Daño (se suma al del material) y velocidad (se suma a 4) por tipo. */
    private record Stats(int dano, float vel) {}

    private static final Map<String, Stats> STATS = Map.of(
            "cuchillo", new Stats(1, -1.4F),
            "machete", new Stats(2, -2.0F),
            "mazo", new Stats(7, -3.3F),
            "lanza", new Stats(3, -2.6F),
            "garrote", new Stats(4, -3.0F));

    private static final UUID ALCANCE = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e51");

    public final String tipo;
    public final String mat;
    private Multimap<Attribute, AttributeModifier> conAlcance;

    public ArmaItem(String tipo, String mat, Properties props) {
        super(tier(tipo, mat), STATS.get(tipo).dano(), STATS.get(tipo).vel(), mat.equals("netherita") ? props.fireResistant() : props);
        this.tipo = tipo;
        this.mat = mat;
    }

    /** Armas de asta: llevan mango largo (o 3 palos). */
    public boolean asta() {
        return tipo.equals("mazo") || tipo.equals("lanza") || tipo.equals("garrote");
    }

    /** Cómo se llama la parte de metal o piedra en la descripción. */
    public String parte() {
        return switch (tipo) {
            case "mazo" -> "Cabeza";
            case "lanza" -> "Punta";
            default -> "Hoja";
        };
    }

    // ---------- materiales ----------

    private record Material(int nivel, int usos, float vel, float dano, int encanto, String reparar) implements Tier {
        @Override public int getUses() { return usos; }
        @Override public float getSpeed() { return vel; }
        @Override public float getAttackDamageBonus() { return dano; }
        @Override public int getLevel() { return nivel; }
        @Override public int getEnchantmentValue() { return encanto; }
        @Override public Ingredient getRepairIngredient() {
            Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(reparar));
            return it == null || it == Items.AIR ? Ingredient.EMPTY : Ingredient.of(it);
        }
    }

    /** Acero: entre hierro y diamante. Madera de asta y garrote: más aguante que la madera vanilla (es un palo grueso). */
    private static final Tier ACERO = new Material(2, 500, 6.5F, 2.5F, 12, "mcore:steel_ingot");
    private static final Tier ASTA = new Material(0, 120, 2F, 0F, 15, "minecraft:oak_planks");
    private static final Tier GARROTE = new Material(0, 180, 2F, 0F, 15, "minecraft:oak_planks");

    private static Tier tier(String tipo, String mat) {
        if (tipo.equals("garrote")) return GARROTE;
        return switch (mat) {
            case "madera" -> ASTA;
            case "pedernal" -> Tiers.STONE;
            case "acero" -> ACERO;
            case "oro" -> Tiers.GOLD;
            case "netherita" -> Tiers.NETHERITE;
            default -> Tiers.IRON;
        };
    }

    // ---------- comportamiento ----------

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (!tipo.equals("lanza") || slot != EquipmentSlot.MAINHAND) return base;
        if (conAlcance == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(base);
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ALCANCE, "Alcance de la lanza", 0.5, AttributeModifier.Operation.ADDITION));
            conAlcance = b.build();
        }
        return conAlcance;
    }

    /** Solo el machete barre como la espada. */
    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        if (action == ToolActions.SWORD_SWEEP) return tipo.equals("machete");
        return super.canPerformAction(stack, action);
    }

    /** El machete corta hojas, enredaderas y plantas rápido. */
    @Override
    public float getDestroySpeed(ItemStack st, BlockState state) {
        if (tipo.equals("machete")) {
            if (state.is(Blocks.COBWEB)) return 15F;
            if (state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(BlockTags.SWORD_EFFICIENT)
                    || state.is(Blocks.BAMBOO) || state.is(Blocks.SUGAR_CANE) || state.is(BlockTags.CAVE_VINES))
                return Math.max(4F, getTier().getSpeed());
        }
        return super.getDestroySpeed(st, state);
    }

    /** El mazo rompe escudos como el hacha. */
    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return tipo.equals("mazo");
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        String t = switch (tipo) {
            case "machete" -> "Corta hojas, enredaderas y plantas rápido.";
            case "cuchillo" -> "Destaza: más carne y cuero de los animales. Talla mangos como el hacha.";
            case "mazo" -> "Lento y pesado: rompe escudos y empuja.";
            case "lanza" -> "Alcance +0.5 bloques.";
            default -> "Con clavos o púas pega más, pero se gasta más rápido.";
        };
        tip.add(Component.literal(t).withStyle(ChatFormatting.DARK_GRAY));
    }
}
