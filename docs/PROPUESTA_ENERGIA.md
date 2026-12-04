# Energía 5.15 (diseño con el usuario, 4-dic-2026; sin codear)

Va ANTES de los tubos: la energía es la **5.15**; tubos pasan a **5.16**, mesas conectadas **5.17**, fragua conectada y terminal de mano **5.18**. Gráficos 3D realistas directo al mod. Números míos para afinar (todo en ajustes). Unidades: **u/s**; día de juego = 1 200 s (≈10 min de día, ≈7 de noche); batería básica 2 000 u.

## Entregas
- **5.15.0 cuenta de potencia (HECHA 4-dic; consumos de otros mods se registran al usarlos o abrirlos, no solos):** cada fuente produce u/s y cada aparato pide u/s (tabla en ajustes); si no alcanza, baterías; si tampoco, los aparatos no se usan y los focos se apagan. Los muebles de otros mods cuentan también las fuentes caseras y baterías (hoy solo red y generador de Refurbished). Generador de Refurbished deja de ser infinito: 30 u/s. **Multímetro** (3D): producción, consumo y carga de la zona. **Panel** con curva del sol (100 % mediodía, 30 % amanecer/atardecer, 0 noche), 20 % nublado/lluvia, 0 tormenta, se ensucia −10 %/semana (trapo). **Molino**: bioma (llanura, playa, montaña, desierto ×1.3; bosque, selva ×0.6), obstáculos a 3 bloques −5 % c/u, lluvia ×1.2, tormenta como hoy.
- **5.15.1 (HECHA 4-dic) anemómetro** (bloque con cazoletas que giran según el viento y objeto de mano; viento actual y si sube o baja) y **mejoras** visibles: seguidor solar +25 %; aspas de fibra +20 % y freno de tormenta; volante de inercia del pedal; regulador de carga de baterías.
- **5.15.2 (HECHA 4-dic) generador armado** (abajo). Diésel por ahora de botín (garrafa de 10 L); la toma queda puesta para el depósito de la 5.15.3.
- **5.15.3 biodiésel:** a mano en química (aceite + etanol + lejía → biodiésel + glicerina → jabón) y **en masa**: planta con corriente de 3 bloques 3D: prensa de aceite eléctrica (semillas a granel, aceite de cocina usado de botín en casas y restaurantes, sebo), reactor por lotes (64 L, calienta y mezcla, gasta luz), decantador (separa glicerina, llena garrafas); mejoras (agitador, tanque grande), desgaste. Etanol en masa: alambique (idea aceptada 1-dic). **Depósito grande** (decidido 4-dic): tanque cilíndrico 3D de 2×2 que guarda miles de litros; se llena con garrafas o directo del decantador si están conectados; los generadores con la toma se conectan con **manguera** (ya existe) hasta ~16 bloques; varios generadores del mismo tanque; medidor de nivel; fugas con golpes o explosiones.
- **5.15.4** rueda hidráulica (4-8 u/s con agua corriente), turbina de río (12), caldera de vapor (15; leña/carbón + agua), termopar de fogata (0.5).
- **5.15.5** biogás (revisar si el biodigestor da gas) y alternador del auto (verificar si Vehicle Restored lo permite).

## Consumos propuestos (u/s)
Foco 0.5 · refri de otros mods 1 · congelador de otros mods 1.5 · cámara fría 0.5 (ya) · congelador del almacén 1 (ya) · estufa 4 al usar · horno/microondas 5 · tostador/licuadora 3 por uso · lavadora/lavavajillas 4 · tele 1 (ya) · estéreo 0.5 · computadora/impresora 1.5 · reloj/alarma 0.05 · bomba de gasolina 3 al despachar · mesas eléctricas o con motor 20 por fabricación · inversor 15 por pieza (hoy 5) · soldadora del auto 30 (hoy 10) · compresor de red 0.1 reposo / 3 al mover · terminal de red 0.5 · succionador 2.

## Generador armado (5.15.2) — decidido 4-dic
Visor 3D + maqueta de la ventana (pedido por el usuario 4-dic): https://claude.ai/artifact/EYkg4pocbK5xdbAFBL146m — se genera con `python3 tools/generador3d.py vista salida.html` (modelos en `tools/generador3d.py`, ventana en `tools/generador_interfaz.html`; aún no escribe al mod).
Ocupa **2 bloques** (como cama). El **bastidor** (con depósito integrado; soldadura) es el bloque principal: clic = **ventana propia** dibujada a mano (estilo terminal) con el **contorno del generador** (referencia: foto del usuario de un generador industrial: centralita, filtro de aire, salida de gases, bloque motor, refrigeración, desconectador de emergencia, disyuntor, puesta en marcha, baterías, depósito, bastidor) y una casilla por pieza en su lugar. **Borde: rojo** = obligatoria vacía; **azul** = puesta y acepta mejora (u opcional vacía); **verde** = al máximo. La mejora se mete en la casilla de la pieza.

| Casilla | Pieza | Mejoras |
|---|---|---|
| Motor (obligatoria) | motor de Vehicle Restored (gasolina, 20 u/s) | 1) **motor diésel** (pieza nueva, taller mecánico; reemplaza al de VR, que se devuelve; diésel/biodiésel, 30 u/s, gasta menos) → 2) **turbocompresor** +25 % → verde |
| Alternador (obligatoria) | alternador (ya existe) | devanado de cobre reforzado +15 % |
| Refrigeración (obligatoria) | radiador (sin él se sobrecalienta y apaga) | ventilador eléctrico (más carga sin calentarse) |
| Centralita (obligatoria) | tablero con paro de emergencia y disyuntor (salta si se pide de más; restablecer) | transferencia automática (prende/apaga solo según baterías <20 % / llenas) |
| Depósito (viene con el bastidor) | — | 1) tanque extra (doble autonomía) → 2) **toma para depósito grande** (se conecta con manguera a un depósito externo) → verde |
| Filtro de aire (opcional) | filtro (menos desgaste) | doble etapa |
| Salida de gases (opcional) | silenciador | silenciador residencial |
| Puesta en marcha (opcional) | baterías + motor de arranque (sin esto, cuerda que a veces falla) | — |
| Carcasa (opcional) | carcasa insonorizada | — |

Ventana además: casilla de combustible con medidor (gasolina; con motor diésel, diésel o biodiésel), potencia dada / pedida, temperatura, horas de uso, vida de cada pieza (barrita en su casilla), botones arrancar (cuerda o eléctrico), paro de emergencia y restablecer disyuntor. Lo puesto **se ve en el 3D** pieza por pieza. Ruido que atrae zombies; piezas con vida que se reparan. Gasolina: garrafas de botín (verificar si sirve el `jerry_can` de Vehicle Restored).
