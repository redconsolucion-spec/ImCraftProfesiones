# Herramientas (`tools/`)

Una línea por script, sacada de su descripción inicial. Casi todo es Python 3 y se corre desde la raíz del repo (`python3 tools/<script>.py`). Para dibujar usan Pillow (`pip install pillow --break-system-packages`).

## Reglas
- Lo que genera recursos del mod (modelos, recetas, texturas) escribe en `src/main/resources/...`: **no correrlo sin permiso**; antes se manda vista previa.
- Los generadores son la fuente de verdad: si cambias un recurso a mano, la próxima corrida lo pisa. Cambia el script.
- `ids_juego.txt` e `ids_extra.txt` son exportes de IDs del juego (`/profesion exportar` y `inspect_mods.yml`).

## Scripts
| Script | Qué hace |
|---|---|
| `misiones.py` | Misiones de FTB Quests (5.20): escribe `modpack/config/ftbquests/quests/` (SNBT) y `modpack/ftbquests_misiones.zip`. «Primeros pasos» (guía con premios chicos) y «Tus oficios» (llaves por nivel con la etiqueta `imcraft_<habilidad>_<n>`; lo duro sale de `server/Requisitos.java`, lo suave del diccionario `SUAVE`). Ids fijos por hash: regenerar no borra el progreso. |
| `ambiente.py` | Bloques de ambientación (3.4.0): decoración para casas especiales, túneles y el edificio de bandidos. |
| `amueblar.py` | Amuebla una casa importada (tools/importar.py) que venía vacía: busca los cuartos, pone puertas en los |
| `armas_recursos.py` | Recursos de las armas nuevas (4.24) y de arcos/ballestas/flechas/escudos (5.0): modelos provisionales (texturas vanilla y modelos de moldes/piezas existentes), recetas de moldes e idiomas. |
| `enlatar_recursos.py` | Recursos de enlatar (5.8): modelos provisionales vanilla con un modelo por estado de la lata/frasco (abollada, abombada o tapa botada, oxidada; propiedad `imcraftprof:estado_lata`), recetas (frasco, abrelatas, molde de latas, enlatar, abrir) e idiomas. |
| `compostera_recursos.py` | Recursos de la compostera (5.9): blockstate por nivel con modelos del compostador vanilla (provisional), receta, botín, compostador vanilla desactivado (receta y botín → tablones), etiqueta de hacha e idiomas. |
| `molino_recursos.py` | Recursos del molino y la composta (5.10): molino con modelo/ventana/botín de la mesa de trabajo (provisional), 3 mejoras con modelos y siluetas de mejoras existentes, composta (ícono vanilla), recetas (molino, mejoras, moler), recetas vanilla de polvo de hueso desactivadas, etiqueta de hacha e idiomas. |
| `autos_recursos.py` | Recursos de los refuerzos de autos y chasis: íconos, recetas con cantidades, revistas «Reforzando tu nave», |
| `barricadas.py` | Barricadas del cerco y láminas para techos: texturas (dibujadas aquí), modelos, estados, botín, recetas, |
| `barricadas_preview.py` | Imágenes de las barricadas, láminas y tramos del cerco (usa el render de muebles3d). |
| `biomas.py` | Paquete de biomas limitados: nevado (taiga nevada, llanura nevada), templado (planicie, girasoles, bosque, abedules) |
| `botin.py` | Tablas de botín propias de cada edificio (solo objetos vanilla; los de otros mods se agregan en ModLoot.java). |
| `calles_vista.py` | Dibuja la vista previa que vuelca CallesVista.java (calles, caminos, puentes y edificios girados, vistos desde arriba). |
| `campo.py` | Estructuras del campo (fuera de las ciudades): ranchos, pueblitos, bases militares y puestos del cerco. |
| `carbonera_recursos.py` | Recursos de la carbonera (bloque con texturas de vanilla) y de la manguera. Uso: python3 tools/carbonera_recursos.py |
| `casas.py` | Las 20 casas no rectangulares (planos en tools/casas20/datos.py) como edificios de Lost Cities. |
| `catalogo.py` | Exporta todos los edificios de ImCraft como estructuras (.nbt) para el comando /imcraft catalogo. |
| `ciudad.py` | Edificios de ciudad (3.2.0): 15 construcciones de barrio mexicano. Solo los usa el estilo de ciudad normal. |
| `colores_bloques.py` | (sin descripción: ver el archivo) |
| `conocimiento_recursos.py` | Íconos de libritos DIY, casetes VHS y revistas nuevas de cada tema. Uso: python3 tools/conocimiento_recursos.py |
| `desguace_recursos.py` | Recursos del desguace: íconos y modelos de chatarra, alambre de cobre, desarmador, cizalla y soplete; recetas; idiomas. |
| `edificios.py` | Todos los edificios de ImCraft para Lost Cities. |
| `real3d_core.py` | Núcleo de los modelos 3D realistas con relieve (5.11): textura propia por modelo (veta, cepillado, bisel), uv explícitas, empacado y visor (`real3d_visor.html`). |
| `componentes3d.py` | Lote 1 de gráficos (5.11): mangos, cabezas, armas, tiro, piezas y todos los moldes (los viejos desde 5.12.1) en 3D realista. `vista salida.html` o `modelos` (escribe al mod; solo con permiso). |
| `herramientas_mango3d.py` | Herramientas armadas según su mango (5.12): pico, hacha, pala, azada y espada vanilla (madera, piedra/pedernal, hierro/acero, oro, diamante, netherita) × mango improvisado/tallado/forrado/hueso, y los modelos vanilla con overrides (`imcraftprof:mango`, `imcraftprof:cabeza`). `vista salida.html` o `modelos`. |
| `mochilas3d.py` | Propuesta de mochilas propias y retales (5.13) en 3D realista, sueltas y puestas en un personaje. Por ahora solo `vista salida.html`. |
| `almacen3d.py` | Almacenamiento propio (propuesta 5.14): 4 contenedores, terminal de acceso directo y la terminal pegada, en 3D realista; el visor lleva la maqueta usable de la ventana (`almacen_interfaz.html`). Por ahora solo `vista salida.html`. |
| `molino3d.py` | Molino (5.10) y sus mejoras en 3D realista (estados, mejoras puestas, objetos de mejora y su versión rota). `vista salida.html`. |
| `lotes234_3d.py` | Lotes 2-4 de gráficos (5.11): latas/frascos por grupo de comida, objetos de comida, rocas salinas, secadero, ahumador, compostera, mejoras realistas y rotas, ícono de peso. `vista salida.html` o `modelos` (escribe al mod: correrlo DESPUÉS de enlatar_recursos, compostera_recursos y mejoras3d, que escriben modelos provisionales de lo mismo). |
| `aceite3d.py` | Aceite y biodiésel (5.15.3a-b) en 3D realista: `mod` (botellas, garrafa de biodiésel, prensa de tornillo y su manivela, rueda hidráulica, molino de piedras, prensa eléctrica, reactor y decantador con sus partes que giran, depósito grande (cortado en dos modelos) y la manguera, recetas, etiqueta `aceites`, idiomas; texturas en `textures/item/ace3d/`). |
| `fuentes3d.py` | Fuentes de la 5.15.4-5 en 3D realista: `mod` (turbina de río con hélice, termopar, caldera de vapor apagada/encendida con volante, generador de biogás con volante, pinzas de batería y su cable rojo, blockstates, recetas, idiomas; texturas en `textures/item/fue3d/`). |
| `tubos3d.py` | Red de tubos (5.16.0-5.18) en 3D realista: `mod` (tubos de metal, vidrio y esmerilado como multipart brazo/tapa por cara y por suciedad, compresor de aire, fuelle de pedal, juntas, terminal de red, succionador (con la mochila puesta aparte), terminal de mano; blockstates, botín, recetas, etiquetas de pico/hacha e idiomas; texturas en `textures/item/tub3d/`). |
| `generador3d.py` | Generador armado (5.15.2) en 3D realista: `vista salida.html` (visor + maqueta de la ventana `generador_interfaz.html`) y `mod` (al mod: bastidor, piezas puestas, objetos, blockstate, recetas e idiomas; texturas en `textures/item/gen3d/`). |
| `energia3d.py` | Energía 5.15 en 3D realista: `modelos` (multímetro) y `mejoras` (5.15.1: anemómetro de poste y de mano, seguidor solar, aspas de fibra, freno de tormenta, volante de inercia, regulador; recetas e idiomas). Las funciones viejas de los bloques (panel, molino…) ya no están aquí, por eso `energia_recursos.py` no corre. |
| `energia_recursos.py` | Recursos de la energía casera: modelos de bloque (paleta), blockstates, objetos (piezas y kits en 3D desde `energia_piezas3d.py`), recetas, botín de bloques e idiomas. |
| `energia_piezas3d.py` | Modelos realistas (cajas) de las piezas y kits de energía; `vista` genera el visor 3D. |
| `especiales.py` | Casas especiales (3.3.0): 12 casas (4 por tipo de lugar) y el edificio tomado por bandidos. |
| `herramientas3d.py` | Herramientas (atizador, cepillo, cizalla, desarmador, soplete, aguja, hoja de sierra, quemador, agujas de máquina, boquilla y su montoncito) y tanques en 3D realista (paleta `textures/item/herr3d/paleta.png`). |
| `heridas_iconos.py` | Íconos realistas de las heridas para la silueta de «Mi personaje» (5.22.0): mordida, bala, fractura, laceración, quemadura, flecha, cortada, rasguño, golpe, venda y venda sucia (32×32, pintados a 4× con relieve). Escribe directo a `textures/gui/heridas/`. |
| `medicina3d.py` | Medicinas e instrumental médico en 3D realista y sus montoncitos (paleta `textures/item/med3d/paleta.png`). |
| `forja3d.py` | Piezas chicas en 3D (los moldes ya los hace `componentes3d.py`, 5.12.1) (cajas en píxeles, cubo 0..16) y sus montoncitos colocables (`models/item/monton/`). |
| `forja_recursos.py` | Recursos de la fragua y las mejoras: texturas y modelos de piezas, moldes, escoria y atizador; recetas de moldes, |
| `g3d_core.py` | Núcleo para ropa 3D estilo GeckoLib: cubos, pintado de texturas, empaquetado UV, |
| `gen_3d.py` | Genera la ropa 3D (GeckoLib) de ImCraft: modelos .geo.json + texturas limpia/sucia/rota, |
| `gen_citystyles.py` | Estilos de ciudad de Lost Cities y de Modern Tweaks con SOLO nuestros edificios. |
| `gui_mesas.py` | Fondos de las ventanas de las mesas (con la forma de cada mesa) y del horno de la fragua. |
| `importar.py` | Convierte una estructura guardada (.nbt de bloque de estructura) en edificio de Lost Cities. |
| `lcgen.py` | Generador de edificios para Lost Cities a partir de planos (tools/planos.py). |
| `lcpreview.py` | Vistas previas (isométrica + planos por piso) de los edificios generados por lcgen. |
| `medicinas.py` | Íconos, modelos, recetas e idiomas de las medicinas (data/Tratamientos.java). |
| `mejoras.py` | Íconos de las mejoras de las mesas (16x16). Cada mesa tiene 3 mejoras. |
| `mejoras3d.py` | Mejoras de las mesas en 3D: cajas en píxeles (cubo 0..16), frente hacia -z. |
| `metro.py` | Edificios de metrópoli (3.2.0, Parte 2): torres y edificios grandes. Solo los usa el estilo de metrópoli. |
| `moodles.py` | Íconos de los moodles (padecimientos en pantalla, como en Project Zomboid): 16x16, un ícono por tipo. |
| `muebles3d.py` | Muebles 3D propios de ImCraft: taquillas, cajas militares y de munición, anaquel metálico, cajas de cartón y |
| `outfits2.py` | Los 13 conjuntos restantes, armados con piezas reutilizables. |
| `planos.py` | Planos de los edificios propuestos para ImCraft (solo diseño, no se usan en el mod todavía). |
| `pueblo.py` | Edificios de pueblo (entrega 1 de 3.0.0): 15 construcciones rurales para el estilo de pueblo de Lost Cities. |
| `quimica_recursos.py` | Recursos de química casera: biodigestor, alambique (bloques con texturas de vanilla), etanol, ceniza, lejía, sebo, |
| `restos_texturas.py` | Texturas 16×16 de los «Restos» de la Promesa (4.21.5), una por tipo de objeto, con contorno automático. |
| `residencial.py` | Paquete 2: casas, departamentos y comercios de barrio. |

## Subcarpetas
- `autos_vista/` (ver `autos_vista/LEEME.md`)
- `casas20/`
- `edificios2/` (ver `edificios2/LEEME.md`)
- `iconos/`
- `mesas_vista/` (ver `mesas_vista/LEEME.md`)
- `proteccion_vista/` (ver `proteccion_vista/LEEME.md`)
- `prueba/`
- `ref/`
- `terreno/`
