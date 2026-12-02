# PROPUESTA: herramientas y armas por componentes (serie 4.21)

Estado: **aprobada en general por el usuario** (2-dic-2026, «me parece bien»), pero no hay nada codeado. Lectura de las preguntas del §6: piedra sí, armas nuevas (B) sí, tendón y cuerda de fibra sí, números de arranque bien; el afilado queda opcional al final. Si el usuario dice otra cosa, corregir aquí. Los números son de arranque y se ajustan probando.

## Idea

Hoy, la herramienta de metal se arma en el ensamble con una pieza forjada, 1 o 2 palos y un amarre opcional. Solo sale una **calidad** general (defectuosa a excelente), que cambia el daño o la armadura y la durabilidad inicial.

La propuesta: que cada objeto **recuerde de qué está hecho** y que **cada componente cambie algo distinto**. Lo improvisado debe funcionar, pero peor que lo bien hecho. Lo bien hecho pide oficio: herrería para la hoja, carpintería y tallado para el mango, costura para el forro.

Decisiones ya habladas:
- **No se abre rama nueva.** El tallado va dentro de **Carpintería** (habilidad que ya existe), con una **categoría de conocimiento nueva «Tallado»** (tema carpintería) y su librito DIY.
- Se incluyen las **herramientas de madera**: cabeza y mango tallados. La receta vanilla se desactiva, como ya pasó con las de metal.
- La **piedra** quedó como pregunta abierta. Aquí se propone incluirla.

---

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

### B. Armas improvisadas y de oficio (nuevas, estilo Project Zomboid)
- **Garrote / macana:** mango largo tallado o un tronco desbastado. Opcional: clavos o púas (más daño, se gasta más rápido).
- **Lanza:** mango largo + punta (estaca afilada, pedernal, cuchillo amarrado o punta forjada). Más alcance (+0.5 bloques) y menos velocidad.
- **Machete / cuchillo:** hoja forjada nueva (formas de molde `machete` y `cuchillo`) + mango corto. El cuchillo sirve para destazar (más carne y cuero) y para tallar.
- **Martillo de guerra / mazo:** cabeza forjada + mango largo. Mucho daño, lento.

### C. Arcos, ballestas y flechas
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

### D. Escudos
- Tablas talladas + borde o refuerzo (placa forjada) + correa (cuero o trapo).
- Efecto: durabilidad al bloquear y tiempo para volver a cubrirse tras un hachazo.

### E. Armaduras (ya tienen calidad por placas)
- **Placas:** calidad promedio, como hoy.
- **Forro** (nuevo, de Costura): sin forro, tela acolchada, lana o cuero.
  - Sin forro: menos dureza y cansa más.
  - Acolchado: más dureza.
  - Cuero: más durabilidad.
- **Correas:** cuero, hilo o trapo. Si se aflojan, la pieza da menos armadura hasta reajustarlas.

### F. Otras herramientas con mango
- **Caña de pescar:** vara tallada + hilo + anzuelo (pieza forjada chica). Afecta la rapidez de la picada y la durabilidad.
- **Tijeras, encendedor (pedernal y acero), cuchillo de destazar:** piezas forjadas + mango.
- **Opcional:** las herramientas propias del mod (atizador, desarmador, cizalla...) con mango tallado o improvisado. Bajo impacto; dejarlo al final.

### Fuera
Armas de fuego de TaCZ (tienen su propio sistema), tridente (no se fabrica) y ropa.

---

## 2. Componentes y qué cambian

### Mango
| Mango | Velocidad de ataque | Desgaste | Notas |
|---|---|---|---|
| Improvisado (2 palos + amarre) | −10 % | ×1.4 (se gasta 40 % más rápido) | 1/200 por uso de «se zafa»: −20 % de velocidad hasta re-amarrarlo |
| Tallado | normal | ×1.0 | la calidad del mango ajusta el desgaste (±15 %) |
| Tallado y forrado (cuero) | +5 % | ×0.8 | también menos retroceso en las manos (cansa menos) |
| Hueso (opcional, nuevo) | normal | ×0.9 | no se pudre ni se moja |

### Madera del mango o de la cabeza (tallado)
| Madera | Efecto |
|---|---|
| Roble | base |
| Abedul | +5 % velocidad, desgaste ×1.1 (ligera) |
| Abeto | desgaste ×0.9 (resistente) |
| Roble oscuro | +0.5 daño, −5 % velocidad (pesada) |
| Acacia | desgaste ×0.85 (dura) |
| Jungla y mangle | base, aguantan la humedad |
| Cerezo | base (se ve bonita) |
| Bambú | +10 % velocidad, desgaste ×1.3 (ligero y frágil) |

### Amarre
| Amarre | Efecto |
|---|---|
| Cuero | firme: no se zafa; +1 calidad (como hoy) |
| Alambre de cobre o acero | firme, pero −5 % velocidad (incómodo) |
| Hilo | normal |
| Cuerda de fibra (nuevo, de pasto o caña) | normal; se zafa a veces |
| Trapo | se zafa seguido |
| Nada (solo con mango tallado y ajustado) | sin efecto; con palos no se puede |

### Cabeza u hoja
| Rasgo | Efecto |
|---|---|
| Calidad (0-4) | daño −1.5 a +1.5 (como hoy) y velocidad de minado −20 % a +20 % (nuevo) |
| Templada | normal |
| Frágil (se enfrió sin templar) | −1 calidad y 1/300 por golpe de partirse: la herramienta se rompe y suelta el mango |
| Material | el de vanilla de cada metal o madera; la piedra labrada sale +1 calidad frente al pedernal desbastado |
| Afilado (opcional) | el daño baja con el uso hasta −1 y se recupera en la piedra de afilar (molino o piedra a mano) |

### Resumen de en qué afecta cada cosa
- **Daño:** hoja (calidad y material) + madera pesada + afilado.
- **Velocidad de ataque:** mango + madera + amarre.
- **Velocidad de minado:** calidad de la hoja.
- **Desgaste:** mango × madera × calidad del mango.
- **Rarezas:** frágil se parte; un amarre malo se zafa.

---

## 3. Arreglar y desarmar (lo que le da vida)
- **Re-amarrar:** clic con el amarre en la mano y la herramienta en la otra; quita el «se zafó».
- **Cambiar mango:** en el ensamble, herramienta + mango nuevo = misma hoja con mango nuevo (el viejo se pierde).
- **Desarmar:** en la mesa de taller. Recuperas la hoja gastada (se puede refundir) y, si estaba bien, el mango.
- **Afilar** (si se aprueba el afilado).

---

## 4. Cómo se haría (técnico)
- NBT `imcraft_comp` en el objeto resultante: `hoja {mat, cal, temple}`, `mango {tipo, madera, cal}`, `amarre {tipo, zafado}`. Se queda con `imcraft_calidad` para no romper lo que ya hay.
- **Daño y velocidad de ataque:** `ItemAttributeModifierEvent` (ya se usa en `CalidadEvents`).
- **Velocidad de minado:** `PlayerEvent.BreakSpeed`.
- **Desgaste:** mixin en `ItemStack.hurt`. Con un multiplicador >1 a veces gasta 1 de más; con <1, a veces no gasta. La barra de vanilla refleja el resultado.
- **Partirse o zafarse:** al golpear o minar (`LivingHurtEvent` / `BlockEvent.BreakEvent`).
- **Alcance de la lanza:** atributo `forge:entity_reach`.
- **Descripción:** lista de componentes y sus efectos.
- **Recetas:** `EnsambleRecipe` reconoce mango tallado o forrado, cabezas de madera y piedra, y madera.
  - Tallado en la mesa del carpintero, con intento de conocimiento de la categoría «Tallado».
  - Desactivar las recetas vanilla de herramientas de madera y piedra.
- **Modelos 3D:** overrides con predicado `imcraftprof:mango` (0 = vanilla, sin datos; 1 improvisado; 2 tallado; 3 forrado) en los modelos de ítem de cada herramienta.
  - Así una espada de botín se ve igual que en vanilla.
  - Mangos y cabezas sueltos también en 3D.
  - Son 5 herramientas × 6 materiales × 3 mangos = 90 modelos generados.

## 5. Entregas sugeridas (chicas, que compilen)
1. **Componentes y efectos de metal:** NBT, descripción, daño y velocidad, minado, mixin de desgaste, frágil que se parte, amarres que se zafan. El mango improvisado es el de hoy.
2. **Tallado:** categoría «Tallado» + librito; mango corto, mango largo y forrado; maderas; ensamble con mango tallado; re-amarrar y cambiar mango.
3. **Madera y piedra:** cabezas talladas y labradas; desactivar las recetas vanilla.
4. **Modelos 3D:** mangos, cabezas y herramientas armadas según su mango.
5. **Armas nuevas (B):** garrote, lanza, machete, cuchillo y mazo.
6. **Arcos, ballestas y flechas (C)** y **escudos (D)**.
(La maestría del §6 entra justo después de la entrega 1, y la Leyenda del §7 después de la maestría.)
7. **Armaduras con forro y correas (E)**; caña, tijeras y encendedor (F).
8. **Opcional:** afilado y desarmar en el taller.

## 6. Maestría: encantamientos propios del oficio (idea del usuario, 2-dic)
Para darle uso a los encantamientos: el que domina su oficio hace objetos que a veces salen encantados.
- **Nivel 9** de la habilidad del oficio: probabilidad de que salga con **1 encantamiento** propio del objeto (propuesta: 35 %).
- **Nivel 10 (maestro):** **seguro 1 encantamiento** y 25 % de un segundo.
- **Qué habilidad cuenta:** la de quien arma o fabrica el objeto.
  - Herrería: hojas, herramientas y armaduras de metal.
  - Carpintería: madera, arcos, ballestas, escudos y cañas.
  - Costura: ropa y armaduras de cuero.
- **Solo encantamientos que le tocan al objeto y no de tesoro:**
  - Espada: filo, golpe barredor, saqueo, castigo, perdición de artrópodos.
  - Herramientas: eficiencia, irrompibilidad, fortuna o toque de seda (uno de los dos).
  - Armadura: protección (y sus variantes), espinas; las botas también caída de pluma.
  - Arco: poder, empuje, llama.
  - Ballesta: carga rápida, perforación, multidisparo.
  - Caña: suerte marina, atracción.
  - Escudo: irrompibilidad.
  - Nunca reparación, maldiciones ni encantamientos de tesoro.
- **Nivel del encantamiento según la calidad del objeto:**
  - Defectuosa o mala: nunca sale encantado.
  - Normal: nivel I.
  - Buena: I-II.
  - Excelente: II-III.
  - Nunca pasa del máximo de vanilla.
- **Choque con la calidad:** hoy buena/excelente ya dan Irrompibilidad I/II. La maestría suma o sube ese nivel; no lo duplica.
- **Dónde se aplica:** en el resultado del ensamble y de las mesas del mod (con `ItemCraftedEvent` como respaldo para lo vanilla que quede). La descripción dice «Hecho por un maestro: <nombre>».
- **Entrega:** después de la 1 (componentes), porque usa la misma calidad y el mismo punto del ensamble.

## 7. Nivel secreto 11: Leyenda (idea del usuario, 2-dic)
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

## 8. Rareza de los objetos (idea del usuario, 2-dic)
Al fabricar, además de la calidad (defectuosa a excelente, el «qué tan bien hecho») se tira una **rareza**: qué tan especial salió. Cada rareza **da mucha más experiencia** que lo normal.

| Rareza | Color del nombre | Qué trae | Experiencia del oficio |
|---|---|---|---|
| Común | blanco | nada extra | ×1 (la de hoy) |
| Poco común | verde | 1 propiedad menor | ×3 |
| Raro | azul | 2 propiedades | ×8 |
| Épico | morado | 3 propiedades, una mayor | ×20 |
| Legendario | dorado | solo obras bautizadas por una leyenda: 3 propiedades mayores + 1 rasgo único | ×50 |

**Propiedades** (según el tipo de objeto; menor / mayor):
- Daño: +0.5 / +1.5.
- Velocidad de ataque: +5 % / +12 %.
- Desgaste: −15 % / −35 %.
- Velocidad de minado: +10 % / +25 %.
- Botín o fortuna: +5 % / +15 % de un extra.
- Armadura: +0.5 / +1.
- Resistencia a empuje.
- Velocidad al caminar (botas).
- Menos cansancio (armaduras).
- Arcos: tensión y precisión.

**Rasgo único (legendario)**, uno al azar de una lista corta, por ejemplo:
- Se repara sola muy despacio.
- Prende fuego a los zombis.
- Cura un poco al matar.
- Nunca se parte ni se zafa.
- Da luz en la mano.

**Probabilidad por nivel de la habilidad del oficio** (usuario, 2-dic: del 0 al 2 todo sale común; de ahí en adelante, probabilidad baja):

| Nivel | Poco común | Raro | Épico |
|---|---|---|---|
| 0-2 | 0 % | 0 % | 0 % |
| 3-4 | 3 % | 0.3 % | 0 % |
| 5-6 | 5 % | 1 % | 0.1 % |
| 7-8 | 8 % | 2 % | 0.4 % |
| 9 | 10 % | 3 % | 0.8 % |
| 10 | 12 % | 4 % | 1.2 % |
| Leyenda | 15 % | 5 % | 2 % (+ legendario si la bautiza) |

- La **calidad** influye:
  - Defectuosa o mala: nunca pasa de poco común.
  - Buena: ×1.25 a las probabilidades.
  - Excelente: ×1.5.
- **Aplica a** lo que tiene durabilidad o se equipa y lo hace el jugador con su oficio: herramientas, armas, armaduras, arcos, ballestas, escudos, cañas y ropa de Costura. No aplica a comida, bloques ni materiales.
- **Nombre automático** (usuario, 2-dic). Desde poco común, el objeto sale con nombre propio según sus características. Solo los **legendarios** los bautiza su creador (la leyenda).
  - **Poco común:** tipo + adjetivo de su propiedad. Ej.: «Espada Afilada», «Pico Veloz», «Peto Firme».
  - **Raro:** tipo + adjetivo de la propiedad más fuerte + material o madera. Ej.: «Hacha Incansable de Abeto», «Espada Feroz de Acero».
  - **Épico:** nombre propio armado de raíces según su propiedad mayor + epíteto de la segunda. Ej.: «Quiebrahuesos, la Feroz», «Rompemontes, el Incansable», «Vientoligero, el Certero».
  - **Diccionario (propiedad → adjetivo / raíz):**
    - Daño → Feroz / Quiebra-, Muerde-.
    - Velocidad de ataque → Veloz / Viento-, Relámpago.
    - Desgaste → Incansable / Eterna, Roca-.
    - Minado → Rompemontes / Muerde-piedra.
    - Botín → Afortunada / Buena-estrella.
    - Armadura → Firme / Muralla.
    - Empuje → Inamovible / Ancla.
    - Arcos → Certero / Ojo-de-halcón.
  - **Nombres chistosos y burlones, solo para las malas** (usuario, 2-dic). Las bien hechas llevan nombre serio, siempre. Cuenta como mala si tiene materiales deficientes (hoja frágil, defectuosa o mala; mango improvisado o malo; amarre de trapo o zafado) o si su calidad final es defectuosa o mala.
    - El epíteto o el adjetivo se vuelve burla del defecto. Ej.:
      - «Quiebrahuesos, la Pegada con Trapo».
      - «Rompemontes, el Que Truena».
      - «Espada Feroz de Acero (y Palitos)».
      - «Hacha Incansable, la Chimuela».
      - «Pico Flojito».
      - «Espada Mantequilla».
      - «Peto Firme… Más o Menos».
    - Si se arregla (cambiar mango, re-amarrar) y deja de ser mala, recupera su nombre serio.
  - **Ligada al alma** (usuario, 2-dic). La propiedad hace que el objeto **no se pierda al morir**: reaparece contigo en tu inventario.
    - **Caso de burla:** una mala con poco daño (bajo la base) pero mucha dureza (desgaste ≤ ×0.7) sale ligada al alma.
      - Su nombre sale de una lista burlona de «los que nunca te abandonan». Ej.: «Filo de Mantequilla, la que nunca te abandona», «Pico Chicloso, el que no se despega», «Hacha Lapa, la pegajosa».
      - **No es fijo:** el jugador lo puede renombrar (yunque o mesa) y el ligado se queda.
    - **Caso bueno:** es uno de los rasgos únicos posibles de un **legendario**, y una propiedad muy rara de un épico (5 % de los épicos).
    - **Si la tiras** (usuario, 2-dic):
      - **Al minuto** regresa sola a tu inventario.
      - Si el inventario está lleno, **tira otra cosa al piso** para hacerse lugar (la última ranura ocupada que no sea otra ligada).
      - Solo aplica a las de burla; las buenas ligadas no se regresan solas. Se puede apagar en el config.
    - **Al morir y renacer** (usuario, 2-dic): aparece en tu inventario con el mensaje:
      > «<nombre del objeto> te reconoció como descendiente de <su creador> y se quedará contigo para la eternidad.»
      - Decidido: <su creador> es **quien la forjó**, como el «Descendiente de Pagma» de *Overgeared*. El nombre queda fijo en la historia del objeto aunque cambie de dueño. Si el creador eres tú mismo, dice «de tu vida pasada».
    - Se puede guardar en cofres. Si otro la agarra y muere, regresa a su dueño (se guarda el UUID del dueño).
    - Técnico:
      - Al morir (`LivingDropsEvent`) se sacan de los drops y se guardan en el SavedData; se devuelven en `PlayerEvent.Clone` o al reaparecer.
      - Compatible con la regla `keepInventory`.
    - Humor ligero y de cotorreo, sin groserías ni ofensas. Las listas van en un JSON editable (`data/imcraftprof/nombres_rareza.json`) para que el usuario agregue los suyos.
  - El género del adjetivo concuerda con el objeto: la espada, el hacha (femeninas), el pico (masculino).
  - El nombre se guarda en el NBT (`imcraft_rareza.nombre`). Se muestra en el color de la rareza, con el tipo debajo (ej.: «Quiebrahuesos, la Feroz» / Espada de acero épica). En el yunque se puede renombrar como siempre, pero la firma y el color no se pierden.
- **La rareza no tapa los malos materiales** (usuario, 2-dic). Un arma épica hecha con partes mal hechas sigue sufriendo sus defectos:
  - Los castigos de los componentes (§2) se aplican completos, y además encima de las propiedades de la rareza. Ejemplo: épica con −35 % de desgaste pero mango improvisado (×1.4) da desgaste ×0.91, no ×0.65.
  - Cada componente mal hecho debilita las propiedades de la rareza un 25 % (mínimo 25 % de su fuerza). Cuentan como mal hechos:
    - Hoja frágil, defectuosa o mala.
    - Mango improvisado o de calidad mala.
    - Amarre de trapo, o amarre zafado.
  - Una hoja frágil se puede partir aunque el arma sea épica. Al partirse, la rareza se pierde con ella.
  - La descripción lo avisa: «Épica — materiales deficientes (propiedades al 50 %)».
- **Se suma con la maestría** (§6): los encantamientos son aparte de las propiedades.
- **Anuncio:** épico y legendario se anuncian en el chat («<nombre> forjó una espada épica»).
- **Técnico:**
  - NBT `imcraft_rareza {nivel, props[]}`.
  - Las propiedades se aplican con los mismos eventos de §4 (atributos, BreakSpeed y el mixin de desgaste).
  - El color del nombre se da con `Item.getRarity` (no aplica a vanilla) o con el nombre personalizado y su estilo.
  - Experiencia: multiplicar el `addXp` del oficio en el punto donde se fabrica.
- **Entrega:** junto con la maestría (comparten el punto del ensamble y las mesas).

## 8b. Temperamentos de las épicas (usuario, 2-dic; aprobado en diseño, falta codear)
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

## 9. Preguntas para el usuario
- ¿Se incluye la **piedra**? (se propone que sí)
- ¿Se agregan las **armas nuevas** (B) y el **afilado**, o solo lo que ya existe?
- ¿El **tendón** y la **cuerda de fibra** como objetos nuevos?
- ¿Los números de las tablas están bien de arranque?
