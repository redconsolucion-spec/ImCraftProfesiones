# PROPUESTA: herramientas y armas por componentes (serie 4.21) — solo lo pendiente

Aprobada por el usuario (2-dic-2026). Lo ya hecho (4.21.0 a 4.21.4: componentes, tallado, maestría, rareza, nombres, ligado al alma y humor) se quitó de aquí; la versión completa original, con todas las tablas y decisiones, está en `docs/archivo/PROPUESTA_COMPONENTES_2dic.md` y el detalle de lo hecho en `docs/HISTORIAL.md` §4. Los números de lo hecho viven en el código (`Componentes`, `Rareza`, `Alma`).

**Decisiones vigentes:** piedra sí; armas nuevas (B) sí; tendón y cuerda de fibra sí (objetos nuevos); el afilado es opcional al final; el tallado va dentro de Carpintería; lo improvisado funciona pero peor que lo bien hecho; todo lo emocional (humor, temperamentos) es oculto al jugador.

## Entregas (estado)
- ~~1 componentes de metal~~ (4.21.0) · ~~2 tallado~~ (4.21.1) · ~~maestría y rareza~~ (4.21.2) · ~~ligado al alma~~ (4.21.3) · ~~humor de las ligadas~~ (4.21.4)
- **Siguen:** temperamentos (§8b; plan en ESTADO §6) → Leyenda (§7) → ~~3 madera y piedra~~ (4.23.0 madera tallada, pedernal y recetas vanilla; 4.23.3 piedra labrada) → 4 modelos 3D (mangos, cabezas, herramientas armadas con override `imcraftprof:mango` 0 vanilla / 1 improvisado / 2 tallado / 3 forrado; ~90 modelos) → ~~5 armas nuevas (B)~~ (4.24.0) → ~~6 arcos, ballestas, flechas (C) y escudos (D)~~ (5.0.0) → ~~7 armaduras con forro y correas (E), caña, tijeras, encendedor (F)~~ (5.1.0) → ~~8 afilado y desarmar en el taller~~ (5.2.0).
- **Pendiente de la rareza (todo hecho en 5.2.0; mango de hueso y cuerda de fibra también):** legendario (solo obras bautizadas por una leyenda o temperamentos que despiertan: 3 propiedades mayores + 1 rasgo único), propiedades de arcos (tensión y precisión) y «menos cansancio» en armaduras. Componentes pendientes: mango de hueso (desgaste ×0.9, no se pudre), cuerda de fibra (de pasto o caña; amarre que a veces se zafa; ya contemplada en `Componentes.zafa`), cabeza de piedra labrada (+1 calidad frente al pedernal desbastado).

## 1. Qué entra bajo esta lógica

### A. Herramientas y espadas (núcleo, lo primero)
Espada, hacha, pico, pala y azada de **madera, piedra, hierro, acero, oro y netherita**.
- **Cabeza/hoja:**
  - Madera: tallada en la mesa del carpintero.
  - Piedra: labrada (Albañilería, categoría «Piedra labrada»), o pedernal desbastado para una versión primitiva.
  - Metal: forjada en la fragua (ya existe).
- **Mango:** improvisado (palos), tallado o tallado y forrado.
- **Amarre:** cuero, hilo, trapo, cuerda de fibra o alambre.
- **Diamante y netherita:** siguen como mejora encima de la de hierro (ya existe) y conservan los componentes.

### B. Armas improvisadas y de oficio (nuevas, estilo Project Zomboid) — HECHO en 4.24.0 (detalle y números en HISTORIAL §4)
- **Garrote / macana:** mango largo tallado o un tronco desbastado. Opcional: clavos o púas (más daño, se gasta más rápido).
- **Lanza:** mango largo + punta (estaca afilada, pedernal, cuchillo amarrado o punta forjada). Más alcance (+0.5 bloques) y menos velocidad.
- **Machete / cuchillo:** hoja forjada nueva (formas de molde `machete` y `cuchillo`) + mango corto. El cuchillo sirve para destazar (más carne y cuero) y para tallar.
- **Martillo de guerra / mazo:** cabeza forjada + mango largo. Mucho daño, lento.

### C. Arcos, ballestas y flechas — HECHO en 5.0.0 (detalle en HISTORIAL §4)
- **Arco:**
  - Duela tallada; la madera cambia la tensión.
  - Cuerda: hilo, tendón (nuevo, se saca al destazar) o cuerda de fibra.
  - Efecto: tensión (daño y velocidad de la flecha), tiempo para cargar y durabilidad.
- **Ballesta:** culata tallada + arco de acero (placa o varilla forjada) + mecanismo (piezas de metal) + cuerda.
- **Flechas:**
  - Punta: pedernal, pepita de hierro o punta forjada de acero.
  - Astil: palo tallado o palo crudo.
  - Plumas: con o sin plumas.
  - Efecto: daño, precisión (dispersión) y probabilidad de recuperarla.

### D. Escudos — HECHO en 5.0.0
- Tablas talladas + borde o refuerzo (placa forjada) + correa (cuero o trapo).
- Efecto: durabilidad al bloquear y tiempo para volver a cubrirse tras un hachazo.

### E. Armaduras (ya tienen calidad por placas) — HECHO en 5.1.0
- **Placas:** calidad promedio, como hoy.
- **Forro** (nuevo, de Costura): sin forro, tela acolchada, lana o cuero.
  - Sin forro: menos dureza y cansa más.
  - Acolchado: más dureza.
  - Cuero: más durabilidad.
- **Correas:** cuero, hilo o trapo. Si se aflojan, la pieza da menos armadura hasta reajustarlas.

### F. Otras herramientas con mango — HECHO en 5.1.0 (caña, tijeras, encendedor) y 5.2.0 (enmangar atizador, desarmador y cizalla)
- **Caña de pescar:** vara tallada + hilo + anzuelo (pieza forjada chica). Afecta la rapidez de la picada y la durabilidad.
- **Tijeras, encendedor (pedernal y acero), cuchillo de destazar:** piezas forjadas + mango.
- **Opcional:** las herramientas propias del mod (atizador, desarmador, cizalla...) con mango tallado o improvisado. Bajo impacto; dejarlo al final.

### Fuera
Armas de fuego de TaCZ (tienen su propio sistema), tridente (no se fabrica) y ropa.

---

## 3. Arreglar y desarmar (lo que le da vida) — HECHO (re-amarrar y cambiar mango antes; desarmar y afilar en 5.2.0)
- **Re-amarrar:** clic con el amarre en la mano y la herramienta en la otra; quita el «se zafó».
- **Cambiar mango:** en el ensamble, herramienta + mango nuevo = misma hoja con mango nuevo (el viejo se pierde).
- **Desarmar:** en la mesa de taller. Recuperas la hoja gastada (se puede refundir) y, si estaba bien, el mango.
- **Afilar** (si se aprueba el afilado).

---

## 7. Nivel secreto 11: Leyenda (idea del usuario, 2-dic; HECHA: núcleo 4.22.0, diario 4.22.1, bautizar y legendario 4.22.2 (`/bautizar`, 3 por reinado); usuario 2-dic: el 11 queda oculto siempre, también tras morir la leyenda; el sucesor solo es su descendiente = mismo jugador en otra vida)
Hoy las habilidades llegan al 10 y el diario (`JournalItem`) solo lo puede usar su dueño para recuperar lo anotado después de morir.
- **Nivel 11 «Leyenda»: totalmente invisible** hasta que alguien lo obtiene (decisión del usuario, 2-dic). Antes de eso, el 10 se ve como el tope.
  - Experiencia: **7 350** por encima del 10 (decisión del usuario, 2-dic: lo que cuesta subir del 0 al 7, suma de `Skills.DEFAULT_XP_PER_LEVEL[0..6]`). Configurable (`experiencia_leyenda`). Referencia: forjar una pieza da 15 de herrería, así que son unas 490 piezas.
- **Solo 1 en el servidor puede tenerlo** (decisión del usuario).
  - **Es 1 por habilidad** (confirmado por el usuario): una leyenda de herrería, otra de carpintería, etc.
  - Se guarda en un SavedData del servidor: quién es la leyenda, de qué y si vive.
  - **Al nombrarse una leyenda, el progreso hacia el 11 de los demás jugadores en esa habilidad se pone en 0 y se congela** (decisión del usuario, 2-dic). Siguen ganando experiencia normal hasta el 10, pero no avanzan nada hacia la leyenda mientras ella viva. Lo que se congela es solo la experiencia por encima del 10, no toda su habilidad (confirmado).
  - Propuesta: al morir la leyenda, el lugar queda libre. Desde ahí el nivel 11 ya es visible para todos (ya se reveló) y todos arrancan de 0 hacia el 11 y el primero que junte la experiencia lo toma.
- **Al llegar:**
  - Anuncio a todo el servidor: «<nombre> es una leyenda de la <habilidad>».
  - Título junto a su nombre (chat y lista de jugadores): «Leyenda de la herrería».
- **Qué da** (sobre la maestría del §6):
  - Siempre 2 encantamientos propios del objeto, con +1 nivel (sin pasar el máximo de vanilla).
  - Lo que hace nunca sale peor que «buena».
  - Descripción: «Obra de la leyenda <nombre>».
- **Al morir:** pierde el nivel 11 y el título. **El diario no lo recupera por nada.** Del resto devuelve lo de siempre: **solo un porcentaje** de lo anotado (`diario_porcentaje`, o menos si escribió enfermo o herido: `diario_grave` / `diario_severo`), nunca el 100 %, y como máximo hasta el nivel 10.
- **El diario de una leyenda** es la excepción a «solo su dueño». Cualquiera lo puede leer.
  - El lector **no** recibe la experiencia de la leyenda.
  - A cambio gana un **título**: «Discípulo de <leyenda>» si la leyenda vive, o «Sucesor de <leyenda>» si ya murió. Propuesta: el título de sucesor es **único**; solo el primero que lo lea tras la muerte lo obtiene y los demás quedan como discípulos.
  - Ventaja propuesta del título: +10 % de experiencia en esa habilidad, permanente (sucesor: +20 %).
  - Cada jugador lo puede ganar una vez por diario.
- **Técnico:**
  - `Skills.MAX_LEVEL` queda en 10 para todo lo demás; el 11 aparte (`SkillData` con bandera `leyenda`).
  - El diario guarda `Leyenda {habilidad, vivo}`.
  - Los títulos van en `PlayerData` y se muestran con `PlayerEvent.NameFormat` / `TabListNameFormat`.
- **Entrega:** después de la maestría (§6).

- **Bautizar obras** (idea del usuario, 2-dic, inspirada en *Overgeared*): solo lo **legendario** lo bautiza su creador (lo demás lleva nombre automático, §8); la leyenda le pone nombre propio (una vez por objeto, en la mesa o con un comando).
  - El nombre sale dorado: «Colmillo de Ceniza — obra de <leyenda>».
  - Esos objetos pueden ser **legendarios** (ver §8).

## 8. Rareza: lo que falta — TODO HECHO (ligada al alma como rasgo del legendario, propiedades de arcos y «menos cansancio» en 5.2.0)
- **Legendario** (dorado, ×50 de experiencia): obras bautizadas por una leyenda (§7) o temperamentos que despiertan (§8b). 3 propiedades mayores + 1 rasgo único: se repara sola muy despacio, prende fuego a los zombis, cura al matar, nunca se parte ni se zafa, visión nocturna en la mano (en vez de luz). Nombre propio dado por la leyenda; anuncio.
- Ligada al alma como rasgo posible del legendario (las reglas de lo ligado ya existen en `Alma`).

## 8b. Temperamentos de las épicas (usuario, 2-dic; hechos los 10: 4.21.5 base y Promesa, 4.21.6 Codicia, 4.21.7 Celos/Cobardía/Rencor/Vanidad, 4.21.8 Sed de sangre/Pereza/Nostalgia/Lealtad; falta probar y afinar)
- **Nombres (usuario, 2-dic):** estilo RPG (referencia: Hasturian Era / Simply Swords): nombre inventado + descripción en español, sin adjetivos con género («Vael'thira, Eco del Alba»); al despertar «<Nombre>, <descripción>» dorado («Vael'thira, Promesa Cumplida»). Todos en `nombres_rareza.json` → `temperamentos`.
- **30 %** de las épicas nace con un temperamento al azar (aparte del ligado al alma de burla y del 5 % ligado de las épicas).
- **Solo puede existir 1 objeto de cada temperamento en el servidor** (registro en SavedData). Aplica a **cualquier objeto usable** (armas, herramientas, armaduras, arcos, escudos, cañas); cada temperamento se adapta al tipo.
- **Todo es oculto:** nada en la descripción (salvo la línea de la habilidad de la Codicia). Solo se nota por cómo se porta y por mensajes sueltos. Se afinan los números después.
- **Promesa:** +5 daño (propiedad mayor). Nace con **5 usos**; su vida máxima = durabilidad del metal ÷ desgaste total (componentes × rareza) × (Irrompibilidad + 1) (ej.: épica de hierro perfecta ≈ 1 990). La barra de durabilidad es la única pista. Gana **1 % de su máximo cada 10 min** en el inventario. No se repara con nada. Al llenarse **despierta legendaria** (rasgo único, nombre dorado, anuncio). Si se rompe quedan **«Restos de <nombre>»**: *Parte de «<nombre>», quien tenía potencial de convertirse en una espada legendaria. Pudo haber sido: daño X · N usos · rasgo: Y* (el rasgo se tira en secreto al nacer). Los restos **no se reparan con nada, ni una Leyenda** (arrepentimiento). **Tristeza oculta:** más de 1 día de juego (20 min) fuera del inventario (cofre, mochila, ender, piso) → mensajes sueltos de sollozos («Escuchaste un sollozo a lo lejos…»); no se gasta pero no libera su poder ni gana vida; la descripción no cambia. **Consuelo oculto:** traerla encima 1 hora de juego seguida.
- **Codicia:** épica de daño considerable y **10 000 de vida**; no se repara. **Habilidad con tecla propia** (R por omisión, configurable; descripción: «Habilidad (R): Generosidad. Te sana a costa de su propia vida.»): cura **3 corazones + 3 de comida** (con saturación), cuesta **40 de vida**, **sin cooldown** (la idea es que el jugador abuse). Contador oculto de codicia: +1 por uso, +3 si ya tenía >80 % de vida o comida llena; baja 1 cada 2 min. A **100 se revela**: nombre «<Nombre> de la Codicia» (rojo oscuro), mensaje «Ya no das. Ahora solo tomas.», se **liga al alma** (reglas de las de burla); **cada 30 s** en el inventario quita **1 corazón y 1 de comida** con el mensaje «Alguien está reclamando lo que le pertenece.» y eso se suma a su vida; golpear no roba; la tecla ya no hace nada («No te escucha.»). Propuesta: no mata (se detiene en medio corazón). Salida oculta: traerla **10 horas de juego** (tiempo conectado, no días del juego; usuario 2-dic) sin golpear con ella → **se redime** y despierta legendaria («<Nombre>, la Redimida»).
- **Plazos endurecidos (usuario, 2-dic: «que no quede tan fácil»; en horas de juego = tiempo conectado; los «seguidos» y «sin…» se reinician al fallar; mandan sobre lo de arriba y abajo):** Promesa crece 0.5 % de su máximo cada 10 min (~33 h), se entristece a los 10 min fuera, se consuela con 3 h seguidas encima; Codicia se redime con 20 h sin golpear; Celos despierta con 20 h sin traicionarla; Rencor se amarga a las 2 h sin venganza y despierta con 25 venganzas; Cobardía se vuelve Valiente con 25 jefes o mobs grandes (y despierta con Wither o Dragón); Lealtad despierta con 300 muertes con amigos cerca.
- **Despiertan legendarias (usuario, 2-dic: «algunas»), condición oculta; al despertar: rasgo único, nombre dorado, anuncio y el lugar del temperamento queda ocupado para siempre:** Promesa (llenar su vida), Codicia (redimirse, arriba), Celos (7 días de juego sin traicionarla → «la Fiel»), Cobardía (ya Valiente, matar al Wither o al Dragón → «la Valiente»), Rencor (10 venganzas → «la Justiciera»), Lealtad (100 muertes con amigos cerca → «la Compañera»). No despiertan: Vanidad, Sed de sangre, Pereza, Nostalgia.
- **Celos:** cuenta cuando usas otra arma/herramienta teniéndola encima; fiel = gana daño poco a poco; engañada mucho = la otra se desgasta al doble.
- **Cobardía:** de noche, en cuevas hondas o con tu vida baja tiembla (menos velocidad, a veces se resbala de la mano); 10 jefes o mobs grandes con ella → **Valiente** (más daño contra jefes, permanente).
- **Rencor:** recuerda qué tipo de mob te mató; más daño contra él; si no te vengas en 3 días de juego se amarga (pega menos) hasta vengarte.
- **Vanidad:** impecable (>80 % durabilidad) y con jugadores cerca = más velocidad; gastada se avergüenza: no pica «cosas sucias» (tierra, grava, lodo) y pega menos.
- **Sed de sangre:** necesita matar cada día de juego; crece con cada muerte; sin matar susurra «tengo sed…» y luego muerde (vida al sacarla); si mata demasiado a veces golpea sola animales cercanos.
- **Pereza:** a veces se toma un descanso de 5 s (más seguido si la usas sin parar); cuando trabaja, al triple.
- **Nostalgia:** extraña el bioma donde se hizo; ahí rinde más; lejos suspira y rinde menos; de vuelta se pone feliz un rato.
- **Lealtad:** con amigos cerca más daño y menos desgaste; si un amigo muere a tu lado gana bono permanente contra lo que lo mató.

