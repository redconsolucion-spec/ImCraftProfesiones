package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** Lo que se nota en pantalla y en el sonido: vista borrosa, temblor de mira y sordera. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
public final class SaludClient {

    private static final RandomSource RNG = RandomSource.create();
    private static float tiembleYaw, tiemblePitch;

    // ------------------------------------------------------------ vista: orillas oscuras

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        int ojos = ClientCache.efecto("ojos");
        if (ojos < Padecimientos.MODERADO) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float ancho = ojos == Padecimientos.MODERADO ? 0.18F : ojos == Padecimientos.GRAVE ? 0.30F : 0.42F;
        float fuerza = ojos == Padecimientos.MODERADO ? 0.35F : ojos == Padecimientos.GRAVE ? 0.6F : 0.85F;
        int pasos = 24;
        int bx = Math.max(1, (int) (w * ancho)), by = Math.max(1, (int) (h * ancho));
        for (int i = 0; i < pasos; i++) {
            float t = 1F - i / (float) pasos;             // 1 en la orilla, 0 hacia adentro
            int a = (int) (255 * fuerza * t * t);
            if (a <= 0) continue;
            int color = (a << 24) | 0x0A0A0A;
            int x0 = bx * i / pasos, x1 = bx * (i + 1) / pasos;
            int y0 = by * i / pasos, y1 = by * (i + 1) / pasos;
            g.fill(x0, y0, x1, h - y0, color);              // izquierda
            g.fill(w - x1, y0, w - x0, h - y0, color);      // derecha
            g.fill(x1, y0, w - x1, y1, color);              // arriba
            g.fill(x1, h - y1, w - x1, h - y0, color);      // abajo
        }
        if (ojos >= Padecimientos.SEVERO) g.fill(0, 0, w, h, 0x40000000);
    }

    // ------------------------------------------------------------ nervios: tiembla la mira

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused() || mc.screen != null) return;
        pulmonesSinAire(mc);
        int nervios = ClientCache.efecto("nervios");
        boolean vistaSevera = ClientCache.efecto("ojos") >= Padecimientos.SEVERO && armaADistancia(mc.player.getMainHandItem());
        if (nervios < Padecimientos.GRAVE && !vistaSevera) return;
        boolean apuntando = mc.player.isUsingItem() || mc.options.keyUse.isDown();
        if (!apuntando) return;
        float fuerza = nervios >= Padecimientos.SEVERO ? 0.55F : nervios == Padecimientos.GRAVE ? 0.18F : 0F;
        if (vistaSevera) fuerza = Math.max(fuerza, 0.45F);
        // Camina al azar y regresa poco a poco al centro
        tiembleYaw = tiembleYaw * 0.6F + (RNG.nextFloat() - 0.5F) * fuerza;
        tiemblePitch = tiemblePitch * 0.6F + (RNG.nextFloat() - 0.5F) * fuerza;
        mc.player.setYRot(mc.player.getYRot() + tiembleYaw);
        mc.player.setXRot(Math.max(-90F, Math.min(90F, mc.player.getXRot() + tiemblePitch)));
    }

    /** Arco, ballesta o arma de TaCZ. */
    private static boolean armaADistancia(net.minecraft.world.item.ItemStack st) {
        if (st.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) return true;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem());
        return id != null && id.getNamespace().equals("tacz");
    }

    private static int corriendo = 0, sinAire = 0;

    /** Pulmones severos: después de 3 s corriendo te quedas sin aire 5 s. */
    private static void pulmonesSinAire(Minecraft mc) {
        if (ClientCache.efecto("pulmones") < Padecimientos.SEVERO) {
            corriendo = 0;
            sinAire = 0;
            return;
        }
        if (sinAire > 0) {
            sinAire--;
            mc.player.setSprinting(false);
            mc.options.keySprint.setDown(false);
            return;
        }
        if (mc.player.isSprinting()) {
            if (++corriendo > 60) {
                corriendo = 0;
                sinAire = 100;
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Te quedas sin aire.")
                        .withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        } else if (corriendo > 0) {
            corriendo--;
        }
    }

    // ------------------------------------------------------------ oídos: se oye más bajo

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s == null || s instanceof TickableSoundInstance || s instanceof Bajito) return;
        int oidos = ClientCache.efecto("oidos");
        if (oidos < Padecimientos.MODERADO) return;
        if (s.getSource() == SoundSource.MUSIC || s.getSource() == SoundSource.RECORDS || s.getSource() == SoundSource.MASTER) return;
        float f = oidos == Padecimientos.MODERADO ? 0.75F : oidos == Padecimientos.GRAVE ? 0.45F : 0.15F;
        event.setSound(new Bajito(s, f));
    }

    /** Un sonido igual al original pero más bajo. */
    private static final class Bajito implements SoundInstance {
        private final SoundInstance s;
        private final float factor;

        Bajito(SoundInstance s, float factor) {
            this.s = s;
            this.factor = factor;
        }

        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override @Nullable public WeighedSoundEvents resolve(SoundManager manager) { return s.resolve(manager); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return s.isLooping(); }
        @Override public boolean isRelative() { return s.isRelative(); }
        @Override public int getDelay() { return s.getDelay(); }
        @Override public float getVolume() { return s.getVolume() * factor; }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return s.getX(); }
        @Override public double getY() { return s.getY(); }
        @Override public double getZ() { return s.getZ(); }
        @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
        @Override public boolean canStartSilent() { return s.canStartSilent(); }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }

    private SaludClient() {}
}
