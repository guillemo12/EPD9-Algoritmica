/**
 * Solución del Problema 1: La Ruta Maestra de Twilight.
 * <p>
 * Algoritmo híbrido: cota inicial voraz (Abajo/Derecha) en {@code O(N)} seguida
 * de backtracking recursivo con poda por cota inferior Manhattan y ordenación
 * heurística de vecinos.
 *
 * @see #resolver(int[][], long[], long[])
 * @see #validarMapa(int[][])
 * @see #verificarRuta(int[][], int[][], long)
 */
public final class RutaMaestra {

    /** Índice del número de nodos/estados explorados en el array de métricas. */
    public static final int ESTADOS = 0;

    /** Índice del número de ramas podadas en el array de métricas. */
    public static final int PODAS = 1;

    /** Desplazamientos de fila para los 4 movimientos: Arriba, Abajo, Izquierda, Derecha. */
    static final int[] DF = {-1, 1, 0, 0};

    /** Desplazamientos de columna correspondientes a {@link #DF}. */
    static final int[] DC = {0, 0, -1, 1};

    /** Constructor privado para impedir la instanciación de esta clase de utilidades. */
    private RutaMaestra() {
    }

    /**
     * Encuentra una ruta simple de coste mínimo desde {@code (0,0)} hasta
     * {@code (N-1,N-1)} minimizando la suma de intensidades (origen y destino incluidos).
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} de al menos 1 posición para devolver el coste mínimo.
     * @param metricas array opcional ({@code null} al cronometrar); {@code metricas[ESTADOS]}
     *                 guarda los nodos/estados explorados y {@code metricas[PODAS]} (si
     *                 {@code length >= 2}) las ramas podadas.
     * @return matriz {@code int[k][2]} con la secuencia {@code {fila, columna}} óptima.
     * @throws IllegalArgumentException si {@code mapa} o {@code costeOut} no son válidos.
     */
    public static int[][] resolver(int[][] mapa, long[] costeOut, long[] metricas) {
        validarMapa(mapa);
        validarSalidaCoste(costeOut);

        int n = mapa.length;
        long[] nodosOut = null;
        if (metricas != null) {
            for (int i = 0; i < metricas.length; i++) {
                metricas[i] = 0L;
            }
            nodosOut = metricas;
        }

        // Caso base N = 1: inicio y destino coinciden en (0,0).
        if (n == 1) {
            if (nodosOut != null && nodosOut.length >= 1) {
                nodosOut[ESTADOS] = 1L;
            }
            costeOut[0] = mapa[0][0];
            return new int[][]{{0, 0}};
        }

        // Fase 1: Ruta voraz Abajo/Derecha.
        long[] mejorCoste = new long[1];
        int[][] inicial = calcularRutaInicialDerechaAbajo(mapa, mejorCoste);
        int maxCeldas = n * n;
        int[] mejorF = new int[maxCeldas];
        int[] mejorC = new int[maxCeldas];
        int[] mejorLen = {inicial.length};
        for (int i = 0; i < mejorLen[0]; i++) {
            mejorF[i] = inicial[i][0];
            mejorC[i] = inicial[i][1];
        }

        int minInterior = calcularMinimoInterior(mapa);
        int costeDestino = mapa[n - 1][n - 1];

        // Poda inmediata en la raíz si el mínimo teórico ya alcanza mejorCoste.
        if (calcularCotaInferior(mapa[0][0], 2 * (n - 1), minInterior, costeDestino) >= mejorCoste[0]) {
            if (nodosOut != null) {
                if (nodosOut.length >= 1) {
                    nodosOut[ESTADOS] = 1L;
                }
                if (nodosOut.length >= 2) {
                    nodosOut[PODAS] = 1L;
                }
            }
            costeOut[0] = mejorCoste[0];
            return empaquetarRuta(mejorF, mejorC, mejorLen[0]);
        }

        // Fase 2: Backtracking Recursivo.
        boolean[][] visitado = new boolean[n][n];
        int[] rutaF = new int[maxCeldas]; // Ruta Fila
        int[] rutaC = new int[maxCeldas];

        visitado[0][0] = true;
        rutaF[0] = 0;
        rutaC[0] = 0;

        btPoda(mapa, visitado, 0, 0, mapa[0][0], 0, minInterior, costeDestino,
                rutaF, rutaC, mejorF, mejorC, mejorLen, mejorCoste, nodosOut);

        costeOut[0] = mejorCoste[0];
        return empaquetarRuta(mejorF, mejorC, mejorLen[0]);
    }

    /**
     * Valida que el mapa no sea nulo, sea cuadrado ({@code N x N}, {@code N >= 1})
     * y contenga únicamente enteros no negativos.
     *
     * @param mapa matriz a validar.
     * @throws IllegalArgumentException si no es cuadrada, está vacía o tiene negativos.
     */
    public static void validarMapa(int[][] mapa) {
        if (mapa == null || mapa.length == 0) {
            throw new IllegalArgumentException("El mapa no puede ser nulo ni vacío.");
        }
        int n = mapa.length;
        for (int i = 0; i < n; i++) {
            if (mapa[i] == null || mapa[i].length != n) {
                throw new IllegalArgumentException("El mapa debe ser una matriz cuadrada N x N.");
            }
            for (int j = 0; j < n; j++) {
                if (mapa[i][j] < 0) {
                    throw new IllegalArgumentException("Intensidad negativa en (" + i + "," + j + "): " + mapa[i][j]);
                }
            }
        }
    }

    /**
     * Comprueba las invariantes de una ruta candidata: origen {@code (0,0)}, destino
     * {@code (N-1,N-1)}, coordenadas en rango, sin ciclos, pasos ortogonales y suma
     * exacta igual a {@code costeEsperado}.
     *
     * @param mapa          matriz cuadrada {@code N x N} de intensidades.
     * @param ruta          secuencia {@code {fila, columna}} a verificar.
     * @param costeEsperado coste total declarado por el algoritmo.
     * @return {@code true} si cumple todas las restricciones; {@code false} en otro caso.
     */
    public static boolean verificarRuta(int[][] mapa, int[][] ruta, long costeEsperado) {
        if (mapa == null || mapa.length == 0 || ruta == null || ruta.length == 0) {
            return false;
        }
        int n = mapa.length;
        int ult = ruta.length - 1;
        if (ruta[0] == null || ruta[0].length != 2 || ruta[0][0] != 0 || ruta[0][1] != 0) {
            return false;
        }
        if (ruta[ult] == null || ruta[ult].length != 2 || ruta[ult][0] != n - 1 || ruta[ult][1] != n - 1) {
            return false;
        }

        boolean[][] usada = new boolean[n][n];
        long suma = 0L;
        int prevF = -1;
        int prevC = -1;
        for (int i = 0; i < ruta.length; i++) {
            if (ruta[i] == null || ruta[i].length != 2) {
                return false;
            }
            int f = ruta[i][0];
            int c = ruta[i][1];
            if (f < 0 || f >= n || c < 0 || c >= n || usada[f][c]) {
                return false;
            }
            if (mapa[f] == null || mapa[f].length != n || mapa[f][c] < 0) {
                return false;
            }
            if (i > 0 && Math.abs(f - prevF) + Math.abs(c - prevC) != 1) {
                return false;
            }
            usada[f][c] = true;
            suma += mapa[f][c];
            prevF = f;
            prevC = c;
        }
        return suma == costeEsperado;
    }

    /**
     * Fase 1 del híbrido: genera una ruta simple moviéndose solo hacia abajo o derecha
     * (desempate hacia abajo). Visibilidad de paquete para reutilizar en
     * {@link ComparativaRutaMaestra}.
     *
     * @param mapa     matriz cuadrada {@code N x N} ya validada.
     * @param costeOut array {@code long[]} donde se almacena el coste en {@code costeOut[0]}.
     * @return matriz {@code int[2N-1][2]} con la ruta voraz generada.
     */
    static int[][] calcularRutaInicialDerechaAbajo(int[][] mapa, long[] costeOut) {
        int n = mapa.length;
        int len = 2 * n - 1;
        int[][] ruta = new int[len][2];
        int f = 0;
        int c = 0;
        long coste = mapa[0][0];
        ruta[0][0] = 0;
        ruta[0][1] = 0;

        for (int paso = 1; paso < len; paso++) {
            if (f + 1 < n && c + 1 < n) {
                if (mapa[f + 1][c] <= mapa[f][c + 1]) {
                    f++;
                } else {
                    c++;
                }
            } else if (f + 1 < n) {
                f++;
            } else {
                c++;
            }
            ruta[paso][0] = f;
            ruta[paso][1] = c;
            coste += mapa[f][c];
        }
        costeOut[0] = coste;
        return ruta;
    }

    /**
     * Empaqueta las primeras {@code len} coordenadas de los arrays paralelos
     * {@code filas} y {@code cols} en una matriz {@code int[len][2]}.
     * Visibilidad de paquete para reutilizar en {@link ComparativaRutaMaestra}.
     *
     * @param filas índices de fila de la ruta.
     * @param cols  índices de columna de la ruta.
     * @param len   número de celdas válidas a copiar.
     * @return matriz {@code int[len][2]} recortada al tamaño exacto de la ruta.
     */
    static int[][] empaquetarRuta(int[] filas, int[] cols, int len) {
        int[][] ruta = new int[len][2];
        for (int i = 0; i < len; i++) {
            ruta[i][0] = filas[i];
            ruta[i][1] = cols[i];
        }
        return ruta;
    }

    /**
     * Comprueba que el array de salida del coste exista y tenga al menos 1 posición.
     * Visibilidad de paquete para reutilizar en {@link ComparativaRutaMaestra}.
     *
     * @param costeOut array destinado a recibir el coste en el índice {@code 0}.
     * @throws IllegalArgumentException si {@code costeOut} es {@code null} o vacío.
     */
    static void validarSalidaCoste(long[] costeOut) {
        if (costeOut == null || costeOut.length < 1) {
            throw new IllegalArgumentException("Se requiere un array long[1] para devolver el coste.");
        }
    }

    /**
     * Paso recursivo del backtracking con poda por cota inferior Manhattan y
     * ordenación de vecinos candidatos en cada nivel.
     *
     * @param mapa         matriz cuadrada {@code N x N} de intensidades.
     * @param visitado     casillas ya ocupadas en el camino actual.
     * @param f            fila actual.
     * @param c            columna actual.
     * @param costeActual  coste acumulado hasta {@code (f, c)} incluida.
     * @param prof         índice actual dentro de {@code rutaF}/{@code rutaC}.
     * @param minInterior  intensidad mínima excluyendo origen y destino.
     * @param costeDestino intensidad de la celda destino {@code (N-1,N-1)}.
     * @param rutaF        filas del camino en construcción.
     * @param rutaC        columnas del camino en construcción.
     * @param mejorF       filas de la mejor ruta encontrada.
     * @param mejorC       columnas de la mejor ruta encontrada.
     * @param mejorLen     array de longitud 1 con la longitud de la mejor ruta.
     * @param mejorCoste   array de longitud 1 con el menor coste hallado.
     * @param nodosOut     contadores opcionales ({@code null} para omitir): {@code [ESTADOS]}
     *                     estados explorados sin contar ramas podadas y {@code [PODAS]} ramas podadas.
     */
    private static void btPoda(int[][] mapa, boolean[][] visitado, int f, int c, long costeActual,
                               int prof, int minInterior, int costeDestino,
                               int[] rutaF, int[] rutaC, int[] mejorF, int[] mejorC,
                               int[] mejorLen, long[] mejorCoste, long[] nodosOut) {
        int n = mapa.length;
        if (nodosOut != null && nodosOut.length >= 1) {
            nodosOut[ESTADOS]++;
        }

        // Arrays para ordenar vecinos.
        int[] vecF = new int[4];
        int[] vecC = new int[4];
        int numVec = ordenarVecinos(mapa, visitado, f, c, n, vecF, vecC);

        for (int i = 0; i < numVec; i++) {
            int nf = vecF[i];
            int nc = vecC[i];
            long nuevoCoste = costeActual + mapa[nf][nc];

            // Destino alcanzado: actualiza mejor solución sin realizar otra llamada recursiva.
            if (nf == n - 1 && nc == n - 1) {
                if (nodosOut != null && nodosOut.length >= 1) {
                    nodosOut[ESTADOS]++;
                }
                if (nuevoCoste < mejorCoste[0]) {
                    mejorCoste[0] = nuevoCoste;
                    System.arraycopy(rutaF, 0, mejorF, 0, prof + 1);
                    System.arraycopy(rutaC, 0, mejorC, 0, prof + 1);
                    mejorF[prof + 1] = nf;
                    mejorC[prof + 1] = nc;
                    mejorLen[0] = prof + 2;
                }
                continue;
            }

            // Poda por cota inferior admisible (no puede mejorar mejorCoste).
            int dist = (n - 1 - nf) + (n - 1 - nc);
            if (calcularCotaInferior(nuevoCoste, dist, minInterior, costeDestino) >= mejorCoste[0]) {
                if (nodosOut != null && nodosOut.length >= 2) {
                    nodosOut[PODAS]++;
                }
                continue;
            }

            visitado[nf][nc] = true;
            rutaF[prof + 1] = nf;
            rutaC[prof + 1] = nc;
            btPoda(mapa, visitado, nf, nc, nuevoCoste, prof + 1, minInterior, costeDestino,
                    rutaF, rutaC, mejorF, mejorC, mejorLen, mejorCoste, nodosOut);
            visitado[nf][nc] = false; // Vuelta atrás: libera la casilla para otras ramas.
        }
    }

    /**
     * Recopila los vecinos ortogonales no visitados de {@code (f, c)} y los ordena
     * por inserción directa según menor intensidad y, en empate, menor distancia Manhattan.
     *
     * @param mapa     matriz cuadrada {@code N x N} de intensidades.
     * @param visitado casillas ya incluidas en la ruta actual.
     * @param f        fila actual.
     * @param c        columna actual.
     * @param n        dimensión {@code N} del mapa.
     * @param outF     array {@code int[4]} donde se guardan las filas ordenadas.
     * @param outC     array {@code int[4]} donde se guardan las columnas ordenadas.
     * @return número de vecinos válidos encontrados (entre {@code 0} y {@code 4}).
     */
    private static int ordenarVecinos(int[][] mapa, boolean[][] visitado, int f, int c, int n,
                                      int[] outF, int[] outC) {
        int[] costes = new int[4];
        int[] dists = new int[4];
        int num = 0;
        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (nf >= 0 && nf < n && nc >= 0 && nc < n && !visitado[nf][nc]) {
                int coste = mapa[nf][nc];
                int dist = (n - 1 - nf) + (n - 1 - nc);
                int pos = num;
                while (pos > 0 && (costes[pos - 1] > coste
                        || (costes[pos - 1] == coste && dists[pos - 1] > dist))) {
                    outF[pos] = outF[pos - 1];
                    outC[pos] = outC[pos - 1];
                    costes[pos] = costes[pos - 1];
                    dists[pos] = dists[pos - 1];
                    pos--;
                }
                outF[pos] = nf;
                outC[pos] = nc;
                costes[pos] = coste;
                dists[pos] = dist;
                num++;
            }
        }
        return num;
    }

    /**
     * Calcula la menor intensidad del mapa excluyendo origen {@code (0,0)} y destino
     * {@code (N-1,N-1)} para obtener una cota inferior más ajustada.
     *
     * @param mapa matriz cuadrada {@code N x N} con {@code N >= 2}.
     * @return valor mínimo entre las celdas intermedias (o {@code 0} si no hay ninguna).
     */
    private static int calcularMinimoInterior(int[][] mapa) {
        int n = mapa.length;
        int min = Integer.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if ((i == 0 && j == 0) || (i == n - 1 && j == n - 1)) {
                    continue;
                }
                if (mapa[i][j] < min) {
                    min = mapa[i][j];
                }
            }
        }
        return min == Integer.MAX_VALUE ? 0 : min;
    }

    /**
     * Calcula una cota inferior admisible del coste total hasta {@code (N-1,N-1)}:
     * las {@code distManhattan - 1} celdas intermedias aportan al menos {@code minInterior}.
     *
     * @param costeActual   coste acumulado hasta la celda actual (incluida).
     * @param distManhattan pasos ortogonales mínimos hasta el destino.
     * @param minInterior   intensidad mínima excluyendo origen y destino.
     * @param costeDestino  intensidad de la celda destino {@code (N-1,N-1)}.
     * @return cota inferior garantizada del coste total.
     */
    private static long calcularCotaInferior(long costeActual, int distManhattan,
                                             int minInterior, int costeDestino) {
        if (distManhattan == 0) {
            return costeActual;
        }
        return costeActual + (long) (distManhattan - 1) * minInterior + costeDestino;
    }
}