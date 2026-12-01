package com.empik.marketplace.internal;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Writes the semicolon-separated CSV files that Mirakl's import endpoints accept.
 */
public final class Csv {

    private static final char SEPARATOR = ';';

    private Csv() {
    }

    /**
     * @param header column codes, in order
     * @param rows   values keyed by column code; missing keys become empty cells
     */
    public static byte[] write(List<String> header, List<? extends Map<String, ?>> rows) {
        StringBuilder sb = new StringBuilder();
        appendLine(sb, header.stream().map(h -> (Object) h).toList());
        for (Map<String, ?> row : rows) {
            appendLine(sb, header.stream().map(h -> (Object) row.get(h)).toList());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendLine(StringBuilder sb, List<Object> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(escape(cells.get(i)));
        }
        sb.append('\n');
    }

    static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String s = value instanceof java.math.BigDecimal bd ? bd.toPlainString() : value.toString();
        boolean quote = s.indexOf(SEPARATOR) >= 0 || s.indexOf('"') >= 0
                || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0;
        return quote ? '"' + s.replace("\"", "\"\"") + '"' : s;
    }
}
