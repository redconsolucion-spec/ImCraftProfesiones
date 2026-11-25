# ImCraft: Profesiones

Mod para **Minecraft Forge 1.20.1** que agrega profesiones y rasgos al estilo **Project Zomboid**.

Al entrar al mundo por primera vez se abre la pantalla **"Crea tu personaje"**:

- **Izquierda:** eliges la profesión. Cada una da o cuesta puntos, trae efectos propios y un equipo inicial.
- **Centro:** rasgos disponibles. Los positivos (en azul) **cuestan** puntos y los negativos (en rojo) **dan** puntos.
- **Derecha:** tus rasgos elegidos. Haz clic para quitarlos. Los rasgos incluidos con la profesión aparecen como "gratis".
- Igual que en PZ, empiezas con 0 puntos y **no puedes comenzar si tus puntos quedan en negativo**.
- Los rasgos opuestos son incompatibles (por ejemplo, Fuerte y Débil, o Atlético y Sedentario).
- También tiene botones **Aleatorio** y **Limpiar**.

- **Vista previa:** a la izquierda ves a tu personaje en 3D (con tu skin y tu armadura) sosteniendo el equipo de la profesión, y tus estadísticas, que se actualizan en vivo al cambiar de profesión o de rasgos.

La elección se guarda en el jugador y se conserva al morir.

## Mi personaje (tecla K)

En el juego, presiona **K** para abrir "Mi personaje": tu modelo en 3D, tu profesión, tus rasgos y todas tus estadísticas en números (por ejemplo, Daño +25% o Velocidad -15%). La tecla se cambia en **Opciones → Controles → ImCraft: Profesiones**.

## Habilidades (como en PZ)

Hay 10 habilidades con niveles del 0 al 10 que **suben practicando**. Cada nivel da un bono pequeño. La **tecla K** muestra tus niveles, y al pasar el mouse sobre una habilidad ves cómo se sube y qué libro te conviene.

| Habilidad | Cómo sube | Bono por nivel | Si no tienes el nivel |
|---|---|---|---|
| Combate | Pelear cuerpo a cuerpo | +2% daño | Armas de hierro (nivel 2), diamante (4) y netherita (6) pegan a la mitad |
| Puntería | Dañar con arcos, ballestas y armas de fuego | +3% daño con proyectiles | Con nivel 0-2 tus disparos hacen menos daño (70%-90%) |
| Minería | Picar piedra y minerales | +5% velocidad con pico | Picas muy lento y **no suelta nada**: cobre 1, hierro y cuarzo 2, oro, redstone y lapislázuli 3, diamante y esmeralda 5, escombros ancestrales 7 |
| Tala | Talar troncos | +5% velocidad con hacha | — |
| Agricultura | Cosechar cultivos maduros | +3% cosecha doble | Con nivel 0-3 a veces arruinas la cosecha |
| Pesca | Pescar | +3% pesca doble | Con nivel 0-2 a veces se escapa el pez |
| Cocina | Cocinar comida en hornos y ahumadores | +1 de comida cada 4 niveles | — |
| Primeros auxilios | Curarte | +3% curación | — |
| Atletismo | Correr | +1% velocidad | — |
| Costura | Rasgar y parchar ropa | +6% reparación | Con poco nivel, cada parche repara menos |

Cada profesión empieza con algunos niveles: por ejemplo, Policía con Puntería 3, Granjero con Agricultura 3 y Herrero con Minería 3. Los niveles se ven al elegir la profesión. Los rasgos Aprendiz rápido y Aprendiz lento cambian cuánta experiencia ganas.

## Libros de habilidad

Hay 50 libros: 10 habilidades con 5 volúmenes cada una. Se leen con **clic derecho durante 3 segundos**. Cada volumen hace dos cosas:

1. **Multiplica la experiencia** de su habilidad en un rango de niveles, como en PZ: Vol. I x3 (niveles 0-1), Vol. II x5 (2-3), Vol. III x8 (4-5), Vol. IV x12 (6-7) y Vol. V x16 (8-9).
2. Da un **bono pequeño permanente**: por ejemplo, Minería +4% de velocidad con pico por volumen.

Cada jugador lee cada libro una vez, en orden (para el Vol. II hay que haber leído el Vol. I). Por defecto **no se gastan**; eso se cambia en los ajustes.

**Dónde se consiguen:**
- **Cofres:**
  - Edificios de The Lost Cities, casas de aldea y minas: Vol. I-II.
  - Metro de Lost Cities, mazmorras, templos, saqueadores, barcos e iglús: Vol. II-III.
  - Fortalezas, mansiones y ciudades antiguas: Vol. III-V.
- **Bibliotecario:** aprendiz Vol. I, oficial Vol. II, experto Vol. III y maestro Vol. IV.
- **Comerciante errante:** Vol. I y, a veces, Vol. II.

Los libros **no se pueden fabricar**.

## Recetas bloqueadas y revistas

Como en PZ, **no sabes fabricar todo desde el inicio**. Si pones los materiales de una receta que no conoces, el resultado no aparece en la mesa ni en el inventario y un mensaje te dice qué te falta. Cada grupo se aprende **leyendo su revista** (clic derecho, 2 s) **o subiendo una habilidad**.

| Recetas | Revista | O con |
|---|---|---|
| Herramientas, armas y armadura de hierro (y acero de Marbled's) | Herrería básica | Minería 3 |
| Diamante y netherita (y titanio de Marbled's) | Herrería avanzada | Minería 6 |
| TNT, vagoneta con TNT, cargas de fuego, cristal del End | Manual de explosivos | — |
| Repetidor, comparador, pistones, observador, tolva, dispensador... | Electrónica para todos | — |
| Pastel, tarta de calabaza, galletas, comida dorada, estofado | Buena cocina | Cocina 4 |
| Ballesta y flechas espectrales | Revista de caza | Puntería 3 |
| Vagonetas, rieles especiales, motores, ruedas y talleres de Vehicle Restored | Mecánica automotriz | — |
| Morfina, analgésicos, inyecciones y desfibrilador de First Aid | Manual de medicina | Primeros auxilios 4 |
| Mesas de armas de TaCZ | Revista de armas | Puntería 5 |

- **Profesiones que ya saben recetas:**
  - Herrero: herrería básica y avanzada.
  - Obrero: herrería básica.
  - Reparador: herrería básica y mecánica.
  - Mecánico: mecánica.
  - Ingeniero: explosivos y electrónica.
  - Electricista: electrónica.
  - Chef y Volteador de hamburguesas: cocina.
  - Doctor y Enfermero: medicina.
  - Policía: armas.
  - Veterano: armas y explosivos.
  - Guardabosques: caza.
- **Dónde salen las revistas:** cofres de edificios de Lost Cities y casas de aldea.
- **No se gastan** al leerlas (configurable). El **diario** también las anota, y por defecto se olvidan al morir.
- **Todo es configurable** en `recetas_bloqueadas` dentro de `config/imcraftprof-kits.json`. Cada grupo tiene:
  - `nombre`.
  - `objetos`: IDs del objeto resultante. Acepta `*`, como `vehicle_restored:*_engine`, y tags con `#`.
  - `revista`, `habilidad` y `nivel`.
  - `necesita_ambos`: si es true, pide la revista **y** el nivel.
- Para apagar todo: `"recetas_bloqueadas_activas": false` en `ajustes`.
- El bloqueo funciona en la mesa de crafteo y en el inventario (2x2). Las mesas propias de otros mods, como la armería de TaCZ, tienen su propio sistema; por eso lo que se bloquea es **fabricar esas mesas**.

## Diario de supervivencia y muerte

Como en PZ, **al morir empiezas de cero**: vuelves a elegir profesión y rasgos, y pierdes las habilidades y los libros leídos. Para no perderlo todo existe el **Diario de supervivencia**, que funciona como Skill Recovery Journal:

- **Receta:** libro + saco de tinta + pluma + cuero.
- **Clic derecho (3 s):** anota tus niveles, los libros leídos y las revistas. Hazlo de vez en cuando.
- **Shift + clic derecho (3 s):** lee el diario y recupera lo anotado. Úsalo después de morir.
- Solo su dueño lo puede usar. Guárdalo en tu base: si mueres con él encima, se cae con tus cosas.

## Ropa

Hay 16 conjuntos de 4 piezas (cabeza, torso, piernas y pies): 7 variantes civiles y 9 de profesión. Funcionan como armadura ligera, y con **las 4 piezas del mismo conjunto, sin rasgar,** se activa su bono.

- Cada profesión empieza con su ropa puesta.
- Los zombies aparecen vestidos y a veces sueltan la ropa al morir.
- También hay ropa, trapos y agujas en los cofres de los edificios de The Lost Cities y de las casas de aldea.
- Con el mod Contagion, más armadura significa menos probabilidad de infectarse.

| Conjunto | Piezas | Defensa (cabeza/torso/piernas/pies) | Bono con las 4 piezas |
|---|---|---|---|
| Sudadera | Gorra, Sudadera, Jeans, Tenis | 1/2/1/1 | — |
| Casual | Gorra de béisbol, Playera blanca, Jeans claros, Tenis blancos | 1/1/1/1 | — |
| Oficinista | Sombrero de vestir, Camisa y corbata, Pantalón de vestir, Zapatos de vestir | 1/1/1/1 | — |
| Deportivo | Banda deportiva, Chamarra deportiva, Pants deportivo, Tenis deportivos | 0/2/1/1 | — |
| Motociclista | Casco de moto, Chamarra de cuero, Jeans de motociclista, Botas de motociclista | 2/4/2/2 | -10% daño recibido |
| Invierno | Gorro de invierno, Abrigo de invierno, Pantalón térmico, Botas de nieve | 1/3/2/1 | No te congelas en la nieve polvo |
| Hawaiano | Sombrero de playa, Camisa hawaiana, Shorts, Sandalias | 1/1/1/0 | — |
| Bombero | Casco de bombero, Chaquetón de bombero, Pantalón de bombero, Botas de bombero | 2/4/3/2 | -60% daño por fuego y -20% por explosiones |
| Policía | Gorra de policía, Camisa de policía, Pantalón de policía, Botas de policía | 1/3/2/1 | +10% daño con proyectiles y -5% daño recibido |
| Leñador | Gorro de lana, Camisa a cuadros, Jeans de trabajo, Botas de trabajo | 1/3/2/1 | +15% velocidad talando con hacha |
| Chef | Gorro de chef, Filipina, Pantalón de cocina, Zapatos de cocina | 1/2/1/1 | La comida te llena +1 extra |
| Granjero | Sombrero de paja, Camisa de granjero, Overol, Botas de hule | 1/2/2/1 | +15% probabilidad de cosecha doble |
| Obrero | Casco de obra, Chaleco reflejante, Pantalón de obra, Botas con casquillo | 2/3/2/2 | -10% daño recibido y -20% daño por caída |
| Mecánico | Gorra de mecánico, Overol de mecánico (parte de arriba), Overol de mecánico (pantalón), Botas de mecánico | 1/3/2/1 | +10% velocidad para romper bloques |
| Médico | Gorro quirúrgico, Bata médica, Pantalón quirúrgico, Zapatos clínicos | 1/2/1/1 | Te curas un 15% más rápido |
| Guardia | Gorra de guardia, Camisa de guardia, Pantalón de guardia, Botas de guardia | 1/3/2/1 | -8% daño recibido |

### Rasgar y reparar (como en PZ)

- **Rasgar:** con la prenda en la mano, mantén **Shift + clic derecho** durante 2 segundos. Te da trapos: cabeza 1, torso 3, piernas 2 y pies 1, menos si la prenda está gastada.
- **Ropa rasgada:** con menos de 25% de estado, la prenda **no cuenta para el bono del conjunto**. El estado sale en su descripción.
- **Reparar:** con una **aguja** en la mano, mantén **clic derecho** 2 segundos. Gasta **1 trapo + 1 hilo** y repara 20% de la prenda (más con tu nivel de Costura y sus libros) que tengas en la otra mano; si no tienes ninguna, la prenda puesta más dañada.
- **Recetas:**
  - Lana → 2 trapos.
  - 2 trapos → 1 venda de First Aid (solo si First Aid está instalado).
  - Hueso + pedernal → aguja.
  - 2 pepitas de hierro → aguja.

La aguja también aparece en cofres. El hilo es el hilo normal de Minecraft.

Las texturas están en `src/main/resources/assets/imcraftprof/textures/models/armor/` (cómo se ve puesta) y en `textures/item/` (íconos). Puedes reemplazarlas por otras con el mismo nombre.

## Kits configurables (`config/imcraftprof-kits.json`)

La primera vez que abres el juego se crea este archivo con los kits por defecto. Edítalo y usa `/profesion recargar`. Los objetos de mods que no estén instalados se saltan sin error.

- **`ajustes`:** como el sandbox de PZ:
  - `multiplicador_experiencia`: experiencia de habilidades (1.0 normal, 2.0 doble).
  - `experiencia_por_nivel`: lo que pide cada nivel, del 1 al 10. Por defecto: 150, 300, 500, 750, 1050, 1400, 1800, 2250, 2750 y 3300 (14,250 en total).
  - `multiplicador_experiencia_minecraft`: la barra verde de Minecraft.
  - `multiplicador_bonos_libros` y `multiplicador_bonos_rasgos`: fuerza de los bonos.
  - `libros_se_gastan`: si es true, el libro desaparece al leerlo.
  - `bloqueos_por_nivel`: false para quitar los bloqueos de minerales, armas, cosechas y pesca.
  - `diario_porcentaje`: cuánto recupera el diario (1.0 = todo).
  - `morir_pierde_habilidades`, `morir_elige_profesion`, `morir_pierde_libros` y `morir_pierde_recetas`: qué se pierde al morir.
  - `recetas_bloqueadas_activas` y `revistas_se_gastan`: recetas y revistas.
- **`recetas_bloqueadas`:** grupos de recetas que hay que aprender (ver arriba).
- **`todos`:** objetos para todas las profesiones. Por defecto: una cantimplora con agua purificada de Tough As Nails y una venda de First Aid.
- **`profesiones`:** para cada profesión:
  - `ropa`: conjunto de este mod (`civil`, `casual`, `oficinista`, `deportivo`, `motociclista`, `invierno`, `hawaiano`, `bombero`, `policia`, `lenador`, `chef`, `granjero`, `obrero`, `mecanico`, `medico`, `guardia`) o `""` para ninguno.
  - `equipar`: piezas de cualquier mod que se ponen encima y reemplazan esa parte.
  - `objetos`: lo que va al inventario. Cada objeto lleva `item`, `cantidad` y `nbt` opcional (mismo formato que `/give`).
  - `revistas`: recetas que la profesión ya conoce.
- **`ropa_zombies`:** con qué ropa aparecen los zombies y con qué peso (más peso = más común). Usa `ropa` para conjuntos de este mod o `piezas` para IDs de otros mods.

Ejemplo de un arma de TaCZ con el cargador lleno:

```json
{ "item": "tacz:modern_kinetic_gun", "cantidad": 1,
  "nbt": "{GunId:\"tacz:glock_17\",GunCurrentAmmoCount:17,GunFireMode:\"SEMI\",HasBulletInBarrel:1b}" }
```

Si actualizas el mod y quieres los kits nuevos por defecto, borra el archivo y se vuelve a crear.

## Compilar el .jar

Opción A, en GitHub (sin instalar nada):
1. Sube esta carpeta a un repositorio de GitHub.
2. Ve a la pestaña **Actions**, abre "Compilar mod" y luego **Run workflow** (también se ejecuta solo con cada push).
3. Cuando termine, descarga el artefacto **imcraftprof-jar**. Adentro está `imcraftprof-2.1.2.jar`.

Opción B, en tu PC:
1. Instala **Java 17** (JDK), por ejemplo Temurin 17.
2. En esta carpeta ejecuta `gradlew build` en Windows, o `./gradlew build` en Mac o Linux.
3. El mod queda en `build/libs/imcraftprof-2.1.2.jar`.

La primera compilación tarda varios minutos porque descarga Minecraft y Forge.

## Instalación

Pon el `.jar` en la carpeta `mods` **del cliente y del servidor**. Tiene que estar en los dos.

## Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/profesion` | Todos | Muestra tu profesión, tus rasgos y tus libros (los niveles están en la tecla K) |
| `/profesion elegir` | Todos | Abre de nuevo la pantalla si la cerraste sin elegir |
| `/profesion reiniciar [jugadores]` | Operadores | Borra la elección y vuelve a abrir la pantalla |
| `/profesion recargar` | Operadores | Vuelve a leer `config/imcraftprof-kits.json` sin reiniciar |
| `/profesion exportar` | Operadores | Guarda en `imcraftprof_ids.txt` (carpeta del juego) los mods instalados y todos los IDs de objetos y criaturas |

## Profesiones y rasgos

| Profesión | Puntos | Efecto | Equipo inicial |
|---|---|---|---|
| Desempleado | +8 | Sin habilidades especiales, pero con muchos puntos para rasgos. | 2 panes |
| Bombero | 0 | -50% de daño por fuego y lava. +1 corazón. | Hacha de piedra, cubeta de agua |
| Policía | -4 | +20% de daño con arcos y ballestas. | Ballesta y 16 flechas |
| Guardabosques | -4 | +30% velocidad talando con hacha. Los monstruos te detectan un poco menos. | Hacha de piedra, brújula, 4 panes |
| Obrero de construcción | -2 | +20% velocidad minando con pico. -10% daño recibido. | Pico de piedra, 16 antorchas |
| Guardia de seguridad | -2 | Acostumbrado al turno de noche. Incluye: Ojos de gato. | Escudo, 16 antorchas |
| Carpintero | +2 | +40% velocidad rompiendo bloques de madera con hacha. | 32 tablones de roble, mesa de crafteo |
| Ladrón | -6 | Sabe moverse sin ser visto. +5% velocidad. Incluye: Discreto. | 4 manzanas |
| Chef | -4 | Toda la comida te llena +2 de hambre extra. | Ahumador, 4 filetes crudos |
| Reparador | -4 | +15% velocidad para romper cualquier bloque. | 6 lingotes de hierro |
| Granjero | +2 | 35% de probabilidad de cosecha doble en cultivos maduros. | Azada de piedra, 16 semillas, 8 polvo de hueso |
| Pescador | -2 | Vive del río. Incluye: Pescador aficionado. | Caña de pescar, 2 bacalaos cocinados |
| Doctor | +2 | Te curas un 25% más rápido. | 1 manzana dorada |
| Enfermero/a | +2 | Te curas un 15% más rápido. | 2 pociones de curación |
| Veterano | -8 | +15% daño cuerpo a cuerpo. Ya nada le asusta. Incluye: Valiente. | Espada de hierro |
| Leñador | 0 | Taladores profesionales. Incluye: Hachero. | Hacha de hierro |
| Instructor de fitness | -6 | +8% velocidad y te da hambre un 15% más lento. | 4 manzanas |
| Volteador de hamburguesas | +2 | La comida te llena +1 de hambre extra. | 4 filetes cocinados |
| Electricista | -4 | Inmune a los rayos. | 32 redstone, 4 repetidores |
| Ingeniero | -4 | -50% de daño por explosiones. | 4 pistones, 16 redstone, 2 TNT |
| Herrero | -6 | +25% velocidad minando con pico. | 8 lingotes de hierro |
| Mecánico | -4 | +10% velocidad para romper bloques. | Vagoneta, 16 rieles |

| Rasgo | Puntos | Efecto |
|---|---|---|
| Fuerte | -10 | +25% daño cuerpo a cuerpo y más empuje a los enemigos. |
| Robusto | -6 | +10% daño cuerpo a cuerpo y +1 corazón. |
| Atlético | -6 | +12% velocidad de movimiento. |
| En forma | -6 | +2 corazones y +5% velocidad. |
| Aprendiz rápido | -6 | +30% de experiencia ganada. |
| Afortunado | -4 | +1 de suerte: mejor botín en cofres y pesca. |
| Ojos de gato | -2 | Ves en la oscuridad (visión nocturna en lugares oscuros). |
| Comedor ligero | -4 | Te da hambre un 25% más lento. |
| Piel gruesa | -8 | -15% de daño recibido. |
| Curación rápida | -6 | Te curas un 40% más rápido. |
| Ágil | -4 | -40% de daño por caída. |
| Estómago de hierro | -3 | Inmune a la intoxicación por comida (efecto Hambre). |
| Discreto | -4 | Los monstruos te detectan a la mitad de distancia. |
| Valiente | -4 | Inmune a Ceguera y Oscuridad. |
| Diestro | -2 | +10% velocidad de ataque. |
| Hachero | -4 | +50% velocidad talando con hacha. |
| Manitas | -8 | +20% velocidad para romper cualquier bloque. |
| Pescador aficionado | -4 | 30% de probabilidad de pescar el doble. |
| Adicto a la adrenalina | -4 | Con menos de 30% de vida obtienes Velocidad II. |
| Débil | +10 | -25% daño cuerpo a cuerpo y menos empuje. |
| Endeble | +6 | -10% daño cuerpo a cuerpo y -1 corazón. |
| Fuera de forma | +6 | -8% velocidad de movimiento. |
| Sedentario | +10 | -15% velocidad y -2 corazones. |
| Aprendiz lento | +6 | -30% de experiencia ganada. |
| Desafortunado | +4 | -1 de suerte: peor botín en cofres y pesca. |
| Glotón | +4 | Te da hambre un 25% más rápido. |
| Piel fina | +8 | +15% de daño recibido. |
| Curación lenta | +6 | Te curas un 40% más lento. |
| Torpe | +2 | +40% de daño por caída. |
| Estómago débil | +3 | La comida en mal estado también te da Náusea. |
| Llamativo | +4 | Los monstruos te detectan desde un 50% más lejos. |
| Cobarde | +2 | Al recibir daño de un monstruo te entra Debilidad. |
| Asmático | +5 | Correr te da mucha más hambre. |
| Sobrepeso | +6 | -5% velocidad y +50% daño por caída. |
| Obeso | +10 | -10% velocidad, +100% daño por caída y te da más hambre. |
| Bajo peso | +6 | -2 corazones. |
| Pacifista | +4 | -25% de daño a las criaturas. |
| Insomne | +6 | Dormir no te descansa: al despertar tienes Lentitud y Fatiga minera 1 min. |

## Editar o agregar

- Rasgos: `src/main/java/com/imcraft/profesiones/data/Traits.java`
- Profesiones: `src/main/java/com/imcraft/profesiones/data/Professions.java`

Cada entrada es una línea como esta:

```java
add(new Trait("fuerte", "Fuerte", -10, "fuerza", "+25% daño...").damage(0.25).knockback(0.5));
```

- El número es el costo en puntos: negativo cuesta y positivo da.
- El grupo (`"fuerza"`) hace incompatibles los rasgos que lo comparten.

Efectos disponibles: `damage`, `speed`, `health`, `attackSpeed`, `luck`, `knockback`, `damageTaken`, `healing`, `fall`, `hunger`, `xp`, `mining`, `pick`, `axe`, `fire`, `projectile`, `explosion`, `visibility`, `vsMobs`, `crops`, `fish`, `food` y `flag(...)`.
