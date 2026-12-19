/**
 * Problema 3 de la EPD 9: La Colonia Suprema (Subset Sum).
 *
 * Busca subconjuntos de celdas del mapa cuya suma de intensidades sea exactamente M
 * (entero no negativo). Cada celda se identifica por su coordenada y solo puede
 * seleccionarse una vez; para M = 0 se admite el subconjunto vacio.
 *
 * Metodos principales:
 * 1. buscarUnaSolucion: se detiene al hallar el primer subconjunto valido.
 * 2. buscarTodasSoluciones: enumera todos los subconjuntos que suman M (decidiendo
 *    todos los elementos para contar bien las combinaciones con celdas de valor 0).
 *    Con poda + ordenacion descendente reduce ~98,7% los estados en N = 4 (M = 15).
 */
public class ColoniaSuprema {

    /** Objetivo de suma de referencia indicado en la EPD 9. */
    public static final int M_REFERENCIA = 15;

    /** Indice del numero de soluciones encontradas en el array de metricas. */
    public static final int SOLUCIONES = 0;
    /** Indice del total de estados/llamadas recursivas exploradas. */
    public static final int ESTADOS = 1;
    /** Indice del total de ramas podadas. */
    public static final int PODAS = 2;

    /** Iteraciones de calentamiento de la JVM indicadas en la EPD 9. */
    private static final int CALENTAMIENTO_JVM = 3;
    /** Vueltas cronometradas para calcular el minimo (vuelta menor) y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /**
     * Valida que el mapa sea cuadrado (N x N) con valores no negativos y que M &gt;= 0.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @throws IllegalArgumentException si los datos no son validos
     */
    public static void validarEntrada(int[][] mapa, int m) {
        if (mapa == null || mapa.length == 0) {
            throw new IllegalArgumentException("El mapa no puede estar vacio.");
        }
        if (m < 0) {
            throw new IllegalArgumentException("El valor M debe ser no negativo.");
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

    // --- Metodo 1: Buscar UNA solucion ---

    /**
     * Busca un subconjunto de celdas del mapa cuya suma sea exactamente M y se detiene
     * al encontrar la primera solucion.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana donde se marca el subconjunto encontrado
     * @param usarPoda true para activar podas y ordenacion descendente; false para sin poda
     * @return array de metricas {soluciones, estados, podas}
     */
    public static long[] buscarUnaSolucion(int[][] mapa, int m, boolean[][] seleccion, boolean usarPoda) {
        validarEntrada(mapa, m);
        limpiar(seleccion);
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        int sumaTotal = aplanarMapa(mapa, valores, filas, cols);

        if (usarPoda) {
            ordenarDescendente(valores, filas, cols);
            if (sumaTotal < m) {
                metricas[PODAS]++;
                return metricas;
            }
        }

        boolean[] x = new boolean[total];
        if (btUna(valores, m, 0, 0, sumaTotal, x, usarPoda, metricas)) {
            metricas[SOLUCIONES] = 1;
            volcarSeleccion(x, filas, cols, seleccion);
        }
        return metricas;
    }

    /**
     * Recursion de backtracking para encontrar una unica solucion.
     *
     * @param v vector de intensidades
     * @param m suma objetivo
     * @param k etapa actual
     * @param sumaActual suma acumulada hasta k
     * @param resto suma de los elementos desde k hasta el final
     * @param x vector binario de decision
     * @param usarPoda indica si se aplican podas por exceso y defecto
     * @param metricas contadores de ejecucion
     * @return true si encuentra una solucion valida
     */
    private static boolean btUna(int[] v, int m, int k, int sumaActual, int resto,
                                 boolean[] x, boolean usarPoda, long[] metricas) {
        metricas[ESTADOS]++;
        if (sumaActual == m) {
            return true;
        }
        if (k == v.length) {
            return false;
        }

        int nuevoResto = resto - v[k];

        if (!usarPoda || sumaActual + v[k] <= m) {
            x[k] = true;
            if (btUna(v, m, k + 1, sumaActual + v[k], nuevoResto, x, usarPoda, metricas)) {
                return true;
            }
            x[k] = false;
        } else {
            metricas[PODAS]++;
        }

        if (!usarPoda || sumaActual + nuevoResto >= m) {
            x[k] = false;
            return btUna(v, m, k + 1, sumaActual, nuevoResto, x, usarPoda, metricas);
        } else {
            metricas[PODAS]++;
            return false;
        }
    }

    // --- Metodo 2: Buscar TODAS las soluciones ---

    /**
     * Enumera todos los subconjuntos cuya suma sea exactamente M, decidiendo todos
     * los elementos hasta el final para contar bien las combinaciones con celdas de valor 0.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param ejemplo matriz opcional para guardar la primera solucion hallada (puede ser null)
     * @param usarPoda true para activar podas y ordenacion descendente; false para sin poda
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    public static long[] buscarTodasSoluciones(int[][] mapa, int m, boolean[][] ejemplo, boolean usarPoda) {
        validarEntrada(mapa, m);
        if (ejemplo != null) {
            limpiar(ejemplo);
        }
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        int sumaTotal = aplanarMapa(mapa, valores, filas, cols);

        if (usarPoda) {
            ordenarDescendente(valores, filas, cols);
            if (sumaTotal < m) {
                metricas[PODAS]++;
                return metricas;
            }
        }

        boolean[] x = new boolean[total];
        btTodas(valores, filas, cols, m, 0, 0, sumaTotal, x, ejemplo, usarPoda, metricas);
        return metricas;
    }

    /**
     * Recursion de backtracking para contar todas las soluciones validas.
     *
     * @param v vector de intensidades
     * @param filas filas originales de cada celda
     * @param cols columnas originales de cada celda
     * @param m suma objetivo
     * @param k etapa actual
     * @param sumaActual suma acumulada
     * @param resto suma de los elementos restantes
     * @param x vector binario de decision
     * @param ejemplo matriz opcional para guardar la primera solucion
     * @param usarPoda indica si se aplican podas por exceso y defecto
     * @param metricas contadores de ejecucion
     */
    private static void btTodas(int[] v, int[] filas, int[] cols, int m, int k,
                                int sumaActual, int resto, boolean[] x,
                                boolean[][] ejemplo, boolean usarPoda, long[] metricas) {
        metricas[ESTADOS]++;
        if (k == v.length) {
            if (sumaActual == m) {
                metricas[SOLUCIONES]++;
                if (metricas[SOLUCIONES] == 1 && ejemplo != null) {
                    volcarSeleccion(x, filas, cols, ejemplo);
                }
            }
            return;
        }

        int nuevoResto = resto - v[k];

        if (!usarPoda || sumaActual + v[k] <= m) {
            x[k] = true;
            btTodas(v, filas, cols, m, k + 1, sumaActual + v[k], nuevoResto, x, ejemplo, usarPoda, metricas);
            x[k] = false;
        } else {
            metricas[PODAS]++;
        }

        if (!usarPoda || sumaActual + nuevoResto >= m) {
            x[k] = false;
            btTodas(v, filas, cols, m, k + 1, sumaActual, nuevoResto, x, ejemplo, usarPoda, metricas);
        } else {
            metricas[PODAS]++;
        }
    }

    // --- Verificacion, visualizacion y generacion de filas para comparacion.csv ---

    /**
     * Comprueba que las celdas marcadas en seleccion suman exactamente M.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param seleccion celdas marcadas
     * @param encontrada indica si el algoritmo reporto solucion
     * @param etiqueta nombre de la prueba
     * @throws IllegalStateException si la suma no coincide con M
     */
    public static void verificarSolucion(int[][] mapa, int m, boolean[][] seleccion,
                                         boolean encontrada, String etiqueta) {
        if (!encontrada) {
            return;
        }
        int suma = 0;
        for (int i = 0; i < mapa.length; i++) {
            for (int j = 0; j < mapa.length; j++) {
                if (seleccion[i][j]) {
                    suma += mapa[i][j];
                }
            }
        }
        if (suma != m) {
            throw new IllegalStateException("Suma incorrecta en " + etiqueta + ": esperada " + m + ", obtenida " + suma);
        }
    }

    /**
     * Ejecuta el Problema 3 completo (una solucion y todas las soluciones sobre el mapa 4x4
     * con M = 15, instancias pequenas verificables y comparativa con/sin poda para N = 2, 3, 4)
     * y devuelve las filas CSV generadas.
     *
     * @param mapaOficial mapa 4x4 cargado desde datos/mapa.csv
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras
     * @return array de filas CSV listas para incluir en datos/comparacion.csv
     */
    public static String[] ejecutarYComparar(int[][] mapaOficial, int[] alimento, int[][] camaras) {
        int n = mapaOficial.length;

        // 1. Una solucion y todas las soluciones para M = 15 en el mapa oficial 4x4
        boolean[][] selUna = new boolean[n][n];
        long[] metUna = buscarUnaSolucion(mapaOficial, M_REFERENCIA, selUna, true);
        verificarSolucion(mapaOficial, M_REFERENCIA, selUna, metUna[SOLUCIONES] == 1, "P3 una solucion 4x4");

        long[] metTodasSin = buscarTodasSoluciones(mapaOficial, M_REFERENCIA, null, false);
        long[] metTodasCon = buscarTodasSoluciones(mapaOficial, M_REFERENCIA, null, true);
        if (metTodasSin[SOLUCIONES] != metTodasCon[SOLUCIONES]) {
            throw new IllegalStateException("Discrepancia en P3 todas las soluciones para M=" + M_REFERENCIA);
        }

        mostrarMapaSubconjunto("PROBLEMA 3: La Colonia Suprema (Mapa 4x4, M=" + M_REFERENCIA + ")",
                mapaOficial, selUna, M_REFERENCIA, metTodasCon[SOLUCIONES], alimento, camaras);

        // 2. Instancias pequenas verificables (M = 0 vacio, celdas con valor 0, caso imposible)
        verificarInstanciasPequenas();

        // 3. Escalabilidad N = 2, 3, 4 (con y sin poda, tras 3 iteraciones de calentamiento JVM)
        int[][][] mapas = {
                sacarSubmatriz(mapaOficial, 2),
                sacarSubmatriz(mapaOficial, 3),
                mapaOficial
        };
        int[] objetivos = {11, M_REFERENCIA, M_REFERENCIA};
        String[] nombres = {
                "submapa_2x2_M11",
                "submapa_3x3_M15",
                "mapa_oficial_4x4_M15"
        };

        String[] filasCSV = new String[mapas.length * 4];
        int idx = 0;

        for (int i = 0; i < mapas.length; i++) {
            int[][] mapa = mapas[i];
            int tam = mapa.length;
            int m = objetivos[i];

            boolean[][] s1 = new boolean[tam][tam];
            long[] uSin = buscarUnaSolucion(mapa, m, s1, false);
            verificarSolucion(mapa, m, s1, uSin[SOLUCIONES] == 1, "P3 " + nombres[i] + " una sin poda");

            boolean[][] s2 = new boolean[tam][tam];
            long[] uCon = buscarUnaSolucion(mapa, m, s2, true);
            verificarSolucion(mapa, m, s2, uCon[SOLUCIONES] == 1, "P3 " + nombres[i] + " una con poda");

            long[] tSin = buscarTodasSoluciones(mapa, m, null, false);
            long[] tCon = buscarTodasSoluciones(mapa, m, null, true);
            if (tSin[SOLUCIONES] != tCon[SOLUCIONES]) {
                throw new IllegalStateException("Discrepancia en P3 " + nombres[i]);
            }

            long[] tmUSin = medirTiempos(mapa, m, false, false);
            long[] tmUCon = medirTiempos(mapa, m, false, true);
            long[] tmTSin = medirTiempos(mapa, m, true, false);
            long[] tmTCon = medirTiempos(mapa, m, true, true);

            filasCSV[idx++] = "P3," + nombres[i] + "," + tam + ",UnaSol_Sin_Poda,"
                    + m + "," + uSin[SOLUCIONES] + "," + uSin[ESTADOS] + "," + uSin[PODAS] + ","
                    + tmUSin[0] + "," + tmUSin[1];
            filasCSV[idx++] = "P3," + nombres[i] + "," + tam + ",UnaSol_Con_Poda,"
                    + m + "," + uCon[SOLUCIONES] + "," + uCon[ESTADOS] + "," + uCon[PODAS] + ","
                    + tmUCon[0] + "," + tmUCon[1];
            filasCSV[idx++] = "P3," + nombres[i] + "," + tam + ",TodasSol_Sin_Poda,"
                    + m + "," + tSin[SOLUCIONES] + "," + tSin[ESTADOS] + "," + tSin[PODAS] + ","
                    + tmTSin[0] + "," + tmTSin[1];
            filasCSV[idx++] = "P3," + nombres[i] + "," + tam + ",TodasSol_Con_Poda,"
                    + m + "," + tCon[SOLUCIONES] + "," + tCon[ESTADOS] + "," + tCon[PODAS] + ","
                    + tmTCon[0] + "," + tmTCon[1];
        }
        return filasCSV;
    }

    /**
     * Verifica casos pequenos comprobables a mano: M = 0 (vacio), celdas con valor 0 y M imposible.
     */
    private static void verificarInstanciasPequenas() {
        int[][] mapaSinCeros = {{2, 3}, {4, 5}};
        if (buscarTodasSoluciones(mapaSinCeros, 0, null, true)[SOLUCIONES] != 1) {
            throw new IllegalStateException("Fallo en M=0 (debe admitir subconjunto vacio).");
        }
        int[][] mapaConCeros = {{5, 0}, {0, 9}};
        if (buscarTodasSoluciones(mapaConCeros, 5, null, true)[SOLUCIONES] != 4) {
            throw new IllegalStateException("Fallo en prueba con ceros (esperadas 4 soluciones).");
        }
        if (buscarTodasSoluciones(mapaSinCeros, 100, null, true)[SOLUCIONES] != 0) {
            throw new IllegalStateException("Fallo en caso imposible.");
        }
        System.out.println("Verificacion P3 (M=0 vacio, ceros por coordenada y M imposible): OK\n");
    }

    /**
     * Calienta la JVM 3 iteraciones y mide VUELTAS_MEDICION ejecuciones en nanosegundos.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param todas true para todas las soluciones, false para una solucion
     * @param usarPoda true para activar podas, false para sin poda
     * @return array {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, int m, boolean todas, boolean usarPoda) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];

        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            if (todas) {
                buscarTodasSoluciones(mapa, m, null, usarPoda);
            } else {
                buscarUnaSolucion(mapa, m, aux, usarPoda);
            }
        }

        long mejor = Long.MAX_VALUE;
        long suma = 0;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long inicio = System.nanoTime();
            if (todas) {
                buscarTodasSoluciones(mapa, m, null, usarPoda);
            } else {
                buscarUnaSolucion(mapa, m, aux, usarPoda);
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
     * Imprime el mapa marcando con '*' las celdas del subconjunto elegido, sus coordenadas,
     * la suma final (coste) y el numero total de soluciones encontradas.
     *
     * @param titulo encabezado de la salida
     * @param mapa matriz de intensidades
     * @param seleccion matriz booleana del subconjunto ejemplo
     * @param m suma objetivo
     * @param totalSoluciones numero total de subconjuntos que suman M
     * @param alimento coordenada del alimento (puede ser null)
     * @param camaras coordenadas de las camaras (puede ser null)
     */
    public static void mostrarMapaSubconjunto(String titulo, int[][] mapa, boolean[][] seleccion,
                                              int m, long totalSoluciones, int[] alimento, int[][] camaras) {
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
        if (alimento != null && alimento[0] >= 0 && alimento[0] < n && alimento[1] >= 0 && alimento[1] < n) {
            tablero[alimento[0]][alimento[1]] = 'A';
        }
        if (camaras != null) {
            for (int i = 0; i < camaras.length; i++) {
                if (camaras[i][0] >= 0 && camaras[i][0] < n && camaras[i][1] >= 0 && camaras[i][1] < n) {
                    tablero[camaras[i][0]][camaras[i][1]] = 'C';
                }
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (seleccion[i][j]) {
                    tablero[i][j] = '*';
                }
            }
        }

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
        System.out.println("Leyenda: *=Celda seleccionada | C=Camara | A=Alimento | .=Tunel");

        System.out.print("Coordenadas subconjunto (una solucion): ");
        int suma = 0;
        boolean primero = true;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (seleccion[i][j]) {
                    if (!primero) {
                        System.out.print(" + ");
                    }
                    System.out.print("(" + i + "," + j + ")[" + mapa[i][j] + "]");
                    suma += mapa[i][j];
                    primero = false;
                }
            }
        }
        if (primero) {
            System.out.print("{} (vacio)");
        }
        System.out.println();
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
        System.out.println("Coste final (suma objetivo M=" + m + "): " + suma);
        System.out.println("Total de soluciones encontradas: " + totalSoluciones);
    }

    // --- Metodos auxiliares ---

    /**
     * Aplana la matriz N x N en tres arrays paralelos (valores, filas, cols) y devuelve su suma total.
     *
     * @param mapa matriz original
     * @param valores intensidades aplanadas
     * @param filas filas originales
     * @param cols columnas originales
     * @return suma total de intensidades del mapa
     */
    private static int aplanarMapa(int[][] mapa, int[] valores, int[] filas, int[] cols) {
        int n = mapa.length;
        int idx = 0;
        int sumaTotal = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                valores[idx] = mapa[i][j];
                filas[idx] = i;
                cols[idx] = j;
                sumaTotal += mapa[i][j];
                idx++;
            }
        }
        return sumaTotal;
    }

    /**
     * Ordena los tres arrays paralelos de mayor a menor intensidad por insercion directa.
     *
     * @param valores intensidades
     * @param filas filas correspondientes
     * @param cols columnas correspondientes
     */
    private static void ordenarDescendente(int[] valores, int[] filas, int[] cols) {
        for (int i = 1; i < valores.length; i++) {
            int val = valores[i];
            int f = filas[i];
            int c = cols[i];
            int j = i - 1;
            while (j >= 0 && valores[j] < val) {
                valores[j + 1] = valores[j];
                filas[j + 1] = filas[j];
                cols[j + 1] = cols[j];
                j--;
            }
            valores[j + 1] = val;
            filas[j + 1] = f;
            cols[j + 1] = c;
        }
    }

    /**
     * Marca en la matriz seleccion[][] las coordenadas elegidas en el vector x[].
     *
     * @param x vector binario de decision
     * @param filas filas originales
     * @param cols columnas originales
     * @param seleccion matriz de salida
     */
    private static void volcarSeleccion(boolean[] x, int[] filas, int[] cols, boolean[][] seleccion) {
        limpiar(seleccion);
        for (int i = 0; i < x.length; i++) {
            if (x[i]) {
                seleccion[filas[i]][cols[i]] = true;
            }
        }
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
