import com.imcraft.profesiones.world.plano.Calles;
import com.imcraft.profesiones.world.plano.Caminos;
import com.imcraft.profesiones.world.plano.Plano;
import com.imcraft.profesiones.world.plano.Reparto;

import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vista previa de calles, caminos, puentes y edificios (herramienta de desarrollo, no va en el mod).
 * Vuelca a JSON lo que el mod pondría bloque por bloque, con las mismas clases del plano; tools/calles_vista.py lo dibuja.
 * Uso: java CallesVista semilla catalogo.json salida.json idLugar [rio]
 *   rio: pone un río de ejemplo (14 de ancho, serpenteando de oeste a este al sur del lugar) para ver puentes.
 */
public class CallesVista {
    public static void main(String[] a) throws Exception {
        long seed = Long.parseLong(a[0]);
        int id = Integer.parseInt(a[3]);
        boolean rio = a.length > 4;
        // primero sin río para saber dónde queda el lugar; luego el río pasa a un lado de su centro
        Plano p0 = Plano.generar(seed, new Plano.Parametros());
        Plano.Asentamiento s0 = p0.asentamiento(id);
        Plano.Parametros pr = new Plano.Parametros();
        int rz = s0.bloqueZ() + s0.alcance() + 60;
        if (rio) {
            pr.fijos = p0.fijos();
            pr.agua = (x, z) -> Math.abs(z - (rz + 30 * Math.sin(x / 90.0))) < 7;
        }
        Plano pl = Plano.generar(seed, pr);
        Plano.Asentamiento s = pl.asentamiento(id);
        List<Reparto.Edificio> cat = new ArrayList<>();
        Matcher m = Pattern.compile("\"clave\":\\s*\"([^\"]+)\".*?\"ancho\":\\s*(\\d+).*?\"fondo\":\\s*(\\d+),\\s*\"sotano\":\\s*(\\d+)", Pattern.DOTALL).matcher(Files.readString(Path.of(a[1])));
        while (m.find()) cat.add(new Reparto.Edificio("catalogo/" + m.group(1), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4))));
        cat.add(new Reparto.Edificio("espacio_publico/zocalo", 48, 48, 0));
        cat.add(new Reparto.Edificio("espacio_publico/plaza_kiosco", 32, 32, 0));
        cat.add(new Reparto.Edificio("espacio_publico/plazuela_fuente", 16, 16, 0));
        Reparto rep = new Reparto(pl, cat);
        int m0 = s.largoVeredas() / 16 + 3;
        int cx0 = s.minX - m0, cz0 = s.minZ - m0, cx1 = s.maxX + m0, cz1 = s.maxZ + m0;
        if (rio) cz1 = Math.max(cz1, (rz + 60) >> 4);
        int W = (cx1 - cx0 + 1) * 16, H = (cz1 - cz0 + 1) * 16, x0 = cx0 * 16, z0 = cz0 * 16;
        StringBuilder suelo = new StringBuilder(), puente = new StringBuilder(), celda = new StringBuilder();
        List<String> objs = new ArrayList<>(), piezas = new ArrayList<>();
        char[][] g = new char[H][W], b = new char[H][W];
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) {
                Calles.Pintura pt = Calles.de(pl, cx, cz);
                for (int lz = 0; lz < 16; lz++)
                    for (int lx = 0; lx < 16; lx++) {
                        int x = cx * 16 + lx, z = cz * 16 + lz;
                        char c = (char) ('a' + (pt != null ? pt.at(lx, lz) : 0)), br = '0';
                        if (pt == null) {
                            Caminos.Pieza q = Caminos.en(pl, x, z);
                            if (q != null) {
                                c = (char) ('a' + q.suelo());
                                if (pr.agua != null && pr.agua.en(x, z)) {
                                    Caminos.Perfil pf = Caminos.perfil(pl, q.camino(), pr.agua);
                                    br = q.orilla() ? '2' : '1';
                                    if (pf.pilar(q.t()) && Math.abs(q.lateral()) < 1.5) br = '3';
                                }
                            } else if (pr.agua != null && pr.agua.en(x, z)) c = 'W';
                        }
                        g[z - z0][x - x0] = c;
                        b[z - z0][x - x0] = br;
                    }
                if (pt != null) for (Calles.Objeto o : pt.objetos) objs.add("[" + o.x() + "," + o.z() + ",\"" + o.tipo() + "\"," + o.dir() + "]");
                Plano.Info in = pl.info(cx, cz);
                celda.append(in == null ? '.' : in.celda() == Plano.Celda.PATIO ? 'P' : in.celda() == Plano.Celda.LOTE ? 'L' : 'C');
            }
        for (Plano.Lote l : pl.lotes) {
            if (l.x < cx0 || l.x > cx1 || l.z < cz0 || l.z > cz1) continue;
            for (Reparto.Pieza p : rep.de(l.id)) {
                if (p.edificio() == null) {
                    piezas.add("[null," + p.x() * 16 + "," + p.z() * 16 + ",0]");
                    continue;
                }
                int[] ac = Reparto.acomodo(p);
                piezas.add("[\"" + p.edificio().ruta() + "\"," + ac[0] + "," + ac[1] + "," + p.rot() + "]");
            }
        }
        try (FileWriter w = new FileWriter(a[2], java.nio.charset.StandardCharsets.UTF_8)) {
            w.write("{\"nombre\":\"" + s.etiqueta() + "\",\"x0\":" + x0 + ",\"z0\":" + z0 + ",\"w\":" + W + ",\"h\":" + H + ",\"cx0\":" + cx0 + ",\"cz0\":" + cz0
                    + ",\"cw\":" + (cx1 - cx0 + 1) + ",\"suelo\":[");
            for (int i = 0; i < H; i++) w.write((i > 0 ? "," : "") + "\"" + new String(g[i]) + "\"");
            w.write("],\"puente\":[");
            for (int i = 0; i < H; i++) w.write((i > 0 ? "," : "") + "\"" + new String(b[i]) + "\"");
            w.write("],\"celdaPorColumna\":\"" + celda + "\",\"objetos\":[" + String.join(",", objs) + "],\"piezas\":[" + String.join(",", piezas) + "]}");
        }
        System.out.println(s.etiqueta() + ": " + pl.lotes.stream().filter(l -> l.asentamiento == id).count() + " lotes, "
                + pl.veredas.stream().filter(v -> v.a == id).count() + " veredas");
    }
}
