package com.imcraft.profesiones.block.mesa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 5.11: lo que se ve y se oye mientras el molino muele (solo en el cliente): trocitos de hueso que saltan de la junta,
 * raspaduras en la punta de las cuchillas, polvo que baja por la canaleta a la charola o la criba (con criba, polvo fino
 * que se cuela por la malla) y la piedra rozando. Posiciones en px del modelo con el frente al norte (tools/molino3d.py).
 */
public final class MolinoEfectos {

    /** Id del evento de bloque que avisa a los clientes que empieza una tanda. */
    public static final int EVENTO = 7;

    private static final ItemParticleOption HUESO = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE));
    private static final ItemParticleOption POLVO = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE_MEAL));

    public static void tick(Level level, BlockPos pos, BlockState st, MesaBlockEntity be) {
        long t = level.getGameTime();
        if (be.girandoHasta <= t) return;
        RandomSource r = level.random;
        Direction f = st.getValue(MesaBlock.FACING);
        float vel = be.velGiro;
        int veces = vel >= 3 ? 2 : 1;
        for (int k = 0; k < veces; k++) {
            // trocitos de hueso en la junta (y = 12 px), saltando hacia afuera
            if (r.nextFloat() < 0.45F) {
                double a = r.nextDouble() * Math.PI * 2;
                double lx = 8 + Math.cos(a) * 4.8, lz = 8.5 + Math.sin(a) * 4.8;
                double[] w = mundo(pos, f, lx, 12.0, lz);
                double[] v = dir(f, Math.cos(a) * 0.06, Math.sin(a) * 0.06);
                level.addParticle(HUESO, w[0], w[1], w[2], v[0], 0.05 + r.nextDouble() * 0.04, v[1]);
            }
            // polvo que sale por la canaleta y cae a la charola o la criba
            if (r.nextFloat() < 0.6F) {
                double[] w = mundo(pos, f, 7.2 + r.nextDouble() * 1.6, 9.9, 1.2 + r.nextDouble() * 0.6);
                double[] v = dir(f, 0, -0.02);
                level.addParticle(r.nextBoolean() ? POLVO : new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BONE_BLOCK.defaultBlockState()),
                        w[0], w[1], w[2], v[0], -0.02, v[1]);
            }
            // con criba: polvo fino que se cuela por la malla
            if (st.getValue(MesaBlock.M1) == 1 && r.nextFloat() < 0.35F) {
                double[] w = mundo(pos, f, 4.5 + r.nextDouble() * 7, 6.5, 1.0 + r.nextDouble() * 3.2);
                level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BONE_BLOCK.defaultBlockState()),
                        w[0], w[1], w[2], 0, 0, 0);
            }
            // con cuchillas: raspaduras en la punta de cada una
            if (st.getValue(MesaBlock.M2) == 2 && r.nextFloat() < 0.3F) {
                boolean izq = r.nextBoolean();
                double[] w = mundo(pos, f, izq ? 3.0 : 13.0, 12.1, 7.5 + r.nextDouble() * 2);
                double[] v = dir(f, izq ? -0.05 : 0.05, 0);
                level.addParticle(r.nextInt(3) == 0 ? HUESO : POLVO, w[0], w[1], w[2], v[0], 0.04, v[1]);
            }
        }
        // piedra rozando (más aguda con motor); las cuchillas raspan
        if (t % (vel >= 3 ? 10 : 16) == 0)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS,
                    0.35F, (vel >= 3 ? 1.1F : 0.75F) + r.nextFloat() * 0.1F, false);
        if (st.getValue(MesaBlock.M2) == 2 && t % 23 == 0)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS,
                    0.3F, 1.3F, false);
    }

    /** Px del modelo (frente al norte) a coordenadas del mundo, girado como el blockstate (y = 0, 90, 180, 270). */
    private static double[] mundo(BlockPos pos, Direction f, double x, double y, double z) {
        double wx, wz;
        switch (f) {
            case EAST -> { wx = 16 - z; wz = x; }
            case SOUTH -> { wx = 16 - x; wz = 16 - z; }
            case WEST -> { wx = z; wz = 16 - x; }
            default -> { wx = x; wz = z; }
        }
        return new double[]{pos.getX() + wx / 16, pos.getY() + y / 16, pos.getZ() + wz / 16};
    }

    /** Gira una velocidad (x, z) del modelo igual que {@link #mundo}. */
    private static double[] dir(Direction f, double x, double z) {
        return switch (f) {
            case EAST -> new double[]{-z, x};
            case SOUTH -> new double[]{-x, -z};
            case WEST -> new double[]{z, -x};
            default -> new double[]{x, z};
        };
    }

    private MolinoEfectos() {}
}
