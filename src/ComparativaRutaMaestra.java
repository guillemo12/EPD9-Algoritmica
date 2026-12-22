/**
 * Métodos exclusivamente experimentales para comparar {@link RutaMaestra} frente
 * a backtracking sin poda y heurísticas voraces (lados {@code N = 2, 3, 4}).
 *
 * @see #resolverBacktrackingSinPoda(int[][], long[], long[])
 * @see #resolverVorazDerechaAbajo(int[][], long[])
 * @see #resolverVorazLocal(int[][], long[])
 * @see #resolverVorazLocal(int[][], long[], long[])
 * @see #extraerSubmapa(int[][], int)
 * @see #ejecutarYComparar(int[][], int[], int[][])
 */
public final class ComparativaRutaMaestra {

    /** Límite máximo de {@code N} en backtracking sin poda para evitar explosión combinatoria. */
    public static final int LIMITE_N_SIN_PODA = 4;

    /** Iteraciones de calentamiento de la JVM indicadas en la EPD 9. */
    private static final int CALENTAMIENTO_JVM = 3;
    /** Vueltas cronometradas para calcular el mínimo y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /** Acumulador volátil para evitar que el JIT descarte las llamadas cronometradas. */
    private static volatile long sumideroBenchmark;

    /** Constructor privado para impedir la instanciación de esta clase de utilidades. */
    private ComparativaRutaMaestra() {
    }

    /**
     * Ejecuta el Problema 1 mostrando por consola únicamente la solución elegida
     * ({@link RutaMaestra#resolver}) y devuelve las filas CSV comparando
     * {@code Hibrido_BT_Poda}, {@code BT_Sin_Poda} y {@code Voraz_Local} sobre
     * submapas de lados {@code 2, 3 y 4} (hasta {@link #LIMITE_N_SIN_PODA}).
     *
     * @param mapa     matriz cuadrada {@code N x N} cargada desde {@code datos/mapa.csv}.
     * @param alimento coordenada {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras  coordenadas {@code int[m][2]} de las cámaras, o {@code null}.
     * @return filas CSV listas para incluir en {@code datos/comparacion.csv}.
     * @throws IllegalArgumentException si {@code mapa} no es válido.
     * @throws IllegalStateException    si alguna ruta incumple las invariantes o discrepan los costes.
     */
    public static String[] ejecutarYComparar(int[][] mapa, int[] alimento, int[][] camaras) {
        RutaMaestra.validarMapa(mapa);
        int n = mapa.length;

        // 1. Solución elegida (Híbrido: Voraz + BT con poda) — única salida por consola.
        long[] costeCon = new long[1];
        long[] metCon = new long[1];
        int[][] rutaCon = RutaMaestra.resolver(mapa, costeCon, metCon);
        if (!RutaMaestra.verificarRuta(mapa, rutaCon, costeCon[0])) {
            throw new IllegalStateException(
                    "La ruta devuelta por RutaMaestra.resolver no supera verificarRuta.");
        }

        VisualizadorMapa.mostrarResultado(
                "Problema 1 - La Ruta Maestra de Twilight (Hibrido: Voraz + BT con poda)",
                mapa, rutaCon, costeCon[0], alimento, camaras, metCon[0], 1L);

        // 2. Comparativa silenciosa en submapas de lados 2, 3 y 4 (o 1 si N == 1).
        int tamIni = (n == 1) ? 1 : 2;
        int maxTam = Math.min(n, LIMITE_N_SIN_PODA);
        int numTams = maxTam - tamIni + 1;
        int filasExtra = (n > LIMITE_N_SIN_PODA) ? 2 : 0;
        String[] filasCSV = new String[numTams * 3 + filasExtra];
        int idx = 0;

        for (int tam = tamIni; tam <= maxTam; tam++) {
            int[][] subMapa = extraerSubmapa(mapa, tam);

            long[] cCon = new long[1];
            long[] mCon = new long[1];
            int[][] rCon = RutaMaestra.resolver(subMapa, cCon, mCon);

            long[] cSin = new long[1];
            long[] mSin = new long[2];
            int[][] rSin = resolverBacktrackingSinPoda(subMapa, cSin, mSin);

            long[] cVor = new long[1];
            long[] mVor = new long[1];
            int[][] rVor = resolverVorazLocal(subMapa, cVor, mVor);

            // Verificación previa a las mediciones.
            if (!RutaMaestra.verificarRuta(subMapa, rCon, cCon[0])) {
                throw new IllegalStateException("Ruta invalida en P1 N=" + tam + " con poda.");
            }
            if (!RutaMaestra.verificarRuta(subMapa, rSin, cSin[0])) {
                throw new IllegalStateException("Ruta invalida en P1 N=" + tam + " sin poda.");
            }
            if (cSin[0] != cCon[0]) {
                throw new IllegalStateException("Discrepancia en P1 para N=" + tam
                        + ": " + cSin[0] + " != " + cCon[0]);
            }
            if (rVor != null && !RutaMaestra.verificarRuta(subMapa, rVor, cVor[0])) {
                throw new IllegalStateException("Ruta invalida en P1 N=" + tam + " voraz local.");
            }
            if (rVor == null && cVor[0] != -1L) {
                throw new IllegalStateException("Estado inconsistente en P1 N=" + tam
                        + " voraz local: ruta nula con coste " + cVor[0]);
            }

            long[] tCon = medirTiempos(subMapa, 1);
            long[] tSin = medirTiempos(subMapa, 0);
            long[] tVor = medirTiempos(subMapa, 2);

            String inst = "mapa_" + tam + "x" + tam;
            long solVor = (rVor != null) ? 1L : 0L;

            filasCSV[idx++] = filaCSV(inst, tam, "Hibrido_BT_Poda", cCon[0], 1L, mCon[0], "N/A", tCon);
            filasCSV[idx++] = filaCSV(inst, tam, "BT_Sin_Poda", cSin[0], mSin[1], mSin[0], "0", tSin);
            filasCSV[idx++] = filaCSV(inst, tam, "Voraz_Local", cVor[0], solVor, mVor[0], "0", tVor);
        }

        // Si el mapa oficial supera LIMITE_N_SIN_PODA, registra el elegido y el voraz local.
        if (n > LIMITE_N_SIN_PODA) {
            long[] cVorOficial = new long[1];
            long[] mVorOficial = new long[1];
            int[][] rVorOficial = resolverVorazLocal(mapa, cVorOficial, mVorOficial);
            if (rVorOficial != null && !RutaMaestra.verificarRuta(mapa, rVorOficial, cVorOficial[0])) {
                throw new IllegalStateException("Ruta invalida en P1 oficial voraz local.");
            }
            if (rVorOficial == null && cVorOficial[0] != -1L) {
                throw new IllegalStateException("Estado inconsistente en P1 oficial voraz local: coste "
                        + cVorOficial[0]);
            }

            long[] tOficial = medirTiempos(mapa, 1);
            long[] tVorOficial = medirTiempos(mapa, 2);
            String instOficial = "mapa_" + n + "x" + n;
            long solVorOficial = (rVorOficial != null) ? 1L : 0L;

            filasCSV[idx++] = filaCSV(instOficial, n, "Hibrido_BT_Poda",
                    costeCon[0], 1L, metCon[0], "N/A", tOficial);
            filasCSV[idx] = filaCSV(instOficial, n, "Voraz_Local",
                    cVorOficial[0], solVorOficial, mVorOficial[0], "0", tVorOficial);
        }

        return filasCSV;
    }

    /**
     * Backtracking recursivo exhaustivo sin poda (referencia experimental).
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} donde se devuelve el coste mínimo.
     * @param metricas array opcional ({@code null} al cronometrar): {@code [0]} nodos
     *                 explorados y {@code [1]} caminos simples completos.
     * @return matriz {@code int[k][2]} con una ruta simple óptima.
     * @throws IllegalArgumentException si los parámetros no son válidos o
     *                                  {@code N > LIMITE_N_SIN_PODA}.
     */
    public static int[][] resolverBacktrackingSinPoda(int[][] mapa, long[] costeOut, long[] metricas) {
        RutaMaestra.validarMapa(mapa);
        RutaMaestra.validarSalidaCoste(costeOut);

        int n = mapa.length;
        if (n > LIMITE_N_SIN_PODA) {
            throw new IllegalArgumentException("Backtracking sin poda limitado a N <= "
                    + LIMITE_N_SIN_PODA + " para evitar explosión combinatoria.");
        }
        if (metricas != null) {
            for (int i = 0; i < metricas.length; i++) {
                metricas[i] = 0L;
            }
        }

        int maxCeldas = n * n;
        boolean[][] visitado = new boolean[n][n];
        int[] rutaActF = new int[maxCeldas];
        int[] rutaActC = new int[maxCeldas];
        int[] mejorF = new int[maxCeldas];
        int[] mejorC = new int[maxCeldas];
        int[] mejorLen = {0};
        long[] mejorCoste = {Long.MAX_VALUE};

        btSinPoda(mapa, visitado, 0, 0, mapa[0][0], 0,
                rutaActF, rutaActC, mejorF, mejorC, mejorLen, mejorCoste, metricas);

        costeOut[0] = mejorCoste[0];
        return RutaMaestra.empaquetarRuta(mejorF, mejorC, mejorLen[0]);
    }

    /**
     * Evalúa de forma aislada la heurística voraz Derecha/Abajo (Fase 1 de {@link RutaMaestra}).
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} donde se devuelve el coste obtenido.
     * @return matriz {@code int[2N-1][2]} con la ruta voraz generada.
     * @throws IllegalArgumentException si {@code mapa} o {@code costeOut} no son válidos.
     */
    public static int[][] resolverVorazDerechaAbajo(int[][] mapa, long[] costeOut) {
        RutaMaestra.validarMapa(mapa);
        RutaMaestra.validarSalidaCoste(costeOut);
        return RutaMaestra.calcularRutaInicialDerechaAbajo(mapa, costeOut);
    }

    /**
     * Heurística voraz local en 4 direcciones sin registro de métricas.
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} donde se devuelve el coste, o {@code -1L} si se atasca.
     * @return ruta {@code int[k][2]} encontrada, o {@code null} si queda encerrada.
     * @throws IllegalArgumentException si {@code mapa} o {@code costeOut} no son válidos.
     */
    public static int[][] resolverVorazLocal(int[][] mapa, long[] costeOut) {
        return resolverVorazLocal(mapa, costeOut, null);
    }

    /**
     * Heurística voraz local en 4 direcciones: avanza siempre al vecino no visitado
     * de menor intensidad (puede quedar atrapada sin alcanzar el destino).
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} donde se devuelve el coste, o {@code -1L} si se atasca.
     * @param metricas array opcional ({@code null} al cronometrar): {@code [0]} guarda
     *                 el número de celdas/estados visitados (incluida la raíz {@code (0,0)}).
     * @return ruta {@code int[k][2]} encontrada, o {@code null} si queda encerrada.
     * @throws IllegalArgumentException si {@code mapa} o {@code costeOut} no son válidos.
     */
    public static int[][] resolverVorazLocal(int[][] mapa, long[] costeOut, long[] metricas) {
        RutaMaestra.validarMapa(mapa);
        RutaMaestra.validarSalidaCoste(costeOut);

        if (metricas != null) {
            for (int i = 0; i < metricas.length; i++) {
                metricas[i] = 0L;
            }
            if (metricas.length >= 1) {
                metricas[0] = 1L; // Cuenta el estado raíz (0,0).
            }
        }

        int n = mapa.length;
        if (n == 1) {
            costeOut[0] = mapa[0][0];
            return new int[][]{{0, 0}};
        }

        boolean[][] visitado = new boolean[n][n];
        int[] rutaF = new int[n * n];
        int[] rutaC = new int[n * n];
        int f = 0;
        int c = 0;
        int len = 1;
        long coste = mapa[0][0];
        visitado[0][0] = true;
        rutaF[0] = 0;
        rutaC[0] = 0;

        while (f != n - 1 || c != n - 1) {
            int mejorF = -1;
            int mejorC = -1;
            int mejorVal = 0;

            for (int k = 0; k < 4; k++) {
                int nf = f + RutaMaestra.DF[k];
                int nc = c + RutaMaestra.DC[k];
                if (nf >= 0 && nf < n && nc >= 0 && nc < n && !visitado[nf][nc]) {
                    // Comprueba mejorF == -1 para no fallar si los vecinos valen Integer.MAX_VALUE.
                    if (mejorF == -1 || mapa[nf][nc] < mejorVal) {
                        mejorVal = mapa[nf][nc];
                        mejorF = nf;
                        mejorC = nc;
                    }
                }
            }
            if (mejorF == -1) {
                costeOut[0] = -1L;
                return null;
            }
            f = mejorF;
            c = mejorC;
            visitado[f][c] = true;
            rutaF[len] = f;
            rutaC[len] = c;
            len++;
            if (metricas != null && metricas.length >= 1) {
                metricas[0]++;
            }
            coste += mejorVal;
        }

        costeOut[0] = coste;
        return RutaMaestra.empaquetarRuta(rutaF, rutaC, len);
    }

    /**
     * Extrae una copia independiente de la submatriz superior izquierda {@code k x k}
     * para pruebas de escalabilidad.
     *
     * @param mapa matriz cuadrada {@code N x N} origen.
     * @param k    lado del submapa deseado ({@code 1 <= k <= N}).
     * @return nueva matriz {@code int[k][k]} copiada desde {@code mapa}.
     * @throws IllegalArgumentException si {@code mapa} no es válido o {@code k} está fuera de rango.
     */
    public static int[][] extraerSubmapa(int[][] mapa, int k) {
        RutaMaestra.validarMapa(mapa);
        if (k < 1 || k > mapa.length) {
            throw new IllegalArgumentException("Tamaño de submapa fuera de rango: " + k);
        }
        int[][] sub = new int[k][k];
        for (int i = 0; i < k; i++) {
            System.arraycopy(mapa[i], 0, sub[i], 0, k);
        }
        return sub;
    }

    /**
     * Calienta la JVM 3 iteraciones y cronometra 20 vueltas en nanosegundos sin contadores.
     *
     * @param mapa matriz cuadrada {@code N x N} a evaluar.
     * @param tipo {@code 0} = BT sin poda, {@code 1} = Híbrido BT con poda ({@link RutaMaestra}),
     *             {@code 2} = Voraz local en 4 direcciones.
     * @return array {@code {tiempoMinNs, tiempoMediaNs}}.
     */
    private static long[] medirTiempos(int[][] mapa, int tipo) {
        long[] costeTmp = new long[1];
        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            int[][] r = ejecutarTipo(mapa, costeTmp, tipo);
            sumideroBenchmark += costeTmp[0] + (r != null ? r.length : 0);
        }

        long mejor = Long.MAX_VALUE;
        long suma = 0L;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long t0 = System.nanoTime();
            int[][] r = ejecutarTipo(mapa, costeTmp, tipo);
            long dt = System.nanoTime() - t0;
            sumideroBenchmark += costeTmp[0] + (r != null ? r.length : 0);
            suma += dt;
            if (dt < mejor) {
                mejor = dt;
            }
        }
        long media = Math.round((double) suma / VUELTAS_MEDICION);
        return new long[]{mejor, media};
    }

    /**
     * Ejecuta la estrategia indicada por su código numérico sin registro de métricas.
     *
     * @param mapa     matriz cuadrada {@code N x N} de intensidades.
     * @param costeOut array {@code long[1]} de salida para el coste.
     * @param tipo     {@code 0} = BT sin poda, {@code 1} = Híbrido BT con poda,
     *                 {@code 2} = Voraz local en 4 direcciones.
     * @return ruta devuelta por la estrategia ejecutada, o {@code null} si el voraz local se atasca.
     */
    private static int[][] ejecutarTipo(int[][] mapa, long[] costeOut, int tipo) {
        if (tipo == 0) {
            return resolverBacktrackingSinPoda(mapa, costeOut, null);
        }
        if (tipo == 1) {
            return RutaMaestra.resolver(mapa, costeOut, null);
        }
        return resolverVorazLocal(mapa, costeOut, null);
    }

    /**
     * Formatea una fila CSV para el Problema 1 respetando la cabecera unificada de {@code Main}.
     *
     * @param inst         nombre de la instancia (p. ej. {@code mapa_4x4}).
     * @param n            lado {@code N} del mapa.
     * @param alg          nombre de la estrategia.
     * @param coste        coste obtenido ({@code -1} si el voraz local no alcanza el destino).
     * @param soluciones   número de caminos evaluados o soluciones devueltas ({@code 0} si falla).
     * @param estados      nodos/estados explorados.
     * @param ramasPodadas ramas podadas ({@code "0"} sin poda/voraz o {@code "N/A"} si no se exporta).
     * @param t            array {@code {tiempoMinNs, tiempoMediaNs}}.
     * @return línea formateada para {@code datos/comparacion.csv}.
     */
    private static String filaCSV(String inst, int n, String alg, long coste,
                                  long soluciones, long estados, String ramasPodadas, long[] t) {
        return "P1," + inst + "," + n + "," + alg + "," + coste + "," + soluciones + ","
                + estados + "," + ramasPodadas + "," + t[0] + "," + t[1];
    }

    /**
     * Paso recursivo del backtracking exhaustivo sin poda.
     *
     * @param mapa       matriz cuadrada {@code N x N} de intensidades.
     * @param visitado   casillas ocupadas en la rama actual.
     * @param f          fila actual.
     * @param c          columna actual.
     * @param coste      coste acumulado hasta {@code (f, c)} incluida.
     * @param prof       profundidad actual (índice en {@code rutaActF}/{@code rutaActC}).
     * @param rutaActF   filas del camino en construcción.
     * @param rutaActC   columnas del camino en construcción.
     * @param mejorF     filas de la mejor ruta encontrada.
     * @param mejorC     columnas de la mejor ruta encontrada.
     * @param mejorLen   array de longitud 1 con el tamaño de la mejor ruta.
     * @param mejorCoste array de longitud 1 con el menor coste encontrado.
     * @param metricas   array opcional ({@code [0]} nodos, {@code [1]} caminos completos).
     */
    private static void btSinPoda(int[][] mapa, boolean[][] visitado, int f, int c, long coste, int prof,
                                  int[] rutaActF, int[] rutaActC, int[] mejorF, int[] mejorC,
                                  int[] mejorLen, long[] mejorCoste, long[] metricas) {
        int n = mapa.length;
        if (metricas != null && metricas.length >= 1) {
            metricas[0]++;
        }
        rutaActF[prof] = f;
        rutaActC[prof] = c;

        if (f == n - 1 && c == n - 1) {
            if (metricas != null && metricas.length >= 2) {
                metricas[1]++;
            }
            if (coste < mejorCoste[0]) {
                mejorCoste[0] = coste;
                System.arraycopy(rutaActF, 0, mejorF, 0, prof + 1);
                System.arraycopy(rutaActC, 0, mejorC, 0, prof + 1);
                mejorLen[0] = prof + 1;
            }
            return;
        }

        visitado[f][c] = true;
        for (int k = 0; k < 4; k++) {
            int nf = f + RutaMaestra.DF[k];
            int nc = c + RutaMaestra.DC[k];
            if (nf >= 0 && nf < n && nc >= 0 && nc < n && !visitado[nf][nc]) {
                btSinPoda(mapa, visitado, nf, nc, coste + mapa[nf][nc], prof + 1,
                        rutaActF, rutaActC, mejorF, mejorC, mejorLen, mejorCoste, metricas);
            }
        }
        visitado[f][c] = false;
    }
}
