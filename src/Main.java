import java.io.IOException;

/**
 * Punto de entrada unico del proyecto (EPD 9: Operacion Strix).
 * <p>
 * Carga los datos de referencia desde la carpeta {@code datos/} con rutas relativas,
 * ejecuta los 4 problemas de la práctica (P1 Ruta Maestra, P2 Corredores Vigilados,
 * P3 Colonia Suprema y P4 Reina Hormiga) mostrando las visualizaciones pedidas por el
 * enunciado, y guarda la comparativa experimental unificada en {@code datos/comparacion.csv}.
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

    /** Iteraciones obligatorias de calentamiento de la JVM antes de cronometrar. */
    private static final int ITER_CALENTAMIENTO = 3;
    /** Iteraciones medidas para calcular el tiempo minimo y medio. */
    private static final int ITER_MEDICION = 20;

    /** Acumulador volatil para evitar que el JIT descarte las llamadas cronometradas. */
    private static volatile long sumideroBenchmark;

    /**
     * Ejecuta con un unico Run los problemas implementados y genera {@code datos/comparacion.csv}.
     *
     * @param args argumentos de entrada (no se usan; las rutas son relativas en {@code datos/}).
     */
    public static void main(String[] args) {
        try {
            // 1. Cargar los datos de referencia desde datos/
            int[][] mapa = GestorCSV.leerMapaCuadrado(RUTA_MAPA);
            int n = mapa.length;
            int[] alimento = GestorCSV.leerCoordenadaUnica(RUTA_ALIMENTO, n);
            int[][] camaras = GestorCSV.leerCamaras(RUTA_CAMARAS, n);

            // 2. Ejecutar Problema 1 (La Ruta Maestra de Twilight - solucion elegida)
            String[] filasP1 = ejecutarProblema1(mapa, alimento, camaras);

            // 3. Ejecutar Problema 2 (Los Corredores Vigilados por Anya)
            String[] filasP2 = CorredoresVigilados.ejecutarYComparar(mapa, alimento, camaras);

            // 4. Ejecutar Problema 3 (La Colonia Suprema - Subset Sum)
            String[] filasP3 = ColoniaSuprema.ejecutarYComparar(mapa, alimento, camaras);

            // 5. Ejecutar Problema 4 (El Recorrido de la Reina Hormiga - TSP)
            String[] filasP4 = ReinaHormiga.ejecutarYComparar(mapa, alimento, camaras);

            // 6. Unificar todas las comparaciones en datos/comparacion.csv
            String[] todasLasFilas = unirFilasCSV(filasP1, filasP2, filasP3, filasP4);
            GestorCSV.escribirLineasCSV(RUTA_COMPARACION, todasLasFilas);

            System.out.println("Comparativa experimental guardada en: " + RUTA_COMPARACION);

        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("Error al ejecutar el proyecto: " + e.getMessage());
        }
    }

    /**
     * Resuelve, verifica, visualiza y cronometra el Problema 1 con la estrategia
     * elegida ({@link RutaMaestra#resolver}) sobre el mapa cargado.
     *
     * @param mapa     matriz cuadrada {@code N x N} cargada desde {@code datos/mapa.csv}.
     * @param alimento coordenada {@code {fila, columna}} del alimento.
     * @param camaras  coordenadas {@code int[m][2]} de las camaras.
     * @return array {@code String[1]} con la fila CSV del Problema 1.
     * @throws IllegalStateException si la ruta obtenida no supera las invariantes.
     */
    private static String[] ejecutarProblema1(int[][] mapa, int[] alimento, int[][] camaras) {
        int n = mapa.length;
        long[] costeOut = new long[1];
        long[] metricas = new long[1];

        // 1. Resolucion con conteo de nodos y verificacion previa a la medicion
        int[][] rutaOpt = RutaMaestra.resolver(mapa, costeOut, metricas);
        long costeOptimo = costeOut[0];
        if (!RutaMaestra.verificarRuta(mapa, rutaOpt, costeOptimo)) {
            throw new IllegalStateException(
                    "La ruta devuelta por RutaMaestra.resolver no supera verificarRuta.");
        }

        // 2. Visualizacion por consola
        VisualizadorMapa.mostrarResultado(
                "Problema 1 - La Ruta Maestra de Twilight (Hibrido: Voraz + BT con poda)",
                mapa, rutaOpt, costeOptimo, alimento, camaras, metricas[0], 1L);

        // 3. Calentamiento JVM (3 iteraciones) y medicion limpia (metricas = null)
        long[] costeTmp = new long[1];
        for (int w = 0; w < ITER_CALENTAMIENTO; w++) {
            int[][] r = RutaMaestra.resolver(mapa, costeTmp, null);
            sumideroBenchmark += costeTmp[0] + r.length;
        }

        long minNs = Long.MAX_VALUE;
        long sumaNs = 0L;
        for (int rep = 0; rep < ITER_MEDICION; rep++) {
            long inicio = System.nanoTime();
            int[][] r = RutaMaestra.resolver(mapa, costeTmp, null);
            long duracion = System.nanoTime() - inicio;
            sumideroBenchmark += costeTmp[0] + r.length;
            if (duracion < minNs) {
                minNs = duracion;
            }
            sumaNs += duracion;
        }
        long mediaNs = Math.round((double) sumaNs / ITER_MEDICION);

        // RutaMaestra solo exporta nodos explorados en metricas[0]; ramas_podadas queda en N/A.
        String fila = "P1,mapa_" + n + "x" + n + "," + n + ",Hibrido_BT_Poda,"
                + costeOptimo + ",1," + metricas[0] + ",N/A," + minNs + "," + mediaNs;
        return new String[]{fila};
    }

    /**
     * Une en un unico array de lineas la cabecera CSV y las filas de comparativa de P1, P2, P3 y P4.
     *
     * @param filasP1 filas generadas por el Problema 1.
     * @param filasP2 filas generadas por el Problema 2.
     * @param filasP3 filas generadas por el Problema 3.
     * @param filasP4 filas generadas por el Problema 4.
     * @return array completo listo para escribir en {@code datos/comparacion.csv}.
     */
    private static String[] unirFilasCSV(String[] filasP1, String[] filasP2,
                                         String[] filasP3, String[] filasP4) {
        int lenP1 = (filasP1 != null) ? filasP1.length : 0;
        int lenP2 = (filasP2 != null) ? filasP2.length : 0;
        int lenP3 = (filasP3 != null) ? filasP3.length : 0;
        int lenP4 = (filasP4 != null) ? filasP4.length : 0;

        String[] resultado = new String[1 + lenP1 + lenP2 + lenP3 + lenP4];
        resultado[0] = "problema,instancia,lado_N,algoritmo,coste_o_M,soluciones,estados_explorados,"
                + "ramas_podadas,tiempo_min_ns,tiempo_media_ns";

        int pos = 1;
        for (int i = 0; i < lenP1; i++) {
            resultado[pos++] = filasP1[i];
        }
        for (int i = 0; i < lenP2; i++) {
            resultado[pos++] = filasP2[i];
        }
        for (int i = 0; i < lenP3; i++) {
            resultado[pos++] = filasP3[i];
        }
        for (int i = 0; i < lenP4; i++) {
            resultado[pos++] = filasP4[i];
        }
        return resultado;
    }
}
