package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Fragua;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pieza vaciada en la fragua (hoja, cabeza de hacha, placa...). Sale al rojo vivo: se templa metiéndola en agua
 * (clic derecho al agua o a un caldero con agua). Si se enfría sola queda frágil. Luego se ensambla en el yunque.
 * NBT: metal, calidad (0-4), caliente (tick hasta el que todavía se puede templar, 30 s), enfria (tick hasta el que sigue
 * al rojo y quema, 3 min), templada, fragil. Agachado + clic derecho arriba de un bloque la deja puesta (PiezaPuesta).
 */
public class PiezaItem extends Item {

    public final String forma;
    public static final String TAG = "imcraft_pieza";

    public PiezaItem(String forma, Properties props) {
        super(props.stacksTo(com.imcraft.profesiones.data.Fragua.HERRAMIENTA.containsKey(forma) ? 1 : 16));
        this.forma = forma;
    }

    public static CompoundTag datos(ItemStack st) {
        return st.getOrCreateTagElement(TAG);
    }

    public static String metal(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.contains("metal") ? t.getString("metal") : "hierro";
    }

    public static int calidad(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.contains("calidad") ? t.getInt("calidad") : 2;
    }

    /** Lo que tarda en dejar de estar al rojo (3 min); templarse solo se puede en los primeros 30 s (Forja.CALIENTE). */
    public static final long ENFRIA = 3600;

    /** Sigue al rojo vivo (quema y se ve roja), aunque ya no se pueda templar. */
    public static boolean alRojo(ItemStack st, Level level) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.getLong("enfria") > level.getGameTime();
    }

    /**
     * Color de la pieza: al rojo va de rojo anaranjado brillante a rojo oscuro; al final se funde con su color frío.
     * Frío: templada o normal = color del metal; frágil (se enfrió sin templar) = el color del metal casi negro.
     */
    public static int color(ItemStack st, long ahora) {
        Fragua.Metal m = Fragua.METALES.get(metal(st));
        int base = m == null ? 0xD8D8D8 : m.color();
        CompoundTag t = st.getTagElement(TAG);
        if (t == null) return base;
        int frio = t.getBoolean("fragil") ? mezcla(0x161616, base, 0.22F) : base;
        long resta = t.getLong("enfria") - ahora;
        if (resta <= 0) return frio;
        float f = Math.min(1F, resta / (float) ENFRIA);            // 1 recién vaciada, 0 fría
        int rojo = mezcla(0x5A1208, 0xFF7A26, f * f);               // rojo oscuro -> rojo anaranjado brillante
        return f > 0.2F ? rojo : mezcla(frio, rojo, f / 0.2F);      // el último 20 % se apaga hacia el color frío
    }

    /** a*(1-k) + b*k por canal. */
    private static int mezcla(int a, int b, float k) {
        int r = Math.round(((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = Math.round(((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = Math.round((a & 255) * (1 - k) + (b & 255) * k);
        return (r << 16) | (g << 8) | bl;
    }

    /** Pasados los 30 s sin templar: queda frágil (aunque siga al rojo). Devuelve true si cambió. */
    public static boolean revisarTemple(ItemStack st, long ahora) {
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || t.getLong("caliente") == 0 || t.getLong("caliente") > ahora) return false;
        t.putLong("caliente", 0);
        if (!t.getBoolean("templada")) t.putBoolean("fragil", true);
        return true;
    }

    public static boolean caliente(ItemStack st, Level level) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.getLong("caliente") > level.getGameTime();
    }

    public static ItemStack crear(PiezaItem item, String metal, int calidad, long calienteHasta) {
        return crear(item, metal, calidad, calienteHasta, 1);
    }

    public static ItemStack crear(PiezaItem item, String metal, int calidad, long calienteHasta, int cantidad) {
        ItemStack st = new ItemStack(item, cantidad);
        CompoundTag t = datos(st);
        t.putString("metal", metal);
        t.putInt("calidad", calidad);
        t.putLong("caliente", calienteHasta);
        if (calienteHasta > 0) t.putLong("enfria", calienteHasta - com.imcraft.profesiones.server.Forja.CALIENTE + ENFRIA);
        return st;
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof ServerPlayer p)) return;
        CompoundTag t = st.getTagElement(TAG);
        if (t == null) return;
        long now = level.getGameTime();
        // Al rojo, en la mano sin guantes de cuero quema
        if (selected && alRojo(st, level) && now % 40 == 0 && !com.imcraft.profesiones.server.Riesgos.trae(p, List.of("imcraftprof:guantes_cuero"))) {
            p.hurt(p.damageSources().hotFloor(), 1.0F);
            p.displayClientMessage(Component.literal("¡Quema! Agárrala con guantes de cuero.").withStyle(ChatFormatting.RED), true);
        }
        if (revisarTemple(st, now) && t.getBoolean("fragil"))
            p.displayClientMessage(Component.literal("Ya no se templó a tiempo: la pieza quedó frágil.").withStyle(ChatFormatting.GOLD), true);
    }

    private static boolean templar(ItemStack st, Level level, Player p, BlockPos pos) {
        if (!caliente(st, level)) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal(alRojo(st, level) ? "Ya pasó el momento: se templa en los primeros 30 s."
                    : "Ya está fría; se templa recién vaciada.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!level.isClientSide) {
            CompoundTag t = datos(st);
            t.putBoolean("templada", true);
            t.putLong("caliente", 0);
            t.putLong("enfria", 0);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
            p.displayClientMessage(Component.literal("¡Templada! Ahora ensámblala en el yunque.").withStyle(ChatFormatting.GREEN), true);
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockState st = ctx.getLevel().getBlockState(ctx.getClickedPos());
        // Agachado sobre la cara de arriba: dejar la pieza puesta
        if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown() && ctx.getClickedFace() == net.minecraft.core.Direction.UP
                && !(st.getBlock() instanceof LayeredCauldronBlock)) {
            return com.imcraft.profesiones.block.PiezaPuestaBlock.poner(ctx);
        }
        if (ctx.getPlayer() != null && st.getBlock() instanceof LayeredCauldronBlock && st.hasProperty(LayeredCauldronBlock.LEVEL)
                && st.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) {
            if (templar(ctx.getItemInHand(), ctx.getLevel(), ctx.getPlayer(), ctx.getClickedPos())) {
                if (!ctx.getLevel().isClientSide) LayeredCauldronBlock.lowerFillLevel(st, ctx.getLevel(), ctx.getClickedPos());
                return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, p, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return templar(st, level, p, hit.getBlockPos()) ? InteractionResultHolder.sidedSuccess(st, level.isClientSide)
                    : InteractionResultHolder.fail(st);
        }
        return InteractionResultHolder.pass(st);
    }

    @Override
    public Component getName(ItemStack st) {
        Fragua.Metal m = Fragua.METALES.get(metal(st));
        String n = Fragua.NOMBRE_FORMA.getOrDefault(forma, forma);
        return Component.literal(Character.toUpperCase(n.charAt(0)) + n.substring(1) + " de " + (m != null ? m.nombre().toLowerCase() : "metal"));
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int c = calidad(st);
        tooltip.add(Component.literal("Calidad: " + Fragua.CALIDAD[Math.max(0, Math.min(4, c))])
                .withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[Math.max(0, Math.min(4, c))])));
        CompoundTag t = st.getTagElement(TAG);
        if (level != null && caliente(st, level)) tooltip.add(Component.literal("¡Al rojo vivo! Témplala en agua ya").withStyle(ChatFormatting.RED));
        else if (level != null && alRojo(st, level)) tooltip.add(Component.literal("Al rojo: quema (ya no se puede templar)").withStyle(ChatFormatting.RED));
        else if (t != null && t.getBoolean("templada")) tooltip.add(Component.literal("Templada").withStyle(ChatFormatting.AQUA));
        else if (t != null && t.getBoolean("fragil")) tooltip.add(Component.literal("Frágil: se enfrió sin templar").withStyle(ChatFormatting.GOLD));
        String uso = switch (forma) {
            case "placa" -> "Yunque: armaduras, cubeta, caldero, puerta, trampilla, tolva, yunque, linterna";
            case "varilla" -> "Yunque: 6 = 16 barrotes; 6 + palo = 16 rieles. Para refuerzos de autos";
            case "tubo", "pua" -> "Para refuerzos de autos y el chasis";
            default -> "Ensámblala en el yunque con 1 o 2 palos (y cuero, hilo o trapo para amarrar)";
        };
        tooltip.add(Component.literal(uso).withStyle(ChatFormatting.DARK_GRAY));
    }
}
