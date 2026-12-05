# Qué desbloquea cada nivel de cada habilidad (estado al 4-dic-2026, v5.18.0) y propuesta de balance

Hecho para el árbol de misiones de FTB Quests (misiones ocultas según nivel). **Lo duro de §7-§8 ya está codeado en la 5.19.1** (`server/Requisitos`, tabla `requisitos_nivel`); lo suave queda para las misiones (5.20). Los niveles iniciales y el peso van en la 5.19.2.

## 0. Cómo funcionan hoy los niveles (sacado del código)

Hay dos tipos de «desbloqueo»:

- **Duro (no se puede sin el nivel):** `almacen/AlmacenRegistro.REQUISITOS` (todo el almacenamiento y los tubos), mochilas con `costura` en `data/Mochilas`, desarmar autos (`DesguaceAuto`, Mecánica 2), refuerzos de acero del auto (`RefuerzosAuto`, Mecánica 3), chasis y soldar autos grandes (`RecipeLock`, Mecánica 10 + Herrería 10).
- **Suave (se puede, pero mal):**
  - minerales: sin el nivel se pica al 15 % de velocidad (`Skills.ORE_LEVELS`);
  - armas de metal: castigo sin el nivel de Combate (`SkillEvents.requiredCombat`);
  - fallas al fabricar (`Conocimiento.falla`): cada nivel cuenta como 2 intentos.
- **Apagado:** `recetas_bloqueadas` (revista o nivel) está desactivado desde la 4.14 («nada se bloquea del todo, prueba y error»). Sus reglas siguen en `KitConfig.defaults()`, pero no hacen nada.
- **Pasivo:** el bono de cada nivel (`data/Skills`), la calidad de mangos y cabezas (Carpintería y Albañilería ÷ 3), la calidad en la fragua (Herrería), la maestría (encantamientos a nivel 9 y 10) y la Leyenda (nivel 11 secreto).

### Fallas al fabricar según el nivel (sin revistas ni intentos previos; `Temas.falla_inicial` y `baja_por_intento`)

| Nivel | Dificultad 1 (carpintería, costura, cocina, huerto, carbón, pesca y caza) | Dificultad 2 (herrería, mecánica, albañilería, química, almacenes, cocina elaborada) | Dificultad 3 (electrónica, medicina, explosivos, armas, herrería avanzada) |
|---|---|---|---|
| 0 | 95 % | 98 % | 99 % |
| 1 | 26 % | 51 % | 72 % |
| 2 | 7 % | 27 % | 53 % |
| 3 | 0 % | 14 % | 39 % |
| 4 | 0 % | 7 % | 28 % |
| 5 | 0 % | 4 % | 21 % |
| 6 | 0 % | 0 % | 15 % |
| 8 | 0 % | 0 % | 8 % |
| 10 | 0 % | 0 % | 4 % |

La profesión que trae el tema nunca falla en él (`Temas.profesiones`).

## 1. Lista actual por habilidad y nivel (solo lo duro y lo suave con número)

| Habilidad | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8-9 | 10 |
|---|---|---|---|---|---|---|---|---|---|
| **Mecánica** | juntas para tubo, trampa para ratas | toma del almacén, tubo de vidrio, desarmar autos, gabinete (+Herr. 4) | terminal directa, candado de bodega, contador de rodillos, refuerzos de acero del auto, cámara fría (+Elec. 4), terminal de mano (+Elec. 5) | terminal de red, contenedor grande (+Herr. 6), congelador (+Elec. 5) | compresor de aire (+Elec. 2), succionador (+Elec. 3) | prensa compactadora | bóveda industrial (+Herr. 6, Elec. 4) | — | chasis y soldar autos grandes (+Herr. 10) |
| **Herrería** | — | escuadras de hierro, tubo de metal | marco de varillas | barra de cierre, gabinete | lámina acanalada, esquinero de fundición | contenedor grande, bóveda | — | — | chasis (+Mec. 10) |
| **Electrónica** | — | manómetro, compresor | bobina de cobre, succionador | cámara fría, bóveda | congelador, terminal de mano | — | — | — | — |
| **Carpintería** | — | fuelle de pedal | arcón de tablones | — | — | — | — | — | — |
| **Costura** | — | mochila de herramientas | mochila de excursionista | — | mochila de montañismo | — | — | — | — |
| **Minería** (suave) | cobre | hierro, cuarzo | oro, redstone, lapislázuli | — | diamante, esmeralda | — | netherita | — | — |
| **Combate** (suave) | — | armas de hierro | — | armas de diamante | — | armas de netherita | — | — | — |
| Cocina, Química, Primeros auxilios, Albañilería, Agricultura, Pesca, Tala, Atletismo, Puntería | — | — | — | — | — | — | — | — | — |

Además, para todas las que fabrican: a nivel 9 y 10 las cosas de calidad pueden salir con maestría (encantamientos), y con XP pasada del 10 se gana la Leyenda (nivel 11 secreto).

## 2. Qué no está balanceado

1. **Casi todo lo que pide nivel es del almacenamiento** (5.14-5.18). Fuera de eso solo piden nivel tres mochilas, los autos y los minerales y armas, que son suaves.
2. **Nueve habilidades no desbloquean nada en ningún nivel**: Cocina, Química, Primeros auxilios, Albañilería, Agricultura, Pesca, Tala, Atletismo y Puntería. Con misiones según nivel, esos capítulos quedarían vacíos.
3. **La energía no pide nivel.** El generador armado, la caldera de vapor, la planta de biodiésel y el biogás se hacen sin nivel; solo fallan más. En cambio, un compresor pide Mecánica 5 + Electrónica 2. Lo grande de energía es más fácil que lo grande de bodega.
4. **Los niveles 7 a 9 casi no dan nada nuevo** (solo la bóveda, la netherita y la maestría a nivel 9). Después del 6 se sube «por subir».
5. **Los niveles iniciales de las profesiones no cuadran con su oficio** (`Skills.STARTING`):
   - el carpintero empieza con Tala 2 y Carpintería 0, así que no puede hacer el arcón (Carpintería 3);
   - el electricista y el ingeniero empiezan con Minería 1 y Electrónica 0;
   - el mecánico y el reparador empiezan con Mecánica 0.

   (Como su profesión trae el tema, no fallan, pero sí se topan con los requisitos duros.)
6. **Choque de filosofía:** desde la 4.14 «nada se bloquea del todo», pero el almacenamiento sí bloquea. Hay que decidir una regla para todo.
7. **Puntería** solo sube daño; las reglas que pedían Puntería 3 (ballesta) y 5 (mesas de TaCZ) están apagadas.

## 3. Propuesta (para decidir)

**Regla general:**

- **Niveles 1-6 = aprender cosas nuevas.** Desbloqueo duro solo en lo grande (máquinas, contenedores, mochilas grandes); en lo chico, solo fallas.
- **Niveles 7-10 = hacerlas mejor.** Sin fallas, mejor calidad, maestría a 9-10, Leyenda.
- **Cada oficio que fabrica tiene al menos un «hito» en 1, 2, 3, 4 y 6**, para que su capítulo de misiones tenga algo que abrir en cada nivel.

**Hitos propuestos** (los que ya existen se quedan igual; ✚ = nuevo requisito):

| Habilidad | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| **Electrónica** | ✚ multímetro, termopar, generador de pedal | manómetro, ✚ panel solar, anemómetro | bobina, ✚ banco de baterías, molino de viento, regulador | cámara fría, ✚ inversor, seguidor solar, alternador de la rueda | congelador, terminal de mano, ✚ centralita | ✚ transferencia automática, prensa eléctrica |
| **Mecánica** | juntas, trampa | toma, tubo de vidrio, desarmar autos, ✚ pinzas de batería | terminal, candado, acero del auto, ✚ generador armado (bastidor) | terminal de red, contenedor, ✚ turbina de río, motor diésel | compresor, succionador, ✚ generador de biogás, turbo | prensa compactadora, ✚ agitador del reactor |
| **Herrería** | ✚ moldes de barro | escuadras, tubo de metal, ✚ moldes de metal | marco de varillas, ✚ herramientas de hierro | barra, gabinete, ✚ armaduras de metal | lámina, esquinero, ✚ caldera de vapor, depósito grande | contenedor, bóveda, ✚ acero; ✚ diamante y netherita a 7 |
| **Carpintería** | ✚ tallar mangos y cabezas de madera | fuelle de pedal, ✚ banco de carpintero | arcón, ✚ refuerzos de madera del auto | ✚ duela y culata (arcos y ballestas) | ✚ rueda hidráulica, molino de aceite de piedras | ✚ prensa de tornillo, secadero grande (si se hace) |
| **Costura** | ✚ parches, bolsa de trapos | mochila de herramientas, ✚ morral, lona | excursionista, ✚ correas y bolsillos | ✚ mochila de cuero, forro de armaduras | montañismo, ✚ cinturón y armazón | ✚ doble fondo, candado de mochila |
| **Cocina** | ✚ salar | ✚ secar, ahumar | ✚ enlatar y frascos | ✚ comida elaborada (pastel, galletas…) | ✚ olla exprés | ✚ guisos de Farmer's Delight avanzados |
| **Química** | ✚ jabón y lejía | ✚ etanol | ✚ biodiésel a mano, glicerina | ✚ pólvora negra | ✚ reactor y decantador | ✚ explosivos (TNT, cargas) |
| **Primeros auxilios** | vendas (como hoy, sin nivel) | ✚ férula | ✚ curar infecciones | ✚ medicinas de First Aid | — | ✚ instrumental, cirugía |
| **Albañilería** | ✚ ladrillos, cabezas de pedernal | ✚ hornos | ✚ vidrio | ✚ cal y cemento | — | ✚ piedra labrada fina |
| **Agricultura** | ✚ compostera | ✚ abono | ✚ molino | ✚ biodigestor | — | — |
| **Puntería** | — | — | ✚ ballesta (regla vieja) | — | ✚ mesas de armas de TaCZ (regla vieja) | — |
| **Tala, Pesca, Atletismo, Combate, Minería** | se quedan pasivas (bono y suave); sus misiones son de «hazlo», no de nivel | | | | | |

**Arreglar niveles iniciales:**

| Profesión | Hoy | Propuesta |
|---|---|---|
| Carpintero | Tala 2 | Carpintería 1 + Tala 1 |
| Electricista | Minería 1 | Electrónica 1 |
| Ingeniero | Minería 1 | Electrónica 1 + Mecánica 1 + Albañilería 1 |
| Mecánico | Mine. 1, Cost. 1, Herr. 1 | Mecánica 1 + Herrería 1 |
| Reparador | Mine. 1, Cost. 1, Comb. 1, Herr. 1 | Mecánica 1 + Electrónica 1 + Carpintería 1 |
| Chef | Cocina 3 | igual |
| Doctor | Primeros auxilios 3 | igual + Química 1 |
| Bombero | Tala 1, Atletismo 1, Combate 1 | igual (y quitarle el tema de química, que no cuadra) |

**Cómo encaja con las misiones:** cada hito es una misión que aparece al llegar al nivel («Carpintería 3: ya puedes armar un arcón… ¿de qué está hecho?»). La pista dice qué se puede intentar ahora, no la receta ni lo que viene después. De 7 a 10 las misiones son de calidad («haz una herramienta excelente») y el capítulo secreto de la Leyenda queda aparte.

## 4. Dudas para el usuario

1. ¿Regla «1-6 aprender, 7-10 hacerlo mejor»?
2. ¿Duro solo en lo grande y fallas en lo chico, o duro en todo lo de la tabla?
3. ¿Se arreglan los niveles iniciales como en la tabla?
4. ¿Algún hito que mover de nivel?

## 5. Recomendación de Claude (4-dic 18:25, pedida por el usuario; espera «dale»)

1. **Sí a «1-6 aprender, 7-10 hacerlo mejor».** De 7 a 10: sin fallas, mejor calidad, menos accidentes; maestría a 9-10; Leyenda en 11.
2. **Mixto:**
   - **Duro solo donde se abre un sistema o algo grande**: máquinas (generador, caldera, reactor, turbina, biogás, compresor), contenedores grandes, mochilas grandes y autos.
   - **Lo chico y lo que se gasta, solo con fallas** (comida, jabón, vendas, mangos, ladrillos…), como dice la regla de la 4.14. Su misión se abre con el nivel como sugerencia: «ya te sale bien».
3. **Sí a arreglar los niveles iniciales** (tabla de §3). **Decidido por el usuario (4-dic 18:29): el oficio propio empieza en nivel 1, no en 2.**
4. **Ajustes a la tabla para que sea parejo:**
   - **Arcón de tablones:** baja de Carpintería 3 a 1. Guardar cosas no debe estar bloqueado al empezar.
   - **Mecánica:** no sumarle más de un hito por nivel; lo nuevo de energía se reparte con Electrónica y Herrería.
   - **Tope de 6 hitos** por habilidad.
5. **Mover todos los requisitos a una sola tabla en ajustes** (`requisitos_nivel`, editable sin recompilar). Junta `AlmacenRegistro.REQUISITOS`, la costura de las mochilas y los de autos, para afinar el balance después de probar.
6. **Orden de entregas:**
   - **5.19.0:** sin grupos de FTB Teams + etiquetas de nivel para las misiones.
   - **5.19.1:** tabla única de requisitos, hitos nuevos y niveles iniciales (con `AJUSTES_VERSION`, para que los mundos viejos los reciban).
   - **5.19.2:** generador de misiones (SNBT) con los capítulos y los hitos.

## 6. Peso de lo que cargas: decisiones del usuario (4-dic 18:32) para la 5.19.1

- **Mochila en la mano (cualquiera de las dos), corregido 18:35:** pesa el **75 %** de su peso total (ella + contenido + agua), **sin** el descuento de sus mejoras (correas, cinturón y armazón no trabajan en la mano). **Rota o envuelta en bulto: completa. En el inventario: completa.** (`server/Carga.total` / `mochila(st, puesta)`; ajuste `carga_mochila_mano` = 0.75.) La desventaja de pelear ya existe sola: la mochila ocupa la mano (sin arma, sin armas de dos manos y, si va en la otra mano, sin escudo); no se agrega castigo extra.
- **Atletismo NO sube el límite de peso** («un atleta es rápido, no necesariamente fuerte»). Se queda como velocidad.
- **Bono de carga por profesión física (aprobado):** bombero, obrero y veterano +3 kg; guardia y leñador +2 kg. Va en ajustes (`carga_profesion`, editable) y en `Carga.limite`.

## 7. Reparto de recetas por nivel (propuesta 4-dic 18:36; espera «dale»)

Notación:
- **Negritas = duro:** no se puede sin el nivel.
- **Texto normal = suave:** se puede antes, pero falla mucho; su misión aparece en ese nivel.

Reglas:
- Lo del 7 al 10 es «hacerlo mejor»: sin fallas, calidad, encantamientos a 9-10 y la Leyenda en 11.
- Excepciones duras arriba del 6: netherita (Herrería 7), bóveda (Mecánica 7) y chasis (Mecánica 10 + Herrería 10).
- Lo que pide dos habilidades lleva la segunda entre paréntesis.

| Habilidad | 1 | 2 | 3 | 4 | 5 | 6 | 7+ |
|---|---|---|---|---|---|---|---|
| **Carpintería** | mangos, cabezas de madera, garrote, lanza de madera, vara, escaleras, losas, cercas, letreros, tazón, cofre, barril, **arcón de tablones** | puertas, trampillas, portones, andamio, huacal, **fuelle de pedal** | refuerzos de madera del auto, barcos, librero, atril | duela, culata, mesa de flechas | **rueda hidráulica** | **prensa de tornillo**, mesa de cartografía, soporte de armaduras | — |
| **Costura** | parches, aguja, bolsa de trapos, sábana | morral, mochila de lona, cosas de cuero, bolsa, correas acolchadas, bolsillos extra, **mochila de herramientas** | mandil, manopla, orejeras, delantal, gorro, bata, bolsa térmica, compartimento de papeles, portacantimplora, mosquetones, **mochila de excursionista** | mochila de cuero, forro y correas de armaduras, forro impermeable, fondo reforzado, bolsa MOLLE, bolsa rápida, portaarma | forro silencioso, camuflaje, reflejantes, **mochila de montañismo**, **cinturón de cadera**, **armazón de aluminio** (con máquina) | ropa completa, telar, candado de mochila, **doble fondo** | — |
| **Cocina** | pan, salar, fogata | secar, ahumar, sopas y guisos | enlatar, frascos, ahumador | repostería: pastel, pay, galletas | zanahoria y manzana doradas | platillos avanzados de Farmer's Delight | — |
| **Química** | sebo, lejía, jabón | etanol | biodiésel a mano, glicerina | salitre, pólvora negra, pociones | **reactor, decantador y tanque grande** | **TNT y cargas de fuego**, fuegos artificiales | — |
| **Primeros auxilios** | vendas, curitas, té de tila | férula, pomada para quemaduras, gotas | analgésicos, complejo B, carbón activado, inhalador | antibióticos, medicinas de First Aid | **instrumental**, **soporte de pociones** | **inyectores (morfina, adrenalina)**, **desfibrilador** | — |
| **Albañilería** | ladrillos, piedra, cabezas de pedernal | hornos, ladrillo refractario | vidrio y paneles | cal viva, cemento, concreto | **alto horno** | piedra labrada fina | — |
| **Herrería** | moldes de barro, pepitas, lingotes, clavos, remaches, cadena, cubeta | **tubo de metal**, escuadras, moldes de metal, electrodos, cuchillo, machete, lanza de hierro, barrotes, faroles | herramientas de hierro, cizalla, desarmador, tijeras, yunque, caldero, tolva, marco de varillas | armaduras de hierro y cota, **gabinete** (Mec. 2), **barra de cierre**, **soplete** | **caldera de vapor**, **depósito grande**, lámina acanalada, esquinero, acero | **contenedor grande** (Mec. 4), diamante y titanio | **netherita** (7); **chasis** (10, Mec. 10) |
| **Mecánica** | juntas, refacciones, resortes, generador de pedal, **trampa para ratas** | llave, martillo, bidón, **toma del almacén**, **tubo de vidrio**, **desarmar autos** | **terminal directa**, **candado de bodega**, contador de rodillos, **refuerzos de acero del auto**, **generador armado** | motores de autos, radiador, filtro de aire, **terminal de red**, **turbina de río**, motor diésel | turbo, prefiltro, **compresor** (Elec. 2), **succionador** (Elec. 3), **generador de biogás** | freno de tormenta, volante de inercia, aspas de fibra, **prensa compactadora**, agitador del reactor | **bóveda** (7; Herr. 6, Elec. 4); **chasis** (10) |
| **Electrónica** | multímetro, termopar, antorcha de redstone, palanca, gancho | anemómetros, repetidor, comparador, lámpara, pinzas de batería, **manómetro**, **panel solar** | regulador, celda solar, pistones, observador, dispensador, **bobina de cobre**, **banco de baterías**, **molino de viento** | seguidor solar, devanado, ventilador eléctrico, **cámara fría** (Mec. 3), **inversor** | **congelador** (Mec. 4), **terminal de mano** (Mec. 3), **centralita**, arranque eléctrico | sensores, **transferencia automática**, **prensa eléctrica** | — |
| **Agricultura** | harina de hueso, **compostera** | abono, tintes | **molino** | **biodigestor** | — | — | — |
| **Tala** | carbón vegetal | **carbonera** | — | — | — | — | — |
| **Pesca** | caña | trampas y redes | — | — | — | — | — |
| **Puntería** | arco, flechas | — | **ballesta**, flechas especiales | recarga de munición | **mesas de armas de TaCZ** | armas de fuego | — |
| **Minería** (suave, como hoy) | cobre | hierro, cuarzo | oro, redstone, lapislázuli | — | diamante, esmeralda | — | netherita (7) |
| **Combate** (suave, como hoy) | — | armas de hierro | — | armas de diamante | — | armas de netherita | — |
| **Atletismo** | velocidad (pasiva) | | | | | | |

### Requisitos duros por habilidad (balance)

| Habilidad | Hoy | Propuesta |
|---|---|---|
| Mecánica | 15 | 16 |
| Herrería | 9 | 9 |
| Electrónica | 5 | 12 |
| Carpintería | 2 | 4 |
| Costura | 3 | 6 |
| Química | 0 | 2 |
| Primeros auxilios | 0 | 4 |
| Albañilería | 0 | 1 |
| Agricultura | 0 | 3 |
| Tala | 0 | 1 |
| Puntería | 0 | 2 |
| Cocina | 0 | 0 (todo es comida: solo fallas) |

Las piezas chicas del almacenamiento (escuadras, marco de varillas, lámina, esquinero, contador de rodillos, juntas) pasan a suaves: solo fallas. Cuenta = requisitos duros donde esa habilidad es la principal. Los oficios del almacenamiento y la energía (Mecánica, Herrería, Electrónica) quedan arriba, porque ahí están las máquinas. Los demás tienen al menos un objetivo grande y una misión en cada nivel del 1 al 4.

## 8. Vanilla y otros mods por nivel (propuesta 4-dic 18:40; espera «dale»)

Misma notación: **negritas = duro**; lo demás, suave (solo fallas). Lo que no aparece aquí sigue como hoy: básico (nadie falla) o el tema que le dan sus palabras o su mod (`Temas`). Para que esto funcione, la tabla única `requisitos_nivel` (5.19.1) debe aceptar cualquier mod y comodines (`tacz:*`, `vehicle_restored:*_engine`).

| Grupo | Reparto |
|---|---|
| **Vanilla: herramientas y armaduras** | Madera y piedra: básico. Hierro, oro y cota: Herrería 3 (armaduras: Herr. 4). Diamante: Herr. 6. **Netherita: Herr. 7** (y la mesa de herrería, que hace la mejora a netherita: Herr. 6). Escudo: Carpintería 2. Arco: Puntería 1. **Ballesta: Puntería 3**. Catalejo: Herr. 3. |
| **Vanilla: redstone** | Antorcha, palanca, botón, placa, gancho: Electrónica 1. Repetidor, comparador, lámpara, brújula, reloj, sensor de luz: Elec. 2. Pistones, observador, dispensador, soltador, tolva: Elec. 3. Pistón pegajoso, bloque musical, tocadiscos, sensores sculk: Elec. 4. |
| **Vanilla: transporte** | Rieles y vagoneta: Mecánica 2. Rieles con energía, detector y activador: Mec. 3. Barcos: Carpintería 3. |
| **Vanilla: bloques** | Hornos: Albañilería 2. **Alto horno: Alb. 5**. Ladrillos, vidrio, concreto, piedra pulida: Alb. 1-4, como en §7. Madera (escaleras, puertas, cercas): Carpintería 1-2. Camas, alfombras, estandartes: Costura 1. Telar: Costura 2. |
| **Vanilla: lo mágico** | Soporte de pociones: Primeros auxilios 5. Mesa de encantamientos: Química 6. Yunque: Herr. 3. Faro (beacon), cristal del End: sin cambio (raros por sí mismos). |
| **TaCZ** | Recarga de munición y cajas de munición: Puntería 4. Accesorios: Punt. 4. **Mesa de armero (`gun_smith_table`): Punt. 5 + Herrería 4**. **Mesas `workbench_a/b/c`: Punt. 5 / 6 / 7**. **Ojo:** las armas salen todas como un solo objeto (`modern_kinetic_gun`) desde la mesa de TaCZ, con su propia ventana; repartir arma por arma (pistola 5, rifle 6, francotirador 7) depende de si esa ventana avisa al fabricar. **Hay que verificarlo en el código de TaCZ 1.2.0** antes de prometerlo; si no, se reparte por mesa. |
| **Marbled's Arsenal** | Hule: Química 2. Boina y casco de combate: Costura 2 / Herrería 3. Ghillie: Costura 3. Máscaras de gas y filtro: Química 3 + Costura 2. Portaplacas ligero: Costura 4. Placa de blindaje: Herrería 5. **Portaplacas pesado, antimotines, SWAT, militar, invierno: Costura 5 + Herrería 4**. **Hazmat: Costura 5 + Química 4**. **Juggernaut: Herrería 7 + Costura 5**. |
| **mcore** | Acero: Herrería 5. **Titanio: Herr. 6**. |
| **Vehicle Restored** | Llave, martillo, gato, cono: Mecánica 1. Bidón, bidón industrial: Mec. 2. Ruedas: Mec. 3. **Mesa de vehículos (`workstation`): Mec. 3**. **Motores chicos de hierro y oro: Mec. 3; grandes: Mec. 4; de diamante: Mec. 5; de netherita: Mec. 6; eléctricos: Mec. 5 + Electrónica 4**. Bomba, tubería, mezclador, extractor de fluidos: Mec. 4. **Taller avanzado, surtidor de gasolina, tambo industrial: Mec. 6**. Vehículos chicos (moto, cuatrimoto, carrito): Mec. 3-4 por su mesa; **autos grandes: chasis, Mec. 10 + Herr. 10 (como hoy)**. Tanque, helicóptero y avión: dejarlos fuera del modpack o solo de botín. |
| **Steelhold** (cajas fuertes) | Llave, puerta y trampilla con llave: Mecánica 3. Caja fuerte básica: Herrería 3. **Reforzada: Herr. 5. De banco: Herr. 6. Bóveda: Herr. 7** (y sus juegos de mejora, igual). |
| **Tough As Nails** | Cantimplora de cuero y ropa de lana u hojas: Costura 1. Cantimploras de cobre y hierro: Herrería 2; de oro: Herr. 3; de diamante: Herr. 6; de netherita: Herr. 7. Termómetro y medidor: Electrónica 1. Recolector de lluvia: Carpintería 2. **Purificador de agua: Química 2**. **Termorregulador: Electrónica 4**. Jugos y helado: Cocina 1-2. |
| **First Aid** | Venda y curita: Primeros auxilios 1. Analgésicos y morfina: PA 4. **Inyectores y desfibrilador: PA 6**. |
| **Farmer's Delight / Croptopia / Butchery** | Tabla de picar, cuchillo de pedernal: básico. Cuchillo de hierro u oro: Herrería 2; de diamante: Herr. 6. Olla y sartén: Herr. 2. Estufa: Albañilería 2. Comidas por complejidad: Cocina 1-6 (solo fallas). Mesa y vitrina de carnicero: Carpintería 2. Herramientas de hueso: Carpintería 1. Palangana: Herr. 2. |
| **Muebles** (cfm, refurbished, pfm, nfm, handcrafted, another_furniture, furniture, mcw, framedblocks, chipped, supplementaries, doomsday, zcraft, the_last_day) | Madera sencilla (sillas, mesas, repisas): Carpintería 1. Muebles grandes (roperos, cocinas integrales, sofás): Carp. 2-3. **Aparatos eléctricos de Refurbished y Engineer's Decor** (refri, estufa, TV, computadora, ventilador, lámparas): **Electrónica 3**, porque gastan luz. Baño (WC, tina): Herrería 2. Letreros de calle (Saro's): Herr. 2. |
| **Engineer's Decor (máquinas)** | **Panel solar chico: Electrónica 2**. **Congelador, horno eléctrico y de laboratorio: Elec. 4**. **Cortador de árboles, rompebloques, colocador, ordeñadora: Mecánica 5 + Elec. 3**. **Fundidor de minerales: Herrería 5 + Elec. 4**. **Ojo:** el panel y el congelador compiten con los propios; revisar si gastan de nuestra red (`energia_consumos`) o quitarlos. |
| **Assorted Storage** | Cajones de madera: Carpintería 1-3 (doble, triple y cuádruple). Barriles y cofres de piedra, cobre o hierro: Herrería 2-3. De acero, oro y demás metales: Herr. 4-5. **De diamante y gemas: Herr. 6. De netherita: Herr. 7**. Bolsas: Costura 2-5 según el material. **Ojo:** compiten con el almacenamiento propio (contenedores, ratas, deterioro, tubos); conviene decidir si se dejan, se limitan a los de madera o se quitan. |
| **Simply Light** | Foco, lámpara de pared, poste: Electrónica 2 (gastan luz). |

### Decisiones del usuario sobre §8 (4-dic 18:44)

Corregido 18:46: el usuario no pidió quitar mods enteros, sino revisar si se usan o estorban. Revisión del repo: ningún edificio (estructuras `.nbt`, edificios viejos de Lost Cities), botín, desguace ni código usa bloques de estos dos mods. Solo aparecen en la lista de muebles de `Temas`, en `tools/lcgen.py` (estados conocidos) y en `inspect.yml`.

1. **Engineer's Decor — DECIDIDO (18:50): se queda, máquinas bloqueadas (va en 5.19.1):** dejar el mod por sus bloques de construcción (concreto con varilla, pasarelas y barandales de acero, letreros industriales, ladrillo clinker, postes), que sirven para bases. **Bloquear sus máquinas** (requisito imposible): panel solar chico, congelador, hornos eléctrico y de laboratorio, cortador de árboles, rompebloques, colocador, ordeñadora, fundidor, incinerador, embudo de fluidos, tolva y soltador de fábrica. Funcionan con su propia energía, aparte de nuestra red y de los cortes, y duplican lo propio.
2. **Assorted Storage — DECIDIDO (18:50): se quita del modpack (lo hace el usuario).** Es solo almacenamiento (cajones, cofres y barriles de metal y gema, bolsas, mejoras) que se salta las ratas, el deterioro, los candados y los tubos. Nada del mod lo usa y no aporta decoración.
3. **Vehículos militares de Vehicle Restored (tanque, helicóptero, avión): se quedan, pero bloqueados para fabricar** (requisito imposible en `requisitos_nivel`). Más adelante saldrán en las **bases militares grandes y la base aeronaval** de las ciudades propias (ciudades C-D, pendiente).
