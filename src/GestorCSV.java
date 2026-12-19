import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Utilidad estática para lectura validada y escritura de ficheros CSV
 * utilizando rutas relativas y arrays primitivos.
 */
public final class GestorCSV {

    private static final String BOM_UTF8 = "\uFEFF";

    private GestorCSV() {
        // Clase de utilidades estáticas: no instanciable.
    }

    /**
     * Carga una matriz cuadrada N x N de enteros no negativos desde CSV sin cabecera.
     * Rechaza archivos vacíos, líneas en blanco, celdas vacías, negativos y filas irregulares.
     */
    public static int[][] leerMapaCuadrado(String rutaRelativa) throws IOException {
        Path ruta = validarRutaLectura(rutaRelativa);

        // Primera pasada: verificar estructura rectangular/cuadrada y contar dimensiones.
        int filas = 0;
        int columnas = -1;
        try (BufferedReader br = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = br.readLine()) != null) {
                if (filas == 0 && linea.startsWith(BOM_UTF8)) {
                    linea = linea.substring(1);
                }
                if (linea.trim().isEmpty()) {
                    throw new IOException("Línea vacía detectada en fila " + (filas + 1) + " de " + rutaRelativa);
                }
                String[] tokens = linea.split(",", -1);
                if (filas == 0) {
                    columnas = tokens.length;
                    if (columnas == 0) {
                        throw new IOException("La primera fila no contiene columnas en " + rutaRelativa);
                    }
                } else if (tokens.length != columnas) {
                    throw new IOException("Matriz irregular en fila " + (filas + 1)
                            + ": esperadas " + columnas + " columnas, encontradas " + tokens.length);
                }
                filas++;
            }
        }

        if (filas == 0) {
            throw new IOException("El archivo CSV está vacío: " + rutaRelativa);
        }
        if (filas != columnas) {
            throw new IOException("Se requiere una matriz cuadrada N x N; recibida "
                    + filas + " x " + columnas + " en " + rutaRelativa);
        }

        // Segunda pasada: parseo y validación estricta de cada entero no negativo.
        int[][] matriz = new int[filas][columnas];
        try (BufferedReader br = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String linea;
            int i = 0;
            while ((linea = br.readLine()) != null) {
                if (i == 0 && linea.startsWith(BOM_UTF8)) {
                    linea = linea.substring(1);
                }
                String[] tokens = linea.split(",", -1);
                for (int j = 0; j < columnas; j++) {
                    matriz[i][j] = parsearEnteroNoNegativo(tokens[j], i, j, rutaRelativa);
                }
                i++;
            }
        }
        return matriz;
    }

    /**
     * Lee una única coordenada (fila, columna) desde un CSV de 2 columnas sin cabecera.
     */
    public static int[] leerCoordenadaUnica(String rutaRelativa, int dimensionMapa) throws IOException {
        if (dimensionMapa <= 0) {
            throw new IllegalArgumentException("La dimensión del mapa debe ser positiva.");
        }
        int[][] pares = leerParesCoordenadas(rutaRelativa, dimensionMapa, false);
        if (pares.length != 1) {
            throw new IOException("Se esperaba exactamente 1 coordenada en " + rutaRelativa
                    + ", encontradas " + pares.length);
        }
        return new int[]{pares[0][0], pares[0][1]};
    }

    /**
     * Lee las coordenadas distintas de cámaras desde un CSV de 2 columnas.
     */
    public static int[][] leerCamaras(String rutaRelativa, int dimensionMapa) throws IOException {
        if (dimensionMapa <= 0) {
            throw new IllegalArgumentException("La dimensión del mapa debe ser positiva.");
        }
        return leerParesCoordenadas(rutaRelativa, dimensionMapa, true);
    }

    /**
     * Escribe un conjunto de líneas ya formateadas en un fichero CSV en UTF-8.
     */
    public static void escribirLineasCSV(String rutaRelativa, String[] lineas) throws IOException {
        if (rutaRelativa == null || rutaRelativa.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta de salida no puede estar vacía.");
        }
        if (lineas == null) {
            throw new IllegalArgumentException("El array de líneas no puede ser null.");
        }
        Path ruta = Paths.get(rutaRelativa);
        Path padre = ruta.getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }
        try (BufferedWriter bw = Files.newBufferedWriter(ruta, StandardCharsets.UTF_8)) {
            for (int i = 0; i < lineas.length; i++) {
                bw.write(lineas[i] != null ? lineas[i] : "");
                bw.newLine();
            }
        }
    }

    private static int[][] leerParesCoordenadas(String rutaRelativa, int n, boolean rechazarDuplicados)
            throws IOException {
        Path ruta = validarRutaLectura(rutaRelativa);

        int filas = 0;
        try (BufferedReader br = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = br.readLine()) != null) {
                if (filas == 0 && linea.startsWith(BOM_UTF8)) {
                    linea = linea.substring(1);
                }
                if (linea.trim().isEmpty()) {
                    throw new IOException("Línea vacía detectada en fila " + (filas + 1) + " de " + rutaRelativa);
                }
                String[] tokens = linea.split(",", -1);
                if (tokens.length != 2) {
                    throw new IOException("Se esperaban 2 columnas (fila,columna) en línea "
                            + (filas + 1) + " de " + rutaRelativa);
                }
                filas++;
            }
        }
        if (filas == 0) {
            throw new IOException("El archivo de coordenadas está vacío: " + rutaRelativa);
        }

        int[][] coords = new int[filas][2];
        try (BufferedReader br = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String linea;
            int i = 0;
            while ((linea = br.readLine()) != null) {
                if (i == 0 && linea.startsWith(BOM_UTF8)) {
                    linea = linea.substring(1);
                }
                String[] tokens = linea.split(",", -1);
                int f = parsearEnteroNoNegativo(tokens[0], i, 0, rutaRelativa);
                int c = parsearEnteroNoNegativo(tokens[1], i, 1, rutaRelativa);
                if (f >= n || c >= n) {
                    throw new IllegalArgumentException("Coordenada (" + f + "," + c
                            + ") fuera de rango [0," + (n - 1) + "] en " + rutaRelativa);
                }
                if (rechazarDuplicados) {
                    for (int prev = 0; prev < i; prev++) {
                        if (coords[prev][0] == f && coords[prev][1] == c) {
                            throw new IllegalArgumentException("Coordenada duplicada (" + f + "," + c
                                    + ") en " + rutaRelativa);
                        }
                    }
                }
                coords[i][0] = f;
                coords[i][1] = c;
                i++;
            }
        }
        return coords;
    }

    private static Path validarRutaLectura(String rutaRelativa) throws IOException {
        if (rutaRelativa == null || rutaRelativa.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta del archivo CSV no puede ser nula ni vacía.");
        }
        Path ruta = Paths.get(rutaRelativa);
        if (!Files.exists(ruta) || !Files.isRegularFile(ruta)) {
            throw new IOException("No se encontró el archivo CSV en la ruta relativa: " + rutaRelativa);
        }
        return ruta;
    }

    private static int parsearEnteroNoNegativo(String texto, int fila, int col, String ruta) {
        String limpio = texto.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Celda vacía en (" + fila + "," + col + ") de " + ruta);
        }
        int valor;
        try {
            valor = Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Valor entero inválido '" + limpio + "' en ("
                    + fila + "," + col + ") de " + ruta);
        }
        if (valor < 0) {
            throw new IllegalArgumentException("No se permiten valores negativos (" + valor
                    + ") en (" + fila + "," + col + ") de " + ruta);
        }
        return valor;
    }
}
