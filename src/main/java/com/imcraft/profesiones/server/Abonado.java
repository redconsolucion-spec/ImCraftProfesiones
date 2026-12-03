package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 5.10: tierra abonada con composta (por dimensión, SavedData {@code imcraftprof_abonado}): posición de la tierra → hasta cuándo
 * y con qué calidad. Los cultivos encima tienen una probabilidad extra de crecer en cada tick al azar.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Abonado extends SavedData {

    private static final long DIA = 24000;
    /** pos → {hasta, calidad}. */
    private final Map<Long, long[]> tierras = new HashMap<>();

    public static Abonado de(ServerLevel lvl) {
        return lvl.getDataStorage().computeIfAbsent(Abonado::cargar, Abonado::new, "imcraftprof_abonado");
    }

    private static Abonado cargar(CompoundTag t) {
        Abonado a = new Abonado();
        ListTag l = t.getList("t", 10);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag x = l.getCompound(i);
            a.tierras.put(x.getLong("p"), new long[]{x.getLong("h"), x.getInt("c")});
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (var e : tierras.entrySet()) {
            CompoundTag x = new CompoundTag();
            x.putLong("p", e.getKey());
            x.putLong("h", e.getValue()[0]);
            x.putInt("c", (int) e.getValue()[1]);
            l.add(x);
        }
        t.put("t", l);
        return t;
    }

    private static <T> T de(List<T> l, int i, T def) {
        return l == null || l.isEmpty() ? def : l.get(Math.max(0, Math.min(l.size() - 1, i)));
    }

    /** Abona la tierra (se queda con lo mejor: más días o mejor calidad). Devuelve los días. */
    public static int abonar(ServerLevel lvl, BlockPos tierra, int calidad) {
        Abonado a = de(lvl);
        long ahora = lvl.getGameTime();
        int dias = de(KitConfig.settings().composta_dias_tierra, calidad, 4);
        long[] v = a.tierras.get(tierra.asLong());
        long hasta = ahora + dias * DIA;
        if (v == null || v[0] < ahora) a.tierras.put(tierra.asLong(), new long[]{hasta, calidad});
        else a.tierras.put(tierra.asLong(), new long[]{Math.max(v[0], hasta), Math.max(v[1], calidad)});
        a.limpiar(ahora);
        a.setDirty();
        return dias;
    }

    private void limpiar(long ahora) {
        if (tierras.size() < 256) return;
        for (Iterator<long[]> it = tierras.values().iterator(); it.hasNext(); ) if (it.next()[0] < ahora) it.remove();
    }

    @SubscribeEvent
    public static void onCrecer(BlockEvent.CropGrowEvent.Pre e) {
        if (!(e.getLevel() instanceof ServerLevel lvl) || e.getResult() != Event.Result.DEFAULT) return;
        Abonado a = de(lvl);
        if (a.tierras.isEmpty()) return;
        long[] v = a.tierras.get(e.getPos().below().asLong());
        if (v == null) return;
        if (v[0] < lvl.getGameTime()) {
            a.tierras.remove(e.getPos().below().asLong());
            a.setDirty();
            return;
        }
        double extra = de(KitConfig.settings().composta_crecer_extra, (int) v[1], 0.04);
        if (lvl.random.nextDouble() < extra) e.setResult(Event.Result.ALLOW);
    }
}
