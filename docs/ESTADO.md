# ImCraft: estado del proyecto (para continuar en un chat nuevo)

Última actualización: 3-dic-2026 (22:30). Versión en `main`: **3.3.3**. Trabajo en la rama **`plano-propio`** (nunca `main`): última publicada **5.13.4** (compila; falta probar en el juego, igual que todo desde la 4.19.x). **Mochilas: el usuario pidió acabar todo en esta entrega (3-dic): 5.13.3 y 5.13.4 hechas; falta 5.13.5 (teclas, linterna, ruido, cantimplora).**

> **Para Claude en el chat nuevo:** lee ESTADO completo (corto) y `CLAUDE.md`. Lo siguiente está en `docs/PROPUESTA_MOCHILAS.md` (léelo completo si toca mochilas). El detalle de todo lo hecho (versiones 4.19 a 5.12, rutas y generadores, pendientes viejos, datos técnicos) está en `docs/HISTORIAL.md` (lo de 4.18 y antes, en `docs/archivo/HISTORIAL_viejo.md`): **no lo leas entero**, búscalo con `grep -n` por versión o palabra clave (§3b = dónde está cada cosa en detalle; §4 = cada versión; §6b ciudades; §7 pendientes viejos; §8 datos técnicos). Diseños: `docs/PROPUESTA_MOCHILAS.md`, `docs/PROPUESTA_ALMACENAMIENTO.md`; ideas posibles en `docs/IDEAS.md` (la propuesta de componentes ya cerrada está en `docs/archivo/`). Herramientas: `tools/LEEME.md`.

---

## 1. Reglas de trabajo del usuario (respetarlas siempre)

- **No codear sin permiso.** Cuando el usuario dice "no codees" o "solo responde", solo se contesta. Se codea cuando aprueba ("dale", "ok", "sí", "avanza", "confío en lo que haces").
- **Confía en mis decisiones de diseño** ("lo dejo en tus manos"), pero hay que presentar planes antes de proyectos grandes.
- **NO probar en el servidor de prueba (workflow `prueba.yml`).** Tarda demasiado. Se revisa con vistas previas (`tools/lcpreview.py`) y el usuario prueba en el juego.
- **Google Cloud: olvidarlo** hasta que se compre la VM ("Lo de cloud olvídalo, eso hasta que se compre la vm").
- Idioma: español de México. Respuestas cortas y claras.
- Honestidad: si algo dicho de memoria no es seguro, verificarlo o decirlo.
- Descarga del mod para el usuario: GitHub → Actions → la última ejecución de "Compilar mod" → sección Artifacts → `imcraftprof-jar`. Para compilar la rama de trabajo: Actions → "Compilar mod" → Run workflow → rama `plano-propio` (el push solo dispara solo en `main`; también sirve `gh workflow run build.yml --ref plano-propio`).
- **Gráficos y modelos 3D:** solo cuando el usuario los pide, siempre **3D realistas con relieve** (`tools/real3d_core.py`). **Diseños nuevos** (p. ej. mochilas): primero en un **visor 3D publicado** que sirva en el celular, y al mod solo cuando los aprueba. **Gráficos de algo ya decidido** (herramientas, moldes): directo al mod. Si no está claro, preguntar. Visores chicos por grupo: uno de ~6 MB no le mostró las vistas nuevas en el celular (3-dic).
- **Rama de trabajo: `plano-propio`. Nunca `main`.** Compilar siempre con el workflow `build.yml`.
- **Relevo entre cuentas/chats:** todo lo decidido o hecho debe quedar en este archivo y en el repo (push) antes de cerrar. Lo que solo vive en un chat o en un contenedor se pierde.
- **Al final de cada entrega, decirle al usuario que ya quedó todo guardado en ESTADO.md (con commit y push)**, para que no tenga que preguntar (2-dic).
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

## 3. Dónde está cada cosa (resumen; detalle en HISTORIAL §3b)

- **Repo:** `redconsolucion-spec/ImCraftProfesiones`. Paquete `com.imcraft.profesiones`, modid `imcraftprof`. Compilar: `gh workflow run build.yml --ref plano-propio` (luego `gh run watch`). `prueba.yml` **no se usa**. `gh api` REST (GraphQL da 403).
- **Generadores Python** en `tools/` (edificios, casas, muebles 3D, recursos de ítems y modelos 3D por familia: `herramientas3d.py`, `medicina3d.py`, `materiales3d.py`, `refuerzos3d.py`, `piezas3d.py`, `energia_recursos.py`, `conocimiento_recursos.py` + `categorias.txt`).
- **Java clave:** `config/KitConfig` (ajustes, `AJUSTES_VERSION` = 30), `data/Temas` (temas y categorías/libritos, `VERSION` = 8), `data/Mesas` (qué se hace en cada mesa), `server/Conocimiento` (intentos, fallas, XP al fabricar), `server/SkillData`, `world/*` (ciudades, servicios, muebles).
- **Serie 4.21 (componentes):** `server/Componentes` (NBT `imcraft_comp`, efectos, re-amarrar, descripción), `server/EnsambleRecipe` (yunque: pieza + palos/mango + amarre, cambiar mango, incrustar), `server/TalladoRecipe` + `item/MangoItem`, `server/Rareza` (maestría, rareza, nombres; `data/imcraftprof/nombres_rareza.json`), `server/Alma` (ligado al alma, humor, maldiciones), `server/Temperamentos` (temperamentos de las épicas, Promesa, rasgos del legendario; mixin `ItemStackTemperamentoMixin`; `item/RestosItem`; tecla R `HabilidadPacket`), `server/Leyenda` (4.22: nivel 11 secreto, SavedData `imcraftprof_leyendas`, títulos, obras), `server/CalidadEvents` (arma toda la descripción), mixins `ItemStackDesgasteMixin` (desgaste) e `ItemFabricadoMixin` (al fabricar: arreglos de ligadas, calidad del mango, maestría/rareza).
- **Taller (5.2):** `server/TallerRecipe` (desarmar en el taller mecánico, afilar, enmangar), `mixin/BallestaCargaMixin`; bautizar en el yunque en `Leyenda.onYunque`.
- **Armaduras con forro y correas (5.1):** `server/Armaduras` (NBT `imcraft_arm`), `server/ArmaduraRecipe`. **Caña, tijeras y encendedor (5.1):** `server/UtilRecipe` (efectos en `Tiro`), `mixin/CanaPicadaMixin`.
- **Tiro y escudos (5.0):** `server/Tiro` (NBT `imcraft_tiro` en bow/crossbow/arrow/shield vanilla: tensión, flechas, escudo), `server/TiroRecipe`, `item/TallaItem` (duela, culata), `mixin/FlechaRecogidaMixin`.
- **Armas nuevas (4.24):** `item/ArmaItem` (SwordItem; garrote, lanza, machete, cuchillo, mazo), `server/Armas` (refuerzos del garrote, punta de cuchillo, empujón del mazo, destazar), formas de molde en `Fragua.ARMA`; recursos en `tools/armas_recursos.py`.
- **Colocables (4.20):** `block/Colocables` (lista por id: GRANDE, PILA, MONTON), `ObjetoPuestoBlock` + renderer.
- **Energía (4.19):** `block/energia/*`, `server/Energia`.
- **Enlatar (5.8):** `server/Enlatar` (calor, sellar, sin baño María, estados, botín que empeora, botulismo, revista/librito `conservas`), `server/EnlatarRecipe`, `server/AbrirLataRecipe`, `item/EnlatadoItem` (NBT `imcraft_lata`), `client/EnlatadoClient`; edad congelada `fz` en `Comida`; ajustes `enlatar_*`; recursos `tools/enlatar_recursos.py`.
- **Retales (5.13.0):** `server/Retales` (material por conjunto y pieza; ropa de otros mods por etiqueta `imcraftprof:retal/<mat>` o palabras del id), `server/RetalRecipe` (prenda + tijeras o cuchillo), rasgar en `outfit/OutfitArmorItem`; ítems `retal_*` (el de tela es el trapo); modelos con `tools/mochilas3d.py modelos retales` (texturas en `textures/item/moch3d/`).
- **Mochilas (5.13.1):** paquete `mochila/` (`MochilaItem` Curios «back» + capacidad ITEM_HANDLER, `MochilaInventario` en NBT `imcraft_moch.inv` con filtros de espacios especiales y candado listo (`puedeSacar`), `MochilaMenu` (mano, espalda o piso), `MochilaBlock`/`MochilaBlockEntity` (en el piso), `MochilaEventos` (golpes la gastan sin romperla: rota = no abre; comida adentro, la térmica como hielera; teclas B abrir y N beber), `MochilaRecipe` (parchar con retales + hilo; llenar la de hidratación con botellas), `MochilaRegistro`); datos en `data/Mochilas`; cliente en `client/mochila/`; modelos con `tools/mochilas3d.py modelos mochilas` (`mochila_<id>`, `mochila/<id>_puesta`, `mochila/<id>_piso`). La máquina de coser y el nivel de Costura se revisan en `RecipeLock`. Botín en `ModLoot` (supermercado, motel y retén hacen de tienda de deporte y base militar).
- **Peso de lo que cargas (5.13.2):** `server/Carga` (kg por objeto con caché y `carga_pesos` en ajustes; ropa puesta a la mitad; mochila puesta con descuento de sus mejoras; límite `carga_limite` ± músculo, peso corporal y rasgos; niveles Ligero/Cargado/Muy cargado/Sobrecargado: lentitud, cansancio, caídas y sin correr), `network/CargaPacket`, línea en «Mi personaje», aviso en `HudOverlay` y «Peso: x kg» en todas las descripciones (`ClientEvents`). Mejoras de peso: `data/Mochilas.MEJORAS`, `mochila/MochilaMejoraItem` (correas acolchadas, cinturón de cadera, armazón de aluminio; NBT `imcraft_moch.mej`), coser y descoser en `MochilaRecipe` (coser pide la mesa de costura y, cinturón y armazón, la máquina); se ven puestas (`mochila/mej_*`, `mochila/<id>_armazon`, `tools/mochilas3d.py modelos mejoras`).
- **Vida de las mejoras (5.11):** `item/MejoraItem` (NBT `imcraft_mej`, `vida`, `rota`, `gastar`, `arreglar`), `MesaBlockEntity.activa/gastarMejoras/arreglarMejora` (lo llama `MesaEvents.usar`), reparar en `MesaBlockEntity.limpiar` y `LimpiezaItem`; ajustes `mejoras_*`.
- **Herramientas armadas según su mango (5.12):** `tools/herramientas_mango3d.py` (modelos en `models/item/armada/`, texturas en `textures/item/armada3d/`, modelos vanilla con overrides en `assets/minecraft/models/item/`), propiedades en `client/HerramientaMangoClient`.
- **Gráficos 3D realistas (5.11, en curso):** núcleo `tools/real3d_core.py` (textura propia por modelo, 4 texeles por px, veta y bisel = relieve) + visor `tools/real3d_visor.html`; lote 1 en `tools/componentes3d.py` (`vista` / `modelos`; texturas en `textures/item/comp3d/`).
- **Molino y composta (5.10):** mesa `molino` (`data/Mesas`, `MejorasMesa`), `server/MolerRecipe`, `TriturarRecipe` (hueso), `item/CompostaItem`, `server/Abonado` (tierra abonada); ajustes `composta_*`; recursos `tools/molino_recursos.py`.
- **Compostera (5.9):** `block/compostera/*`; ajustes `composta_*`; compostador vanilla bloqueado en `QuimicaEvents.onComposta`; recursos `tools/compostera_recursos.py`.
- **Ahumador (5.7):** `block/ahumador/*`; banderas `ah` (ahumada) y `qm` (quemada) en `Comida`.
- **Salar y secar (5.6):** `server/SalarRecipe` (`imcraftprof:salar`), `block/secadero/*`, `client/secadero/SecaderoRenderer`; en `Comida`: banderas `sa`/`se`/`rc` del NBT, `factor`, `marcarSal`, `secar`.
- **Sal (5.5):** `server/Sal` (yacimientos por semilla, `YacimientoFeature` + `data/imcraftprof/worldgen` y `forge/biome_modifier/yacimiento_sal.json`, brújula, palangana de Butchery), `server/TriturarRecipe`, `item/BrujulaSalItem`; bloques en `ModBlocks` (`ROCA_SALINA_*`); ajustes `sal_*`.
- **Peso (5.4):** `server/Peso` (NBT del jugador `imcraftprof_peso`; ajustes `peso_*`), `network/PesoPacket`, `item/BasculaItem`; la comida le da grupo y penalización (`Comida.grupo`, `Comida.penalizacion`).
- **Comida que se echa a perder (5.3):** `server/Comida` (NBT `imcraft_com`; ajustes `comida_*` en `KitConfig`; ítem `comida_echada_a_perder`; hora del corte en `WorldServices.powerOutSince`).
- **IDs del modpack:** el usuario exporta `imcraftprof_ids.txt`; pedirlo si hace falta. Sin el usuario: workflow `inspect_mods.yml` con `mods=ids:slug1,slug2` (Modrinth) imprime en el registro items, etiquetas, tipos de receta, clases y dependencias (`gh run view <id> --log | grep -o '@@.*'`); los artefactos no se pueden bajar desde el contenedor. Farmer's Delight 1.3.4 y Butchery 5.3.1: `tools/ids_comida.txt`.
## 4. Lo hecho recientemente (una línea por versión; detalle completo en HISTORIAL §4)

Todo compila; **nada de esto se ha probado en el juego** (el usuario va probando; preguntar y marcar).
- **5.13.4** las 16 mejoras de mochila (`data/Mochilas.MEJORAS`; espacios con clave estable `grupo.i` en `MochilaInventario`; candado con dueño = quien lo cose, se rompe con cizalla o palanca con ruido; doble fondo oculto al revisar la tirada ajena; camuflaje/reflejantes cambian la visibilidad; impermeable; fondo; térmica por espacio; descoser pide sus espacios vacíos); modelos `mochila/<id>_m_<clave>`, `<id>_camo`, `mej_rapido`, `mej_linterna` (`modelos_mejoras2`).
- **5.13.3** mochila rota: se abre y cada 30 s 25 % de que se caiga una pila; bolsa de plástico negra y sábana (botín; sábana en costura) para envolverla en un **bulto** (`mochila/BultoItem`: no se abre, solo en las manos —`MochilaEventos.manos`—, dos si pesa más que tu límite, pesa completo, pose de abrazo `client/mochila/BultoPose`); se desenvuelve solo en la cuadrícula (`MochilaRecipe`).
- **5.13.2** peso de lo que cargas (límite según músculo, peso corporal y rasgos; lento, cansado, caídas, sin correr) y 3 mejoras de peso de la mochila.
- **5.13.1** las 15 mochilas: puestas (Curios, 3D), en la mano o en el piso; espacios especiales; hidratación (llenar en el agua o con botellas, beber con N); térmica; durabilidad y parches; recetas (costura, máquina de coser, nivel) y botín.
- **5.13.0** retales por material al rasgar (con tijeras o cuchillo; a mano solo trapos) y cortar ropa de cualquier mod en la cuadrícula.
- **5.12.1** moldes viejos de la fragua en 3D realista (`componentes3d.py`); ya no quedan gráficos pendientes.
- **5.12.0** herramientas vanilla armadas según su mango y cabeza (`herramientas_mango3d.py`, `client/HerramientaMangoClient`).
- **5.11.0-5.11.3** vida de las mejoras de todas las mesas (rota → repuesto de su mesa); molino 3D animado; gráficos 3D realistas (componentes, latas por grupo, frascos, bloques, 33 mejoras y su versión rota, ícono de peso).
- **5.10.x** molino, sus mejoras y composta con calidad (abona la tierra). **5.9.0** compostera.
- **5.8.x** enlatar (estados de la lata, botulismo, botín que empeora, revista). **5.7.0** ahumador. **5.6.0** salar y secar. **5.5.x** sal de mina.
- **5.4.x** peso corporal (macros, músculo, rasgos). **5.3.x** la comida se echa a perder (refri/congelador con luz, platillos, Farmer's Delight enganchado sin cotejar).
- **5.2.0** cierre de componentes. **5.1.0** armaduras con forro y correas; caña, tijeras, encendedor. **5.0.0** arcos, ballestas, flechas, escudos.
- **4.24.0** armas nuevas. **4.23.x** cabezas de madera, pedernal y piedra; arreglos de autos. **4.22.x** Leyenda. **4.21.x** componentes, rareza, alma, temperamentos. **4.20.x** colocables. **4.19.x** energía casera.

## 5. Ciudades propias (4.0) — resumen
Fases A y B hechas y compiladas, sin probar. Pendientes C (reparto por tipo, emblemáticos y estadios en lotes 4×4, casas `esp_*`, letreros), D (carreteras con retén/aeropuerto) y E (quitar Lost Cities). **El usuario lo dejó pendiente (3-dic).** Estimado de C: 4 entregas de 30-60 min; antes leer el código de A/B y presentar el plan de C1. Detalle: HISTORIAL §6b.

## 6. Pendientes, en orden

1. **Mochilas propias (EN CURSO, luz verde 3-dic, «dos tandas»):** tanda 1 HECHA (5.13.0 retales, 5.13.1 mochilas, 5.13.2 peso de carga + mejoras de peso); **falta que el usuario la pruebe**. **5.13.3 mochila rota + bulto: HECHA** (diseño en `PROPUESTA_MOCHILAS.md` «Mochila rota»). Tanda 2 recorrida: 5.13.4 (mejoras de espacio y protección: las 16 que faltan, incluido el candado con UUID) y 5.13.5 (acceso rápido: teclas, mosquetones, linterna, forro silencioso). Qué revisar al probar: B y N, Shift + clic (ponérsela / piso), espacios especiales, hidratación, térmica, parches, máquina de coser, botín, carga en «Mi personaje». Decisiones de candado y almacenamiento en `docs/PROPUESTA_MOCHILAS.md` (inventario `IItemHandler`, UUID del dueño, succionador solo saca).
2. **Almacenamiento estilo Tom's** (diseñado, después de las mochilas): `docs/PROPUESTA_ALMACENAMIENTO.md`.
3. **Pruebas en el juego (el usuario).** Orden sugerido: 4.21.x (fabricar épicas; `/give` no sirve) → 4.20.x → 4.19.x → comida 5.3-5.10 → 5.11-5.12 → lo viejo (HISTORIAL §7). Ajustar lo que pida. Números míos para afinar en casi todo.
4. **Cotejar en el juego** la olla y la tabla de Farmer's Delight y la palangana de Butchery (enganchadas sin verificar; HISTORIAL 5.3.3 y 5.5.0).
5. **Chicos:** «más frío» del desnutrido con Tough As Nails (5.4); brillo propio perdido en algunas mejoras (5.11.3; solo si se nota); que el usuario corra `/profesion exportar` (IDs de Saros, Handcrafted, Another Furniture, Macaw's, Chipped, FramedBlocks).
6. **Ciudades C-E** (ver §5).

**Ideas posibles, NO pendientes:** `docs/IDEAS.md` (ceniza y estiércol; 10 que se amarran con lo hecho; 10 independientes; desguazar).
