/**
 * Problema 3 de la EPD 9: La Colonia Suprema (Subset Sum).
 *
 * Busca subconjuntos de celdas del mapa cuya suma sea exactamente M (entero no negativo).
 * Cada celda se identifica por su coordenada y solo puede elegirse una vez; para M = 0
 * se admite el subconjunto vacio.
 *
 * Metodos principales:
 * - buscarUnaSolucion: se detiene al encontrar la primera solucion valida.
 * - buscarTodasSoluciones: enumera todos los subconjuntos que suman M (decidiendo hasta el
 *   final para contar bien las combinaciones con ceros). Con poda + ordenacion descendente
 *   reduce ~98,7% los estados en N = 4 (M = 15).
 */
public class ColoniaSuprema {

    /** Suma objetivo de referencia de la EPD 9. */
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
     * Busca un subconjunto de celdas que sume exactamente M y para en la primera solucion.
     *
     * @param mapa matriz cuadrada N x N de intensidades no negativas
     * @param m suma objetivo (M &gt;= 0)
     * @param seleccion matriz booleana donde se marca el subconjunto encontrado
     * @param usarPoda true para activar podas y ordenacion descendente; false para sin poda
     * @return array de metricas {soluciones, estados, podas}
     */
    public static long[] buscarUnaSolucion(int[][] mapa, int m, boolean[][] seleccion, boolean usarPoda) {
        validarEntrada(mapa, m);
        limpiar(seleccion);
        long[] met = new long[3];

        int total = mapa.length * mapa.length;
        int[] val = new int[total], fil = new int[total], col = new int[total];
        long sumaTotal = aplanarMapa(mapa, val, fil, col);

        if (usarPoda) {
            ordenarDescendente(val, fil, col);
            if (sumaTotal < m) {
                met[PODAS]++;
                return met;
            }
        }
        boolean[] x = new boolean[total];
        if (btUna(val, m, 0, 0L, sumaTotal, x, usarPoda, met)) {
            met[SOLUCIONES] = 1;
            volcarSeleccion(x, fil, col, seleccion);
        }
        return met;
    }

    /**
     * Recursion de backtracking para encontrar una unica solucion.
     *
     * @param v vector de intensidades
     * @param m suma objetivo
     * @param k etapa actual
     * @param suma suma acumulada en long hasta k (evita desbordamiento de int)
     * @param resto suma en long de los elementos pendientes desde k hasta el final
     * @param x vector binario de decision
     * @param usarPoda indica si se aplican podas por exceso y defecto
     * @param met contadores de ejecucion
     * @return true si encuentra una solucion valida
     */
    private static boolean btUna(int[] v, int m, int k, long suma, long resto,
                                 boolean[] x, boolean usarPoda, long[] met) {
        met[ESTADOS]++;
        if (suma == m) {
            return true;
        }
        if (k == v.length) {
            return false;
        }
        long nuevoResto = resto - v[k];
        if (!usarPoda || suma + v[k] <= m) {
            x[k] = true;
            if (btUna(v, m, k + 1, suma + v[k], nuevoResto, x, usarPoda, met)) {
                return true;
            }
            x[k] = false;
        } else {
            met[PODAS]++;
        }
        if (!usarPoda || suma + nuevoResto >= m) {
            x[k] = false;
            return btUna(v, m, k + 1, suma, nuevoResto, x, usarPoda, met);
        }
        met[PODAS]++;
        return false;
    }

    /**
     * Enumera todos los subconjuntos del mapa cuya suma sea exactamente M.
     *
     * @param mapa matriz cuadrada N x N de intensidades no negativas
     * @param m suma objetivo (M &gt;= 0)
     * @param ejemplo matriz opcional para guardar la primera solucion hallada (puede ser null)
     * @param usarPoda true para activar podas y ordenacion descendente; false para sin poda
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    public static long[] buscarTodasSoluciones(int[][] mapa, int m, boolean[][] ejemplo, boolean usarPoda) {
        validarEntrada(mapa, m);
        if (ejemplo != null) {
            limpiar(ejemplo);
        }
        long[] met = new long[3];

        int total = mapa.length * mapa.length;
        int[] val = new int[total], fil = new int[total], col = new int[total];
        long sumaTotal = aplanarMapa(mapa, val, fil, col);

        if (usarPoda) {
            ordenarDescendente(val, fil, col);
            if (sumaTotal < m) {
                met[PODAS]++;
                return met;
            }
        }
        btTodas(val, fil, col, m, 0, 0L, sumaTotal, new boolean[total], ejemplo, usarPoda, met);
        return met;
    }

    /**
     * Recursion de backtracking que decide hasta k == v.length para contar bien los ceros.
     *
     * @param v vector de intensidades
     * @param fil filas originales de cada celda
     * @param col columnas originales de cada celda
     * @param m suma objetivo
     * @param k etapa actual
     * @param suma suma acumulada en long hasta k (evita desbordamiento de int)
     * @param resto suma en long de los elementos pendientes
     * @param x vector binario de decision
     * @param ejemplo matriz opcional para guardar la primera solucion
     * @param usarPoda indica si se aplican podas por exceso y defecto
     * @param met contadores de ejecucion
     */
    private static void btTodas(int[] v, int[] fil, int[] col, int m, int k, long suma, long resto,
                                boolean[] x, boolean[][] ejemplo, boolean usarPoda, long[] met) {
        met[ESTADOS]++;
        if (k == v.length) {
            if (suma == m) {
                met[SOLUCIONES]++;
                if (met[SOLUCIONES] == 1 && ejemplo != null) {
                    volcarSeleccion(x, fil, col, ejemplo);
                }
            }
            return;
        }
        long nuevoResto = resto - v[k];
        if (!usarPoda || suma + v[k] <= m) {
            x[k] = true;
            btTodas(v, fil, col, m, k + 1, suma + v[k], nuevoResto, x, ejemplo, usarPoda, met);
            x[k] = false;
        } else {
            met[PODAS]++;
        }
        if (!usarPoda || suma + nuevoResto >= m) {
            x[k] = false;
            btTodas(v, fil, col, m, k + 1, suma, nuevoResto, x, ejemplo, usarPoda, met);
        } else {
            met[PODAS]++;
        }
    }

    /**
     * Ejecuta el Problema 3 completo (mapa 4x4 con M=15, instancias verificables y
     * escalabilidad N = 2, 3, 4) y devuelve las filas CSV para datos/comparacion.csv.
     *
     * @param mapaOficial mapa 4x4 cargado desde datos/mapa.csv
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras
     * @return filas CSV generadas por el Problema 3
     */
    public static String[] ejecutarYComparar(int[][] mapaOficial, int[] alimento, int[][] camaras) {
        int n = mapaOficial.length;
        boolean[][] selUna = new boolean[n][n];
        long[] metUna = buscarUnaSolucion(mapaOficial, M_REFERENCIA, selUna, true);
        verificarSolucion(mapaOficial, M_REFERENCIA, selUna, metUna[SOLUCIONES] == 1, "P3 una solucion 4x4");

        long[] metTodasSin = buscarTodasSoluciones(mapaOficial, M_REFERENCIA, null, false);
        long[] metTodasCon = buscarTodasSoluciones(mapaOficial, M_REFERENCIA, null, true);
        if (metTodasSin[SOLUCIONES] != metTodasCon[SOLUCIONES]) {
            throw new IllegalStateException("Discrepancia en P3 todas las soluciones.");
        }

        VisualizadorMapa.mostrarSeleccion(
                "Problema 3 - La Colonia Suprema (Subset Sum, M=" + M_REFERENCIA + ")",
                mapaOficial, selUna, false, alimento, camaras,
                "Subconjunto (una solucion): ", " + ", M_REFERENCIA, metTodasCon[SOLUCIONES]);

        verificarInstanciasPequenas();

        int[][][] mapas = {
                ComparativaRutaMaestra.extraerSubmapa(mapaOficial, 2),
                ComparativaRutaMaestra.extraerSubmapa(mapaOficial, 3),
                mapaOficial
        };
        int[] objetivos = {11, M_REFERENCIA, M_REFERENCIA};
        String[] nombres = {"submapa_2x2_M11", "submapa_3x3_M15", "mapa_oficial_4x4_M15"};

        String[] filasCSV = new String[mapas.length * 4];
        int idx = 0;
        for (int i = 0; i < mapas.length; i++) {
            int[][] mapa = mapas[i];
            int tam = mapa.length, m = objetivos[i];

            boolean[][] s1 = new boolean[tam][tam], s2 = new boolean[tam][tam];
            long[] uSin = buscarUnaSolucion(mapa, m, s1, false);
            long[] uCon = buscarUnaSolucion(mapa, m, s2, true);
            verificarSolucion(mapa, m, s1, uSin[SOLUCIONES] == 1, "P3 " + nombres[i]);
            verificarSolucion(mapa, m, s2, uCon[SOLUCIONES] == 1, "P3 " + nombres[i]);

            long[] tSin = buscarTodasSoluciones(mapa, m, null, false);
            long[] tCon = buscarTodasSoluciones(mapa, m, null, true);
            if (tSin[SOLUCIONES] != tCon[SOLUCIONES]) {
                throw new IllegalStateException("Discrepancia en P3 " + nombres[i]);
            }

            long[] tmUSin = medirTiempos(mapa, m, false, false);
            long[] tmUCon = medirTiempos(mapa, m, false, true);
            long[] tmTSin = medirTiempos(mapa, m, true, false);
            long[] tmTCon = medirTiempos(mapa, m, true, true);

            filasCSV[idx++] = filaCSV(nombres[i], tam, m, "UnaSol_Sin_Poda", uSin, tmUSin);
            filasCSV[idx++] = filaCSV(nombres[i], tam, m, "UnaSol_Con_Poda", uCon, tmUCon);
            filasCSV[idx++] = filaCSV(nombres[i], tam, m, "TodasSol_Sin_Poda", tSin, tmTSin);
            filasCSV[idx++] = filaCSV(nombres[i], tam, m, "TodasSol_Con_Poda", tCon, tmTCon);
        }
        return filasCSV;
    }

    /**
     * Valida el mapa reutilizando RutaMaestra y comprueba que M sea no negativo.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @throws IllegalArgumentException si el mapa no es valido o M &lt; 0
     */
    private static void validarEntrada(int[][] mapa, int m) {
        RutaMaestra.validarMapa(mapa);
        if (m < 0) {
            throw new IllegalArgumentException("El valor M debe ser no negativo.");
        }
    }

    /**
     * Verifica que las celdas seleccionadas suman exactamente M.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo esperada
     * @param sel matriz booleana de celdas seleccionadas
     * @param hallada indica si el algoritmo encontro solucion
     * @param tag etiqueta descriptiva para mensajes de error
     * @throws IllegalStateException si la suma no coincide con M
     */
    private static void verificarSolucion(int[][] mapa, int m, boolean[][] sel, boolean hallada, String tag) {
        if (!hallada) {
            return;
        }
        long suma = 0L;
        for (int i = 0; i < mapa.length; i++) {
            for (int j = 0; j < mapa.length; j++) {
                if (sel[i][j]) {
                    suma += mapa[i][j];
                }
            }
        }
        if (suma != m) {
            throw new IllegalStateException("Suma incorrecta en " + tag + ": " + suma + " != " + m);
        }
    }

    /**
     * Comprueba tres casos verificables a mano: M = 0 (subconjunto vacio), mapa con dos ceros y M imposible.
     *
     * @throws IllegalStateException si falla alguna comprobacion
     */
    private static void verificarInstanciasPequenas() {
        int[][] mSin = {{2, 3}, {4, 5}}, mCer = {{5, 0}, {0, 9}};
        if (buscarTodasSoluciones(mSin, 0, null, true)[SOLUCIONES] != 1
                || buscarTodasSoluciones(mCer, 5, null, true)[SOLUCIONES] != 4
                || buscarTodasSoluciones(mSin, 100, null, true)[SOLUCIONES] != 0) {
            throw new IllegalStateException("Fallo en instancias verificables de P3.");
        }
        System.out.println("Verificacion P3 (M=0 vacio, ceros por coordenada y M imposible): OK\n");
    }

    /**
     * Calienta la JVM 3 iteraciones y cronometra 20 ejecuciones con System.nanoTime().
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param todas true para todas las soluciones; false para una solucion
     * @param usarPoda true para activar podas; false para sin poda
     * @return array {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, int m, boolean todas, boolean usarPoda) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];
        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            if (todas) buscarTodasSoluciones(mapa, m, null, usarPoda);
            else buscarUnaSolucion(mapa, m, aux, usarPoda);
        }
        long mejor = Long.MAX_VALUE, suma = 0;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long t0 = System.nanoTime();
            if (todas) buscarTodasSoluciones(mapa, m, null, usarPoda);
            else buscarUnaSolucion(mapa, m, aux, usarPoda);
            long dt = System.nanoTime() - t0;
            suma += dt;
            if (dt < mejor) mejor = dt;
        }
        return new long[]{mejor, suma / VUELTAS_MEDICION};
    }

    /**
     * Formatea una fila CSV para el Problema 3.
     *
     * @param nombre nombre de la instancia
     * @param tam lado N del mapa
     * @param m suma objetivo
     * @param alg nombre de la variante ejecutada
     * @param met metricas obtenidas
     * @param t array {tiempoMinNs, tiempoMediaNs}
     * @return linea formateada para comparacion.csv
     */
    private static String filaCSV(String nombre, int tam, int m, String alg, long[] met, long[] t) {
        return "P3," + nombre + "," + tam + "," + alg + "," + m + ","
                + met[SOLUCIONES] + "," + met[ESTADOS] + "," + met[PODAS] + "," + t[0] + "," + t[1];
    }

    /**
     * Aplana la matriz N x N en tres arrays paralelos y devuelve la suma total en long.
     *
     * @param mapa matriz original
     * @param val array de salida con las intensidades
     * @param fil array de salida con las filas originales
     * @param col array de salida con las columnas originales
     * @return suma total de intensidades del mapa en long (evita desbordamiento de int)
     */
    private static long aplanarMapa(int[][] mapa, int[] val, int[] fil, int[] col) {
        int n = mapa.length, idx = 0;
        long suma = 0L;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                val[idx] = mapa[i][j];
                fil[idx] = i;
                col[idx] = j;
                suma += mapa[i][j];
                idx++;
            }
        }
        return suma;
    }

    /**
     * Ordena de mayor a menor los tres arrays paralelos mediante insercion directa.
     *
     * @param val array de intensidades
     * @param fil array de filas correspondiente
     * @param col array de columnas correspondiente
     */
    private static void ordenarDescendente(int[] val, int[] fil, int[] col) {
        for (int i = 1; i < val.length; i++) {
            int v = val[i], f = fil[i], c = col[i], j = i - 1;
            while (j >= 0 && val[j] < v) {
                val[j + 1] = val[j];
                fil[j + 1] = fil[j];
                col[j + 1] = col[j];
                j--;
            }
            val[j + 1] = v;
            fil[j + 1] = f;
            col[j + 1] = c;
        }
    }

    /**
     * Marca en seleccion[][] las coordenadas elegidas en el vector binario x[].
     *
     * @param x vector binario de decision
     * @param fil filas originales
     * @param col columnas originales
     * @param sel matriz booleana de salida
     */
    private static void volcarSeleccion(boolean[] x, int[] fil, int[] col, boolean[][] sel) {
        limpiar(sel);
        for (int i = 0; i < x.length; i++) {
            if (x[i]) {
                sel[fil[i]][col[i]] = true;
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
}
