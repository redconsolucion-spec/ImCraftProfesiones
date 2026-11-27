# ImCraft: estado del proyecto (para continuar en un chat nuevo)

Última actualización: 27-nov-2026. Versión del mod: **2.13.0** (más commits posteriores sin subir versión).

> **Para Claude en el chat nuevo:** lee este archivo completo antes de hacer nada. Aquí están las reglas de trabajo del usuario, lo hecho y lo pendiente.

---

## 1. Reglas de trabajo del usuario (respetarlas siempre)

- **No codear sin permiso.** Cuando el usuario dice "no codees" o "solo responde", solo se contesta. Se codea cuando aprueba ("dale", "ok", "sí", "avanza", "confío en lo que haces").
- **Confía en mis decisiones de diseño** ("lo dejo en tus manos"), pero hay que presentar planes antes de proyectos grandes.
- **NO probar en el servidor de prueba (workflow `prueba.yml`).** Tarda demasiado. Se revisa con vistas previas (`tools/lcpreview.py`) y el usuario prueba en el juego.
- **Google Cloud: olvidarlo** hasta que se compre la VM ("Lo de cloud olvídalo, eso hasta que se compre la vm").
- Idioma: español de México. Respuestas cortas y claras.
- Honestidad: si algo dicho de memoria no es seguro, verificarlo o decirlo.
- Descarga del mod para el usuario: GitHub → Actions → la última ejecución de "Compilar mod" → sección Artifacts → `imcraftprof-jar`. Para compilar sin push: `gh workflow run build.yml --ref main`.

## 2. Decisiones tomadas

- Plataforma: **Forge 1.20.1 (47.4.28)**. Se evaluó migrar a NeoForge 1.21.1 o Fabric: **no conviene**. Vehicle Restored solo existe en 1.20.1, y TaCZ y Lost Cities tienen ports no oficiales en otras versiones. Si algún día se migra, que sea a NeoForge 1.21.1 y con el proyecto terminado.
- Filosofía: inspirado en Project Zomboid pero "más que PZ" ("me gusta fluir"). Realista: usar todos los ítems de Minecraft (diamante y netherita incluidos) con sentido.
- Edificios: se amueblan **al generarse** (no amueblado automático después).
- Mundo: terreno plano arriba con lomitas, ríos, árboles y mar, pero conservando la profundidad (cuevas, deep dark y ciudades antiguas). Datapack en `tools/terreno/pack`.

## 3. Dónde está cada cosa

- **Repo:** `redconsolucion-spec/ImCraftProfesiones` (rama `main`). Paquete Java `com.imcraft.profesiones`, modid `imcraftprof`.
- **Workflows:**
  - `build.yml` compila con cada push a main (también manual).
  - `prueba.yml` es el servidor de prueba: **no usar**, ver reglas.
  - `inspect.yml` sirve para inspecciones temporales: descarga jars y corre javap en Actions, porque desde el entorno local no se llega a CurseForge ni a Modrinth.
- **Usar `gh api` (REST)**: GraphQL da 403.
- **Generador de edificios** (Python, `tools/`):
  - `lcgen.py`: motor. Hace plano → rejilla 3D → partes de Lost Cities. También se encarga de muebles Refurbished, banqueta (`frame`), validación de blockstates y botín por mueble (y por tipo de cuarto: `"E@dormir"`).
  - `planos.py`: el DSL de planos (`room`, `door`, `f`, `fd`, `row`, `stair`, `gap`).
  - `edificios.py`: los 17 edificios de servicio (policía, hospitales, escuela, iglesia, etc.). `main` escribe `edificios.json` (tamaños) y actualiza los citystyles.
  - `residencial.py`: paquete 2, con 15 edificios (casas, departamentos, vecindad, tiendita, farmacia, panadería, fonda, papelería, lavandería, taller, bodega, banco, oficinas).
  - `importar.py`: convierte un `.nbt` de bloque de estructura en edificio de Lost Cities. Uso: `python3 importar.py ref/X.nbt clave "Nombre" [norte|sur|este|oeste] [factor]`. Registra el edificio en `importados.json`. Cambia los bloques de Copycats por bloques vanilla y la nieve por bloque de nieve o alfombra.
  - `gen_citystyles.py` escribe el citystyle. `lcpreview.py` hace las vistas previas (iso y planta por nivel). `botin.py` genera las tablas de botín.
  - `casas20/`: datos y renderizador de los 20 planos de casas no rectangulares (ver §5).
- **Java clave** (`src/main/java/com/imcraft/profesiones/`):
  - `world/BuildingOrienter.java`: gira los edificios hacia la calle. Tiene `settled()` y `key()`.
  - `world/VehicleSpawner.java`: vehículos abandonados (ver §4).
  - `world/WorldServices.java`: corte de agua y luz por día.
  - `world/SpawnManager.java`: aparecer en el lugar de trabajo.
  - `world/CityPack.java`: paquete integrado `ciudades`, que sobreescribe los citystyles de LC y de LCMT.
  - `mixin/VrServerFieldsMixin.java`: arreglo de Vehicle Restored en servidor dedicado.
  - `config/KitConfig.java`: todos los ajustes.
- **Lienzo de diseño con los 20 planos:** https://claude.ai/artifact/C9U9ZnYS8LPb94i3qVXPWW
- **IDs del modpack:** el usuario exporta `imcraftprof_ids.txt`; pedirlo si hace falta.

## 4. Lo hecho recientemente

- **2.13.0, paquete 2:** 15 edificios residenciales y comerciales amueblados, con botín por tipo de cuarto. Están integrados al citystyle y a `edificios.json`.
- **Vehículos abandonados** (`VehicleSpawner`): Vehicle Restored no genera vehículos de forma natural, así que el mod los pone en chunks nuevos:
  - en calles, más o menos 18 % de los tramos;
  - en edificios: gasolinera, súper (carritos), taller (a veces sin motor), cochera, granja (tractor), retén (todoterreno), policía, bomberos, hospital, motel y escuela;
  - en el campo, de forma rara.
  Salen con poca gasolina, golpeados, de color gastado y sin llave. Usan las marcas de concreto amarillo de las cocheras. Los ajustes son `vehiculos_abandonados`, `vehiculos_probabilidad_calle` y `vehiculos_probabilidad_campo`.
- **Arreglo de Vehicle Restored 2.0 en servidor dedicado:** el servidor tronaba con `NoSuchFieldError frontWheelRotation`, porque el mod usa campos `@OnlyIn(CLIENT)` en el servidor. Ahora un mixin solo de servidor redirige esas lecturas y escrituras. Se probó una vez y funcionó.
- **Casa moderna importada** (`casa_moderna`, 3×3 chunks) del `.nbt` que mandó el usuario. **Está sin muebles ni puertas** porque así venía; queda pendiente amueblarla.
- Antes de eso:
  - edificios orientados a la calle con banqueta (2 bloques al frente, 1 a los lados);
  - el terreno;
  - HUD con día y hora; estadísticas al morir;
  - cortes de servicios;
  - aparecer en el lugar de trabajo;
  - 17 edificios de servicio.

## 5. En curso: 20 casas no rectangulares

- Ya están los planos en el lienzo (enlace en §3); las fuentes en `tools/casas20/datos.py`.
- **El usuario los está revisando.** Falta su visto bueno o sus cambios.
- **Siguiente paso, cuando apruebe:** ampliar el generador para huellas que no sean rectangulares. Necesita:
  - muros exteriores siguiendo el contorno;
  - zonas exteriores (patio, jardín) y techadas abiertas (portal, cochera, porche);
  - terrazas y azotea en pisos parciales, techos por volumen;
  - chaflanes y octágono (`cortes`).
- Después: construir las 20, revisar con vistas previas y entregar.
- **Sugerencias de casas descargables** (Planet Minecraft, Abfielder, Minecraft-Schematics): ya se le pasaron al usuario. Él las bajaría y las mandaría. Para eso hay que agregar a `importar.py` los formatos `.litematic` y `.schem` (ahora solo lee `.nbt`), y el `.schematic` viejo (pre-1.13) con tabla de IDs heredados. Ojo con las licencias si el modpack se publica.

## 6. Pendientes (en orden aproximado)

1. Las 20 casas no rectangulares (§5).
2. Amueblar la casa moderna (puertas, muebles Refurbished, botín por cuarto).
3. Opción "solo edificios ImCraft" en Lost Cities.
4. Detalles de muebles que vio el usuario: esperando sus capturas.
5. Cascos que traspasan el cabello: esperando capturas.
6. Posible mod extra de muebles con taquillas (OP Decor o Paladin's): decisión del usuario.
7. Opcional (ofrecido): cambiar las sea lanterns del techo por luces de Refurbished, para que se apaguen con el corte de luz.

**Paquetes anotados, sin empezar:**
- **3, Mapa cerrado:** ciudades (el mod limita el mundo según el número de ciudades; más ciudades, mundo más grande), borde, cerco de cuarentena, **bases militares**, pregeneración. La pregeneración y la subida a GC quedan para cuando haya VM.
- **4, Peso + mochilas + costura:**
  - El peso hace lento y puede dañar si te pasas.
  - Mochilas propias y mejorables (empiezan de trapos).
  - Rasgar ropa da tiras según el material: tela/trapo, mezclilla, lona/tela dura y militar, incluida ropa de otros mods. Con la mano solo se rasga la tela; lo demás con tijeras, cuchillo o espada.
  - Hilo. Mesa de costura con mejoras y ventajas.
- **5, Recetas y estaciones:**
  - Bloquear recetas vanilla.
  - Lo que se sabe por sentido común se hace a mano (lanza: palo + cuchillo o tijeras + tela o cinta); lo demás requiere mesas o profesión.
  - **Fragua:** hierro crudo + lingotes → metal fundido según material, y se genera **escoria**. Con mucha escoria sale mala calidad, así que hay que dar mantenimiento. Lo mismo aplica a otras mesas.
  - Moldes (hoja de espada) y ensamblar hoja + mango.
  - Los cascos también sirven para otras cosas.
- **6, Supervivencia avanzada.**
- **7, Ambiente.**
- **Gráficos y clima:** solo instalar mods. La PC de juego tiene una RTX 3050 de 8 GB; la otra es de oficina, para pruebas.

## 7. Datos técnicos útiles

- **Lost Cities 1.20-7.5.9:**
  - La paleta va envuelta: `{"palette":[...]}`.
  - Los multiedificios se nombran `<clave><x><z>`.
  - Lost Cities no gira edificios; los gira nuestro `BuildingOrienter`.
  - Perfil `imcraft` en `tools/imcraft.json`.
- **Refurbished:**
  - `facing` es la espalda del mueble.
  - Los contenedores aceptan botín de Lost Cities.
  - La configuración del servidor se cambia por reflexión.
- **Vehicle Restored** (port de MrCrayfish 0.45.2):
  - Claves NBT: `EngineStack`, `HasEngine`, `WheelStack`, `CurrentFuel`, `FuelCapacity`, `Color` (int array), `Health`, `MaxHealth`, `KeyNeeded`.
  - Motores: `<tier>_<small|large|electric>_engine`.
  - Jar en CurseMaven: `vehicle-restored-1791462:9637150`.
- **Pruebas:** el servidor de prueba existe pero **no se usa** por decisión del usuario.
