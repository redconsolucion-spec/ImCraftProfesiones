package com.imcraft.profesiones.item;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Padecimientos;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.server.Leyenda;
import com.imcraft.profesiones.server.PlayerData;
import com.imcraft.profesiones.server.Salud;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Diario de supervivencia (como Skill Recovery Journal de PZ).
 * Clic derecho (3 s): anotar tu progreso. Shift + clic derecho (3 s): leerlo y recuperarlo tras morir.
 * Solo su dueño lo puede usar; el de una leyenda lo puede leer cualquiera (4.22.1: da título, no experiencia).
 */
public class JournalItem extends Item {

    public static final int USE_TICKS = 60;

    public JournalItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrCreateTagElement("imcraft_diario");
    }

    @Nullable
    private static String ownerProblem(ItemStack stack, Player player, boolean leer) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null || !d.hasUUID("Owner")) return null;
        if (d.getUUID("Owner").equals(player.getUUID())) return null;
        boolean leyenda = Leyenda.esDiarioDeLeyenda(d);
        if (leyenda && leer) return null;
        return "Este diario es de " + d.getString("OwnerName") + "." + (leyenda ? " (Shift + clic derecho para leerlo.)" : "");
    }

    private static boolean ajeno(ItemStack stack, Player player) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        return d != null && d.hasUUID("Owner") && !d.getUUID("Owner").equals(player.getUUID());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String problem = ownerProblem(stack, player, player.isShiftKeyDown());
        if (problem != null) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal(problem).withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal(ajeno(stack, player)
                            ? "Leyendo el diario de " + stack.getTagElement("imcraft_diario").getString("OwnerName") + "..."
                            : player.isShiftKeyDown() ? "Leyendo tu diario..." : "Escribiendo en tu diario...")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        level.playSound(player, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || ownerProblem(stack, player, player.isShiftKeyDown()) != null) {
            return stack;
        }
        if (player.isShiftKeyDown()) read(stack, player);
        else write(stack, player);
        return stack;
    }

    /** Porcentaje que se recupera de lo anotado ahora, según cómo estás. */
    private static double porcentajeAlEscribir(ServerPlayer player) {
        KitConfig.Ajustes set = KitConfig.settings();
        String peor = Salud.peorParaEscribir(player);
        if (peor == null) return clamp(set.diario_porcentaje);
        return clamp(Salud.severo(player, peor) ? set.diario_severo : set.diario_grave);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** Diarios de antes de la 4.1: todo lo anotado se recupera al porcentaje de sano. */
    private static CompoundTag recuperable(CompoundTag d) {
        if (!d.contains("Recup")) {
            CompoundTag skills = d.getCompound("Skills");
            CompoundTag rec = new CompoundTag();
            double pct = clamp(KitConfig.settings().diario_porcentaje);
            for (String k : skills.getAllKeys()) rec.putDouble(k, skills.getDouble(k) * pct);
            d.put("Recup", rec);
        }
        return d.getCompound("Recup");
    }

    /**
     * Anota lo nuevo. Lo que ganaste desde la última vez se guarda al porcentaje de cómo estás ahora (sano 75 %,
     * grave 40 %, severo 25 %); lo anotado antes no cambia, salvo que el padecimiento estropee hojas.
     */
    private static void write(ItemStack stack, ServerPlayer player) {
        CompoundTag d = data(stack);
        d.putUUID("Owner", player.getUUID());
        d.putString("OwnerName", player.getGameProfile().getName());
        CompoundTag skills = d.getCompound("Skills");
        CompoundTag rec = recuperable(d);
        double pct = porcentajeAlEscribir(player);
        int improved = 0;
        for (var e : SkillData.xpMap(player).entrySet()) {
            double old = skills.getDouble(e.getKey());
            if (e.getValue() > old) {
                rec.putDouble(e.getKey(), rec.getDouble(e.getKey()) + (e.getValue() - old) * pct);
                skills.putDouble(e.getKey(), e.getValue());
                improved++;
            }
        }
        d.put("Skills", skills);
        ListTag books = d.getList("Books", Tag.TAG_STRING);
        for (String b : PlayerData.books(player)) {
            if (!books.contains(StringTag.valueOf(b))) books.add(StringTag.valueOf(b));
        }
        d.put("Books", books);
        ListTag mags = d.getList("Revistas", Tag.TAG_STRING);
        for (String m : PlayerData.magazines(player)) {
            if (!mags.contains(StringTag.valueOf(m))) mags.add(StringTag.valueOf(m));
        }
        d.put("Revistas", mags);
        Leyenda.anotarEnDiario(player, d);

        // Escribir enfermo: las hojas quedan mal y algunos padecimientos estropean hojas viejas
        String peor = Salud.peorParaEscribir(player);
        if (peor != null && improved > 0) {
            Padecimientos.Tipo t = Padecimientos.get(peor);
            ListTag marcas = d.getList("Marcas", Tag.TAG_STRING);
            if (!marcas.contains(StringTag.valueOf(peor))) marcas.add(StringTag.valueOf(peor));
            d.put("Marcas", marcas);
            player.displayClientMessage(Component.literal("Escribes con " + t.nombre().toLowerCase() + ": " + t.diario()
                    + ". Solo se va a entender el " + Math.round(pct * 100) + " %.").withStyle(ChatFormatting.GOLD), true);
        } else {
            player.displayClientMessage(Component.literal(improved > 0
                    ? "Anotaste tu progreso en el diario."
                    : "Tu diario ya estaba al día.").withStyle(ChatFormatting.GREEN), true);
        }
        estropear(player, rec);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** Hojas viejas que se echan a perder: probabilidad (grave, severo) y cuánto se pierde de una habilidad. */
    private static void estropear(ServerPlayer player, CompoundTag rec) {
        estropear(player, rec, "manos", 0.15, 0.30, 0.10, "Te desesperas y arrancas una hoja buena.");
        estropear(player, rec, "dedos", 0.15, 0.30, 0.10, "Se te resbala la pluma y rompes una hoja.");
        estropear(player, rec, "ojos", 0.15, 0.30, 0.05, "Escribiste encima de lo anterior y lo tachaste.");
        estropear(player, rec, "pulmones", 0.10, 0.25, 0.05, "Te da tos y manchas de sangre hojas viejas.");
        estropear(player, rec, "intoxicacion", 0.10, 0.20, 0.10, "Te dan náuseas y vomitas sobre el diario.");
    }

    private static void estropear(ServerPlayer player, CompoundTag rec, String tipo, double probGrave, double probSevero,
                                  double perdida, String mensaje) {
        int e = Salud.etapa(player, tipo);
        if (e < Padecimientos.GRAVE) return;
        double prob = e >= Padecimientos.SEVERO ? probSevero : probGrave;
        if (player.getRandom().nextDouble() >= prob) return;
        java.util.List<String> con = new java.util.ArrayList<>();
        for (String k : rec.getAllKeys()) if (rec.getDouble(k) > 0) con.add(k);
        if (con.isEmpty()) return;
        String k = con.get(player.getRandom().nextInt(con.size()));
        rec.putDouble(k, rec.getDouble(k) * (1 - perdida));
        Skills.Skill s = Skills.get(k);
        player.sendSystemMessage(Component.literal(mensaje + " Perdiste parte de lo anotado de "
                + (s != null ? s.name() : k) + ".").withStyle(ChatFormatting.RED));
    }

    /** Recupera lo anotado, cada parte a su porcentaje. */
    private static void read(ItemStack stack, ServerPlayer player) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null) {
            player.displayClientMessage(Component.literal("El diario está en blanco. Escribe primero (clic derecho).")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (ajeno(stack, player)) {
            Leyenda.leerDiario(player, d); // diario de una leyenda: título, nada de experiencia
            return;
        }
        if (!PlayerData.hasChosen(player)) {
            player.displayClientMessage(Component.literal("Primero elige tu profesión.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Leyenda.leerDiario(player, d); // el descendiente de una leyenda muerta: «Sucesor»
        Map<String, Double> xp = new HashMap<>(SkillData.xpMap(player));
        CompoundTag rec = recuperable(d);
        int recovered = 0;
        for (String key : rec.getAllKeys()) {
            double target = rec.getDouble(key);
            if (target > xp.getOrDefault(key, 0.0)) {
                xp.put(key, target);
                recovered++;
            }
        }
        SkillData.setAll(player, xp);
        int books = PlayerData.learnBooks(player, d.getList("Books", Tag.TAG_STRING));
        ListTag mags = d.getList("Revistas", Tag.TAG_STRING);
        java.util.List<String> magIds = new java.util.ArrayList<>();
        for (int i = 0; i < mags.size(); i++) magIds.add(mags.getString(i));
        books += PlayerData.learnMagazines(player, magIds);
        PlayerData.applyAttributes(player);
        PlayerData.sync(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        String marcas = marcas(d);
        if (!marcas.isEmpty()) {
            player.sendSystemMessage(Component.literal("Muchas páginas tienen " + marcas + "; apenas entiendes una parte.")
                    .withStyle(ChatFormatting.GRAY));
        }
        player.displayClientMessage(Component.literal(recovered + books > 0
                ? "Recuperaste tu progreso: " + recovered + " habilidades y " + books + " libros/revistas."
                : "No hay nada nuevo que recuperar.").withStyle(ChatFormatting.GREEN), true);
    }

    /** "hojas manchadas de sangre y renglones chuecos". */
    private static String marcas(CompoundTag d) {
        ListTag l = d.getList("Marcas", Tag.TAG_STRING);
        java.util.List<String> textos = new java.util.ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            Padecimientos.Tipo t = Padecimientos.get(l.getString(i));
            if (t != null && !t.diario().isEmpty() && !textos.contains(t.diario())) textos.add(t.diario());
        }
        if (textos.isEmpty()) return "";
        if (textos.size() == 1) return textos.get(0);
        return String.join(", ", textos.subList(0, textos.size() - 1)) + " y " + textos.get(textos.size() - 1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null || !d.hasUUID("Owner")) {
            tooltip.add(Component.literal("En blanco").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            boolean leyenda = Leyenda.esDiarioDeLeyenda(d);
            tooltip.add(Component.literal((leyenda ? "Diario de la leyenda " : "Diario de ") + d.getString("OwnerName"))
                    .withStyle(ChatFormatting.GOLD));
            if (leyenda) {
                java.util.List<String> habs = new java.util.ArrayList<>();
                for (Tag x : d.getList("Leyenda", Tag.TAG_COMPOUND)) {
                    String h = ((CompoundTag) x).getString("habilidad");
                    if (Skills.get(h) != null && !habs.contains(h)) habs.add(h);
                }
                for (String h : habs) tooltip.add(Component.literal("  Leyenda " + Leyenda.de(h)).withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.literal("  Cualquiera lo puede leer").withStyle(ChatFormatting.DARK_GRAY));
            }
            CompoundTag skills = d.getCompound("Skills");
            for (var skill : Skills.SKILLS) {
                if (skills.contains(skill.id())) {
                    int lvl = Skills.level(skills.getDouble(skill.id()));
                    CompoundTag rec = d.getCompound("Recup");
                    int recLvl = d.contains("Recup") ? Skills.level(rec.getDouble(skill.id())) : -1;
                    if (lvl > 0) tooltip.add(Component.literal("  " + skill.name() + ": nivel " + lvl
                            + (recLvl >= 0 ? " (se entiende hasta el " + recLvl + ")" : "")).withStyle(ChatFormatting.GRAY));
                }
            }
            String m = marcas(d);
            if (!m.isEmpty()) tooltip.add(Component.literal("  Tiene " + m).withStyle(ChatFormatting.DARK_RED));
            tooltip.add(Component.literal("  Libros anotados: " + d.getList("Books", Tag.TAG_STRING).size()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("  Revistas anotadas: " + d.getList("Revistas", Tag.TAG_STRING).size()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Clic derecho: anotar tu progreso").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Shift + clic derecho: leerlo y recuperarlo").withStyle(ChatFormatting.DARK_GRAY));
    }
}
