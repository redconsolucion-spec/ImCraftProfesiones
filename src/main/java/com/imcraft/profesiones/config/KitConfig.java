package com.imcraft.profesiones.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kits configurables: config/imcraftprof-kits.json.
 * Si el archivo no existe se crea con los valores por defecto. Los objetos de mods que
 * no estén instalados simplemente se saltan.
 */
public final class KitConfig {

    // ------------------------------------------------------------ estructura del JSON

    /** Un objeto: id, cantidad y NBT opcional (formato de /give). */
    public static final class Entry {
        public String item;
        public int cantidad = 1;
        public String nbt;

        public Entry() {}

        Entry(String item, int cantidad, String nbt) {
            this.item = item;
            this.cantidad = cantidad;
            this.nbt = nbt;
        }
    }

    /** Lo que recibe una profesión. */
    public static final class Kit {
        /** Conjunto de ropa de este mod ("civil", "bombero"...) o "" para ninguno. */
        public String ropa = "";
        /** Piezas de ropa/armadura de cualquier mod que se ponen encima (reemplazan esa parte). */
        public List<Entry> equipar = new ArrayList<>();
        /** Objetos que se dan al inventario. */
        public List<Entry> objetos = new ArrayList<>();
        /** Revistas que la profesión ya conoce (recetas aprendidas desde el inicio). */
        public List<String> revistas = new ArrayList<>();
    }

    /**
     * Un grupo de recetas bloqueadas. Se desbloquea leyendo la revista O teniendo el nivel de habilidad
     * (o ambas cosas si "necesita_ambos" es true).
     */
    public static final class RecipeRule {
        public String nombre = "";
        /** IDs del objeto resultante. Acepta * (ej. "vehicle_restored:*_engine") y tags con # (ej. "#forge:tools"). */
        public List<String> objetos = new ArrayList<>();
        public String revista = "";
        public String habilidad = "";
        public int nivel = 0;
        public boolean necesita_ambos = false;
    }

    /** Ropa con la que pueden aparecer los zombies. */
    public static final class ZombieOutfit {
        public int peso = 1;
        /** Conjunto de este mod, o vacío si se usan "piezas". */
        public String ropa = "";
        /** IDs de piezas de otros mods (cabeza, torso, piernas, pies en cualquier orden). */
        public List<String> piezas = new ArrayList<>();
        /** "civil" o "uniforme". Vacío: se deduce (la ropa civil del mod es civil; lo demás, uniforme). */
        public String tipo = "";

        public boolean isUniform() {
            if ("uniforme".equalsIgnoreCase(tipo)) return true;
            if ("civil".equalsIgnoreCase(tipo)) return false;
            return ropa == null || ropa.isEmpty() || !CIVIL_OUTFITS.contains(ropa);
        }
    }

    /** Conjuntos del mod que cuentan como ropa de calle. */
    public static final java.util.Set<String> CIVIL_OUTFITS = java.util.Set.of(
            "civil", "casual", "oficinista", "deportivo", "motociclista", "invierno", "hawaiano");

    /** Ajustes generales (como el sandbox de PZ). */
    public static final class Ajustes {
        /** Multiplica la experiencia de habilidades que ganan todos. */
        public double multiplicador_experiencia = 1.0;
        /** Experiencia para subir cada nivel de habilidad (10 valores, del 1 al 10). */
        public List<Integer> experiencia_por_nivel = new ArrayList<>(java.util.Arrays.stream(
                com.imcraft.profesiones.data.Skills.DEFAULT_XP_PER_LEVEL).boxed().toList());
        /** 4.22: experiencia por encima del nivel 10 para el nivel secreto 11 (Leyenda; 1 por habilidad en el servidor). */
        public double experiencia_leyenda = 7350;
        /** 4.22.2: obras que cada leyenda puede bautizar (legendarias) mientras viva. */
        public int leyenda_bautizos = 3;
        /** Multiplica la experiencia normal de Minecraft (la barra verde). */
        public double multiplicador_experiencia_minecraft = 1.0;
        /** Multiplica los bonos pequeños de los libros. */
        public double multiplicador_bonos_libros = 1.0;
        /** Multiplica los bonos de profesiones y rasgos. */
        public double multiplicador_bonos_rasgos = 1.0;
        /** Si es true, el libro desaparece al leerlo. */
        public boolean libros_se_gastan = false;
        /** Activa los bloqueos por nivel (minerales, armas, cosechas, pesca). */
        public boolean bloqueos_por_nivel = true;
        /** Parte de la experiencia anotada que recupera el diario si la escribiste sano (1.0 = toda). */
        public double diario_porcentaje = 0.75;
        /** 4.21: una herramienta de burla ligada al alma que tiras regresa sola a tu inventario al minuto. */
        public boolean alma_regresa_sola = true;
        /** Lo mismo si la escribiste con un padecimiento grave (manos, vista, tos, intoxicación...). */
        public double diario_grave = 0.40;
        /** Lo mismo si la escribiste con un padecimiento severo. */
        public double diario_severo = 0.25;

        /** Riesgos de trabajo: fabricar sin protección puede lastimarte ("riesgos_trabajo"). */
        public boolean riesgos_activos = true;
        /** Riesgos al picar, talar, caer, explosiones y sustos (además de fabricar). */
        public boolean riesgos_actividades = true;
        /** Días del juego sin exponerte para que un padecimiento baje 1 punto (el severo no se quita). */
        public double riesgo_dias_para_bajar = 3.0;
        /** Multiplica la probabilidad de lastimarse (0.5 = la mitad). */
        public double riesgo_multiplicador = 1.0;

        /** Mesas propias: cada cosa se hace en su mesa ("mesas_recetas"); lo demás a mano ("a_mano") o en la mesa de trabajo. */
        public boolean mesas_activas = true;
        /** Multiplica lo que se ensucian y desgastan las mesas con cada uso. */
        public double mesas_suciedad_multiplicador = 1.0;
        /** Al morir: se pierden las habilidades. */
        public boolean morir_pierde_habilidades = true;
        /** Al morir: se vuelve a elegir profesión y rasgos (como un personaje nuevo de PZ). */
        public boolean morir_elige_profesion = true;
        /** Al morir: se olvidan los libros leídos. */
        public boolean morir_pierde_libros = true;
        /** Activa las recetas bloqueadas ("recetas_bloqueadas"). */
        public boolean recetas_bloqueadas_activas = false;
        /** Si es true, la revista desaparece al leerla. */
        public boolean revistas_se_gastan = false;
        /** Al morir: se olvidan las revistas leídas. */
        public boolean morir_pierde_recetas = true;

        /** Zombies: probabilidad de aparecer vestidos (0 a 1). */
        public double zombies_vestidos = 0.7;
        /** Zombies vestidos: probabilidad de llevar un uniforme completo (policía, bombero, militar...). */
        public double zombies_uniforme = 0.08;
        /** Zombies con ropa civil: probabilidad de llevar cada pieza. */
        public double zombies_pieza_civil = 0.75;
        /** Estado de la ropa de los zombies: mínimo y máximo (0 = destruida, 1 = nueva). */
        public double zombies_estado_min = 0.15;
        public double zombies_estado_max = 0.75;
        /** Probabilidad de soltar cada pieza al morir: ropa civil y uniformes. */
        public double zombies_suelta_civil = 0.10;
        public double zombies_suelta_uniforme = 0.30;
        /** Dibuja las mangas de la ropa 3D en primera persona (apágalo si choca con algún mod de armas). */
        public boolean mangas_primera_persona = true;

        /** Al crear personaje se elige dónde empezar (ciudades de Lost Cities o zonas marcadas a mano). */
        public boolean spawn_elegir_zona = true;
        /** Cuántas ciudades de inicio se ofrecen con Lost Cities. */
        public int ciudades_inicio = 4;
        /** Nombres para las ciudades de inicio (se reparten al azar). */
        public List<String> nombres_ciudades = new ArrayList<>(List.of(
                "San Andrés", "Villa Hidalgo", "El Mirador", "Santa Rosa", "Valle Verde",
                "Las Palmas", "Puerto Viejo", "San Isidro", "Real del Monte", "Ojo de Agua"));
        /** Distancia mínima entre ciudades de inicio (bloques). */
        public int distancia_entre_ciudades = 1000;
        /** Hasta qué distancia del spawn del mundo se buscan ciudades (bloques). */
        public int radio_busqueda_ciudades = 4000;
        /** Radio dentro de la ciudad donde se reparten las casas de inicio (bloques). */
        public int radio_casas_ciudad = 96;
        /** Permite elegir "cerca de un amigo". */
        public boolean spawn_cerca_amigo = true;

        /** Girar nuestros edificios para que la entrada mire a la calle. */
        public boolean orientar_edificios = true;

        /**
         * Quitar los árboles naturales que crecen en calles y lotes de la ciudad (no toca árboles de diseño). Con Lost
         * Cities respeta los parques; en ciudades propias limpia toda la zona del lugar. En false, las ciudades propias
         * solo quitan los árboles que estorban (sobre calles, caminos y donde va un edificio).
         */
        public boolean limpiar_arboles_ciudad = true;

        /** Ajustar los perfiles de Lost Cities: más edificios y menos parques. Negativo = dejar el valor de Lost Cities. */
        public boolean ciudad_ajustar_perfil = true;

        /**
         * Mapa cerrado. "ciudades": el tamaño sale de las ciudades más cercanas al spawn; "fijo": cuadro de
         * mapa_tamano_fijo bloques de lado; "apagado": sin borde ni cerco. Se calcula una vez por mundo.
         */
        public String mapa_modo = "ciudades";
        /**
         * Quién hace las ciudades en mundos nuevos. "propia": el plano del mod (pueblos, ciudades y metrópoli con
         * carreteras y caminos); "lostcities": Lost Cities; "auto": propia si Lost Cities no está instalado.
         * Para "propia" hay que quitar Lost Cities del modpack. Se decide una vez por mundo.
         */
        public String generacion_ciudades = "auto";
        /** Plano propio: lado del mapa en bloques. */
        public int plano_lado = 6000;
        /** Plano propio: bloques mínimos entre las orillas de dos lugares. */
        public int plano_separacion = 700;
        /** Plano propio: cuántos de cada tipo. */
        public int plano_metropolis = 1;
        public int plano_ciudades = 2;
        public int plano_suburbios = 1;
        public int plano_pueblos = 3;
        public int plano_pueblos_lineales = 1;
        public int plano_caserios = 2;
        /** Plano propio: carreteras que salen hasta el cerco (con retén). */
        public int plano_salidas = 2;
        /** Plano propio con terreno plano: ríos que cruzan el mapa y lagos (los pone el mod; el generador ya no hace agua). */
        public int plano_rios = 3;
        public int plano_lagos = 4;
        /** Cuántas ciudades deben quedar dentro del mapa. */
        public int mapa_ciudades = 10;
        /** Bloques de campo entre la ciudad más lejana y el cerco. */
        public int mapa_margen = 256;
        /** Para contar entre las mapa_ciudades, una ciudad necesita al menos estos chunks (las más chicas son pueblos). */
        public int mapa_ciudad_min_chunks = 130;
        /** Desde cuántos chunks una ciudad es metrópoli (no se ofrece para empezar). */
        public int mapa_metropoli_chunks = 420;
        public int mapa_tamano_fijo = 4000;
        public int mapa_tamano_min = 1024;
        public int mapa_tamano_max = 16000;
        /** Cerco de cuarentena (malla, costales, púas y puestos) justo antes del borde. */
        public boolean cerco = true;
        /** Cada cuántos bloques hay un puesto con torre en el cerco. */
        public int cerco_puesto_cada = 192;
        /** Ranchos y pueblitos en el campo: un intento cada campo_region×campo_region chunks. */
        public boolean campo_estructuras = true;
        public int campo_region = 20;
        /** Probabilidad de rancho por región (antes campo_probabilidad = 0.55: salían ~180 en mapas grandes). */
        public double ranchos_probabilidad = 0.25;
        /** Bases militares por mapa (cerca del cerco). */
        public int bases_militares = 2;
        /** Zombies con uniforme militar en bases y puestos. */
        public int base_zombies = 8;
        /** Terreno plano (ríos, mar, árboles y cuevas) en mundos nuevos. Requiere reiniciar el juego. */
        public boolean terreno_plano = true;
        /** Los autos grandes de Vehicle Restored piden un chasis (Mecánica 10 y Herrería 10) en la mesa de vehículos. */
        public boolean chasis_autos = true;
        /** Sin océanos (todo tierra; ríos y lagos sí). Mundos nuevos; requiere reiniciar el juego. */
        public boolean terreno_sin_mar = true;
        /**
         * Solo biomas nevados (taiga y llanura nevadas), templados (planicie, girasoles, bosque, abedules) y calientes
         * (desierto, sabana), más ríos y cuevas. Mundos nuevos; requiere reiniciar el juego.
         */
        public boolean biomas_limitados = true;
        /** Sin aldeas de Minecraft (los pueblos son los de las ciudades). Solo cuenta en mundos nuevos. */
        public boolean quitar_aldeas = true;
        /** Horror Elements sin sus construcciones ni cadáveres sueltos en el mundo (sus bloques solo en nuestras casas). */
        public boolean horror_solo_decoracion = true;
        public double ciudad_prob_edificio = 0.7;
        public double ciudad_prob_parque = 0.15;
        public double ciudad_prob_parque_lote = 0.15;
        public double ciudad_prob_fuente = 0.02;
        /**
         * Ciudades separadas: probabilidad de que un chunk sea centro de ciudad y radio (bloques) de cada una.
         * Lost Cities por defecto usa ruido (-1) y las ciudades se juntan en manchas enormes. Negativo = no tocar.
         */
        public double ciudad_prob_centro = 0.0008;
        public int ciudad_radio_min = 110;
        public int ciudad_radio_max = 288;
        /** Distancia mínima (bloques) entre centros de ciudad: así no se empalman. 0 = como Lost Cities. */
        public int ciudad_separacion = 700;
        /** Estilo por tamaño: radio menor que ciudad_radio_pueblo = pueblo (casas rurales); desde ciudad_radio_metropoli = metrópoli. */
        public boolean ciudad_estilos_por_tamano = true;
        /** Aviso al entrar a un pueblo, ciudad o metrópoli (nombre en grande) y "Campo abierto" al salir. */
        public boolean aviso_zonas = true;
        /** Solo OP: radio, tipo y estilo de Lost Cities del chunk en la barra de acción (para pruebas). */
        public boolean aviso_zonas_info_op = true;
        /** Botín según la zona: en pueblos se quita parte (y casi todas las armas); en metrópolis, una tirada extra. */
        public boolean botin_por_zona = true;
        public double botin_pueblo_menos = 0.35;
        public double botin_pueblo_sin_armas = 0.8;
        public double botin_metropoli_extra = 0.6;
        /**
         * Zombies por zona: cuántos debe haber cerca de cada jugador (48 bloques). Si faltan aparecen más (en grupos en
         * metrópolis); si sobran no aparecen nuevos. Orden: campo, pueblo, ciudad, metrópoli.
         */
        public boolean zombies_por_zona = true;
        public List<Integer> zombies_minimo = new ArrayList<>(List.of(0, 3, 10, 22));
        public List<Integer> zombies_maximo = new ArrayList<>(List.of(6, 10, 24, 45));
        public int ciudad_radio_pueblo = 160;
        /** Que no salga el mismo edificio pegado a otro igual (en todas las ciudades). */
        public boolean edificios_sin_repetir = true;
        public int ciudad_radio_metropoli = 240;
        /**
         * Tamaño de cada centro por sorteo fijo (en vez del radio al azar de Lost Cities): esta parte son pueblos
         * (radio entre ciudad_radio_min y ciudad_radio_pueblo), esta metrópolis, y el resto ciudades.
         */
        public boolean tamanos_por_sorteo = true;
        public double pueblo_porcentaje = 0.4;
        public double metropoli_porcentaje = 0.2;
        /** Que Lost Cities no genere árboles ni plantas del bioma dentro de la ciudad. */
        public boolean ciudad_evitar_follaje = true;

        /** Empezar en el edificio de tu profesión (policía en la comisaría, doctor en el hospital...). */
        public boolean spawn_en_trabajo = true;
        /** Edificios de trabajo por profesión (los primeros tienen prioridad si hay varios cerca). */
        public Map<String, List<String>> trabajos = defaultJobs();

        /** Reloj en pantalla: "Día 3 · 14:20". */
        public boolean mostrar_dia = true;
        /** Moodles: íconos de los padecimientos a la derecha de la pantalla (como en PZ). */
        public boolean mostrar_moodles = true;

        /** Se va el agua y la luz a los pocos días, como en PZ (necesita Refurbished Furniture). */
        public boolean corte_servicios = true;
        /** Día (del mundo) en que se va el agua: se elige al azar entre estos dos. */
        public int corte_agua_dia_min = 7;
        public int corte_agua_dia_max = 14;
        /** Día en que se va la luz: se elige al azar entre estos dos. */
        public int corte_luz_dia_min = 10;
        public int corte_luz_dia_max = 20;
        /**
         * Bloques de otros mods que dejan de funcionar sin luz (expresiones regulares sobre el id "mod:bloque").
         * Los de Refurbished ya se apagan solos. Las lámparas y apagadores se pueden apagar, pero no prender.
         */
        public List<String> corte_luz_bloques = new ArrayList<>(List.of(
                "vehicle_restored:gas_pump",
                "pfm:.*_(stove|microwave|toaster|oven_range_hood)", "pfm:kitchen_stovetop", "pfm:.*_kitchen_counter_oven",
                "pfm:light_switch", "pfm:simple_light", "pfm:.*_modern_pendant", "pfm:basic_lamp",
                "nfm:(oven|microwave|toaster|blender|dishwasher|washing_machine|computer|oven_range_hood)_(light|dark)",
                "nfm:printer", "nfm:stereo", "nfm:.*_television", "nfm:.*_lamp", "nfm:.*_digital_clock", "nfm:fire_alarm",
                "cfm:.*_grill", "furniture:lamp_.*", "furniture:gramophone"));
        /** Bloques que dejan de dar agua con el corte (lavabos, llaves, tinas, regaderas, escusados). */
        public List<String> corte_agua_bloques = new ArrayList<>(List.of(
                "pfm:basic_(sink|bathtub|toilet|shower_handle|shower_head)", "pfm:.*_kitchen_sink",
                "nfm:(sink|bath|toilet|shower|shower_head)_(light|dark)", "nfm:.*_tap", "nfm:.*_bird_bath",
                "cfm:.*_kitchen_sink.*"));
        /** Un generador de Refurbished encendido a esta distancia (bloques) da luz a los aparatos de otros mods. */
        public int corte_radio_generador = 12;

        /** 5.3: la comida se echa a perder (fresca → pasada → echada a perder). Sirve con cualquier mod de comida. */
        public boolean comida_se_echa_a_perder = true;
        /** Días de juego que dura cada grupo a temperatura normal (lo detecta por etiquetas forge y por el id). */
        public double comida_dias_carne_cruda = 2;
        public double comida_dias_pescado_crudo = 1.5;
        public double comida_dias_carne_cocida = 4;
        public double comida_dias_pescado_cocido = 3;
        public double comida_dias_guiso = 3;
        public double comida_dias_pan = 5;
        public double comida_dias_dulce = 15;
        public double comida_dias_fruta = 6;
        public double comida_dias_verdura = 10;
        public double comida_dias_seco = 60;
        public double comida_dias_otro = 6;
        /**
         * Excepciones, se revisan primero: "patron=dias" (patrón = expresión regular sobre "mod:item", o "#etiqueta").
         * 0 días = nunca se echa a perder.
         */
        public List<String> comida_dias_excepciones = new ArrayList<>(List.of(
                "minecraft:(golden_apple|enchanted_golden_apple|golden_carrot|honey_bottle|rotten_flesh|spider_eye|poisonous_potato|chorus_fruit)=0",
                "imcraftprof:comida_echada_a_perder=0", ".*:.*rotten.*=0",
                ".*:(.*canned.*|.*_can|.*_can_.*|.*enlatad.*|.*_jar|.*tin_of.*|.*_mre|.*ration.*|.*racion.*)=0",
                ".*:.*(dried|jerky|cecina|hardtack).*=60"));
        /** Qué tan rápido se echa a perder (1 = normal). */
        public double comida_ritmo_refri = 0.25;
        public double comida_ritmo_congelador = 0.02;
        public double comida_ritmo_hielera = 0.6;
        /** Cofres en biomas fríos o en sótanos (5 bloques bajo el nivel del mar). */
        public double comida_ritmo_frio = 0.6;
        /** Lo que se descongeló se echa a perder más rápido que lo fresco. */
        public double comida_ritmo_descongelada = 1.4;
        /** 5.6: salada (carne o pescado + sal) y seca (secadero al sol) se echan a perder así de lento (se multiplican). */
        public double comida_ritmo_salada = 0.08;
        public double comida_ritmo_seca = 0.05;
        /** 5.7: ahumada (ahumador casero) y cuánto tarda en ahumarse (18000 = 3/4 de día). */
        public double comida_ritmo_ahumada = 0.05;
        public int comida_ahumado_ticks = 18000;
        /** 5.8: enlatar. Botulismo aunque te salga bien (además de la falla de Cocina). */
        public double enlatar_botulismo_base = 0.01;
        /** 5.9: compostera. Puntos que caben, mínimo para empezar a madurar, cuánto tarda bien mezclada (72000 = 3 días) y puntos por abono. */
        public int composta_capacidad = 64;
        public int composta_minimo = 8;
        public int composta_ticks = 72000;
        /** 5.10: puntos por cada composta según su calidad (pobre, normal, buena, excelente). */
        public List<Integer> composta_puntos_calidad = new ArrayList<>(List.of(6, 5, 4, 3));
        /** Días que dura la tierra abonada según la calidad. */
        public List<Integer> composta_dias_tierra = new ArrayList<>(List.of(2, 4, 6, 8));
        /** Probabilidad extra de crecer en cada tick al azar del cultivo en tierra abonada (vanilla ~0.08 bien regado). */
        public List<Double> composta_crecer_extra = new ArrayList<>(List.of(0.02, 0.04, 0.06, 0.08));
        /** El compostador de vanilla no acepta nada (y su receta está desactivada). */
        public boolean composta_bloquear_vanilla = true;
        /** 5.11: vida de las mejoras de las mesas (usos). Se gasta 1 por fabricación × (1 + suciedad/100) × (1 + desgaste/100). */
        public boolean mejoras_vida_activa = true;
        public int mejoras_vida = 300;
        /** Vida de las mejoras que trabajan duro (lista de abajo). */
        public int mejoras_vida_dura = 150;
        public List<String> mejoras_duras = new ArrayList<>(List.of("motor_molino", "fuelle", "quemador_gas", "cuchilla_molino",
                "sierra_electrica", "soldadora_inversora", "compresor", "prensa_progresiva", "maquina_coser", "olla_expres"));
        /** Multiplica el gasto de las mejoras (0 = no se gastan). */
        public double mejoras_gasto_multiplicador = 1.0;
        /** 5.8.1: botulismo al sellar sin baño María (sin agua o sin fuego cerca), además de la falla. */
        public double enlatar_sin_bano_riesgo = 0.35;
        /** 5.8.1: días del mundo hasta que las latas del botín salen lo peor posible (más abolladas, oxidadas, viejas y contaminadas). */
        public int enlatar_botin_dias_peor = 60;
        /** De las contaminadas, cuántas se notan después (lata abombada, tapa botada) entre 1 y 4 días. */
        public double enlatar_botulismo_aviso = 0.5;
        /** Cuánto dura el botulismo (24000 = 1 día). */
        public int enlatar_botulismo_ticks = 24000;
        /** Por día, probabilidad de que una lata abollada u oxidada se contamine. */
        public double enlatar_abollada_contamina = 0.03;
        public double enlatar_oxidada_contamina = 0.015;
        /** Golpe fuerte (caída, pelea, explosión): probabilidad de abollar una lata. */
        public double enlatar_golpe_abolla = 0.25;
        /** En el agua, probabilidad (cada 5 s) de que se oxide una lata. */
        public double enlatar_oxidar_agua = 0.03;
        /** Abrir una lata con cuchillo: probabilidad de cortarte. */
        public double enlatar_cuchillo_corta = 0.15;
        /** Ticks de sol directo que tarda en secarse algo en el secadero (12000 = medio día). */
        public int comida_secado_ticks = 12000;
        /** Desde qué parte de su vida está «pasada» (0 a 1). */
        public double comida_pasada_desde = 0.7;
        /** Comer algo pasado: llena menos (fracción que se pierde) y puede intoxicar. */
        public double comida_pasada_llena_menos = 0.3;
        public double comida_pasada_intoxicacion = 0.25;
        /** Lo que se descongeló 2 veces o más llena menos: esta fracción por cada vez desde la segunda. */
        public double comida_descongelada_llena_menos = 0.25;
        /** La comida del botín ya tiene días (algo puede salir echado a perder). */
        public boolean comida_botin_vieja = true;
        /** Bloques que enfrían (expresiones regulares sobre "mod:bloque"). Refri y congelador necesitan luz. */
        public List<String> comida_bloques_congelador = new ArrayList<>(List.of(".*:.*freezer.*", ".*:.*congelador.*"));
        public List<String> comida_bloques_refri = new ArrayList<>(List.of(".*:.*(fridge|refri|nevera).*"));
        public List<String> comida_bloques_hielera = new ArrayList<>(List.of(".*:.*_cooler", ".*:.*hielera.*", ".*:.*icebox.*"));

        /** 5.5: yacimientos de sal bajo tierra (solo en zonas nuevas del mapa). */
        public boolean sal_yacimientos = true;
        /** Probabilidad de que una zona de sal_region × sal_region bloques tenga yacimiento. */
        public double sal_probabilidad = 0.35;
        public int sal_region = 512;

        /** 5.4: peso corporal (calorías y macros de lo que comes contra lo que gastas). */
        public boolean peso_activo = true;
        /** Peso con el que empieza un personaje nuevo: al azar entre estos dos (kg). */
        public double peso_inicial_min = 68;
        public double peso_inicial_max = 82;
        /** Calorías por punto de hambre que llena la comida (y por cada 4 de cansancio vanilla que se gastan). */
        public double peso_kcal_por_punto = 100;
        /** Calorías que hacen falta para subir o bajar 1 kg. */
        public double peso_kcal_por_kg = 7700;
        /** Hambre en reposo (cansancio vanilla por tick, aunque no hagas nada). 0 = como vanilla. */
        public double peso_hambre_basal = 0.0015;
        /** Con hambre (barra en 6 o menos) lo que gastas sale del cuerpo; con la barra vacía, el doble. */
        public int peso_hambre_desde = 6;
        /** Rangos (kg). */
        public double peso_desnutrido = 55;
        public double peso_bajo = 65;
        public double peso_sobrepeso = 85;
        public double peso_obeso = 100;
        /** Comer siempre lo mismo: desde la 3.ª vez en las últimas 10 comidas llena 15 % menos por vez (máx. 60 %). */
        public boolean peso_cansancio_comida = true;

        /** 5.13.2: peso de lo que cargas (inventario, ropa puesta a la mitad y mochilas). */
        public boolean carga_activa = true;
        /** Lo que aguanta un personaje normal sin cansarse de más (kg); cambia con el músculo, el peso corporal y los rasgos. */
        public double carga_limite = 20;
        /** Pesos propios por pieza: "expresión del id=kg" (la primera que coincide gana). */
        public List<String> carga_pesos = new ArrayList<>(List.of("minecraft:anvil=40", "minecraft:.*_bucket=6", "minecraft:bucket=0.5"));
        /** 5.19.2: una mochila en la mano (cualquiera) pesa esta parte de su peso total, sin el descuento de sus mejoras.
         *  Rota, en bulto o en el inventario pesa completa. */
        public double carga_mochila_mano = 0.75;

        /** 5.19.3: nada se encanta fuera de la fabricación del mod (mesa, yunque, botín, pesca, monstruos, aldeanos). */
        public boolean encantar_bloqueado = true;
        /** 5.19.3: esmero al fabricar (Mayúsculas + clic en el resultado de una mesa): gasta niveles de experiencia según la
         *  dificultad del tema (1/2/3), no falla y la calidad sube un escalón. */
        public boolean esmero_activo = true;
        /** 5.21.0: la protección contra un tipo de daño (recibido, fuego, explosión, caída) no pasa de esta parte
         *  (0.9 = te protege hasta 90 %): sumando ropa, rasgos y profesión ya no se llega a ser inmune. */
        public double tope_proteccion = 0.9;
        /** 5.22.0: heridas por parte del cuerpo (mordidas, cortadas, fracturas…) que se ven en «Mi personaje». */
        public boolean heridas_activas = true;
        /** 5.23.0: duración propia del día y de la noche (minutos reales), como en Project Zomboid. 40 + 20 = un día de
         *  1 hora real (vanilla: 10 + 10). Todo lo que el mod cuenta en «días» (comida, salud, heridas, composta, ratas…)
         *  usa este día. false = el día de Minecraft normal (20 minutos). */
        public boolean tiempo_propio = true;
        public double dia_minutos = 40;
        public double noche_minutos = 20;
        public List<Integer> esmero_niveles = new ArrayList<>(List.of(1, 2, 3));
        /** 5.19.3: escribir libritos y revistas de tu oficio (nivel mínimo y niveles de experiencia que cuesta). */
        public int escribir_nivel = 6;
        public int escribir_librito_xp = 3;
        public int escribir_revista_xp = 5;
        /** 5.19.2: kilos de más que aguanta cada profesión física (Atletismo no da peso). */
        public Map<String, Double> carga_profesion = new LinkedHashMap<>(Map.of(
                "bombero", 3.0, "obrero", 3.0, "veterano", 3.0, "guardia", 2.0, "lenador", 2.0));

        /** 5.14.4: ratas en los contenedores de madera. */
        public boolean ratas_activas = true;
        /** Probabilidad por día de que entre una (×2 con estado bajo 50 %, ×2 con comida o grano adentro, ×2 si ya hay agujero). */
        public double ratas_entrada = 0.03;
        /** Probabilidad de que la que entra venga preñada (3 a 6 crías a los 3-5 días). */
        public double ratas_prenada = 0.25;
        /** Tope de ratas en un contenedor. */
        public int ratas_max = 12;
        /** Unidades que roe cada rata por día (comida, semillas, papel, tela, plástico). */
        public double ratas_come = 2;
        /** Desgaste extra por rata y por día por el orín (en los de metal, el doble). */
        public double ratas_orin = 0.12;
        /** Vida que quita la mordida y probabilidad de infección (sin y con guantes). */
        public double ratas_mordida_dano = 2;
        public double ratas_infeccion = 0.30;
        public double ratas_infeccion_guantes = 0.10;
        /** Riesgo de infección al agarrar una rata muerta sin guantes. */
        public double ratas_infeccion_muerta = 0.06;
        /** Días que dura el veneno puesto. */
        public int ratas_veneno_dias = 5;

        /** 5.14.5: cámara fría (todo el contenedor como refri) y congelador (apartado). Gasto en unidades por día de juego
         * (solo se cobra de baterías: con red, generador o fuente casera produciendo no gasta). Un panel solar da 2-8 por segundo. */
        public double camara_gasto_dia = 600;
        public double congelador_gasto_dia = 1200;
        /** Parte de la capacidad que aparta el congelador. */
        public double congelador_parte = 0.15;
        /** La comida guardada se echa a perder más rápido con el contenedor en mal estado (bajo 50 % y bajo 25 %). */
        public double almacen_comida_estado_50 = 1.5;
        public double almacen_comida_estado_25 = 2.0;

        /** 5.15.0: cuenta de potencia (u/s). Lo que da cada generador de Refurbished encendido. */
        public double energia_generador = 30;
        /** Polvo que junta el panel solar por día de juego (%; tope 60). Se limpia con un trapo. */
        public double energia_panel_polvo_dia = 1.43;
        /** Gastos de una vez: soldar con inversor (por pieza), soldadora del auto (por refuerzo), fabricar en mesa eléctrica o con motor. */
        public int energia_inversor = 15;
        public int energia_soldadora_auto = 30;
        public int energia_mesa = 20;
        /** 5.15.1: mejoras de los generadores: seguidor solar (+25 %), aspas de fibra (+20 %), volante de inercia (+20 % pedaleando)
         *  y la reserva que guarda el regulador de carga (parte de la capacidad que no se saca). */
        public double energia_seguidor = 0.25;
        public double energia_aspas = 0.20;
        public double energia_volante = 0.20;
        public double energia_regulador_reserva = 0.10;
        /** 5.15.2: generador armado. u/s del motor de auto chico y grande, del diésel; turbo y devanado (fracción extra). */
        public double generador_motor_chico = 20;
        public double generador_motor_grande = 25;
        public double generador_motor_diesel = 30;
        public double generador_turbo = 0.25;
        public double generador_devanado = 0.15;
        /** mB de combustible por unidad entregada (más 2 mB/s de gasolina o 1.2 de diésel en marcha sin carga). */
        public double generador_gasolina_mb = 1.0;
        public double generador_diesel_mb = 0.7;
        /** Radio del ruido que atrae monstruos (silenciador ×0.7, residencial ×0.45, carcasa ×0.6). */
        public double generador_ruido = 32;
        /** 5.15.3a: de qué sale aceite: "id=objetos por litro" con la prensa eléctrica (la de la rueda 75 %, a mano {@link #aceite_mano}). */
        public List<String> aceite_fuentes = new ArrayList<>(List.of(
                "supplementaries:flax_seeds=32", "farmersdelight:cabbage_seeds=32", "minecraft:sunflower=12", "minecraft:cocoa_beans=16",
                "minecraft:pumpkin_seeds=48", "minecraft:melon_seeds=64", "farmersdelight:tomato_seeds=128", "farmersdelight:rice=128",
                "minecraft:wheat_seeds=256", "minecraft:beetroot_seeds=256", "imcraftprof:sebo=4", "butchery:animal_fat=4",
                "farmersdelight:bacon=12", "croptopia:peanut=24", "croptopia:olive=48", "croptopia:soybean=64", "croptopia:corn=128",
                "croptopia:mustard_seed=32", "croptopia:almond=20", "croptopia:walnut=20", "croptopia:pecan=20", "croptopia:cashew=24",
                "croptopia:coconut=6", "croptopia:avocado=12", "croptopia:roasted_sunflower_seeds=24"));
        /** Parte que saca la prensa de tornillo a mano. */
        public double aceite_mano = 0.5;
        /** Bloques que dan aceite usado con una botella (expresiones del id). */
        public List<String> aceite_estufas = new ArrayList<>(List.of("farmersdelight:stove", ".*:.*(stove|oven|fryer|cooktop|grill).*"));
        /** Litros de aceite usado por estufa (una vez): casa y cocina de restaurante (2+ estufas a 6 bloques). */
        public int aceite_casa_min = 1, aceite_casa_max = 2, aceite_restaurante_min = 3, aceite_restaurante_max = 6;
        /** 5.15.3b: rueda hidráulica: u/s con alternador y toda la fuerza; litros por segundo que exprime el molino de piedras; rendimiento de las piedras. */
        public double rueda_us = 8;
        public double rueda_aceite_ls = 0.06;
        public double aceite_piedras = 0.75;
        /** Planta: u/s de la prensa eléctrica y del reactor, L/s que exprime la prensa, segundos de un lote (agitador: la mitad) y L/s que decanta. */
        public double planta_prensa_us = 3, planta_reactor_us = 5, planta_prensa_ls = 0.12, planta_decanta_ls = 0.5;
        public int planta_lote_s = 120;
        /** 5.15.4: u/s de la turbina de río (con toda el agua), del termopar y de la caldera (a tope de presión); suciedad de la turbina por día (%); litros de la caldera; ruido. */
        public double turbina_us = 12, termopar_us = 0.5, caldera_us = 15, turbina_sucio_dia = 1, caldera_agua_l = 40, caldera_ruido = 16;
        /** 5.15.5: generador de biogás (u/s, segundos por unidad de gas a tope, ruido) y auto con pinzas (u/s, mB de gasolina por u y en ralentí, distancia). */
        public double biogas_us = 8, biogas_unidad_s = 20, biogas_ruido = 12, auto_us = 6, auto_mb_u = 0.6, auto_ralenti_mb = 1.5, auto_distancia = 8;
        /** 5.16.0: red de tubos. Compresor: u/s con el motor en marcha, % de presión que sube por segundo, arranca bajo este %, empuja desde este %, ruido, tubos a los que llega.
         *  Fuga de la red: % por segundo fijo y por cada tubo. Fuelle: % que sube por segundo pedaleando, % extra que pierde quieto, segundos por clic, tubos a los que llega. */
        public double compresor_us = 10, compresor_llenado = 4, compresor_arranque = 70, compresor_presion_min = 30, compresor_ruido = 14;
        public double compresor_fuga_base = 0.1, compresor_fuga_tubo = 0.005, fuelle_llenado = 8, fuelle_perdida = 4;
        public int compresor_alcance = 64, fuelle_alcance = 16, fuelle_segundos = 10;
        /** 5.16.1: ticks por tubo de lo que viaja (con compresor / solo fuelle) y tope de ticks de un viaje. */
        public int red_ticks_tubo = 1, fuelle_ticks_tubo = 4, red_ticks_max = 200;
        /** 5.16.2: succionador (u/s trabajando, ruido, ticks entre pila y pila). Reparto: expresiones de id (o #etiqueta) que van
         *  siempre al congelador, al refri o a los normales (lo demás se decide solo por la comida). */
        public double succionador_us = 6, succionador_ruido = 10;
        public int succionador_ticks = 20;
        public List<String> reparto_congelador = new ArrayList<>(List.of("minecraft:ice", "minecraft:packed_ice", "minecraft:snowball"));
        public List<String> reparto_refri = new ArrayList<>(List.of("minecraft:milk_bucket", ".*:.*(milk|leche|cheese|queso|butter|mantequilla|yogurt|crema|cream).*"));
        public List<String> reparto_normal = new ArrayList<>(List.of("minecraft:honey_bottle", "minecraft:sugar", ".*:.*(salt|sal_|flour|harina|rice|arroz|bean|frijol).*"));
        /** 5.16.3: días promedio para que un tubo tenga fuga / se tape / el vidrio se ensucie un nivel; % de presión por segundo por fuga;
         *  probabilidad por día de que una rata se pase por los tubos a otro contenedor. */
        public double tubo_fuga_dias = 200, tubo_tapon_dias = 400, vidrio_sucio_dias = 12, tubo_fuga_presion = 1.0, ratas_por_tubos = 0.25;
        /** 5.18: terminal de mano (bloques hasta la terminal de red ligada, aperturas por pila). */
        public int terminal_mano_distancia = 64, terminal_mano_usos_pila = 40;
        /** 5.19.0: FTB Teams sin grupos (cada quien en su equipo personal); se aplica al arrancar el servidor. */
        public boolean ftb_sin_grupos = true;
        /** 5.19.0: etiquetas imcraft_HABILIDAD_N en el jugador por cada nivel (la tarea «Stage» de FTB Quests las lee). */
        public boolean ftb_etiquetas_nivel = true;
        /** Consumo de los muebles de otros mods: "expresión del id del bloque=u/s" (la primera que coincide gana). */
        public List<String> energia_consumos = new ArrayList<>(List.of(
                ".*(freezer|congelador).*=1.5", ".*(fridge|refri|nevera|refrigerator).*=1",
                ".*microwave.*=5", ".*oven.*=5", ".*(stove|stovetop|grill|cooktop).*=4", ".*(toaster|blender).*=3",
                ".*(dishwasher|washing_machine|washer|dryer).*=4", ".*(television|tv).*=1", ".*(stereo|gramophone|radio).*=0.5",
                ".*(computer|printer|laptop).*=1.5", ".*(digital_clock|fire_alarm|alarm).*=0.05", ".*gas_pump.*=3",
                ".*(lamp|light|pendant|lantern|switch|foco).*=0.5", ".*=1"));

        /** Vehículos abandonados (Vehicle Restored) en calles, gasolineras, cocheras, granjas y retenes. */
        public boolean vehiculos_abandonados = true;
        /** Probabilidad de que un tramo de calle tenga un vehículo (0 a 1). */
        public double vehiculos_probabilidad_calle = 0.18;
        /** Probabilidad de un vehículo perdido en el campo, por chunk. */
        public double vehiculos_probabilidad_campo = 0.004;
    }

    private static Map<String, List<String>> defaultJobs() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("policia", List.of("policia"));
        m.put("bombero", List.of("bomberos"));
        m.put("doctor", List.of("hospital_chico", "hospital_grande"));
        m.put("enfermero", List.of("hospital_grande", "hospital_chico"));
        m.put("guardia", List.of("carcel", "supermercado"));
        m.put("chef", List.of("bar"));
        m.put("hamburguesas", List.of("bar", "gasolinera"));
        m.put("granjero", List.of("granja"));
        m.put("mecanico", List.of("gasolinera"));
        m.put("reparador", List.of("ferreteria", "gasolinera"));
        m.put("carpintero", List.of("ferreteria"));
        m.put("obrero", List.of("ferreteria"));
        m.put("electricista", List.of("ferreteria"));
        m.put("herrero", List.of("ferreteria"));
        m.put("veterano", List.of("reten", "armas"));
        m.put("instructor", List.of("escuela"));
        m.put("ladron", List.of("supermercado", "videoclub", "armas"));
        return m;
    }

    /** Versión de los ajustes: al subirla se pueden cambiar valores viejos guardados en el archivo. */
    public static final int AJUSTES_VERSION = 51;   // 51: tiempo_propio, dia_minutos, noche_minutos (5.23.0); 50: heridas_activas (5.22.0); 49: tope_proteccion (5.21.0); 48: encantar_bloqueado, esmero, escribir (5.19.3); 47: carga_mochila_mano, carga_profesion (5.19.2); 46: requisitos_nivel (5.19.1)

    /** Un daño posible al fabricar: tipo de padecimiento, probabilidad y qué protección lo evita. */
    public static final class Dano {
        /** ojos, pulmones, manos, oidos, intoxicacion, infeccion, espalda, dedos, nervios, piel, cabeza, estres. */
        public String tipo = "";
        /** Probabilidad por cada vez que fabricas (0 a 1), sin protección y con la habilidad en 0. */
        public double probabilidad = 0.1;
        /** Puntos que suma al contador (leve 1, moderado 3, grave 6, severo 10). */
        public int puntos = 1;
        /** Objetos que lo evitan (basta uno puesto, en Curios o en la armadura). Acepta * y #tag. Vacío: no hay protección. */
        public List<String> proteccion = new ArrayList<>();
    }

    /** Con este padecimiento en severo ya no puedes usar estos bloques ni estos objetos (de cualquier mod). */
    public static final class BloqueoSevero {
        public String tipo = "";
        /** Bloques que ya no puedes abrir o usar (clic derecho). Acepta * ("tacz:*"). */
        public List<String> bloques = new ArrayList<>();
        /** Objetos que ya no puedes usar (clic derecho en el aire, en un bloque o en una entidad). Acepta * y #tag. */
        public List<String> objetos = new ArrayList<>();
    }

    /** Riesgos al fabricar un grupo de objetos. */
    public static final class RiesgoRule {
        public String nombre = "";
        /** Objetos resultantes (igual que en recetas_bloqueadas). */
        public List<String> objetos = new ArrayList<>();
        /** Habilidad que baja la probabilidad (cada nivel -7 %, hasta -70 %). */
        public String habilidad = "";
        public List<Dano> danos = new ArrayList<>();
        /** Con alguno de estos padecimientos en severo ya no puedes fabricarlo. */
        public List<String> impide_severo = new ArrayList<>();
    }

    /** 5.19.1: requisito duro de nivel (sin él no se puede fabricar). La primera regla que coincide gana. */
    public static final class Requisito {
        public String nombre = "";
        /** "mod:id", comodines ("vehicle_restored:*_engine"), "#etiqueta", "tacz_tipo:rifle", "tacz_arma:tacz:ak47",
         *  "accion:desarmar_auto". */
        public List<String> objetos = new ArrayList<>();
        /** Habilidad -> nivel mínimo (todas). */
        public Map<String, Integer> niveles = new LinkedHashMap<>();
        /** true = nadie lo fabrica (máquinas de Engineer's Decor, vehículos militares). */
        public boolean imposible = false;
    }

    public static final class Data {
        /** null = archivo de antes de la 3.0.0. */
        public Integer version_ajustes;
        public String _ayuda = "Edita este archivo y usa /profesion recargar. 'nbt' usa el formato de /give. "
                + "Los objetos de mods no instalados se saltan.";
        public Ajustes ajustes = new Ajustes();
        public List<Entry> todos = new ArrayList<>();
        public Map<String, Kit> profesiones = new LinkedHashMap<>();
        public List<ZombieOutfit> ropa_zombies = new ArrayList<>();
        public List<RecipeRule> recetas_bloqueadas = new ArrayList<>();
        public String _ayuda_requisitos = "requisitos_nivel: sin el nivel no se puede fabricar (la primera regla que coincide gana). "
                + "objetos: mod:id, comodines *, #etiqueta, tacz_tipo:pistol|shotgun|smg|rifle|dmr|mg|sniper|rpg, tacz_arma:<GunId>, "
                + "accion:desarmar_auto|refuerzo_acero. niveles: {\"mecanica\": 3}. imposible: true = nadie lo fabrica.";
        public List<Requisito> requisitos_nivel = new ArrayList<>();
        public List<RiesgoRule> riesgos_trabajo = new ArrayList<>();
        /** Qué se hace en cada mesa (id de la mesa -> objetos). La mesa de trabajo hace lo que no es de ninguna. */
        public Map<String, List<String>> mesas_recetas = new LinkedHashMap<>();
        /** Lo que se hace a mano en el inventario (y en cualquier mesa). */
        public List<String> a_mano = new ArrayList<>();
        /** Lo que ya no puedes usar con un padecimiento severo (TaCZ, Vehicle Restored, First Aid, mesas...). */
        public List<BloqueoSevero> bloqueos_severo = new ArrayList<>();
    }

    // ------------------------------------------------------------ carga

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data data;

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("imcraftprof-kits.json");
    }

    public static Data get() {
        if (data == null) reload();
        return data;
    }

    /** Lee el archivo (o lo crea). Devuelve un mensaje de error o null si todo bien. */
    public static synchronized String reload() {
        Path path = file();
        try {
            if (!Files.exists(path)) {
                Data d = defaults();
                try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(d, w);
                }
                data = d;
                applySettings();
                return null;
            }
            try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                Data d = GSON.fromJson(r, Data.class);
                data = d != null ? d : defaults();
            }
            if (migrate(data)) {
                try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(data, w);
                }
            }
            applySettings();
            return null;
        } catch (Exception ex) {
            ImcraftProfesiones.LOGGER.error("[ImCraft] No se pudo leer {}", path, ex);
            if (data == null) data = defaults();
            return ex.getMessage();
        }
    }

    /** Cambia valores de versiones viejas que ya no sirven; true si cambió algo (se reescribe el archivo). */
    private static boolean migrate(Data d) {
        int v = d.version_ajustes == null ? 2 : d.version_ajustes;
        if (v >= AJUSTES_VERSION) return false;
        Ajustes a = d.ajustes != null ? d.ajustes : (d.ajustes = new Ajustes());
        if (v < 3) {
            // 3.0.0: pueblos más grandes (radio 110-160 en vez de 64-112)
            if (a.ciudad_radio_min == 64) a.ciudad_radio_min = 110;
            if (a.ciudad_radio_pueblo == 112) a.ciudad_radio_pueblo = 160;
        }
        if (v < 4) {
            // 3.1.1: 10 ciudades en el mapa y 4 opciones de inicio
            if (a.mapa_ciudades == 7) a.mapa_ciudades = 10;
            if (a.ciudades_inicio == 3) a.ciudades_inicio = 4;
        }
        if (v < 5) {
            // 4.1.0: el diario recupera 75 % sano; riesgos de trabajo
            if (a.diario_porcentaje == 1.0) a.diario_porcentaje = 0.75;
            if (d.riesgos_trabajo == null || d.riesgos_trabajo.isEmpty()) d.riesgos_trabajo = riesgosPorDefecto();
        }
        if (v < 6) {
            // 4.2.0: mesas propias
            if (d.mesas_recetas == null || d.mesas_recetas.isEmpty()) d.mesas_recetas = mesasPorDefecto();
            if (d.a_mano == null || d.a_mano.isEmpty()) d.a_mano = new ArrayList<>(com.imcraft.profesiones.data.Mesas.A_MANO_DEFECTO);
        }
        if (v < 7) {
            // 4.3.0: severo = ya no puedes (también en otros mods)
            if (d.bloqueos_severo == null || d.bloqueos_severo.isEmpty()) d.bloqueos_severo = bloqueosPorDefecto();
        }
        if (v < 10) {
            // 4.6.0: todo el metal por la fragua (rieles y tolvas en el yunque, electrodos en la soldadura)
            if (d.mesas_recetas != null) {
                List<String> sol = d.mesas_recetas.get("soldadura");
                if (sol != null) {
                    sol.remove("minecraft:rail");
                    if (!sol.contains("imcraftprof:electrodos")) sol.add(0, "imcraftprof:electrodos");
                }
                List<String> el = d.mesas_recetas.get("banco_electronica");
                if (el != null) el.remove("minecraft:hopper");
                List<String> fr = d.mesas_recetas.get("fragua");
                if (fr != null) {
                    if (!fr.contains("minecraft:rail")) fr.add("minecraft:rail");
                    if (!fr.contains("minecraft:hopper")) fr.add("minecraft:hopper");
                }
            }
            if (d.a_mano != null && !d.a_mano.contains("imcraftprof:fundente")) d.a_mano.add("imcraftprof:fundente");
        }
        if (v < 18) {
            // 4.23.0: cabezas de madera en el banco de carpintero; de pedernal, a mano
            if (d.mesas_recetas != null) {
                List<String> l = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
                if (!l.contains("imcraftprof:cabeza_madera_*")) l.add(0, "imcraftprof:cabeza_madera_*");
            }
            if (d.a_mano != null && !d.a_mano.contains("imcraftprof:cabeza_pedernal_*")) d.a_mano.add("imcraftprof:cabeza_pedernal_*");
        }
        if (v < 44 && d.mesas_recetas != null) {
            // 5.16.2-5.18: succionador (taller) y terminal de mano (electrónica); la terminal de red va en la mesa de trabajo
            for (var e : java.util.Map.of("taller_mecanico", List.of("imcraftprof:succionador"), "banco_electronica", List.of("imcraftprof:terminal_mano")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 43 && d.mesas_recetas != null) {
            // 5.16.0: red de tubos: compresor (taller), tubo de metal (soldadura), fuelle (carpintero); juntas y vidrio en la mesa de trabajo
            for (var e : java.util.Map.of("taller_mecanico", List.of("imcraftprof:compresor_aire"), "soldadura", List.of("imcraftprof:tubo_metal"),
                    "banco_carpintero", List.of("imcraftprof:fuelle_pedal")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 42 && d.mesas_recetas != null) {
            // 5.15.5: generador de biogás (taller) y pinzas de batería (electrónica)
            for (var e : java.util.Map.of("taller_mecanico", List.of("imcraftprof:generador_biogas"), "banco_electronica", List.of("imcraftprof:pinzas_bateria")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 41 && d.mesas_recetas != null) {
            // 5.15.4: turbina (taller), termopar (electrónica), caldera (soldadura)
            for (var e : java.util.Map.of("taller_mecanico", List.of("imcraftprof:turbina_rio"), "banco_electronica", List.of("imcraftprof:termopar"),
                    "soldadura", List.of("imcraftprof:caldera_vapor")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 40 && d.mesas_recetas != null) {
            // 5.15.3c: depósito grande
            List<String> l = d.mesas_recetas.computeIfAbsent("soldadura", k -> new ArrayList<>());
            if (!l.contains("imcraftprof:deposito_grande")) l.add(0, "imcraftprof:deposito_grande");
        }
        if (v < 39 && d.mesas_recetas != null) {
            // 5.15.3b: planta de biodiésel
            for (var e : java.util.Map.of("soldadura", List.of("imcraftprof:reactor_biodiesel", "imcraftprof:decantador", "imcraftprof:tanque_grande_reactor"),
                    "taller_mecanico", List.of("imcraftprof:prensa_electrica", "imcraftprof:agitador_reactor")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 38 && d.mesas_recetas != null) {
            // 5.15.3b: rueda hidráulica (carpintero) y molino de aceite de piedras (mesa de trabajo)
            for (var e : java.util.Map.of("banco_carpintero", List.of("imcraftprof:rueda_hidraulica"),
                    "mesa_trabajo", List.of("imcraftprof:molino_aceite")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 37 && d.mesas_recetas != null) {
            // 5.15.3a: biodiésel a mano en la cocina; prensa de tornillo en el banco de carpintero
            for (var e : java.util.Map.of("cocina", List.of("imcraftprof:biodiesel"),
                    "banco_carpintero", List.of("imcraftprof:prensa_tornillo")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 36 && d.mesas_recetas != null) {
            // 5.15.2: generador armado y sus piezas
            for (var e : java.util.Map.of(
                    "soldadura", List.of("imcraftprof:generador", "imcraftprof:tanque_extra", "imcraftprof:silenciador",
                            "imcraftprof:silenciador_residencial", "imcraftprof:carcasa_insonorizada"),
                    "taller_mecanico", List.of("imcraftprof:motor_diesel", "imcraftprof:turbocompresor", "imcraftprof:radiador",
                            "imcraftprof:toma_deposito", "imcraftprof:filtro_aire", "imcraftprof:prefiltro_ciclonico"),
                    "banco_electronica", List.of("imcraftprof:devanado_cobre", "imcraftprof:ventilador_electrico", "imcraftprof:centralita",
                            "imcraftprof:transferencia_automatica", "imcraftprof:arranque_electrico")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 35 && d.mesas_recetas != null) {
            // 5.15.1: anemómetro y mejoras de los generadores
            for (var e : java.util.Map.of(
                    "banco_electronica", List.of("imcraftprof:anemometro", "imcraftprof:anemometro_mano", "imcraftprof:seguidor_solar"),
                    "taller_mecanico", List.of("imcraftprof:freno_tormenta", "imcraftprof:volante_inercia", "imcraftprof:aspas_fibra")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 34 && d.mesas_recetas != null) {
            // 5.15.0: multímetro
            List<String> l = d.mesas_recetas.computeIfAbsent("banco_electronica", k -> new ArrayList<>());
            if (!l.contains("imcraftprof:multimetro")) l.add(0, "imcraftprof:multimetro");
        }
        if (v < 33 && d.mesas_recetas != null) {
            // 5.14.5: equipos de frío del almacenamiento
            List<String> l = d.mesas_recetas.computeIfAbsent("banco_electronica", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:camara_fria", "imcraftprof:equipo_congelador")) if (!l.contains(x)) l.add(0, x);
        }
        if (v < 32 && d.mesas_recetas != null) {
            // 5.14.1: juegos de ampliación del almacenamiento
            for (var e : java.util.Map.of("soldadura", List.of("imcraftprof:ampliacion_mediano", "imcraftprof:ampliacion_grande"),
                    "taller_mecanico", List.of("imcraftprof:ampliacion_industrial")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 31 && d.mesas_recetas != null) {
            // 5.14.0: almacenamiento (contenedores, terminal y sus piezas)
            for (var e : java.util.Map.of(
                    "soldadura", List.of("imcraftprof:marco_varillas", "imcraftprof:barra_cierre", "imcraftprof:gabinete_mediano", "imcraftprof:contenedor_grande"),
                    "fragua", List.of("imcraftprof:escuadras_hierro", "imcraftprof:lamina_acanalada", "imcraftprof:esquinero_fundicion"),
                    "banco_electronica", List.of("imcraftprof:bobina_cobre", "imcraftprof:manometro"),
                    "banco_carpintero", List.of("imcraftprof:arcon_chico"),
                    "taller_mecanico", List.of("imcraftprof:prensa_compactadora", "imcraftprof:boveda_industrial")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
            if (d.a_mano != null && !d.a_mano.isEmpty() && !d.a_mano.contains("imcraftprof:fichero")) {
                d.a_mano = new ArrayList<>(d.a_mano);
                d.a_mano.add("imcraftprof:fichero");
            }
        }
        if (v < 30 && d.mesas_recetas != null) {
            // 5.13.4: mejoras de mochila en costura
            List<String> co = d.mesas_recetas.computeIfAbsent("costura", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:bolsillos_extra", "imcraftprof:bolsa_molle", "imcraftprof:compartimento_papeles", "imcraftprof:bolsa_termica", "imcraftprof:forro_impermeable", "imcraftprof:fondo_reforzado", "imcraftprof:forro_silencioso", "imcraftprof:funda_camuflaje", "imcraftprof:tiras_reflejantes", "imcraftprof:bolsa_rapida", "imcraftprof:portaarma", "imcraftprof:portacantimplora", "imcraftprof:doble_fondo"))
                if (!co.contains(x)) co.add(x);
        }
        if (v < 29 && d.mesas_recetas != null) {
            // 5.13.3: la sábana se cose en costura
            List<String> co = d.mesas_recetas.computeIfAbsent("costura", k -> new ArrayList<>());
            if (!co.contains("imcraftprof:sabana")) co.add("imcraftprof:sabana");
        }
        if (v < 28 && d.mesas_recetas != null) {
            // 5.13.1: mochilas (costura; el huacal en el banco de carpintero; la bolsa de trapos a mano)
            List<String> co = d.mesas_recetas.computeIfAbsent("costura", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:mochila_morral", "imcraftprof:mochila_lona", "imcraftprof:mochila_cuero",
                    "imcraftprof:mochila_herramientas", "imcraftprof:mochila_excursionista", "imcraftprof:mochila_montanismo",
                    "imcraftprof:correas_acolchadas", "imcraftprof:cinturon_cadera"))
                if (!co.contains(x)) co.add(x);
            List<String> so = d.mesas_recetas.computeIfAbsent("soldadura", k -> new ArrayList<>());
            if (!so.contains("imcraftprof:armazon_aluminio")) so.add(0, "imcraftprof:armazon_aluminio");
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            if (!bc.contains("imcraftprof:mochila_huacal")) bc.add(0, "imcraftprof:mochila_huacal");
            if (d.a_mano != null && !d.a_mano.isEmpty() && !d.a_mano.contains("imcraftprof:mochila_bolsa_trapos")) {
                d.a_mano = new ArrayList<>(d.a_mano);
                d.a_mano.add("imcraftprof:mochila_bolsa_trapos");
            }
        }
        if (v < 27 && d.a_mano != null && !d.a_mano.isEmpty() && !d.a_mano.contains("imcraftprof:retal_*")) {
            // 5.13.0: los retales se cortan a mano (tijeras o cuchillo)
            d.a_mano = new ArrayList<>(d.a_mano);
            d.a_mano.add("imcraftprof:retal_*");
        }
        if (v < 26 && d.mesas_recetas != null) {
            // 5.10.0: el molino se hace en el banco de carpintero
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            if (!bc.contains("imcraftprof:molino")) bc.add(0, "imcraftprof:molino");
            d.mesas_recetas.computeIfAbsent("molino", k -> new ArrayList<>());
        }
        if (v < 25 && d.mesas_recetas != null) {
            // 5.9.0: la compostera se hace en el banco de carpintero
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            if (!bc.contains("imcraftprof:compostera")) bc.add(0, "imcraftprof:compostera");
        }
        if (v < 24 && d.mesas_recetas != null) {
            // 5.8.0: enlatar se hace en la cocina
            List<String> co = d.mesas_recetas.computeIfAbsent("cocina", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:frasco_lleno", "imcraftprof:lata_llena")) if (!co.contains(x)) co.add(0, x);
        }
        if (v < 23 && a.comida_dias_excepciones != null && !a.comida_dias_excepciones.contains(".*:.*rotten.*=0")) {
            // 5.3.2: lo podrido de otros mods (tomate de Farmer's Delight, órganos de Butchery) ya no se pudre otra vez
            a.comida_dias_excepciones.add(1, ".*:.*rotten.*=0");
        }
        if (v < 22 && d.a_mano != null && !d.a_mano.isEmpty() && !d.a_mano.contains("imcraftprof:cuerda_fibra")) {
            // 5.2.0: la cuerda de fibra se tuerce a mano
            d.a_mano = new ArrayList<>(d.a_mano);
            d.a_mano.add("imcraftprof:cuerda_fibra");
        }
        if (v < 21 && d.mesas_recetas != null) {
            // 5.1.0: vara de caña en el banco de carpintero; tela acolchada en costura
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            if (!bc.contains("imcraftprof:vara")) bc.add("imcraftprof:vara");
            List<String> co = d.mesas_recetas.computeIfAbsent("costura", k -> new ArrayList<>());
            if (!co.contains("imcraftprof:acolchado")) co.add("imcraftprof:acolchado");
        }
        if (v < 20 && d.mesas_recetas != null) {
            // 5.0.0: duela de arco y culata de ballesta se tallan en el banco de carpintero
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:duela", "imcraftprof:culata")) if (!bc.contains(x)) bc.add(x);
        }
        if (v < 19 && d.mesas_recetas != null) {
            // 4.24.0: armas nuevas (las de metal en la fragua; garrote y lanza de madera en el banco de carpintero)
            List<String> fr = d.mesas_recetas.computeIfAbsent("fragua", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:machete_*", "imcraftprof:cuchillo_*", "imcraftprof:mazo_*", "imcraftprof:lanza_hierro",
                    "imcraftprof:lanza_acero", "imcraftprof:lanza_oro", "imcraftprof:lanza_netherita"))
                if (!fr.contains(x)) fr.add(x);
            List<String> bc = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            for (String x : List.of("imcraftprof:garrote", "imcraftprof:lanza_madera")) if (!bc.contains(x)) bc.add(x);
        }
        if (v < 15 && d.mesas_recetas != null) {
            // 4.21.1: tallado de mangos en el banco de carpintero
            List<String> l = d.mesas_recetas.computeIfAbsent("banco_carpintero", k -> new ArrayList<>());
            if (!l.contains("imcraftprof:mango_*")) l.add(0, "imcraftprof:mango_*");
        }
        if (v < 14 && d.mesas_recetas != null) {
            // 4.19.0: energía casera
            for (var e : java.util.Map.of(
                    "taller_mecanico", List.of("imcraftprof:generador_pedal"),
                    "soldadura", List.of("imcraftprof:molino_viento", "imcraftprof:kit_molino_viento"),
                    "banco_electronica", List.of("imcraftprof:panel_solar", "imcraftprof:banco_baterias", "imcraftprof:celda_solar",
                            "imcraftprof:regulador_carga", "imcraftprof:inversor", "imcraftprof:kit_panel_solar",
                            "imcraftprof:kit_banco_baterias", "imcraftprof:kit_generador_pedal")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 13) {
            // 4.14.0: ya nada se bloquea del todo; las revistas dan la teoría del tema (prueba y error)
            d.ajustes.recetas_bloqueadas_activas = false;
        }
        if (v < 12 && d.mesas_recetas != null) {
            // 4.12.0: química casera
            for (var e : java.util.Map.of("banco_municion", List.of("minecraft:gunpowder", "imcraftprof:salitre"),
                    "cocina", List.of("imcraftprof:sebo", "imcraftprof:lejia", "imcraftprof:jabon")).entrySet()) {
                List<String> l = d.mesas_recetas.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (String x : e.getValue()) if (!l.contains(x)) l.add(0, x);
            }
        }
        if (v < 11) {
            // 4.8.0-4.9.0: herramientas de desguace, refuerzos de autos y chasis
            if (d.mesas_recetas != null) {
                java.util.function.BiConsumer<String, List<String>> poner = (mesa, pats) -> {
                    List<String> l = d.mesas_recetas.computeIfAbsent(mesa, k -> new ArrayList<>());
                    for (int i = pats.size() - 1; i >= 0; i--) if (!l.contains(pats.get(i))) l.add(0, pats.get(i));
                };
                poner.accept("fragua", List.of("imcraftprof:desarmador", "imcraftprof:cizalla"));
                poner.accept("soldadura", List.of("imcraftprof:soplete", "imcraftprof:ventanas_lamina", "imcraftprof:costados_lamina",
                        "imcraftprof:defensa_lamina", "imcraftprof:varillas_oxidadas", "imcraftprof:reja_ventanas", "imcraftprof:placas_acero",
                        "imcraftprof:defensa_tubo", "imcraftprof:puas_acero", "imcraftprof:pala_v"));
                poner.accept("banco_carpintero", List.of("imcraftprof:ventanas_madera", "imcraftprof:costados_madera",
                        "imcraftprof:defensa_vigas", "imcraftprof:estacas"));
                poner.accept("taller_mecanico", List.of("imcraftprof:chasis_*"));
            }
            if (d.recetas_bloqueadas != null && d.recetas_bloqueadas.stream().noneMatch(r -> "refuerzos_1".equals(r.revista))) {
                d.recetas_bloqueadas.addAll(reglasRefuerzos());
            }
        }
        if (v < 9) {
            // 4.5.0: moldes de metal en la soldadura
            if (d.mesas_recetas != null) {
                List<String> sol = d.mesas_recetas.computeIfAbsent("soldadura", k -> new ArrayList<>());
                if (!sol.contains("imcraftprof:molde_*_metal")) sol.add(0, "imcraftprof:molde_*_metal");
            }
        }
        if (v < 8) {
            // 4.4.0: las medicinas nuevas se hacen en la mesa de medicina
            if (d.mesas_recetas != null) {
                List<String> med = d.mesas_recetas.computeIfAbsent("medicina", k -> new ArrayList<>());
                for (String pat : com.imcraft.profesiones.data.Mesas.get("medicina").recetas()) if (!med.contains(pat)) med.add(pat);
            }
        }
        if (v < 46 && (d.requisitos_nivel == null || d.requisitos_nivel.isEmpty())) {
            // 5.19.1: tabla única de requisitos de nivel
            d.requisitos_nivel = com.imcraft.profesiones.server.Requisitos.porDefecto();
        }
        d.version_ajustes = AJUSTES_VERSION;
        ImcraftProfesiones.LOGGER.info("[ImCraft] Ajustes actualizados a la versión {}", AJUSTES_VERSION);
        return true;
    }

    // ------------------------------------------------------------ consultas

    private static void applySettings() {
        com.imcraft.profesiones.data.Skills.setXpTable(settings().experiencia_por_nivel);
    }

    public static Ajustes settings() {
        Ajustes a = get().ajustes;
        return a != null ? a : new Ajustes();
    }

    public static Kit kit(String professionId) {
        Kit k = get().profesiones.get(professionId);
        return k != null ? k : new Kit();
    }

    /** Convierte una entrada en ItemStack, o EMPTY si el objeto no existe. */
    public static ItemStack toStack(Entry e) {
        if (e == null || e.item == null) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(e.item);
        if (id == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, Math.max(1, e.cantidad));
        if (e.nbt != null && !e.nbt.isBlank()) {
            try {
                stack.setTag(TagParser.parseTag(e.nbt));
            } catch (Exception ex) {
                ImcraftProfesiones.LOGGER.warn("[ImCraft] NBT inválido para {}: {}", e.item, e.nbt);
            }
        }
        return stack;
    }

    public static List<ItemStack> stacks(List<Entry> entries) {
        List<ItemStack> out = new ArrayList<>();
        if (entries == null) return out;
        for (Entry e : entries) {
            ItemStack s = toStack(e);
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    /** Objetos al inventario de una profesión (sin contar la ropa). */
    public static List<ItemStack> items(String professionId) {
        return stacks(kit(professionId).objetos);
    }

    /** Objetos que reciben todas las profesiones. */
    public static List<ItemStack> commonItems() {
        return stacks(get().todos);
    }

    /**
     * Ropa completa de la profesión: 4 espacios (cabeza, torso, piernas, pies).
     * Primero el conjunto de este mod y encima las piezas de "equipar".
     */
    public static ItemStack[] outfit(String professionId) {
        ItemStack[] slots = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        Kit k = kit(professionId);
        Outfit own = Outfits.get(k.ropa);
        if (own != null) {
            for (int i = 0; i < 4; i++) slots[i] = OutfitHelper.piece(own, i);
        }
        for (ItemStack s : stacks(k.equipar)) {
            int i = slotIndex(LivingEntity.getEquipmentSlotForItem(s));
            if (i >= 0) slots[i] = s;
        }
        return slots;
    }

    public static int slotIndex(EquipmentSlot slot) {
        for (int i = 0; i < 4; i++) if (OutfitHelper.SLOTS[i] == slot) return i;
        return -1;
    }

    /** Nombre corto de la ropa para la descripción. */
    public static String outfitText(String professionId) {
        Kit k = kit(professionId);
        Outfit own = Outfits.get(k.ropa);
        List<ItemStack> extra = stacks(k.equipar);
        if (own != null && extra.isEmpty()) {
            return own.name + (own.bonusText.isEmpty() ? "" : " (" + own.bonusText + ")");
        }
        List<String> names = new ArrayList<>();
        for (ItemStack s : outfit(professionId)) if (!s.isEmpty()) names.add(s.getHoverName().getString());
        return String.join(", ", names);
    }

    public static String itemsText(String professionId) {
        List<String> names = new ArrayList<>();
        for (ItemStack s : items(professionId)) {
            names.add((s.getCount() > 1 ? s.getCount() + " " : "") + s.getHoverName().getString());
        }
        return String.join(", ", names);
    }

    // ------------------------------------------------------------ valores por defecto

    private static Entry e(String item, int count) {
        return new Entry(item, count, null);
    }

    private static Entry gun(String gunId, int ammo, String mode) {
        return new Entry("tacz:modern_kinetic_gun", 1,
                "{GunId:\"" + gunId + "\",GunCurrentAmmoCount:" + ammo + ",GunFireMode:\"" + mode + "\",HasBulletInBarrel:1b}");
    }

    private static Kit make(String ropa, Entry... objetos) {
        Kit k = new Kit();
        k.ropa = ropa;
        k.objetos.addAll(List.of(objetos));
        return k;
    }

    private static ZombieOutfit zo(int peso, String ropa, String... piezas) {
        ZombieOutfit z = new ZombieOutfit();
        z.peso = peso;
        z.ropa = ropa;
        z.piezas.addAll(List.of(piezas));
        return z;
    }

    private static String[] set(String prefix) {
        return new String[]{prefix + "_helmet", prefix + "_chestplate", prefix + "_leggings", prefix + "_boots"};
    }

    public static Data defaults() {
        Data d = new Data();
        d.version_ajustes = AJUSTES_VERSION;
        d.requisitos_nivel = com.imcraft.profesiones.server.Requisitos.porDefecto();
        // Todos empiezan con agua y una venda, como en PZ.
        d.todos.add(e("toughasnails:leather_purified_water_canteen", 1));
        d.todos.add(e("firstaid:bandage", 1));

        Map<String, Kit> p = d.profesiones;
        p.put("desempleado", make("casual", e("minecraft:bread", 2)));
        p.put("bombero", make("bombero", e("minecraft:stone_axe", 1), e("minecraft:water_bucket", 1)));
        p.put("policia", make("policia", gun("tacz:glock_17", 17, "SEMI"), e("firstaid:bandage", 1)));
        p.put("guardabosques", make("lenador", e("minecraft:stone_axe", 1), e("minecraft:compass", 1), e("minecraft:bread", 4)));
        p.put("obrero", make("obrero", e("minecraft:stone_pickaxe", 1), e("minecraft:torch", 16)));
        p.put("guardia", make("guardia", e("minecraft:shield", 1), e("minecraft:torch", 16)));
        p.put("carpintero", make("obrero", e("minecraft:oak_planks", 32), e("minecraft:crafting_table", 1)));
        p.put("ladron", make("deportivo", e("minecraft:apple", 4)));
        p.put("chef", make("chef", e("minecraft:smoker", 1), e("minecraft:beef", 4)));
        p.put("reparador", make("mecanico", e("vehicle_restored:hammer", 1), e("minecraft:iron_ingot", 6)));
        p.put("granjero", make("granjero", e("minecraft:stone_hoe", 1), e("minecraft:wheat_seeds", 16), e("minecraft:bone_meal", 8)));
        p.put("pescador", make("lenador", e("minecraft:fishing_rod", 1), e("minecraft:cooked_cod", 2)));
        p.put("doctor", make("medico", e("firstaid:bandage", 4), e("firstaid:painkillers", 2), e("firstaid:morphine", 1)));
        p.put("enfermero", make("medico", e("firstaid:bandage", 3), e("firstaid:plaster", 3),
                new Entry("minecraft:potion", 1, "{Potion:\"minecraft:healing\"}")));
        Kit veterano = make("civil", gun("tacz:m1911", 7, "SEMI"), e("minecraft:iron_sword", 1));
        for (String id : set("marbledsarsenal:desert_military_armor")) veterano.equipar.add(e(id, 1));
        p.put("veterano", veterano);
        p.put("lenador", make("lenador", e("minecraft:iron_axe", 1)));
        p.put("instructor", make("deportivo", e("minecraft:apple", 4), e("toughasnails:purified_water_bottle", 2)));
        p.put("hamburguesas", make("chef", e("minecraft:cooked_beef", 4)));
        p.put("electricista", make("obrero", e("minecraft:redstone", 32), e("minecraft:repeater", 4)));
        p.put("ingeniero", make("obrero", e("minecraft:piston", 4), e("minecraft:redstone", 16), e("minecraft:tnt", 2)));
        p.put("herrero", make("mecanico", e("minecraft:iron_ingot", 8), e("minecraft:anvil", 1)));
        p.put("mecanico", make("mecanico", e("vehicle_restored:wrench", 1), e("vehicle_restored:jerry_can", 1)));
        // Revistas que cada profesión ya conoce
        know(p, "herrero", "herreria", "herreria_avanzada");
        know(p, "reparador", "herreria", "mecanica");
        know(p, "mecanico", "mecanica");
        know(p, "ingeniero", "explosivos", "electronica");
        know(p, "electricista", "electronica");
        know(p, "chef", "cocina");
        know(p, "hamburguesas", "cocina");
        know(p, "doctor", "medicina");
        know(p, "enfermero", "medicina");
        know(p, "policia", "armas");
        know(p, "veterano", "armas", "explosivos");
        know(p, "guardabosques", "caza");
        know(p, "obrero", "herreria");

        // Cualquier profesión que falte en el archivo usa la ropa por defecto y nada más.
        for (var prof : Professions.all()) {
            p.computeIfAbsent(prof.id, id -> make(Outfits.forProfession(id).id));
        }

        // Zombies: los civiles son los más comunes; militares, antimotines y hazmat son raros.
        for (Outfit o : Outfits.all()) d.ropa_zombies.add(zo(o.zombieWeight, o.id));
        for (ZombieOutfit z : d.ropa_zombies) z.tipo = CIVIL_OUTFITS.contains(z.ropa) ? "civil" : "uniforme";
        d.ropa_zombies.add(zo(3, "", set("marbledsarsenal:desert_military_armor")));
        d.ropa_zombies.add(zo(2, "", set("marbledsarsenal:riot_armor")));
        d.ropa_zombies.add(zo(1, "", set("marbledsarsenal:swat_armor")));
        d.ropa_zombies.add(zo(1, "", set("marbledsarsenal:hazmat_armor")));
        for (ZombieOutfit z : d.ropa_zombies) if (z.tipo.isEmpty()) z.tipo = "uniforme";

        // Recetas bloqueadas (como las revistas de PZ)
        d.recetas_bloqueadas.addAll(reglasRefuerzos());
        d.recetas_bloqueadas.add(rule("Herramientas, armas y armadura de hierro", "herreria", "mineria", 3,
                "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:iron_hoe",
                "minecraft:iron_sword", "minecraft:iron_helmet", "minecraft:iron_chestplate",
                "minecraft:iron_leggings", "minecraft:iron_boots", "mcore:steel_*"));
        d.recetas_bloqueadas.add(rule("Herramientas, armas y armadura de diamante y netherita", "herreria_avanzada", "mineria", 6,
                "minecraft:diamond_pickaxe", "minecraft:diamond_axe", "minecraft:diamond_shovel", "minecraft:diamond_hoe",
                "minecraft:diamond_sword", "minecraft:diamond_helmet", "minecraft:diamond_chestplate",
                "minecraft:diamond_leggings", "minecraft:diamond_boots", "mcore:titanium_*"));
        d.recetas_bloqueadas.add(rule("Explosivos", "explosivos", "", 0,
                "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge", "minecraft:end_crystal"));
        d.recetas_bloqueadas.add(rule("Mecanismos de redstone", "electronica", "", 0,
                "minecraft:repeater", "minecraft:comparator", "minecraft:piston", "minecraft:sticky_piston",
                "minecraft:observer", "minecraft:daylight_detector", "minecraft:redstone_lamp",
                "minecraft:dispenser", "minecraft:dropper", "minecraft:hopper"));
        d.recetas_bloqueadas.add(rule("Comida elaborada", "cocina", "cocina", 4,
                "minecraft:cake", "minecraft:pumpkin_pie", "minecraft:cookie", "minecraft:golden_carrot",
                "minecraft:golden_apple", "minecraft:rabbit_stew"));
        d.recetas_bloqueadas.add(rule("Ballestas y flechas especiales", "caza", "punteria", 3,
                "minecraft:crossbow", "minecraft:spectral_arrow"));
        d.recetas_bloqueadas.add(rule("Vagonetas, rieles y piezas de vehículos", "mecanica", "", 0,
                "minecraft:minecart", "minecraft:powered_rail", "minecraft:detector_rail", "minecraft:activator_rail",
                "vehicle_restored:*_engine", "vehicle_restored:*_wheel", "vehicle_restored:workstation",
                "vehicle_restored:advanced_workshop", "vehicle_restored:vehicle_crate", "vehicle_restored:jerry_can"));
        d.recetas_bloqueadas.add(rule("Medicinas de First Aid", "medicina", "primeros_auxilios", 4,
                "firstaid:morphine", "firstaid:morphine_injector", "firstaid:painkillers",
                "firstaid:adrenaline_injector", "firstaid:defibrillator"));
        d.recetas_bloqueadas.add(rule("Mesas de armas de TaCZ", "armas", "punteria", 5,
                "tacz:gun_smith_table", "tacz:workbench_a", "tacz:workbench_b", "tacz:workbench_c"));
        d.riesgos_trabajo = riesgosPorDefecto();
        d.mesas_recetas = mesasPorDefecto();
        d.a_mano = new ArrayList<>(com.imcraft.profesiones.data.Mesas.A_MANO_DEFECTO);
        d.bloqueos_severo = bloqueosPorDefecto();
        return d;
    }

    public static List<BloqueoSevero> bloqueosPorDefecto() {
        List<BloqueoSevero> out = new ArrayList<>();
        out.add(bloqueo("ojos",
                List.of("tacz:*", "vehicle_restored:workstation", "vehicle_restored:advanced_workshop", "imcraftprof:soldadura",
                        "imcraftprof:banco_electronica", "imcraftprof:banco_municion", "minecraft:enchanting_table",
                        "minecraft:cartography_table"),
                List.of("firstaid:morphine_injector", "firstaid:adrenaline_injector", "firstaid:defibrillator", "minecraft:spyglass")));
        out.add(bloqueo("manos",
                List.of("tacz:*", "vehicle_restored:workstation", "vehicle_restored:advanced_workshop", "imcraftprof:fragua",
                        "imcraftprof:soldadura", "imcraftprof:banco_electronica", "imcraftprof:costura", "minecraft:anvil",
                        "minecraft:chipped_anvil", "minecraft:damaged_anvil", "minecraft:smithing_table", "minecraft:grindstone"),
                List.of("firstaid:morphine_injector", "firstaid:adrenaline_injector", "firstaid:defibrillator",
                        "vehicle_restored:hammer", "vehicle_restored:wrench", "imcraftprof:aguja")));
        out.add(bloqueo("dedos",
                List.of("tacz:*", "imcraftprof:costura", "imcraftprof:banco_municion", "imcraftprof:banco_electronica"),
                List.of("vehicle_restored:wrench", "imcraftprof:aguja")));
        out.add(bloqueo("nervios",
                List.of("tacz:*", "imcraftprof:banco_electronica", "imcraftprof:banco_municion", "imcraftprof:medicina"),
                List.of("firstaid:morphine_injector", "firstaid:adrenaline_injector", "firstaid:defibrillator")));
        out.add(bloqueo("pulmones", List.of("imcraftprof:fragua", "imcraftprof:soldadura", "minecraft:blast_furnace"), List.of()));
        out.add(bloqueo("intoxicacion", List.of("imcraftprof:cocina", "imcraftprof:taller_mecanico", "minecraft:brewing_stand"),
                List.of("vehicle_restored:jerry_can")));
        out.add(bloqueo("infeccion", List.of("imcraftprof:medicina", "imcraftprof:cocina"), List.of()));
        out.add(bloqueo("cabeza", List.of("imcraftprof:banco_municion", "minecraft:enchanting_table"), List.of()));
        return out;
    }

    private static BloqueoSevero bloqueo(String tipo, List<String> bloques, List<String> objetos) {
        BloqueoSevero b = new BloqueoSevero();
        b.tipo = tipo;
        b.bloques.addAll(bloques);
        b.objetos.addAll(objetos);
        return b;
    }

    public static Map<String, List<String>> mesasPorDefecto() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (com.imcraft.profesiones.data.Mesas.Mesa m : com.imcraft.profesiones.data.Mesas.MESAS) {
            out.put(m.id(), new ArrayList<>(m.recetas()));
        }
        return out;
    }

    // ------------------------------------------------------------ riesgos de trabajo por defecto

    private static final String[] VISTA = {"imcraftprof:gafas_seguridad", "imcraftprof:gafas_soldador",
            "imcraftprof:careta_soldar", "imcraftprof:careta_esmerilar"};
    private static final String[] AIRE = {"imcraftprof:respirador", "imcraftprof:cubrebocas"};

    public static List<RiesgoRule> riesgosPorDefecto() {
        List<RiesgoRule> out = new ArrayList<>();
        RiesgoRule r;
        r = riesgo("Herrería: hierro y acero", "mineria", List.of("ojos", "manos"),
                "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:iron_hoe",
                "minecraft:iron_sword", "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings",
                "minecraft:iron_boots", "minecraft:anvil", "minecraft:iron_bars", "minecraft:iron_door", "minecraft:chain",
                "minecraft:bucket", "minecraft:shears", "mcore:steel_*");
        r.danos.add(dano("manos", 0.15, 1, "imcraftprof:guantes_cuero"));
        r.danos.add(dano("ojos", 0.08, 1, VISTA));
        r.danos.add(dano("piel", 0.06, 1, "imcraftprof:mandil_cuero"));
        r.danos.add(dano("pulmones", 0.05, 1, AIRE));
        out.add(r);
        r = riesgo("Herrería: diamante, netherita y titanio", "mineria", List.of("ojos", "manos", "nervios"),
                "minecraft:diamond_*", "minecraft:netherite_*", "mcore:titanium_*");
        r.danos.add(dano("manos", 0.20, 2, "imcraftprof:guantes_cuero"));
        r.danos.add(dano("ojos", 0.12, 1, VISTA));
        r.danos.add(dano("piel", 0.08, 1, "imcraftprof:mandil_cuero"));
        r.danos.add(dano("pulmones", 0.06, 1, AIRE));
        out.add(r);
        r = riesgo("Explosivos", "", List.of("manos", "dedos", "nervios", "ojos"),
                "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge", "minecraft:end_crystal", "minecraft:firework_rocket");
        r.danos.add(dano("oidos", 0.20, 2, "imcraftprof:orejeras"));
        r.danos.add(dano("ojos", 0.10, 1, VISTA));
        r.danos.add(dano("manos", 0.10, 1, "imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo"));
        r.danos.add(dano("intoxicacion", 0.06, 1, "imcraftprof:respirador"));
        r.danos.add(dano("cabeza", 0.03, 2));
        out.add(r);
        r = riesgo("Electrónica y soldadura de estaño", "", List.of("ojos", "nervios"),
                "minecraft:repeater", "minecraft:comparator", "minecraft:piston", "minecraft:sticky_piston",
                "minecraft:observer", "minecraft:daylight_detector", "minecraft:redstone_lamp", "minecraft:dispenser",
                "minecraft:dropper", "minecraft:hopper", "minecraft:redstone_torch", "minecraft:target");
        r.danos.add(dano("ojos", 0.06, 1, VISTA));
        r.danos.add(dano("nervios", 0.06, 1, "imcraftprof:respirador"));
        r.danos.add(dano("manos", 0.05, 1, "imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo"));
        out.add(r);
        r = riesgo("Cocina", "cocina", List.of("intoxicacion", "infeccion"),
                "minecraft:cake", "minecraft:pumpkin_pie", "minecraft:cookie", "minecraft:golden_carrot",
                "minecraft:golden_apple", "minecraft:rabbit_stew", "minecraft:mushroom_stew", "minecraft:beetroot_soup",
                "minecraft:bread", "minecraft:cooked_*", "minecraft:baked_potato", "minecraft:dried_kelp");
        r.danos.add(dano("manos", 0.08, 1, "imcraftprof:manopla", "imcraftprof:guantes_cuero"));
        r.danos.add(dano("piel", 0.04, 1, "imcraftprof:delantal_cocina", "imcraftprof:mandil_cuero"));
        r.danos.add(dano("dedos", 0.03, 1, "imcraftprof:guantes_cuero"));
        out.add(r);
        r = riesgo("Ballestas, arcos y flechas", "punteria", List.of("dedos"),
                "minecraft:crossbow", "minecraft:bow", "minecraft:spectral_arrow", "minecraft:arrow");
        r.danos.add(dano("dedos", 0.06, 1, "imcraftprof:guantes_cuero"));
        r.danos.add(dano("ojos", 0.03, 1, "imcraftprof:gafas_seguridad", "imcraftprof:careta_esmerilar"));
        out.add(r);
        r = riesgo("Mecánica: vehículos, gasolina y piezas", "", List.of("manos", "dedos"),
                "minecraft:minecart", "minecraft:powered_rail", "minecraft:detector_rail", "minecraft:activator_rail",
                "vehicle_restored:*");
        r.danos.add(dano("intoxicacion", 0.08, 1, "imcraftprof:respirador"));
        r.danos.add(dano("piel", 0.08, 1, "imcraftprof:guantes_nitrilo"));
        r.danos.add(dano("dedos", 0.06, 1, "imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo"));
        r.danos.add(dano("espalda", 0.03, 1));
        out.add(r);
        r = riesgo("Medicina", "primeros_auxilios", List.of("infeccion", "nervios", "ojos"),
                "firstaid:*", "minecraft:potion", "minecraft:splash_potion", "minecraft:fermented_spider_eye");
        r.danos.add(dano("infeccion", 0.08, 1, "imcraftprof:guantes_latex"));
        r.danos.add(dano("infeccion", 0.04, 1, "imcraftprof:bata", "imcraftprof:cubrebocas"));
        r.danos.add(dano("intoxicacion", 0.05, 1, "imcraftprof:cubrebocas", "imcraftprof:respirador"));
        out.add(r);
        r = riesgo("Armas: mesas y piezas de TaCZ", "punteria", List.of("ojos", "dedos", "nervios"),
                "tacz:*");
        r.danos.add(dano("dedos", 0.06, 1, "imcraftprof:guantes_cuero"));
        r.danos.add(dano("ojos", 0.06, 1, VISTA));
        r.danos.add(dano("oidos", 0.03, 1, "imcraftprof:orejeras"));
        r.danos.add(dano("nervios", 0.03, 1, "imcraftprof:respirador"));
        out.add(r);
        r = riesgo("Carpintería", "tala", List.of(),
                "minecraft:*_door", "minecraft:*_trapdoor", "minecraft:*_fence", "minecraft:*_fence_gate",
                "minecraft:chest", "minecraft:barrel", "minecraft:crafting_table", "minecraft:*_sign", "minecraft:ladder");
        r.danos.add(dano("dedos", 0.03, 1, "imcraftprof:guantes_cuero"));
        r.danos.add(dano("ojos", 0.02, 1, "imcraftprof:gafas_seguridad", "imcraftprof:careta_esmerilar"));
        out.add(r);
        r = riesgo("Fundir metales (horno)", "mineria", List.of(),
                "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:copper_ingot", "minecraft:netherite_scrap");
        r.danos.add(dano("pulmones", 0.04, 1, AIRE));
        r.danos.add(dano("manos", 0.04, 1, "imcraftprof:guantes_cuero", "imcraftprof:manopla"));
        out.add(r);
        r = riesgo("Costura (ropa del mod)", "costura", List.of("dedos", "ojos"),
                "imcraftprof:ropa_*");
        r.danos.add(dano("dedos", 0.08, 1, "imcraftprof:dedal"));
        out.add(r);
        return out;
    }

    private static RiesgoRule riesgo(String nombre, String habilidad, List<String> impide, String... objetos) {
        RiesgoRule r = new RiesgoRule();
        r.nombre = nombre;
        r.habilidad = habilidad;
        r.impide_severo.addAll(impide);
        r.objetos.addAll(List.of(objetos));
        return r;
    }

    private static Dano dano(String tipo, double prob, int puntos, String... proteccion) {
        Dano d = new Dano();
        d.tipo = tipo;
        d.probabilidad = prob;
        d.puntos = puntos;
        d.proteccion.addAll(List.of(proteccion));
        return d;
    }

    private static void know(Map<String, Kit> p, String profession, String... magazines) {
        Kit k = p.get(profession);
        if (k != null) k.revistas.addAll(List.of(magazines));
    }

    /** Refuerzos de autos: revista «Reforzando tu nave» o la habilidad. */
    private static List<RecipeRule> reglasRefuerzos() {
        return List.of(
                rule("Refuerzos de madera para autos", "refuerzos_1", "carpinteria", 3, "imcraftprof:ventanas_madera",
                        "imcraftprof:costados_madera", "imcraftprof:defensa_vigas", "imcraftprof:estacas"),
                rule("Refuerzos de lámina para autos", "refuerzos_1", "mecanica", 3, "imcraftprof:ventanas_lamina",
                        "imcraftprof:costados_lamina", "imcraftprof:defensa_lamina", "imcraftprof:varillas_oxidadas"),
                rule("Refuerzos de acero para autos", "refuerzos_2", "mecanica", 6, "imcraftprof:reja_ventanas",
                        "imcraftprof:placas_acero", "imcraftprof:defensa_tubo", "imcraftprof:puas_acero", "imcraftprof:pala_v"));
    }

    private static RecipeRule rule(String name, String magazine, String skill, int level, String... items) {
        RecipeRule r = new RecipeRule();
        r.nombre = name;
        r.revista = magazine;
        r.habilidad = skill;
        r.nivel = level;
        r.objetos.addAll(List.of(items));
        return r;
    }

    private KitConfig() {}
}
