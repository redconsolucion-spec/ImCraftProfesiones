# Generadores de edificios (versión 2: cascarón + interior rehecho)

Scripts internos con los que se rehicieron los interiores de los 116 edificios del catálogo, los 15 emblemáticos y las 8 piezas de espacio público (noviembre de 2026). Los resultados ya están en `src/main/resources/data/imcraftprof/structures/{catalogo,emblematicos,espacio_publico}`.

- `casa_auto.py`: generador principal (lee el cascarón, detecta pisos, escaleras con llegada en escalón, reparte cuartos, amuebla, fachada con relieve y valla).
- `comercio.py`: perfiles de negocios (`PERFILES`) y la clase `Comercio`.
- `exterior.py`: relieve de fachadas y vallas con portón.
- `vecindad.py`: vecindad con cuartos de renta.
- `espacio.py`: plazas, parques y canchas.
- `emblemas.py` y `emb_build.py`: edificios emblemáticos (catedral, palacio de gobierno, estadio, estadio de cuarentena, etc.).
- `escaleras_mano`/`caminar.py`: prueba de que todo se puede recorrer; `validar_nbt.py`: bloques válidos.
- `schemio.py`, `nbtio.py`, `juntar*.py`: lectura y escritura de `.schem`/`.nbt`.
- Vistas: `vista*.py`, `alzado*.py`, `hoja.py`.

Ojo: tienen rutas fijas de la máquina donde se hicieron (`/home/claude/...`); hay que ajustarlas antes de correrlos.
Reglas del usuario que respetan: llegada de escaleras siempre en escalón (nunca bloque completo), sin puertas metálicas de Macaw, sin puertas contra muebles, burós nunca en muros, camas variadas, sin bloques con gravedad, sin cabezas de jugador.
El estadio grande descargado (Planet Minecraft) NO va en el repositorio: es solo para el servidor privado del usuario.
