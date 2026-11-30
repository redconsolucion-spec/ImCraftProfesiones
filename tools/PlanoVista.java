import com.imcraft.profesiones.world.plano.Plano;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Vista previa del plano (herramienta de desarrollo, no va en el mod).
 * Uso: java PlanoVista semilla salida.png [lado] [zoomId]
 *   sin zoomId dibuja el mapa completo; con zoomId, de cerca el asentamiento con ese id.
 */
public class PlanoVista {

    static Color anillo(Plano.Anillo a) {
        return switch (a) {
            case PLAZA -> new Color(0xD8, 0x5A, 0x30);
            case CENTRO -> new Color(0xA3, 0x2D, 0x2D);
            case COMERCIO -> new Color(0xEF, 0x9F, 0x27);
            case MODERNAS -> new Color(0x1D, 0x9E, 0x75);
            case SENCILLAS -> new Color(0xB4, 0xB2, 0xA9);
            case ORILLA -> new Color(0x88, 0x87, 0x80);
            case DISPERSA -> new Color(0x5F, 0x5E, 0x5A);
        };
    }

    public static void main(String[] args) throws Exception {
        long seed = Long.parseLong(args[0]);
        Plano.Parametros p = new Plano.Parametros();
        if (args.length > 2) p.half = Integer.parseInt(args[2]) / 2;
        p.rios = 3;
        p.lagos = 4;
        Plano pl = Plano.generar(seed, p);
        Integer zoom = args.length > 3 ? Integer.parseInt(args[3]) : null;
        double esc;
        int x0, z0, W, H;
        if (zoom == null) {
            esc = 1400.0 / (2 * p.half);
            x0 = p.cx - p.half;
            z0 = p.cz - p.half;
            W = H = 1400;
        } else {
            Plano.Asentamiento a = pl.asentamiento(zoom);
            int m = 3;
            x0 = (a.minX - m) * 16;
            z0 = (a.minZ - m) * 16;
            int w = (a.maxX - a.minX + 1 + 2 * m) * 16, h = (a.maxZ - a.minZ + 1 + 2 * m) * 16;
            esc = Math.min(1400.0 / w, 1400.0 / h);
            W = (int) (w * esc);
            H = (int) (h * esc);
        }
        BufferedImage img = new BufferedImage(W, H + 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x9C, 0xB8, 0x6A));
        g.fillRect(0, 0, W, H + 40);
        final double e = esc;
        final int fx = x0, fz = z0;
        java.util.function.DoubleUnaryOperator X = v -> (v - fx) * e, Z = v -> (v - fz) * e;
        // ríos y lagos
        if (pl.aguas != null) {
            g.setColor(new Color(0x37, 0x8A, 0xDD));
            for (var rio : pl.aguas.rios)
                for (int i = 1; i < rio.xs.length; i++) {
                    g.setStroke(new BasicStroke((float) Math.max(2, rio.ancho[i] * esc), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawLine((int) X.applyAsDouble(rio.xs[i - 1]), (int) Z.applyAsDouble(rio.zs[i - 1]), (int) X.applyAsDouble(rio.xs[i]), (int) Z.applyAsDouble(rio.zs[i]));
                }
            for (var l : pl.aguas.lagos) {
                java.awt.geom.Path2D lp = new java.awt.geom.Path2D.Double();
                for (int k = 0; k <= 64; k++) {
                    double ang = k * Math.PI * 2 / 64, rr = 0;
                    for (int t = 0; t < 400 && pl.aguas.en((int) (l.cx + Math.cos(ang) * t), (int) (l.cz + Math.sin(ang) * t)); t++) rr = t;
                    double px = X.applyAsDouble(l.cx + Math.cos(ang) * rr), pz = Z.applyAsDouble(l.cz + Math.sin(ang) * rr);
                    if (k == 0) lp.moveTo(px, pz); else lp.lineTo(px, pz);
                }
                g.fill(lp);
            }
        }
        // caminos
        for (Plano.Camino c : pl.caminos) {
            Path2D path = new Path2D.Double();
            path.moveTo(X.applyAsDouble(c.xs[0]), Z.applyAsDouble(c.zs[0]));
            for (int i = 1; i < c.xs.length; i++) path.lineTo(X.applyAsDouble(c.xs[i]), Z.applyAsDouble(c.zs[i]));
            float w = (float) Math.max(c.carretera ? 3 : 2, c.ancho * esc);
            g.setStroke(new BasicStroke(w + 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c.carretera ? new Color(0x2C, 0x2C, 0x2A) : new Color(0x63, 0x38, 0x06));
            g.draw(path);
            g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c.carretera ? new Color(0x5F, 0x5E, 0x5A) : new Color(0xBA, 0x95, 0x5A));
            g.draw(path);
        }
        // veredas de la orilla
        for (Plano.Camino c : pl.veredas) {
            Path2D path = new Path2D.Double();
            path.moveTo(X.applyAsDouble(c.xs[0]), Z.applyAsDouble(c.zs[0]));
            for (int i = 1; i < c.xs.length; i++) path.lineTo(X.applyAsDouble(c.xs[i]), Z.applyAsDouble(c.zs[i]));
            g.setStroke(new BasicStroke((float) Math.max(1, c.ancho * esc), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0x9A, 0x7B, 0x4F));
            g.draw(path);
        }
        // chunks de los asentamientos
        int cs = (int) Math.max(1, Math.round(16 * esc));
        for (Plano.Asentamiento a : pl.asentamientos)
            for (int x = a.minX; x <= a.maxX; x++)
                for (int z = a.minZ; z <= a.maxZ; z++) {
                    Plano.Info i = pl.info(x, z);
                    if (i == null) continue;
                    Color c = switch (i.celda()) {
                        case CALLE -> new Color(0x44, 0x44, 0x41);
                        case AVENIDA -> new Color(0x2C, 0x2C, 0x2A);
                        case PATIO -> new Color(0x63, 0x99, 0x22);
                        default -> anillo(i.anillo());
                    };
                    g.setColor(c);
                    int px = (int) X.applyAsDouble(x * 16), pz = (int) Z.applyAsDouble(z * 16);
                    g.fillRect(px, pz, cs, cs);
                }
        // bordes de lotes (en zoom)
        if (zoom != null) {
            g.setStroke(new BasicStroke(1.5f));
            for (Plano.Lote l : pl.lotes) {
                if (l.asentamiento != zoom) continue;
                int px = (int) X.applyAsDouble(l.x * 16), pz = (int) Z.applyAsDouble(l.z * 16);
                int w = (int) (l.w * 16 * esc), h = (int) (l.h * 16 * esc);
                g.setColor(new Color(0, 0, 0, 120));
                g.drawRect(px + 1, pz + 1, w - 2, h - 2);
                // marca del frente
                g.setColor(Color.WHITE);
                int mx = px + w / 2, mz = pz + h / 2;
                int[][] d = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                g.fillOval(mx + d[l.rot][0] * (w / 2 - 6) - 3, mz + d[l.rot][1] * (h / 2 - 6) - 3, 6, 6);
            }
        }
        // cerco y salidas
        if (zoom == null) {
            g.setColor(new Color(0x44, 0x44, 0x41));
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{12, 8}, 0));
            g.drawRect(0, 0, W - 1, H - 1);
            g.setColor(new Color(0xE2, 0x4B, 0x4A));
            for (int[] s : pl.salidas) g.fillRect((int) X.applyAsDouble(s[0]) - 8, (int) Z.applyAsDouble(s[1]) - 8, 16, 16);
        }
        // nombres
        g.setFont(new Font("SansSerif", Font.BOLD, zoom == null ? 15 : 22));
        for (Plano.Asentamiento a : pl.asentamientos) {
            if (zoom != null && a.id != zoom) continue;
            String t = a.etiqueta();
            int tx = (int) X.applyAsDouble(a.bloqueX()), tz = (int) Z.applyAsDouble((zoom == null ? a.maxZ + 1 : a.minZ - 1) * 16) + (zoom == null ? 16 : -10);
            int tw = g.getFontMetrics().stringWidth(t);
            g.setColor(new Color(255, 255, 255, 210));
            g.fillRoundRect(tx - tw / 2 - 5, tz - 15, tw + 10, 20, 6, 6);
            g.setColor(Color.BLACK);
            g.drawString(t, tx - tw / 2, tz);
        }
        // pie
        g.setColor(new Color(0xF1, 0xEF, 0xE8));
        g.fillRect(0, H, W, 40);
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        int largo = pl.caminos.stream().mapToInt(Plano.Camino::largo).sum();
        g.drawString("Semilla " + seed + " · " + (2 * p.half) + " bloques de lado · " + pl.asentamientos.size() + " lugares · "
                + pl.caminos.size() + " caminos (" + largo / 1000 + " km) · " + pl.lotes.size() + " lotes", 10, H + 25);
        ImageIO.write(img, "png", new File(args[1]));
        for (String a : pl.avisos) System.out.println("aviso: " + a);
    }
}
