/**
 * Problema 2 de la EPD 9: Los Corredores Vigilados por Anya.
 *
 * Determina la interseccion de las celdas de todas las rutas simples de coste minimo
 * desde (0,0) hasta (N-1,N-1), incluyendo inicio y destino. Las intensidades 0 no
 * autorizan repetir celdas.
 *
 * Metodos principales:
 * 1. resolverSinPoda: backtracking exhaustivo (referencia exacta; solo ligeramente
 *    mas rapido en mapas diminutos N = 2 o 3 por tener menor sobrecarga).
 * 2. resolverConPoda: backtracking hibrido con cota inicial voraz, ordenacion local
 *    de vecinos y poda exacta por cota inferior admisible Manhattan (metodo elegido;
 *    superior a partir de N >= 4 al eliminar ~98% de los estados explorados).
 */
public class CorredoresVigilados {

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
    /** Vueltas cronometradas para calcular el minimo (vuelta menor) y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /**
     * Valida que el mapa sea cuadrado (N x N), no vacio y sin intensidades negativas.
     *
     * @param mapa matriz de intensidades
     * @throws IllegalArgumentException si el mapa no cumple el formato
     */
    public static void validarMapa(int[][] mapa) {
        if (mapa == null || mapa.length == 0) {
            throw new IllegalArgumentException("El mapa no puede estar vacio.");
        }
        int n = mapa.length;
        for (int i = 0; i < n; i++) {
            if (mapa[i] == null || mapa[i].length != n) {
                throw new IllegalArgumentException("El mapa debe ser cuadrado N x N.");
            }
            for (int j = 0; j < n; j++) {
                if (mapa[i][j] < 0) {
                    throw new IllegalArgumentException("Intensidad negativa en (" + i + "," + j + ").");
                }
            }
        }
    }

    // --- Metodo 1: Backtracking sin poda (referencia exacta) ---

    /**
     * Enumera todos los caminos simples de (0,0) a (N-1,N-1) sin poda por coste,
     * acumulando la interseccion de las rutas optimas en O(N^2) de memoria auxiliar.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se guarda la interseccion resultante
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
     * Recorrido recursivo exhaustivo sin poda por coste.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado del camino parcial
     * @param visitado celdas ya usadas en la rama actual
     * @param interseccion interseccion acumulada de las rutas optimas
     * @param metricas contadores de ejecucion
     */
    private static void btSinPoda(int[][] mapa, int f, int c, long costeActual,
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
                visitado[nf][nc] = true;
                btSinPoda(mapa, nf, nc, costeActual + mapa[nf][nc], visitado, interseccion, metricas);
                visitado[nf][nc] = false;
            }
        }
    }

    // --- Metodo 2: Backtracking con poda admisible (metodo elegido) ---

    /**
     * Resuelve el problema de forma exacta mediante backtracking con cota superior
     * inicial (caminos en L + voraz), ordenacion local de vecinos y poda estricta
     * por cota inferior admisible Manhattan.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param interseccion matriz booleana donde se guarda la interseccion resultante
     * @return array de 5 posiciones con las metricas de la ejecucion
     */
    public static long[] resolverConPoda(int[][] mapa, boolean[][] interseccion) {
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
        btConPoda(mapa, 0, 0, mapa[0][0], minMapa, visitado, interseccion, metricas);
        return metricas;
    }

    /**
     * Recorrido recursivo con ordenacion local de vecinos y poda por cota inferior admisible.
     *
     * @param mapa matriz de intensidades
     * @param f fila actual
     * @param c columna actual
     * @param costeActual coste acumulado hasta (f, c)
     * @param minMapa intensidad minima de todo el mapa
     * @param visitado celdas ya usadas en la rama actual
     * @param interseccion interseccion acumulada de las rutas optimas
     * @param metricas contadores de ejecucion
     */
    private static void btConPoda(int[][] mapa, int f, int c, long costeActual, int minMapa,
                                  boolean[][] visitado, boolean[][] interseccion, long[] metricas) {
        int n = mapa.length;
        metricas[ESTADOS]++;

        if (f == n - 1 && c == n - 1) {
            metricas[CAMINOS]++;
            actualizarOptimo(costeActual, visitado, interseccion, metricas);
            return;
        }

        // Guardamos y ordenamos los vecinos validos (hasta 4) por menor intensidad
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

            long cotaRestante = 0;
            if (nf != n - 1 || nc != n - 1) {
                int distManhattan = (n - 1 - nf) + (n - 1 - nc);
                cotaRestante = (long) (distManhattan - 1) * minMapa + costeDestino;
            }

            // Poda estricta (>): nunca descarta rutas empatadas con el optimo
            if (nuevoCoste + cotaRestante > metricas[COSTE]) {
                metricas[PODAS]++;
                continue;
            }

            visitado[nf][nc] = true;
            btConPoda(mapa, nf, nc, nuevoCoste, minMapa, visitado, interseccion, metricas);
            visitado[nf][nc] = false;
        }
    }

    // --- Verificacion, visualizacion y generacion de filas para comparacion.csv ---

    /**
     * Comprueba que ambos metodos coinciden en coste minimo, numero K de rutas
     * y matriz de interseccion.
     *
     * @param interA interseccion de referencia
     * @param metA metricas de referencia
     * @param interB interseccion a verificar
     * @param metB metricas a verificar
     * @param etiqueta nombre de la prueba
     * @throws IllegalStateException si hay alguna discrepancia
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
     * Ejecuta el Problema 2 completo (mapa oficial 4x4, verificacion en instancia pequena
     * y medicion de escalabilidad para N = 2, 3, 4) y devuelve las filas CSV generadas.
     *
     * @param mapaOficial mapa 4x4 cargado desde datos/mapa.csv
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras
     * @return array de filas CSV listas para incluir en datos/comparacion.csv
     */
    public static String[] ejecutarYComparar(int[][] mapaOficial, int[] alimento, int[][] camaras) {
        int n = mapaOficial.length;

        // 1. Mapa oficial 4x4 (verificando equivalencia sin poda vs con poda)
        boolean[][] interSin = new boolean[n][n];
        long[] metSin = resolverSinPoda(mapaOficial, interSin);

        boolean[][] interCon = new boolean[n][n];
        long[] metCon = resolverConPoda(mapaOficial, interCon);

        comprobarIgualdad(interSin, metSin, interCon, metCon, "P2 mapa oficial 4x4");

        mostrarMapaResultado("PROBLEMA 2: Los Corredores Vigilados por Anya (Mapa 4x4)",
                mapaOficial, interCon, metCon, alimento, camaras);

        // 2. Instancia pequena verificable (3x3 con K=2 rutas empatadas y 3x3 con ceros)
        verificarInstanciasPequenas();

        // 3. Escalabilidad N = 2, 3, 4 (con y sin poda, tras 3 iteraciones de calentamiento JVM)
        int[][][] mapas = {
                sacarSubmatriz(mapaOficial, 2),
                sacarSubmatriz(mapaOficial, 3),
                mapaOficial,
                {
                        {1, 1, 5, 5},
                        {1, 1, 1, 5},
                        {5, 1, 1, 1},
                        {5, 5, 1, 1}
                }
        };
        String[] nombres = {
                "submapa_2x2",
                "submapa_3x3",
                "mapa_oficial_4x4",
                "mapa_empates_4x4"
        };

        String[] filasCSV = new String[mapas.length * 2];
        int idx = 0;

        for (int i = 0; i < mapas.length; i++) {
            int[][] m = mapas[i];
            int tam = m.length;

            boolean[][] iSin = new boolean[tam][tam];
            long[] mSin = resolverSinPoda(m, iSin);
            boolean[][] iCon = new boolean[tam][tam];
            long[] mCon = resolverConPoda(m, iCon);
            comprobarIgualdad(iSin, mSin, iCon, mCon, "P2 " + nombres[i]);

            long[] tSin = medirTiempos(m, false);
            long[] tCon = medirTiempos(m, true);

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
     * Verifica dos instancias pequenas comprobables a mano: un 3x3 con K = 2 rutas empatadas
     * y un 3x3 con celdas de valor 0 (comprobando que no se repiten celdas).
     */
    private static void verificarInstanciasPequenas() {
        int[][] mapaEmpate = {
                {1, 1, 1},
                {1, 9, 1},
                {1, 1, 1}
        };
        boolean[][] i1 = new boolean[3][3];
        long[] m1 = resolverSinPoda(mapaEmpate, i1);
        boolean[][] i2 = new boolean[3][3];
        long[] m2 = resolverConPoda(mapaEmpate, i2);
        comprobarIgualdad(i1, m1, i2, m2, "P2 3x3 empate");
        if (m2[COSTE] != 5 || m2[RUTAS_OPTIMAS] != 2 || contarMarcadas(i2) != 2) {
            throw new IllegalStateException("Fallo en instancia verificable P2 (3x3 empate).");
        }

        int[][] mapaCeros = {
                {1, 0, 5},
                {5, 0, 0},
                {5, 0, 1}
        };
        boolean[][] j1 = new boolean[3][3];
        long[] n1 = resolverSinPoda(mapaCeros, j1);
        boolean[][] j2 = new boolean[3][3];
        long[] n2 = resolverConPoda(mapaCeros, j2);
        comprobarIgualdad(j1, n1, j2, n2, "P2 3x3 ceros");
        if (n2[COSTE] != 2 || n2[RUTAS_OPTIMAS] != 2 || contarMarcadas(j2) != 4) {
            throw new IllegalStateException("Fallo en instancia verificable P2 (3x3 ceros).");
        }
        System.out.println("Verificacion P2 (3x3 empate K=2 y 3x3 con ceros): OK\n");
    }

    /**
     * Calienta la JVM 3 iteraciones y mide VUELTAS_MEDICION ejecuciones en nanosegundos.
     *
     * @param mapa matriz sobre la que medir
     * @param conPoda false para sin poda, true para con poda
     * @return array {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, boolean conPoda) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];

        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            if (conPoda) {
                resolverConPoda(mapa, aux);
            } else {
                resolverSinPoda(mapa, aux);
            }
        }

        long mejor = Long.MAX_VALUE;
        long suma = 0;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long inicio = System.nanoTime();
            if (conPoda) {
                resolverConPoda(mapa, aux);
            } else {
                resolverSinPoda(mapa, aux);
            }
            long tiempo = System.nanoTime() - inicio;
            suma += tiempo;
            if (tiempo < mejor) {
                mejor = tiempo;
            }
        }
        return new long[]{mejor, suma / VUELTAS_MEDICION};
    }

    /**
     * Imprime el mapa con la prioridad oficial I > F > * > C > A > .,
     * las coordenadas de la interseccion, alimento, camaras, coste minimo y K.
     *
     * @param titulo encabezado de la salida
     * @param mapa matriz de intensidades
     * @param interseccion matriz booleana de celdas obligatorias
     * @param metricas array de metricas
     * @param alimento coordenada del alimento (puede ser null)
     * @param camaras coordenadas de las camaras (puede ser null)
     */
    public static void mostrarMapaResultado(String titulo, int[][] mapa, boolean[][] interseccion,
                                            long[] metricas, int[] alimento, int[][] camaras) {
        int n = mapa.length;
        System.out.println("------------------------------------------------------------");
        System.out.println(titulo);
        System.out.println("------------------------------------------------------------");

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

        System.out.println("Coste final: " + metricas[COSTE]);
        System.out.println("Soluciones optimas encontradas (K): " + metricas[RUTAS_OPTIMAS]);
    }

    // --- Metodos auxiliares ---

    /**
     * Resuelve el caso base N = 1.
     *
     * @param mapa matriz 1x1
     * @param interseccion matriz 1x1 de salida
     * @param metricas array de metricas
     * @return metricas rellenas para N = 1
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
     * Actualiza el coste optimo, el contador K y la matriz de interseccion al llegar al destino.
     *
     * @param costeActual coste del camino completado
     * @param visitado celdas de ese camino
     * @param interseccion interseccion acumulada
     * @param metricas contadores de ejecucion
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
     * Calcula una cota superior inicial valida usando los dos bordes en L y una pasada voraz rapida.
     *
     * @param mapa matriz de intensidades
     * @return coste de una ruta simple valida para iniciar la poda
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

        boolean[][] vis = new boolean[n][n];
        int f = 0, c = 0;
        vis[0][0] = true;
        long costeVoraz = mapa[0][0];
        while (f != n - 1 || c != n - 1) {
            int mf = -1, mc = -1, mVal = Integer.MAX_VALUE, mDist = Integer.MAX_VALUE;
            for (int k = 0; k < 4; k++) {
                int nf = f + DF[k];
                int nc = c + DC[k];
                if (dentroDelMapa(nf, nc, n) && !vis[nf][nc]) {
                    int dist = (n - 1 - nf) + (n - 1 - nc);
                    if (mapa[nf][nc] < mVal || (mapa[nf][nc] == mVal && dist < mDist)) {
                        mVal = mapa[nf][nc];
                        mDist = dist;
                        mf = nf;
                        mc = nc;
                    }
                }
            }
            if (mf == -1) {
                return mejor;
            }
            f = mf;
            c = mc;
            vis[f][c] = true;
            costeVoraz += mapa[f][c];
        }
        return Math.min(mejor, costeVoraz);
    }

    /**
     * Compara dos vecinos para explorar antes el de menor intensidad (desempate por distancia al destino).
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

    /**
     * Comprueba si (f, c) esta dentro de una matriz N x N.
     *
     * @param f fila
     * @param c columna
     * @param n lado del mapa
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
     * Copia una matriz booleana en otra.
     *
     * @param origen matriz original
     * @param destino matriz de destino
     */
    private static void copiar(boolean[][] origen, boolean[][] destino) {
        for (int i = 0; i < origen.length; i++) {
            for (int j = 0; j < origen[i].length; j++) {
                destino[i][j] = origen[i][j];
            }
        }
    }

    /**
     * Realiza la interseccion logica (AND) celda a celda entre la acumulada y una ruta nueva.
     *
     * @param acumulada matriz acumulada
     * @param nueva nueva ruta optima
     */
    private static void intersectar(boolean[][] acumulada, boolean[][] nueva) {
        for (int i = 0; i < acumulada.length; i++) {
            for (int j = 0; j < acumulada[i].length; j++) {
                acumulada[i][j] = acumulada[i][j] && nueva[i][j];
            }
        }
    }

    /**
     * Devuelve el valor minimo del mapa.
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
     * Extrae la submatriz superior izquierda de tamano tam x tam.
     *
     * @param mapa matriz original
     * @param tam lado deseado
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
