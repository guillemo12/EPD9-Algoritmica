/**
 * Utilidad estática para el renderizado por consola del mapa de feromonas y de
 * la ruta obtenida, utilizando exclusivamente arrays primitivos y caracteres
 * ASCII estándar.
 * <p>
 * Dibuja la cuadrícula respetando la prioridad oficial de símbolos definida en
 * la práctica: {@code Inicio (I) > Destino (F) > Ruta (*) > Camara (C) >
 * Alimento (A) > Tunel (.)}. Además, imprime la leyenda, las coordenadas de la
 * ruta con la intensidad de cada celda, las posiciones del alimento y de las
 * cámaras, el coste total y, cuando procede, las métricas de exploración.
 * <p>
 * En mapas {@code 1 x 1}, donde inicio y destino coinciden en {@code (0,0)},
 * prevalece el símbolo {@code I} por prioridad. Al ser una clase de utilidades
 * pura sin estado ni importaciones externas, se declara {@code final}, con
 * constructor privado y un único punto de entrada público {@code static}.
 *
 * @see #mostrarResultado(String, int[][], int[][], long, int[], int[][], long, long)
 */
public final class VisualizadorMapa {

    /**
     * Constructor privado para impedir la instanciación de esta clase de
     * utilidades estáticas.
     */
    private VisualizadorMapa() {
    }

    /**
     * Muestra por consola la representación visual del mapa con su leyenda, las
     * coordenadas de la ruta con la intensidad de cada celda, las posiciones
     * del alimento y de las cámaras, el coste total y, de forma opcional, las
     * métricas de exploración.
     * <p>
     * Aplica la prioridad oficial de símbolos
     * {@code I > F > * > C > A > .} (en tableros {@code 1 x 1}, donde inicio y
     * destino coinciden en {@code (0,0)}, prevalece {@code I}). Si {@code ruta}
     * es {@code null}, imprime el encabezado junto con un mensaje indicando que
     * no existe una ruta válida hasta el destino y finaliza sin dibujar el
     * tablero.
     *
     * @param titulo           encabezado descriptivo que se imprime al inicio
     *                         del bloque de resultados (por ejemplo, el nombre
     *                         del algoritmo ejecutado).
     * @param mapa             matriz cuadrada {@code N x N} de intensidades no
     *                         negativas; se valida mediante
     *                         {@link RutaMaestra#validarMapa(int[][])} y se usa
     *                         para mostrar el peso de cada celda de la ruta.
     * @param ruta             secuencia ordenada {@code int[k][2]} de pares
     *                         {@code {fila, columna}} dentro del rango
     *                         {@code [0, N - 1]}, o {@code null} si no se
     *                         encontró camino.
     * @param coste            coste total acumulado del recorrido (suma de
     *                         intensidades de las celdas de la ruta, incluidos
     *                         origen y destino).
     * @param alimento         array {@code int[2]} con la coordenada
     *                         {@code {fila, columna}} del alimento para marcar
     *                         {@code 'A'} e imprimir su posición; admite
     *                         {@code null} para omitirlo.
     * @param camaras          matriz {@code int[m][2]} con las coordenadas
     *                         {@code {fila, columna}} de las cámaras para
     *                         marcar {@code 'C'} e imprimirlas; admite
     *                         {@code null} o un array vacío para omitirlas.
     * @param nodosExplorados  número de nodos o estados explorados durante la
     *                         búsqueda; solo se muestra si es mayor que
     *                         {@code 0} (pase {@code 0L} para ocultarlo).
     * @param caminosCompletos número de soluciones (caminos simples completos)
     *                         evaluadas; solo se muestra si es mayor que
     *                         {@code 0} (pase {@code 0L} para ocultarlo).
     * @throws IllegalArgumentException si {@code mapa} es {@code null}, está
     *                                  vacío, no es una matriz cuadrada
     *                                  {@code N x N} o contiene valores
     *                                  negativos.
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
            System.out.println("Soluciones (caminos simples) evaluadas: " + caminosCompletos);
        }
        System.out.println();
    }

    /**
     * Construye la matriz de caracteres {@code n x n} aplicando las capas de
     * símbolos de menor a mayor prioridad.
     * <p>
     * Rellena el tablero siguiendo el orden inverso a la jerarquía oficial para
     * que cada capa sobrescriba a la anterior: túnel ({@code '.'}), alimento
     * ({@code 'A'}), cámaras ({@code 'C'}), ruta ({@code '*'}), destino
     * ({@code 'F'}) e inicio ({@code 'I'}). De este modo, si varias marcas
     * coinciden en la misma casilla (incluido el caso {@code n == 1}, donde
     * inicio y destino son {@code (0,0)}), prevalece siempre el símbolo de
     * mayor prioridad. Las coordenadas opcionales fuera de rango o mal formadas
     * se ignoran.
     *
     * @param n        dimensión {@code N} del mapa cuadrado ({@code n >= 1}).
     * @param ruta     secuencia no nula {@code int[k][2]} con las coordenadas
     *                 {@code {fila, columna}} del camino seleccionado.
     * @param alimento array {@code int[2]} con la posición {@code {fila, columna}}
     *                 del alimento, o {@code null} para no marcar {@code 'A'}.
     * @param camaras  matriz {@code int[m][2]} con las posiciones
     *                 {@code {fila, columna}} de las cámaras, o {@code null}
     *                 para no marcar {@code 'C'}.
     * @return matriz {@code char[n][n]} lista para imprimirse por consola.
     */
    private static char[][] construirMatrizSimbolos(int n, int[][] ruta, int[] alimento, int[][] camaras) {
        char[][] tablero = new char[n][n];

        // 1. Nivel base: túnel normal (.)
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                tablero[i][j] = '.';
            }
        }
        // 2. Alimento (A)
        if (alimento != null && alimento.length == 2
                && enRango(alimento[0], alimento[1], n)) {
            tablero[alimento[0]][alimento[1]] = 'A';
        }
        // 3. Cámaras (C) sobrescriben a A
        if (camaras != null) {
            for (int i = 0; i < camaras.length; i++) {
                if (camaras[i] != null && camaras[i].length == 2
                        && enRango(camaras[i][0], camaras[i][1], n)) {
                    tablero[camaras[i][0]][camaras[i][1]] = 'C';
                }
            }
        }
        // 4. Ruta (*) sobrescribe a C y A
        for (int i = 0; i < ruta.length; i++) {
            if (ruta[i] != null && ruta[i].length == 2
                    && enRango(ruta[i][0], ruta[i][1], n)) {
                tablero[ruta[i][0]][ruta[i][1]] = '*';
            }
        }
        // 5. Destino (F) y 6. Inicio (I) con máxima prioridad
        tablero[n - 1][n - 1] = 'F';
        tablero[0][0] = 'I';
        return tablero;
    }

    /**
     * Imprime por consola la matriz de símbolos con encabezados numéricos de
     * filas y columnas.
     * <p>
     * Utiliza un ancho fijo mínimo de dos dígitos ({@code %2d}) para alinear
     * correctamente los índices en los mapas habituales de la práctica.
     *
     * @param tablero matriz {@code char[n][n]} ya construida con los símbolos a
     *                mostrar.
     * @param n       dimensión {@code N} del tablero cuadrado.
     */
    private static void imprimirMapa(char[][] tablero, int n) {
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
    }

    /**
     * Imprime en una única línea la secuencia ordenada de celdas de la ruta
     * junto con la intensidad de cada posición.
     * <p>
     * Utiliza {@link StringBuilder} para construir la cadena con formato
     * {@code (fila,columna)[intensidad]}, separando pasos consecutivos con
     * {@code " -> "}. Se asume que {@code ruta} no es nula y que todas sus
     * coordenadas están dentro de los límites de {@code mapa}.
     *
     * @param mapa matriz cuadrada {@code N x N} de la que se obtiene la
     *             intensidad de cada celda recorrida.
     * @param ruta matriz {@code int[k][2]} con las coordenadas
     *             {@code {fila, columna}} de la ruta en orden de recorrido.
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
     * Muestra por consola las coordenadas del alimento y de las cámaras cuando
     * están disponibles.
     * <p>
     * Omite la línea del alimento si es {@code null} o no tiene exactamente 2
     * elementos, y omite la línea de las cámaras si es {@code null} o está
     * vacía.
     *
     * @param alimento array {@code int[2]} con la posición {@code {fila, columna}}
     *                 del alimento, o {@code null} para omitirla.
     * @param camaras  matriz {@code int[m][2]} con las posiciones
     *                 {@code {fila, columna}} de las cámaras, o {@code null}
     *                 (o vacía) para omitirlas.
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
     * Comprueba si un par de coordenadas {@code (f, c)} pertenece a los límites
     * válidos de una matriz cuadrada de lado {@code n}.
     *
     * @param f índice de fila a comprobar.
     * @param c índice de columna a comprobar.
     * @param n dimensión {@code N} del mapa cuadrado.
     * @return {@code true} si {@code 0 <= f < n} y {@code 0 <= c < n};
     *         {@code false} en caso contrario.
     */
    private static boolean enRango(int f, int c, int n) {
        return f >= 0 && f < n && c >= 0 && c < n;
    }
}
