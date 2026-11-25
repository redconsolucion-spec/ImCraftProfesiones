"""Núcleo para ropa 3D estilo GeckoLib: cubos, pintado de texturas, empaquetado UV,
exportación .geo.json y un renderizador por software para vistas previas.

Convenciones (coordenadas Bedrock/GeckoLib): y hacia arriba, el frente del cuerpo mira a -z,
el lado derecho del personaje está en -x. UV en caja estándar de Minecraft.
"""
import json
import math

import numpy as np
from PIL import Image

# ------------------------------------------------------------------ colores

def hx(s):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


def cl(v):
    return max(0, min(255, int(round(v))))


def mul(c, f):
    return (cl(c[0] * f), cl(c[1] * f), cl(c[2] * f), c[3])


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return (cl(a[0] + (b[0] - a[0]) * t), cl(a[1] + (b[1] - a[1]) * t), cl(a[2] + (b[2] - a[2]) * t), a[3])


# ------------------------------------------------------------------ ruido determinista

def hsh(*vals):
    s = 2166136261
    for v in vals:
        x = int(math.floor(v * 64)) & 0xFFFFFFFF
        s = ((s ^ x) * 16777619) & 0xFFFFFFFF
        s ^= s >> 15
    s = (s * 2246822519) & 0xFFFFFFFF
    s ^= s >> 13
    s = (s * 3266489917) & 0xFFFFFFFF
    s ^= s >> 16
    return s / 0xFFFFFFFF


def vnoise(x, y, z, seed=0):
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - xi, y - yi, z - zi
    sx, sy, sz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)

    def g(a, b, c):
        return hsh(xi + a, yi + b, zi + c, seed)

    x00 = g(0, 0, 0) + (g(1, 0, 0) - g(0, 0, 0)) * sx
    x10 = g(0, 1, 0) + (g(1, 1, 0) - g(0, 1, 0)) * sx
    x01 = g(0, 0, 1) + (g(1, 0, 1) - g(0, 0, 1)) * sx
    x11 = g(0, 1, 1) + (g(1, 1, 1) - g(0, 1, 1)) * sx
    y0 = x00 + (x10 - x00) * sy
    y1 = x01 + (x11 - x01) * sy
    return y0 + (y1 - y0) * sz


def fbm(x, y, z, seed=0):
    return (vnoise(x, y, z, seed) * 0.55 + vnoise(x * 2.1, y * 2.1, z * 2.1, seed + 7) * 0.3
            + vnoise(x * 4.3, y * 4.3, z * 4.3, seed + 13) * 0.15)


# ------------------------------------------------------------------ cubos

FACES = ("top", "bottom", "right", "front", "left", "back")
NORMALS = {"front": (0, 0, -1), "back": (0, 0, 1), "right": (-1, 0, 0), "left": (1, 0, 0),
           "top": (0, 1, 0), "bottom": (0, -1, 0)}

BONE_PIVOTS = {
    "armorHead": [0, 24, 0], "armorBody": [0, 24, 0],
    "armorRightArm": [-5, 22, 0], "armorLeftArm": [5, 22, 0],
    "armorRightLeg": [-2, 12, 0], "armorLeftLeg": [2, 12, 0],
    "armorRightBoot": [-2, 12, 0], "armorLeftBoot": [2, 12, 0],
}


class Texel:
    __slots__ = ("face", "x", "y", "z", "col", "row", "fw", "fh", "cube")

    def __init__(self, face, x, y, z, col, row, fw, fh, cube):
        self.face, self.x, self.y, self.z = face, x, y, z
        self.col, self.row, self.fw, self.fh, self.cube = col, row, fw, fh, cube

    @property
    def side(self):
        return self.face in ("front", "back", "left", "right")

    @property
    def outer(self):
        """True si es la cara exterior de una extremidad (lado de fuera del cuerpo)."""
        s = self.cube.side
        return (s < 0 and self.face == "right") or (s > 0 and self.face == "left")

    @property
    def inner(self):
        s = self.cube.side
        return (s < 0 and self.face == "left") or (s > 0 and self.face == "right")

    def rel(self):
        """Posición relativa 0..1 dentro del cubo (x, y, z)."""
        c = self.cube
        return ((self.x - c.ox) / c.w, (self.y - c.oy) / c.h, (self.z - c.oz) / c.d)


class Cube:
    def __init__(self, bone, origin, size, inflate=0.0, paint=None, tag="fabric", side=0, ao=True, mirror=False):
        self.bone = bone
        self.ox, self.oy, self.oz = origin
        self.w, self.h, self.d = size
        self.inflate = inflate
        self.paint = paint
        self.tag = tag
        self.side = side
        self.ao = ao
        self.mirror = mirror
        self.u = self.v = 0

    # dimensiones de la región UV
    @property
    def uw(self):
        return 2 * (self.w + self.d)

    @property
    def uh(self):
        return self.h + self.d

    def regions(self):
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        r = {
            "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
        }
        return r

    def frame(self, face, inflated=False):
        """(P0, E1, E2): esquina de la columna 0 / fila 0, vector a lo ancho y vector a lo alto."""
        i = self.inflate if inflated else 0.0
        x0, y0, z0 = self.ox - i, self.oy - i, self.oz - i
        x1, y1, z1 = self.ox + self.w + i, self.oy + self.h + i, self.oz + self.d + i
        W, H, D = x1 - x0, y1 - y0, z1 - z0
        return {
            "front": ((x0, y1, z0), (W, 0, 0), (0, -H, 0)),
            "back": ((x1, y1, z1), (-W, 0, 0), (0, -H, 0)),
            "right": ((x0, y1, z1), (0, 0, -D), (0, -H, 0)),
            "left": ((x1, y1, z0), (0, 0, D), (0, -H, 0)),
            "top": ((x0, y1, z1), (W, 0, 0), (0, 0, -D)),
            "bottom": ((x0, y0, z0), (W, 0, 0), (0, 0, D)),
        }[face]

    def texels(self, face):
        (px, py, pz), e1, e2 = self.frame(face)
        _, _, fw, fh = self.regions()[face]
        for row in range(fh):
            for col in range(fw):
                a, b = (col + 0.5) / fw, (row + 0.5) / fh
                yield Texel(face, px + a * e1[0] + b * e2[0], py + a * e1[1] + b * e2[1],
                            pz + a * e1[2] + b * e2[2], col, row, fw, fh, self)


# ------------------------------------------------------------------ empaquetado UV

def pack(cubes, width=128):
    order = sorted(cubes, key=lambda c: (-c.uh, -c.uw))
    x = y = shelf = 0
    for c in order:
        if x + c.uw > width:
            x, y = 0, y + shelf
            shelf = 0
        c.u, c.v = x, y
        x += c.uw
        shelf = max(shelf, c.uh)
    used = y + shelf
    height = 32
    while height < used:
        height *= 2
    return width, height


# ------------------------------------------------------------------ pintado

def paint_texture(cubes, width, height, post=None):
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    px = img.load()
    for c in cubes:
        regs = c.regions()
        for face in FACES:
            rx, ry, fw, fh = regs[face]
            for t in c.texels(face):
                col = c.paint(t)
                if col is None:
                    continue
                if c.ao and t.side:
                    f = 1.0
                    if t.row == 0:
                        f *= 1.04
                    if t.row == fh - 1:
                        f *= 0.88
                    if t.col == 0 or t.col == fw - 1:
                        f *= 0.94
                    col = mul(col, f)
                if post:
                    col = post(t, col)
                    if col is None:
                        continue
                px[rx + t.col, ry + t.row] = col
    return img


# ------------------------------------------------------------------ exportar geo.json

def geo_json(name, cubes, width, height):
    bones = []
    for bone, pivot in BONE_PIVOTS.items():
        cs = [c for c in cubes if c.bone == bone]
        entry = {"name": bone, "pivot": pivot}
        if cs:
            entry["cubes"] = [{
                "origin": [round(c.ox, 3), round(c.oy, 3), round(c.oz, 3)],
                "size": [c.w, c.h, c.d],
                "inflate": round(c.inflate, 3),
                "uv": [c.u, c.v],
            } for c in cs]
        bones.append(entry)
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.imcraftprof." + name,
                "texture_width": width, "texture_height": height,
                "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.5, 0],
            },
            "bones": bones,
        }],
    }


# ------------------------------------------------------------------ render por software

def _rot(v, yaw, pitch):
    x, y, z = v
    cy, sy = math.cos(yaw), math.sin(yaw)
    x, z = x * cy + z * sy, -x * sy + z * cy
    cp, sp = math.cos(pitch), math.sin(pitch)
    y, z = y * cp - z * sp, y * sp + z * cp
    return x, y, z


def render(items, yaw_deg, pitch_deg=-12, scale=18, size=(560, 760), center_y=17, bg=(0, 0, 0, 0)):
    """items: lista de (cubo, imagen_textura_o_None). Si la textura es None se usa cube.paint por texel."""
    W, H = size
    yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
    zbuf = np.full((H, W), np.inf)
    out = np.zeros((H, W, 4), dtype=np.float64)
    out[:, :] = bg
    L = np.array([0.45, 0.75, -0.55])
    L = L / np.linalg.norm(L)
    cx, cy = W / 2, H / 2 + center_y * scale * 0.0
    ys, xs = np.mgrid[0:H, 0:W]
    _, ry0, _ = _rot((0, center_y, 0), yaw, pitch)
    for cube, tex in items:
        tarr = np.asarray(tex) if tex is not None else None
        regs = cube.regions()
        for face in FACES:
            n = _rot(NORMALS[face], yaw, pitch)
            if n[2] >= -1e-6:
                continue
            shade = 0.58 + 0.42 * max(0.0, -(n[0] * -L[0]) + n[1] * L[1] - n[2] * L[2] * -1)
            shade = 0.55 + 0.45 * max(0.0, n[0] * L[0] + n[1] * L[1] + n[2] * L[2])
            p0, e1, e2 = cube.frame(face, inflated=True)
            P = _rot(p0, yaw, pitch)
            A = _rot(e1, yaw, pitch)
            B = _rot(e2, yaw, pitch)
            # pantalla: x hacia la derecha del espectador = -x del mundo
            sp = np.array([cx - P[0] * scale, cy - (P[1] - ry0) * scale])
            sa = np.array([-A[0] * scale, -A[1] * scale])
            sb = np.array([-B[0] * scale, -B[1] * scale])
            det = sa[0] * sb[1] - sa[1] * sb[0]
            if abs(det) < 1e-6:
                continue
            corners = np.array([sp, sp + sa, sp + sb, sp + sa + sb])
            x0, y0 = np.floor(corners.min(0)).astype(int)
            x1, y1 = np.ceil(corners.max(0)).astype(int)
            x0, y0 = max(x0, 0), max(y0, 0)
            x1, y1 = min(x1, W - 1), min(y1, H - 1)
            if x0 > x1 or y0 > y1:
                continue
            qx = xs[y0:y1 + 1, x0:x1 + 1] + 0.5 - sp[0]
            qy = ys[y0:y1 + 1, x0:x1 + 1] + 0.5 - sp[1]
            a = (qx * sb[1] - qy * sb[0]) / det
            b = (sa[0] * qy - sa[1] * qx) / det
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            if not inside.any():
                continue
            depth = P[2] + a * A[2] + b * B[2]
            rx, ry, fw, fh = regs[face]
            col = np.clip((a * fw).astype(int), 0, fw - 1)
            row = np.clip((b * fh).astype(int), 0, fh - 1)
            if cube.mirror:
                col = fw - 1 - col
            if tarr is not None:
                mface = face
                if cube.mirror and face in ("left", "right"):
                    mface = "left" if face == "right" else "right"
                    rx, ry, fw, fh = regs[mface]
                colors = tarr[ry + row, rx + col].astype(np.float64)
            else:
                lut = np.zeros((fh, fw, 4))
                for t in cube.texels(face):
                    c = cube.paint(t)
                    if c is not None:
                        lut[t.row, t.col] = c
                colors = lut[row, col]
            ok = inside & (colors[..., 3] > 25) & (depth < zbuf[y0:y1 + 1, x0:x1 + 1])
            zb = zbuf[y0:y1 + 1, x0:x1 + 1]
            ob = out[y0:y1 + 1, x0:x1 + 1]
            zb[ok] = depth[ok]
            shaded = colors.copy()
            shaded[..., :3] *= shade
            shaded[..., 3] = 255
            ob[ok] = shaded[ok]
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
