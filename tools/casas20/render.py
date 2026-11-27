import html, sys
sys.path.insert(0, '.')
from datos import H
COL = {"pub": "#E9C9A0", "serv": "#BFD9E8", "dorm": "#D5C8E6", "bod": "#C9C6BE", "ext": "#BFDDB0",
       "cub": "#E3D8B8", "com": "#F2B27A", "obra": "#B8B4AC", "terr": "#E6E2D6"}
LEG = {"pub": "Sala / comedor", "serv": "Cocina / baño", "dorm": "Recámara", "bod": "Bodega / estudio", "ext": "Patio / jardín",
       "cub": "Techado abierto", "com": "Comercio", "obra": "En obra", "terr": "Terraza / azotea"}

def floor_svg(h, fl, s):
    W, D = h["chunks"]
    side, front = 1, 2
    FW, FD = W + 2 * side, D + front + 1
    cell = {}
    for i, (name, t, rects) in enumerate(fl[1]):
        for (x0, z0, x1, z1) in rects:
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if (x, z) not in h["cortes"]:
                        cell[(x, z)] = i
    pad = 22
    w, hgt = FW * s + 2, FD * s + pad + 2
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {hgt}" width="{w}" height="{hgt}" font-family="Inter, system-ui, sans-serif">']
    o.append('<defs><pattern id="hatch" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">'
             '<line x1="0" y1="0" x2="0" y2="6" stroke="#B9A97C" stroke-width="1.5"/></pattern></defs>')
    o.append(f'<rect x="0" y="0" width="{w}" height="{pad - 4}" fill="#6B6B6B"/>')
    o.append(f'<text x="{w/2}" y="{pad - 9}" text-anchor="middle" font-size="10" fill="#fff" letter-spacing="3">CALLE</text>')
    oy = pad
    o.append(f'<rect x="1" y="{oy}" width="{FW*s}" height="{FD*s}" fill="#DADAD6"/>')   # banqueta
    bx, bz = 1 + side * s, oy + front * s
    for (x, z), i in cell.items():
        t = fl[1][i][1]
        X, Y = bx + x * s, bz + z * s
        o.append(f'<rect x="{X}" y="{Y}" width="{s}" height="{s}" fill="{COL[t]}"/>')
        if t == "cub":
            o.append(f'<rect x="{X}" y="{Y}" width="{s}" height="{s}" fill="url(#hatch)"/>')
    # paredes: entre cuartos distintos (o hacia afuera)
    for (x, z), i in cell.items():
        t = fl[1][i][1]
        for dx, dz, seg in ((1, 0, "r"), (-1, 0, "l"), (0, 1, "b"), (0, -1, "t")):
            j = cell.get((x + dx, z + dz))
            if j == i:
                continue
            tj = fl[1][j][1] if j is not None else None
            open_ = (t in ("ext", "terr") and tj in ("ext", "terr", "cub", None)) or (t == "cub" and tj in ("ext", "terr", "cub", None))
            if open_:
                continue
            outer = j is None or tj in ("ext", "terr")
            X, Y = bx + x * s, bz + z * s
            x1, y1, x2, y2 = {"r": (X + s, Y, X + s, Y + s), "l": (X, Y, X, Y + s), "b": (X, Y + s, X + s, Y + s), "t": (X, Y, X + s, Y)}[seg]
            sw = 3 if outer else 1.6
            dash = ' stroke-dasharray="3 2"' if t == "obra" else ""
            o.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#3B3A36" stroke-width="{sw}" stroke-linecap="round"{dash}/>')
    # etiquetas
    for i, (name, t, rects) in enumerate(fl[1]):
        x0, z0, x1, z1 = max(rects, key=lambda r: (r[2] - r[0] + 1) * (r[3] - r[1] + 1))
        cx, cy = bx + (x0 + x1 + 1) / 2 * s, bz + (z0 + z1 + 1) / 2 * s
        rw = (x1 - x0 + 1) * s
        fs = 9 if s < 16 else 10
        words = name.split()
        lines, cur = [], ""
        for wd in words:
            if len(cur + " " + wd) * fs * 0.55 > rw - 4 and cur:
                lines.append(cur); cur = wd
            else:
                cur = (cur + " " + wd).strip()
        lines.append(cur)
        y0 = cy - (len(lines) - 1) * fs * 0.6
        for k, ln in enumerate(lines):
            o.append(f'<text x="{cx}" y="{y0 + k*fs*1.2 + fs*0.35}" text-anchor="middle" font-size="{fs}" fill="#2A2926">{html.escape(ln)}</text>')
    # cuadrícula de chunks
    for cxk in range(1, FW // 16):
        X = 1 + cxk * 16 * s
        o.append(f'<line x1="{X}" y1="{oy}" x2="{X}" y2="{oy + FD*s}" stroke="#8A8A86" stroke-width="1" stroke-dasharray="4 3"/>')
    for czk in range(1, FD // 16):
        Y = oy + czk * 16 * s
        o.append(f'<line x1="1" y1="{Y}" x2="{1 + FW*s}" y2="{Y}" stroke="#8A8A86" stroke-width="1" stroke-dasharray="4 3"/>')
    o.append('</svg>')
    return "\n".join(o)

if __name__ == "__main__":
    import os
    os.makedirs("svg", exist_ok=True)
    for h in H:
        s = 18 if h["chunks"][0] <= 14 else 12
        for k, fl in enumerate(h["pisos"]):
            open(f"svg/casa{h['n']:02d}_{k}.svg", "w").write(floor_svg(h, fl, s))
    print(len(H))
