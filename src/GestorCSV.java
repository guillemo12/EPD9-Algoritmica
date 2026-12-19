import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Utilidad estática para la lectura validada y la escritura de ficheros CSV
 * utilizando rutas relativas, codificación {@code UTF-8} y arrays primitivos.
 * <p>
 * Centraliza la entrada y salida de datos del proyecto dentro de la carpeta
 * {@code datos/}: carga matrices cuadradas {@code N x N} de enteros no
 * negativos, posiciones de alimento y cámaras, y guarda los resultados
 * experimentales en formato CSV.
 * <p>
 * Las lecturas comprueban que el fichero exista, eliminan el marcador BOM
 * UTF-8 si está presente al inicio y rechazan archivos vacíos, líneas en
 * blanco, celdas vacías, valores negativos, enteros inválidos o estructuras
 * irregulares. Al ser una clase de utilidades pura, no es instanciable y
 * expone todos sus métodos públicos como {@code static}.
 *
 * @see #leerMapaCuadrado(String)
 * @see #leerCoordenadaUnica(String, int)
 * @see #leerCamaras(String, int)
 * @see #escribirLineasCSV(String, String[])
 */
public final class GestorCSV {

    private static final String BOM_UTF8 = "\uFEFF";

    /**
     * Constructor privado para impedir la instanciación de esta clase de
     * utilidades estáticas.
     */
    private GestorCSV() {
    }

    /**
     * Carga una matriz cuadrada {@code N x N} de enteros no negativos desde un
     * archivo CSV sin cabecera, codificado en {@code UTF-8}.
     * <p>
     * Realiza el proceso en dos pasadas para respetar el uso exclusivo de arrays
     * primitivos: en la primera valida la estructura, elimina el marcador BOM
     * UTF-8 inicial si existe y calcula las dimensiones; en la segunda convierte
     * y verifica cada celda. Rechaza archivos vacíos, líneas en blanco, celdas
     * vacías, valores negativos, enteros inválidos y matrices irregulares o no
     * cuadradas.
     *
     * @param rutaRelativa ruta relativa al archivo CSV del mapa (por ejemplo,
     *                     {@code "datos/mapa.csv"}).
     * @return matriz cuadrada {@code int[N][N]} con las intensidades de tránsito
     *         (enteros {@code >= 0}) leídas del archivo.
     * @throws IOException              si el archivo no existe, no es un fichero
     *                                  regular, está vacío, contiene líneas en
     *                                  blanco, filas con distinto número de
     *                                  columnas o dimensiones no cuadradas
     *                                  ({@code filas != columnas}).
     * @throws IllegalArgumentException si {@code rutaRelativa} es nula o está
     *                                  vacía, o si alguna celda está vacía o
     *                                  contiene un entero negativo.
     * @throws NumberFormatException    si alguna celda no representa un número
     *                                  entero válido (por ejemplo, texto o
     *                                  decimales).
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
                    linea = linea.substring(1); // Evitamos un caracter invisible
                }
                if (linea.trim().isEmpty()) {
                    throw new IOException("Línea vacía detectada en fila " + (filas + 1) + " de " + rutaRelativa);
                }
                String[] tokens = linea.split(",", -1); // Calculamos la cantidad de columnas
                if (filas == 0) {
                    columnas = tokens.length;
                    if (columnas == 0) {
                        throw new IOException("La primera fila no contiene columnas en " + rutaRelativa);
                    }
                } else if (tokens.length != columnas) {
                    // Comparamos la cantidad de columnas actuales con la de columans de antes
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
            while ((linea = br.readLine()) != null) { //readLine() devuelve null al llegar al final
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
     * Lee una única coordenada {@code (fila, columna)} desde un archivo CSV de
     * dos columnas sin cabecera, codificado en {@code UTF-8}.
     * <p>
     * Está pensado para cargar la posición del alimento (por ejemplo,
     * {@code datos/alimento.csv}), reutilizando la validación de
     * {@link #leerParesCoordenadas(String, int, boolean)}: elimina el marcador
     * BOM UTF-8 inicial si existe y exige exactamente una fila con dos enteros
     * no negativos dentro de los límites del mapa.
     *
     * @param rutaRelativa  ruta relativa al archivo CSV de la coordenada (por
     *                      ejemplo, {@code "datos/alimento.csv"}).
     * @param dimensionMapa tamaño {@code N} del mapa cuadrado ({@code N x N});
     *                      debe ser estrictamente positivo.
     * @return array {@code int[2]} con el par {@code {fila, columna}} leído
     *         (índice {@code 0} para la fila e índice {@code 1} para la
     *         columna).
     * @throws IOException              si el archivo no existe, no es un fichero
     *                                  regular, está vacío, contiene líneas en
     *                                  blanco, alguna fila no tiene exactamente
     *                                  2 columnas o el fichero no contiene
     *                                  exactamente 1 coordenada.
     * @throws IllegalArgumentException si {@code dimensionMapa <= 0},
     *                                  {@code rutaRelativa} es nula o está
     *                                  vacía, o hay celdas vacías, valores
     *                                  negativos o coordenadas fuera de rango
     *                                  {@code [0, dimensionMapa - 1]}.
     * @throws NumberFormatException    si alguna celda no contiene un número
     *                                  entero válido.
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
     * Lee las coordenadas distintas de las cámaras desde un archivo CSV de dos
     * columnas sin cabecera, con formato {@code fila,columna}.
     * <p>
     * Comprueba que todas las posiciones sean enteros no negativos, estén dentro
     * de los límites del mapa y no existan coordenadas duplicadas.
     *
     * @param rutaRelativa  ruta relativa al archivo CSV de cámaras (por ejemplo,
     *                      {@code "datos/camaras.csv"}).
     * @param dimensionMapa tamaño {@code N} del mapa cuadrado ({@code N x N});
     *                      debe ser estrictamente positivo.
     * @return matriz {@code int[k][2]} donde cada fila almacena el par
     *         {@code {fila, columna}} de una cámara válida.
     * @throws IOException              si el archivo no existe, está vacío,
     *                                  contiene líneas en blanco o alguna fila
     *                                  no tiene exactamente 2 columnas.
     * @throws IllegalArgumentException si {@code dimensionMapa <= 0}, la ruta
     *                                  es nula o vacía, o hay celdas vacías,
     *                                  valores negativos, coordenadas fuera de
     *                                  rango {@code [0, dimensionMapa - 1]} o
     *                                  duplicadas.
     * @throws NumberFormatException    si alguna celda no contiene un número
     *                                  entero válido.
     */
    public static int[][] leerCamaras(String rutaRelativa, int dimensionMapa) throws IOException {
        if (dimensionMapa <= 0) {
            throw new IllegalArgumentException("La dimensión del mapa debe ser positiva.");
        }
        return leerParesCoordenadas(rutaRelativa, dimensionMapa, true);
    }

    /**
     * Escribe un conjunto de líneas ya formateadas en un archivo CSV con
     * codificación {@code UTF-8}.
     * <p>
     * Si la carpeta padre indicada en la ruta no existe, la crea
     * automáticamente. Si el archivo ya existía, sobrescribe su contenido; en
     * caso contrario, lo crea. Cada elemento del array se escribe en una línea
     * independiente utilizando el salto de línea propio del sistema operativo, y
     * las entradas {@code null} dentro del array se vuelcan como líneas vacías.
     *
     * @param rutaRelativa ruta relativa del archivo CSV de salida (por ejemplo,
     *                     {@code "datos/comparacion.csv"}).
     * @param lineas       array {@code String[]} con las líneas ya formateadas
     *                     (cabecera y registros) que se desean escribir. No
     *                     puede ser {@code null}.
     * @throws IOException              si no se pueden crear los directorios
     *                                  necesarios o se produce un error de
     *                                  entrada/salida al crear, abrir o
     *                                  escribir el archivo.
     * @throws IllegalArgumentException si {@code rutaRelativa} es nula o está
     *                                  vacía, o si el array {@code lineas} es
     *                                  {@code null}.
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
     * Lee y valida una lista de coordenadas {@code (fila, columna)} desde un
     * archivo CSV de dos columnas sin cabecera, codificado en {@code UTF-8}.
     * <p>
     * Funciona en dos pasadas para respetar el uso exclusivo de arrays
     * primitivos: en la primera elimina el marcador BOM UTF-8 inicial si existe,
     * comprueba que no haya líneas vacías y que todas las filas tengan
     * exactamente 2 columnas mientras cuenta el total de registros; en la segunda
     * convierte cada valor a entero no negativo, verifica que esté dentro del
     * rango {@code [0, n - 1]} y, si se solicita, descarta coordenadas
     * repetidas.
     *
     * @param rutaRelativa       ruta relativa al archivo CSV de coordenadas.
     * @param n                  dimensión {@code N} del mapa cuadrado; se asume
     *                           {@code n > 0} (validado por el método llamante).
     * @param rechazarDuplicados {@code true} para impedir coordenadas repetidas
     *                           (como en {@code camaras.csv}); {@code false}
     *                           para omitir dicha comprobación.
     * @return matriz {@code int[k][2]} donde cada fila almacena el par
     *         {@code {fila, columna}} validado.
     * @throws IOException              si la ruta no apunta a un fichero
     *                                  regular existente, el archivo está
     *                                  vacío, contiene líneas en blanco o
     *                                  alguna fila no tiene exactamente 2
     *                                  columnas.
     * @throws IllegalArgumentException si la ruta es nula o vacía, hay celdas
     *                                  vacías, valores negativos, coordenadas
     *                                  fuera de {@code [0, n - 1]} o duplicados
     *                                  cuando {@code rechazarDuplicados} es
     *                                  {@code true}.
     * @throws NumberFormatException    si alguna celda no contiene un número
     *                                  entero válido.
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

    /**
     * Comprueba que la ruta relativa proporcionada no esté vacía y apunte a un
     * archivo regular existente antes de abrirlo para lectura.
     *
     * @param rutaRelativa ruta relativa al fichero CSV que se desea leer.
     * @return objeto {@link Path} correspondiente a la ruta validada.
     * @throws IOException              si el archivo no existe o la ruta apunta
     *                                  a un directorio en lugar de un fichero
     *                                  regular.
     * @throws IllegalArgumentException si {@code rutaRelativa} es nula o solo
     *                                  contiene espacios en blanco.
     */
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

    /**
     * Convierte una celda de texto de un CSV en un entero no negativo,
     * incluyendo la posición exacta en los mensajes de error.
     * <p>
     * Recorta los espacios en blanco alrededor del texto antes de realizar la
     * conversión.
     *
     * @param texto cadena leída de la celda CSV (puede incluir espacios
     *              laterales).
     * @param fila  índice de fila basado en {@code 0} para identificar el error
     *              en los mensajes.
     * @param col   índice de columna basado en {@code 0} para identificar el
     *              error en los mensajes.
     * @param ruta  ruta del archivo origen, utilizada únicamente en el mensaje
     *              de las excepciones.
     * @return valor entero convertido ({@code >= 0}).
     * @throws IllegalArgumentException si la celda queda vacía tras recortar
     *                                  espacios o si el entero es negativo.
     * @throws NumberFormatException    si la celda no representa un número
     *                                  entero válido (por ejemplo, texto,
     *                                  decimales o desbordamiento de
     *                                  {@code int}).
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