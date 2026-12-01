# Vistas previas de refuerzos de autos (no va en el mod)

Dibuja los modelos reales de Vehicle Restored (JSON de Blockbench) con las piezas de refuerzo propuestas, con búfer
de profundidad. Ilustrativo: colores planos para texturas vanilla, textura real para las de Vehicle Restored.

1. Modelos y texturas: correr el workflow `inspect.yml` (trabajo `vehiculos`); imprime un .tgz en base64 con líneas
   `B64:`. Juntarlas: `gh run view <id> --log | grep "^vehiculos" | grep "B64:" | sed 's/.*B64://' | awk '{print $1}' > m.b64`
   y luego `base64 -d m.b64 > m.tgz && tar xzf m.tgz` en una carpeta de trabajo.
2. Copiar ahí estos scripts y correr, por ejemplo:
   - `python3 render_3niveles.py -35 salida.png` (3 autos × 3 niveles, de frente; 145 = desde atrás)
   - `python3 render_pala.py` (minibús reforzado con pala en V)
   Las rutas de salida están fijas en los scripts; cambiarlas si hace falta.

Piezas (`autos.py`): `ventana(nivel, cara)` = tablones / lámina con mirilla / reja soldada; `costados` = tablones /
lámina corrugada / placa con remaches; `defensa3` = vigas / lámina doblada en V / tubo de acero (o `pala` en V);
`puas3` = estacas / varillas / púas de acero.
