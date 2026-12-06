package util;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Genera datos CSV y protege las celdas frente a fórmulas interpretadas por hojas de cálculo.
 */
public final class CSVExporter {

    private CSVExporter() {
    }

    public static String campo(String valor) {
        String v = valor == null ? "" : valor;
        if (!v.isEmpty() && "=+-@\t\r\n".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    public static void exportar(Path ruta, List<String> encabezados, List<List<String>> filas) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(ruta, StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            escribir(w, encabezados);
            for (var f : filas) {
                escribir(w, f);
            }
        }
    }

    private static void escribir(BufferedWriter w, List<String> campos) throws IOException {
        w.write(String.join(";", campos.stream().map(CSVExporter::campo).toList()));
        w.newLine();
    }
}
