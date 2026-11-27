# Prueba de generación de edificios

Errores en el log: **2**
- `Exception: Expected BEGIN_OBJECT but was STRING at line 1 column 1 path $`
- `Exception: java.lang.IllegalStateException: Expected BEGIN_OBJECT but was STRING at line 1 column 1 path $`

| Edificio | Dónde | Chunks | Coincide | Giro | La entrada mira a | Piso vs calle |
|---|---|---|---|---|---|---|
| Estación de policía | -504, -56 (y=71) | 1/1 | 99% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Hospital chico | -568, 728 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Librería | -456, 648 (y=71) | 1/1 | 59% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Videoclub | -328, -376 (y=71) | 1/1 | 99% | sur | calle o campo ✅ | banqueta al nivel ✅ |
| Ferretería | -344, 40 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Tienda de armas | -648, 40 (y=71) | 1/1 | 57% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Bar / restaurante | 360, 136 (y=71) | 1/1 | 83% | sur | calle o campo ✅ | banqueta 1 arriba |
| Hospital grande | -872, -856 (y=71) | 4/4 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Estación de bomberos | 328, -200 (y=71) | 2/2 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Gasolinera | -88, 168 (y=71) | 2/2 | 99% | norte | calle o campo ✅ | banqueta 1 abajo ⚠ |
| Supermercado | 248, 200 (y=71) | 4/4 | 99% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Escuela | 392, -536 (y=71) | 4/4 | 99% | sur | calle o campo ✅ | banqueta al nivel ✅ |
| Iglesia | -216, 104 (y=71) | 2/2 | 99% | norte | calle o campo ✅ | banqueta 1 abajo ⚠ |
| Motel | -152, -72 (y=71) | 2/2 | 58% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Cárcel | 296, -360 (y=71) | 4/4 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Retén militar | -104, -88 (y=71) | 2/2 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Granja con casa de campo | -392, 232 (y=71) | 2/2 | 98% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Casa chica | 392, 136 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Casa de dos pisos | -200, -88 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Casa con cochera | -104, 8 (y=71) | 1/1 | 99% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Edificio de departamentos | -8, -200 (y=71) | 1/1 | 99% | sur | calle o campo ✅ | banqueta 1 arriba |
| Vecindad | 232, 248 (y=71) | 2/2 | 99% | sur | un edificio ⚠ | banqueta al nivel ✅ |
| Tiendita de la esquina | 504, 280 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta 2 arriba |
| Farmacia | -440, 712 (y=71) | 1/1 | 79% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Panadería | -568, -296 (y=77) | 1/1 | 99% | norte | calle o campo ✅ | banqueta 3 arriba |
| Fonda | -136, -120 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Papelería | -376, -168 (y=71) | 1/1 | 99% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Lavandería | -280, -72 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |
| Taller mecánico | -136, -184 (y=71) | 2/2 | 99% | sur | un edificio ⚠ | banqueta al nivel ✅ |
| Bodega / almacén | -104, 104 (y=71) | 2/2 | 99% | norte | un edificio ⚠ | banqueta al nivel ✅ |
| Banco | -184, -264 (y=71) | 1/1 | 66% | norte | calle o campo ✅ | banqueta 1 arriba |
| Edificio de oficinas | -280, 8 (y=71) | 1/1 | 99% | norte | calle o campo ✅ | banqueta al nivel ✅ |

No encontrados: ninguno
