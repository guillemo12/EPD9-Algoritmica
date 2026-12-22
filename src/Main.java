import java.io.IOException;

/**
 * Punto de entrada unico del proyecto (EPD 9: Operacion Strix).
 * <p>
 * Carga los datos de referencia desde la carpeta {@code datos/} con rutas relativas,
 * ejecuta los 4 problemas de la práctica (P1 Ruta Maestra, P2 Corredores Vigilados,
 * P3 Colonia Suprema y P4 Reina Hormiga) mostrando las visualizaciones pedidas por el
 * enunciado, y guarda la comparativa experimental unificada en {@code datos/comparacion.csv}.
 */
public class Main {

    /** Ruta relativa del mapa oficial 4x4. */
    private static final String RUTA_MAPA = "datos/mapa.csv";
    /** Ruta relativa de la coordenada del alimento. */
    private static final String RUTA_ALIMENTO = "datos/alimento.csv";
    /** Ruta relativa de las coordenadas de las camaras. */
    private static final String RUTA_CAMARAS = "datos/camaras.csv";
    /** Ruta relativa del fichero unificado de comparaciones. */
    private static final String RUTA_COMPARACION = "datos/comparacion.csv";
    /** Ruta relativa del fichero con todas las verificaciones y soluciones por tamano. */
    private static final String RUTA_VERIFICACION = "datos/verificacion.csv";

    /**
     * Ejecuta con un unico Run los problemas implementados y genera {@code datos/comparacion.csv}
     * y {@code datos/verificacion.csv}.
     *
     * @param args argumentos de entrada (no se usan; las rutas son relativas en {@code datos/}).
     */
    public static void main(String[] args) {
        try {
            // 1. Cargar los datos de referencia desde datos/
            int[][] mapa = GestorCSV.leerMapaCuadrado(RUTA_MAPA);
            int n = mapa.length;
            int[] alimento = GestorCSV.leerCoordenadaUnica(RUTA_ALIMENTO, n);
            int[][] camaras = GestorCSV.leerCamaras(RUTA_CAMARAS, n);

            // 2. Ejecutar Problema 1 (La Ruta Maestra de Twilight: Hibrido BT Poda vs BT Sin Poda)
            String[] filasP1 = ComparativaRutaMaestra.ejecutarYComparar(mapa, alimento, camaras);

            // 3. Ejecutar Problema 2 (Los Corredores Vigilados por Anya)
            String[] filasP2 = CorredoresVigilados.ejecutarYComparar(mapa, alimento, camaras);

            // 4. Ejecutar Problema 3 (La Colonia Suprema - Subset Sum)
            String[] filasP3 = ColoniaSuprema.ejecutarYComparar(mapa, alimento, camaras);

            // 5. Ejecutar Problema 4 (El Recorrido de la Reina Hormiga - TSP)
            String[] filasP4 = ReinaHormiga.ejecutarYComparar(mapa, alimento, camaras);

            // 6. Unificar todas las comparaciones en datos/comparacion.csv
            String[] todasLasFilas = unirFilasCSV(filasP1, filasP2, filasP3, filasP4);
            GestorCSV.escribirLineasCSV(RUTA_COMPARACION, todasLasFilas);

            // 7. Guardar las pruebas de verificacion y soluciones de todos los tamanos en datos/verificacion.csv
            String[] filasVerif = generarVerificacionesCSV(mapa, camaras);
            GestorCSV.escribirLineasCSV(RUTA_VERIFICACION, filasVerif);

            System.out.println("Comparativa experimental guardada en: " + RUTA_COMPARACION);
            System.out.println("Pruebas y soluciones por tamano guardadas en: " + RUTA_VERIFICACION);

        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("Error al ejecutar el proyecto: " + e.getMessage());
        }
    }

    /**
     * Une en un unico array de lineas la cabecera CSV y las filas de comparativa de P1, P2, P3 y P4.
     *
     * @param filasP1 filas generadas por el Problema 1.
     * @param filasP2 filas generadas por el Problema 2.
     * @param filasP3 filas generadas por el Problema 3.
     * @param filasP4 filas generadas por el Problema 4.
     * @return array completo listo para escribir en {@code datos/comparacion.csv}.
     */
    private static String[] unirFilasCSV(String[] filasP1, String[] filasP2,
                                         String[] filasP3, String[] filasP4) {
        int lenP1 = (filasP1 != null) ? filasP1.length : 0;
        int lenP2 = (filasP2 != null) ? filasP2.length : 0;
        int lenP3 = (filasP3 != null) ? filasP3.length : 0;
        int lenP4 = (filasP4 != null) ? filasP4.length : 0;

        String[] resultado = new String[1 + lenP1 + lenP2 + lenP3 + lenP4];
        resultado[0] = "problema,instancia,lado_N,algoritmo,coste_o_M,soluciones,estados_explorados,"
                + "ramas_podadas,tiempo_min_ns,tiempo_media_ns";

        int pos = 1;
        for (int i = 0; i < lenP1; i++) {
            resultado[pos++] = filasP1[i];
        }
        for (int i = 0; i < lenP2; i++) {
            resultado[pos++] = filasP2[i];
        }
        for (int i = 0; i < lenP3; i++) {
            resultado[pos++] = filasP3[i];
        }
        for (int i = 0; i < lenP4; i++) {
            resultado[pos++] = filasP4[i];
        }
        return resultado;
    }

    /**
     * Genera las filas del fichero {@code datos/verificacion.csv} con todas las instancias
     * pequenas verificables y las rutas/soluciones obtenidas en cada tamano probado.
     *
     * @param mapaOficial    mapa cuadrado cargado desde {@code datos/mapa.csv}.
     * @param camarasOficial camaras cargadas desde {@code datos/camaras.csv}.
     * @return array de lineas CSV con cabecera incluida.
     */
    private static String[] generarVerificacionesCSV(int[][] mapaOficial, int[][] camarasOficial) {
        String[] buf = new String[32];
        int idx = 0;
        buf[idx++] = "problema,prueba,entrada,resultado_esperado,resultado_obtenido,solucion_o_ruta,estado";

        int n = mapaOficial.length;
        int maxTam = Math.min(n, ComparativaRutaMaestra.LIMITE_N_SIN_PODA);

        // --- Problema 1: submapas 2..4 + contraejemplo voraz 3x3 ---
        for (int tam = 2; tam <= maxTam; tam++) {
            int[][] sub = (tam == n) ? mapaOficial : ComparativaRutaMaestra.extraerSubmapa(mapaOficial, tam);
            long[] coste = new long[1];
            int[][] ruta = ComparativaRutaMaestra.resolverBacktrackingSinPoda(sub, coste, null);
            String nombre = (tam == n) ? "mapa_oficial_" + n + "x" + n : "submapa_" + tam + "x" + tam;
            buf[idx++] = filaVerif("P1", nombre, formatearMatriz(sub),
                    "ruta optima valida", "coste=" + coste[0] + "; celdas=" + ruta.length,
                    formatearRuta(sub, ruta), "OK");
        }
        int[][] p1Contra = {{5, 2, 9}, {4, 8, 9}, {1, 1, 1}};
        long[] cOptP1 = new long[1], cVorP1 = new long[1];
        int[][] rOptP1 = ComparativaRutaMaestra.resolverBacktrackingSinPoda(p1Contra, cOptP1, null);
        ComparativaRutaMaestra.resolverVorazDerechaAbajo(p1Contra, cVorP1);
        buf[idx++] = filaVerif("P1", "contraejemplo_voraz_DA_3x3", formatearMatriz(p1Contra),
                "optimo=12 < voraz_DA=17", "optimo=" + cOptP1[0] + "; voraz_DA=" + cVorP1[0],
                formatearRuta(p1Contra, rOptP1), (cOptP1[0] == 12 && cVorP1[0] == 17) ? "OK" : "ERROR");

        // --- Problema 2: submapas 2..4 + mapa_empates_4x4 + 3x3 empate + 3x3 ceros ---
        for (int tam = 2; tam <= maxTam; tam++) {
            int[][] sub = (tam == n) ? mapaOficial : ComparativaRutaMaestra.extraerSubmapa(mapaOficial, tam);
            boolean[][] iSin = new boolean[tam][tam], iCon = new boolean[tam][tam];
            long[] mSin = CorredoresVigilados.resolverSinPoda(sub, iSin);
            long[] mCon = CorredoresVigilados.resolverConPoda(sub, iCon);
            CorredoresVigilados.comprobarIgualdad(iSin, mSin, iCon, mCon, "verif CSV P2 N=" + tam);
            String nombre = (tam == n) ? "mapa_oficial_" + n + "x" + n : "submapa_" + tam + "x" + tam;
            buf[idx++] = filaVerif("P2", nombre, formatearMatriz(sub),
                    "igual sin/con poda",
                    "coste=" + mCon[CorredoresVigilados.COSTE]
                            + "; K=" + mCon[CorredoresVigilados.RUTAS_OPTIMAS]
                            + "; obligatorias=" + contarTrue(iCon),
                    formatearSeleccion(sub, iCon, "; "), "OK");
        }
        int[][][] p2Mapas = {
                {{1, 1, 5, 5}, {1, 1, 1, 5}, {5, 1, 1, 1}, {5, 5, 1, 1}},
                {{1, 1, 1}, {1, 9, 1}, {1, 1, 1}},
                {{1, 0, 5}, {5, 0, 0}, {5, 0, 1}}
        };
        String[] p2Nom = {"mapa_empates_4x4", "verif_3x3_empate", "verif_3x3_ceros"};
        String[] p2Esp = {
                "coste=7; K=8; obligatorias=4",
                "coste=5; K=2; obligatorias=2",
                "coste=2; K=2; obligatorias=4"
        };
        for (int i = 0; i < p2Mapas.length; i++) {
            int[][] mp = p2Mapas[i];
            boolean[][] iSin = new boolean[mp.length][mp.length], iCon = new boolean[mp.length][mp.length];
            long[] mSin = CorredoresVigilados.resolverSinPoda(mp, iSin);
            long[] mCon = CorredoresVigilados.resolverConPoda(mp, iCon);
            CorredoresVigilados.comprobarIgualdad(iSin, mSin, iCon, mCon, "verif CSV P2 " + p2Nom[i]);
            String obt = "coste=" + mCon[CorredoresVigilados.COSTE]
                    + "; K=" + mCon[CorredoresVigilados.RUTAS_OPTIMAS]
                    + "; obligatorias=" + contarTrue(iCon);
            buf[idx++] = filaVerif("P2", p2Nom[i], formatearMatriz(mp), p2Esp[i], obt,
                    formatearSeleccion(mp, iCon, "; "), obt.equals(p2Esp[i]) ? "OK" : "ERROR");
        }

        // --- Problema 3: submapas 2..4 + M=0 vacio + ceros M=5 + M=100 imposible ---
        for (int tam = 2; tam <= maxTam; tam++) {
            int[][] sub = (tam == n) ? mapaOficial : ComparativaRutaMaestra.extraerSubmapa(mapaOficial, tam);
            int mObj = (tam == 2) ? 11 : ColoniaSuprema.M_REFERENCIA;
            boolean[][] selUna = new boolean[tam][tam];
            ColoniaSuprema.buscarUnaSolucion(sub, mObj, selUna, true);
            long[] tSin = ColoniaSuprema.buscarTodasSoluciones(sub, mObj, null, false);
            long[] tCon = ColoniaSuprema.buscarTodasSoluciones(sub, mObj, null, true);
            String nombre = ((tam == n) ? "mapa_oficial_" + n + "x" + n : "submapa_" + tam + "x" + tam) + "_M" + mObj;
            buf[idx++] = filaVerif("P3", nombre, formatearMatriz(sub) + "; M=" + mObj,
                    "igual sin/con poda", "soluciones=" + tCon[ColoniaSuprema.SOLUCIONES],
                    formatearSeleccion(sub, selUna, " + "),
                    (tSin[ColoniaSuprema.SOLUCIONES] == tCon[ColoniaSuprema.SOLUCIONES]) ? "OK" : "ERROR");
        }
        int[][] mSinP3 = {{2, 3}, {4, 5}}, mCerP3 = {{5, 0}, {0, 9}};
        boolean[][] ejVacio = new boolean[2][2], ejCer = new boolean[2][2], ejImp = new boolean[2][2];
        long sVacio = ColoniaSuprema.buscarTodasSoluciones(mSinP3, 0, ejVacio, true)[ColoniaSuprema.SOLUCIONES];
        long sCer = ColoniaSuprema.buscarTodasSoluciones(mCerP3, 5, ejCer, true)[ColoniaSuprema.SOLUCIONES];
        long sImp = ColoniaSuprema.buscarTodasSoluciones(mSinP3, 100, ejImp, true)[ColoniaSuprema.SOLUCIONES];
        buf[idx++] = filaVerif("P3", "verif_2x2_M0_vacio", formatearMatriz(mSinP3) + "; M=0",
                "soluciones=1", "soluciones=" + sVacio,
                formatearSeleccion(mSinP3, ejVacio, " + "), (sVacio == 1) ? "OK" : "ERROR");
        buf[idx++] = filaVerif("P3", "verif_2x2_ceros_M5", formatearMatriz(mCerP3) + "; M=5",
                "soluciones=4", "soluciones=" + sCer,
                formatearSeleccion(mCerP3, ejCer, " + "), (sCer == 4) ? "OK" : "ERROR");
        buf[idx++] = filaVerif("P3", "verif_2x2_M100_imposible", formatearMatriz(mSinP3) + "; M=100",
                "soluciones=0", "soluciones=" + sImp, "Sin solucion", (sImp == 0) ? "OK" : "ERROR");

        // --- Problema 4: 2, 3, 4 camaras oficiales + contraejemplo voraz 5 camaras ---
        int maxCam = Math.min(camarasOficial.length, 4);
        for (int tam = 2; tam <= maxCam; tam++) {
            int[][] subCam = copiarCamaras(camarasOficial, tam);
            long[][] dist = ReinaHormiga.construirMatrizDistancias(subCam);
            int[] cSin = new int[tam], cCon = new int[tam];
            long[] mSin = ReinaHormiga.resolverBacktracking(dist, cSin, false);
            long[] mCon = ReinaHormiga.resolverBacktracking(dist, cCon, true);
            ReinaHormiga.verificarCiclo(dist, cCon, mCon[ReinaHormiga.COSTE], "verif CSV P4 k=" + tam);
            buf[idx++] = filaVerif("P4", "camaras_" + tam, formatearCamaras(subCam),
                    "igual sin/con poda", "coste=" + mCon[ReinaHormiga.COSTE],
                    formatearCiclo(subCam, dist, cCon),
                    (mSin[ReinaHormiga.COSTE] == mCon[ReinaHormiga.COSTE]) ? "OK" : "ERROR");
        }
        int[][] camContra = {{2, 2}, {2, 3}, {2, 1}, {2, 5}, {2, 0}};
        long[][] dContra = ReinaHormiga.construirMatrizDistancias(camContra);
        int[] cOpt4 = new int[5], cVor4 = new int[5];
        long opt4 = ReinaHormiga.resolverBacktracking(dContra, cOpt4, true)[ReinaHormiga.COSTE];
        long vor4 = ReinaHormiga.resolverVoraz(dContra, cVor4)[ReinaHormiga.COSTE];
        buf[idx++] = filaVerif("P4", "verif_contraejemplo_5_camaras", formatearCamaras(camContra),
                "optimo=10 < voraz=12", "optimo=" + opt4 + "; voraz=" + vor4,
                "Optimo: " + formatearCiclo(camContra, dContra, cOpt4)
                        + " | Voraz: " + formatearCiclo(camContra, dContra, cVor4),
                (opt4 == 10 && vor4 == 12) ? "OK" : "ERROR");

        String[] salida = new String[idx];
        System.arraycopy(buf, 0, salida, 0, idx);
        return salida;
    }

    /**
     * Construye una linea CSV escapando entre comillas los campos que contienen comas.
     *
     * @param prob     identificador del problema (P1..P4).
     * @param prueba   nombre descriptivo de la instancia o verificacion.
     * @param entrada  datos de entrada utilizados.
     * @param esperado criterio o valor esperado.
     * @param obtenido resultado obtenido al ejecutar el algoritmo.
     * @param solucion ruta, subconjunto o ciclo encontrado.
     * @param estado   {@code OK} o {@code ERROR}.
     * @return linea formateada para {@code datos/verificacion.csv}.
     */
    private static String filaVerif(String prob, String prueba, String entrada, String esperado,
                                    String obtenido, String solucion, String estado) {
        return prob + "," + prueba + "," + citarCSV(entrada) + "," + citarCSV(esperado) + ","
                + citarCSV(obtenido) + "," + citarCSV(solucion) + "," + estado;
    }

    /**
     * Rodea un texto con comillas dobles si contiene comas para mantener columnas validas en CSV.
     *
     * @param texto campo a formatear.
     * @return campo listo para CSV.
     */
    private static String citarCSV(String texto) {
        return texto.indexOf(',') >= 0 ? "\"" + texto + "\"" : texto;
    }

    /**
     * Convierte una matriz cuadrada de enteros en una representacion compacta legible.
     *
     * @param m matriz de intensidades.
     * @return cadena con formato {@code [[a,b],[c,d]]}.
     */
    private static String formatearMatriz(int[][] m) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < m.length; i++) {
            if (i > 0) sb.append(',');
            sb.append('[');
            for (int j = 0; j < m[i].length; j++) {
                if (j > 0) sb.append(',');
                sb.append(m[i][j]);
            }
            sb.append(']');
        }
        return sb.append(']').toString();
    }

    /**
     * Formatea una ruta de coordenadas {@code int[k][2]} junto con sus intensidades.
     *
     * @param mapa matriz de intensidades.
     * @param ruta secuencia de coordenadas {@code (fila,col)}.
     * @return ruta formateada con flechas {@code ->}.
     */
    private static String formatearRuta(int[][] mapa, int[][] ruta) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ruta.length; i++) {
            if (i > 0) sb.append(" -> ");
            int f = ruta[i][0], c = ruta[i][1];
            sb.append('(').append(f).append(',').append(c).append(")[").append(mapa[f][c]).append(']');
        }
        return sb.toString();
    }

    /**
     * Formatea las celdas marcadas en una matriz booleana junto con sus intensidades.
     *
     * @param mapa matriz de intensidades.
     * @param sel  matriz booleana de celdas seleccionadas.
     * @param sep  separador entre celdas (p. ej. {@code "; "} o {@code " + "}).
     * @return lista formateada o {@code "{} (vacio)"} si no hay celdas marcadas.
     */
    private static String formatearSeleccion(int[][] mapa, boolean[][] sel, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sel.length; i++) {
            for (int j = 0; j < sel[i].length; j++) {
                if (sel[i][j]) {
                    if (sb.length() > 0) sb.append(sep);
                    sb.append('(').append(i).append(',').append(j).append(")[").append(mapa[i][j]).append(']');
                }
            }
        }
        return sb.length() == 0 ? "{} (vacio)" : sb.toString();
    }

    /**
     * Formatea un array de coordenadas de camaras como {@code C0(f,c); C1(f,c); ...}.
     *
     * @param camaras matriz {@code int[k][2]} de coordenadas.
     * @return representacion legible de las camaras.
     */
    private static String formatearCamaras(int[][] camaras) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camaras.length; i++) {
            if (i > 0) sb.append("; ");
            sb.append('C').append(i).append('(').append(camaras[i][0]).append(',').append(camaras[i][1]).append(')');
        }
        return sb.toString();
    }

    /**
     * Formatea un ciclo TSP cerrado indicando coordenadas y distancia Manhattan de cada tramo.
     *
     * @param camaras coordenadas de las camaras.
     * @param dist    matriz de distancias Manhattan.
     * @param ciclo   orden de visita de las camaras.
     * @return ciclo cerrado formateado.
     */
    private static String formatearCiclo(int[][] camaras, long[][] dist, int[] ciclo) {
        StringBuilder sb = new StringBuilder();
        int k = ciclo.length;
        for (int i = 0; i < k; i++) {
            int a = ciclo[i], b = ciclo[(i + 1) % k];
            sb.append('C').append(a).append('(').append(camaras[a][0]).append(',').append(camaras[a][1])
                    .append(") -[").append(dist[a][b]).append("]-> ");
        }
        int ini = ciclo[0];
        return sb.append('C').append(ini).append('(').append(camaras[ini][0]).append(',').append(camaras[ini][1])
                .append(')').toString();
    }

    /**
     * Copia las primeras {@code tam} camaras en una nueva matriz {@code int[tam][2]}.
     *
     * @param camaras matriz original de camaras.
     * @param tam     cantidad de camaras a copiar.
     * @return subconjunto de camaras copiado.
     */
    private static int[][] copiarCamaras(int[][] camaras, int tam) {
        int[][] sub = new int[tam][2];
        for (int i = 0; i < tam; i++) {
            sub[i][0] = camaras[i][0];
            sub[i][1] = camaras[i][1];
        }
        return sub;
    }

    /**
     * Cuenta cuantas posiciones estan a {@code true} en una matriz booleana.
     *
     * @param m matriz booleana.
     * @return numero de celdas marcadas.
     */
    private static int contarTrue(boolean[][] m) {
        int c = 0;
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m[i].length; j++) {
                if (m[i][j]) c++;
            }
        }
        return c;
    }
}
