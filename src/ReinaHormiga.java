/**
 * Problema 4 de la EPD 9: El Recorrido de la Reina Hormiga (TSP).
 *
 * Construye el grafo completo entre las camaras de datos/camaras.csv usando distancia
 * Manhattan |f1 - f2| + |c1 - c2| y busca un ciclo que visite cada camara exactamente
 * una vez y regrese a la primera.
 *
 * Estrategias implementadas:
 * - resolverBacktracking(..., false): enumeracion exacta sin poda fijando la camara 0 (O((k-1)!)).
 * - resolverBacktracking(..., true): backtracking exacto con cota inicial voraz y poda por
 *   cota inferior admisible (aristas restantes * arista minima).
 * - resolverVoraz: heuristica del Vecino Mas Cercano en O(k^2), escalable pero no garantiza
 *   el optimo global.
 */
public class ReinaHormiga {

    /** Indice del coste total del ciclo en el array de metricas. */
    public static final int COSTE = 0;
    /** Indice del numero de estados/nodos explorados en el array de metricas. */
    public static final int ESTADOS = 1;
    /** Indice del numero de ramas podadas en el array de metricas. */
    public static final int PODAS = 2;

    /** Iteraciones de calentamiento de la JVM indicadas en la EPD 9. */
    private static final int CALENTAMIENTO_JVM = 3;
    /** Vueltas cronometradas para calcular el minimo (vuelta menor) y la media. */
    private static final int VUELTAS_MEDICION = 20;

    /**
     * Construye la matriz de distancias Manhattan en long entre todas las parejas de camaras.
     *
     * @param camaras matriz int[k][2] con las coordenadas (fila, columna) de cada camara
     * @return matriz simetrica long[k][k] con diagonal cero y distancias Manhattan sin desbordamiento
     * @throws IllegalArgumentException si camaras es nula o vacia
     */
    public static long[][] construirMatrizDistancias(int[][] camaras) {
        if (camaras == null || camaras.length == 0) {
            throw new IllegalArgumentException("Debe haber al menos una camara.");
        }
        int k = camaras.length;
        long[][] dist = new long[k][k];
        for (int i = 0; i < k; i++) {
            for (int j = i + 1; j < k; j++) {
                long d = Math.abs((long) camaras[i][0] - camaras[j][0])
                        + Math.abs((long) camaras[i][1] - camaras[j][1]);
                dist[i][j] = d;
                dist[j][i] = d;
            }
        }
        return dist;
    }

    /**
     * Resuelve el TSP de forma exacta mediante backtracking fijando la camara 0 como origen.
     *
     * @param dist matriz cuadrada de distancias Manhattan en long entre camaras
     * @param mejorCiclo array int[k] donde se guarda el orden optimo de visita
     * @param usarPoda true para usar cota inicial voraz y poda por cota inferior; false sin poda
     * @return array de metricas {costeOptimo, estadosExplorados, ramasPodadas}
     */
    public static long[] resolverBacktracking(long[][] dist, int[] mejorCiclo, boolean usarPoda) {
        int k = dist.length;
        long[] met = new long[3];

        if (k == 1) {
            mejorCiclo[0] = 0;
            met[ESTADOS] = 1;
            return met;
        }

        // Si usamos poda, arrancamos con la solucion voraz como cota superior inicial
        if (usarPoda) {
            long[] metVoraz = resolverVoraz(dist, mejorCiclo);
            met[COSTE] = metVoraz[COSTE];
        } else {
            met[COSTE] = Long.MAX_VALUE;
        }

        long minArista = usarPoda ? aristaMinima(dist) : 0L;
        boolean[] visitada = new boolean[k];
        int[] cicloActual = new int[k];
        visitada[0] = true;
        cicloActual[0] = 0;

        btTSP(dist, 1, 0, 0L, minArista, usarPoda, visitada, cicloActual, mejorCiclo, met);
        return met;
    }

    /**
     * Recursion de backtracking para explorar permutaciones de camaras fijando la 0 al inicio.
     *
     * @param dist matriz de distancias Manhattan en long
     * @param nivel numero de camaras ya colocadas en cicloActual
     * @param ultima indice de la ultima camara visitada
     * @param costeActual coste acumulado hasta ultima
     * @param minArista distancia minima entre dos camaras distintas (para la cota inferior)
     * @param usarPoda indica si se aplica poda por cota inferior
     * @param visitada vector de camaras ya incluidas en la rama actual
     * @param cicloActual ciclo parcial en construccion
     * @param mejorCiclo mejor ciclo encontrado hasta el momento
     * @param met array de metricas {mejorCoste, estados, podas}
     */
    private static void btTSP(long[][] dist, int nivel, int ultima, long costeActual, long minArista,
                              boolean usarPoda, boolean[] visitada, int[] cicloActual,
                              int[] mejorCiclo, long[] met) {
        int k = dist.length;
        met[ESTADOS]++;

        if (nivel == k) {
            long costeTotal = costeActual + dist[ultima][0];
            if (costeTotal < met[COSTE]) {
                met[COSTE] = costeTotal;
                for (int i = 0; i < k; i++) {
                    mejorCiclo[i] = cicloActual[i];
                }
            }
            return;
        }

        int aristasRestantes = k - nivel;
        for (int sig = 1; sig < k; sig++) {
            if (!visitada[sig]) {
                long nuevoCoste = costeActual + dist[ultima][sig];
                if (usarPoda) {
                    // Quedan (aristasRestantes - 1) saltos mas el regreso a 0
                    long cotaMin = nuevoCoste + (long) aristasRestantes * minArista;
                    if (cotaMin >= met[COSTE]) {
                        met[PODAS]++;
                        continue;
                    }
                }
                visitada[sig] = true;
                cicloActual[nivel] = sig;
                btTSP(dist, nivel + 1, sig, nuevoCoste, minArista, usarPoda,
                        visitada, cicloActual, mejorCiclo, met);
                visitada[sig] = false;
            }
        }
    }

    /**
     * Resuelve el TSP de forma aproximada con la heuristica voraz del Vecino Mas Cercano:
     * parte de la camara 0 y en cada paso elige la camara no visitada mas cercana en
     * distancia Manhattan (desempate por menor indice), cerrando el ciclo al final.
     *
     * @param dist matriz de distancias Manhattan en long entre camaras
     * @param ciclo array int[k] donde se guarda el orden de visita encontrado
     * @return array de metricas {costeTotal, estadosExplorados, 0}
     */
    public static long[] resolverVoraz(long[][] dist, int[] ciclo) {
        int k = dist.length;
        long[] met = new long[3];
        boolean[] visitada = new boolean[k];

        int actual = 0;
        visitada[0] = true;
        ciclo[0] = 0;
        long coste = 0L;
        met[ESTADOS] = 1;

        for (int paso = 1; paso < k; paso++) {
            int mejorSig = -1;
            long mejorDist = Long.MAX_VALUE;
            for (int j = 1; j < k; j++) {
                if (!visitada[j] && dist[actual][j] < mejorDist) {
                    mejorDist = dist[actual][j];
                    mejorSig = j;
                }
            }
            visitada[mejorSig] = true;
            ciclo[paso] = mejorSig;
            coste += mejorDist;
            actual = mejorSig;
            met[ESTADOS]++;
        }

        // Cerrar el ciclo regresando a la camara inicial 0
        coste += dist[actual][0];
        met[COSTE] = coste;
        return met;
    }

    /**
     * Verifica que un ciclo visita cada camara exactamente una vez, comienza en 0
     * y su coste geometrico Manhattan coincide con el coste esperado.
     *
     * @param dist matriz de distancias Manhattan en long
     * @param ciclo orden de visita de las camaras
     * @param costeEsperado coste reportado por el algoritmo
     * @param etiqueta nombre de la prueba para mensajes de error
     * @throws IllegalStateException si el ciclo es invalido o el coste no coincide
     */
    public static void verificarCiclo(long[][] dist, int[] ciclo, long costeEsperado, String etiqueta) {
        int k = dist.length;
        if (ciclo == null || ciclo.length != k || ciclo[0] != 0) {
            throw new IllegalStateException("Ciclo invalido en: " + etiqueta);
        }
        boolean[] vistas = new boolean[k];
        long suma = 0L;
        for (int i = 0; i < k; i++) {
            int c = ciclo[i];
            if (c < 0 || c >= k || vistas[c]) {
                throw new IllegalStateException("Camara repetida o fuera de rango en: " + etiqueta);
            }
            vistas[c] = true;
            int sig = ciclo[(i + 1) % k];
            suma += dist[c][sig];
        }
        if (suma != costeEsperado) {
            throw new IllegalStateException("Coste incorrecto en " + etiqueta + ": " + suma + " != " + costeEsperado);
        }
    }

    /**
     * Ejecuta el Problema 4 completo (camaras oficiales, verificacion de contraejemplo voraz
     * y escalabilidad para subconjuntos de camaras de tamanos 2, 3 y 4) y devuelve las filas CSV.
     *
     * @param mapa matriz del mapa 4x4 (solo para visualizar las camaras y el alimento)
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras leidas desde datos/camaras.csv
     * @return filas CSV listas para incluir en datos/comparacion.csv
     */
    public static String[] ejecutarYComparar(int[][] mapa, int[] alimento, int[][] camaras) {
        int k = camaras.length;
        long[][] distOficial = construirMatrizDistancias(camaras);

        int[] cicloSin = new int[k], cicloCon = new int[k], cicloVor = new int[k];
        long[] metSin = resolverBacktracking(distOficial, cicloSin, false);
        long[] metCon = resolverBacktracking(distOficial, cicloCon, true);
        long[] metVor = resolverVoraz(distOficial, cicloVor);

        verificarCiclo(distOficial, cicloSin, metSin[COSTE], "P4 oficial Sin Poda");
        verificarCiclo(distOficial, cicloCon, metCon[COSTE], "P4 oficial Con Poda");
        verificarCiclo(distOficial, cicloVor, metVor[COSTE], "P4 oficial Voraz");
        if (metSin[COSTE] != metCon[COSTE]) {
            throw new IllegalStateException("Discrepancia en coste optimo de P4 (Sin vs Con Poda).");
        }

        mostrarCiclo("Problema 4 - El Recorrido de la Reina Hormiga (TSP con poda)",
                mapa, alimento, camaras, distOficial, cicloCon, metCon[COSTE]);

        verificarContraejemploVoraz();

        // Escalabilidad en subconjuntos de camaras de tamanos 2, 3 y 4 (indicaciones EPD 9)
        int maxTam = Math.min(k, 4);
        int numTams = maxTam >= 2 ? (maxTam - 1) : 1;
        String[] filasCSV = new String[numTams * 3];
        int idx = 0;

        for (int tam = 2; tam <= maxTam; tam++) {
            int[][] subCam = copiarPrimerasCamaras(camaras, tam);
            long[][] dist = construirMatrizDistancias(subCam);

            int[] cSin = new int[tam], cCon = new int[tam], cVor = new int[tam];
            long[] mSin = resolverBacktracking(dist, cSin, false);
            long[] mCon = resolverBacktracking(dist, cCon, true);
            long[] mVor = resolverVoraz(dist, cVor);

            verificarCiclo(dist, cSin, mSin[COSTE], "P4 k=" + tam + " sin poda");
            verificarCiclo(dist, cCon, mCon[COSTE], "P4 k=" + tam + " con poda");
            verificarCiclo(dist, cVor, mVor[COSTE], "P4 k=" + tam + " voraz");
            if (mSin[COSTE] != mCon[COSTE]) {
                throw new IllegalStateException("Discrepancia en P4 para k=" + tam);
            }

            long[] tSin = medirTiempos(dist, 0);
            long[] tCon = medirTiempos(dist, 1);
            long[] tVor = medirTiempos(dist, 2);

            String inst = "camaras_" + tam;
            filasCSV[idx++] = filaCSV(inst, tam, "TSP_BT_Sin_Poda", mSin, tSin);
            filasCSV[idx++] = filaCSV(inst, tam, "TSP_BT_Con_Poda", mCon, tCon);
            filasCSV[idx++] = filaCSV(inst, tam, "TSP_Voraz_Vecino", mVor, tVor);
        }
        return filasCSV;
    }

    /**
     * Verifica con 5 camaras un contraejemplo donde el Vecino Mas Cercano es suboptimo
     * frente al backtracking exacto (comprobando que el exacto encuentra un ciclo mas corto).
     *
     * @throws IllegalStateException si la verificacion falla
     */
    private static void verificarContraejemploVoraz() {
        // 5 camaras en la fila 2: Voraz hace 0->1->2->4->3->0 (coste 12),
        // mientras el optimo hace 0->1->3->4->2->0 (coste 10).
        int[][] cam = {{2, 2}, {2, 3}, {2, 1}, {2, 5}, {2, 0}};
        long[][] d = construirMatrizDistancias(cam);
        int[] cSin = new int[5], cCon = new int[5], cVor = new int[5];
        long[] mSin = resolverBacktracking(d, cSin, false);
        long[] mCon = resolverBacktracking(d, cCon, true);
        long[] mVor = resolverVoraz(d, cVor);

        verificarCiclo(d, cSin, mSin[COSTE], "P4 contraejemplo sin poda");
        verificarCiclo(d, cCon, mCon[COSTE], "P4 contraejemplo con poda");
        verificarCiclo(d, cVor, mVor[COSTE], "P4 contraejemplo voraz");
        if (mSin[COSTE] != mCon[COSTE] || mCon[COSTE] >= mVor[COSTE]) {
            throw new IllegalStateException("Fallo en verificacion de contraejemplo TSP.");
        }
        System.out.println("Verificacion P4 (contraejemplo 5 camaras: optimo=" + mCon[COSTE]
                + " < voraz=" + mVor[COSTE] + "): OK\n");
    }

    /**
     * Muestra por consola el mapa con las camaras, el orden del ciclo optimo encontrado,
     * las distancias Manhattan de cada tramo y el coste geometrico final.
     *
     * @param titulo encabezado del bloque de resultados
     * @param mapa matriz del mapa
     * @param alimento coordenada del alimento
     * @param camaras coordenadas de las camaras
     * @param dist matriz de distancias Manhattan
     * @param ciclo orden optimo de visita de las camaras
     * @param costeTotal coste geometrico total del ciclo cerrado
     */
    private static void mostrarCiclo(String titulo, int[][] mapa, int[] alimento, int[][] camaras,
                                     long[][] dist, int[] ciclo, long costeTotal) {
        int n = mapa.length;
        boolean[][] vacia = new boolean[n][n];
        VisualizadorMapa.mostrarSeleccion(titulo, mapa, vacia, false, alimento, camaras,
                null, null, costeTotal, 1L);

        System.out.print("Ciclo optimo de camaras: ");
        int k = ciclo.length;
        for (int i = 0; i < k; i++) {
            int a = ciclo[i], b = ciclo[(i + 1) % k];
            System.out.print("C" + a + "(" + camaras[a][0] + "," + camaras[a][1] + ")");
            System.out.print(" -[" + dist[a][b] + "]-> ");
        }
        int ini = ciclo[0];
        System.out.println("C" + ini + "(" + camaras[ini][0] + "," + camaras[ini][1] + ")");
        System.out.println();
    }

    /**
     * Calienta la JVM 3 iteraciones y cronometra 20 vueltas en nanosegundos.
     *
     * @param dist matriz de distancias Manhattan
     * @param tipo 0 = BT sin poda, 1 = BT con poda, 2 = Voraz
     * @return array {tiempoMinNs, tiempoMediaNs}
     */
    private static long[] medirTiempos(long[][] dist, int tipo) {
        int[] buf = new int[dist.length];
        for (int i = 0; i < CALENTAMIENTO_JVM; i++) {
            ejecutarTipo(dist, buf, tipo);
        }
        long mejor = Long.MAX_VALUE, suma = 0;
        for (int i = 0; i < VUELTAS_MEDICION; i++) {
            long t0 = System.nanoTime();
            ejecutarTipo(dist, buf, tipo);
            long dt = System.nanoTime() - t0;
            suma += dt;
            if (dt < mejor) mejor = dt;
        }
        return new long[]{mejor, suma / VUELTAS_MEDICION};
    }

    /**
     * Ejecuta la estrategia de TSP indicada por su codigo numerico.
     *
     * @param dist matriz de distancias Manhattan
     * @param ciclo array de salida para el ciclo
     * @param tipo 0 = BT sin poda, 1 = BT con poda, 2 = Voraz
     */
    private static void ejecutarTipo(long[][] dist, int[] ciclo, int tipo) {
        if (tipo == 0) {
            resolverBacktracking(dist, ciclo, false);
        } else if (tipo == 1) {
            resolverBacktracking(dist, ciclo, true);
        } else {
            resolverVoraz(dist, ciclo);
        }
    }

    /**
     * Formatea una fila CSV para el Problema 4 respetando la cabecera unificada de Main.
     *
     * @param inst nombre de la instancia (p. ej. camaras_4)
     * @param k numero de camaras
     * @param alg nombre de la estrategia
     * @param met metricas obtenidas
     * @param t array {tiempoMinNs, tiempoMediaNs}
     * @return linea formateada para comparacion.csv
     */
    private static String filaCSV(String inst, int k, String alg, long[] met, long[] t) {
        return "P4," + inst + "," + k + "," + alg + "," + met[COSTE] + ",1,"
                + met[ESTADOS] + "," + met[PODAS] + "," + t[0] + "," + t[1];
    }

    /**
     * Devuelve la distancia minima entre dos camaras distintas en la matriz de distancias.
     *
     * @param dist matriz cuadrada de distancias en long
     * @return menor distancia fuera de la diagonal
     */
    private static long aristaMinima(long[][] dist) {
        int k = dist.length;
        long min = Long.MAX_VALUE;
        for (int i = 0; i < k; i++) {
            for (int j = i + 1; j < k; j++) {
                if (dist[i][j] < min) {
                    min = dist[i][j];
                }
            }
        }
        return min == Long.MAX_VALUE ? 0L : min;
    }

    /**
     * Copia las primeras tam camaras en una nueva matriz int[tam][2].
     *
     * @param camaras matriz original de camaras
     * @param tam numero de camaras a extraer
     * @return subconjunto de las primeras tam camaras
     */
    private static int[][] copiarPrimerasCamaras(int[][] camaras, int tam) {
        int[][] sub = new int[tam][2];
        for (int i = 0; i < tam; i++) {
            sub[i][0] = camaras[i][0];
            sub[i][1] = camaras[i][1];
        }
        return sub;
    }
}
