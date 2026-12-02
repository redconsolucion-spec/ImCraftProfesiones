# ImCraft: estado del proyecto (para continuar en un chat nuevo)

Última actualización: 1-dic-2026 (21:10). Versión del mod en `main`: **3.3.3**. Trabajo en la rama **`plano-propio`** (nunca `main`): última publicada **4.19.1** (arreglos de la fragua sobre la 4.19.0 energía casera; falta probar en el juego).

> **Para Claude en el chat nuevo:** lee ESTE archivo completo (es corto) y `CLAUDE.md`. El historial íntegro (versiones 2.x a 4.18, pendientes viejos, datos técnicos) está en `docs/HISTORIAL.md`: **no lo leas entero**, búscalo con `grep -n` por versión o palabra clave. Las referencias a §4, §5, §6b, §7 y §8 apuntan a ese archivo. Herramientas: `tools/LEEME.md`.

---

## 1. Reglas de trabajo del usuario (respetarlas siempre)

- **No codear sin permiso.** Cuando el usuario dice "no codees" o "solo responde", solo se contesta. Se codea cuando aprueba ("dale", "ok", "sí", "avanza", "confío en lo que haces").
- **Confía en mis decisiones de diseño** ("lo dejo en tus manos"), pero hay que presentar planes antes de proyectos grandes.
- **NO probar en el servidor de prueba (workflow `prueba.yml`).** Tarda demasiado. Se revisa con vistas previas (`tools/lcpreview.py`) y el usuario prueba en el juego.
- **Google Cloud: olvidarlo** hasta que se compre la VM ("Lo de cloud olvídalo, eso hasta que se compre la vm").
- Idioma: español de México. Respuestas cortas y claras.
- Honestidad: si algo dicho de memoria no es seguro, verificarlo o decirlo.
- Descarga del mod para el usuario: GitHub → Actions → la última ejecución de "Compilar mod" → sección Artifacts → `imcraftprof-jar`. Para compilar la rama de trabajo: Actions → "Compilar mod" → Run workflow → rama `plano-propio` (el push solo dispara solo en `main`; también sirve `gh workflow run build.yml --ref plano-propio`).
- **Gráficos y modelos 3D (íconos, texturas, modelos):** solo se hacen cuando el usuario los pide, y se meten **directo al mod, SIN vista previa ni visor** (gasta muchos tokens). El usuario los ve en el juego y pide cambios. Solo se genera vista previa si el usuario la pide expresamente. (Cambia la regla anterior, 1-dic 17:32.)
- **Rama de trabajo: `plano-propio`. Nunca `main`.** Compilar siempre con el workflow `build.yml`.
- **Relevo entre cuentas/chats:** todo lo decidido o hecho debe quedar en este archivo y en el repo (push) antes de cerrar. Lo que solo vive en un chat o en un contenedor se pierde.
- **Ahorrar tokens:** una tarea por chat; leer solo lo necesario (este archivo es corto; el historial se busca con `grep`); entregas chicas que compilen; sin visores ni vistas previas salvo que el usuario las pida.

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

## 4. Lo hecho recientemente (solo lo último; el resto en HISTORIAL.md §4)

- **4.19.1 (1-dic), arreglos de la fragua y mesas (reportados por el usuario):**
  - La fragua dejaba de prender combustible con el crisol lleno o sin metal en las casillas → el metal se enfriaba y no se podía vaciar (con el crisol lleno se quedaba trabada). Ahora prende también si hay metal en el crisol (`MesaBlockEntity.hornear`, carbón y gas).
  - Si el metal del crisol baja de su fusión queda `solido`; al volver a fundirlo suma `RECALENTAR_ESCORIA` = 10 de escoria (suciedad × mejora). `Forja.vaciar` avisa «se solidificó…».
  - Al romper una mesa, el objeto guarda suciedad y desgaste (copy_nbt a BlockEntityTag en los 10 loot tables de mesas). Además solo suelta la mitad principal (`lado=false`): antes, en las mesas de 2 bloques (taller, fragua, carpintero), romperlas en supervivencia probablemente daba 2 mesas.
- **4.19.0 (1-dic), ENERGÍA CASERA: TERMINADA y compila (Actions run 46794105966); falta probar en el juego.** Plan, modelos 3D y recetas aprobados por el usuario (visor «Energía casera en 3D», slug 50705b42-41ee-4b11-9e7c-8f2b9c3dd6c0, `tools/energia3d.py`).
  - Hecho (en el repo, commit 415f78f): `tools/energia_recursos.py` genera paleta `textures/block/energia/paleta.png`, modelos de bloque `models/block/energia/<id>_b|_m` (molino: base + `_s1`, `_s2` y `_aspas` aparte para girarlas con un BER; aspas marcadas `'aspa'` en energia3d.py), blockstates (FACING, MEJORADO, ACTIVO), botín, recetas `con_cantidades` y nombres. Íconos 2D nuevos: alternador, bateria_auto, celda_solar, regulador_carga, inversor, kit_panel_solar, kit_molino_viento, kit_generador_pedal, kit_banco_baterias. Categoría nueva `energia` (tema electrónica) en `Temas` (temas.json **v5**) y `tools/categorias.txt`, con glifo `panel_sol` para el librito `diy_energia` (ya escrito).
  - **Íconos subidos al repo a pedido del usuario (cambiaba de cuenta); la vista previa se mandó, falta su visto bueno: si pide cambios, rehacer con `tools/energia_recursos.py`.** Ojo: las recetas y botín de los bloques nuevos apuntan a objetos que aún no se registran (dan error en el registro del servidor hasta que esté el Java).
  - Bloques: Panel solar, Molino de viento casero, Generador de pedal, Banco de baterías (básico; clic con su kit = mejorado).
  - Recetas aprobadas. Piezas: alternador y bateria_auto (desguace de autos 85 %/60 % y botín de cochera/gasolinera); celda_solar (vidrio + 2 alambre + redstone); regulador (circuit_board + 4 alambre + placa); inversor (2 circuitos + 8 alambre + 2 placas + servo). Básicos: panel (electrónica) 6 celdas + 2 placas + 2 tubos + 8 remaches + 4 alambre; molino (soldadura) alternador + 4 placas + 12 tubos + 4 varillas + 24 remaches + 8 alambre; pedal (taller) alternador + 6 tubos + 2 llantas + 6 tablones + hule + 4 alambre; baterías (electrónica) 4 baterías + regulador + 4 tubos + 2 placas + 6 alambre. Kits: panel 18 celdas + 6 placas acero + 4 tubos acero + servo + regulador + 12 alambre; molino 6 placas acero + 10 tubos acero + 4 varillas acero + iron_small_engine + circuito + 16 electrodos; pedal 8 placas acero + 4 tubos acero + batería + regulador + circuito; baterías 6 baterías + inversor + 6 placas acero + circuito + 16 alambre.
  - Falta (Java): `EnergiaBlock(tipo)` + `EnergiaBlockEntity` (carga, desgaste, viento, sesión de pedal) y registro de posiciones por mundo; `Energia.hay` = red, generador Refurbished, fuente nuestra activa o baterías con carga a ~12 bloques; `Energia.gastar(level,pos,u)` en soldadura inverter (5), Videos (~2 cada 2 s) y soldadora de refuerzos (10). Producción por segundo: panel 2/8 (de día, sin lluvia, con cielo); molino 3/9 × viento (paseo al azar, más alto = más; mejorado con viento mínimo y freno en tormenta, el básico se puede romper); pedal 4/6 (sesión ~10 s, cansa, XP de Atletismo; mejorado +10 s de inercia); baterías 2000/6000 (el básico se descarga solo). Desgaste: se repara con alambre_cobre (intento de electrónica; si falla, toque eléctrico). Kit: intento de electrónica; si falla, se quema parte y toque. Clic con mano vacía = estado. MolinoRenderer (BER con caja grande: segmentos y aspas girando con ACTIVO). Ajustes v14 (mesas de cada receta), botín, drops del desguace. Luego compilar 4.19.0.
  - **(1-dic, 17:50) Modelos realistas de piezas y kits YA EN EL MOD:** batería de auto, alternador, celda solar, regulador, inversor y los 4 kits (maletín abierto con franja de color) son modelos de ítem 3D con la paleta `textures/block/energia/paleta.png` (68 colores; los de las piezas van después de los de bloques, así que los modelos de bloque no cambiaron). Fuente de las formas: `tools/energia_piezas3d.py`; los escribe `tools/energia_recursos.py` (después de los íconos 2D, que quedan como respaldo en `textures/item/`). Vista de inventario como bloque de vanilla (30, 225, escala 0.625). Falta que el usuario los vea en el juego (cuando compile la 4.19.0).
  - **(1-dic, 18:05) Entrega 1 del Java HECHA y compila (Actions run 46772565848):** `block/energia/`: `EnergiaTipo` (4 tipos con su kit), `EnergiaBlock` (FACING al jugador, MEJORADO, ACTIVO; forma de 1 bloque aunque el modelo sobresalga; clic con mano vacía = estado), `EnergiaBlockEntity` (carga, desgaste; sin tick todavía), `EnergiaData` (SavedData `imcraftprof_energia` por mundo con las posiciones; `cerca(pos, radio)`). Registro en `ModBlocks` (`ENERGIA`, `ENERGIA_ITEMS`, `ENERGIA_BE`): 4 bloques, 5 piezas y 4 kits (kits de a 16), en la pestaña creativa de herramientas. Ya no deberían salir errores de recetas/botín por estos objetos. El molino solo muestra la base hasta que esté `MolinoRenderer`.
  - **(1-dic, 18:20) Entrega 2 HECHA:** `server/Energia.java`: `hay(level,pos[,u])` y `gastar(level,pos,u)`. Orden: red sin corte → generador Refurbished → fuente casera con ACTIVO a 12 bloques (estas tres no descuentan) → bancos de baterías con carga a 12 bloques (se descuentan, primero el más cargado; si no alcanza no gasta nada). Posiciones sin el bloque se borran de `EnergiaData`. Conectado: soldadura inverter `Soldar.GASTO_INVERTER`=5 por soldadura; `Videos.GASTO`=2 cada 2 s (si no alcanza se corta); `RefuerzosAuto.GASTO_SOLDADORA`=10 por refuerzo. Mensajes de «sin corriente» ya mencionan baterías/fuente casera. Mientras no esté la entrega 3 (producción/tick) nada carga baterías ni pone ACTIVO, así que en el juego aún solo cuenta red/generador.
  - **(1-dic, 18:50) Entrega 3 HECHA:** `EnergiaBlockEntity` con tick de servidor cada segundo: produce (panel 2/8 de día, sin lluvia y con cielo; molino 3/9 × `viento()` = ruido suave por minuto según la semilla × altura y=64 ×0.6 a y≥128 ×1.2, mejorado mínimo 0.3 y freno en tormenta, básico en tormenta sigue y 1/120 por s de romperse; pedal 4/6), pone ACTIVO y reparte a baterías a 12 bloques (primero la menos llena). Baterías: capacidad 2000/6000 × (100−desgaste)%; el básico pierde 1 cada ~10 s. Desgaste +1 al azar (producir: 1/300 básico, 1/900 mejorado por s; baterías con carga 1/600, 1/1800); al 100 % no produce ni guarda. Pedal: clic con mano vacía = 10 s pedaleando (no alejarse >3 bloques, cansa 0.4/s, 0.5 XP Atletismo/s, no con hambre ≤6); mejorado +10 s de inercia; agachado = estado. Alambre de cobre = −25 % desgaste (intento de electrónica; falla: se pierde y toque, 3 de daño). Kit del mismo tipo = mejorado (intento; falla: +20 % desgaste y toque, el kit NO se pierde). Estado: producción/carga, viento, desgaste. Ojo: al romper el bloque se pierde lo mejorado y la carga (pendiente si se quiere guardar en el ítem).
  - **(1-dic, 20:40) Entrega 4 HECHA:** `client/energia/MolinoRenderer` (BER del tipo `ENERGIA_BE`, solo dibuja en el molino: segmentos `_s1` a +3 bloques y `_s2` a +6, aspas girando en Z alrededor del eje HUB mientras ACTIVO, 9°/tick básico, 6°/tick mejorado; caja de dibujo grande en `EnergiaBlockEntity.getRenderBoundingBox`; si gira al revés o queda chueco, ajustar `EJE_Y/EJE_Z` o el signo del ángulo). Ajustes **v14**: generador_pedal → taller_mecanico; molino y su kit → soldadura; panel, baterías, celda, regulador, inversor y kits de panel, baterías y pedal → banco_electronica (también en `Mesas` por defecto). Desguace de autos (no bicis/carritos): alternador 85 %, batería 60 %. Botín (`ModLoot`): cochera (alternador, batería, diy_energia), gasolinera (alternador, batería), ferretería (diy_energia, regulador), bodega (batería, diy_energia). Al romper el bloque, el objeto guarda mejorado (copy_state + modelo `_m` con la propiedad `imcraftprof:mejorado`), carga y desgaste (copy_nbt a BlockEntityTag). `mod_version=4.19.0`.
  - **Orden propuesto para el Java (entregas chicas que compilen):** ~~1) registrar los 4 bloques e ítems (`EnergiaBlock`, `EnergiaBlockEntity`, posiciones por mundo): quita los errores de registro de recetas y botín~~ (hecho); ~~2) `Energia.hay`/`Energia.gastar` y su conexión a soldadura inverter, Videos y soldadora de refuerzos~~ (hecho); ~~3) producción, desgaste, instalación y reparación, clic con mano vacía~~ (hecho); ~~4) `MolinoRenderer`, ajustes v14, drops del desguace y compilar 4.19.0~~ (hecho).

- **4.18.0 (1-dic), conocimiento parte 3 (compila; falta probar en el juego):**
  - Procesos (`Conocimiento.intento`): horno/ahumador/alto horno (`ItemSmeltedEvent`: cada pieza puede echarse a perder; el carbón vegetal sale como ceniza; carne asada, papa al horno, alga seca y piedra son básicos); carbonera (guarda la falla de quien la prende; cada tronco puede salir ceniza); compostador de vanilla (sin saber, 15 % × falla de agriarse al echar; sacar el abono cuenta); biodigestor (al echar, a veces se agria la mitad); alambique (etanol «turbio» con metanol: intoxica fuerte y daña los ojos); fragua (al colar: pieza mala o se riega y queda escoria, riesgo de quemarse).
  - Aprender viendo: a 6 bloques, mirando y sin pared, cada fabricación o proceso del otro da 1 vista (2 si lo domina); 10 vistas = teoría 1.
  - Enseñar: `/profesion ensenar <jugador> <tema>`: el maestro domina el tema, a 4 bloques, juntos 10 s; da teoría 1 + 1 intento; una vez por día de juego por tema y alumno.
  - temas.json v4.

## 5. Ciudades propias (4.0, rama `plano-propio`) — resumen
Fases A (plano) y B (calles, caminos, ríos, lagos, reparto por lote, `CiudadPlacer`) **hechas y compiladas; faltan probar en el juego**. Pendientes: **C** (reparto por tipo, emblemáticos y estadios en lotes 4×4, casas especiales `esp_*`, letreros), **D** (carreteras con retén/aeropuerto), **E** (quitar Lost Cities). Detalle completo, configuración y vistas previas: `docs/HISTORIAL.md` §6b.

## 6. Próximos pasos
1. Que el usuario pruebe la 4.19.0 en el juego (modelos de piezas y kits, molino girando, producción, pedal, baterías, kit, reparación) y ajustar lo que pida.
2. Que el usuario pruebe en el juego lo marcado "falta probar" (4.0 A/B, 4.1 a 4.18; detalle en HISTORIAL §4 y §7).
3. Fases C, D y E de las ciudades propias.
4. Que el usuario corra `/profesion exportar` cuando pueda (IDs de Saros, Handcrafted, Another Furniture, Macaw's, Chipped y FramedBlocks).
5. Comida (ahumador, salar, deshidratar, enlatar) y compostera: pendientes del "paso 5" (ver HISTORIAL §4, 4.12.0).
