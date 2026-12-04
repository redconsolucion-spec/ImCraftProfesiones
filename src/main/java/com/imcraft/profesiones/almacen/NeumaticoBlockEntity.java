package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.RedElectrica;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * 5.16.0: presión del compresor o del fuelle. Cada segundo la red pierde un poco de aire por cada tubo; el compresor
 * encendido arranca bajo {@code compresor_arranque} % y para lleno (gasta {@code compresor_us} solo mientras corre, hace
 * ruido); el fuelle sube la presión mientras alguien pedalea (cansa) y la pierde rápido al dejarlo. Con
 * {@code compresor_presion_min} % o más empuja el aire por la red.
 */
public class NeumaticoBlockEntity extends BlockEntity {

    private double presion;
    private boolean encendido = true, motor, sinLuz;
    @Nullable private UUID dueno, pedalero;
    private long pedalHasta, pedalPersonaHasta;
    private int tubos, fugas, cuenta;

    public NeumaticoBlockEntity(BlockPos pos, BlockState st) {
        super(AlmacenRegistro.NEUMATICO_BE.get(), pos, st);
    }

    public NeumaticoTipo tipo() {
        return getBlockState().getBlock() instanceof NeumaticoBlock b ? b.tipo : NeumaticoTipo.COMPRESOR;
    }

    private static KitConfig.Ajustes a() {
        return KitConfig.settings();
    }

    @Nullable
    public UUID dueno() {
        return dueno;
    }

    public void dueno(UUID u) {
        dueno = u;
        setChanged();
    }

    public boolean encendido() {
        return encendido;
    }

    public void encendido(boolean e) {
        encendido = e;
        if (!e) motor = false;
        setChanged();
    }

    public double presion() {
        return presion;
    }

    /** ¿Tiene presión para mover cosas por la red? */
    public boolean empuja() {
        return presion >= a().compresor_presion_min;
    }

    public static void tick(Level l, BlockPos pos, BlockState st, NeumaticoBlockEntity be) {
        if (!(l instanceof ServerLevel sl) || (l.getGameTime() + pos.asLong()) % 20 != 0) return;
        be.segundo(sl, st);
    }

    private void segundo(ServerLevel l, BlockState st) {
        KitConfig.Ajustes a = a();
        if (cuenta-- <= 0) {   // tamaño de la red cada 5 s
            RedTubos.Red r = RedTubos.de(l, worldPosition);
            tubos = r.tubos;
            fugas = r.fugas;
            cuenta = 4;
        }
        double antes = presion;
        boolean trabaja;
        double fuga = a.compresor_fuga_base + tubos * a.compresor_fuga_tubo + fugas * a.tubo_fuga_presion;   // 5.16.3: fugas
        if (tipo() == NeumaticoTipo.COMPRESOR) {
            if (!encendido) motor = false;
            else if (presion < a.compresor_arranque) motor = true;
            else if (presion >= 100) motor = false;
            sinLuz = false;
            if (motor) {
                if (RedElectrica.consumir(l, worldPosition, a.compresor_us, 40, st.getBlock(), false, "Compresor de aire")) {
                    presion += a.compresor_llenado;
                    if (l.getGameTime() % 40 == 0) com.imcraft.profesiones.mochila.MochilaEventos.ruido(l, worldPosition, a.compresor_ruido);
                    l.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.35F, 0.45F + l.random.nextFloat() * 0.05F);
                } else sinLuz = true;
            } else RedElectrica.quitar(l, worldPosition);
            presion -= fuga;
            trabaja = motor && !sinLuz;
            if (antes < 100 && presion >= 100) {   // la válvula de alivio suelta el sobrante
                l.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 1.6F);
                l.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 4, 0.1, 0.05, 0.1, 0.01);
            }
        } else {
            trabaja = pedaleando(l);
            if (trabaja) presion += a.fuelle_llenado;
            presion -= fuga + (trabaja ? 0 : a.fuelle_perdida);
        }
        presion = Math.max(0, Math.min(100, presion));
        if (st.getValue(NeumaticoBlock.LIT) != trabaja) l.setBlock(worldPosition, st.setValue(NeumaticoBlock.LIT, trabaja), 3);
        if (Math.abs(antes - presion) > 1e-6 || trabaja) setChanged();
        if ((antes >= a.compresor_presion_min) != (presion >= a.compresor_presion_min)) RedTubos.cambio();
    }

    // ------------------------------------------------------------------ fuelle

    private boolean pedaleando(ServerLevel l) {
        long ahora = l.getGameTime();
        if (pedalero == null || ahora >= pedalPersonaHasta) return false;
        ServerPlayer pl = l.getServer().getPlayerList().getPlayer(pedalero);
        if (pl == null || pl.level() != l || pl.distanceToSqr(worldPosition.getCenter()) > 9) {
            pedalero = null;
            pedalPersonaHasta = 0;
            return false;
        }
        pl.causeFoodExhaustion(0.5F);
        SkillData.addXp(pl, "atletismo", 0.4);
        l.playSound(null, worldPosition, SoundEvents.HORSE_BREATHE, SoundSource.BLOCKS, 0.5F, 0.6F + l.random.nextFloat() * 0.1F);
        return true;
    }

    public String pedalear(ServerPlayer pl) {
        if (pl.getFoodData().getFoodLevel() <= 6) return "Estás muy cansado para pedalear: come algo.";
        long ahora = pl.serverLevel().getGameTime();
        pedalero = pl.getUUID();
        pedalHasta = pedalPersonaHasta = ahora + 20L * a().fuelle_segundos;
        return "Pedaleando el fuelle (" + a().fuelle_segundos + " s): no te alejes. Presión " + Math.round(presion) + " %.";
    }

    public String estadoTexto() {
        KitConfig.Ajustes ad = a();
        if (tipo() == NeumaticoTipo.FUELLE)
            return String.format(Locale.ROOT, "Fuelle de pedal: presión %.0f %% · %s · llega a %d tubos", presion,
                    pedalero != null && pedalHasta > (level != null ? level.getGameTime() : 0) ? "pedaleando" : "quieto", ad.fuelle_alcance);
        String m = !encendido ? "apagado" : sinLuz ? "¡sin luz!" : motor ? "motor en marcha" : "descansando";
        return String.format(Locale.ROOT, "Compresor de aire: %s · presión %.0f %% (%s) · llega a %d tubos", m, presion,
                empuja() ? "empuja" : "no alcanza", ad.compresor_alcance);
    }

    // ------------------------------------------------------------------ guardar

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("presion", presion);
        t.putBoolean("encendido", encendido);
        t.putBoolean("motor", motor);
        if (dueno != null) t.putUUID("dueno", dueno);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        presion = t.getDouble("presion");
        encendido = !t.contains("encendido") || t.getBoolean("encendido");
        motor = t.getBoolean("motor");
        dueno = t.hasUUID("dueno") ? t.getUUID("dueno") : null;
    }
}
