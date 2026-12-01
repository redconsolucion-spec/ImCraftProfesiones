# ImCraft: estado del proyecto (para continuar en un chat nuevo)

Última actualización: 30-nov-2026. Versión del mod en `main`: **3.3.3**. Trabajo en curso en la rama **`plano-propio`** (4.0: ciudades propias, ver §6b; fase B hecha el 30-nov).

> **Para Claude en el chat nuevo:** lee este archivo completo antes de hacer nada. Aquí están las reglas de trabajo del usuario, lo hecho y lo pendiente.

---

## 1. Reglas de trabajo del usuario (respetarlas siempre)

- **No codear sin permiso.** Cuando el usuario dice "no codees" o "solo responde", solo se contesta. Se codea cuando aprueba ("dale", "ok", "sí", "avanza", "confío en lo que haces").
- **Confía en mis decisiones de diseño** ("lo dejo en tus manos"), pero hay que presentar planes antes de proyectos grandes.
- **NO probar en el servidor de prueba (workflow `prueba.yml`).** Tarda demasiado. Se revisa con vistas previas (`tools/lcpreview.py`) y el usuario prueba en el juego.
- **Google Cloud: olvidarlo** hasta que se compre la VM ("Lo de cloud olvídalo, eso hasta que se compre la vm").
- Idioma: español de México. Respuestas cortas y claras.
- Honestidad: si algo dicho de memoria no es seguro, verificarlo o decirlo.
- Descarga del mod para el usuario: GitHub → Actions → la última ejecución de "Compilar mod" → sección Artifacts → `imcraftprof-jar`. Para compilar sin push: `gh workflow run build.yml --ref main`.

## 2. Decisiones tomadas

- **El mod carga sin Lost Cities** (30-nov): los eventos de `Variety`/`CitySizes` pasan por `LostCitiesEventos` y los mixins de Lost Cities solo se aplican si está (`mixin/ImcraftMixinPlugin`). Para las ciudades propias hay que quitar del modpack Lost Cities, Modern Tweaks y RoadWeaver (hace sus propios caminos).
- Plataforma: **Forge 1.20.1 (47.4.28)**. Se evaluó migrar a NeoForge 1.21.1 o Fabric: **no conviene**. Vehicle Restored solo existe en 1.20.1, y TaCZ y Lost Cities tienen ports no oficiales en otras versiones. Si algún día se migra, que sea a NeoForge 1.21.1 y con el proyecto terminado.
- Filosofía: inspirado en Project Zomboid pero "más que PZ" ("me gusta fluir"). Realista: usar todos los ítems de Minecraft (diamante y netherita incluidos) con sentido.
- Edificios: se amueblan **al generarse** (no amueblado automático después).
- **Solo edificios ImCraft** en las ciudades, amueblados desde el plano. Se quitará el amueblado automático (`InteriorDecorator`) y la opción "solo ImCraft" pasa a ser lo normal.
- **Todo atado a los cortes** de luz y agua (ver §5). La salida es el generador de Refurbished.
- Bloques propios: **gabinete de herramientas** y **caja de herramientas** (armero y vitrinas ya los trae TaCZ; la `tool_box` de Let's Do no guarda cosas).
- Mundo: terreno **completamente plano** con cuevas; conserva la profundidad. Va **dentro del jar** como paquete integrado `src/main/resources/terreno` (se registra en `CityPack`, opción `terreno_plano`; aplica a mundos nuevos). Desde el 30-nov (rama `plano-propio`): `offset` constante (−0.50375 + 0.03, sin `relieve_suave`) y `overworld/sloped_cheese` sin `base_3d_noise`. El generador ya no hace ríos ni mar: **los ríos y lagos los pone el mod** (`plano/Aguas`, ver §6b). La superficie queda entre y=67 y y=69 (por la interpolación); el agua se pone un bloque abajo del suelo que haya.

## 3. Dónde está cada cosa

- **Repo:** `redconsolucion-spec/ImCraftProfesiones` (rama `main`). Paquete Java `com.imcraft.profesiones`, modid `imcraftprof`.
- **Workflows:**
  - `build.yml` compila con cada push a main (también manual).
  - `prueba.yml` es el servidor de prueba: **no usar**, ver reglas.
  - `inspect.yml` sirve para inspecciones temporales: descarga jars y corre javap en Actions, porque desde el entorno local no se llega a CurseForge ni a Modrinth.
- **Usar `gh api` (REST)**: GraphQL da 403.
- **Generador de edificios** (Python, `tools/`):
  - `lcgen.py`: motor. Hace plano → rejilla 3D → partes de Lost Cities. También se encarga de muebles Refurbished, banqueta (`frame`), validación de blockstates y botín por mueble (y por tipo de cuarto: `"E@dormir"`).
  - `lcgen.Sanitizer`: reglas de acomodo que se aplican a todos los edificios (también a `casas.py` y `amueblar.py`): nada en 2 casillas frente a puertas ni en sus esquinas; frente de cada mueble libre; comedores silla-mesa-silla con espacio detrás (si no cabe, la fila de mesas se quita); mostradores pegados a la pared si detrás hay 1-2 casillas, o fila doble espalda con espalda si hay 3 o más. En `casas.py` las escaleras dejan un carril libre a un lado y llegada con salida.
  - `planos.py`: el DSL de planos (`room`, `door`, `f`, `fd`, `row`, `stair`, `gap`).
  - `edificios.py`: los 17 edificios de servicio (policía, hospitales, escuela, iglesia, etc.). `main` escribe `edificios.json` (tamaños) y actualiza los citystyles.
  - `residencial.py`: paquete 2, con 15 edificios (casas, departamentos, vecindad, tiendita, farmacia, panadería, fonda, papelería, lavandería, taller, bodega, banco, oficinas).
  - `importar.py`: convierte un `.nbt` de bloque de estructura en edificio de Lost Cities. Uso: `python3 importar.py ref/X.nbt clave "Nombre" [norte|sur|este|oeste] [factor]`. Registra el edificio en `importados.json`. Cambia los bloques de Copycats por bloques vanilla y la nieve por bloque de nieve o alfombra.
  - `casas.py`: las **20 casas no rectangulares** (planos de `casas20/datos.py`): muros por contorno, patios, cocheras, terrazas, chaflán, octágono y obra negra; puertas, ventanas, escaleras y muebles automáticos. Claves `casa01`…`casa20`.
  - `amueblar.py`: amuebla casas importadas (busca cuartos, pone puertas y muebles). `importar.py` lo usa por omisión (`--sin-muebles` para no).
  - `catalogo.py`: exporta todos los edificios a `data/imcraftprof/structures/catalogo/*.nbt` + `catalogo.json` para `/imcraft catalogo`. **Correrlo después de `edificios.py`.**
  - `gen_citystyles.py` escribe los citystyles (común de LC y de LCMT, y el borde) **solo con edificios ImCraft**. Ya no necesita los archivos de `/home/claude/ref`. `lcpreview.py` hace las vistas previas (iso y planta por nivel). `botin.py` genera las tablas de botín.
  - `casas20/`: datos y renderizador de los 20 planos de casas no rectangulares (ver §6).
- **Java clave** (`src/main/java/com/imcraft/profesiones/`):
  - `world/BuildingOrienter.java`: gira los edificios hacia la calle. Tiene `settled()` y `key()`.
  - `world/VehicleSpawner.java`: vehículos abandonados (ver §4).
  - `world/WorldServices.java`: corte de agua y luz por día.
  - `world/SpawnManager.java`: aparecer en el lugar de trabajo.
  - `world/CityPack.java`: paquete integrado `ciudades`, que sobreescribe los citystyles de LC y de LCMT.
  - `mixin/VrServerFieldsMixin.java`: arreglo de Vehicle Restored en servidor dedicado.
  - `config/KitConfig.java`: todos los ajustes.
  - `world/FurniturePlacer.java`: cambia los barriles marcadores (`imcraftprof:poner/<mod>/<bloque>/<tabla>`) por el mueble real y lo llena de botín (casilleros, cajas fuertes, vitrinas de TaCZ, refris de pfm/cfm, bomba de gasolina con poca gasolina).
  - `world/ServiceBlocker.java`: cortes de luz y agua para los muebles de otros mods (listas `corte_luz_bloques`, `corte_agua_bloques`, `corte_radio_generador` en la config).
  - `world/CatalogCommand.java`: `/imcraft catalogo` (permiso 2).
  - `block/`: gabinete de herramientas y caja de herramientas (contenedores con botín).
  - `block/mueble/` + `client/mueble/`: muebles 3D propios (taquilla militar y de personal, caja militar y de munición con puerta/tapa animada por GeckoLib; anaquel metálico, cajas de cartón y librero que cambian de modelo según lo que tienen: vacío/algo/lleno). El librero solo acepta libros y revistas. Los modelos, texturas e imágenes salen de `tools/muebles3d.py` (`--imagenes DIR`). Si una puerta o tapa abre al revés: `GECKO_SIGN_Y` / `GECKO_SIGN_X` en ese archivo.
- **Lienzo de diseño con los 20 planos:** https://claude.ai/artifact/C9U9ZnYS8LPb94i3qVXPWW
- **IDs del modpack:** el usuario exporta `imcraftprof_ids.txt`; pedirlo si hace falta.

## 4. Lo hecho recientemente

- **2.14.0 (27-nov):**
  - Mods nuevos de muebles y seguridad integrados al generador. Cada edificio usa una "marca" de muebles fija (Refurbished, Paladin's o CFM/Nosiphus; `style["marca"]` la fuerza).
  - Casilleros de Assorted Storage, cajas fuertes de Steelhold (armerías), vitrinas de armas de TaCZ y bomba de gasolina de Vehicle Restored, colocados por `FurniturePlacer`.
  - Cortes de luz y agua para todos los mods (`ServiceBlocker`); lámparas de techo de Refurbished en todos los edificios (se apagan con el corte; ojo: sin luz los interiores quedan oscuros y pueden salir monstruos).
  - Bloques propios: `gabinete_herramientas` y `caja_herramientas` (talleres, cocheras, bomberos).
  - **Solo edificios ImCraft** en las ciudades (también en el borde). Se quitó `InteriorDecorator` y su comando `/profesion interiores`.
  - **20 casas no rectangulares** (`casa01`…`casa20`) y **casa moderna amueblada**.
  - **`/imcraft catalogo`**: pone los 53 edificios en filas, uno de cada uno, con letrero (para mundo plano).
- **2.13.0, paquete 2:** 15 edificios residenciales y comerciales amueblados, con botín por tipo de cuarto. Están integrados al citystyle y a `edificios.json`.
- **Vehículos abandonados** (`VehicleSpawner`): Vehicle Restored no genera vehículos de forma natural, así que el mod los pone en chunks nuevos:
  - en calles, más o menos 18 % de los tramos;
  - en edificios: gasolinera, súper (carritos), taller (a veces sin motor), cochera, granja (tractor), retén (todoterreno), policía, bomberos, hospital, motel y escuela;
  - en el campo, de forma rara.
  Salen con poca gasolina, golpeados, de color gastado y sin llave. Usan las marcas de concreto amarillo de las cocheras. Los ajustes son `vehiculos_abandonados`, `vehiculos_probabilidad_calle` y `vehiculos_probabilidad_campo`.
- **Vehículos sólidos (30-nov, 4.0.0, falta probar):** `VehicleEntity` de Vehicle Restored no sobrescribe `Entity.canBeCollidedWith` (revisado con javap en `inspect.yml`, trabajo `vehiculos`), así que todo los atravesaba. `mixin/VrColisionMixin` (`@Pseudo`, solo con `vehicle_restored`) lo pone en true, como las lanchas: no se atraviesan, se puede subir al techo, sirven de barricada contra zombies y chocan entre sí. En el jar queda como `m_5829_` (`build.yml` lo imprime). Limitación: la caja de choque es un cuadro que no gira con el auto. Probar: caminar contra un auto, subirse, que un zombie no lo cruce, manejarlo contra otro y bajarse.
- **Arreglo de Vehicle Restored 2.0 en servidor dedicado:** el servidor tronaba con `NoSuchFieldError frontWheelRotation`, porque el mod usa campos `@OnlyIn(CLIENT)` en el servidor. Ahora un mixin solo de servidor redirige esas lecturas y escrituras. Se probó una vez y funcionó.
- **Casa moderna importada** (`casa_moderna`, 3×3 chunks) del `.nbt` que mandó el usuario; desde 2.14.0 ya trae puertas y muebles.
- Antes de eso:
  - edificios orientados a la calle con banqueta (2 bloques al frente, 1 a los lados);
  - el terreno;
  - HUD con día y hora; estadísticas al morir;
  - cortes de servicios;
  - aparecer en el lugar de trabajo;
  - 17 edificios de servicio.

## 5. Mods nuevos, cortes y botín (hecho en 2.14.0; falta probar en el juego)

**Mods agregados** (ya en `imcraftprof_ids.txt`): Paladin's Furniture 1.5.0 (`pfm`), [Let's Do] Furniture 1.0.4 (`furniture`), CFM Legacy + Nosiphus 2026.11.25 (`cfm`, `nfm`), Assorted Storage 10.0.3 + Assorted Lib, Steelhold 1.2.3, Locks 1.8.2, Engineer's Decor 1.3.31. Se revisaron con `inspect.yml` (baja jars de Modrinth/CurseMaven y analiza clases y blockstates; el artifact no se puede bajar aquí, se leen los logs con `gh run view --log`).

**Cortes (sin mixins):** cancelar `PlayerInteractEvent.RightClickBlock` en una lista configurable de bloques cuando hay corte y no hay generador de Refurbished encendido cerca.
- Luz: bomba `vehicle_restored:gas_pump`; estufas, hornos, microondas, tostadores (pfm, nfm); licuadora, lavaplatos, lavadora, TV, compu, impresora, estéreo (nfm); apagadores y regadera (`pfm:light_switch`, `basic_shower_handle`); lámparas con `lit` (Let's Do `lamp_*`, `pfm:simple_light`).
- Agua: lavabos, fregaderos, llaves, tinas, regaderas, escusados (pfm, nfm, cfm).
- Refris y congeladores: se siguen abriendo (como PZ).
- Refurbished ya estaba atado (`WorldServices`, por reflexión a su Config).
- No se pueden apagar: luces de Engineer's Decor (sin `lit`). En nuestros edificios usar luces de Refurbished.
- Horno eléctrico y congelador de Engineer's piden FE; nada lo genera: no funcionan.

**Bomba de gasolina:** 2 de alto (`top=false` es el tanque `GasPumpTankTileEntity` con FluidTank de fuelium; `top=true` lleva la manguera). Llenarla poco al generar (NBT probable `FluidName`/`Amount`, confirmar en juego).

**Botín:**
- Aceptan LootTable (RandomizableContainer): Let's Do `*_cabinet`, `coffer`; `pfm:*_fridge`; Refurbished; CFM/Nosiphus (`BasicLootBlockEntity`, casi seguro).
- No aceptan: Assorted Storage (`locker`, `glass_cabinet`, `wood_cabinet`, safes), Steelhold (safes), TaCZ (`gun_display_case`, pegboards), pfm freezer/horno/microondas. Se resolvió con los barriles marcadores de `FurniturePlacer` (llena por IItemHandler, Container o `setItem` de TaCZ).
- Locks Reforged solo mete ganzúas/candados en `minecraft:chests/` por defecto: agregar nuestras tablas en su config.

**Detalles:** `furniture:tool_box` no es contenedor (abre mesa de herrería). Cajas de Steelhold son FallingBlock (necesitan piso) y salen sin dueño (ver en juego si abren sin llave). `vehicle_restored:military_crate` trae un vehículo adentro: para bases militares. Assorted `locker` tiene `half` (se apila).

**Orientación ("facing") supuesta, por confirmar en el juego** (en `lcgen.BACK_FACING`): espalda = `refurbished_furniture`, `cfm`, `nfm`, `vehicle_restored`; frente = `pfm`, `furniture`, `assortedstorage`, `steelhold`, `tacz`. Si algún mueble sale volteado, se cambia ahí y se regenera.

**Para probar en el juego:** que los barriles se cambien por los muebles (log `imcraftprof/muebles`), que la bomba tenga poca gasolina, que las vitrinas de TaCZ reciban armas (si no, sale un aviso en el log), que las cajas de Steelhold se abran sin llave, y la orientación de cada mod.

**Importante:** los edificios usan bloques de pfm, cfm, nfm, Assorted Storage, Steelhold y TaCZ. Si se quita uno de esos mods del modpack, Lost Cities puede fallar al generar.

## 6. 20 casas no rectangulares (hechas en 2.14.0)

- Planos en el lienzo (§3) y en `tools/casas20/datos.py`; el edificio lo arma `tools/casas.py`.
- Vistas previas: `PREVIEW_OUT=... python3 tools/lcpreview.py casa07`. Revisadas a ojo: casa04, 07, 12, 18, 19.
- Si el usuario cambia algún plano: editar `datos.py` y correr `edificios.py`, `gen_citystyles.py` y `catalogo.py`.
- **Sugerencias de casas descargables** (Planet Minecraft, Abfielder, Minecraft-Schematics): ya se le pasaron al usuario. Para usarlas hay que agregar a `importar.py` los formatos `.litematic` y `.schem` (ahora solo lee `.nbt`), y el `.schematic` viejo con tabla de IDs heredados. Ojo con las licencias si el modpack se publica.

## 6b. Generación propia de ciudades (4.0, en curso; reemplaza a Lost Cities)

Plan aprobado por fases (A plano, B calles y edificios, C reparto por tipo, D carreteras con retén/aeropuerto, E quitar Lost Cities). Referencia: el mapa de Project Zomboid (Knox Country), pero con acomodo distinto en cada semilla.

- **Fase A (hecha y compilada):**
  - `world/plano/` es Java puro (sin Minecraft): `Plano` (lugares, red de caminos, índice por chunk), `Traza` (rejilla irregular de manzanas de 2–3 chunks, orilla irregular, anillos plaza/centro/comercio/modernas/sencillas/orilla, lotes que siempre dan a la calle; pueblo lineal y caserío = calle larga) y `Nombres` (nombres estilo Knox Country: Oak Grove, Mount Greendale, Stanton Bay).
  - Lugares por defecto: 1 metrópoli (lejos del centro), 2 ciudades, 1 suburbio, 3 pueblos, 1 pueblo lineal, 2 caseríos, en un mapa de 6000 bloques de lado, con al menos 700 bloques entre orillas y sin caer sobre agua.
  - Red: árbol mínimo = carreteras (11 de ancho), vecindad relativa = caminos (6 de ancho); cada lugar mayor con 2 o más conexiones, curvas por desplazamiento de puntos medios + Chaikin, sin pisar otros lugares; 2 salidas al cerco (retenes, fase D).
  - Se guarda solo `generacion` y `plano_lugares` en `imcraftprof_mapa`; el resto se recalcula igual (probado).
  - `PlanoMundo` (lado Minecraft) y `LostCitiesCompat` responden con el plano cuando el mundo es "propia", así `Zones`, `CityNames`, avisos, botín, zombies, vehículos, árboles y spawns funcionan sin cambios. `BuildingOrienter` se salta en mundos propios.
  - Config: `generacion_ciudades` ("auto" = propia si no está Lost Cities; "propia"; "lostcities"), `plano_lado`, `plano_separacion`, `plano_metropolis`, `plano_ciudades`, `plano_suburbios`, `plano_pueblos`, `plano_pueblos_lineales`, `plano_caserios`, `plano_salidas`. Para "propia" hay que quitar Lost Cities del modpack.
  - Vista previa: `javac -d /tmp/pv src/main/java/com/imcraft/profesiones/world/plano/*.java tools/PlanoVista.java` y `java -cp /tmp/pv PlanoVista <semilla> salida.png [lado] [id para zoom]`.
  - Revisado con 200 semillas: separación mínima cumplida, nada desconectado, 0 lotes sin calle, ≤0.2 s por mapa.
- **Estructuras nuevas en el repositorio (30-nov-2026):** `structures/catalogo` (116, interiores rehechos: cascarón original + interior nuevo, fachadas con relieve, vallas, camas variadas, escaleras con llegada en escalón), `structures/emblematicos` (16: catedral 48×48, centro comercial 48×48, cine 32×16, estación de tren 64×32, estadio y estadio_cuarentena 64×64, glorieta 32×32, hotel de lujo 32×32, mercado 48×32, museo 48×32, palacio de gobierno 48×32, palacio municipal 32×16, parroquia 32×32, teatro 32×48, terminal de autobuses 48×32, torre mirador 32×32) y `structures/espacio_publico` (8: canchas, parques, plaza con kiosco, plazuela con fuente, zócalo 48×48). Todo mide múltiplos de 16. Los scripts que los generaron están en `tools/edificios2/` (ver su LEEME).
  - Catálogo por tamaño: 90 de 16×16, 16 de 32×16, 1 de 16×32, 8 de 32×32, 1 de 48×48. Los de 64×64 (estadios) y 64×32 (estación) necesitan lotes especiales de 4×4 y 4×2 chunks (la traza hoy llega a 3×3: hay que juntar manzanas en la fase C).
- **Forma de las ciudades (acordado con el usuario, 30-nov):** simular una ciudad real, de forma irregular (no circular ni cuadrada) y con capas de adentro hacia afuera: plaza/centro → comercio → modernas → sencillas. La rejilla se suelta hacia afuera y **no termina en una calle que rodee todo**. Afuera queda una **orilla difuminada**: casas sueltas o en grupitos de 2–4 sobre veredas de terracería que salen de las calles sin salida y de las carreteras, cada vez más espaciadas, hasta el campo. Hay un grupito con tiendita al final de la vereda más larga.
- **Fase B (hecha y compilada en Actions el 30-nov; falta probar en el juego):**
  - `Traza`: lóbulos en la orilla; fronteras de capa con ruido; manzanas completas hasta 0.72 de la orilla y salteadas hasta 1.12 (siempre conectadas); baldíos (`PATIO`) en la zona suelta; se quitan las calles de la orilla que ningún lote usa. `difusa()` corre después de las carreteras: veredas (`Plano.veredas`, ancho 4, `Asentamiento.salidasVereda` abre la banqueta), casas junto a carreteras, casas del otro lado de las calles del borde y el grupito. Anillo nuevo `DISPERSA`. `alcance()` incluye las veredas (`largoVeredas()` = 40 + 6·radio, máx. 200).
  - Caminos: si una ruta cruza más de 128 bloques de agua seguidos, se busca otra. Ojo: `PlanoMundo.get` ahora usa la misma prueba de agua al reabrir el mundo, para que carreteras y casas sueltas salgan iguales.
  - `plano/Calles` (pieza por bloque de calles y avenidas: 3 banqueta + 10 asfalto + 3; avenida con camellón en ciudad/metrópoli; cebras; semáforos en amarillo intermitente donde hay avenida; altos), `plano/Caminos` (carretera 11, camino 6 de asfalto viejo, vereda de terracería; `Perfil` de puentes: tablero a mar+4, rampa 1:2, pilares cada 12, barandal) y `plano/Reparto` (edificio por lote: grupo por anillo/tipo, el que llene ≥50 %, sin repetir al vecino, los de ≥32×32 una vez por lugar; si nada llena, se parte en lotes de 1 chunk; plazas con zócalo, kiosco o plazuela). **Todos los `.nbt` del catálogo tienen el frente al norte** (convención de `tools/edificios2`; se revisó con las vallas), se giran `rot` cuartos en sentido horario.
  - `world/CiudadPlacer` (por chunk al cargarse, 4 ms por tick, un edificio por tick; guarda lo hecho en `imcraftprof_ciudades`): calles al nivel del lugar (mediana del generador en el centro), caminos al nivel del terreno, puentes y edificios cuando todos sus chunks están cargados. La capa `sotano` del `.nbt` queda a la altura de la calle. Las casas sueltas van a la altura de su terreno y llevan una entrada de terracería a su camino. El agua dentro de los lugares se rellena.
  - `world/BloquesCalle`: bloques de Saros (`saros_road_blocks_mod:asphalt` con `texture_variant`, `sidewalk` con `variant` 8 de media altura, `street_light_pole`/`street_light`; `saros_road_signs_mod:pfosten_unten`, `pfosten`, `trafficlight` `light_state=flashing_yellow`). **Saros no está en `tools/ids_juego.txt`**: hay que pedir al usuario un export nuevo. Si un bloque o valor no existe, se usa uno vanilla y sale un aviso en el log (`imcraftprof/calles`). El alto prueba `stop`, `schild_stop`, `stopschild` y `schild_206`; si no hay ninguno, no se pone.
  - Tipo del chunk: `imcraftprof:<clave>` (en los de varios chunks, `<clave><x><z>`). `BuildingOrienter.settled` en mundo propio = `CiudadPlacer.listo` (vehículos y limpieza de árboles esperan). `limpiar_arboles_ciudad` también aplica aquí: en true `TreeCleaner` limpia toda la zona del lugar (patios incluidos); en false solo se quitan los árboles que estorban.
  - Vistas previas: `javac -d /tmp/pv src/main/java/com/imcraft/profesiones/world/plano/*.java tools/CallesVista.java` y `java -cp /tmp/pv CallesVista <semilla> src/main/resources/data/imcraftprof/catalogo.json vista.json <id> [rio]`, luego `python3 tools/calles_vista.py vista.json salida.png [escala] [--sin-limpiar] [--recorte=x,z,w,h]` (necesita nbtlib y Pillow). `PlanoVista` también dibuja las veredas.
  - Revisado con 100 semillas: 0 lugares desconectados; lotes de la rejilla, todos con calle; ≈0.1 % de casas sueltas con la entrada a 11–14 bloques del camino. El plano tarda hasta 0.5 s (antes 0.2 s).
  - **Para probar en el juego:** terreno plano y cuevas, ríos y lagos sin fugas de agua a cuevas, puentes de carretera y del cerco, que los nombres de Saros existan (revisar el log), la altura de banquetas y faroles, la orientación de semáforos, altos y faroles, los puentes, que los edificios queden a nivel y mirando a la calle, que los vehículos de calle no salgan antes de pintar, y comparar `limpiar_arboles_ciudad` en true y en false.
  - **Ríos y lagos del mod (30-nov):** `plano/Aguas`, con 3 ríos de orilla a orilla del mapa (salen 160 bloques afuera del cerco; 7–18 de ancho, 2–5 de hondo; esquivan el núcleo de los lugares y no corren pegados a otro río) y 4 lagos (radio 30–75, hondo 4–7). Se calculan después de ubicar los lugares y antes de la traza, con sorteo propio. `Plano.agua(x,z)` lo usan las casas sueltas, las veredas y las carreteras (que buscan otra ruta si cruzarían más de 128 bloques de agua). Config: `plano_rios`, `plano_lagos` (solo con `terreno_plano`); se guardan en `imcraftprof_mapa` (`plano_rios`, `plano_lagos`); en 0, se usa la prueba de agua del generador como antes. `CiudadPlacer.asegurarAgua` excava por chunk (una vez, conjunto `agua` en `imcraftprof_ciudades`) antes que calles, caminos, cerco (`CampoPlacer`), plantillas del campo y vehículos: agua de fuente, fondo de arena, grava o arcilla, cuevas tapadas abajo y en 2 bloques de orilla. `FencePlanner.water` usa el agua del plano (`planoAgua`); el puente del cerco y el de las carreteras quedan un bloque arriba del agua (al ras de la orilla). Revisado con 100 semillas: 0 celdas de lugar con agua, 0 puentes de más de 128. Falta: bioma de río (sin calamares ni peces de río).
  - **Altura única del plano (30-nov, versión 4.0.0):** con terreno plano, `CiudadPlacer.alturaPlano` toma la altura más común de 49 puntos del mapa (según el generador) y la usan calles, lotes, casas sueltas, carreteras y agua. Antes se medía por chunk o en el centro del lugar, y una cueva grande la bajaba: la carretera de la captura del usuario se fue al fondo. Si el terreno no es plano, cada chunk usa su propio suelo (`sueloChunk`). Calles y lotes sobre una cueva se rellenan hasta 24 bloques hacia abajo.
  - **Carreteras parejas (30-nov):** la altura de referencia es la del plano (antes, la mediana del chunk). Hoyos de hasta 3 bloques se rellenan y lo que sobresale se recorta. Grutas más hondas se cruzan como puente: tablero a la altura del camino, pilares de piedra en cuadrícula fija cada 6 en x y z (parejos aunque el camino dé vuelta; sobre agua cada 8) hasta el fondo, y barandal. Las veredas cruzan con un puentecito de tablones. El usuario vio que el terreno aún tiene relieve: falta saber si son entradas de cuevas y cañones (carvers de los biomas) u otra cosa.
  - Pendiente de fase B/C: emblemáticos y estadios (lotes de 4×4), reparto por tipo con casas especiales (`esp_*` no se reparten todavía), letreros con el nombre del lugar.

## 7. Pendientes (en orden aproximado)

- **2.14.1–2.14.2 (falta probar):** 2.14.2 quita hojas flotantes sin tronco a 6 pasos (también en parques); 2.14.3–2.14.4 quita hongos gigantes en toda la ciudad (2.14.4: borra todo bloque de hongo del chunk; antes quedaban anillos del sombrero). Ojo: en la foto del usuario la ciudad es casi toda parques con estanque (Lost Cities pone pocos edificios): falta perfil propio con más probabilidad de edificio.
   autos ya no salen en azoteas (solo a nivel de la calle vecina; marcas amarillas solo cerca de ese nivel, así la H del helipuerto no cuenta). `TreeCleaner` quita árboles naturales en calles y lotes de ciudad (salta parques = >25% pasto; solo tronco natural sobre tierra con hojas no persistentes); opción `limpiar_arboles_ciudad`.
- **3.3.3 (falta probar):** coordenadas de `/imcraft buscar` y `/imcraft mapa` se pulsan y llevan directo (`SpawnCommands.teleportLink`: `/spreadplayers x z 0 1 false @s`, que deja al jugador sobre el suelo aunque el chunk no esté generado; requiere OP).
- **3.3.2 (falta probar):** los barriles marcadores se quedaban como barriles en edificios girados (prueba: `esp_hospital`; en el log sí había "Muebles colocados" en los no girados). Causa: Lost Cities pone el botín con `GlobalTodo` unos ticks después; `BuildingOrienter` giraba antes y movía los barriles sin marca (también se perdía el botín de cofres normales). Ahora el giro espera a que no haya pendientes de Lost Cities en sus chunks (`LostCitiesCompat.pendingTodo`, reflexión sobre el mapa de `GlobalTodo`; hasta 300 intentos y luego gira igual). Recetas `estanteria_libros` y `caja_militar` usaban `"item": "#minecraft:planks"` (error al cargar); ahora `"tag"`. Mundos ya creados: los edificios girados antes se quedan con barriles.
- **3.3.1 (falta probar):** 50 bloques de decoración no existían en el juego (44 de ZCraft: el mod solo registra lo que trae en su `block_list.txt`, no todos sus modelos; 6 de Doomsday mal escritos). Cambiados por bloques reales. Nuevo `tools/ids_juego.txt` (exportado del juego) y `check_block()` en lcgen: el generador truena si un marcador usa un bloque que el mod no registra. Casas especiales agregadas al catálogo (`/imcraft catalogo`). Las casas ya generadas en 3.3.0 se quedan sin esa decoración.
- **3.3.0 (falta probar):** casas especiales (solo mundo, `tools/especiales.py`): pueblo (rancho del narco 2x1 con túnel y bodega escondida, curandera, boticario con trastienda bajo tierra, cazador), ciudad (prepper con búnker bajo el clóset, casa barricada con escondite, veterano, policía, edificio tomado por bandidos 2x2 de 4 pisos con sótano y túnel), metrópoli (laboratorio en sótano, nido de francotirador, torre con penthouse, hospital improvisado). Decoración de mods con marcadores (FurniturePlacer: si falta el mod y no hay botín, se quita el barril): Doomsday Decoration, ZCraft, Horror Elements, The Last Day. Túnel: `tunnel()` rellena el cuarto 'Cueva' de tierra menos el camino, techo bajo, ademes, focos y rieles. 6 bloques propios (`tools/ambiente.py` + `block/ambiente/DecorBlock`): fajos de billetes, altar con flores, hierbas colgando, vitrina de medallas, esposas, escudo antimotín. Paquete `sin_horror` (config `horror_solo_decoracion`): estructuras de Horror Elements con espaciado 4096 y sus 5 rasgos con count 0. Pesos: especiales de ciudad 0.012 en la común, de pueblo 0.012 (narco 0.015 en multi), de metrópoli 0.02 (bandidos 0.03 en multi de metrópoli).
- **3.2.2:** se quitaron los archivos de los 44 bloques de ambientación de prueba (`tools/ambiente.py`) que se colaron en un commit sin registrar los bloques (rompían la etiqueta mineable/axe y daban errores de botín). `tools/ambiente.py` se queda como borrador: el usuario prefiere mods de decoración (Doomsday Decoration, Horror Elements, Supplementaries, The Last Day, ZCraft) y solo haremos bloques propios para lo que no cubran.
- **3.2.1:** escritorios sin computadora (oficina, clínico, especial) ahora tienen botín de oficina: cajonera, caja de cartón con papeles encima o gabinete, al azar por posición (`f_DD` en lcgen).
- **3.2.0 (falta probar):** 30 edificios nuevos. Ciudad (`tools/ciudad.py`, factor 0.06 en la lista común): dúplex, esquina con cochera, estética, consultorio, ropa, zapatería, taquería, pollería, ciber, refaccionaria, abarrotes (negocio abajo + casa arriba), gimnasio, correos, lavado de autos, guardería. Metrópoli (`tools/metro.py`, solo estilo metrópoli): torre de oficinas 12 pisos, rascacielos 20, hotel 10, departamentos altos 10, obra negra 8, gobierno 5, banco con bóveda, radio/TV con antena, estacionamiento 6, restaurantes+oficinas 8, consultorios 6, entrada del metro con andén en sótano; grandes: tienda departamental (2x1, 3 pisos), centro comercial (2x2), universidad (2x1, 4 pisos). Estilo de metrópoli `maxfloors` 22 y perfil `BUILDING_MAXFLOORS` ≥ 22.
- **3.1.2 (falta probar):** búsqueda de ciudades del mapa rápida (`LostCitiesCompat.isCity` sin calcular ciudad dueña; antes se cortaba a los 60 s con 7 de 10) y tope de 120 s. Inicio: mitad pueblos y mitad ciudades (2 + 2). Nombres sin "Ciudad Ciudad" (`Place.label()`).
- **3.1.1 (falta probar):** tamaños por sorteo fijo (`CitySizes.radius` + mixin en `City.getCityRadius`): 40% pueblos (radio 110–150), 40% ciudades (165–235), 20% metrópolis (245–288); config `tamanos_por_sorteo`, `pueblo_porcentaje`, `metropoli_porcentaje`. El mapa cuenta solo ciudades/metrópolis para `mapa_ciudades` (ahora 10) y anota los pueblos aparte. Inicio: 4 opciones (`ciudades_inicio`), ciudades o pueblos (sin metrópolis). Migración de ajustes v4 (7→10 ciudades, 3→4 opciones si tenían los valores viejos).
- **3.1.0 (falta probar):** azoteas vivas en todos los edificios de techo plano sin plano de azotea (`Builder.roof_details` en lcgen; estilo `azotea_viva` para apagarlo): tinacos negros/blancos 2x2, tendedero con cadena y ropa (lana), antena (barrotes + pararrayos), tanque de gas (2 concreto blanco), macetas, cuarto de azotea en obra negra (azoteas ≥60 celdas, 30%) y varillas en las esquinas del pretil (35%). Sorteo fijo por edificio (crc32 de la clave), dentro del pretil y lejos de la escotilla. Pendiente para 3.1.x: los 15 edificios de ciudad (con imágenes antes).
- **3.0.2 (falta probar):** `preferslonely` 0.5 → 0 en todos los edificios (lcgen y casa_moderna importada). Con 0.5 cada vecino con edificio daba 50% de dejar el chunk vacío: pueblos y ciudades salían con muchos lotes de pasto. Ahora deberían salir llenos (pueblo 85%, ciudad 70%).
- **3.0.1 (falta probar):** pueblos más grandes y variados. Radio de ciudades 110–288 y pueblo < 160 (antes 64 y 112; migración de ajustes `version_ajustes` = 3 reescribe el archivo si tenía los valores viejos). Estilo de pueblo con `buildingchance` 0.85. Pesos de pueblo parejos (≤6%), edificios grandes con pesos parejos (granja ya no domina). Anti-repetición (`world/Variety` + `mixin/LostCitiesStyleMixin` sobre `CityStyle.getRandomBuilding`): sorteo propio por chunk y se vuelve a sortear si coincide con el de un vecino; en todas las ciudades; config `edificios_sin_repetir`. Pendiente: límite de edificios grandes por pueblo (los multiedificios los reparte `MultiChunk` de Lost Cities, sin revisar).
- **3.0.0 (falta probar):** 15 edificios de pueblo nuevos (`tools/pueblo.py`, mezcla colonial tipo pueblo mágico y rústico): casa colonial de 2 pisos con balcón, adobe con corral, una caída, casa del cura, troje, caballeriza, herrería, tortillería, carnicería, miscelánea, cantina, presidencia (2 pisos, balcón, bandera sin escudo), escuelita, centro de salud, mercado (2 chunks). Bloque nuevo `teja` (+ escalera y losa; receta 4 ladrillos → 2). Lista de pueblo rústica/colonial en `gen_citystyles.py` (PUEBLO). Ranchos: nueva opción `ranchos_probabilidad` 0.25 (reemplaza `campo_probabilidad` 0.55). Botín en contenedores chicos (<27) se llena al colocarlos con lo que quepa (adiós "over-fill"); cajas fuertes sin capacidad: se intenta escribir el inventario en su NBT. Pendiente: arcos coloniales; avisos "DUMMY block entity" (parecen de Lost Cities al dañar bloques con cofre pendiente; inofensivos).
- **2.21.0:** bases y ranchos nunca sobre agua: al planear se revisa el área con la densidad (≤10% agua, `WorldMap.wetShare`); al construir, el suelo se mide solo en lo seco, se rellena agua hasta 24 hondo, y si hay más de la mitad de agua se mueve a un lugar seco hasta 200 bloques (`dryNear` + `Data.move`). Solo se marca "generada" si de verdad se puso (o se descarta a propósito). Registro INFO de cada estructura puesta/movida/descartada. Cola de chunks: hasta 64 por tick o 4 ms (antes 6) y respaldo cada 5 s con lo planeado a 160 bloques de cada jugador.
- **2.20.2:** barra de OP también muestra el edificio del chunk (o calle/parque).
- **2.20.1 (probado: zona y estilo de pueblo bien):** Lost Cities solo da centro/radio (`getCityInfo`) si el chunk ES el centro, por eso zona/aviso/botín/zombies siempre daban "ciudad". Ahora `CitySizes.owner()` calcula la ciudad dueña de cada chunk (centro más cercano en proporción a su radio, ventana de ciudad_radio_max) y el estilo se pone POR CHUNK (mixin en `City.getCityStyle`) según el radio del dueño: una ciudad = un estilo, sin mezclas. Se quitó el enganche en `getCityStyleForCityCenter` (en modo ruido daba estilos al azar por chunk). Registro: "Perfil de Lost Cities del mundo: X (CITY_CHANCE …)" para confirmar modo por centros. Paquete `sin_aldeas` (config `quitar_aldeas`): vacía los tags `has_structure/village_*`.
- **2.20.0:** avisos al caminar (`server/ZoneNotifier`): título con el nombre al entrar a pueblo/ciudad/metrópoli (sin sonido), "Campo abierto" en la barra al salir, 2 s de estabilidad en orillas; metrópolis se guardan como descubiertas por jugador (`imcraftprof_metropolis` en PlayerPersisted). Nombres inventados por centro de Lost Cities (`world/CityNames`). `LostCitiesCompat.Chunk` ahora trae centro y estilo. `/imcraft mapa` y la pantalla de inicio usan el mismo centro/radio para tipo y nombre (antes contaban chunks de la mancha). OP ve radio, tipo, estilo y centro en la barra de acción (`aviso_zonas_info_op`). Config: `aviso_zonas`, `aviso_zonas_info_op`.
- **2.19.2:** a los estilos pueblo/metrópoli les faltaba `"style"` (paleta) y seguían tronando en `createPalette` (519 chunks con error en la prueba de 2.19.1). Ahora salen del común de Modern Tweaks, sin `inherit` y con `"style": "lcmt:standard"`. Prueba 2.19.1: 7 ciudades + 2 pueblos, cerco en 10 s (antes 562 s), mapa total 35 s.
- **2.19.1:** estilos pueblo/metrópoli movidos a `lostcities:citystyle_imcraft_*` (en `imcraftprof:` no heredaban `citystyle_config` y Lost Cities tronaba en `createPalette`: "Invalid name given to minecraft:root"). `LostCitiesCompat` ya no se apaga por un error en un chunk (solo lo ignora). Agua del cerco con densidad del terreno en nivel del agua ±1 (antes `getBaseHeight`, muy lento: 562 s), estadísticas en el registro y tope de 90 s. Botín extra de metrópoli hasta 9 cosas.
- **2.19.0, entrega B (falta probar):**
  - Mixin `LostCitiesCityMixin` en `mcjty.lostcities.worldgen.lost.City` (compila contra LC 1.20-7.5.9 de Modrinth maven, `compileOnly`): `isCityCenter` con separación mínima (`ciudad_separacion` 700; gana el centro de mayor prioridad por hash, `CitySizes.keepCenter`, con caché) y `getCityStyleForCityCenter` por radio: < `ciudad_radio_pueblo` (112) = `imcraftprof:citystyle_pueblo`, ≥ `ciudad_radio_metropoli` (240) = `imcraftprof:citystyle_metropoli`, en medio el normal (o por bioma). Radios 64–288.
  - Casas rurales (`campo_adobe/jacal/casa/tienda/capilla`) ya son edificios de Lost Cities (patio de pasto); estilos pueblo y metrópoli en `ciudades/data/imcraftprof/lostcities/citystyles` (`gen_citystyles.py`). Las partes de azotea pueden medir hasta 12 (techos inclinados).
  - Mapa: `mapa_ciudades` 7, solo cuentan manchas ≥ `mapa_ciudad_min_chunks` (130); las chicas van a `Data.towns` (pueblos). Metrópoli ≥ `mapa_metropoli_chunks` (420). Pantalla de inicio: ciudades y pueblos, nunca metrópolis. Sin pueblitos en el campo (solo ranchos y bases).
  - `Zones.at` (zona por radio de la ciudad, vía `getCityInfo().getCityRadius()`); `ZoneLoot` (GLM `imcraftprof:zona`: pueblo quita 35% y 80% de armas; metrópoli 60% de tirada extra; solo tablas casa/ y edificio/); `ZoneZombies` (mín/máx por zona cerca del jugador; de día solo bajo techo).
- **2.18.0, entrega A (falta probar):**
  - Cerco con agua: tramos separados por <64 bloques de tierra son uno; río (bioma río, ≤64 de ancho) o agua ≤12 = puente; lago = BFS en rejilla de 8 (por fuera si >50% adentro); mar o lago sin camino = por la orilla (`FencePlanner.shore`), nunca puente.
  - Barra de avance (boss bar) mientras se calcula; `/imcraft mapa cerca`.
  - Rancho con casa y troje girados (entradas al camino); `campo.py` revisa que toda puerta exterior llegue a un camino.
  - Paquetes nuevos (en el jar, `CityPack`): `sin_mar` (continentalidad recorrida y acotada: clamp(0.3 + 0.6·ruido, -0.05, 1)) con `terreno_sin_mar`=true; `biomas` (lista de climas de 1.20.1 de misode/mcmeta remapeada, `tools/biomas.py`) con `biomas_limitados`=true.
- **2.17.1:** el `factor` del terreno ahora es constante 12 (el `max(…, 12)` hacía que Minecraft escribiera una advertencia enorme cada vez que se pedía la altura del terreno: el log llegó a 1.5 GB y el mundo se quedó en 100%). El mapa se calcula en un hilo aparte (búsqueda de ciudades máx. 60 s, manchas hasta 6000 chunks, agua del cerco cada 4 bloques); la pantalla de inicio espera a que termine (`WorldMap.pending`).
- **2.17.0 (falta probar):**
  - Ciudades separadas: `LostCitiesProfiles` también pone CITY_CHANCE (`ciudad_prob_centro` 0.0008; LC usa -1 = ruido, que junta todo en manchas), CITY_MINRADIUS/MAXRADIUS (`ciudad_radio_min/max` 80/176). `mapa_ciudades` = 10.
  - `WorldMap.halfFromCities`: cada ciudad es una mancha de chunks conectados (relleno con huecos de 1 chunk); se guardan en `Data.cities`. Ciudades de inicio salen de ahí (`SpawnManager.fromMap`) y se quitan las que quedan fuera del cerco.
  - `/imcraft mapa` (OP, `MapCommand`) y aviso al entrar para OPs.
  - Cerco con bloques reforzados indestructibles (`*_reforzado/a`, `tablon_reforzado`, `pilote_reforzado`; sin objeto ni receta). Bases rompibles.
  - `FencePlanner`: con la altura del generador (`getBaseHeight`) y el bioma: río/agua angosta = puente sobre pilotes + puesto; lago = rodear (por fuera si >50% queda dentro); mar = por la orilla de tierra; si no hay camino, puente. El borde abarca el desvío (`Data.reach`).
  - Súper: refrigerados abiertos al piso de venta y refris pegados al muro.
  - Pendiente: zombies militares especiales (sargento, médico, placa militar, alarma) — solo idea.
- **2.16.0, parte 1 del mapa (falta probar):**
  - Bloques nuevos (`tools/barricadas.py`, imágenes con `tools/barricadas_preview.py`): costales (+ losa), concertina (frena y lastima), erizo checo, caballete militar, malla ciclónica, malla con púas, portón de malla; lámina galvanizada/oxidada/roja/verde/azul con escalera (techo) y losa.
  - Techos inclinados en `lcgen.sloped_roof` (estilo `techo`: dos_aguas / una_caida / cuatro_aguas; `techo_escalera`, `techo_losa`, `techo_lleno`, `techo_pendiente`).
  - `tools/campo.py`: casitas (adobe, jacal, casa de campo, tienda, troje, capilla, barracas, armería, comandancia, caseta) y plantillas `structures/campo/{rancho,pueblito,base_militar,puesto}.nbt` + `campo.json`.
  - `WorldMap`: calcula una vez el mapa cerrado (opciones `mapa_*`), pone el borde 8 bloques detrás del cerco y planea puestos, bases y ranchos/pueblitos (sin ciudades cerca). `CampoPlacer`: cerco por columnas en chunks nuevos (tramo malla / trinchera cada 48 bloques) y plantillas cuando todos sus chunks están cargados; zombies militares (`ZombieOutfits.MILITARY_TAG`) y vehículos en la base.
  - Ojo: en mundos ya creados también se calcula el borde al arrancar (puede dejar al jugador afuera).
- **2.15.2:** segunda vuelta de limpieza 15 s después (lo que dejaron los chunks vecinos) y comando `/imcraft limpiar [radio]` para mundos ya creados.
- **2.15.1:** `TreeCleaner.leftovers` quita restos de árboles: lianas sin sostén (de arriba abajo), cacao, liquen, raíces colgantes, propágulos, nieve/alfombra de musgo flotando, flor de esporas, nidos de abeja sin tronco, bambú y raíces de mangle; troncos de mangle sobre raíces/lodo también cuentan.
- **2.15.0 (falta probar):** perfiles de Lost Cities ajustados al arrancar el servidor (`LostCitiesProfiles`: BUILDING_CHANCE 0.7, PARK_CHANCE 0.15, OPEN_LOT_PARK_CHANCE 0.15, FOUNTAIN_CHANCE 0.02, AVOID_FOLIAGE; campos públicos de `LostCityProfile`, LC los lee de `ProfileSetup.STANDARD_PROFILES` al crear la info de dimensión; opciones `ciudad_*`). Terreno dentro del jar. Baños: las 20 casas, casa_chica, cochera y dos pisos con taza y lavabo (`bathroom()` en `casas.py`; baño nunca es paso; Sanitizer deja taza/lavabo junto a puertas salvo en el paso). Se agregaron baños a casa02, 10, 11, 13 y 20 y se agrandaron los de casa01 y 14. Casa moderna: un baño de dos queda solo con taza. Revisión: `/home/claude/check_banos.py` (fuera del repo). Workflow nuevo `inspect_lc.yml` (javap de Lost Cities; se lanza con `gh api .../dispatches`).
- **Edificios nuevos (plan, sin codear):** rascacielos/torres de oficinas/hoteles (10–50 pisos), medianos (mercado, clínica, central de autobuses, departamentos) y rurales con techo de dos aguas / una caída. Idea preferida: híbrido (Lost Cities deja lote marcado y nosotros colocamos plantilla) para librar el límite de pisos; primero una prueba con una torre de 30 pisos.

0. Probar en el juego los muebles 3D: sentido en que abren puertas y tapas, que el anaquel/cartón/librero cambien de modelo, que el librero rechace lo que no es libro. Los casilleros de Assorted Storage ya no se usan (los reemplazan las taquillas).

1. **Prueba en el juego de 2.14.0** con `/imcraft catalogo` en un mundo plano (lista en §5) y corregir lo que salga.
2. Config de Locks Reforged: agregar `imcraftprof:` a los patrones de tablas de botín para que salgan ganzúas y candados en nuestros contenedores.
3. Opcional: quitar las estructuras sueltas de Lost Cities fuera de las ciudades (antena, cabaña, gasolinera de carretera) si se quiere que todo sea ImCraft.
4. Detalles de muebles que vio el usuario: esperando sus capturas.
5. Cascos que traspasan el cabello: esperando capturas.

**Paquetes anotados, sin empezar:**
- **Riesgos de trabajo (idea del usuario, 30-nov; se define y se pule sobre la marcha, sin codear):**
  - Se puede fabricar sin la protección, pero con chance de efecto malo. Cada vez suma a un **contador por tipo de daño** (ojos, pulmones, manos, oídos, quemaduras, intoxicación, infección), que sube por etapas: leve, moderado, grave (padecimiento que se trata) y **severo (hasta morir)**. El contador baja **1 punto cada 3 días del juego** sin exponerse. Más nivel en la habilidad baja la chance, pero sin protección siempre hay riesgo.
  - Por habilidad (propuesta): soldar con careta (ojos); forjar y fundir con guantes de cuero y mandil (quemaduras, manos); picar con casco y mascarilla (pulmones, con tos que atrae zombies); talar con guantes y gafas; motor, gasolina y pintura con guantes y mascarilla (intoxicación); curar con guantes de látex (infección, con Contagion); cocinar con manopla; coser con dedal; explosivos con orejeras y gafas (sordera).
  - **Severo = ya no puedes**, aunque sepas: vista muy dañada (soldar, piezas reforzadas, electrónica, mesas de TaCZ, chasis; puntería muy baja); pulmones dañados (fragua, minas, correr); manos quemadas (coser, primeros auxilios avanzados, instalar piezas, electrónica fina; se cae lo de la mano); sordera (diagnóstico por sonido; no oyes zombies); intoxicación crónica (cocinar, gasolina, pintura); infección crónica (curar a otros; menos vida máxima). Mensaje claro al intentarlo; padecimientos en el diario y en las estadísticas al morir.
  - **Diario con padecimientos (decidido por el usuario, 30-nov):** lo que se anota recupera **sano 75 %** (hoy `diario_porcentaje` = 1.0; pasa a 0.75), **grave 40 %**, **severo 25 %**. Cada anotación guarda su porcentaje (lo anotado sano no baja después). Además, según el padecimiento, puede **estropear hojas viejas** (propuesta, falta que el usuario la confirme): manos (te frustras y arrancas hojas buenas), vista (escribes encima y tachas lo anterior), tos o pulmones (escupes sangre y manchas hojas), intoxicación (vomitas sobre el diario); infección y sordera solo afectan lo nuevo. Al leerlo, mensaje con el motivo ("muchas hojas están manchadas de sangre…").
  - **Mantenimiento de mesas (decidido por el usuario, 30-nov): TODAS las mesas llevan mantenimiento** (la mesa de crafteo vanilla se sustituye por las del mod). Suciedad por uso: 0–50 % normal; 50–75 % peor calidad y fallas; 75–90 % 5 % de accidente por uso; 90–100 % 15 % y la mesa puede romperse. Los accidentes dañan uno o varios sentidos (grave o severo); con protección baja un escalón, pero no se evita. Las mesas "peligrosas" (fragua, soldadura, taller, cocina, carpintería, munición, química) tienen accidentes fuertes y las demás accidentes leves. Propuestas de padecimientos nuevos (falta que el usuario escoja): espalda, dedos o mano, nervios, piel, cabeza (conmoción), estrés o trauma.
  - **Espacios extra con Curios API** (5.10.0+1.20.1; espacios por datos y objetos por etiquetas): cara, ojos, oídos, manos, delantal. La ropa de profesión se queda en las armaduras. Curios **no está en el modpack** (falta que el usuario confirme agregarlo, en cliente y servidor).

- **Refuerzos de autos estilo PZ (plan platicado el 30-nov; faltan decisiones del usuario, sin codear):**
  - Revisado en Vehicle Restored: el auto tiene vida (`HEALTH`/`MAX_HEALTH`, `m_6469_`, se destruye, martillo, etapas de daño dibujadas), motor y llantas como objetos (`EngineStack`, `WheelStack`), y no hay daño por choque (solo por caída). El dibujo (`AbstractVehicleRenderer.setupTransformsAndRender`, `renderPart`) permite dibujar piezas propias encima.
  - Fase 1 (mecánica): partes con estado (ventanas, parabrisas, puertas, defensa, púas); zombies rompen ventanas y luego alcanzan al conductor; daño al atropellar. Piezas en **2 tipos**, improvisada (barata) y reforzada (cara): **se craftean y luego se instalan** (clic derecho con barra de tiempo; se quitan con herramienta). Revista nueva **«Reforzando tu nave»** (propuesta: I improvisado y II reforzado).
  - **Habilidad nueva Mecánica (0–10)**: no existe hoy (las habilidades son combate, puntería, minería, tala, agricultura, pesca, cocina, primeros auxilios, atletismo y costura). Niveles mínimos propuestos: improvisadas ventanas 0, puertas 1, defensa y púas 2; reforzadas ventanas 3, puertas 4, defensa 5, púas 6. Bonos: −5 % de tiempo y +3 % de aguante por nivel, menos fallas, diagnóstico en % desde nivel 3, reparar con menos material. Libros de Mecánica I–V. Mecánico empieza con Mecánica 3, reparador 2, herrero 1.
  - Requisitos propuestos (el usuario no ha escogido): improvisada con martillo y clavos; reforzada con soldadora (con luz o generador, atado a los cortes) o soplete, careta, auto sobre el gato de Vehicle Restored y Mecánica 3; ruido que atrae zombies (Sound Attract); auto apagado y sin gente.
  - Idea del usuario: **chasis** por tipo de auto, solo con Mecánica 10 y Herrería 10, como ingrediente obligatorio en la mesa de vehículos de Vehicle Restored. Hay que crear la **habilidad Herrería** (hoy solo hay revistas de herrería; encaja con la fragua del §7). Falta revisar si las recetas de la mesa son datos reemplazables, y decidir si son 10/10 o menos y si basta con dos personas del grupo.
  - **3 niveles (decidido por el usuario, 30-nov):** **madera** (tablones en ventanas y costados, defensa de vigas, estacas afiladas), **láminas** (lámina corrugada oxidada con mirilla en ventanas, lámina en costados, defensa de lámina doblada en V, varillas oxidadas) y **reforzada** (reja soldada que deja ver, placa de acero con remaches, defensa de tubo de acero, púas de acero). En el **minibús reforzado la defensa es una pala en V** (">" vista desde arriba) que avienta zombies a los lados. Vistas: `tools/autos_vista/` (ver su LEEME).
  - Recetas de la mesa de vehículos: **son datos** (`data/vehicle_restored/recipes/<vehículo>_crafting.json`, tipo `vehicle_restored:workstation`, `vehicle` + `materials` con item/tag y `count`). El chasis entra como material reemplazando esos archivos desde un paquete del mod (como el terreno); el nivel de Mecánica y Herrería se pide al fabricar el chasis.
  - Fase 2: dibujar las piezas en cada auto (empezar por deportivo, todoterreno, compacto y minibús).
  - Autos abandonados: se quedan como están (≈10 % sin llantas, en talleres ≈60 % sin motor, 30–80 % de vida, poca gasolina, sin llave).

- **Parte 3, aeropuerto y base aérea (después de probar la entrega B):** al final de una autopista de Lost Cities (API `getMaxHighwayLevel` por chunk), justo antes del cerco: base militar enorme (glorieta con banderas, plaza de honor, comandancia, barracas, armería, hangares de arco, torre, estacionamientos, sargento) y detrás un aeropuerto (pista de 400–500 bloques, rodajes, plataforma, terminal grande, torre, hangares, estacionamientos). Diseño propio inspirado en base aérea mexicana (no copiar render ni emblemas oficiales). Se coloca por piezas por chunk (como el cerco), no en una sola plantilla. Aviones: de adorno con bloques salvo que se agregue un mod. También: `/imcraft mapa` con autopistas y puntos donde cruzan el cerco; ideas: carambolas en autopista, retenes en entradas de ciudad, puesto de control donde la autopista cruza el cerco.
- **3.4.0, casas especiales (SOLO MUNDO por ahora; mecánicas después):** estructuras y decoración, sin mobs especiales ni NPCs.
  - Propuestas: pueblo (curandero, rancho del narco, boticario, cazador); ciudad (prepper, casa barricada, veterano, policía); metrópoli (laboratorio del científico loco, nido de francotirador, penthouse del millonario, hospital improvisado/cuarentena). El usuario aún no escoge cuáles.
  - **Túnel con bodega dentro del sótano de la casa:** trampilla escondida (clóset, tapete, alacena) → túnel mal hecho en zigzag (tierra, grava, ademes de madera, algunos caídos, focos, charcos, rieles con carrito) → bodega al final con el mejor botín. Narco (túnel de tierra), prepper (pasillo de concreto al búnker), boticario (trastienda), barricada (escondite de la familia). Todo dentro del terreno de la casa (sótano de 1 nivel, 6 de alto; 2 chunks = túnel de 25–30 bloques).
  - **Edificio tomado por bandidos (ciudad, 2x2, 5–6 pisos):** planta baja tapiada (tablones, costales, concertina; entrada por hueco lateral o rampa de escombro), dormitorios, "cárcel" con cadáveres, cocina, piso del jefe (caja fuerte, mapa marcado, notas), azotea con nidos de francotirador, sótano con bodega y túnel.
  - Bloques propios a crear: **tablones clavados** (tapar ventanas/puertas) y **cadáveres** (acostado, sentado contra la pared, en bolsa) con mancha de sangre.
  - Túneles que salen del terreno (a otra casa, fuera del cerco, cárcel, huachicol): idea aparte, más trabajo (como el cerco: trazar al crear el mapa y cavar por chunk).
- **Mecánicas de las casas especiales (después, anotado):** dueños zombificados con su equipo (prepper con la mejor armadura), mutantes del científico, francotirador, guardaespaldas, curandera, custodios del narco, zombies de interiores que aparecen al entrar la primera vez, "cuerpos sorpresa" que se levantan.
  - **Bandidos vivos con armas:** revisar TACZ: Npcs (NPCs animados con botín y `npc_structures.json` para ponerlos en estructuras); alternativas TACZ Bandits, Project TaCZ. Respaldo: zombies con ropa de bandido. Cadáveres de mod como opción: Horror Elements, Apocalypse Structures Decoration Core (cuerpos sorpresa; el autor dice que es de baja calidad).
- **Historia (después):** notas escritas (libros) y mapas de tesoro que marcan una casa especial cercana (estilo mapa de explorador); se encuentran en casas normales.
- **3, Mapa cerrado:** ciudades (el mod limita el mundo según el número de ciudades; más ciudades, mundo más grande), borde, cerco de cuarentena, **bases militares**, pregeneración. La pregeneración y la subida a GC quedan para cuando haya VM.
- **4, Peso + mochilas + costura:**
  - El peso hace lento y puede dañar si te pasas.
  - Mochilas propias y mejorables (empiezan de trapos).
  - Rasgar ropa da tiras según el material: tela/trapo, mezclilla, lona/tela dura y militar, incluida ropa de otros mods. Con la mano solo se rasga la tela; lo demás con tijeras, cuchillo o espada.
  - Hilo. Mesa de costura con mejoras y ventajas.
- **5, Recetas y estaciones:**
  - Bloquear recetas vanilla.
  - Lo que se sabe por sentido común se hace a mano (lanza: palo + cuchillo o tijeras + tela o cinta); lo demás requiere mesas o profesión.
  - **Fragua:** hierro crudo + lingotes → metal fundido según material, y se genera **escoria**. Con mucha escoria sale mala calidad, así que hay que dar mantenimiento. Lo mismo aplica a otras mesas.
  - Moldes (hoja de espada) y ensamblar hoja + mango.
  - Los cascos también sirven para otras cosas.
- **6, Supervivencia avanzada.**
- **7, Ambiente.**
  - **Niebla tóxica en el borde (después de las pruebas del mapa):** desde ~150 bloques antes del cerco la niebla se vuelve verdosa y se cierra justo después de la malla (solo cliente; el cliente ya conoce el borde). Partículas tipo esporas cerca del cerco, aviso "Zona de cuarentena" y sonido opcional.
  - **Afuera del borde, solo terreno sencillo:** en chunks fuera del cerco no poner estructuras nuestras, vehículos ni muebles. (Más adelante, opcional: que Lost Cities no ponga ciudades afuera; requiere meterse en su código interno.)
- **Gráficos y clima:** solo instalar mods. La PC de juego tiene una RTX 3050 de 8 GB; la otra es de oficina, para pruebas.

## 8. Datos técnicos útiles

- **Lost Cities 1.20-7.5.9:**
  - La paleta va envuelta: `{"palette":[...]}`.
  - Los multiedificios se nombran `<clave><x><z>`.
  - Lost Cities no gira edificios; los gira nuestro `BuildingOrienter`.
  - Perfil `imcraft` en `tools/imcraft.json`.
- **Refurbished:**
  - `facing` es la espalda del mueble.
  - Los contenedores aceptan botín de Lost Cities.
  - La configuración del servidor se cambia por reflexión.
- **Vehicle Restored** (port de MrCrayfish 0.45.2):
  - Claves NBT: `EngineStack`, `HasEngine`, `WheelStack`, `CurrentFuel`, `FuelCapacity`, `Color` (int array), `Health`, `MaxHealth`, `KeyNeeded`.
  - Motores: `<tier>_<small|large|electric>_engine`.
  - Jar en CurseMaven: `vehicle-restored-1791462:9637150`.
- **Pruebas:** el servidor de prueba existe pero **no se usa** por decisión del usuario.
