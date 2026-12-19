import java.io.IOException;

/**
 * Punto de entrada unico del proyecto (EPD 9: Operacion Strix).
 *
 * Carga los datos de referencia desde la carpeta datos/ con rutas relativas,
 * ejecuta los Problemas 2 y 3 mostrando las visualizaciones pedidas por el enunciado
 * y guarda la comparativa experimental unificada en datos/comparacion.csv.
 */
public class Main {

    /** Ruta relativa del mapa oficial 4x4. */
    private static final String RUTA_MAPA = "datos/mapa.csv";
    /** Ruta relativa de la coordenada del alimento. */
    private static final String RUTA_ALIMENTO = "datos/alimento.csv";
    /** Ruta relativa de las coordenadas de las camaras. */
    private static final String RUTA_CAMARAS = "datos/camaras.csv";
    /** Ruta relativa del fichero unificado de comparaciones. */
    private static final String RUTA_COMPARACION = "datos/comparacion.csv";

    /**
     * Ejecuta con un unico Run los problemas implementados y genera datos/comparacion.csv.
     *
     * @param args argumentos de entrada (no se usan; las rutas son relativas en datos/)
     */
    public static void main(String[] args) {
        try {
            // 1. Cargar los datos de referencia desde datos/
            int[][] mapa = GestorCSV.leerMapaCuadrado(RUTA_MAPA);
            int n = mapa.length;
            int[] alimento = GestorCSV.leerCoordenadaUnica(RUTA_ALIMENTO, n);
            int[][] camaras = GestorCSV.leerCamaras(RUTA_CAMARAS, n);

            // 2. Ejecutar Problema 2 (Los Corredores Vigilados por Anya)
            String[] filasP2 = CorredoresVigilados.ejecutarYComparar(mapa, alimento, camaras);

            // 3. Ejecutar Problema 3 (La Colonia Suprema - Subset Sum)
            String[] filasP3 = ColoniaSuprema.ejecutarYComparar(mapa, alimento, camaras);

            // 4. Unificar todas las comparaciones en datos/comparacion.csv
            String[] todasLasFilas = unirFilasCSV(filasP2, filasP3);
            GestorCSV.escribirLineasCSV(RUTA_COMPARACION, todasLasFilas);

            System.out.println("Comparativa experimental guardada en: " + RUTA_COMPARACION);

        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error al ejecutar el proyecto: " + e.getMessage());
        }
    }

    /**
     * Une en un unico array de lineas la cabecera CSV y las filas de comparativa de P2 y P3.
     *
     * @param filasP2 filas generadas por el Problema 2
     * @param filasP3 filas generadas por el Problema 3
     * @return array completo listo para escribir en datos/comparacion.csv
     */
    private static String[] unirFilasCSV(String[] filasP2, String[] filasP3) {
        String[] resultado = new String[1 + filasP2.length + filasP3.length];
        resultado[0] = "problema,instancia,lado_N,algoritmo,coste_o_M,soluciones,estados_explorados,"
                + "ramas_podadas,tiempo_min_ns,tiempo_media_ns";

        int pos = 1;
        for (int i = 0; i < filasP2.length; i++) {
            resultado[pos++] = filasP2[i];
        }
        for (int i = 0; i < filasP3.length; i++) {
            resultado[pos++] = filasP3[i];
        }
        return resultado;
    }
}
