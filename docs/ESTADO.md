# ImCraft: estado del proyecto (para continuar en un chat nuevo)

Última actualización: 3-dic-2026 (10:20). Versión en `main`: **3.3.3**. Trabajo en la rama **`plano-propio`** (nunca `main`): última publicada **5.2.0** (compila; falta probar en el juego, igual que todo desde la 4.19.x).

> **Para Claude en el chat nuevo:** lee ESTADO completo (corto) y `CLAUDE.md`. El detalle de todo lo hecho (versiones 2.x a 5.2.0, rutas y generadores, pendientes viejos, datos técnicos) está en `docs/HISTORIAL.md`: **no lo leas entero**, búscalo con `grep -n` por versión o palabra clave (§3b = dónde está cada cosa en detalle; §4 = cada versión; §6b ciudades; §7 pendientes viejos; §8 datos técnicos). La serie 4.21 se diseña en `docs/PROPUESTA_COMPONENTES.md` (solo lo pendiente; la versión completa original está en `docs/archivo/`). Herramientas: `tools/LEEME.md`.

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
- **Java clave:** `config/KitConfig` (ajustes, `AJUSTES_VERSION` = 18), `data/Temas` (temas y categorías/libritos, `VERSION` = 8), `data/Mesas` (qué se hace en cada mesa), `server/Conocimiento` (intentos, fallas, XP al fabricar), `server/SkillData`, `world/*` (ciudades, servicios, muebles).
- **Serie 4.21 (componentes):** `server/Componentes` (NBT `imcraft_comp`, efectos, re-amarrar, descripción), `server/EnsambleRecipe` (yunque: pieza + palos/mango + amarre, cambiar mango, incrustar), `server/TalladoRecipe` + `item/MangoItem`, `server/Rareza` (maestría, rareza, nombres; `data/imcraftprof/nombres_rareza.json`), `server/Alma` (ligado al alma, humor, maldiciones), `server/Temperamentos` (temperamentos de las épicas, Promesa, rasgos del legendario; mixin `ItemStackTemperamentoMixin`; `item/RestosItem`; tecla R `HabilidadPacket`), `server/Leyenda` (4.22: nivel 11 secreto, SavedData `imcraftprof_leyendas`, títulos, obras), `server/CalidadEvents` (arma toda la descripción), mixins `ItemStackDesgasteMixin` (desgaste) e `ItemFabricadoMixin` (al fabricar: arreglos de ligadas, calidad del mango, maestría/rareza).
- **Taller (5.2):** `server/TallerRecipe` (desarmar en el taller mecánico, afilar, enmangar), `mixin/BallestaCargaMixin`; bautizar en el yunque en `Leyenda.onYunque`.
- **Armaduras con forro y correas (5.1):** `server/Armaduras` (NBT `imcraft_arm`), `server/ArmaduraRecipe`. **Caña, tijeras y encendedor (5.1):** `server/UtilRecipe` (efectos en `Tiro`), `mixin/CanaPicadaMixin`.
- **Tiro y escudos (5.0):** `server/Tiro` (NBT `imcraft_tiro` en bow/crossbow/arrow/shield vanilla: tensión, flechas, escudo), `server/TiroRecipe`, `item/TallaItem` (duela, culata), `mixin/FlechaRecogidaMixin`.
- **Armas nuevas (4.24):** `item/ArmaItem` (SwordItem; garrote, lanza, machete, cuchillo, mazo), `server/Armas` (refuerzos del garrote, punta de cuchillo, empujón del mazo, destazar), formas de molde en `Fragua.ARMA`; recursos en `tools/armas_recursos.py`.
- **Colocables (4.20):** `block/Colocables` (lista por id: GRANDE, PILA, MONTON), `ObjetoPuestoBlock` + renderer.
- **Energía (4.19):** `block/energia/*`, `server/Energia`.
- **IDs del modpack:** el usuario exporta `imcraftprof_ids.txt`; pedirlo si hace falta.

## 4. Lo hecho recientemente (resumen; cada versión completa en HISTORIAL §4)

Todo compila; **nada de esto se ha probado en el juego**.
- **5.2.0** **cierre de componentes**: desarmar (objeto + desarmador en el taller mecánico: metal para refundir, mango, forro y correas; no legendarias, ni con temperamento, ni ligadas; las épicas sin temperamento sí, aprobado por el usuario 3-dic), afilar (piedra de afilar: +0.5 daño y +10 % minado por 100 usos), enmangar atizador/desarmador/cizalla; rareza de arcos (tensión, precisión) y armaduras (menos cansancio); «ligada al alma» como rasgo del legendario; bautizar en el yunque; mango de hueso, cuerda de fibra y carga de la ballesta según su tensión. Números míos para afinar (HISTORIAL §4).
- **5.1.0** **armaduras con forro y correas** (la pieza de placas sale sin ellos; se ponen en costura; las correas se aflojan con los golpes y se reajustan con la pieza sola) y **caña, tijeras y encendedor** por componentes (vara tallada + hilo + anzuelo; 2 hojas de tijera + remaches; pedernal + eslabón de chispa). Recetas vanilla desactivadas. Números míos para afinar (HISTORIAL §4).
- **5.0.0** **arcos, ballestas, flechas y escudos** por componentes (entrega 6 completa): duela y culata talladas (hacha/cuchillo + tronco + 1 o 2 palos), tendón (destazar). Arco = duela + hilo/tendón (la madera da la tensión: más daño y alcance, tensa más lento); ballesta = culata + varilla forjada + placa + cuerda (el metal da la tensión); flechas = punta (pedernal, pepita, púa forjada) + astil (palo o mango corto) + pluma opcional (daño, desvío, se recuperan y conservan sus componentes); escudo = 6 tablones + cuero/trapo + placa opcional (desgaste y tiempo para cubrirse tras un hachazo). Recetas vanilla desactivadas. Números míos para afinar (HISTORIAL §4).
- **4.24.0** **armas nuevas** (entrega 5 completa): machete, cuchillo, mazo y lanza de hierro/acero/oro/netherita (moldes nuevos en la fragua + mango en el yunque; mazo y lanza con mango largo o 3 palos), lanza de madera (hacha + mango largo), lanza de pedernal (mango largo + pedernal + amarre), lanza con cuchillo amarrado y garrote (mango largo, con clavos o púas). Lanza +0.5 de alcance; machete corta plantas y barre; mazo rompe escudos y empuja; cuchillo destaza (más carne y cuero) y talla como el hacha. Íconos provisionales vanilla. Números míos para afinar (HISTORIAL §4).
- **4.23.3** **piedra labrada**: cabezas de piedra en la mesa de trabajo (pico + roca, pizarra o piedra negra; mismos acomodos), calidad de albañilería, una arriba del pedernal. Entrega 3 (madera y piedra) terminada.
- **4.23.2** arreglo: los zombies pegados al auto ya le pegan a quien va adentro (primero rompen refuerzo de ventanas o vidrio); antes no alcanzaban por lo ancho del auto.
- **4.23.1** arreglo: agachado + clic a un auto con refuerzo, desarmador, soplete, manguera o vidrio en la mano ya no lo recoge (Vehicle Restored); el clic va a los refuerzos.
- **4.23.0** **cabezas de madera y pedernal**: cabezas talladas (banco de carpintero: hacha + tablones; el acomodo da la forma) y de pedernal (a mano); se ensamblan con palos o mango (+ amarre) en la mesa de trabajo y salen herramientas de madera/piedra con calidad y componentes. Recetas vanilla de madera y piedra desactivadas.
- **4.22.2** **bautizar obras**: `/bautizar <nombre>` (solo lo ven las leyendas) con una obra suya en la mano → legendaria (dorado, 3 propiedades mayores, 1 rasgo visible), nombre «<nombre> — obra de <leyenda>», anuncio. 3 por reinado (`leyenda_bautizos`). No con objetos con temperamento. Ya está completa la Leyenda.
- **4.22.1** **diario de la leyenda**: cualquiera lo lee (Shift + clic derecho), no da experiencia; «Discípulo de <leyenda>» (+10 % de experiencia en esa habilidad) o, solo para su descendiente (el mismo jugador en otra vida, ya muerta la leyenda), «Sucesor de <leyenda>» (+20 %). Una vez por diario; título junto al nombre.
- **4.22.0** **Leyenda** (núcleo): nivel 11 secreto (7 350 de experiencia sobre el 10, `experiencia_leyenda`), 1 viva por habilidad; al nombrarse congela a los demás; anuncio y título «[Leyenda de la herrería]» en chat y lista; al morir lo pierde (el lugar queda libre pero el 11 sigue oculto). Sus obras: 2 encantamientos +1, nunca peor que «buena», «Obra de la leyenda <nombre>».
- **4.21.8** **Sed de sangre** (crece matando; sin matar susurra y muerde), **Pereza** (al triple, con descansos de 5 s), **Nostalgia** (rinde según su bioma natal) y **Lealtad** (mejor con amigos cerca; bono contra lo que mató a un amigo). Ya están los 10 temperamentos.
- **4.21.7** **Celos** (fiel gana daño; traicionada desgasta a la otra), **Cobardía** (tiembla; Valiente con 25 jefes), **Rencor** (recuerda quién te mató; se amarga) y **Vanidad** (luce con gente; gastada no se ensucia). Solo en objetos de mano.
- **4.21.6** la **Codicia** (+4 daño oculto, 10 000 de vida; tecla R «Generosidad» cura por su vida; a 100 de codicia oculta se revela, se liga al alma y te quita vida y comida cada 30 s; se redime con 20 h sin golpear con ella).
- **4.21.5** temperamentos de las épicas (base: 30 %, 1 por servidor, tecla R) y la **Promesa** (+5 daño oculto, vida oculta que crece 0.5 % cada 10 min, tristeza y consuelo, despierta legendaria con rasgo; si se rompe deja «Restos de <nombre>», 13 ítems con gráfico). Nombres estilo RPG en `nombres_rareza.json`.
- **4.21.4** ligadas de burla con humor oculto (0-100): regresan y maldicen si las regalas, guardas, quemas o destruyes; se resisten a arreglos según su humor (3er intento = Berrinche). Nada sale en la descripción.
- **4.21.3** ligado al alma: burla (mala, poco daño, muy dura; nombre de «los que nunca te abandonan») y 5 % de las épicas. No se pierde al morir; mensaje de «descendiente de <creador>».
- **4.21.2** maestría (nivel 9-10: encantamientos propios) y rareza (común a épico; propiedades; experiencia ×3/×8/×20; anuncio; nombres serios y de burla editables). Incrustar diamante conserva todo.
- **4.21.1** tallado: mangos corto/largo/forrado por madera y calidad (carpintería), categoría y librito «Tallado», ensamble con mango y cambiar mango. Mangos aún con modelo de palo.
- **4.21.0** componentes: hoja/mango/amarre en NBT; ataque, minado, desgaste, hoja frágil que se parte, amarres que se zafan, re-amarrar.
- **4.20.0-4.20.5** objetos colocables (agachado + clic derecho: GRANDE, PILA, MONTÓN) y 66 ítems a 3D.
- **4.19.0-4.19.3** energía casera (panel, molino, pedal, baterías), arreglos de fragua, piezas al rojo colocables, carreteras sin escalones.

## 5. Ciudades propias (4.0, rama `plano-propio`) — resumen
Fases A (plano) y B (calles, caminos, ríos, lagos, reparto por lote, `CiudadPlacer`) **hechas y compiladas; faltan probar en el juego**. Pendientes: **C** (reparto por tipo, emblemáticos y estadios en lotes 4×4, casas especiales `esp_*`, letreros), **D** (carreteras con retén/aeropuerto), **E** (quitar Lost Cities). Detalle completo, configuración y vistas previas: `docs/HISTORIAL.md` §6b.

## 6. Pendientes, en orden de importancia

1. **Pruebas en el juego (el usuario).** El usuario **sí va probando** (los arreglos de autos 4.23.1-4.23.2 salieron de sus pruebas): preguntarle qué ya probó y marcarlo aquí; no repetir «nada probado». Lo nuevo seguro sin probar: 4.24.0, 5.0.0, 5.1.0 y 5.2.0. Orden: 4.21.x (ensamble, mangos, rareza, ligadas, temperamentos: `/give` no sirve, hay que fabricar épicas) → 4.20.x (colocables, modelos 3D) → 4.19.x (energía, fragua, carreteras) → lo viejo marcado «falta probar» (HISTORIAL §7, ciudades 4.0 A/B y 4.1-4.18). Ajustar lo que pida.
2. **Temperamentos de las épicas: los 10 hechos (4.21.5-4.21.8)**, falta probarlos y afinar números (varios los puse yo: ver HISTORIAL §4 de cada versión). Nombres editables en `nombres_rareza.json`.
3. **Leyenda: hecha (4.22.0-4.22.2)**; falta probarla. Bautizar en el yunque y «ligada al alma» como rasgo del legendario: hechos en 5.2.0. Números míos para afinar: 3 bautizos por reinado, sin libro hacia el 11, mensajes de discípulo/sucesor.
4. **Madera y piedra** (entrega 3): **hecha** (4.23.0 y 4.23.3); falta probarla. **Armas nuevas** (entrega 5): **hecha** (4.24.0); falta probarla. **Arcos, ballestas, flechas y escudos** (entrega 6): **hecha** (5.0.0); falta probarla. **Armaduras, caña, tijeras y encendedor** (entrega 7): **hecha** (5.1.0); falta probarla. **Cierre** (desarmar, afilar, enmangar, rareza de arcos y armaduras, alma en legendario, bautizar en el yunque, hueso, fibra, carga de ballesta): **hecho** (5.2.0); falta probarlo.
5. **Modelos 3D** de mangos, cabezas y herramientas según su mango (entrega 4; solo cuando el usuario los pida).
6. **Sistema de componentes cerrado (5.2.0).** Solo queda la **entrega 4 (modelos 3D)**, cuando el usuario la pida: mangos, cabezas, herramientas armadas, armas nuevas, piezas de tiro y moldes nuevos (hoy todos con íconos provisionales vanilla). Lo siguiente sugerido al usuario: **comida** (punto 8) y después **ciudades** C-E (punto 7, con plan propio antes de codear).
7. **Ciudades propias:** fases C (reparto por tipo, emblemáticos, estadios, casas especiales, letreros), D (carreteras con retén y aeropuerto) y E (quitar Lost Cities).
8. **Comida** (ahumador, salar, deshidratar, enlatar) y compostera (HISTORIAL §4, 4.12.0).
9. Que el usuario corra `/profesion exportar` (IDs de Saros, Handcrafted, Another Furniture, Macaw's, Chipped y FramedBlocks).
