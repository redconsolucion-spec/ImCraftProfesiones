# Mochilas propias (diseño con el usuario, 3-dic-2026; sin codear)

**Estado:** TODO HECHO y compilado el 3-dic (5.13.0 retales, 5.13.1 mochilas, 5.13.2 peso de carga + mejoras de peso, 5.13.3 mochila rota y bulto, 5.13.4 las 16 mejoras, 5.13.5 teclas, linterna, ruido y cantimplora). Falta que el usuario lo pruebe.

- Visor de mochilas y retales: https://claude.ai/artifact/WNL1aSJTvCWqSWb5tXTA3e
- Visor de mejoras sobre la militar grande: https://claude.ai/artifact/PcNcWwu7mE3sVzVowxw5Sw
- Generador: `tools/mochilas3d.py` (`vista salida.html`, `mejoras salida.html`, `modelos [retales|mochilas|mejoras]` escribe al mod). El personaje usa `res=2` para que el visor pese menos. Para la tanda 2: agregar a `MEJORAS_MOD`/`modelos_mejoras` las que se ven y sus íconos.

## De dónde viene
Plan viejo del HISTORIAL («4, Peso + mochilas + costura»). Ya hecho: la mesa de costura con sus 3 mejoras (la **máquina de coser** da «nivel alto», sin recetas que lo usen todavía) y rasgar la ropa propia → trapos (`outfit/OutfitArmorItem`, Shift + clic derecho). **Falta todo lo demás.** Hay **Curios** (lo exige el mod; ya se usa para el equipo de protección: `item/ProteccionItem`, `client/proteccion/ProteccionRenderer`) y ropa 3D GeckoLib. El modpack NO tiene Sophisticated Backpacks (en `data/Mesas` hay una regla `sophisticatedbackpacks:*` sin uso). Hay `the_last_day:backpack_01..05` en los IDs, pero el usuario quiere mochilas propias.

## Decisiones del usuario
- **Sí** al peso de lo que cargas.
- **Sí** a los retales según el material de la ropa al rasgar.
- Todas las mejoras aprobadas. **Las de peso no ocupan espacio de mejora.** Armazón de aluminio −35 % (aguanta más peso y caminatas largas), **sin espacios extra**.
- Armazón como el **ALICE** (foto del usuario): tubos a los lados en arco, varilla central, 2 travesaños, **charola perforada abajo donde descansa la mochila**, riñonera acolchada. Negro en la militar grande, aluminio en las demás.

## Mochila rota (5.13.3, decidido 3-dic; gráficos en visor, falta su visto bueno y el «dale»)
Visor: https://claude.ai/artifact/7iEE8JajAVkg385QdJgswV (`tools/mochilas3d.py bultos salida.html`).
- Rota **sí se abre**; cargándola (puesta, mano o inventario), cada 30 s 25 % de que se caiga una pila al azar, con mensaje. En el piso no pierde.
- Ítems nuevos: **bolsa de plástico negra** (botín: cocina, supermercado, bodega; pila de 16) y **sábana blanca** (botín: recámara, motel, hospital; costura: 6 trapos o 3 lanas blancas).
- Mochila rota + bolsa o sábana (a mano) → **bulto** (bolsa negra amarrada o sábana blanca amarrada). **Envuelta no se abre** y no pierde cosas.
- El bulto va **solo en la mano principal o secundaria** (no espalda ni inventario: al cambiar de casilla pasa a la otra mano si está libre; si no, cae al piso). **Pesa completo, sin reducción**. **Si pesa más que tu límite, ocupa las dos manos.**
- Desenvolver: el bulto solo en la cuadrícula del inventario → mochila rota (con todo) + la bolsa o la sábana. Luego se repara aparte con retales + hilo.
- Las mejoras quedaron en 5.13.4 (espacio y protección) y 5.13.5 (acceso rápido).

## Con el almacenamiento (decidido 3-dic, al dar la luz verde: «dos tandas»)
- Lo de adentro de la mochila es un inventario estándar de Forge (`IItemHandler`, capacidad del ItemStack); la mochila en el piso también lo expone. Así el succionador, las terminales y las tolvas la leen como un cofre. Los espacios especiales respetan sus filtros desde fuera (`isItemValid`). El peso se calcula leyendo ese inventario.
- **Candado:** la mochila guarda el UUID del dueño. **Solo el dueño y SU sistema de almacenamiento** sacan cosas; cada bloque de la red guarda el UUID de quien lo puso.
- **El succionador solo saca, nunca mete.** Un aparato que meta con filtros (p. ej. alimentar la fragua) queda como idea del almacenamiento; la mochila ya acepta inserción desde fuera.

## Retales (6)
Tela (trapo; a mano), mezclilla, lona, militar (camuflaje), nylon y cuero (tijeras o cuchillo). Salen al rasgar según el material de la prenda, también ropa de otros mods (por nombre/etiqueta).

## Mochilas (15) y espacios (un cofre = 27; el inventario = 36)
| Mochila | Espacios | Notas |
|---|---|---|
| Bolsa de trapos | 6 | A mano: 6 trapos + hilo |
| Huacal de carga | 9 | Carpintería (palos, tablas, cuerda); con mecapal; para bloques y cosas grandes |
| Morral de mezclilla | 9 | Costura; va cruzado, al costado |
| Hidratación | 6 | Depósito de 2 L (~8 tragos), manguera al tirante, bebe con tecla; agua sin purificar enferma (Tough As Nails); tiendas de deporte |
| Escolar | 12 | Botín: papelerías, escuelas, casas |
| Lona | 15 | Costura: retales de lona + correas de cuero |
| Cuero | 18 | Costura; aguanta más golpes |
| Herramientas | 12 + 6 | Las 6 son solo para herramientas; máquina de coser; ferreterías |
| Primeros auxilios | 12 + 6 | Las 6 son solo para medicinas; hospitales, ambulancias |
| Térmica | 12 | La comida se echa a perder más lento (como hielera); restaurantes |
| Bolsa de lona policiaca | 21 + 3 | Las 3 son para armas cortas y cargadores; maleta cruzada; comisarías y patrullas |
| Excursionista | 27 | Armazón de fábrica y saco de dormir; máquina de coser; tiendas de deporte |
| Táctica | 27 + 4 | Las 4 son para munición; bases militares, armerías |
| Montañismo | 36 | Armazón de fábrica; máquina de coser, nivel alto |
| Militar grande | 45 | Verde olivo, 3 bolsas por fuera, armazón ALICE negro, colchoneta, cantimplora; solo bases militares, rara; muy pesada |

Números míos para afinar. Calidad según la habilidad de Costura. Durabilidad: se parcha con retales de su material.

## Mejoras (19)
Se cosen en costura (⚙ = máquina de coser); se descosen recuperando una parte. Espacios de mejora: trapos 0; chicas 1 (morral, escolar, huacal, hidratación); medianas 2 (lona, cuero, herramientas, primeros auxilios, térmica, policiaca); grandes 3 (excursionista, táctica, montañismo, militar grande).

**De peso (no ocupan espacio; se combinan multiplicando, las tres ≈ −59 %):** correas acolchadas −15 %; cinturón de cadera ⚙ −25 % (solo grandes); armazón de aluminio ⚙ −35 % (excursionista, montañismo y militar grande lo traen de fábrica).

**Ocupan espacio:** bolsillos extra (+3) · bolsas MOLLE (+2 c/u, hasta 2; táctica, militar grande, policiaca) · compartimento de papeles (+4 solo papel) · bolsa térmica interior (4 como hielera) · forro impermeable (no se moja lo de adentro; se ve una bolsa seca amarilla que asoma) · fondo reforzado de cuero (se gasta la mitad) · candado (solo el dueño abre la puesta en el piso; se rompe con cizalla o palanca, con ruido) · forro silencioso (fieltro; sin él, una mochila llena de latas o herramientas hace ruido) · funda de camuflaje · tiras reflejantes (te ven compañeros y zombies) · bolsa de acceso rápido (3 con tecla) · portaarma lateral (arma larga por fuera, tecla) · mosquetones (2 herramientas por fuera) · portacantimplora · linterna en el tirante (pilas) · doble fondo ⚙ (2 ocultos al revisar la mochila tirada).

Nota: portaarma y la segunda cantimplora van del mismo lado (se enciman): acomodarlas en lados distintos o que no se puedan juntas.

## Plan de entregas
Detalles de cómo quedó: ESTADO §3 (Mochilas, Peso de lo que cargas). Números para afinar: `data/Mochilas` y `server/Carga`.
1. **5.13.0 retales** por material al rasgar.
2. **5.13.1 las 15 mochilas**: Curios (espalda), se ven puestas en 3D, tecla para abrir, en el piso (colocable) y abrirla ahí, recetas, botín, calidad, durabilidad, espacios especiales, agua de la de hidratación.
3. **5.13.2 peso de lo que cargas**: peso por tipo de objeto (también lo de la mochila), límite según músculo y peso corporal (`server/Peso`), lentitud, cansancio y más daño al caer, en «Mi personaje»; mejoras de peso.
4. **5.13.3 mejoras de espacio y protección.**
5. **5.13.4 mejoras de acceso rápido**: teclas, mosquetones, linterna (sin mod de luces dinámicas hay que simularla: puede verse menos fina) y forro silencioso (ruido propio de las mochilas; el sistema de ruido completo sigue como idea posible).

## ¿Todo de una?
El usuario preguntó si se puede mandar todo junto (solo pregunta, sin luz verde). Respuesta: sí, de corrido sin pedir permiso entre partes, pero **compilando y con commit por cada parte** y un solo jar al final; ~4-6 h de trabajo; si el chat se acaba, el siguiente retoma desde aquí. Opciones: **todo seguido** o **dos tandas** (retales + mochilas + peso de carga; luego mejoras).

Después de las mochilas va el almacenamiento: `docs/PROPUESTA_ALMACENAMIENTO.md`.
