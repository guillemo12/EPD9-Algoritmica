import java.io.IOException;

/**
 * Problema 2 de la EPD 9: Los Corredores Vigilados por Anya.
 *
 * Calcula las celdas obligatorias (interseccion de todas las rutas simples
 * de coste minimo) desde (0,0) hasta (N-1,N-1), incluyendo inicio y destino.
 *
 * Se implementan y comparan 5 estrategias:
 * 1. Backtracking sin poda (enumeracion completa).
 * 2. Backtracking con poda basica (solo por coste acumulado).
 * 3. Hibrido (cota inicial voraz + ordenacion de vecinos + poda Manhattan).
 * 4. Divide y Venceras (particion por la antidiagonal intermedia f + c = N - 1).
 * 5. Heuristica Voraz (vecino no visitado de menor intensidad).
 */
public class CorredoresVigilados {

    /** Ruta del mapa oficial 4x4. */
    private static final String RUTA_MAPA = "datos/mapa.csv";
    /** Ruta del fichero con la posicion del alimento. */
    private static final String RUTA_ALIMENTO = "datos/alimento.csv";
    /** Ruta del fichero con las posiciones de las camaras. */
    private static final String RUTA_CAMARAS = "datos/camaras.csv";
    /** Ruta del CSV de salida con la comparativa de tiempos. */
    private static final String RUTA_COMPARACION = "datos/comparacion_p2.csv";

    /** Desplazamiento de filas: abajo, derecha, arriba, izquierda. */
    private static final int[] DF = {1, 0, -1, 0};
    /** Desplazamiento de columnas: abajo, derecha, arriba, izquierda. */
    private static final int[] DC = {0, 1, 0, -1};

    /** Indice del coste minimo en el array de metricas. */
    public static final int COSTE = 0;
    /** Indice del numero K de rutas optimas en el array de metricas. */
    public static final int RUTAS_OPTIMAS = 1;
    /** Indice de estados explorados en el array de metricas. */
    public static final int ESTADOS = 2;
    /** Indice de caminos completos evaluados en el array de metricas. */
    public static final int CAMINOS = 3;
    /** Indice de ramas podadas en el array de metricas. */
    public static final int PODAS = 4;

    /** Iteraciones de calentamiento de la JVM indicadas en la EPD 9. */
    private static final int CALENTAMIENTO_JVM = 3;
    /** Vueltas cronometradas para calcular el minimo y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /**
     * Metodo principal: carga el mapa de referencia, comprueba que las estrategias
     * exactas dan el mismo resultado, muestra los mapas y lanza las pruebas de tiempos.
     *
     * @param args argumentos de entrada (no se usan)
     */
    public static void main(String[] args) {
        try {
            // Cargamos los ficheros CSV desde datos/
            int[][] mapa = GestorCSV.leerMapaCuadrado(RUTA_MAPA);
            int n = mapa.length;
            int[] alimento = GestorCSV.leerCoordenadaUnica(RUTA_ALIMENTO, n);
            int[][] camaras = GestorCSV.leerCamaras(RUTA_CAMARAS, n);

            // Probamos las estrategias sobre el mapa oficial 4x4
            boolean[][] interSinPoda = new boolean[n][n];
            long[] metSinPoda = resolverSinPoda(mapa, interSinPoda);

            boolean[][] interPodaBasica = new boolean[n][n];
            long[] metPodaBasica = resolverConPodaBasica(mapa, interPodaBasica);

            boolean[][] interHibrido = new boolean[n][n];
            long[] metHibrido = resolverHibrido(mapa, interHibrido);

            // Verificamos antes de medir que los algoritmos exactos coinciden
            comprobarIgualdad(interSinPoda, metSinPoda, interPodaBasica, metPodaBasica, "mapa 4x4 (poda basica)");
            comprobarIgualdad(interSinPoda, metSinPoda, interHibrido, metHibrido, "mapa 4x4 (hibrido)");

            boolean[][] interDyV = new boolean[n][n];
            long[] metDyV = resolverDivideYVenceras(mapa, interDyV);

            boolean[][] interVoraz = new boolean[n][n];
            long[] metVoraz = resolverVoraz(mapa, interVoraz);

            // Mostramos las visualizaciones por pantalla
            mostrarMapaResultado("Mapa oficial 4x4 - Hibrido (Voraz + Poda Admisible)",
                    mapa, interHibrido, metHibrido, alimento, camaras);
            mostrarMapaResultado("Mapa oficial 4x4 - Divide y Venceras",
                    mapa, interDyV, metDyV, alimento, camaras);
            mostrarMapaResultado("Mapa oficial 4x4 - Heuristica Voraz",
                    mapa, interVoraz, metVoraz, alimento, camaras);

            // Pruebas pequenas verificables a mano (K > 1, ceros y N = 1)
            ejecutarCasosDePrueba();

            // Comparativa de tiempos reales con calentamiento JVM (minimo y media)
            ejecutarComparativaTiempos(mapa);

        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error en el Problema 2: " + e.getMessage());
        }
    }

    // --- Validacion basica del mapa ---

    /**
     * Comprueba que el mapa sea cuadrado (N x N), no este vacio y no tenga valores negativos.
     *
     * @param mapa matriz de intensidades a comprobar
     * @throws IllegalArgumentException si el mapa no es valido
     */
    public static void validarMapa(int[][] mapa) {
        if (mapa == null || mapa.length == 0) {
            throw new IllegalArgumentException("El mapa no puede estar vacio.");
        }
        int n = mapa.length;
        for (int i = 0; i < n; i++) {
            if (mapa[i] == null || mapa[i].length != n) {
                throw new IllegalArgumentException("El mapa tiene que ser cuadrado N x N.");
            }
            for (int j = 0; j < n; j++) {
                if (mapa[i][j] < 0) {
                    throw new IllegalArgumentException("No se permiten valores negativos en (" + i + "," + j + ").");
                }
            }
        }
    }

    // --- Estrategia 1: Backtracking sin poda ---

    /**
     * Busca todas las rutas simples de coste minimo mediante backtracking sin poda
     * y guarda en la matriz interseccion las celdas comunes a todas ellas.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se dejara el resultado
     * @return array de 5 posiciones con las metricas de la ejecucion
     */
    public static long[] resolverSinPoda(int[][] mapa, boolean[][] interseccion) {
        validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] metricas = new long[5];
        metricas[COSTE] = Long.MAX_VALUE;

        if (n == 1) {
            return casoN1(mapa, interseccion, metricas);
        }

        boolean[][] visitado = new boolean[n][n];
        visitado[0][0] = true;
        btSinPoda(mapa, 0, 0, mapa[0][0], visitado, interseccion, metricas);
        return metricas;
    }

    /**
     * Funcion recursiva del backtracking sin poda.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado hasta la casilla actual
     * @param visitado casillas ya usadas en el camino actual
     * @param interseccion matriz donde acumulamos la interseccion de rutas optimas
     * @param metricas contadores de coste, rutas, estados y caminos
     */
    private static void btSinPoda(int[][] mapa, int f, int c, long costeActual,
                                  boolean[][] visitado, boolean[][] interseccion, long[] metricas) {
        int n = mapa.length;
        metricas[ESTADOS]++;

        // Si hemos llegado al destino, actualizamos el optimo y la interseccion
        if (f == n - 1 && c == n - 1) {
            metricas[CAMINOS]++;
            actualizarOptimo(costeActual, visitado, interseccion, metricas);
            return;
        }

        // Probamos los 4 movimientos posibles sin repetir celdas
        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (dentroDelMapa(nf, nc, n) && !visitado[nf][nc]) {
                visitado[nf][nc] = true;
                btSinPoda(mapa, nf, nc, costeActual + mapa[nf][nc], visitado, interseccion, metricas);
                visitado[nf][nc] = false; // Vuelta atras
            }
        }
    }

    // --- Estrategia 2: Backtracking con poda basica ---

    /**
     * Backtracking exacto que poda cualquier rama cuando el coste acumulado
     * supera estrictamente el mejor coste encontrado hasta el momento.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se guarda la interseccion
     * @return array con las metricas de la ejecucion
     */
    public static long[] resolverConPodaBasica(int[][] mapa, boolean[][] interseccion) {
        validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] metricas = new long[5];
        metricas[COSTE] = Long.MAX_VALUE;

        if (n == 1) {
            return casoN1(mapa, interseccion, metricas);
        }

        boolean[][] visitado = new boolean[n][n];
        visitado[0][0] = true;
        btPodaBasica(mapa, 0, 0, mapa[0][0], visitado, interseccion, metricas);
        return metricas;
    }

    /**
     * Funcion recursiva del backtracking con poda basica por coste acumulado.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado hasta ahora
     * @param visitado celdas visitadas en la rama actual
     * @param interseccion matriz acumuladora de la interseccion
     * @param metricas contadores de ejecucion
     */
    private static void btPodaBasica(int[][] mapa, int f, int c, long costeActual,
                                     boolean[][] visitado, boolean[][] interseccion, long[] metricas) {
        int n = mapa.length;
        metricas[ESTADOS]++;

        if (f == n - 1 && c == n - 1) {
            metricas[CAMINOS]++;
            actualizarOptimo(costeActual, visitado, interseccion, metricas);
            return;
        }

        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (dentroDelMapa(nf, nc, n) && !visitado[nf][nc]) {
                long nuevoCoste = costeActual + mapa[nf][nc];
                // Podamos solo con > estricto para no perder empates (aunque haya ceros)
                if (nuevoCoste > metricas[COSTE]) {
                    metricas[PODAS]++;
                    continue;
                }
                visitado[nf][nc] = true;
                btPodaBasica(mapa, nf, nc, nuevoCoste, visitado, interseccion, metricas);
                visitado[nf][nc] = false;
            }
        }
    }

    // --- Estrategia 3: Hibrido (Voraz + ordenacion de vecinos + poda Manhattan) ---

    /**
     * Estrategia hibrida exacta: calcula primero una cota superior inicial rapida
     * (usando caminos en L y voraz), ordena los vecinos de menor a mayor intensidad
     * y poda usando una cota inferior admisible basada en la distancia Manhattan.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se guarda la interseccion
     * @return array con las metricas de la ejecucion
     */
    public static long[] resolverHibrido(int[][] mapa, boolean[][] interseccion) {
        validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] metricas = new long[5];
        if (n == 1) {
            return casoN1(mapa, interseccion, metricas);
        }

        int minMapa = minimoDelMapa(mapa);
        metricas[COSTE] = calcularCotaInicial(mapa);

        boolean[][] visitado = new boolean[n][n];
        visitado[0][0] = true;
        btHibrido(mapa, 0, 0, mapa[0][0], minMapa, visitado, interseccion, metricas);
        return metricas;
    }

    /**
     * Funcion recursiva de la estrategia hibrida con ordenacion local de candidatos
     * y poda por cota inferior admisible.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado hasta ahora
     * @param minMapa valor minimo de intensidad de todo el mapa
     * @param visitado celdas visitadas en la rama actual
     * @param interseccion matriz acumuladora de la interseccion
     * @param metricas contadores de ejecucion
     */
    private static void btHibrido(int[][] mapa, int f, int c, long costeActual, int minMapa,
                                  boolean[][] visitado, boolean[][] interseccion, long[] metricas) {
        int n = mapa.length;
        metricas[ESTADOS]++;

        if (f == n - 1 && c == n - 1) {
            metricas[CAMINOS]++;
            actualizarOptimo(costeActual, visitado, interseccion, metricas);
            return;
        }

        // Guardamos los vecinos validos (como mucho 4) para explorarlos por orden de intensidad
        int[] candF = new int[4];
        int[] candC = new int[4];
        int numCand = 0;

        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (dentroDelMapa(nf, nc, n) && !visitado[nf][nc]) {
                candF[numCand] = nf;
                candC[numCand] = nc;
                numCand++;
            }
        }

        // Ordenamos los candidatos por menor intensidad y, en caso de empate, mas cerca del destino
        for (int i = 1; i < numCand; i++) {
            int tf = candF[i];
            int tc = candC[i];
            int j = i - 1;
            while (j >= 0 && esPeorVecino(mapa, candF[j], candC[j], tf, tc)) {
                candF[j + 1] = candF[j];
                candC[j + 1] = candC[j];
                j--;
            }
            candF[j + 1] = tf;
            candC[j + 1] = tc;
        }

        int costeDestino = mapa[n - 1][n - 1];

        for (int i = 0; i < numCand; i++) {
            int nf = candF[i];
            int nc = candC[i];
            long nuevoCoste = costeActual + mapa[nf][nc];

            // Estimacion minima de lo que falta para llegar a (N-1, N-1)
            long cotaRestante = 0;
            if (nf != n - 1 || nc != n - 1) {
                int distManhattan = (n - 1 - nf) + (n - 1 - nc);
                cotaRestante = (long) (distManhattan - 1) * minMapa + costeDestino;
            }

            if (nuevoCoste + cotaRestante > metricas[COSTE]) {
                metricas[PODAS]++;
                continue;
            }

            visitado[nf][nc] = true;
            btHibrido(mapa, nf, nc, nuevoCoste, minMapa, visitado, interseccion, metricas);
            visitado[nf][nc] = false;
        }
    }

    /**
     * Compara dos vecinos candidatos para ordenarlos de mejor a peor.
     *
     * @param mapa matriz de intensidades
     * @param f1 fila del primer vecino
     * @param c1 columna del primer vecino
     * @param f2 fila del segundo vecino
     * @param c2 columna del segundo vecino
     * @return true si el primer vecino es peor que el segundo
     */
    private static boolean esPeorVecino(int[][] mapa, int f1, int c1, int f2, int c2) {
        if (mapa[f1][c1] != mapa[f2][c2]) {
            return mapa[f1][c1] > mapa[f2][c2];
        }
        int n = mapa.length;
        int dist1 = (n - 1 - f1) + (n - 1 - c1);
        int dist2 = (n - 1 - f2) + (n - 1 - c2);
        return dist1 > dist2;
    }

    // --- Estrategia 4: Divide y Venceras ---

    /**
     * Divide el problema por la antidiagonal intermedia (f + c == N - 1).
     * Para cada celda pivote de esa diagonal resuelve la primera mitad y la segunda mitad
     * por separado y luego combina costes, numero de rutas e intersecciones.
     *
     * Nota: solo es exacta si las rutas optimas cruzan esa diagonal una unica vez.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se guarda la interseccion calculada
     * @return array con las metricas totales acumuladas
     */
    public static long[] resolverDivideYVenceras(int[][] mapa, boolean[][] interseccion) {
        validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] total = new long[5];
        total[COSTE] = Long.MAX_VALUE;

        if (n == 1) {
            return casoN1(mapa, interseccion, total);
        }

        int frontera = n - 1;
        boolean[][] visitado = new boolean[n][n];
        boolean[][] interIzq = new boolean[n][n];
        boolean[][] interDer = new boolean[n][n];
        boolean[][] interPivote = new boolean[n][n];

        // Probamos cada pivote (pF, pC) de la antidiagonal f + c == N - 1
        for (int pF = 0; pF < n; pF++) {
            int pC = frontera - pF;

            // Mitad 1: de (0,0) al pivote sin pasar de la frontera
            limpiar(visitado);
            limpiar(interIzq);
            long[] metIzq = new long[5];
            metIzq[COSTE] = Long.MAX_VALUE;
            visitado[0][0] = true;
            buscarEnMitad(mapa, 0, 0, pF, pC, mapa[0][0], frontera, true, visitado, interIzq, metIzq);

            // Mitad 2: del pivote a (N-1,N-1) sin volver detras de la frontera
            limpiar(visitado);
            limpiar(interDer);
            long[] metDer = new long[5];
            metDer[COSTE] = Long.MAX_VALUE;
            visitado[pF][pC] = true;
            buscarEnMitad(mapa, pF, pC, n - 1, n - 1, mapa[pF][pC], frontera, false, visitado, interDer, metDer);

            total[ESTADOS] += metIzq[ESTADOS] + metDer[ESTADOS];
            total[CAMINOS] += metIzq[CAMINOS] + metDer[CAMINOS];
            total[PODAS] += metIzq[PODAS] + metDer[PODAS];

            // Combinamos ambas mitades si las dos llegaron a su destino
            if (metIzq[RUTAS_OPTIMAS] > 0 && metDer[RUTAS_OPTIMAS] > 0) {
                long costePivote = metIzq[COSTE] + metDer[COSTE] - mapa[pF][pC];
                long rutasPivote = metIzq[RUTAS_OPTIMAS] * metDer[RUTAS_OPTIMAS];

                // Dentro del mismo pivote, las celdas obligatorias son la union de ambas mitades
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < n; j++) {
                        interPivote[i][j] = interIzq[i][j] || interDer[i][j];
                    }
                }

                if (total[RUTAS_OPTIMAS] == 0 || costePivote < total[COSTE]) {
                    total[COSTE] = costePivote;
                    total[RUTAS_OPTIMAS] = rutasPivote;
                    copiar(interPivote, interseccion);
                } else if (costePivote == total[COSTE]) {
                    total[RUTAS_OPTIMAS] += rutasPivote;
                    intersectar(interseccion, interPivote);
                }
            }
        }
        return total;
    }

    /**
     * Resuelve recursivamente una de las dos mitades del mapa en Divide y Venceras.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param destF fila destino del subproblema
     * @param destC columna destino del subproblema
     * @param costeActual coste acumulado
     * @param frontera valor de la antidiagonal divisoria (N - 1)
     * @param mitadSuperior true para la mitad f+c &lt;= frontera; false para f+c &gt;= frontera
     * @param visitado celdas visitadas en la rama actual
     * @param interseccion interseccion del subproblema
     * @param metricas metricas locales del subproblema
     */
    private static void buscarEnMitad(int[][] mapa, int f, int c, int destF, int destC,
                                      long costeActual, int frontera, boolean mitadSuperior,
                                      boolean[][] visitado, boolean[][] interseccion, long[] metricas) {
        int n = mapa.length;
        metricas[ESTADOS]++;

        if (f == destF && c == destC) {
            metricas[CAMINOS]++;
            actualizarOptimo(costeActual, visitado, interseccion, metricas);
            return;
        }

        for (int k = 0; k < 4; k++) {
            int nf = f + DF[k];
            int nc = c + DC[k];
            if (!dentroDelMapa(nf, nc, n) || visitado[nf][nc]) {
                continue;
            }
            if (mitadSuperior && nf + nc > frontera) {
                continue;
            }
            if (!mitadSuperior && nf + nc < frontera) {
                continue;
            }

            long nuevoCoste = costeActual + mapa[nf][nc];
            if (nuevoCoste > metricas[COSTE]) {
                metricas[PODAS]++;
                continue;
            }

            visitado[nf][nc] = true;
            buscarEnMitad(mapa, nf, nc, destF, destC, nuevoCoste, frontera, mitadSuperior,
                    visitado, interseccion, metricas);
            visitado[nf][nc] = false;
        }
    }

    // --- Estrategia 5: Heuristica Voraz ---

    /**
     * Estrategia voraz: en cada paso elige el vecino no visitado de menor intensidad
     * (desempatando por cercania al destino). No retrocede si se encierra y solo
     * explora una ruta, por lo que no sirve como solucion exacta del Problema 2.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se marca el camino voraz encontrado
     * @return array con las metricas (COSTE = -1 si queda atrapado)
     */
    public static long[] resolverVoraz(int[][] mapa, boolean[][] interseccion) {
        validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] metricas = new long[5];
        boolean[][] visitado = new boolean[n][n];

        int f = 0;
        int c = 0;
        visitado[0][0] = true;
        long coste = mapa[0][0];
        metricas[ESTADOS] = 1;

        while (f != n - 1 || c != n - 1) {
            int mejorF = -1;
            int mejorC = -1;
            int mejorVal = Integer.MAX_VALUE;
            int mejorDist = Integer.MAX_VALUE;

            for (int k = 0; k < 4; k++) {
                int nf = f + DF[k];
                int nc = c + DC[k];
                if (dentroDelMapa(nf, nc, n) && !visitado[nf][nc]) {
                    int val = mapa[nf][nc];
                    int dist = (n - 1 - nf) + (n - 1 - nc);
                    if (val < mejorVal || (val == mejorVal && dist < mejorDist)) {
                        mejorVal = val;
                        mejorDist = dist;
                        mejorF = nf;
                        mejorC = nc;
                    }
                }
            }

            // Si no hay ningun vecino libre, el voraz se ha quedado encerrado
            if (mejorF == -1) {
                metricas[COSTE] = -1;
                metricas[RUTAS_OPTIMAS] = 0;
                return metricas;
            }

            f = mejorF;
            c = mejorC;
            visitado[f][c] = true;
            coste += mapa[f][c];
            metricas[ESTADOS]++;
        }

        copiar(visitado, interseccion);
        metricas[COSTE] = coste;
        metricas[RUTAS_OPTIMAS] = 1;
        metricas[CAMINOS] = 1;
        return metricas;
    }

    // --- Pruebas de verificacion y estudio comparativo ---

    /**
     * Comprueba que dos estrategias exactas devuelven el mismo coste, el mismo K
     * y exactamente las mismas celdas en la interseccion.
     *
     * @param interA interseccion de referencia
     * @param metA metricas de referencia
     * @param interB interseccion a comprobar
     * @param metB metricas a comprobar
     * @param etiqueta nombre de la prueba por si salta error
     * @throws IllegalStateException si hay alguna diferencia entre ambos resultados
     */
    public static void comprobarIgualdad(boolean[][] interA, long[] metA,
                                         boolean[][] interB, long[] metB, String etiqueta) {
        if (!sonIguales(interA, metA, interB, metB)) {
            throw new IllegalStateException("Los resultados no coinciden en: " + etiqueta);
        }
    }

    /**
     * Ejecuta tres instancias pequenas verificables a mano:
     * 1) Un mapa 3x3 con 2 rutas optimas empatadas.
     * 2) Un mapa 3x3 con intensidades 0 para comprobar que no se repiten celdas.
     * 3) El caso borde N = 1.
     */
    private static void ejecutarCasosDePrueba() {
        // Caso 1: 3x3 con K = 2 rutas optimas (coste 5, solo (0,0) y (2,2) son obligatorias)
        int[][] mapaEmpate = {
                {1, 1, 1},
                {1, 9, 1},
                {1, 1, 1}
        };
        boolean[][] i1 = new boolean[3][3];
        long[] m1 = resolverSinPoda(mapaEmpate, i1);
        boolean[][] i2 = new boolean[3][3];
        long[] m2 = resolverHibrido(mapaEmpate, i2);
        comprobarIgualdad(i1, m1, i2, m2, "Prueba 3x3 empate");
        mostrarMapaResultado("Verificacion 1: 3x3 con K=2 rutas empatadas", mapaEmpate, i2, m2, null, null);

        // Caso 2: 3x3 con ceros (coste 2, K = 2, 4 celdas obligatorias)
        int[][] mapaCeros = {
                {1, 0, 5},
                {5, 0, 0},
                {5, 0, 1}
        };
        boolean[][] j1 = new boolean[3][3];
        long[] n1 = resolverSinPoda(mapaCeros, j1);
        boolean[][] j2 = new boolean[3][3];
        long[] n2 = resolverHibrido(mapaCeros, j2);
        comprobarIgualdad(j1, n1, j2, n2, "Prueba 3x3 con ceros");
        mostrarMapaResultado("Verificacion 2: 3x3 con intensidades cero", mapaCeros, j2, n2, null, null);

        // Caso 3: N = 1
        int[][] mapaUno = {{7}};
        boolean[][] k1 = new boolean[1][1];
        long[] p1 = resolverSinPoda(mapaUno, k1);
        boolean[][] k2 = new boolean[1][1];
        long[] p2 = resolverHibrido(mapaUno, k2);
        comprobarIgualdad(k1, p1, k2, p2, "Prueba N=1");
        mostrarMapaResultado("Verificacion 3: Caso borde N=1", mapaUno, k2, p2, null, null);
    }

    /**
     * Ejecuta la comparativa de tiempos para las 5 estrategias en mapas de lados 2, 3 y 4,
     * haciendo calentamiento de la JVM (3 iteraciones), guardando el minimo y la media en ns
     * y exportando la tabla a datos/comparacion_p2.csv.
     *
     * @param mapaOficial matriz 4x4 cargada desde datos/mapa.csv
     * @throws IOException si falla la escritura del fichero CSV
     */
    private static void ejecutarComparativaTiempos(int[][] mapaOficial) throws IOException {
        int[][][] mapas = {
                sacarSubmatriz(mapaOficial, 2),
                sacarSubmatriz(mapaOficial, 3),
                mapaOficial,
                {
                        {1, 1, 5, 5},
                        {1, 1, 1, 5},
                        {5, 1, 1, 1},
                        {5, 5, 1, 1}
                },
                {
                        {1, 0, 5, 5},
                        {5, 0, 0, 5},
                        {5, 0, 0, 0},
                        {5, 5, 0, 1}
                }
        };
        String[] nombresMapas = {
                "submapa_2x2",
                "submapa_3x3",
                "mapa_oficial_4x4",
                "mapa_empates_4x4",
                "mapa_ceros_4x4"
        };
        String[] nombresAlg = {
                "Backtracking_Sin_Poda",
                "Backtracking_Poda_Basica",
                "Hibrido_Voraz_Poda_Admisible",
                "Divide_Y_Venceras",
                "Voraz_Heuristica"
        };

        String[] lineasCSV = new String[1 + mapas.length * nombresAlg.length];
        lineasCSV[0] = "instancia,lado_N,algoritmo,coste_obtenido,rutas_optimas_K,celdas_interseccion,"
                + "estados_explorados,caminos_completos,ramas_podadas,tiempo_min_ns,tiempo_media_ns,solucion_exacta";
        int filaCSV = 1;

        System.out.println("=== COMPARATIVA DE ESTRATEGIAS (Calentamiento: " + CALENTAMIENTO_JVM
                + " iteraciones | Medicion: " + VUELTAS_MEDICION + " vueltas) ===");

        for (int m = 0; m < mapas.length; m++) {
            int[][] mapa = mapas[m];
            int n = mapa.length;

            // Tomamos Backtracking sin poda como referencia exacta
            boolean[][] interRef = new boolean[n][n];
            long[] metRef = resolverSinPoda(mapa, interRef);

            System.out.println("\nInstancia: " + nombresMapas[m] + " (N=" + n
                    + ", optimo=" + metRef[COSTE] + ", K=" + metRef[RUTAS_OPTIMAS]
                    + ", obligatorias=" + contarMarcadas(interRef) + ")");
            System.out.printf("%-29s | %5s | %3s | %4s | %7s | %5s | %9s | %10s | %6s%n",
                    "Estrategia", "Coste", "K", "Int.", "Estados", "Podas", "Min (ns)", "Media (ns)", "Exacta");

            for (int alg = 0; alg < nombresAlg.length; alg++) {
                boolean[][] interAct = new boolean[n][n];
                long[] metAct = lanzarEstrategia(mapa, interAct, alg);

                // Verificamos las estrategias exactas antes de medir
                if (alg == 1 || alg == 2) {
                    comprobarIgualdad(interRef, metRef, interAct, metAct, nombresMapas[m] + " - " + nombresAlg[alg]);
                }

                boolean exacta = sonIguales(interRef, metRef, interAct, metAct);
                int numCeldas = contarMarcadas(interAct);

                // Medimos minimo (vuelta menor) y media tras el calentamiento JVM
                long[] tiempos = medirTiempos(mapa, alg);
                long minNs = tiempos[0];
                long mediaNs = tiempos[1];

                System.out.printf("%-29s | %5d | %3d | %4d | %7d | %5d | %9d | %10d | %6s%n",
                        nombresAlg[alg], metAct[COSTE], metAct[RUTAS_OPTIMAS], numCeldas,
                        metAct[ESTADOS], metAct[PODAS], minNs, mediaNs, exacta ? "SI" : "NO");

                lineasCSV[filaCSV++] = nombresMapas[m] + "," + n + "," + nombresAlg[alg] + ","
                        + metAct[COSTE] + "," + metAct[RUTAS_OPTIMAS] + "," + numCeldas + ","
                        + metAct[ESTADOS] + "," + metAct[CAMINOS] + "," + metAct[PODAS] + ","
                        + minNs + "," + mediaNs + "," + (exacta ? "SI" : "NO");
            }
        }

        GestorCSV.escribirLineasCSV(RUTA_COMPARACION, lineasCSV);
        System.out.println("\nDatos guardados en: " + RUTA_COMPARACION);
    }

    /**
     * Realiza 3 iteraciones de calentamiento de la JVM y luego mide varias vueltas
     * devolviendo el tiempo minimo (vuelta menor) y la media en nanosegundos.
     *
     * @param mapa matriz sobre la que se ejecuta el algoritmo
     * @param numAlgoritmo indice de la estrategia (0 a 4)
     * @return array de 2 posiciones: {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, int numAlgoritmo) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];

        // Calentamiento JVM
        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            lanzarEstrategia(mapa, aux, numAlgoritmo);
        }

        long mejorTiempo = Long.MAX_VALUE;
        long sumaTiempos = 0;

        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long inicio = System.nanoTime();
            lanzarEstrategia(mapa, aux, numAlgoritmo);
            long fin = System.nanoTime();
            long tiempo = fin - inicio;

            sumaTiempos += tiempo;
            if (tiempo < mejorTiempo) {
                mejorTiempo = tiempo;
            }
        }

        long media = sumaTiempos / VUELTAS_MEDICION;
        return new long[]{mejorTiempo, media};
    }

    /**
     * Ejecuta la estrategia indicada por su numero (0=Sin poda, 1=Poda basica,
     * 2=Hibrido, 3=Divide y Venceras, 4=Voraz).
     *
     * @param mapa matriz de intensidades
     * @param interseccion matriz booleana de salida
     * @param numAlgoritmo codigo de la estrategia
     * @return metricas devueltas por esa estrategia
     */
    private static long[] lanzarEstrategia(int[][] mapa, boolean[][] interseccion, int numAlgoritmo) {
        switch (numAlgoritmo) {
            case 0:
                return resolverSinPoda(mapa, interseccion);
            case 1:
                return resolverConPodaBasica(mapa, interseccion);
            case 2:
                return resolverHibrido(mapa, interseccion);
            case 3:
                return resolverDivideYVenceras(mapa, interseccion);
            default:
                return resolverVoraz(mapa, interseccion);
        }
    }

    // --- Visualizacion por consola ---

    /**
     * Muestra por consola el tablero con la prioridad de simbolos de la EPD 9
     * (I, F, *, C, A, .), las coordenadas de las celdas obligatorias, el coste minimo
     * y el numero K de rutas optimas encontradas.
     *
     * @param titulo titulo de la salida
     * @param mapa matriz de intensidades
     * @param interseccion matriz booleana con las celdas obligatorias
     * @param metricas array de metricas obtenidas
     * @param alimento coordenada del alimento (puede ser null)
     * @param camaras coordenadas de las camaras (puede ser null)
     */
    public static void mostrarMapaResultado(String titulo, int[][] mapa, boolean[][] interseccion,
                                            long[] metricas, int[] alimento, int[][] camaras) {
        int n = mapa.length;
        System.out.println("------------------------------------------------------------");
        System.out.println(titulo);
        System.out.println("------------------------------------------------------------");

        if (metricas[RUTAS_OPTIMAS] == 0) {
            System.out.println("No se ha encontrado ninguna ruta hasta el destino.");
            System.out.println("Estados explorados: " + metricas[ESTADOS] + "\n");
            return;
        }

        // Construimos el tablero respetando el orden de prioridad
        char[][] tablero = new char[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                tablero[i][j] = '.';
            }
        }
        if (alimento != null && dentroDelMapa(alimento[0], alimento[1], n)) {
            tablero[alimento[0]][alimento[1]] = 'A';
        }
        if (camaras != null) {
            for (int i = 0; i < camaras.length; i++) {
                if (dentroDelMapa(camaras[i][0], camaras[i][1], n)) {
                    tablero[camaras[i][0]][camaras[i][1]] = 'C';
                }
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (interseccion[i][j]) {
                    tablero[i][j] = '*';
                }
            }
        }
        tablero[n - 1][n - 1] = 'F';
        tablero[0][0] = 'I';

        // Imprimimos la matriz
        System.out.print("    ");
        for (int j = 0; j < n; j++) {
            System.out.printf("%2d ", j);
        }
        System.out.println();
        for (int i = 0; i < n; i++) {
            System.out.printf("%2d: ", i);
            for (int j = 0; j < n; j++) {
                System.out.printf(" %c ", tablero[i][j]);
            }
            System.out.println();
        }

        System.out.println("Leyenda: I=Inicio | F=Destino | *=Interseccion | C=Camara | A=Alimento | .=Tunel");

        // Coordenadas de la interseccion
        System.out.print("Celdas obligatorias: ");
        boolean primero = true;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (interseccion[i][j]) {
                    if (!primero) {
                        System.out.print(", ");
                    }
                    System.out.print("(" + i + "," + j + ")[" + mapa[i][j] + "]");
                    primero = false;
                }
            }
        }
        System.out.println();

        if (alimento != null) {
            System.out.println("Alimento: (" + alimento[0] + "," + alimento[1] + ")");
        }
        if (camaras != null && camaras.length > 0) {
            System.out.print("Camaras: ");
            for (int i = 0; i < camaras.length; i++) {
                if (i > 0) {
                    System.out.print(", ");
                }
                System.out.print("(" + camaras[i][0] + "," + camaras[i][1] + ")");
            }
            System.out.println();
        }

        System.out.println("Coste minimo: " + metricas[COSTE]);
        System.out.println("Rutas optimas encontradas (K): " + metricas[RUTAS_OPTIMAS]);
        System.out.println("Estados explorados: " + metricas[ESTADOS]
                + " | Caminos completos: " + metricas[CAMINOS]
                + " | Podas: " + metricas[PODAS]);
        System.out.println();
    }

    // --- Metodos auxiliares ---

    /**
     * Resuelve el caso base en el que el mapa es 1x1.
     *
     * @param mapa matriz 1x1
     * @param interseccion matriz de salida 1x1
     * @param metricas array de metricas a rellenar
     * @return el array de metricas relleno
     */
    private static long[] casoN1(int[][] mapa, boolean[][] interseccion, long[] metricas) {
        interseccion[0][0] = true;
        metricas[COSTE] = mapa[0][0];
        metricas[RUTAS_OPTIMAS] = 1;
        metricas[ESTADOS] = 1;
        metricas[CAMINOS] = 1;
        return metricas;
    }

    /**
     * Actualiza el mejor coste, el contador K y la matriz de interseccion al llegar al destino.
     *
     * @param costeActual coste del camino que acaba de completarse
     * @param visitado celdas usadas en ese camino
     * @param interseccion interseccion acumulada hasta ahora
     * @param metricas contadores de la ejecucion
     */
    private static void actualizarOptimo(long costeActual, boolean[][] visitado,
                                         boolean[][] interseccion, long[] metricas) {
        if (metricas[RUTAS_OPTIMAS] == 0 || costeActual < metricas[COSTE]) {
            metricas[COSTE] = costeActual;
            metricas[RUTAS_OPTIMAS] = 1;
            copiar(visitado, interseccion);
        } else if (costeActual == metricas[COSTE]) {
            metricas[RUTAS_OPTIMAS]++;
            intersectar(interseccion, visitado);
        }
    }

    /**
     * Calcula una cota superior inicial probando los dos bordes en L y la heuristica voraz.
     *
     * @param mapa matriz de intensidades
     * @return coste de una ruta valida para arrancar la poda
     */
    private static long calcularCotaInicial(int[][] mapa) {
        int n = mapa.length;
        long bordeArriba = 0;
        long bordeIzquierda = 0;

        for (int i = 0; i < n; i++) {
            bordeArriba += mapa[0][i];
            bordeIzquierda += mapa[i][0];
        }
        for (int i = 1; i < n; i++) {
            bordeArriba += mapa[i][n - 1];
            bordeIzquierda += mapa[n - 1][i];
        }

        long mejor = Math.min(bordeArriba, bordeIzquierda);

        boolean[][] aux = new boolean[n][n];
        long[] metVoraz = resolverVoraz(mapa, aux);
        if (metVoraz[RUTAS_OPTIMAS] > 0 && metVoraz[COSTE] < mejor) {
            mejor = metVoraz[COSTE];
        }
        return mejor;
    }

    /**
     * Indica si una coordenada (f, c) esta dentro de una matriz de lado n.
     *
     * @param f fila
     * @param c columna
     * @param n lado de la matriz
     * @return true si esta en rango
     */
    private static boolean dentroDelMapa(int f, int c, int n) {
        return f >= 0 && f < n && c >= 0 && c < n;
    }

    /**
     * Pone a false todas las posiciones de una matriz booleana.
     *
     * @param m matriz a limpiar
     */
    private static void limpiar(boolean[][] m) {
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m[i].length; j++) {
                m[i][j] = false;
            }
        }
    }

    /**
     * Copia una matriz booleana en otra del mismo tamano.
     *
     * @param origen matriz original
     * @param destino matriz donde se copia
     */
    private static void copiar(boolean[][] origen, boolean[][] destino) {
        for (int i = 0; i < origen.length; i++) {
            for (int j = 0; j < origen[i].length; j++) {
                destino[i][j] = origen[i][j];
            }
        }
    }

    /**
     * Hace la interseccion logica (AND) entre la matriz acumulada y una nueva ruta.
     *
     * @param acumulada matriz acumulada que se modifica
     * @param nueva ruta nueva con la que intersectar
     */
    private static void intersectar(boolean[][] acumulada, boolean[][] nueva) {
        for (int i = 0; i < acumulada.length; i++) {
            for (int j = 0; j < acumulada[i].length; j++) {
                acumulada[i][j] = acumulada[i][j] && nueva[i][j];
            }
        }
    }

    /**
     * Devuelve el valor mas pequeno de toda la matriz.
     *
     * @param mapa matriz de intensidades
     * @return intensidad minima encontrada
     */
    private static int minimoDelMapa(int[][] mapa) {
        int min = mapa[0][0];
        for (int i = 0; i < mapa.length; i++) {
            for (int j = 0; j < mapa[i].length; j++) {
                if (mapa[i][j] < min) {
                    min = mapa[i][j];
                }
            }
        }
        return min;
    }

    /**
     * Cuenta cuantas casillas estan a true en una matriz booleana.
     *
     * @param m matriz booleana
     * @return numero de celdas marcadas
     */
    private static int contarMarcadas(boolean[][] m) {
        int cont = 0;
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m[i].length; j++) {
                if (m[i][j]) {
                    cont++;
                }
            }
        }
        return cont;
    }

    /**
     * Comprueba si dos ejecuciones obtuvieron el mismo coste, mismo K y misma interseccion.
     *
     * @param interA primera interseccion
     * @param metA primeras metricas
     * @param interB segunda interseccion
     * @param metB segundas metricas
     * @return true si coinciden en todo
     */
    private static boolean sonIguales(boolean[][] interA, long[] metA,
                                      boolean[][] interB, long[] metB) {
        if (metA[COSTE] != metB[COSTE] || metA[RUTAS_OPTIMAS] != metB[RUTAS_OPTIMAS]) {
            return false;
        }
        for (int i = 0; i < interA.length; i++) {
            for (int j = 0; j < interA[i].length; j++) {
                if (interA[i][j] != interB[i][j]) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Extrae la esquina superior izquierda de tamano tam x tam de un mapa.
     *
     * @param mapa matriz original
     * @param tam lado de la submatriz
     * @return nueva submatriz cuadrada
     */
    private static int[][] sacarSubmatriz(int[][] mapa, int tam) {
        int[][] sub = new int[tam][tam];
        for (int i = 0; i < tam; i++) {
            for (int j = 0; j < tam; j++) {
                sub[i][j] = mapa[i][j];
            }
        }
        return sub;
    }
}
