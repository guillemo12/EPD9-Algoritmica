/**
 * Problema 2 de la EPD 9: Los Corredores Vigilados por Anya.
 *
 * Determina la interseccion de las celdas de todas las rutas simples de coste minimo
 * desde (0,0) hasta (N-1,N-1), incluyendo inicio y destino (los ceros no permiten repetir celdas).
 *
 * Metodos principales:
 * - resolverSinPoda: backtracking exhaustivo (referencia exacta; solo ligeramente mas rapido
 *   en N = 2 o 3 por menor sobrecarga).
 * - resolverConPoda: backtracking con cota inicial voraz, ordenacion local de vecinos y poda
 *   estricta por cota inferior admisible Manhattan (elegido; reduce ~98% de estados en N >= 4).
 */
public class CorredoresVigilados {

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
    /** Vueltas cronometradas para calcular el minimo (vuelta menor) y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /**
     * Resuelve el Problema 2 mediante backtracking sin poda por coste (referencia exacta).
     *
     * @param mapa matriz cuadrada N x N de intensidades no negativas
     * @param interseccion matriz booleana donde se guarda la interseccion resultante
     * @return array de 5 posiciones con las metricas de ejecucion
     */
    public static long[] resolverSinPoda(int[][] mapa, boolean[][] interseccion) {
        return resolver(mapa, interseccion, false);
    }

    /**
     * Resuelve el Problema 2 mediante backtracking con poda exacta por cota admisible Manhattan.
     *
     * @param mapa matriz cuadrada N x N de intensidades no negativas
     * @param interseccion matriz booleana donde se guarda la interseccion resultante
     * @return array de 5 posiciones con las metricas de ejecucion
     */
    public static long[] resolverConPoda(int[][] mapa, boolean[][] interseccion) {
        return resolver(mapa, interseccion, true);
    }

    /**
     * Implementacion unificada del backtracking exacto con o sin poda.
     *
     * @param mapa matriz cuadrada N x N de intensidades no negativas
     * @param interseccion matriz booleana donde se acumula la interseccion
     * @param usarPoda true para activar poda admisible y ordenacion; false para sin poda
     * @return array de 5 posiciones con las metricas de ejecucion
     */
    private static long[] resolver(int[][] mapa, boolean[][] interseccion, boolean usarPoda) {
        RutaMaestra.validarMapa(mapa);
        int n = mapa.length;
        limpiar(interseccion);

        long[] met = new long[5];
        if (n == 1) {
            interseccion[0][0] = true;
            met[COSTE] = mapa[0][0];
            met[RUTAS_OPTIMAS] = met[ESTADOS] = met[CAMINOS] = 1;
            return met;
        }

        int minMapa = usarPoda ? minimoDelMapa(mapa) : 0;
        met[COSTE] = usarPoda ? calcularCotaInicial(mapa) : Long.MAX_VALUE;

        boolean[][] visitado = new boolean[n][n];
        visitado[0][0] = true;
        bt(mapa, 0, 0, mapa[0][0], minMapa, usarPoda, visitado, interseccion, met);
        return met;
    }

    /**
     * Recorrido recursivo en profundidad con opcion de ordenacion local y poda admisible.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado hasta (f, c)
     * @param minMapa intensidad minima del mapa (usada para la cota Manhattan)
     * @param usarPoda indica si se aplica ordenacion local y poda estricta
     * @param visitado celdas ya usadas en la rama actual
     * @param interseccion interseccion acumulada de las rutas optimas
     * @param met contadores de ejecucion
     */
    private static void bt(int[][] mapa, int f, int c, long costeActual, int minMapa, boolean usarPoda,
                           boolean[][] visitado, boolean[][] interseccion, long[] met) {
        int n = mapa.length;
        met[ESTADOS]++;

        if (f == n - 1 && c == n - 1) {
            met[CAMINOS]++;
            if (met[RUTAS_OPTIMAS] == 0 || costeActual < met[COSTE]) {
                met[COSTE] = costeActual;
                met[RUTAS_OPTIMAS] = 1;
                copiar(visitado, interseccion);
            } else if (costeActual == met[COSTE]) {
                met[RUTAS_OPTIMAS]++;
                intersectar(interseccion, visitado);
            }
            return;
        }

        // Recopilar vecinos validos (hasta 4) y ordenarlos si la poda esta activa
        int[] candF = new int[4], candC = new int[4];
        int numCand = 0;
        for (int k = 0; k < 4; k++) {
            int nf = f + RutaMaestra.DF[k], nc = c + RutaMaestra.DC[k];
            if (nf >= 0 && nf < n && nc >= 0 && nc < n && !visitado[nf][nc]) {
                candF[numCand] = nf;
                candC[numCand] = nc;
                numCand++;
            }
        }
        if (usarPoda) {
            for (int i = 1; i < numCand; i++) {
                int tf = candF[i], tc = candC[i], j = i - 1;
                while (j >= 0 && esPeorVecino(mapa, candF[j], candC[j], tf, tc)) {
                    candF[j + 1] = candF[j];
                    candC[j + 1] = candC[j];
                    j--;
                }
                candF[j + 1] = tf;
                candC[j + 1] = tc;
            }
        }

        int costeDest = mapa[n - 1][n - 1];
        for (int i = 0; i < numCand; i++) {
            int nf = candF[i], nc = candC[i];
            long nuevoCoste = costeActual + mapa[nf][nc];
            if (usarPoda) {
                long cota = (nf == n - 1 && nc == n - 1) ? 0
                        : (long) ((n - 1 - nf) + (n - 1 - nc) - 1) * minMapa + costeDest;
                // Poda estricta (>): nunca descarta rutas empatadas ni con ceros
                if (nuevoCoste + cota > met[COSTE]) {
                    met[PODAS]++;
                    continue;
                }
            }
            visitado[nf][nc] = true;
            bt(mapa, nf, nc, nuevoCoste, minMapa, usarPoda, visitado, interseccion, met);
            visitado[nf][nc] = false;
        }
    }

    /**
     * Comprueba que dos ejecuciones coinciden en coste minimo, K y matriz de interseccion.
     *
     * @param interA interseccion de referencia
     * @param metA metricas de referencia
     * @param interB interseccion a comprobar
     * @param metB metricas a comprobar
     * @param etiqueta nombre de la prueba
     * @throws IllegalStateException si existe alguna discrepancia entre ambos resultados
     */
    public static void comprobarIgualdad(boolean[][] interA, long[] metA,
                                         boolean[][] interB, long[] metB, String etiqueta) {
        if (metA[COSTE] != metB[COSTE] || metA[RUTAS_OPTIMAS] != metB[RUTAS_OPTIMAS]) {
            throw new IllegalStateException("Discrepancia en coste o K en: " + etiqueta);
        }
        for (int i = 0; i < interA.length; i++) {
            for (int j = 0; j < interA[i].length; j++) {
                if (interA[i][j] != interB[i][j]) {
                    throw new IllegalStateException("Discrepancia en interseccion en: " + etiqueta);
                }
            }
        }
    }

    /**
     * Ejecuta el Problema 2 (mapa oficial 4x4, verificacion en instancias pequenas y
     * escalabilidad N = 2, 3, 4) y devuelve las filas CSV para datos/comparacion.csv.
     *
     * @param mapaOficial mapa 4x4 cargado desde datos/mapa.csv
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras
     * @return filas CSV generadas por el Problema 2
     */
    public static String[] ejecutarYComparar(int[][] mapaOficial, int[] alimento, int[][] camaras) {
        int n = mapaOficial.length;
        boolean[][] interSin = new boolean[n][n], interCon = new boolean[n][n];
        long[] metSin = resolverSinPoda(mapaOficial, interSin);
        long[] metCon = resolverConPoda(mapaOficial, interCon);
        comprobarIgualdad(interSin, metSin, interCon, metCon, "P2 mapa oficial 4x4");

        VisualizadorMapa.mostrarSeleccion(
                "Problema 2 - Los Corredores Vigilados por Anya (Backtracking con poda)",
                mapaOficial, interCon, true, alimento, camaras,
                "Celdas obligatorias: ", ", ", metCon[COSTE], metCon[RUTAS_OPTIMAS]);

        verificarInstanciasPequenas();

        int[][][] mapas = {
                ComparativaRutaMaestra.extraerSubmapa(mapaOficial, 2),
                ComparativaRutaMaestra.extraerSubmapa(mapaOficial, 3),
                mapaOficial,
                {{1, 1, 5, 5}, {1, 1, 1, 5}, {5, 1, 1, 1}, {5, 5, 1, 1}}
        };
        String[] nombres = {"submapa_2x2", "submapa_3x3", "mapa_oficial_4x4", "mapa_empates_4x4"};

        String[] filasCSV = new String[mapas.length * 2];
        int idx = 0;
        for (int i = 0; i < mapas.length; i++) {
            int[][] m = mapas[i];
            int tam = m.length;
            boolean[][] iSin = new boolean[tam][tam], iCon = new boolean[tam][tam];
            long[] mSin = resolverSinPoda(m, iSin), mCon = resolverConPoda(m, iCon);
            comprobarIgualdad(iSin, mSin, iCon, mCon, "P2 " + nombres[i]);

            long[] tSin = medirTiempos(m, false), tCon = medirTiempos(m, true);
            filasCSV[idx++] = "P2," + nombres[i] + "," + tam + ",Backtracking_Sin_Poda,"
                    + mSin[COSTE] + "," + mSin[RUTAS_OPTIMAS] + "," + mSin[ESTADOS] + ","
                    + mSin[PODAS] + "," + tSin[0] + "," + tSin[1];
            filasCSV[idx++] = "P2," + nombres[i] + "," + tam + ",Backtracking_Con_Poda,"
                    + mCon[COSTE] + "," + mCon[RUTAS_OPTIMAS] + "," + mCon[ESTADOS] + ","
                    + mCon[PODAS] + "," + tCon[0] + "," + tCon[1];
        }
        return filasCSV;
    }

    /**
     * Verifica dos mapas 3x3 comprobables a mano: empate K = 2 y mapa con ceros sin repetir celdas.
     *
     * @throws IllegalStateException si alguna verificacion no devuelve el resultado esperado
     */
    private static void verificarInstanciasPequenas() {
        int[][] mEmp = {{1, 1, 1}, {1, 9, 1}, {1, 1, 1}};
        boolean[][] i1 = new boolean[3][3], i2 = new boolean[3][3];
        long[] r1 = resolverSinPoda(mEmp, i1), r2 = resolverConPoda(mEmp, i2);
        comprobarIgualdad(i1, r1, i2, r2, "P2 3x3 empate");
        if (r2[COSTE] != 5 || r2[RUTAS_OPTIMAS] != 2 || contarMarcadas(i2) != 2) {
            throw new IllegalStateException("Fallo en verificacion P2 (3x3 empate).");
        }

        int[][] mCer = {{1, 0, 5}, {5, 0, 0}, {5, 0, 1}};
        boolean[][] j1 = new boolean[3][3], j2 = new boolean[3][3];
        long[] s1 = resolverSinPoda(mCer, j1), s2 = resolverConPoda(mCer, j2);
        comprobarIgualdad(j1, s1, j2, s2, "P2 3x3 ceros");
        if (s2[COSTE] != 2 || s2[RUTAS_OPTIMAS] != 2 || contarMarcadas(j2) != 4) {
            throw new IllegalStateException("Fallo en verificacion P2 (3x3 ceros).");
        }
        System.out.println("Verificacion P2 (3x3 empate K=2 y 3x3 con ceros): OK\n");
    }

    /**
     * Calienta la JVM 3 iteraciones y cronometra 20 ejecuciones con System.nanoTime().
     *
     * @param mapa matriz sobre la que medir
     * @param conPoda false para sin poda, true para con poda
     * @return array {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, boolean conPoda) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];
        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            resolver(mapa, aux, conPoda);
        }
        long mejor = Long.MAX_VALUE, suma = 0;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long t0 = System.nanoTime();
            resolver(mapa, aux, conPoda);
            long dt = System.nanoTime() - t0;
            suma += dt;
            if (dt < mejor) {
                mejor = dt;
            }
        }
        return new long[]{mejor, suma / VUELTAS_MEDICION};
    }

    /**
     * Calcula una cota superior inicial valida comparando los dos bordes en L y la ruta
     * voraz Derecha/Abajo de RutaMaestra.
     *
     * @param mapa matriz de intensidades
     * @return coste de una ruta simple valida para arrancar la poda
     */
    private static long calcularCotaInicial(int[][] mapa) {
        int n = mapa.length;
        long borde1 = 0, borde2 = 0;
        for (int i = 0; i < n; i++) {
            borde1 += mapa[0][i];
            borde2 += mapa[i][0];
        }
        for (int i = 1; i < n; i++) {
            borde1 += mapa[i][n - 1];
            borde2 += mapa[n - 1][i];
        }
        long[] costeVoraz = new long[1];
        RutaMaestra.calcularRutaInicialDerechaAbajo(mapa, costeVoraz);
        return Math.min(Math.min(borde1, borde2), costeVoraz[0]);
    }

    /**
     * Compara dos vecinos candidatos por menor intensidad y desempate por menor distancia Manhattan.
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
        return (f1 + c1) < (f2 + c2);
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
     * @param orig matriz original
     * @param dest matriz destino
     */
    private static void copiar(boolean[][] orig, boolean[][] dest) {
        for (int i = 0; i < orig.length; i++) {
            for (int j = 0; j < orig[i].length; j++) {
                dest[i][j] = orig[i][j];
            }
        }
    }

    /**
     * Realiza el AND logico celda a celda entre la interseccion acumulada y una ruta nueva.
     *
     * @param acum matriz acumulada modificada in situ
     * @param nueva nueva ruta optima encontrada
     */
    private static void intersectar(boolean[][] acum, boolean[][] nueva) {
        for (int i = 0; i < acum.length; i++) {
            for (int j = 0; j < acum[i].length; j++) {
                acum[i][j] = acum[i][j] && nueva[i][j];
            }
        }
    }

    /**
     * Devuelve la intensidad minima existente en todo el mapa.
     *
     * @param mapa matriz de intensidades
     * @return valor minimo encontrado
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
     * Cuenta cuantas celdas estan a true en una matriz booleana.
     *
     * @param m matriz booleana
     * @return numero total de celdas marcadas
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
}
