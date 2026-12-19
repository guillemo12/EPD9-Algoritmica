import java.util.Arrays;

/**
 * Solución escogida para el Problema 1: La Ruta Maestra de Twilight.
 * <p>
 * Implementa un algoritmo <b>híbrido</b> (Voraz + Backtracking iterativo
 * con poda)
 * <ol>
 *   <li><b>Fase 1 (cota superior inicial):</b> genera en {@code O(N)} un camino
 *       simple válido moviéndose solo hacia abajo o derecha para disponer desde
 *       el inicio de una cota superior ajustada.</li>
 *   <li><b>Fase 2 (búsqueda exacta con poda):</b> explora mediante backtracking
 *       con <b>pila explícita en el heap</b> aplicando poda por
 *       cota inferior admisible Manhattan y ordenación heurística de vecinos por menor coste y
 *       menor distancia al destino.</li>
 * </ol>
 * <p>
 * Las variantes empleadas únicamente para benchmarking experimental (sin poda y
 * heurísticas voraces aisladas) se separan en {@link ComparativaRutaMaestra}.
 * Al ser una clase de utilidades pura sin estado, se declara {@code final} y no
 * es instanciable.
 *
 * @see #resolver(int[][], long[], long[])
 * @see #validarMapa(int[][])
 * @see #verificarRuta(int[][], int[][], long)
 */
public final class RutaMaestra {

    /**
     * Desplazamientos de fila (DF) para los 4 movimientos ortogonales:
     * Arriba, Abajo, Izquierda y Derecha.
     */
    static final int[] DF = {-1, 1, 0, 0};

    /**
     * Desplazamientos de columna (DC) correspondientes a {@link #DF}.
     */
    static final int[] DC = {0, 0, -1, 1};

    /**
     * Constructor privado para impedir la instanciación de esta clase de
     * utilidades estáticas.
     */
    private RutaMaestra() {
    }

    /**
     * Resuelve el Problema 1 mediante el algoritmo híbrido.
     * <p>
     * Encuentra un camino simple óptimo desde {@code (0,0)} hasta
     * {@code (N-1,N-1)} minimizando la suma de intensidades (incluidos origen y
     * destino). Para {@code N == 1}, la ruta consta únicamente de {@code (0,0)}.
     *
     * @param mapa     matriz cuadrada {@code N x N} de enteros no negativos.
     * @param costeOut array {@code long[]} de al menos 1 posición donde se
     *                 almacena el coste mínimo encontrado.
     * @param metricas array opcional {@code long[]} para registrar estadísticas
     *                 en una ejecución separada del cronometraje (pase
     *                 {@code null} para no contar durante mediciones de tiempo):
     *                 {@code metricas[0]} guarda los nodos/estados explorados y
     *                 {@code metricas[1]} la profundidad máxima de la pila
     *                 explícita (en número de estados apilados).
     * @return matriz {@code int[k][2]} con la secuencia ordenada de pares
     *         {@code {fila, columna}} de una ruta simple de coste mínimo.
     * @throws IllegalArgumentException si {@code mapa} no es válido o
     *                                  {@code costeOut} es {@code null} o vacío.
     */
    public static int[][] resolver(int[][] mapa, long[] costeOut, long[] metricas) {
        validarMapa(mapa);
        validarSalidaCoste(costeOut);

        int n = mapa.length; // Sacamos la dimension de la matriz
        boolean contarNodos = metricas != null && metricas.length >= 1; // Contamos los nodos?
        boolean contarProf = metricas != null && metricas.length >= 2;  //Contamos la profundidad?
        if (metricas != null) {
            Arrays.fill(metricas, 0L); // Preparamos el array a recibir los resultados
        }

        // Caso base N = 1: inicio y destino coinciden en (0,0).
        if (n == 1) {
            if (contarNodos) metricas[0] = 1L;
            if (contarProf) metricas[1] = 1L;
            costeOut[0] = mapa[0][0];
            return new int[][]{{0, 0}};
        }

        // Cota superior inicial mediante heurística voraz derecha/abajo.
        long[] costeInicial = new long[1];
        int[][] inicial = calcularRutaInicialDerechaAbajo(mapa, costeInicial);
        long mejorCoste = costeInicial[0];

        int maxCeldas = n * n;
        int[] mejorF = new int[maxCeldas];
        int[] mejorC = new int[maxCeldas];
        int mejorLen = inicial.length;
        for (int i = 0; i < mejorLen; i++) {
            mejorF[i] = inicial[i][0];
            mejorC[i] = inicial[i][1];
        }

        int minInterior = calcularMinimoInterior(mapa);
        int costeDestino = mapa[n - 1][n - 1];
        long nodosExplorados = 1L;

        // Miramos si tiene sentido intentar mejorar la solución haciéndo cálculos a priori
        if (calcularCotaInferior(mapa[0][0], 2 * (n - 1), minInterior, costeDestino) >= mejorCoste) {
            if (contarNodos) metricas[0] = nodosExplorados;
            if (contarProf) metricas[1] = 1L;
            costeOut[0] = mejorCoste;
            return empaquetarRuta(mejorF, mejorC, mejorLen);
        }

        // Backtracking con pila explícita en el heap.
        boolean[][] visitado = new boolean[n][n];
        int[] pilaF = new int[maxCeldas];
        int[] pilaC = new int[maxCeldas];
        long[] pilaCoste = new long[maxCeldas];
        int[] pilaSigIdx = new int[maxCeldas]; // Se usa para volver durante backtracking
        int[] pilaNumVec = new int[maxCeldas]; // La cantidad de vecinos válidos y no visitados
        int[][] pilaVecF = new int[maxCeldas][4];
        int[][] pilaVecC = new int[maxCeldas][4];
        int[] bufCostes = new int[4]; // Guarda las intensidades de los vecinos
        int[] bufDists = new int[4];

        int tope = 0;
        int maxTope = 0;
        visitado[0][0] = true;
        pilaF[0] = 0;
        pilaC[0] = 0;
        pilaCoste[0] = mapa[0][0];
        pilaNumVec[0] = ordenarVecinos(mapa, visitado, 0, 0, n,
                pilaVecF[0], pilaVecC[0], bufCostes, bufDists);
        pilaSigIdx[0] = 0;

        while (tope >= 0) {
            if (pilaSigIdx[tope] >= pilaNumVec[tope]) {
                // Vuelta atrás: restaurar casilla y desapilar el marco actual.
                visitado[pilaF[tope]][pilaC[tope]] = false;
                tope--;
                continue;
            }

            int idx = pilaSigIdx[tope]++; // El vecino que vamos a probar
            int nf = pilaVecF[tope][idx]; // La fila del nuevo vecino
            int nc = pilaVecC[tope][idx];
            long nuevoCoste = pilaCoste[tope] + mapa[nf][nc];
            if (contarNodos) nodosExplorados++;

            // Destino alcanzado: actualizar mejor solución y no apilar (es hoja).
            if (nf == n - 1 && nc == n - 1) {
                if (nuevoCoste < mejorCoste) {
                    mejorCoste = nuevoCoste;
                    for (int i = 0; i <= tope; i++) {
                        mejorF[i] = pilaF[i];
                        mejorC[i] = pilaC[i];
                    }
                    mejorF[tope + 1] = nf;
                    mejorC[tope + 1] = nc;
                    mejorLen = tope + 2;
                }
                continue;
            }

            // Poda por cota inferior admisible basada en distancia Manhattan.
            int dist = (n - 1 - nf) + (n - 1 - nc);
            if (calcularCotaInferior(nuevoCoste, dist, minInterior, costeDestino) >= mejorCoste) {
                continue; // En el caso de que el mínimo posible es peor, volvemos al principio del bucle
            }

            // Avance: marcar casilla y apilar el nuevo estado.
            visitado[nf][nc] = true;
            tope++;
            if (contarProf && tope > maxTope) maxTope = tope;
            pilaF[tope] = nf;
            pilaC[tope] = nc;
            pilaCoste[tope] = nuevoCoste;
            pilaNumVec[tope] = ordenarVecinos(mapa, visitado, nf, nc, n,
                    pilaVecF[tope], pilaVecC[tope], bufCostes, bufDists);
            pilaSigIdx[tope] = 0;
        }

        if (contarNodos) metricas[0] = nodosExplorados;
        if (contarProf) metricas[1] = maxTope + 1L;
        costeOut[0] = mejorCoste;
        return empaquetarRuta(mejorF, mejorC, mejorLen);
    }

    /**
     * Valida que la matriz no sea nula, sea cuadrada ({@code N x N} con
     * {@code N >= 1}) y contenga únicamente enteros no negativos.
     *
     * @param mapa matriz a validar.
     * @throws IllegalArgumentException si {@code mapa} es {@code null}, está
     *                                  vacío, alguna fila es {@code null} o de
     *                                  longitud distinta de {@code N}, o existe
     *                                  alguna intensidad negativa.
     */
    public static void validarMapa(int[][] mapa) {
        if (mapa == null || mapa.length == 0)
            throw new IllegalArgumentException("El mapa no puede ser nulo ni vacío.");

        int n = mapa.length;
        for (int i = 0; i < n; i++) {
            if (mapa[i] == null || mapa[i].length != n) {
                throw new IllegalArgumentException("El mapa debe ser una matriz cuadrada N x N.");
            }
            for (int j = 0; j < n; j++) {
                if (mapa[i][j] < 0) {
                    throw new IllegalArgumentException("Intensidad negativa en ("
                            + i + "," + j + "): " + mapa[i][j]);
                }
            }
        }
    }

    /**
     * Verifica las invariantes de una ruta candidata antes de mostrarla o de
     * registrar sus mediciones experimentales: inicio en {@code (0,0)}, final
     * en {@code (N-1,N-1)}, coordenadas en rango, ausencia de ciclos,
     * adyacencia ortogonal entre pasos consecutivos y coincidencia exacta de
     * la suma de intensidades con {@code costeEsperado}.
     *
     * @param mapa          matriz cuadrada {@code N x N} de intensidades.
     * @param ruta          secuencia de pares {@code {fila, columna}} a evaluar.
     * @param costeEsperado coste total declarado por el algoritmo.
     *                      Sirvepara asegurarse de que los cálculos van bien.
     * @return {@code true} si la ruta cumple todas las restricciones y suma
     *         exactamente {@code costeEsperado}; {@code false} en caso contrario.
     */
    public static boolean verificarRuta(int[][] mapa, int[][] ruta, long costeEsperado) {
        if (mapa == null || mapa.length == 0 || ruta == null || ruta.length == 0) {
            return false;
        }
        int n = mapa.length;
        if (ruta[0] == null || ruta[0].length != 2 || ruta[0][0] != 0 || ruta[0][1] != 0) {
            return false;
        }
        int ult = ruta.length - 1;
        if (ruta[ult] == null || ruta[ult].length != 2
                || ruta[ult][0] != n - 1 || ruta[ult][1] != n - 1) {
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
            if (i > 0 && (Math.abs(f - prevF) + Math.abs(c - prevC) != 1)) {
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
     * Fase 1 del algoritmo híbrido: construye una ruta simple
     * garantizada moviéndose únicamente hacia abajo o derecha (eligiendo en
     * cada paso la celda de menor intensidad, con desempate hacia abajo).
     * <p>
     * Tiene visibilidad de paquete para que {@link ComparativaRutaMaestra}
     * pueda evaluar esta fase de forma aislada sin duplicar código.
     *
     * @param mapa     matriz cuadrada {@code N x N} ya validada.
     * @param costeOut array {@code long[]} donde se guarda el coste de la ruta
     *                 inicial ({@code costeOut[0]}).
     * @return matriz {@code int[2N-1][2]} con las coordenadas de la ruta voraz.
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
     * Recopila los vecinos ortogonales no visitados de {@code (f, c)} y los
     * ordena por inserción directa según coste ascendente y,
     * en caso de empate, menor distancia Manhattan al destino.
     *
     * @param mapa      matriz cuadrada {@code N x N} de intensidades.
     * @param visitado  matriz booleana de casillas ya presentes en el camino.
     * @param f         fila actual.
     * @param c         columna actual.
     * @param n         dimensión {@code N} del mapa.
     * @param outF      array {@code int[4]} donde se escriben las filas ordenadas.
     * @param outC      array {@code int[4]} donde se escriben las columnas ordenadas.
     * @param bufCostes búfer reutilizable {@code int[4]} para los costes.
     * @param bufDists  búfer reutilizable {@code int[4]} para las distancias Manhattan.
     * @return número de vecinos válidos almacenados (entre {@code 0} y {@code 4}).
     */
    private static int ordenarVecinos(int[][] mapa, boolean[][] visitado, int f, int c, int n,
                                      int[] outF, int[] outC, int[] bufCostes, int[] bufDists) {
        int num = 0;
        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (nf >= 0 && nf < n && nc >= 0 && nc < n && !visitado[nf][nc]) {
                int coste = mapa[nf][nc];
                int dist = (n - 1 - nf) + (n - 1 - nc);
                int pos = num;
                while (pos > 0 && (bufCostes[pos - 1] > coste
                        || (bufCostes[pos - 1] == coste && bufDists[pos - 1] > dist))) {
                    outF[pos] = outF[pos - 1];
                    outC[pos] = outC[pos - 1];
                    bufCostes[pos] = bufCostes[pos - 1];
                    bufDists[pos] = bufDists[pos - 1];
                    pos--;
                }
                outF[pos] = nf;
                outC[pos] = nc;
                bufCostes[pos] = coste;
                bufDists[pos] = dist;
                num++;
            }
        }
        return num;
    }

    /**
     * Obtiene la mínima intensidad del mapa excluyendo las celdas de origen
     * {@code (0,0)} y destino {@code (N-1,N-1)}, para estrechar la cota inferior
     * de las celdas intermedias restantes.
     *
     * @param mapa matriz cuadrada {@code N x N} con {@code N >= 2}.
     * @return valor mínimo encontrado entre las celdas distintas de origen y
     *         destino (o {@code 0} si no hubiera ninguna).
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
     * Calcula una cota inferior admisible del coste total que se obtendrá al
     * completar el camino desde la posición actual hasta {@code (N-1,N-1)}.
     * <p>
     * Como deben darse al menos {@code distManhattan} pasos y el último entra
     * obligatoriamente en el destino, las {@code distManhattan - 1} celdas
     * intermedias sumarán como mínimo {@code (distManhattan - 1) * minInterior}.
     *
     * @param costeActual   coste acumulado hasta la celda actual (incluida).
     * @param distManhattan pasos ortogonales mínimos hasta {@code (N-1,N-1)}.
     * @param minInterior   intensidad mínima excluyendo origen y destino.
     * @param costeDestino  intensidad de la celda destino {@code (N-1,N-1)}.
     * @return cota inferior garantizada.
     */
    private static long calcularCotaInferior(long costeActual, int distManhattan,
                                             int minInterior, int costeDestino) {
        if (distManhattan == 0) {
            return costeActual;
        }
        return costeActual + (long) (distManhattan - 1) * minInterior + costeDestino;
    }

    /**
     * Empaqueta las primeras {@code len} coordenadas almacenadas en los arrays
     * paralelos {@code filas} y {@code cols} en una matriz {@code int[len][2]}.
     *
     * @param filas array con los índices de fila de la ruta.
     * @param cols  array con los índices de columna de la ruta.
     * @param len   número de celdas válidas de la ruta.
     * @return matriz {@code int[len][2]} con los pares {@code {fila, columna}}.
     */
    private static int[][] empaquetarRuta(int[] filas, int[] cols, int len) {
        int[][] ruta = new int[len][2];
        for (int i = 0; i < len; i++) {
            ruta[i][0] = filas[i];
            ruta[i][1] = cols[i];
        }
        return ruta;
    }

    /**
     * Comprueba que el array de salida para el coste exista y tenga al menos
     * una posición disponible.
     *
     * @param costeOut array destinado a recibir el coste en el índice {@code 0}.
     * @throws IllegalArgumentException si {@code costeOut} es {@code null} o su
     *                                  longitud es {@code 0}.
     */
    private static void validarSalidaCoste(long[] costeOut) {
        if (costeOut == null || costeOut.length < 1) {
            throw new IllegalArgumentException("Se requiere un array long[1] para devolver el coste.");
        }
    }
}
