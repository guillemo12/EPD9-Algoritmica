import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Utilidad estática para leer y escribir ficheros CSV ({@code UTF-8}, rutas relativas)
 * usando arrays primitivos y validaciones estrictas de formato.
 *
 * @see #leerMapaCuadrado(String)
 * @see #leerCoordenadaUnica(String, int)
 * @see #leerCamaras(String, int)
 * @see #escribirLineasCSV(String, String[])
 */
public final class GestorCSV {

    private static final String BOM_UTF8 = "\uFEFF";

    /** Constructor privado para impedir la instanciación de esta clase de utilidades. */
    private GestorCSV() {
    }

    /**
     * Carga una matriz cuadrada {@code N x N} de enteros no negativos desde un CSV sin cabecera.
     * Elimina el BOM UTF-8 inicial si existe y valida formato en dos pasadas.
     *
     * @param rutaRelativa ruta relativa al CSV del mapa (ej. {@code "datos/mapa.csv"}).
     * @return matriz cuadrada {@code int[N][N]} con intensidades {@code >= 0}.
     * @throws IOException              si no existe, está vacío, tiene líneas en blanco o no es cuadrado.
     * @throws IllegalArgumentException si la ruta es inválida o hay celdas vacías o negativas.
     * @throws NumberFormatException    si alguna celda no es un entero válido.
     */
    public static int[][] leerMapaCuadrado(String rutaRelativa) throws IOException {
        Path ruta = validarRutaLectura(rutaRelativa);

        // Primera pasada: validar estructura rectangular/cuadrada y contar dimensiones.
        int filas = 0;
        int columnas = -1;
        try (BufferedReader br = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = br.readLine()) != null) {
                if (filas == 0 && linea.startsWith(BOM_UTF8)) {
                    linea = linea.substring(1);
                }
                if (linea.trim().isEmpty()) {
                    throw new IOException("Línea vacía en fila " + (filas + 1) + " de " + rutaRelativa);
                }
                String[] tokens = linea.split(",", -1);
                if (filas == 0) {
                    columnas = tokens.length;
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

        // Segunda pasada: convertir y validar cada celda (>= 0).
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
     * Lee una única coordenada {@code (fila, columna)} dentro de {@code [0, dimensionMapa - 1]}.
     *
     * @param rutaRelativa  ruta relativa al CSV (ej. {@code "datos/alimento.csv"}).
     * @param dimensionMapa lado {@code N} del mapa cuadrado ({@code > 0}).
     * @return array {@code int[2]} con {@code {fila, columna}}.
     * @throws IOException              si hay error de lectura, formato o no contiene exactamente 1 fila.
     * @throws IllegalArgumentException si {@code dimensionMapa <= 0} o la coordenada es inválida/fuera de rango.
     * @throws NumberFormatException    si algún valor no es un entero válido.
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
     * Lee las coordenadas distintas de las cámaras en formato {@code fila,columna}.
     *
     * @param rutaRelativa  ruta relativa al CSV (ej. {@code "datos/camaras.csv"}).
     * @param dimensionMapa lado {@code N} del mapa cuadrado ({@code > 0}).
     * @return matriz {@code int[k][2]} con pares {@code {fila, columna}} sin duplicados.
     * @throws IOException              si hay error de lectura o formato.
     * @throws IllegalArgumentException si {@code dimensionMapa <= 0}, hay valores fuera de rango o duplicados.
     * @throws NumberFormatException    si algún valor no es un entero válido.
     */
    public static int[][] leerCamaras(String rutaRelativa, int dimensionMapa) throws IOException {
        if (dimensionMapa <= 0) {
            throw new IllegalArgumentException("La dimensión del mapa debe ser positiva.");
        }
        return leerParesCoordenadas(rutaRelativa, dimensionMapa, true);
    }

    /**
     * Escribe líneas formateadas en un fichero CSV ({@code UTF-8}), creando la carpeta
     * padre si no existe y sobrescribiendo el archivo si ya existía.
     *
     * @param rutaRelativa ruta relativa del fichero de salida (ej. {@code "datos/comparacion.csv"}).
     * @param lineas       array {@code String[]} con las líneas a escribir (no nulo).
     * @throws IOException              si falla la creación de directorios o la escritura.
     * @throws IllegalArgumentException si {@code rutaRelativa} está vacía o {@code lineas} es {@code null}.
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

    /**
     * Lee y valida en dos pasadas un CSV de dos columnas {@code (fila, columna)} sin cabecera.
     *
     * @param rutaRelativa       ruta relativa al archivo de coordenadas.
     * @param n                  dimensión {@code N} del mapa cuadrado ({@code n > 0}).
     * @param rechazarDuplicados {@code true} para impedir coordenadas repetidas.
     * @return matriz {@code int[k][2]} con las coordenadas validadas.
     * @throws IOException              si no existe, está vacío, tiene líneas vacías o columnas distintas de 2.
     * @throws IllegalArgumentException si hay celdas vacías, negativos, fuera de rango o duplicados.
     * @throws NumberFormatException    si algún valor no es un entero válido.
     */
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
                    throw new IOException("Línea vacía en fila " + (filas + 1) + " de " + rutaRelativa);
                }
                if (linea.split(",", -1).length != 2) {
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

    /**
     * Comprueba que la ruta no esté vacía y apunte a un fichero regular existente.
     *
     * @param rutaRelativa ruta relativa al fichero CSV.
     * @return {@link Path} validado.
     * @throws IOException              si el archivo no existe o no es un fichero regular.
     * @throws IllegalArgumentException si {@code rutaRelativa} es nula o vacía.
     */
    private static Path validarRutaLectura(String rutaRelativa) throws IOException {
        if (rutaRelativa == null || rutaRelativa.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta del archivo CSV no puede ser nula ni vacía.");
        }
        Path ruta = Paths.get(rutaRelativa);
        if (!Files.exists(ruta) || !Files.isRegularFile(ruta)) {
            throw new IOException("No se encontró el archivo CSV: " + rutaRelativa);
        }
        return ruta;
    }

    /**
     * Convierte una celda CSV en un entero no negativo indicando la posición en caso de error.
     *
     * @param texto texto crudo de la celda.
     * @param fila  índice de fila (base 0) para mensajes de error.
     * @param col   índice de columna (base 0) para mensajes de error.
     * @param ruta  ruta del archivo origen para mensajes de error.
     * @return entero convertido ({@code >= 0}).
     * @throws IllegalArgumentException si la celda está vacía o el valor es negativo.
     * @throws NumberFormatException    si no representa un entero válido.
     */
    private static int parsearEnteroNoNegativo(String texto, int fila, int col, String ruta) {
        String limpio = texto.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Celda vacía en (" + fila + "," + col + ") de " + ruta);
        }
        int valor;
        try {
            valor = Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Entero inválido '" + limpio + "' en ("
                    + fila + "," + col + ") de " + ruta);
        }
        if (valor < 0) {
            throw new IllegalArgumentException("No se permiten valores negativos (" + valor
                    + ") en (" + fila + "," + col + ") de " + ruta);
        }
        return valor;
    }
}
