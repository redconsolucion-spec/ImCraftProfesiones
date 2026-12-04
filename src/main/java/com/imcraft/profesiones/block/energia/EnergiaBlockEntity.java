package com.imcraft.profesiones.block.energia;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Datos y funcionamiento de cada fuente de energía (4.19.0).
 * Cada segundo: produce (panel, molino, pedal) y reparte a los bancos de baterías a {@link #RADIO} bloques;
 * el desgaste sube con el uso y al 100 % deja de funcionar (se repara con alambre de cobre).
 */
public class EnergiaBlockEntity extends BlockEntity {

    public static final double RADIO = 12;

    public int carga = 0;
    public int desgaste = 0;
    /** Lo que produjo en el último segundo (no se guarda). 5.15.0: con decimales (sol, viento, polvo). */
    public double produccion = 0;
    /** 5.15.0: lo que le sobró de lo producido tras alimentar aparatos y cargar baterías (RedElectrica). */
    public double sobrante = 0;
    /** 5.15.0: batería: fracción de unidad guardada además de {@link #carga}. Panel: polvo acumulado (0-60 %). */
    public double fraccion = 0, polvo = 0;
    /** 5.15.0: molino: factor del lugar (bioma y obstáculos), recalculado cada 30 s. */
    private double lugar = -1;
    private long lugarHasta;
    /** Pedal: hasta qué tick produce, y hasta cuándo debe seguir el jugador pedaleando. */
    public long pedalHasta = 0, pedalPersonaHasta = 0;
    public UUID pedalero;
    /** Solo en el cliente: giro de las aspas del molino (MolinoRenderer). */
    public float anguloAspas, ultimoPtAspas;
    public long ultimoTickAspas;

    public EnergiaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.ENERGIA_BE.get(), pos, st);
    }

    public EnergiaTipo tipo() {
        return EnergiaBlock.de(getBlockState()).tipo;
    }

    public boolean mejorado() {
        return getBlockState().getValue(EnergiaBlock.MEJORADO);
    }

    /** Capacidad del banco de baterías (baja con el desgaste: al 100 % no guarda nada). */
    public int capacidad() {
        if (tipo() != EnergiaTipo.BANCO_BATERIAS) return 0;
        int base = mejorado() ? 6000 : 2000;
        return base * (100 - desgaste) / 100;
    }

    // ------------------------------------------------------------------ tick (servidor)

    public static void tick(Level lvl, BlockPos pos, BlockState st, EnergiaBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl)) return;
        if ((sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        be.segundo(sl);
    }

    private void segundo(ServerLevel lvl) {
        EnergiaTipo t = tipo();
        boolean mej = mejorado();
        if (t == EnergiaTipo.BANCO_BATERIAS) {
            int cap = capacidad();
            if (carga > cap) carga = cap;
            // el básico se descarga solo; ambos se gastan poco a poco mientras guardan carga
            if (!mej && carga > 0 && lvl.random.nextInt(10) == 0) carga--;
            if (carga > 0 && desgaste < 100 && lvl.random.nextInt(mej ? 1800 : 600) == 0) desgaste++;
            setChanged();
            return;
        }
        double p = 0;
        if (desgaste < 100) {
            switch (t) {
                case PANEL_SOLAR -> {   // 5.15.0: según el sol, nubes y polvo
                    polvo = Math.min(60, polvo + com.imcraft.profesiones.config.KitConfig.settings().energia_panel_polvo_dia / 1200.0);
                    p = (mej ? 8 : 2) * sol(lvl, worldPosition) * (1 - polvo / 100.0);
                }
                case MOLINO_VIENTO -> {
                    if (lvl.isThundering()) {
                        // el mejorado frena; el básico sigue girando y se puede romper
                        if (!mej) {
                            p = 3;
                            if (lvl.random.nextInt(120) == 0) {
                                desgaste = 100;
                                lvl.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1F, 0.6F);
                                avisarCerca(lvl, "El viento de la tormenta rompió el molino. Repáralo con alambre de cobre.");
                                p = 0;
                            }
                        }
                    } else {
                        double v = viento(lvl, worldPosition);
                        if (mej) v = Math.max(0.3, v);
                        p = Math.min(mej ? 12 : 4, (mej ? 9 : 3) * v * lugar(lvl) * (lvl.isRainingAt(worldPosition.above(8)) ? 1.2 : 1));   // 5.15.0
                    }
                }
                case GENERADOR_PEDAL -> p = pedal(lvl, mej);
                default -> {}
            }
        }
        if (p > 0 && desgaste < 100 && lvl.random.nextInt(mej ? 900 : 300) == 0) desgaste++;
        produccion = p;   // 5.15.0: lo reparte RedElectrica (aparatos primero, luego baterías)
        boolean activo = p > 0.01;
        if (getBlockState().getValue(EnergiaBlock.ACTIVO) != activo)
            lvl.setBlock(worldPosition, getBlockState().setValue(EnergiaBlock.ACTIVO, activo), 3);
        setChanged();
    }

    /** Pedal: el jugador pedalea 10 s (cansa y da XP de Atletismo); el mejorado sigue 10 s más por la inercia. */
    private int pedal(ServerLevel lvl, boolean mej) {
        long ahora = lvl.getGameTime();
        if (ahora >= pedalHasta) {
            pedalero = null;
            return 0;
        }
        if (pedalero != null && ahora < pedalPersonaHasta) {
            ServerPlayer pl = lvl.getServer().getPlayerList().getPlayer(pedalero);
            if (pl == null || pl.level() != lvl || pl.distanceToSqr(worldPosition.getCenter()) > 9) {
                // se fue: el básico se detiene, el mejorado sigue con la inercia
                pedalHasta = mej ? Math.min(pedalHasta, ahora + 200) : 0;
                pedalPersonaHasta = 0;
                pedalero = null;
                return mej ? 6 : 0;
            }
            pl.causeFoodExhaustion(0.4F);
            SkillData.addXp(pl, "atletismo", 0.5);
            if (lvl.random.nextInt(3) == 0)
                lvl.playSound(null, worldPosition, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.4F, 1.2F);
        }
        return mej ? 6 : 4;
    }

    /** Un jugador se pone a pedalear. Devuelve el mensaje para mostrarle. */
    public String pedalear(ServerPlayer pl) {
        ServerLevel lvl = pl.serverLevel();
        if (desgaste >= 100) return "El generador de pedal está descompuesto. Repáralo con alambre de cobre.";
        if (pl.getFoodData().getFoodLevel() <= 6) return "Estás muy cansado para pedalear: come algo.";
        long ahora = lvl.getGameTime();
        pedalero = pl.getUUID();
        pedalPersonaHasta = ahora + 200;
        pedalHasta = ahora + (mejorado() ? 400 : 200);
        return "Pedaleando (10 s): no te alejes.";
    }

    /** 5.15.0: fracción del sol (0 de noche; 30 % al salir y al ponerse, 100 % al mediodía; nublado 20 %; tormenta 0). */
    public static double sol(ServerLevel lvl, BlockPos pos) {
        if (!lvl.canSeeSky(pos.above()) || lvl.dimensionType().hasFixedTime()) return 0;
        long t = Math.floorMod(lvl.getDayTime(), 24000L);
        if (t >= 12500 && t < 23500) return 0;
        double x = t >= 23500 ? (t - 23500) / 13000.0 : (t + 500) / 13000.0;   // 0..1 del amanecer al ocaso
        double f = 0.3 + 0.7 * Math.sin(Math.PI * Math.max(0, Math.min(1, x)));
        if (lvl.isThundering()) return 0;
        if (lvl.isRainingAt(pos.above()) || lvl.isRaining()) f *= 0.2;
        return f;
    }

    /** 5.15.0: viento del lugar: bioma (abierto ×1.3, bosque ×0.6) y obstáculos a 3 bloques (−5 % cada uno, máx. −80 %). */
    public double lugar(ServerLevel lvl) {
        long ahora = lvl.getGameTime();
        if (lugar >= 0 && ahora < lugarHasta) return lugar;
        var b = lvl.getBiome(worldPosition);
        double f = 1;
        if (b.is(net.minecraftforge.common.Tags.Biomes.IS_PLAINS) || b.is(net.minecraft.tags.BiomeTags.IS_BEACH)
                || b.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN) || b.is(net.minecraftforge.common.Tags.Biomes.IS_DESERT)) f = 1.3;
        else if (b.is(net.minecraft.tags.BiomeTags.IS_FOREST) || b.is(net.minecraft.tags.BiomeTags.IS_JUNGLE)
                || b.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) f = 0.6;
        int obst = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++)
                for (int dy = 0; dy <= 8; dy += 2) {
                    if (dx == 0 && dz == 0) continue;
                    q.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    if (lvl.isLoaded(q) && lvl.getBlockState(q).isSolidRender(lvl, q)) obst++;
                }
        lugar = f * Math.max(0.2, 1 - obst * 0.05);
        lugarHasta = ahora + 600;
        return lugar;
    }

    public int obstaculos(ServerLevel lvl) {
        return (int) Math.round((1 - Math.min(1, lugar(lvl) / bioma(lvl))) / 0.05);
    }

    public double bioma(ServerLevel lvl) {
        var b = lvl.getBiome(worldPosition);
        if (b.is(net.minecraftforge.common.Tags.Biomes.IS_PLAINS) || b.is(net.minecraft.tags.BiomeTags.IS_BEACH)
                || b.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN) || b.is(net.minecraftforge.common.Tags.Biomes.IS_DESERT)) return 1.3;
        if (b.is(net.minecraft.tags.BiomeTags.IS_FOREST) || b.is(net.minecraft.tags.BiomeTags.IS_JUNGLE)
                || b.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) return 0.6;
        return 1;
    }

    /** 5.15.0: unidades que tiene la batería (con la fracción). */
    public double total() {
        return carga + fraccion;
    }

    /** 5.15.0: saca hasta u de la batería; devuelve lo sacado. */
    public double sacar(double u) {
        double q = Math.min(u, total());
        if (q <= 0) return 0;
        double t = total() - q;
        carga = (int) Math.floor(t);
        fraccion = t - carga;
        setChanged();
        return q;
    }

    /** 5.15.0: mete hasta u; devuelve lo que entró. */
    public double meter(double u) {
        double q = Math.min(u, capacidad() - total());
        if (q <= 0) return 0;
        double t = total() + q;
        carga = (int) Math.floor(t);
        fraccion = t - carga;
        setChanged();
        return q;
    }

    /** Reparte lo producido entre los bancos de baterías cercanos, primero el menos lleno. */
    private void cargar(ServerLevel lvl, int u) {
        List<EnergiaBlockEntity> bs = new ArrayList<>();
        for (BlockPos q : EnergiaData.get(lvl).cerca(worldPosition, RADIO)) {
            if (!lvl.isLoaded(q)) continue;
            if (lvl.getBlockEntity(q) instanceof EnergiaBlockEntity b && b.tipo() == EnergiaTipo.BANCO_BATERIAS
                    && b.carga < b.capacidad()) bs.add(b);
        }
        bs.sort((a, b) -> Integer.compare(a.carga, b.carga));
        for (EnergiaBlockEntity b : bs) {
            int q = Math.min(u, b.capacidad() - b.carga);
            if (q <= 0) continue;
            b.carga += q;
            b.setChanged();
            u -= q;
            if (u <= 0) break;
        }
    }

    /**
     * Viento de 0 a 1: cambia despacio y al azar (ruido suave sobre el tiempo, igual para todo el mundo)
     * y sopla más fuerte en lo alto (y=64 → ×0.6, y=128 o más → ×1.2).
     */
    public static double viento(ServerLevel lvl, BlockPos pos) {
        double t = lvl.getGameTime() / 1200.0; // un punto nuevo cada minuto
        long i = (long) Math.floor(t);
        double f = t - i;
        double a = azar(lvl.getSeed(), i), b = azar(lvl.getSeed(), i + 1);
        double s = f * f * (3 - 2 * f);
        double v = a + (b - a) * s;
        double alto = Mth.clamp(0.6 + (pos.getY() - 64) / 64.0 * 0.6, 0.4, 1.2);
        return Mth.clamp(v * alto, 0, 1);
    }

    private static double azar(long seed, long i) {
        long h = seed ^ (i * 0x9E3779B97F4A7C15L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) / (double) (1L << 53);
    }

    private void avisarCerca(ServerLevel lvl, String msg) {
        for (ServerPlayer pl : lvl.players())
            if (pl.distanceToSqr(worldPosition.getCenter()) < 256)
                pl.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
    }

    /** Toque eléctrico al reparar o instalar mal. */
    public static void toque(ServerPlayer pl, BlockPos pos) {
        ServerLevel lvl = pl.serverLevel();
        pl.hurt(lvl.damageSources().lightningBolt(), 3F);
        lvl.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.4F, 2F);
        lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);
    }

    public String estadoTexto() {
        StringBuilder s = new StringBuilder(tipo().nombre).append(mejorado() ? " (mejorado)" : " (básico)");
        if (desgaste >= 100) s.append(": DESCOMPUESTO");
        if (tipo() == EnergiaTipo.BANCO_BATERIAS) s.append(". Carga: ").append(carga).append("/").append(capacidad());
        else s.append(". Produce: ").append(String.format(java.util.Locale.ROOT, "%.1f", produccion)).append(" u/s");
        if (tipo() == EnergiaTipo.PANEL_SOLAR && level instanceof ServerLevel sl0)
            s.append(String.format(java.util.Locale.ROOT, ". Sol: %.0f %%. Polvo: %.0f %%", sol(sl0, worldPosition) * 100, polvo));
        if (tipo() == EnergiaTipo.MOLINO_VIENTO && level instanceof ServerLevel sl)
            s.append(". Viento: ").append(sl.isThundering() ? "tormenta" : Math.round(viento(sl, worldPosition) * 100) + " %");
        return s.append(". Desgaste: ").append(desgaste).append(" %.").toString();
    }

    /** El molino mide ~8 bloques de alto y las aspas salen ~1 bloque a los lados: caja grande para que no desaparezca. */
    @Override
    public AABB getRenderBoundingBox() {
        if (tipo() == EnergiaTipo.MOLINO_VIENTO) return new AABB(worldPosition).inflate(1.5, 0, 1.5).expandTowards(0, 8, 0);
        return super.getRenderBoundingBox();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // por si el bloque se puso con estructuras o comandos (sin onPlace)
        if (level instanceof ServerLevel sl) EnergiaData.get(sl).agregar(worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("carga", carga);
        t.putInt("desgaste", desgaste);
        if (polvo > 0) t.putDouble("polvo", polvo);
        if (fraccion > 0) t.putDouble("frac", fraccion);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        carga = t.getInt("carga");
        desgaste = t.getInt("desgaste");
        polvo = t.getDouble("polvo");
        fraccion = t.getDouble("frac");
    }
}
