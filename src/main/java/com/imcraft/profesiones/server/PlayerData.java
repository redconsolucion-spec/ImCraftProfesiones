package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Profession;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.data.Rules;
import com.imcraft.profesiones.data.Stats;
import com.imcraft.profesiones.data.Trait;
import com.imcraft.profesiones.data.Traits;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.OpenScreenPacket;
import com.imcraft.profesiones.network.SyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Guarda la elección del jugador en su NBT y aplica los atributos. */
public final class PlayerData {

    public static final String KEY = ImcraftProfesiones.MODID;

    private static final UUID DAMAGE_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e01");
    private static final UUID SPEED_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e02");
    private static final UUID HEALTH_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e03");
    private static final UUID ATTACK_SPEED_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e04");
    private static final UUID LUCK_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e05");
    private static final UUID KNOCKBACK_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e06");

    private static final Map<UUID, Stats> CACHE = new ConcurrentHashMap<>();

    // ------------------------------------------------------------ lectura / escritura

    private static CompoundTag tag(Player p) {
        return p.getPersistentData().getCompound(KEY);
    }

    public static boolean hasChosen(Player p) {
        return tag(p).getBoolean("chosen");
    }

    public static String profession(Player p) {
        return tag(p).getString("profession");
    }

    public static List<String> traits(Player p) {
        List<String> out = new ArrayList<>();
        ListTag list = tag(p).getList("traits", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    public static List<String> books(Player p) {
        if (p.level().isClientSide) return ClientCache.books;
        List<String> out = new ArrayList<>();
        ListTag list = tag(p).getList("books", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    public static boolean hasBook(Player p, String bookId) {
        return books(p).contains(bookId);
    }

    /** Devuelve null si el jugador puede leer el libro, o el motivo si no. */
    public static String bookProblem(Player p, Book book) {
        if (hasBook(p, book.id)) return "Ya leíste " + book.displayName() + ".";
        String prev = book.previousId();
        if (prev != null && !hasBook(p, prev)) {
            return "Primero tienes que leer " + book.skill.name() + " Vol. " + Books.roman(book.volume - 1) + ".";
        }
        return null;
    }

    /** Llamado al terminar de leer un libro. */
    public static void readBook(ServerPlayer p, Book book) {
        String problem = bookProblem(p, book);
        if (problem != null) {
            p.displayClientMessage(Component.literal(problem).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        CompoundTag t = tag(p);
        ListTag list = t.getList("books", Tag.TAG_STRING);
        list.add(StringTag.valueOf(book.id));
        t.put("books", list);
        p.getPersistentData().put(KEY, t);
        CACHE.remove(p.getUUID());
        applyAttributes(p);
        sync(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        p.sendSystemMessage(Component.literal("Aprendiste ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(book.displayName()).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(": " + book.skill.bonusText()).withStyle(ChatFormatting.GREEN)));
    }

    private static void write(Player p, boolean chosen, String profession, List<String> traits) {
        // Se conserva lo demás (por ejemplo, los libros leídos).
        CompoundTag t = tag(p);
        t.putBoolean("chosen", chosen);
        t.putString("profession", profession);
        ListTag list = new ListTag();
        for (String id : traits) list.add(StringTag.valueOf(id));
        t.put("traits", list);
        p.getPersistentData().put(KEY, t);
        CACHE.remove(p.getUUID());
    }

    /** Copia los datos al nuevo jugador tras morir o volver del End. */
    public static void copy(Player from, Player to) {
        CompoundTag t = from.getPersistentData().getCompound(KEY);
        to.getPersistentData().put(KEY, t.copy());
        CACHE.remove(to.getUUID());
    }

    public static void forget(Player p) {
        CACHE.remove(p.getUUID());
    }

    /** Estadísticas del jugador. En el cliente usa la copia sincronizada. */
    public static Stats stats(Player p) {
        if (p.level().isClientSide) {
            return ClientCache.stats;
        }
        return CACHE.computeIfAbsent(p.getUUID(), id -> hasChosen(p)
                ? Stats.of(profession(p), traits(p), books(p))
                : Stats.of("", List.of(), books(p)));
    }

    // ------------------------------------------------------------ acciones

    public static void sync(ServerPlayer p) {
        Network.sendTo(p, new SyncPacket(hasChosen(p), profession(p), traits(p), books(p)));
    }

    public static void openScreen(ServerPlayer p) {
        Network.sendTo(p, new OpenScreenPacket());
    }

    /** Llamado cuando el jugador confirma en la pantalla. */
    public static void choose(ServerPlayer p, String professionId, List<String> traitIds) {
        if (hasChosen(p)) return;
        String error = Rules.validate(professionId, traitIds);
        if (error != null) {
            p.sendSystemMessage(Component.literal("[Profesiones] " + error).withStyle(ChatFormatting.RED));
            openScreen(p);
            return;
        }
        write(p, true, professionId, traitIds);
        applyAttributes(p);
        p.setHealth(p.getMaxHealth());
        sync(p);

        Profession prof = Professions.get(professionId);
        for (ItemStack stack : prof.createKit()) {
            ItemHandlerHelper.giveItemToPlayer(p, stack);
        }
        p.sendSystemMessage(Component.literal("Ahora eres ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(prof.name).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(". Buena suerte... la vas a necesitar.").withStyle(ChatFormatting.GRAY)));
    }

    /** Borra la elección y vuelve a abrir la pantalla. */
    public static void reset(ServerPlayer p) {
        write(p, false, "", List.of());
        applyAttributes(p);
        sync(p);
        openScreen(p);
    }

    public static void applyAttributes(ServerPlayer p) {
        Stats s = stats(p);
        set(p, Attributes.ATTACK_DAMAGE, DAMAGE_ID, s.attackDamage, AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, Attributes.MOVEMENT_SPEED, SPEED_ID, s.moveSpeed, AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, Attributes.MAX_HEALTH, HEALTH_ID, s.maxHealth, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, s.attackSpeed, AttributeModifier.Operation.MULTIPLY_BASE);
        set(p, Attributes.LUCK, LUCK_ID, s.luck, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_ID, s.knockback, AttributeModifier.Operation.ADDITION);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
    }

    private static void set(Player p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0) {
            inst.addPermanentModifier(new AttributeModifier(id, "imcraftprof", amount, op));
        }
    }

    /** Texto para /profesion. */
    public static Component describe(Player p) {
        if (!hasChosen(p)) {
            return Component.literal("Todavía no has elegido profesión. Usa /profesion elegir").withStyle(ChatFormatting.YELLOW);
        }
        Profession prof = Professions.get(profession(p));
        var msg = Component.literal("Profesión: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(prof != null ? prof.name : profession(p)).withStyle(ChatFormatting.GOLD));
        List<String> all = new ArrayList<>();
        if (prof != null) all.addAll(prof.freeTraits);
        all.addAll(traits(p));
        if (!all.isEmpty()) {
            msg.append(Component.literal("\nRasgos: ").withStyle(ChatFormatting.GRAY));
            boolean first = true;
            for (String id : all) {
                Trait t = Traits.get(id);
                if (t == null) continue;
                if (!first) msg.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                msg.append(Component.literal(t.name).withStyle(t.isPositive() ? ChatFormatting.AQUA : ChatFormatting.RED));
                first = false;
            }
        }
        String read = Books.summary(books(p));
        if (!read.isEmpty()) {
            msg.append(Component.literal("\nLibros: ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(read).withStyle(ChatFormatting.YELLOW));
        }
        return msg;
    }

    private PlayerData() {}
}
