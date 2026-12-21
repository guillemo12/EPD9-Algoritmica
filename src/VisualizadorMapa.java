/**
 * Utilidad estática para mostrar por consola el mapa de feromonas y la ruta obtenida
 * en ASCII, respetando la prioridad oficial: {@code I > F > * > C > A > .}.
 *
 * @see #mostrarResultado(String, int[][], int[][], long, int[], int[][], long, long)
 */
public final class VisualizadorMapa {

    /** Constructor privado para impedir la instanciación de esta clase de utilidades. */
    private VisualizadorMapa() {
    }

    /**
     * Imprime el tablero, la leyenda, las coordenadas de la ruta con su intensidad,
     * el alimento, las cámaras, el coste total y las métricas opcionales.
     *
     * @param titulo           encabezado del bloque de resultados.
     * @param mapa             matriz cuadrada {@code N x N} de intensidades no negativas.
     * @param ruta             secuencia {@code int[k][2]} de la ruta, o {@code null} si no hay camino.
     * @param coste            coste total del recorrido.
     * @param alimento         coordenada {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras          coordenadas {@code int[m][2]} de las cámaras, o {@code null}.
     * @param nodosExplorados  nodos explorados ({@code 0L} para ocultarlo).
     * @param caminosCompletos caminos simples completos evaluados ({@code 0L} para ocultarlo).
     * @throws IllegalArgumentException si {@code mapa} no es válido.
     */
    public static void mostrarResultado(String titulo, int[][] mapa, int[][] ruta, long coste,
                                        int[] alimento, int[][] camaras,
                                        long nodosExplorados, long caminosCompletos) {
        RutaMaestra.validarMapa(mapa);
        int n = mapa.length;

        System.out.println("============================================================");
        System.out.println(titulo);
        System.out.println("============================================================");
        if (ruta == null) {
            System.out.println("Estado: no se encontró una ruta válida hasta el destino.");
            System.out.println();
            return;
        }

        char[][] tablero = construirMatrizSimbolos(n, ruta, alimento, camaras);
        imprimirMapa(tablero, n);
        System.out.println("Leyenda (prioridad): I=Inicio | F=Destino | *=Ruta | C=Camara | A=Alimento | .=Tunel");
        if (n == 1) {
            System.out.println("Nota: para N=1, Inicio (0,0) y Destino (0,0) coinciden; prevalece 'I'.");
        }

        imprimirRuta(mapa, ruta);
        imprimirCoordenadasEspeciales(alimento, camaras);

        System.out.println("Longitud del camino: " + ruta.length + " celdas");
        System.out.println("Coste total: " + coste);
        if (nodosExplorados > 0) {
            System.out.println("Nodos/estados explorados: " + nodosExplorados);
        }
        if (caminosCompletos > 0) {
            System.out.println("Soluciones encontradas: " + caminosCompletos);
        }
        System.out.println();
    }

    /**
     * Muestra por consola un mapa con celdas seleccionadas en una matriz booleana
     * (usado por Problema 2 para intersección de rutas y Problema 3 para Subset Sum).
     *
     * @param titulo              encabezado del bloque de resultados.
     * @param mapa                matriz cuadrada {@code N x N} de intensidades no negativas.
     * @param seleccion           matriz {@code boolean[N][N]} con las celdas marcadas con {@code '*'}.
     * @param marcarInicioDestino {@code true} para marcar {@code I}/{@code F}; {@code false} si no es recorrido.
     * @param alimento            coordenada {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras             coordenadas {@code int[m][2]} de las cámaras, o {@code null}.
     * @param etiquetaCoords      texto previo a la lista de coordenadas seleccionadas.
     * @param separadorCoords     separador entre coordenadas (p. ej. {@code ", "} o {@code " + "}).
     * @param coste               coste final o suma objetivo.
     * @param soluciones          número de soluciones encontradas ({@code K} o total de subconjuntos).
     */
    public static void mostrarSeleccion(String titulo, int[][] mapa, boolean[][] seleccion,
                                        boolean marcarInicioDestino, int[] alimento, int[][] camaras,
                                        String etiquetaCoords, String separadorCoords,
                                        long coste, long soluciones) {
        RutaMaestra.validarMapa(mapa);
        int n = mapa.length;

        System.out.println("============================================================");
        System.out.println(titulo);
        System.out.println("============================================================");

        char[][] tablero = construirBase(n, alimento, camaras);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (seleccion[i][j]) {
                    tablero[i][j] = '*';
                }
            }
        }
        if (marcarInicioDestino) {
            tablero[n - 1][n - 1] = 'F';
            tablero[0][0] = 'I';
        }

        imprimirMapa(tablero, n);
        System.out.println(marcarInicioDestino
                ? "Leyenda (prioridad): I=Inicio | F=Destino | *=Interseccion | C=Camara | A=Alimento | .=Tunel"
                : "Leyenda: *=Celda seleccionada | C=Camara | A=Alimento | .=Tunel");

        if (etiquetaCoords != null) {
            System.out.print(etiquetaCoords);
            boolean primero = true;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (seleccion[i][j]) {
                        if (!primero) {
                            System.out.print(separadorCoords);
                        }
                        System.out.print("(" + i + "," + j + ")[" + mapa[i][j] + "]");
                        primero = false;
                    }
                }
            }
            if (primero) {
                System.out.print("{} (vacio)");
            }
            System.out.println();
        }

        imprimirCoordenadasEspeciales(alimento, camaras);
        System.out.println("Coste final: " + coste);
        System.out.println("Soluciones encontradas: " + soluciones);
        System.out.println();
    }

    /**
     * Construye las capas base del tablero ({@code '.'}, {@code 'A'} y {@code 'C'}).
     *
     * @param n        dimensión {@code N} del mapa cuadrado.
     * @param alimento posición {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras  posiciones de las cámaras, o {@code null}.
     * @return matriz {@code char[n][n]} inicializada con túneles, alimento y cámaras.
     */
    private static char[][] construirBase(int n, int[] alimento, int[][] camaras) {
        char[][] tablero = new char[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                tablero[i][j] = '.';
            }
        }
        if (alimento != null && alimento.length == 2 && enRango(alimento[0], alimento[1], n)) {
            tablero[alimento[0]][alimento[1]] = 'A';
        }
        if (camaras != null) {
            for (int i = 0; i < camaras.length; i++) {
                if (camaras[i] != null && camaras[i].length == 2
                        && enRango(camaras[i][0], camaras[i][1], n)) {
                    tablero[camaras[i][0]][camaras[i][1]] = 'C';
                }
            }
        }
        return tablero;
    }

    /**
     * Construye la matriz {@code char[n][n]} pintando capas de menor a mayor prioridad
     * ({@code '.'}, {@code 'A'}, {@code 'C'}, {@code '*'}, {@code 'F'}, {@code 'I'}).
     *
     * @param n        dimensión {@code N} del mapa cuadrado.
     * @param ruta     coordenadas del camino seleccionado.
     * @param alimento posición {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras  posiciones de las cámaras, o {@code null}.
     * @return matriz de símbolos lista para imprimir.
     */
    private static char[][] construirMatrizSimbolos(int n, int[][] ruta, int[] alimento, int[][] camaras) {
        char[][] tablero = construirBase(n, alimento, camaras);
        for (int i = 0; i < ruta.length; i++) {
            if (ruta[i] != null && ruta[i].length == 2 && enRango(ruta[i][0], ruta[i][1], n)) {
                tablero[ruta[i][0]][ruta[i][1]] = '*';
            }
        }
        tablero[n - 1][n - 1] = 'F';
        tablero[0][0] = 'I';
        return tablero;
    }

    /**
     * Imprime el tablero con índices de fila y columna ajustando el ancho si {@code N > 100}.
     *
     * @param tablero matriz {@code char[n][n]} de símbolos.
     * @param n       dimensión {@code N} del tablero.
     */
    private static void imprimirMapa(char[][] tablero, int n) {
        int ancho = Math.max(2, String.valueOf(n - 1).length());
        String fmtIdx = "%" + ancho + "d ";
        String fmtCel = "%" + ancho + "c ";
        StringBuilder margen = new StringBuilder();
        for (int k = 0; k < ancho + 2; k++) {
            margen.append(' ');
        }

        System.out.print(margen);
        for (int j = 0; j < n; j++) {
            System.out.printf(fmtIdx, j);
        }
        System.out.println();

        for (int i = 0; i < n; i++) {
            System.out.printf("%" + ancho + "d: ", i);
            for (int j = 0; j < n; j++) {
                System.out.printf(fmtCel, tablero[i][j]);
            }
            System.out.println();
        }
    }

    /**
     * Imprime la secuencia de celdas de la ruta con formato {@code (fila,col)[intensidad]}.
     *
     * @param mapa matriz cuadrada {@code N x N} con las intensidades.
     * @param ruta secuencia ordenada de coordenadas de la ruta.
     */
    private static void imprimirRuta(int[][] mapa, int[][] ruta) {
        StringBuilder sb = new StringBuilder("Coordenadas ruta: ");
        for (int i = 0; i < ruta.length; i++) {
            int f = ruta[i][0];
            int c = ruta[i][1];
            if (i > 0) {
                sb.append(" -> ");
            }
            sb.append('(').append(f).append(',').append(c).append(')')
                    .append('[').append(mapa[f][c]).append(']');
        }
        System.out.println(sb.toString());
    }

    /**
     * Muestra las coordenadas del alimento y de las cámaras cuando están presentes.
     *
     * @param alimento posición {@code {fila, columna}} del alimento, o {@code null}.
     * @param camaras  posiciones de las cámaras, o {@code null}/vacío.
     */
    private static void imprimirCoordenadasEspeciales(int[] alimento, int[][] camaras) {
        if (alimento != null && alimento.length == 2) {
            System.out.println("Alimento: (" + alimento[0] + "," + alimento[1] + ")");
        }
        if (camaras != null && camaras.length > 0) {
            StringBuilder sb = new StringBuilder("Camaras: ");
            for (int i = 0; i < camaras.length; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append('(').append(camaras[i][0]).append(',').append(camaras[i][1]).append(')');
            }
            System.out.println(sb.toString());
        }
    }

    /**
     * Indica si {@code (f, c)} está dentro del rango {@code [0, n - 1]}.
     *
     * @param f índice de fila.
     * @param c índice de columna.
     * @param n dimensión {@code N} del mapa cuadrado.
     * @return {@code true} si está dentro de los límites; {@code false} en caso contrario.
     */
    private static boolean enRango(int f, int c, int n) {
        return f >= 0 && f < n && c >= 0 && c < n;
    }
}
