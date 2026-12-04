# ImCraft: Profesiones — instrucciones para Claude

Mod de Minecraft **Forge 1.20.1** (paquete `com.imcraft.profesiones`, modid `imcraftprof`). Repo `redconsolucion-spec/ImCraftProfesiones`.

## Al empezar (siempre)
1. Trabaja en la rama **`plano-propio`**. **Nunca** en `main`.
2. Lee `docs/ESTADO.md` completo (es corto: reglas, decisiones, dónde está cada cosa, lo último y próximos pasos).
3. **No leas `docs/HISTORIAL.md` entero** (es el archivo grande). Búscalo con `grep -n` por versión o palabra clave y lee solo ese tramo.
4. Herramientas y generadores: `tools/LEEME.md`.
   `docs/archivo/` son respaldos de versiones viejas de los documentos: no leerlos salvo que haga falta algo de ahí.
5. Dile al usuario en pocas líneas qué entendiste y qué harás primero, y **espera su "dale"**.

## Reglas del usuario (resumen; las completas están en ESTADO.md §1)
- **No codear sin permiso** ("dale", "ok", "sí", "avanza" lo dan; "no codees" o "solo responde" = solo contestar).
- **No usar el servidor de prueba** (`prueba.yml`). Se compila con `build.yml` y el usuario prueba en el juego.
- **Gráficos y modelos 3D solo cuando el usuario los pide.** Para diseños nuevos quiere verlos antes en el visor 3D publicado (ligero, que cargue en el celular); para gráficos de algo ya decidido, directo al mod. Si no está claro, preguntar (ESTADO §1).
- Español de México, respuestas cortas y claras. Si algo no es seguro, verificarlo o decirlo.
- Entregas chicas que compilen; planes antes de proyectos grandes.

## Al terminar (relevo entre cuentas y chats)
- Actualiza `docs/ESTADO.md` (qué se hizo, qué falta, versión) y haz **commit + push a `plano-propio`**. Lo que no está en el repo se pierde al cambiar de cuenta o de chat.
- Mensajes de commit al estilo del repo (`4.19.0: ...`, `ESTADO: ...`). Respeta el pie de atribución que indique la sesión.
- Si trabajan dos cuentas, `git pull` antes de empezar y no trabajar las dos a la vez en la misma rama.

## Ahorrar tokens
- Una tarea por chat. Al cerrar, dejar anotado el relevo en ESTADO.md.
- Leer solo los archivos necesarios; no revisar todo el repo.
- No generar visores, capturas ni vistas previas salvo que el usuario las pida o sea un diseño nuevo (ver arriba).
