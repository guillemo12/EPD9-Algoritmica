/**
 * Renderizado por consola del mapa de feromonas y de la ruta encontrada,
 * respetando la prioridad oficial de símbolos:
 * Inicio (I) > Destino (F) > Ruta (*) > Cámara (C) > Alimento (A) > Túnel (.).
 */
public final class VisualizadorMapa {

    private VisualizadorMapa() {
        // Clase de utilidades estáticas: no instanciable.
    }

    /**
     * Muestra la matriz con leyenda, coordenadas de la ruta, alimento, cámaras,
     * coste total y métricas opcionales de exploración.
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

    private static boolean enRango(int f, int c, int n) {
        return f >= 0 && f < n && c >= 0 && c < n;
    }
}
