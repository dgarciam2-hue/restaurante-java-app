package com.devtalles.proyecto.utils;

import com.devtalles.proyecto.model.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PdfGenerator {
    private static final String CARPETA = "facturas";
    private static final String APP_DATA_DIR_NAME = "Sazon";
    private static final String DATA_FILE_NAME = "restaurante.json";
    private static final int WIDTH = 64;
    private static final int LINES_PER_PAGE = 52;
    private static final Locale LOCALE = Locale.forLanguageTag("es-CO");
    private static final Charset WIN_ANSI_CHARSET = Charset.forName("windows-1252");
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public String generate(Invoice invoice) throws IOException {
        if (invoice == null || invoice.getOrder() == null) {
            throw new IllegalArgumentException("La factura o el pedido asociado no pueden ser nulos.");
        }

        // 1. Asegurar que exista la carpeta de destino
        Path carpetaPath = resolveOutputDirectory();
        if (!Files.exists(carpetaPath)) {
            Files.createDirectories(carpetaPath);
        }

        // 2. Dar formato de cuadrícula textual a la factura
        List<String> lineas = setUpLines(invoice);

        // 3. Convertir las líneas de texto en el flujo de bytes de un archivo PDF válido
        byte[] pdfBytes = buildPdf(lineas);

        // 4. Guardar archivo PDF en disco
        String nombreArchivo = String.format("factura_%d.pdf", invoice.getOrder().getOrderId());
        Path archivoPath = carpetaPath.resolve(nombreArchivo);
        Files.write(archivoPath, pdfBytes);

        return archivoPath.toAbsolutePath().normalize().toString();
    }

    private Path resolveOutputDirectory() {
        Path localDataFile = Paths.get(DATA_FILE_NAME).toAbsolutePath().normalize();
        Path localParent = localDataFile.getParent();
        if (Files.exists(localDataFile) && localParent != null && Files.isWritable(localParent)) {
            return localParent.resolve(CARPETA).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.home"), APP_DATA_DIR_NAME, CARPETA)
                .toAbsolutePath()
                .normalize();
    }

    /**
     * Formatea los datos de la factura en filas cuadradas de exactamente 64 caracteres de ancho.
     */
    private List<String> setUpLines(Invoice invoice) {
        List<String> lineas = new ArrayList<>();
        String sep = "-".repeat(WIDTH);
        String sepDoble = "=".repeat(WIDTH);

        // --- ENCABEZADO Y RESTAURANTE ---
        lineas.add(center("RESTAURANTE SAZÓN", WIDTH));
        lineas.add(center("NIT: 900.123.456-1", WIDTH));
        lineas.add(center("Cartagena, Colombia", WIDTH));
        lineas.add(sepDoble);

        lineas.add(formatTwoColumns("FACTURA DE VENTA N°:", String.valueOf(invoice.getOrder().getOrderId()), WIDTH));
        lineas.add(formatTwoColumns("Fecha de Emisión:", invoice.getIssueDate().format(FORMAT_DATE), WIDTH));

        // --- DATOS DE DESTINO ---
        if (invoice instanceof InvoiceTable invoiceTable) {
            lineas.add(formatTwoColumns("Tipo de Servicio:", "Consumo en Mesa", WIDTH));
            lineas.add(formatTwoColumns("Mesa N°:", invoiceTable.getDestinationData().get(0), WIDTH));
            lineas.add(formatTwoColumns("Selección Propina:", invoiceTable.getTipType().toString(), WIDTH));
        } else if (invoice instanceof InvoiceDelivery invoiceDelivery) {
            lineas.add(formatTwoColumns("Tipo de Servicio:", "Domicilio", WIDTH));
            List<String> datos = invoiceDelivery.getDestinationData();
            if (datos.size() >= 4) {
                addTwoColumnsWrapped(lineas, "Cliente:", datos.get(0), WIDTH);
                addTwoColumnsWrapped(lineas, "Teléfono:", datos.get(1), WIDTH);
                addTwoColumnsWrapped(lineas, "Dirección:", datos.get(2), WIDTH);
                addTwoColumnsWrapped(lineas, "Zona Entrega:", datos.get(3), WIDTH);
            }
        }

        lineas.add(sep);

        // --- ENCABEZADO DE TABLA DE PRODUCTOS ---
        // Distribución 64 cols: Producto (28) | Cant (6) | Precio U. (14) | Total (16)
        lineas.add(padRight("PRODUCTO", 28) + padLeft("CANT", 6) + padLeft("PRECIO U.", 14) + padLeft("TOTAL", 16));
        lineas.add(sep);

        // --- DETALLE DE PRODUCTOS ---
        if (invoice.getOrder().getDetails() != null) {
            for (OrderDetail detail : invoice.getOrder().getDetails()) {
                if (detail == null || detail.getProduct() == null) {
                    continue;
                }
                String name = sanitizeControlChars(detail.getProduct().getNameProduct());
                if (name.length() > 27) {
                    name = name.substring(0, 24) + "...";
                }

                String qty = String.valueOf(detail.getAmount());
                String price = String.format(LOCALE, "$%,.0f", detail.getProduct().getPriceProduct());
                double itemTotalVal = detail.getProduct().getPriceProduct() * detail.getAmount();
                String itemTotal = String.format(LOCALE, "$%,.0f", itemTotalVal);

                lineas.add(padRight(name, 28) + padLeft(qty, 6) + padLeft(price, 14) + padLeft(itemTotal, 16));
            }
        }

        lineas.add(sep);

        // --- CÁLCULOS Y LIQUIDACIÓN FINANCIERA ---
        double subtotal = invoice.getSubtotal();
        double discount = invoice.getDiscountTotal();
        double netBase = invoice.getNetBase();
        double tax = invoice.getTax();
        double additionalValue = invoice.getAdditionalCharge();
        double totalFinal = invoice.getTotal();

        String labelAdicional = "Adicional:";
        if (invoice instanceof InvoiceTable invoiceTable) {
            labelAdicional = String.format(LOCALE, "Propina (%s %.0f%%):", invoiceTable.getTipType(), invoiceTable.getTipPercentage());
        } else if (invoice instanceof InvoiceDelivery) {
            labelAdicional = "Recargo Domicilio:";
        }

        lineas.add(formatTwoColumns("Subtotal Bruto:", String.format(LOCALE, "$%,.0f", subtotal), WIDTH));
        lineas.add(formatTwoColumns("Descuento Aplicado:", String.format(LOCALE, "-$%,.0f", discount), WIDTH));
        lineas.add(formatTwoColumns("Base Neta Gravable:", String.format(LOCALE, "$%,.0f", netBase), WIDTH));
        lineas.add(formatTwoColumns("Impoconsumo (INC 8%):", String.format(LOCALE, "$%,.0f", tax), WIDTH));
        lineas.add(formatTwoColumns(labelAdicional, String.format(LOCALE, "$%,.0f", additionalValue), WIDTH));

        lineas.add(sepDoble);
        lineas.add(formatTwoColumns("TOTAL A PAGAR:", String.format(LOCALE, "$%,.0f", totalFinal), WIDTH));
        lineas.add(sepDoble);

        lineas.add("");
        lineas.add(center("¡Gracias por su compra!", WIDTH));
        lineas.add(center("Conserve este comprobante de pago.", WIDTH));

        return lineas;
    }

    /**
     * Construye la estructura interna de un documento PDF binario nativo (PDF-1.4).
     */
    private byte[] buildPdf(List<String> lines) throws IOException {
        List<List<String>> paginas = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += LINES_PER_PAGE) {
            paginas.add(lines.subList(i, Math.min(i + LINES_PER_PAGE, lines.size())));
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Long> offsets = new ArrayList<>();
        offsets.add(0L);

        out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));

        // Objeto 1: Catalog
        offsets.add((long) out.size());
        out.write("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));

        // Objeto 2: Pages
        int totalPaginas = paginas.size();
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < totalPaginas; i++) {
            kids.append((3 + i * 2)).append(" 0 R ");
        }
        offsets.add((long) out.size());
        out.write(String.format("2 0 obj\n<< /Type /Pages /Kids [%s] /Count %d >>\nendobj\n",
                kids.toString().trim(), totalPaginas).getBytes(StandardCharsets.US_ASCII));

        int fontObjId = 3 + totalPaginas * 2;

        // Páginas y Contenidos
        for (int i = 0; i < totalPaginas; i++) {
            int pageObjId = 3 + i * 2;
            int contentObjId = pageObjId + 1;

            offsets.add((long) out.size());
            out.write(String.format("%d 0 obj\n<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 %d 0 R >> >> /MediaBox [0 0 612 792] /Contents %d 0 R >>\nendobj\n",
                    pageObjId, fontObjId, contentObjId).getBytes(StandardCharsets.US_ASCII));

            byte[] contentBytes = contentPage(paginas.get(i));
            offsets.add((long) out.size());
            out.write(String.format("%d 0 obj\n<< /Length %d >>\nstream\n", contentObjId, contentBytes.length).getBytes(StandardCharsets.US_ASCII));
            out.write(contentBytes);
            out.write("\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        }

        // Objeto Fuente: Courier Monoespaciada con WinAnsiEncoding
        offsets.add((long) out.size());
        out.write(String.format("%d 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>\nendobj\n", fontObjId).getBytes(StandardCharsets.US_ASCII));

        // Tabla Cross-Reference (XRef)
        long xrefOffset = out.size();
        out.write("xref\n".getBytes(StandardCharsets.US_ASCII));
        out.write(String.format("0 %d\n", offsets.size()).getBytes(StandardCharsets.US_ASCII));
        out.write("0000000000 65535 f \n".getBytes(StandardCharsets.US_ASCII));
        for (int i = 1; i < offsets.size(); i++) {
            out.write(String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)).getBytes(StandardCharsets.US_ASCII));
        }

        // Trailer del PDF
        out.write(String.format("trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%EOF", offsets.size(), xrefOffset).getBytes(StandardCharsets.US_ASCII));

        return out.toByteArray();
    }

    /**
     * Dibuja las líneas en el lienzo de la página actual utilizando comandos PDF.
     */
    private byte[] contentPage(List<String> pagina) {
        StringBuilder sb = new StringBuilder();
        sb.append("BT\n");
        sb.append("/F1 10 Tf\n"); // Fuente Courier a 10pt
        sb.append("12 TL\n");    // Interlineado de 12pt
        sb.append("40 750 Td\n"); // Posición inicial en (X:40, Y:750)

        for (String linea : pagina) {
            String sanitized = sanitizeControlChars(linea);
            String escaped = sanitized.replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)");
            sb.append("(").append(escaped).append(") '\n");
        }

        sb.append("ET\n");
        return sb.toString().getBytes(WIN_ANSI_CHARSET);
    }

    // --- MÉTODOS AUXILIARES DE FORMATO TEXTUAL ---

    private String sanitizeControlChars(String s) {
        if (s == null) {
            return "";
        }
        //Se evita que entren saltos de linea o caracteres invisibles de control
        return s.replaceAll("[\\r\\n\\t\\x00-\\x1F\\x7F]+", " ");
    }

    private String padRight(String s, int n) {
        if (n <= 0) return "";
        String safe = sanitizeControlChars(s);
        if (safe.length() >= n) return safe.substring(0, n);
        return String.format("%-" + n + "s", safe);
    }

    private String padLeft(String s, int n) {
        if (n <= 0) return "";
        String safe = sanitizeControlChars(s);
        if (safe.length() >= n) return safe.substring(0, n);
        return String.format("%" + n + "s", safe);
    }

    private String center(String s, int width) {
        if (width <= 0) return "";
        String safe = sanitizeControlChars(s);
        if (safe.length() >= width) return safe.substring(0, width);
        int leftPadding = (width - safe.length()) / 2;
        int rightPadding = width - safe.length() - leftPadding;
        return " ".repeat(leftPadding) + safe + " ".repeat(rightPadding);
    }

    private String formatTwoColumns(String left, String right, int width) {
        if (width <= 0) return "";
        String safeLeft = sanitizeControlChars(left);
        String safeRight = sanitizeControlChars(right);
        int space = width - safeLeft.length() - safeRight.length();
        if (space >= 1) {
            return safeLeft + " ".repeat(space) + safeRight;
        }
        if (safeLeft.length() + 1 >= width) {
            return padRight(safeLeft, width);
        }
        int maxRightLen = width - safeLeft.length() - 1;
        String truncatedRight = (maxRightLen > 3)
                ? safeRight.substring(0, maxRightLen - 3) + "..."
                : safeRight.substring(0, maxRightLen);
        return safeLeft + " " + truncatedRight;
    }

    private void addTwoColumnsWrapped(List<String> lines, String left, String right, int width) {
        String safeLeft = sanitizeControlChars(left);
        String safeRight = sanitizeControlChars(right).trim();
        if (safeLeft.length() + 1 + safeRight.length() <= width) {
            lines.add(formatTwoColumns(safeLeft, safeRight, width));
            return;
        }

        if (safeLeft.length() + 1 >= width) {
            lines.add(padRight(safeLeft, width));
        } else {
            int maxFirstChunk = width - safeLeft.length() - 1;
            int splitAt = findWrapSplit(safeRight, maxFirstChunk);
            lines.add(formatTwoColumns(safeLeft, safeRight.substring(0, splitAt).trim(), width));
            safeRight = safeRight.substring(splitAt).trim();
        }

        while (!safeRight.isEmpty()) {
            if (safeRight.length() <= width) {
                lines.add(padLeft(safeRight, width));
                break;
            }
            int splitAt = findWrapSplit(safeRight, width);
            lines.add(padLeft(safeRight.substring(0, splitAt).trim(), width));
            safeRight = safeRight.substring(splitAt).trim();
        }
    }

    private int findWrapSplit(String text, int maxLen) {
        if (text.length() <= maxLen) {
            return text.length();
        }
        int lastSpace = text.lastIndexOf(' ', maxLen);
        return (lastSpace > 0) ? lastSpace : maxLen;
    }
}
