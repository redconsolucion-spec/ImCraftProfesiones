package com.imcraft.profesiones.block.generador;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaData;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Conocimiento;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generador armado (5.15.2): piezas por casilla ({@link Casilla}) con su vida, depósito de combustible, temperatura,
 * disyuntor, horas de uso y transferencia automática. Entra a la red como un generador más (RedElectrica.deGeneradores):
 * da hasta {@link #potencia()} u/s y gasta combustible según lo que entrega.
 */
public class GeneradorBlockEntity extends BlockEntity implements com.imcraft.profesiones.block.energia.FuenteRed {

    public static final int TANQUE = 20000;   // mB (20 L); el tanque extra lo duplica

    public final int[] nivel = new int[Casilla.values().length];
    public final int[] vida = new int[Casilla.values().length];
    /** Motor de Vehicle Restored puesto (id del objeto, para devolverlo). */
    public String motorVR = "";
    public double combustible = 0;
    /** "", "gasolina" o "diesel". */
    public String tipoComb = "";
    /** 5.15.3a: mB de biodiésel dentro del diésel del tanque (ensucia más el filtro). */
    public double bio = 0;
    public boolean encendido, disyuntor, recalentado, auto;
    public double temp = 20;
    public long segundos = 0;
    /** Lo entregado y pedido en el segundo que corre (lo suma RedElectrica) y en el último. */
    private double entregado, pedido;
    public double dado, pedidoUltimo;
    private int sobrecarga;
    /** 5.15.3c: depósito grande conectado con manguera (necesita la toma), o null. */
    @Nullable
    public BlockPos deposito;
    /** Al romperlo en creativo no suelta el objeto. */
    public boolean sinSoltar;

    public GeneradorBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.GENERADOR_BE.get(), pos, st);
    }

    private static KitConfig.Ajustes a() {
        return KitConfig.settings();
    }

    // ------------------------------------------------------------------ lo que ve RedElectrica

    @Override
    public BlockPos posicion() {
        return worldPosition;
    }

    @Override
    public void pedir(double u) {
        pedido += u;
    }

    @Override
    public void entregar(double u) {
        entregado += u;
    }

    /** ¿Da corriente ahora? */
    @Override
    public boolean funcionando() {
        return encendido && !disyuntor && combustible > 0 && piezasOk();
    }

    public boolean piezasOk() {
        for (Casilla c : Casilla.values()) if (c.obligatoria && (nivel[c.ordinal()] == 0 || vida[c.ordinal()] <= 0)) return false;
        return true;
    }

    public int nivel(Casilla c) {
        return nivel[c.ordinal()];
    }

    /** u/s que puede dar (aunque esté apagado). */
    @Override
    public double potencia() {
        KitConfig.Ajustes a = a();
        int m = nivel(Casilla.MOTOR);
        if (m == 0) return 0;
        double p = m == 1 ? (motorVR.contains("large") ? a.generador_motor_grande : a.generador_motor_chico) : a.generador_motor_diesel;
        if (m >= 3) p *= 1 + a.generador_turbo;
        if (nivel(Casilla.ALTERNADOR) >= 2) p *= 1 + a.generador_devanado;
        if (vida[Casilla.MOTOR.ordinal()] < 25) p *= 0.7;
        if (vida[Casilla.ALTERNADOR.ordinal()] < 25) p *= 0.7;
        return p;
    }

    /** "gasolina" con el motor de VR, "diesel" con el diésel, "" sin motor. */
    public String combustibleMotor() {
        int m = nivel(Casilla.MOTOR);
        return m == 0 ? "" : m == 1 ? "gasolina" : "diesel";
    }

    public int capacidad() {
        return TANQUE * (nivel(Casilla.DEPOSITO) >= 1 ? 2 : 1);
    }

    // ------------------------------------------------------------------ cada segundo

    public static void tick(Level lvl, BlockPos pos, BlockState st, GeneradorBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl) || st.getValue(GeneradorBlock.COLA)) return;
        if ((sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        be.segundo(sl);
    }

    private void segundo(ServerLevel l) {
        KitConfig.Ajustes a = a();
        dado = entregado;
        pedidoUltimo = Math.max(pedido, entregado);
        entregado = pedido = 0;
        boolean cambio = false;
        if (encendido) {
            if (!piezasOk()) {
                apagar(l, "El generador se paró: le falta una pieza o hay una descompuesta.");
                return;
            }
            boolean diesel = "diesel".equals(tipoComb);
            double gasto = (diesel ? a.generador_diesel_mb : a.generador_gasolina_mb) * dado + (diesel ? 1.2 : 2.0);
            if (bio > 0 && combustible > 0) bio = Math.max(0, bio - gasto * bio / combustible);
            combustible -= gasto;
            if (combustible <= 0) {
                combustible = 0;
                apagar(l, "Se le acabó el combustible al generador.");
                return;
            }
            double pot = potencia();
            double carga = pot > 0 ? Math.min(1.2, dado / pot) : 0;
            boolean vent = nivel(Casilla.REFRIGERACION) >= 2 && vida[Casilla.REFRIGERACION.ordinal()] > 0;
            double meta = 70 + carga * (vent ? 25 : 45) + (carga > 0.85 && !vent ? 12 : 0)
                    + (vida[Casilla.REFRIGERACION.ordinal()] < 25 ? 15 : 0);
            temp += (meta - temp) * 0.05;
            if (temp > 110) {
                recalentado = true;
                apagar(l, "¡El generador se sobrecalentó y se apagó! Deja que se enfríe (menos de 60 °C).");
                return;
            }
            if (!disyuntor && pedidoUltimo > pot * 1.05 + 0.05) {
                if (++sobrecarga >= 5) {
                    disyuntor = true;
                    cambio = true;
                    l.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1F, 0.6F);
                    avisar(l, String.format(Locale.ROOT, "Saltó el disyuntor del generador: le piden %.0f u/s y da %.0f. Restablécelo.", pedidoUltimo, pot),
                            ChatFormatting.GOLD);
                }
            } else sobrecarga = 0;
            desgaste(l, carga);
            segundos++;
            efectos(l);
        } else {
            temp += (20 - temp) * 0.03;
            if (recalentado && temp < 60) recalentado = false;
        }
        if (l.getGameTime() % 100 < 20) {
            transferencia(l);
            if (deposito != null) desdeDeposito(l);
        }
        setChanged();
        if (cambio) sync();
    }

    /** Cada pieza se gasta con el uso (lluvia sin carcasa ×2; motor sin filtro ×2; radiador caliente ×3). */
    private void desgaste(ServerLevel l, double carga) {
        boolean lluvia = nivel(Casilla.CARCASA) == 0 && l.isRainingAt(worldPosition.above());
        for (Casilla c : Casilla.values()) {
            int i = c.ordinal();
            if (nivel[i] == 0 || vida[i] <= 0) continue;
            int n = switch (c) {
                case MOTOR -> nivel(Casilla.FILTRO) == 0 ? 30 : nivel(Casilla.FILTRO) >= 2 ? 100 : 60;
                case ALTERNADOR -> 150;
                case REFRIGERACION -> temp > 95 ? 40 : 120;
                case CENTRALITA -> 300;
                case FILTRO -> bio > combustible / 2 ? 60 : 90;   // 5.15.3a: el biodiésel ensucia más
                case ESCAPE -> 200;
                case CARCASA -> 600;
                default -> 0;
            };
            if (n <= 0) continue;
            if (carga > 0.9) n = n * 2 / 3;
            if (lluvia) n /= 2;
            if (l.random.nextInt(Math.max(1, n)) == 0) {
                vida[i]--;
                if (vida[i] <= 0) avisar(l, "Se descompuso: " + c.nombre.toLowerCase() + " del generador.", ChatFormatting.RED);
            }
        }
    }

    /** Ruido (atrae monstruos), humo y sonido del motor. */
    private void efectos(ServerLevel l) {
        int esc = nivel(Casilla.ESCAPE);
        double r = esc == 0 ? a().generador_ruido : esc == 1 ? a().generador_ruido * 0.7 : a().generador_ruido * 0.45;
        if (nivel(Casilla.CARCASA) >= 1) r *= 0.6;
        if (segundos % 2 == 0) com.imcraft.profesiones.mochila.MochilaEventos.ruido(l, worldPosition, r);
        Vec3 h = local(19.1, esc == 0 ? 16.3 : 15.6, 10.1);
        if (esc >= 1) h = local(esc == 1 ? 24.0 : 26.0, 15.5, 10.0);
        l.sendParticles(dado > 0.1 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, h.x, h.y, h.z, 2, 0.03, 0.05, 0.03, 0.01);
        float vol = (float) Math.min(1.2, r / 32.0);
        l.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, vol * 0.5F, "diesel".equals(tipoComb) ? 0.45F : 0.6F);
    }

    /** 5.15.3c: con la manguera, se llena del depósito grande cuando su tanque baja de la mitad. */
    private void desdeDeposito(ServerLevel l) {
        if (nivel(Casilla.DEPOSITO) < 2) {
            deposito = null;
            sync();
            avisar(l, "Sin la toma, la manguera del generador quedó suelta.", ChatFormatting.GOLD);
            return;
        }
        if (!l.isLoaded(deposito)) return;
        var d = com.imcraft.profesiones.block.aceite.DepositoBlock.maestro(l, deposito);
        if (d == null) {
            deposito = null;
            sync();
            return;
        }
        if (combustible >= capacidad() / 2.0 || d.litros < 0.1) return;
        String motor = combustibleMotor();
        if (motor.isEmpty() || !motor.equals(d.tipo)) return;
        double[] q = d.sacar(Math.min((capacidad() - combustible) / 1000.0, 50));
        if (q[0] <= 0) return;
        combustible += q[0] * 1000;
        bio += q[1] * 1000;
        tipoComb = motor;
        setChanged();
    }

    /** Con transferencia automática: prende si las baterías cercanas bajan del 20 % y apaga cuando se llenan. */
    private void transferencia(ServerLevel l) {
        if (nivel(Casilla.CENTRALITA) < 2 || vida[Casilla.CENTRALITA.ordinal()] <= 0) return;
        double carga = 0, cap = 0;
        for (BlockPos q : EnergiaData.get(l).cerca(worldPosition, EnergiaBlockEntity.RADIO)) {
            if (!l.isLoaded(q) || !(l.getBlockEntity(q) instanceof EnergiaBlockEntity b) || b.tipo() != EnergiaTipo.BANCO_BATERIAS) continue;
            carga += b.total();
            cap += b.capacidad();
        }
        if (cap <= 0) return;
        double f = carga / cap;
        if (!encendido && f < 0.2) {
            String r = arrancar(l, null);
            if (r == null) {
                auto = true;
                avisar(l, "Transferencia automática: las baterías bajaron del 20 %, arrancó el generador.", ChatFormatting.AQUA);
            }
        } else if (encendido && auto && f >= 0.98) {
            apagar(l, "Transferencia automática: las baterías se llenaron, se apagó el generador.");
        }
    }

    // ------------------------------------------------------------------ arrancar / apagar

    /** Arranca (p = null: automático, solo con arranque eléctrico). Devuelve null si arrancó o el motivo. */
    @Nullable
    public String arrancar(ServerLevel l, @Nullable ServerPlayer p) {
        if (encendido) return "Ya está encendido.";
        List<String> faltan = new ArrayList<>();
        for (Casilla c : Casilla.values())
            if (c.obligatoria && nivel(c) == 0) faltan.add(c.nombre.toLowerCase());
            else if (c.obligatoria && vida[c.ordinal()] <= 0) faltan.add(c.nombre.toLowerCase() + " (descompuesto)");
        if (!faltan.isEmpty()) return "Le falta: " + String.join(", ", faltan) + ".";
        if (combustible <= 0) return "No tiene combustible.";
        if (!tipoComb.equals(combustibleMotor())) return "El tanque tiene " + nombreComb(tipoComb) + " y el motor es de " + nombreComb(combustibleMotor()) + ".";
        if (recalentado) return String.format(Locale.ROOT, "Sigue muy caliente (%.0f °C): espera a que baje de 60 °C.", temp);
        boolean electrico = nivel(Casilla.ARRANQUE) >= 1 && vida[Casilla.ARRANQUE.ordinal()] > 0;
        if (electrico) {
            vida[Casilla.ARRANQUE.ordinal()] = Math.max(0, vida[Casilla.ARRANQUE.ordinal()] - (l.random.nextInt(3) == 0 ? 1 : 0));
            l.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.7F, 0.5F);
        } else {
            if (p == null) return "Sin arranque eléctrico no arranca solo.";
            p.causeFoodExhaustion(1.5F);
            l.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1F, 0.7F);
            double falla = Math.max(0.1, 0.4 - SkillData.level(p, "mecanica") * 0.05) + (temp < 10 ? 0.15 : 0);
            if (l.random.nextDouble() < falla) return "Jalaste la cuerda y no arrancó. Inténtalo otra vez.";
        }
        encendido = true;
        auto = false;
        sobrecarga = 0;
        l.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 0.5F);
        sync();
        return null;
    }

    public void apagar(ServerLevel l, @Nullable String porque) {
        if (!encendido) return;
        encendido = false;
        auto = false;
        l.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
        if (porque != null) avisar(l, porque, ChatFormatting.GOLD);
        sync();
    }

    public void restablecer() {
        disyuntor = false;
        sobrecarga = 0;
        sync();
    }

    // ------------------------------------------------------------------ piezas

    /** ¿Es un motor de combustión de Vehicle Restored? */
    public static boolean motorVR(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        return rl != null && rl.getNamespace().equals("vehicle_restored") && rl.getPath().endsWith("_engine") && !rl.getPath().contains("electric");
    }

    /** Casilla y nivel nuevo que tomaría esta pieza, o null. */
    @Nullable
    public int[] destino(ItemStack st) {
        if (st.isEmpty()) return null;
        if (motorVR(st)) return nivel(Casilla.MOTOR) == 0 ? new int[]{Casilla.MOTOR.ordinal(), 1} : null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null || !rl.getNamespace().equals("imcraftprof")) return null;
        String id = rl.getPath();
        for (Casilla c : Casilla.values())
            for (int i = 0; i < c.piezas.length; i++) {
                if (!c.piezas[i].equals(id)) continue;
                int n = nivel(c);
                if (c == Casilla.MOTOR && i == 1) return n <= 1 ? new int[]{c.ordinal(), 2} : null;   // el diésel reemplaza al de VR
                return n == i ? new int[]{c.ordinal(), i + 1} : null;
            }
        return null;
    }

    /** Pone la pieza de la mano (intento del tema de la casilla). Devuelve el mensaje. */
    public String poner(ServerPlayer p, ItemStack mano) {
        if (encendido) return "Apágalo antes de meterle mano.";
        int[] d = destino(mano);
        if (d == null) return "Esa pieza no va ahí (o le falta la anterior).";
        Casilla c = Casilla.values()[d[0]];
        if (c == Casilla.MOTOR && combustible > 0) {
            String nuevo = d[1] == 1 ? "gasolina" : "diesel";
            if (!nuevo.equals(tipoComb)) return "El tanque tiene " + nombreComb(tipoComb) + ": vacíalo antes de cambiar a un motor de " + nombreComb(nuevo) + ".";
        }
        if (Conocimiento.intento(p, c.tema, -1)) {
            p.hurt(p.serverLevel().damageSources().generic(), 2F);
            return "No te quedó bien (" + c.nombre.toLowerCase() + ") y te lastimaste. Inténtalo otra vez.";
        }
        ServerLevel l = p.serverLevel();
        int i = c.ordinal();
        ItemStack puesta = mano.copyWithCount(1);
        if (!p.getAbilities().instabuild) mano.shrink(1);
        if (c == Casilla.MOTOR && d[1] == 2 && nivel[i] == 1) dar(p, sacarPieza(c));   // devuelve el motor de VR
        if (c == Casilla.MOTOR && d[1] == 1) motorVR = String.valueOf(ForgeRegistries.ITEMS.getKey(puesta.getItem()));
        if (d[1] == 1 || (c == Casilla.MOTOR && d[1] == 2)) vida[i] = vidaDe(puesta);
        nivel[i] = d[1];
        l.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1F, 0.9F);
        SkillData.addXp(p, c.tema.equals("electronica") ? "electronica" : "mecanica", 4);
        sync();
        return "Pusiste: " + puesta.getHoverName().getString() + " (" + c.nombre.toLowerCase() + ").";
    }

    /** Quita lo último de la casilla y devuelve el objeto (la pieza principal lleva su vida). */
    public ItemStack sacarPieza(Casilla c) {
        int i = c.ordinal(), n = nivel[i];
        if (n == 0) return ItemStack.EMPTY;
        String id = c == Casilla.MOTOR && n == 1 ? motorVR : "imcraftprof:" + c.piezas[n - 1];
        var it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        ItemStack st = it == null ? ItemStack.EMPTY : new ItemStack(it);
        boolean principal = n == 1 || (c == Casilla.MOTOR && n == 2);
        if (principal && !st.isEmpty() && vida[i] < 100) st.getOrCreateTag().putInt("imcraft_vida", Math.max(0, vida[i]));
        nivel[i] = c == Casilla.MOTOR && n == 2 ? 0 : n - 1;
        if (c == Casilla.MOTOR && n == 1) motorVR = "";
        if (nivel[i] == 0) vida[i] = 0;
        return st;
    }

    /** Shift + llave: quita la última pieza o mejora (de la última casilla con algo). */
    public String quitarUltima(ServerPlayer p) {
        if (encendido) return "Apágalo antes de meterle mano.";
        Casilla[] cs = Casilla.values();
        for (int k = cs.length - 1; k >= 0; k--) {
            if (nivel(cs[k]) == 0) continue;
            ItemStack st = sacarPieza(cs[k]);
            dar(p, st);
            p.serverLevel().playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.1F);
            sync();
            return "Quitaste: " + st.getHoverName().getString() + ".";
        }
        return "No tiene piezas que quitar.";
    }

    public static int vidaDe(ItemStack st) {
        return st.hasTag() && st.getTag().contains("imcraft_vida") ? st.getTag().getInt("imcraft_vida") : 100;
    }

    /** Refacciones (mecánico) o alambre de cobre (eléctrico): +25 % a la pieza más gastada de su tipo. */
    public String reparar(ServerPlayer p, ItemStack mano, boolean electrico) {
        return reparar(p, mano, electrico, null);
    }

    /** {@code solo}: repara esa casilla (desde la ventana); null = la más gastada. */
    public String reparar(ServerPlayer p, ItemStack mano, boolean electrico, @Nullable Casilla solo) {
        if (solo != null && (nivel(solo) == 0 || solo == Casilla.DEPOSITO)) return solo.nombre + ": no hay nada que reparar.";
        if (solo != null && solo.tema.equals("electronica") != electrico)
            return solo.nombre + " se repara con " + (electrico ? "refacciones" : "alambre de cobre") + ".";
        Casilla peor = null;
        for (Casilla c : Casilla.values()) {
            if (solo != null && c != solo) continue;
            if (nivel(c) == 0 || c == Casilla.DEPOSITO || c.tema.equals("electronica") != electrico) continue;
            if (vida[c.ordinal()] >= 100) continue;
            if (peor == null || vida[c.ordinal()] < vida[peor.ordinal()]) peor = c;
        }
        if (peor == null) return electrico ? "La parte eléctrica está bien." : "La parte mecánica está bien.";
        if (encendido) return "Apágalo antes de repararlo.";
        if (!p.getAbilities().instabuild) mano.shrink(1);
        if (Conocimiento.intento(p, electrico ? "electronica" : "mecanica", -1)) return "La reparación no quedó: se echó a perder la pieza de repuesto.";
        int i = peor.ordinal();
        vida[i] = Math.min(100, vida[i] + 25);
        p.serverLevel().playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
        sync();
        return "Reparaste " + peor.nombre.toLowerCase() + ": " + vida[i] + " %.";
    }

    // ------------------------------------------------------------------ combustible

    public static String nombreComb(String t) {
        return t.equals("diesel") ? "diésel" : t.equals("gasolina") ? "gasolina" : "nada";
    }

    /** Nombre de lo que tiene el tanque (diésel, biodiésel o mezcla). */
    public String nombreTanque() {
        if (!"diesel".equals(tipoComb) || bio < 1) return nombreComb(tipoComb.isEmpty() ? combustibleMotor() : tipoComb);
        return bio > combustible * 0.95 ? "biodiésel" : "diésel con biodiésel";
    }

    /** Mete combustible; devuelve lo que entró (mB) o -1 si no es compatible (con el motivo en {@code err[0]}). */
    public int meter(String tipo, int mb, String[] err) {
        String motor = combustibleMotor();
        if (!motor.isEmpty() && !motor.equals(tipo)) {
            err[0] = "Este motor es de " + nombreComb(motor) + ", no de " + nombreComb(tipo) + ".";
            return -1;
        }
        if (combustible > 1 && !tipoComb.isEmpty() && !tipoComb.equals(tipo)) {
            err[0] = "El tanque tiene " + nombreComb(tipoComb) + ": no lo mezcles.";
            return -1;
        }
        int q = (int) Math.max(0, Math.min(mb, capacidad() - combustible));
        if (q <= 0) {
            err[0] = "El tanque está lleno.";
            return -1;
        }
        combustible += q;
        tipoComb = tipo;
        setChanged();
        return q;
    }

    public int sacar(int mb) {
        int q = (int) Math.min(mb, Math.floor(combustible));
        combustible -= q;
        if (bio > 0) bio = Math.max(0, bio - q * (combustible + q > 0 ? bio / (combustible + q) : 1));
        if (combustible < 1) {
            combustible = 0;
            tipoComb = "";
            bio = 0;
        }
        setChanged();
        return q;
    }

    // ------------------------------------------------------------------ texto

    public List<String> estado() {
        List<String> out = new ArrayList<>();
        out.add(String.format(Locale.ROOT, "Generador armado: %s%s. Da %.1f de %.0f u/s (piden %.1f).",
                encendido ? "ENCENDIDO" : "apagado", disyuntor ? ", DISYUNTOR SALTADO" : "", dado, potencia(), pedidoUltimo));
        out.add(String.format(Locale.ROOT, "Combustible: %.1f / %d L de %s. Temperatura: %.0f °C. Uso: %d h %02d min.",
                combustible / 1000, capacidad() / 1000, nombreTanque(), temp,
                segundos / 3600, (segundos / 60) % 60));
        StringBuilder s = new StringBuilder();
        for (Casilla c : Casilla.values()) {
            int n = nivel(c);
            if (c == Casilla.DEPOSITO && n == 0) continue;
            s.append(s.length() > 0 ? " · " : "").append(c.nombre).append(": ");
            if (n == 0) s.append(c.obligatoria ? "FALTA" : "—");
            else {
                s.append(c == Casilla.MOTOR ? (n == 1 ? "de auto" : n == 2 ? "diésel" : "diésel con turbo") : "nivel " + n + "/" + c.maximo());
                if (c != Casilla.DEPOSITO) s.append(" (").append(vida[c.ordinal()]).append(" %)");
            }
        }
        out.add(s.toString());
        return out;
    }

    private void avisar(ServerLevel l, String msg, ChatFormatting f) {
        for (ServerPlayer pl : l.players())
            if (pl.distanceToSqr(worldPosition.getCenter()) < 400) pl.displayClientMessage(Component.literal(msg).withStyle(f), true);
    }

    static void dar(ServerPlayer p, ItemStack st) {
        if (st.isEmpty()) return;
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    /** De px del modelo (frente al sur, 2 bloques hacia x+) a coordenadas del mundo. */
    public Vec3 local(double x, double y, double z) {
        Direction f = getBlockState().getValue(GeneradorBlock.FACING);
        Direction lado = f.getCounterClockWise();
        double dx = (x - 8) / 16.0, dz = (z - 8) / 16.0;
        return new Vec3(worldPosition.getX() + 0.5 + lado.getStepX() * dx + f.getStepX() * dz, worldPosition.getY() + y / 16.0,
                worldPosition.getZ() + 0.5 + lado.getStepZ() * dx + f.getStepZ() * dz);
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // ------------------------------------------------------------------ guardar

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putIntArray("nivel", nivel);
        t.putIntArray("vida", vida);
        t.putString("motorVR", motorVR);
        t.putDouble("comb", combustible);
        t.putString("tipo", tipoComb);
        t.putDouble("bio", bio);
        t.putBoolean("on", encendido);
        t.putBoolean("disy", disyuntor);
        t.putBoolean("recal", recalentado);
        t.putBoolean("auto", auto);
        t.putDouble("temp", temp);
        t.putLong("seg", segundos);
        if (deposito != null) t.putLong("dep", deposito.asLong());
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        int[] n = t.getIntArray("nivel"), v = t.getIntArray("vida");
        for (int i = 0; i < nivel.length; i++) {
            nivel[i] = i < n.length ? n[i] : 0;
            vida[i] = i < v.length ? v[i] : 0;
        }
        motorVR = t.getString("motorVR");
        combustible = t.getDouble("comb");
        tipoComb = t.getString("tipo");
        bio = t.getDouble("bio");
        encendido = t.getBoolean("on");
        disyuntor = t.getBoolean("disy");
        recalentado = t.getBoolean("recal");
        auto = t.getBoolean("auto");
        temp = t.contains("temp") ? t.getDouble("temp") : 20;
        segundos = t.getLong("seg");
        deposito = t.contains("dep") ? BlockPos.of(t.getLong("dep")) : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl && !getBlockState().getValue(GeneradorBlock.COLA))
            com.imcraft.profesiones.block.energia.FuenteRed.agregar(sl, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) com.imcraft.profesiones.block.energia.FuenteRed.quitar(sl, worldPosition);
    }

    @Override
    public AABB getRenderBoundingBox() {
        AABB b = new AABB(worldPosition).inflate(2, 1, 2);
        return deposito == null ? b : b.minmax(new AABB(deposito).inflate(1));
    }

    public static void limpiar() {
        com.imcraft.profesiones.block.energia.FuenteRed.CARGADAS.clear();
    }
}
