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

## Libros de habilidad

Hay 27 libros: 9 habilidades con 3 volúmenes cada una. Se leen con **clic derecho durante 3 segundos** y dan un bono **permanente** que se suma a tus estadísticas.

- Cada jugador puede leer cada libro una sola vez, y para leer el Vol. II hay que haber leído el Vol. I.
- El libro **no se gasta**: lo puedes pasar a otro jugador.
- Los bonos de los libros se conservan aunque un operador reinicie tu profesión.

| Habilidad | Bono por volumen |
|---|---|
| Combate | +5% daño cuerpo a cuerpo |
| Atletismo | +3% velocidad de movimiento |
| Primeros auxilios | +10% curación |
| Minería | +10% velocidad minando con pico |
| Tala | +10% velocidad talando con hacha |
| Agricultura | +10% probabilidad de cosecha doble |
| Pesca | +10% probabilidad de pesca doble |
| Nutrición | -5% hambre |
| Resistencia | +1 corazón |

**Dónde se consiguen:**
- **Cofres:**
  - Casas de aldea y minas abandonadas: Vol. I.
  - Mazmorras, templos, puestos de saqueadores, barcos hundidos e iglús: Vol. I y II.
  - Bibliotecas de fortalezas, mansiones y ciudades antiguas: Vol. II y III.
- **Bibliotecario:**
  - Aprendiz: Vol. I por 10 esmeraldas.
  - Oficial: Vol. II por 20 esmeraldas.
  - Experto: Vol. III por 32 esmeraldas.
- **Comerciante errante:** Vol. I y, a veces, Vol. II.

Los libros **no se pueden fabricar**: solo se encuentran o se compran.

## Compilar el .jar

Opción A, en GitHub (sin instalar nada):
1. Sube esta carpeta a un repositorio de GitHub.
2. Ve a la pestaña **Actions**, abre "Compilar mod" y luego **Run workflow** (también se ejecuta solo con cada push).
3. Cuando termine, descarga el artefacto **imcraftprof-jar**. Adentro está `imcraftprof-1.3.0.jar`.

Opción B, en tu PC:
1. Instala **Java 17** (JDK), por ejemplo Temurin 17.
2. En esta carpeta ejecuta `gradlew build` en Windows, o `./gradlew build` en Mac o Linux.
3. El mod queda en `build/libs/imcraftprof-1.3.0.jar`.

La primera compilación tarda varios minutos porque descarga Minecraft y Forge.

## Instalación

Pon el `.jar` en la carpeta `mods` **del cliente y del servidor**. Tiene que estar en los dos.

## Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/profesion` | Todos | Muestra tu profesión y tus rasgos |
| `/profesion elegir` | Todos | Abre de nuevo la pantalla si la cerraste sin elegir |
| `/profesion reiniciar [jugadores]` | Operadores | Borra la elección y vuelve a abrir la pantalla |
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
