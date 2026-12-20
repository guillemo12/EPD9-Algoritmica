/**
 * Métodos exclusivamente experimentales para comparar {@link RutaMaestra} frente
 * a backtracking sin poda y heurísticas voraces (lados {@code N = 2, 3, 4}).
 *
 * @see #resolverBacktrackingSinPoda(int[][], long[], long[])
 * @see #resolverVorazDerechaAbajo(int[][], long[])
 * @see #resolverVorazLocal(int[][], long[])
 * @see #extraerSubmapa(int[][], int)
 */
public final class ComparativaRutaMaestra {

    /** Límite máximo de {@code N} en backtracking sin poda para evitar explosión combinatoria. */
    public static final int LIMITE_N_SIN_PODA = 4;

    /** Constructor privado para impedir la instanciación de esta clase de utilidades. */
    private ComparativaRutaMaestra() {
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
     * Heurística voraz local en 4 direcciones: avanza siempre al vecino no visitado
     * de menor intensidad (puede quedar atrapada sin alcanzar el destino).
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} donde se devuelve el coste, o {@code -1L} si se atasca.
     * @return ruta {@code int[k][2]} encontrada, o {@code null} si queda encerrada.
     * @throws IllegalArgumentException si {@code mapa} o {@code costeOut} no son válidos.
     */
    public static int[][] resolverVorazLocal(int[][] mapa, long[] costeOut) {
        RutaMaestra.validarMapa(mapa);
        RutaMaestra.validarSalidaCoste(costeOut);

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
