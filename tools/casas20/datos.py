# Planos de 20 casas no rectangulares. Coordenadas en bloques: x hacia la derecha, z hacia abajo; el frente (calle) es z=0.
# Cuarto: (nombre, tipo, [rectángulos x0,z0,x1,z1 inclusivos]). Tipos: pub, serv, dorm, bod, ext, cub, com, obra, terr
C1 = (14, 13)
C2 = (30, 13)
C4 = (30, 29)
H = []
def casa(n, nombre, chunks, desc, porque, botin, rareza, pisos, cortes=()):
    H.append(dict(n=n, nombre=nombre, chunks=chunks, desc=desc, porque=porque, botin=botin, rareza=rareza, pisos=pisos, cortes=set(cortes)))

casa(1, "Casa en L", C1, "Un piso. Sala-comedor y cocina al frente; recámaras en el brazo de la L; jardín con lavadero en la esquina.",
     "Planta en L: el jardín ocupa la esquina trasera.", "Cocina, recámaras, lavadero", "Muy común",
     [("Planta baja", [("Sala-comedor","pub",[(0,0,8,5)]),("Cocina","serv",[(9,0,13,5)]),("Recámara 1","dorm",[(0,6,6,9)]),
      ("Baño","serv",[(0,10,3,12)]),("Recámara 2","dorm",[(4,10,6,12)]),("Jardín y lavadero","ext",[(7,6,13,12)])])])
casa(2, "Casa en L con cochera techada", C1, "Un piso. La cochera techada se mete en la L, junto a la entrada.",
     "La cochera abierta rompe el rectángulo del frente.", "Cochera con herramienta, cocina, recámaras", "Muy común",
     [("Planta baja", [("Cochera techada","cub",[(9,0,13,6)]),("Sala","pub",[(0,0,8,6)]),("Recámara","dorm",[(0,7,4,12)]),
      ("Comedor","pub",[(5,7,8,9)]),("Baño","serv",[(5,10,8,12)]),("Cocina","serv",[(9,7,13,12)])])])
casa(3, "Casa en U con patio", C2, "Un piso. Tres alas alrededor de un patio abierto hacia atrás.",
     "Planta en U: el patio corta el centro.", "Tres recámaras, cocina, comedor", "Común",
     [("Planta baja", [("Sala","pub",[(0,0,8,6)]),("Recámara 1","dorm",[(0,7,8,12)]),("Comedor","pub",[(9,0,14,5)]),
      ("Cocina","serv",[(15,0,20,5)]),("Recámara 2","dorm",[(21,0,29,5)]),("Baño","serv",[(21,6,24,12)]),
      ("Recámara 3","dorm",[(25,6,29,12)]),("Patio","ext",[(9,6,20,12)])])])
casa(4, "Casa colonial con patio central", C4, "Un piso. Zaguán al frente y cuartos alrededor de un patio con fuente.",
     "Anillo de cuartos con hueco al centro.", "Muchos cuartos: buen botín pero muy expuesta", "Poco común",
     [("Planta baja", [("Sala","pub",[(0,0,12,9)]),("Zaguán","cub",[(13,0,16,9)]),("Comedor","pub",[(17,0,29,9)]),
      ("Recámara 1","dorm",[(0,10,9,18)]),("Patio con fuente","ext",[(10,10,19,18)]),("Cocina","serv",[(20,10,29,18)]),
      ("Recámara 2","dorm",[(0,19,9,28)]),("Recámara 3","dorm",[(10,19,19,28)]),("Baño","serv",[(20,19,24,28)]),("Bodega","bod",[(25,19,29,28)])])])
casa(5, "Casa en T", C1, "Un piso. Barra ancha al frente y un ala angosta hacia atrás con jardines a los lados.",
     "Planta en T con dos jardines laterales.", "Cocina, recámara", "Común",
     [("Planta baja", [("Sala","pub",[(0,0,6,5)]),("Cocina-comedor","serv",[(7,0,13,5)]),("Recámara","dorm",[(4,6,9,9)]),
      ("Baño","serv",[(4,10,9,12)]),("Jardín","ext",[(0,6,3,12)]),("Jardín","ext",[(10,6,13,12)])])])
casa(6, "Casa escalonada con terrazas", C1, "Dos pisos. La planta alta es más chica y deja terrazas al frente y a un lado.",
     "Planta baja en L y piso alto retranqueado.", "Estudio, recámaras", "Común",
     [("Planta baja", [("Sala","pub",[(0,0,6,7)]),("Cocina","serv",[(7,0,13,7)]),("Comedor","pub",[(0,8,4,12)]),
      ("Estudio","bod",[(5,8,8,12)]),("Patio","ext",[(9,8,13,12)])]),
      ("Piso 1", [("Terraza","terr",[(0,0,13,3)]),("Recámara 1","dorm",[(0,4,4,8)]),("Recámara 2","dorm",[(5,4,8,8)]),
      ("Baño","serv",[(0,9,3,12)]),("Recámara 3","dorm",[(4,9,8,12)]),("Terraza","terr",[(9,4,13,7)])])])
casa(7, "Casa con cuarto de azotea", C1, "Dos pisos y azotea con cuarto de servicio, tendedero y tinaco. La clásica casa de barrio.",
     "Cochera descubierta al frente y azotea con un solo cuarto.", "Cuarto de azotea con trastes viejos, recámaras", "Muy común",
     [("Planta baja", [("Cochera","ext",[(0,0,5,5)]),("Sala","pub",[(6,0,13,5)]),("Cocina","serv",[(0,6,6,12)]),
      ("Comedor","pub",[(7,6,13,8)]),("Baño","serv",[(7,9,9,12)]),("Patio de servicio","ext",[(10,9,13,12)])]),
      ("Piso 1", [("Recámara 1","dorm",[(6,0,13,5)]),("Recámara 2","dorm",[(0,6,6,12)]),("Baño","serv",[(7,6,9,8)]),
      ("Pasillo","pub",[(7,9,9,12)]),("Recámara 3","dorm",[(10,6,13,12)])]),
      ("Azotea", [("Cuarto de azotea","bod",[(0,6,4,12)]),("Tendedero y tinaco","terr",[(5,6,13,12)]),("Azotea","terr",[(6,0,13,5)])])])
casa(8, "Dúplex de interés social", C2, "Dos casas iguales en espejo, cada una con su cajón de estacionamiento y patio trasero.",
     "Frente dentado: los cajones dejan entrantes.", "Dos casas chicas: poco botín cada una", "Muy común",
     [("Planta baja", [("Sala-comedor A","pub",[(0,0,6,5)]),("Cocina A","serv",[(0,6,6,10)]),("Cajón A","ext",[(7,0,13,2)]),
      ("Recámara 1 A","dorm",[(7,3,13,6)]),("Baño A","serv",[(7,7,9,10)]),("Recámara 2 A","dorm",[(10,7,13,10)]),("Patio A","ext",[(0,11,13,12)]),
      ("Sala-comedor B","pub",[(23,0,29,5)]),("Cocina B","serv",[(23,6,29,10)]),("Cajón B","ext",[(16,0,22,2)]),
      ("Recámara 1 B","dorm",[(16,3,22,6)]),("Baño B","serv",[(20,7,22,10)]),("Recámara 2 B","dorm",[(16,7,19,10)]),("Patio B","ext",[(16,11,29,12)])])])
casa(9, "Casa con tiendita en esquina ochavada", C1, "Un piso. La tiendita ocupa la esquina, cortada en diagonal hacia la banqueta.",
     "Esquina en chaflán (ochave).", "Tiendita con abarrotes y bodega", "Común",
     [("Planta baja", [("Tiendita","com",[(0,0,5,5)]),("Sala","pub",[(6,0,13,5)]),("Bodega","bod",[(0,6,3,8)]),
      ("Baño","serv",[(0,9,3,12)]),("Cocina","serv",[(4,6,9,12)]),("Recámara","dorm",[(10,6,13,12)])])],
     cortes=[(x,z) for x in range(3) for z in range(3) if x+z<3])
casa(10, "Casa de rancho con portal", C2, "Un piso. Larga, con portal de columnas mirando a un corral; las recámaras forman la L.",
     "Planta en L con corredor techado.", "Cocina con fogón, herramienta de campo", "Común (orillas)",
     [("Planta baja", [("Sala","pub",[(0,0,9,5)]),("Comedor","pub",[(10,0,17,5)]),("Cocina con fogón","serv",[(18,0,29,5)]),
      ("Portal","cub",[(0,6,18,8)]),("Recámara 1","dorm",[(19,6,24,9)]),("Baño","serv",[(19,10,24,12)]),("Recámara 2","dorm",[(25,6,29,12)]),("Corral","ext",[(0,9,18,12)])])])
casa(11, "Casa desfasada en Z", C2, "Un piso. Dos volúmenes corridos uno respecto al otro, con jardín al frente de uno y patio detrás del otro.",
     "Planta en Z.", "Cocina, dos recámaras", "Común",
     [("Planta baja", [("Sala","pub",[(0,0,7,7)]),("Cocina","serv",[(8,0,13,7)]),("Patio","ext",[(0,8,13,12)]),
      ("Jardín","ext",[(14,0,29,4)]),("Comedor","pub",[(14,5,19,12)]),("Recámara 1","dorm",[(20,5,24,8)]),("Baño","serv",[(20,9,24,12)]),("Recámara 2","dorm",[(25,5,29,12)])])])
casa(12, "Casa moderna de cubos volados", C1, "Dos pisos. El piso alto vuela sobre la cochera; jardín bajo el volado.",
     "Piso alto desplazado respecto al bajo.", "Estudio con electrónicos, recámaras", "Poco común",
     [("Planta baja", [("Jardín","ext",[(0,0,9,2)]),("Sala","pub",[(0,3,6,8)]),("Comedor","pub",[(0,9,6,12)]),
      ("Cocina","serv",[(7,3,9,12)]),("Cochera bajo el volado","cub",[(10,0,13,12)])]),
      ("Piso 1", [("Recámara principal","dorm",[(4,0,9,4)]),("Baño","serv",[(10,0,13,4)]),("Recámara 2","dorm",[(4,5,9,8)]),("Estudio","bod",[(10,5,13,8)])])])
casa(13, "Casa en C con jardín al frente", C1, "Un piso. Dos alas abrazan un jardín frontal; el comedor las une al fondo.",
     "Planta en C abierta a la calle.", "Cocina, dos recámaras", "Común",
     [("Planta baja", [("Sala","pub",[(0,0,4,6)]),("Recámara 1","dorm",[(0,7,4,12)]),("Jardín","ext",[(5,0,8,6)]),
      ("Comedor","pub",[(5,7,8,9)]),("Baño","serv",[(5,10,8,12)]),("Cocina","serv",[(9,0,13,6)]),("Recámara 2","dorm",[(9,7,13,12)])])])
casa(14, "Cabaña con porche en U", C1, "Un piso. Núcleo de madera con chimenea, rodeado por un porche en tres lados; leñera atrás.",
     "Porche alrededor y leñera aparte.", "Despensa, leña, herramienta", "Poco común (orillas)",
     [("Planta baja", [("Porche","cub",[(0,0,13,1),(0,2,1,10),(12,2,13,10)]),("Estancia con chimenea","pub",[(2,2,8,6)]),
      ("Cocina","serv",[(9,2,11,6)]),("Recámara","dorm",[(2,7,6,10)]),("Baño","serv",[(7,7,9,10)]),("Despensa","bod",[(10,7,11,10)]),
      ("Leñera","ext",[(2,11,11,12)])])])
casa(15, "Casa con cuarto al fondo", C1, "Un piso. Casa al frente, patio en medio y un cuarto rentado al fondo con su baño.",
     "Dos volúmenes separados por el patio.", "Casa y cuarto con botín aparte", "Muy común",
     [("Planta baja", [("Sala","pub",[(0,0,5,6)]),("Cocina","serv",[(6,0,9,6)]),("Recámara","dorm",[(10,0,13,6)]),
      ("Patio","ext",[(0,7,13,8)]),("Lavadero","ext",[(0,9,3,12)]),("Cuarto al fondo","dorm",[(4,9,10,12)]),("Baño","serv",[(11,9,13,12)])])])
casa(16, "Casa con local comercial", C1, "Un piso. Local a la calle con su bodega; la casa queda atrás, con entrada por un zaguán lateral.",
     "Zaguán y patio interior rompen la planta.", "Local (botín según giro), casa", "Común",
     [("Planta baja", [("Local","com",[(0,0,6,4)]),("Zaguán","cub",[(7,0,8,4)]),("Sala","pub",[(9,0,13,6)]),("Bodega del local","bod",[(0,5,3,7)]),
      ("Cocina","serv",[(4,5,8,8)]),("Patio","ext",[(9,7,13,8)]),("Recámara 1","dorm",[(0,8,3,12)]),("Baño","serv",[(4,9,6,12)]),("Recámara 2","dorm",[(7,9,13,12)])])])
casa(17, "Casa de campo en cruz", C4, "Un piso. Cuatro alas alrededor de un salón central; jardines en las cuatro esquinas.",
     "Planta en cruz.", "Capilla, cocina grande, recámaras", "Rara",
     [("Planta baja", [("Portal","cub",[(11,0,18,3)]),("Sala","pub",[(11,4,18,9)]),("Salón central","pub",[(11,10,18,18)]),
      ("Recámara 1","dorm",[(0,10,5,18)]),("Recámara 2","dorm",[(6,10,10,18)]),("Cocina","serv",[(19,10,24,18)]),("Comedor","pub",[(25,10,29,18)]),
      ("Baño","serv",[(11,19,14,23)]),("Bodega","bod",[(15,19,18,23)]),("Capilla","pub",[(11,24,18,28)]),
      ("Jardín","ext",[(0,0,10,9)]),("Jardín","ext",[(19,0,29,9)]),("Huerto","ext",[(0,19,10,28)]),("Jardín","ext",[(19,19,29,28)])])])
casa(18, "Casa con departamento arriba", C1, "Dos pisos. Abajo la casa con cochera; arriba un departamento independiente con escalera por fuera.",
     "Escalera exterior y terraza sobre la cochera.", "Dos viviendas con botín separado", "Muy común",
     [("Planta baja", [("Cochera","cub",[(0,0,7,5)]),("Sala","pub",[(8,0,13,5)]),("Cocina","serv",[(0,6,5,12)]),
      ("Recámara","dorm",[(6,6,10,12)]),("Baño","serv",[(11,6,13,8)]),("Escalera exterior","ext",[(11,9,13,12)])]),
      ("Piso 1", [("Terraza","terr",[(0,0,7,5)]),("Sala-cocina depto","serv",[(8,0,13,5)]),("Recámara depto","dorm",[(0,6,6,12)]),
      ("Baño","serv",[(7,6,9,9)]),("Pasillo","pub",[(7,10,10,12)]),("Escalera exterior","ext",[(11,9,13,12)])])])
casa(19, "Casa octagonal", C1, "Un piso. Esquinas cortadas en diagonal; estancia al centro con cuartos alrededor.",
     "Planta octagonal.", "Cocina, dos recámaras", "Rara",
     [("Planta baja", [("Sala","pub",[(0,0,6,5)]),("Cocina","serv",[(7,0,13,5)]),("Estancia","pub",[(4,4,9,8)]),
      ("Recámara 1","dorm",[(0,6,3,12)]),("Baño","serv",[(4,9,6,12)]),("Recámara 2","dorm",[(7,9,13,12)]),("Clóset","bod",[(10,6,13,8)])])],
     cortes=[(x,z) for x in range(14) for z in range(13) if min(x,13-x)+min(z,12-z)<3])
casa(20, "Casa en obra negra", C1, "Dos pisos sin terminar: planta baja habitada y piso alto con muros a medias, varillas y material.",
     "Planta en L y segundo piso incompleto.", "Material de construcción: cemento, varilla, herramienta", "Muy común",
     [("Planta baja", [("Sala","pub",[(0,0,6,6)]),("Cocina","serv",[(7,0,13,6)]),("Recámara","dorm",[(0,7,6,9),(4,10,6,12)]),("Baño","serv",[(0,10,3,12)]),("Patio con material","ext",[(7,7,13,12)])]),
      ("Piso 1", [("Cuarto en obra","obra",[(0,0,6,6)]),("Losa sin muros","terr",[(7,0,13,6)]),("Muros a medias","obra",[(0,7,6,12)])])])
