import java.io.IOException;

/**
 * Problema 3 de la EPD 9: La Colonia Suprema (Subset Sum).
 *
 * Busca subconjuntos de celdas del mapa cuya suma de intensidades sea exactamente M
 * (entero no negativo). Cada celda se identifica por su coordenada (fila, columna)
 * y solo puede elegirse una vez; para M = 0 se admite el subconjunto vacio.
 *
 * Se implementan todas las variantes pedidas y se comparan sus tiempos reales:
 * - Encontrar UNA solucion: Backtracking sin poda, Backtracking con poda,
 *   Backtracking con poda + ordenacion descendente y Heuristica Voraz.
 * - Encontrar TODAS las soluciones: Backtracking sin poda, Backtracking con poda
 *   y Backtracking con poda + ordenacion descendente.
 */
public class ColoniaSuprema {

    /** Ruta del mapa oficial 4x4. */
    private static final String RUTA_MAPA = "datos/mapa.csv";
    /** Ruta del fichero con la posicion del alimento. */
    private static final String RUTA_ALIMENTO = "datos/alimento.csv";
    /** Ruta del fichero con las posiciones de las camaras. */
    private static final String RUTA_CAMARAS = "datos/camaras.csv";
    /** Ruta del CSV de salida con la comparativa del Problema 3. */
    private static final String RUTA_COMPARACION = "datos/comparacion_p3.csv";

    /** Objetivo de suma de referencia indicado en la EPD 9. */
    private static final int M_REFERENCIA = 15;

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
     * Metodo principal: carga el mapa oficial 4x4, resuelve el Problema 3 para M = 15
     * (una solucion y todas las soluciones), ejecuta casos verificables y lanza
     * la comparativa de tiempos con calentamiento JVM.
     *
     * @param args argumentos de entrada (no se usan)
     */
    public static void main(String[] args) {
        try {
            // Cargamos los ficheros de referencia desde datos/
            int[][] mapa = GestorCSV.leerMapaCuadrado(RUTA_MAPA);
            int n = mapa.length;
            int[] alimento = GestorCSV.leerCoordenadaUnica(RUTA_ALIMENTO, n);
            int[][] camaras = GestorCSV.leerCamaras(RUTA_CAMARAS, n);

            // 1. Variante A: encontrar UNA solucion para M = 15
            boolean[][] selUnaPoda = new boolean[n][n];
            long[] metUnaPoda = unaSolucionConPodaOrdenado(mapa, M_REFERENCIA, selUnaPoda);
            verificarSolucionUnica(mapa, M_REFERENCIA, selUnaPoda, metUnaPoda[SOLUCIONES] > 0, "Una solucion (mapa 4x4)");

            mostrarMapaSubconjunto("Problema 3 (Mapa 4x4, M=" + M_REFERENCIA + ") - Una solucion (Poda + Ordenado)",
                    mapa, selUnaPoda, M_REFERENCIA, metUnaPoda, alimento, camaras);

            boolean[][] selVoraz = new boolean[n][n];
            long[] metVoraz = unaSolucionVoraz(mapa, M_REFERENCIA, selVoraz);
            mostrarMapaSubconjunto("Problema 3 (Mapa 4x4, M=" + M_REFERENCIA + ") - Heuristica Voraz",
                    mapa, selVoraz, M_REFERENCIA, metVoraz, alimento, camaras);

            // 2. Variante B: encontrar TODAS las soluciones para M = 15 y verificar equivalencia
            boolean[][] ejemploTodas = new boolean[n][n];
            long[] metTodasSinPoda = todasSolucionesSinPoda(mapa, M_REFERENCIA, ejemploTodas);

            boolean[][] ejemploPoda = new boolean[n][n];
            long[] metTodasConPoda = todasSolucionesConPoda(mapa, M_REFERENCIA, ejemploPoda);

            boolean[][] ejemploOrd = new boolean[n][n];
            long[] metTodasOrd = todasSolucionesConPodaOrdenado(mapa, M_REFERENCIA, ejemploOrd);

            if (metTodasSinPoda[SOLUCIONES] != metTodasConPoda[SOLUCIONES]
                    || metTodasSinPoda[SOLUCIONES] != metTodasOrd[SOLUCIONES]) {
                throw new IllegalStateException("Discrepancia en el numero total de soluciones para M=" + M_REFERENCIA);
            }

            System.out.println("------------------------------------------------------------");
            System.out.println("Problema 3 (Mapa 4x4, M=" + M_REFERENCIA + ") - TODAS las soluciones");
            System.out.println("------------------------------------------------------------");
            System.out.println("Total de subconjuntos que suman " + M_REFERENCIA + ": " + metTodasOrd[SOLUCIONES]);
            System.out.println("Sin poda        -> estados: " + metTodasSinPoda[ESTADOS] + " | podas: " + metTodasSinPoda[PODAS]);
            System.out.println("Con poda        -> estados: " + metTodasConPoda[ESTADOS] + " | podas: " + metTodasConPoda[PODAS]);
            System.out.println("Poda + ordenado -> estados: " + metTodasOrd[ESTADOS] + " | podas: " + metTodasOrd[PODAS]);
            System.out.println();

            // 3. Casos de prueba verificables a mano (M=0, ceros, imposible y contraejemplo voraz)
            ejecutarCasosDePrueba();

            // 4. Comparativa experimental de tiempos (N = 2, 3, 4) y exportacion a CSV
            ejecutarComparativaTiempos(mapa);

        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error en el Problema 3: " + e.getMessage());
        }
    }

    // --- Validacion de entrada ---

    /**
     * Valida que el mapa sea cuadrado (N x N) con valores no negativos y que M &gt;= 0.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @throws IllegalArgumentException si el mapa es invalido o M es negativo
     */
    public static void validarEntrada(int[][] mapa, int m) {
        if (mapa == null || mapa.length == 0) {
            throw new IllegalArgumentException("El mapa no puede estar vacio.");
        }
        if (m < 0) {
            throw new IllegalArgumentException("El valor objetivo M debe ser no negativo.");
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

    // --- Variante A: Encontrar UNA solucion ---

    /**
     * Busca UNA solucion que sume exactamente M usando backtracking sin podas.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana donde se marca el subconjunto encontrado
     * @return array de metricas {soluciones, estados, podas}
     */
    public static long[] unaSolucionSinPoda(int[][] mapa, int m, boolean[][] seleccion) {
        validarEntrada(mapa, m);
        limpiar(seleccion);
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        aplanarMapa(mapa, valores, filas, cols);

        boolean[] x = new boolean[total];
        if (btUnaSinPoda(valores, m, 0, 0, x, metricas)) {
            metricas[SOLUCIONES] = 1;
            volcarSeleccion(x, filas, cols, seleccion);
        }
        return metricas;
    }

    /**
     * Recursion de backtracking sin poda que se detiene al hallar la primera solucion.
     *
     * @param v vector de intensidades de las celdas
     * @param m suma objetivo
     * @param k etapa actual (indice de celda)
     * @param sumaActual suma acumulada hasta la etapa k
     * @param x vector binario de decision (true = celda incluida)
     * @param metricas contadores de ejecucion
     * @return true si se encontro una solucion valida
     */
    private static boolean btUnaSinPoda(int[] v, int m, int k, int sumaActual,
                                        boolean[] x, long[] metricas) {
        metricas[ESTADOS]++;
        if (sumaActual == m) {
            return true;
        }
        if (k == v.length) {
            return false;
        }

        // Rama 1: incluir la celda k
        x[k] = true;
        if (btUnaSinPoda(v, m, k + 1, sumaActual + v[k], x, metricas)) {
            return true;
        }

        // Rama 2: excluir la celda k
        x[k] = false;
        return btUnaSinPoda(v, m, k + 1, sumaActual, x, metricas);
    }

    /**
     * Busca UNA solucion mediante backtracking con podas por exceso (suma + v[k] &gt; M)
     * y por defecto (suma + resto &lt; M), en el orden original del mapa.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana donde se marca el subconjunto encontrado
     * @return array de metricas {soluciones, estados, podas}
     */
    public static long[] unaSolucionConPoda(int[][] mapa, int m, boolean[][] seleccion) {
        return resolverUnaConPoda(mapa, m, seleccion, false);
    }

    /**
     * Busca UNA solucion mediante backtracking con podas por exceso y defecto,
     * ordenando previamente las celdas de mayor a menor intensidad para podar antes.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana donde se marca el subconjunto encontrado
     * @return array de metricas {soluciones, estados, podas}
     */
    public static long[] unaSolucionConPodaOrdenado(int[][] mapa, int m, boolean[][] seleccion) {
        return resolverUnaConPoda(mapa, m, seleccion, true);
    }

    /**
     * Implementacion comun para buscar una solucion con podas, con opcion de ordenar
     * las celdas de mayor a menor intensidad conservando sus coordenadas originales.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz de salida
     * @param ordenarDesc si es true ordena los valores de mayor a menor
     * @return array de metricas {soluciones, estados, podas}
     */
    private static long[] resolverUnaConPoda(int[][] mapa, int m, boolean[][] seleccion, boolean ordenarDesc) {
        validarEntrada(mapa, m);
        limpiar(seleccion);
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        int sumaTotal = aplanarMapa(mapa, valores, filas, cols);

        if (ordenarDesc) {
            ordenarDescendente(valores, filas, cols);
        }

        // Si ni sumando todo el mapa llegamos a M, podamos directamente
        if (sumaTotal < m) {
            metricas[PODAS]++;
            return metricas;
        }

        boolean[] x = new boolean[total];
        if (btUnaConPoda(valores, m, 0, 0, sumaTotal, x, metricas)) {
            metricas[SOLUCIONES] = 1;
            volcarSeleccion(x, filas, cols, seleccion);
        }
        return metricas;
    }

    /**
     * Recursion de backtracking con podas por exceso y por defecto para hallar una solucion.
     *
     * @param v vector de intensidades
     * @param m suma objetivo
     * @param k etapa actual
     * @param sumaActual suma acumulada hasta ahora
     * @param resto suma de los elementos desde k hasta el final
     * @param x vector binario de decision
     * @param metricas contadores de ejecucion
     * @return true si encuentra una solucion
     */
    private static boolean btUnaConPoda(int[] v, int m, int k, int sumaActual, int resto,
                                        boolean[] x, long[] metricas) {
        metricas[ESTADOS]++;
        if (sumaActual == m) {
            return true;
        }
        if (k == v.length) {
            return false;
        }

        int nuevoResto = resto - v[k];

        // Rama 1: incluir v[k] solo si no nos pasamos de M (poda por exceso)
        if (sumaActual + v[k] <= m) {
            x[k] = true;
            if (btUnaConPoda(v, m, k + 1, sumaActual + v[k], nuevoResto, x, metricas)) {
                return true;
            }
            x[k] = false;
        } else {
            metricas[PODAS]++;
        }

        // Rama 2: excluir v[k] solo si con lo que queda aun podemos llegar a M (poda por defecto)
        if (sumaActual + nuevoResto >= m) {
            x[k] = false;
            return btUnaConPoda(v, m, k + 1, sumaActual, nuevoResto, x, metricas);
        } else {
            metricas[PODAS]++;
            return false;
        }
    }

    /**
     * Heuristica voraz para Subset Sum: ordena las celdas de mayor a menor intensidad
     * y va anadiendo cada una si no supera M. No garantiza encontrar solucion aunque exista.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana donde se marca el subconjunto elegido (si suma M)
     * @return array de metricas (SOLUCIONES = 1 si logra sumar M, 0 si falla)
     */
    public static long[] unaSolucionVoraz(int[][] mapa, int m, boolean[][] seleccion) {
        validarEntrada(mapa, m);
        limpiar(seleccion);
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        aplanarMapa(mapa, valores, filas, cols);
        ordenarDescendente(valores, filas, cols);

        int suma = 0;
        boolean[] x = new boolean[total];
        for (int i = 0; i < total && suma < m; i++) {
            metricas[ESTADOS]++;
            if (suma + valores[i] <= m) {
                suma += valores[i];
                x[i] = true;
            }
        }

        if (suma == m) {
            metricas[SOLUCIONES] = 1;
            volcarSeleccion(x, filas, cols, seleccion);
        }
        return metricas;
    }

    // --- Variante B: Encontrar TODAS las soluciones ---

    /**
     * Enumera todos los subconjuntos cuya suma sea exactamente M mediante backtracking
     * sin podas (recorre los 2^(N*N) subconjuntos). Guarda la primera solucion en ejemplo.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param ejemplo matriz booleana donde se guarda la primera solucion encontrada (puede ser null)
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    public static long[] todasSolucionesSinPoda(int[][] mapa, int m, boolean[][] ejemplo) {
        validarEntrada(mapa, m);
        if (ejemplo != null) {
            limpiar(ejemplo);
        }
        long[] metricas = new long[3];

        int total = mapa.length * mapa.length;
        int[] valores = new int[total];
        int[] filas = new int[total];
        int[] cols = new int[total];
        aplanarMapa(mapa, valores, filas, cols);

        boolean[] x = new boolean[total];
        btTodasSinPoda(valores, filas, cols, m, 0, 0, x, ejemplo, metricas);
        return metricas;
    }

    /**
     * Recursion sin poda para contar todas las soluciones. Decide todos los elementos
     * hasta k == v.length para contar correctamente combinaciones con celdas de valor 0.
     *
     * @param v vector de intensidades
     * @param filas filas originales de cada celda
     * @param cols columnas originales de cada celda
     * @param m suma objetivo
     * @param k etapa actual
     * @param sumaActual suma acumulada
     * @param x vector binario de decision
     * @param ejemplo matriz para guardar la primera solucion encontrada
     * @param metricas contadores de ejecucion
     */
    private static void btTodasSinPoda(int[] v, int[] filas, int[] cols, int m, int k,
                                       int sumaActual, boolean[] x, boolean[][] ejemplo, long[] metricas) {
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

        // Incluir celda k
        x[k] = true;
        btTodasSinPoda(v, filas, cols, m, k + 1, sumaActual + v[k], x, ejemplo, metricas);

        // Excluir celda k
        x[k] = false;
        btTodasSinPoda(v, filas, cols, m, k + 1, sumaActual, x, ejemplo, metricas);
    }

    /**
     * Encuentra todas las soluciones mediante backtracking con podas por exceso y defecto,
     * recorriendo las celdas en el orden original del mapa.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param ejemplo matriz booleana donde se guarda la primera solucion encontrada (puede ser null)
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    public static long[] todasSolucionesConPoda(int[][] mapa, int m, boolean[][] ejemplo) {
        return resolverTodasConPoda(mapa, m, ejemplo, false);
    }

    /**
     * Encuentra todas las soluciones mediante backtracking con podas por exceso y defecto,
     * ordenando previamente las celdas de mayor a menor intensidad.
     *
     * @param mapa matriz cuadrada de intensidades
     * @param m suma objetivo
     * @param ejemplo matriz booleana donde se guarda la primera solucion encontrada (puede ser null)
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    public static long[] todasSolucionesConPodaOrdenado(int[][] mapa, int m, boolean[][] ejemplo) {
        return resolverTodasConPoda(mapa, m, ejemplo, true);
    }

    /**
     * Implementacion comun para enumerar todas las soluciones con podas.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param ejemplo matriz donde se guarda la primera solucion hallada (puede ser null)
     * @param ordenarDesc si es true ordena las celdas de mayor a menor intensidad
     * @return array de metricas {totalSoluciones, estados, podas}
     */
    private static long[] resolverTodasConPoda(int[][] mapa, int m, boolean[][] ejemplo, boolean ordenarDesc) {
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

        if (ordenarDesc) {
            ordenarDescendente(valores, filas, cols);
        }

        if (sumaTotal < m) {
            metricas[PODAS]++;
            return metricas;
        }

        boolean[] x = new boolean[total];
        btTodasConPoda(valores, filas, cols, m, 0, 0, sumaTotal, x, ejemplo, metricas);
        return metricas;
    }

    /**
     * Recursion con podas por exceso y por defecto que enumera todas las soluciones.
     * Continua hasta k == v.length para no perder combinaciones distintas con celdas de valor 0.
     *
     * @param v vector de intensidades
     * @param filas filas originales de cada celda
     * @param cols columnas originales de cada celda
     * @param m suma objetivo
     * @param k etapa actual
     * @param sumaActual suma acumulada hasta ahora
     * @param resto suma de las celdas restantes desde k hasta el final
     * @param x vector binario de decision
     * @param ejemplo matriz donde se guarda la primera solucion hallada
     * @param metricas contadores de ejecucion
     */
    private static void btTodasConPoda(int[] v, int[] filas, int[] cols, int m, int k,
                                       int sumaActual, int resto, boolean[] x,
                                       boolean[][] ejemplo, long[] metricas) {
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

        // Rama 1: incluir v[k] si no supera M
        if (sumaActual + v[k] <= m) {
            x[k] = true;
            btTodasConPoda(v, filas, cols, m, k + 1, sumaActual + v[k], nuevoResto, x, ejemplo, metricas);
            x[k] = false;
        } else {
            metricas[PODAS]++;
        }

        // Rama 2: excluir v[k] si con el resto aun es posible llegar a M
        if (sumaActual + nuevoResto >= m) {
            x[k] = false;
            btTodasConPoda(v, filas, cols, m, k + 1, sumaActual, nuevoResto, x, ejemplo, metricas);
        } else {
            metricas[PODAS]++;
        }
    }

    // --- Casos de prueba verificables y comparativa de tiempos ---

    /**
     * Verifica que una solucion encontrada suma exactamente M sobre el mapa.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param seleccion celdas elegidas
     * @param encontrada true si el algoritmo afirma haber encontrado solucion
     * @param etiqueta nombre de la prueba
     * @throws IllegalStateException si la suma de las celdas marcadas no coincide con M
     */
    public static void verificarSolucionUnica(int[][] mapa, int m, boolean[][] seleccion,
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
     * Ejecuta pruebas pequenas verificables a mano:
     * 1) M = 0 (subconjunto vacio).
     * 2) Mapa con celdas de valor 0 (celdas distintas aunque valgan lo mismo).
     * 3) Contraejemplo donde la heuristica voraz falla y backtracking encuentra solucion.
     * 4) Suma M imposible.
     */
    private static void ejecutarCasosDePrueba() {
        System.out.println("=== PRUEBAS VERIFICABLES DEL PROBLEMA 3 ===");

        // 1. M = 0 en mapa sin ceros -> 1 solucion (subconjunto vacio)
        int[][] mapaSinCeros = {{2, 3}, {4, 5}};
        long[] mVacio = todasSolucionesConPodaOrdenado(mapaSinCeros, 0, null);
        if (mVacio[SOLUCIONES] != 1) {
            throw new IllegalStateException("Para M=0 sin ceros debe haber exactamente 1 solucion (vacio).");
        }
        System.out.println("Prueba 1 (M=0, sin ceros): " + mVacio[SOLUCIONES] + " solucion (subconjunto vacio) -> OK");

        // 2. Mapa 2x2 con dos ceros y M = 5 -> {5}, {5,0a}, {5,0b}, {5,0a,0b} = 4 soluciones
        int[][] mapaConCeros = {{5, 0}, {0, 9}};
        long[] mCerosSin = todasSolucionesSinPoda(mapaConCeros, 5, null);
        long[] mCerosPod = todasSolucionesConPodaOrdenado(mapaConCeros, 5, null);
        if (mCerosSin[SOLUCIONES] != 4 || mCerosPod[SOLUCIONES] != 4) {
            throw new IllegalStateException("Fallo en prueba con ceros: esperadas 4 soluciones.");
        }
        System.out.println("Prueba 2 (M=5, con dos ceros): " + mCerosPod[SOLUCIONES] + " soluciones distintas por coordenada -> OK");

        // 3. Contraejemplo para Voraz: {10, 6 / 5, 4} con M = 11 -> Voraz coge 10 y falla; Backtracking halla {6, 5}
        int[][] mapaContra = {{10, 6}, {5, 4}};
        boolean[][] selV = new boolean[2][2];
        long[] mVor = unaSolucionVoraz(mapaContra, 11, selV);
        boolean[][] selB = new boolean[2][2];
        long[] mBt = unaSolucionConPodaOrdenado(mapaContra, 11, selB);
        verificarSolucionUnica(mapaContra, 11, selB, mBt[SOLUCIONES] == 1, "Contraejemplo voraz");
        if (mVor[SOLUCIONES] != 0 || mBt[SOLUCIONES] != 1) {
            throw new IllegalStateException("Fallo en contraejemplo voraz.");
        }
        System.out.println("Prueba 3 (Contraejemplo voraz M=11): Voraz falla (0), Backtracking encuentra {6,5} -> OK");

        // 4. Caso imposible: M = 100 en mapa 2x2
        long[] mImp = todasSolucionesConPodaOrdenado(mapaSinCeros, 100, null);
        if (mImp[SOLUCIONES] != 0) {
            throw new IllegalStateException("Fallo en caso imposible.");
        }
        System.out.println("Prueba 4 (M=100 imposible): " + mImp[SOLUCIONES] + " soluciones (podado al inicio) -> OK\n");
    }

    /**
     * Ejecuta la comparativa real de tiempos para todas las variantes en mapas de lados 2, 3 y 4,
     * con 3 iteraciones de calentamiento JVM, midiendo vuelta menor y media en nanosegundos,
     * y exporta los resultados a datos/comparacion_p3.csv.
     *
     * @param mapaOficial mapa 4x4 cargado desde datos/mapa.csv
     * @throws IOException si hay error al escribir el CSV
     */
    private static void ejecutarComparativaTiempos(int[][] mapaOficial) throws IOException {
        int[][][] mapas = {
                sacarSubmatriz(mapaOficial, 2),
                sacarSubmatriz(mapaOficial, 3),
                mapaOficial,
                {{10, 6}, {5, 4}}
        };
        int[] objetivos = {11, M_REFERENCIA, M_REFERENCIA, 11};
        String[] nombresMapas = {
                "submapa_2x2_M11",
                "submapa_3x3_M15",
                "mapa_oficial_4x4_M15",
                "contraejemplo_voraz_2x2_M11"
        };
        String[] nombresAlg = {
                "UnaSol_Sin_Poda",
                "UnaSol_Con_Poda",
                "UnaSol_Poda_Ordenado",
                "UnaSol_Voraz",
                "TodasSol_Sin_Poda",
                "TodasSol_Con_Poda",
                "TodasSol_Poda_Ordenado"
        };

        String[] lineasCSV = new String[1 + mapas.length * nombresAlg.length];
        lineasCSV[0] = "instancia,lado_N,objetivo_M,algoritmo,soluciones,estados_explorados,"
                + "ramas_podadas,tiempo_min_ns,tiempo_media_ns,solucion_valida";
        int filaCSV = 1;

        System.out.println("=== COMPARATIVA DE ESTRATEGIAS P3 (Calentamiento: " + CALENTAMIENTO_JVM
                + " iteraciones | Medicion: " + VUELTAS_MEDICION + " vueltas) ===");

        for (int i = 0; i < mapas.length; i++) {
            int[][] mapa = mapas[i];
            int n = mapa.length;
            int m = objetivos[i];

            // Referencia exacta del total de soluciones
            long[] refTodas = todasSolucionesSinPoda(mapa, m, null);
            long totalReal = refTodas[SOLUCIONES];

            System.out.println("\nInstancia: " + nombresMapas[i] + " (N=" + n + ", M=" + m
                    + ", total soluciones reales=" + totalReal + ")");
            System.out.printf("%-24s | %10s | %8s | %7s | %10s | %10s | %6s%n",
                    "Estrategia", "Soluciones", "Estados", "Podas", "Min (ns)", "Media (ns)", "Valida");

            for (int alg = 0; alg < nombresAlg.length; alg++) {
                boolean[][] sel = new boolean[n][n];
                long[] met = lanzarEstrategia(mapa, m, sel, alg);

                boolean valida;
                if (alg <= 3) {
                    // Variantes de UNA solucion: comprobar suma y si existe solucion real
                    verificarSolucionUnica(mapa, m, sel, met[SOLUCIONES] == 1, nombresMapas[i] + " - " + nombresAlg[alg]);
                    valida = (totalReal == 0 && met[SOLUCIONES] == 0) || (totalReal > 0 && met[SOLUCIONES] == 1);
                } else {
                    // Variantes de TODAS las soluciones: debe coincidir el conteo exacto
                    if (met[SOLUCIONES] != totalReal) {
                        throw new IllegalStateException("Discrepancia en " + nombresAlg[alg] + " sobre " + nombresMapas[i]);
                    }
                    valida = true;
                }

                long[] tiempos = medirTiempos(mapa, m, alg);
                long minNs = tiempos[0];
                long mediaNs = tiempos[1];

                System.out.printf("%-24s | %10d | %8d | %7d | %10d | %10d | %6s%n",
                        nombresAlg[alg], met[SOLUCIONES], met[ESTADOS], met[PODAS],
                        minNs, mediaNs, valida ? "SI" : "NO");

                lineasCSV[filaCSV++] = nombresMapas[i] + "," + n + "," + m + "," + nombresAlg[alg] + ","
                        + met[SOLUCIONES] + "," + met[ESTADOS] + "," + met[PODAS] + ","
                        + minNs + "," + mediaNs + "," + (valida ? "SI" : "NO");
            }
        }

        GestorCSV.escribirLineasCSV(RUTA_COMPARACION, lineasCSV);
        System.out.println("\nDatos guardados en: " + RUTA_COMPARACION);
    }

    /**
     * Realiza 3 iteraciones de calentamiento JVM y mide varias vueltas con System.nanoTime(),
     * devolviendo {tiempoMinNs, tiempoMediaNs}.
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param numAlgoritmo indice de estrategia (0 a 6)
     * @return array {vueltaMenorNs, mediaNs}
     */
    private static long[] medirTiempos(int[][] mapa, int m, int numAlgoritmo) {
        boolean[][] aux = new boolean[mapa.length][mapa.length];

        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            lanzarEstrategia(mapa, m, aux, numAlgoritmo);
        }

        long mejor = Long.MAX_VALUE;
        long suma = 0;

        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long inicio = System.nanoTime();
            lanzarEstrategia(mapa, m, aux, numAlgoritmo);
            long fin = System.nanoTime();
            long duracion = fin - inicio;

            suma += duracion;
            if (duracion < mejor) {
                mejor = duracion;
            }
        }
        return new long[]{mejor, suma / VUELTAS_MEDICION};
    }

    /**
     * Lanza la variante indicada por su numero de algoritmo (0 a 6).
     *
     * @param mapa matriz de intensidades
     * @param m suma objetivo
     * @param seleccion matriz booleana de salida
     * @param numAlgoritmo codigo de estrategia
     * @return metricas devueltas por la estrategia
     */
    private static long[] lanzarEstrategia(int[][] mapa, int m, boolean[][] seleccion, int numAlgoritmo) {
        switch (numAlgoritmo) {
            case 0:
                return unaSolucionSinPoda(mapa, m, seleccion);
            case 1:
                return unaSolucionConPoda(mapa, m, seleccion);
            case 2:
                return unaSolucionConPodaOrdenado(mapa, m, seleccion);
            case 3:
                return unaSolucionVoraz(mapa, m, seleccion);
            case 4:
                return todasSolucionesSinPoda(mapa, m, seleccion);
            case 5:
                return todasSolucionesConPoda(mapa, m, seleccion);
            default:
                return todasSolucionesConPodaOrdenado(mapa, m, seleccion);
        }
    }

    // --- Visualizacion ---

    /**
     * Imprime el mapa marcando con '*' las celdas seleccionadas en el subconjunto,
     * junto con las coordenadas elegidas, su suma total y las metricas.
     *
     * @param titulo titulo de la salida
     * @param mapa matriz de intensidades
     * @param seleccion matriz booleana del subconjunto
     * @param m suma objetivo
     * @param metricas metricas de ejecucion
     * @param alimento coordenada del alimento (puede ser null)
     * @param camaras coordenadas de camaras (puede ser null)
     */
    public static void mostrarMapaSubconjunto(String titulo, int[][] mapa, boolean[][] seleccion,
                                              int m, long[] metricas, int[] alimento, int[][] camaras) {
        int n = mapa.length;
        System.out.println("------------------------------------------------------------");
        System.out.println(titulo);
        System.out.println("------------------------------------------------------------");

        if (metricas[SOLUCIONES] == 0) {
            System.out.println("No se encontro ningun subconjunto que sume " + m + ".");
            System.out.println("Estados explorados: " + metricas[ESTADOS] + " | Podas: " + metricas[PODAS] + "\n");
            return;
        }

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
                int cf = camaras[i][0];
                int cc = camaras[i][1];
                if (cf >= 0 && cf < n && cc >= 0 && cc < n) {
                    tablero[cf][cc] = 'C';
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

        System.out.print("Subconjunto elegido: ");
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
        System.out.println(" = " + suma);
        System.out.println("Estados explorados: " + metricas[ESTADOS] + " | Podas: " + metricas[PODAS] + "\n");
    }

    // --- Metodos auxiliares con arrays primitivos ---

    /**
     * Pasa la matriz N x N a tres arrays paralelos (valores, filas, columnas)
     * y devuelve la suma total de todas las celdas del mapa.
     *
     * @param mapa matriz original
     * @param valores array de salida con las intensidades
     * @param filas array de salida con las filas originales
     * @param cols array de salida con las columnas originales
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
     * Ordena los tres arrays paralelos (valores, filas, cols) de mayor a menor valor
     * mediante insercion directa, conservando las coordenadas de cada celda.
     *
     * @param valores array de intensidades
     * @param filas array de filas correspondiente
     * @param cols array de columnas correspondiente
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
     * Traduce el vector binario de decision x[] a la matriz booleana seleccion[][]
     * usando las coordenadas originales guardadas en filas[] y cols[].
     *
     * @param x vector binario de decision
     * @param filas filas originales
     * @param cols columnas originales
     * @param seleccion matriz booleana de salida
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
     * Pone todas las celdas de una matriz booleana a false.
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
     * Extrae la submatriz superior izquierda de tamano tam x tam de un mapa.
     *
     * @param mapa matriz original
     * @param tam lado deseado
     * @return nueva matriz cuadrada tam x tam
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
