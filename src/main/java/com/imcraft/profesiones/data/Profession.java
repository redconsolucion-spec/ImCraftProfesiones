package com.imcraft.profesiones.data;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** Una profesión al estilo Project Zomboid. */
public final class Profession extends Modifiable<Profession> {

    public final String id;
    public final String name;
    /** Puntos que da (+) o cuesta (-) la profesión. */
    public final int points;
    public final String desc;
    public final List<String> freeTraits = new ArrayList<>();
    private Supplier<List<ItemStack>> kit = List::of;
    private String kitText = "";

    public Profession(String id, String name, int points, String desc) {
        this.id = id;
        this.name = name;
        this.points = points;
        this.desc = desc;
    }

    public Profession free(String... traitIds) {
        freeTraits.addAll(Arrays.asList(traitIds));
        return this;
    }

    public Profession kit(String text, Supplier<List<ItemStack>> items) {
        this.kitText = text;
        this.kit = items;
        return this;
    }

    public List<ItemStack> createKit() {
        return kit.get();
    }

    public String kitText() {
        return kitText;
    }
}
