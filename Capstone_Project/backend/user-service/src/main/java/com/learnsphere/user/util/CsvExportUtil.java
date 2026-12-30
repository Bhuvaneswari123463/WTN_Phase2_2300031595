package com.learnsphere.user.util;

import java.util.List;

public final class CsvExportUtil {

    private CsvExportUtil() {}

    public static String sanitizeCell(Object value) {
        if (value == null) {
            return "";
        }
        String raw = String.valueOf(value);
        if (!raw.isEmpty()) {
            char first = raw.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                raw = "'" + raw;
            }
        }
        boolean needsQuotes = raw.indexOf(',') >= 0
                || raw.indexOf('"') >= 0
                || raw.indexOf('\n') >= 0
                || raw.indexOf('\r') >= 0;
        if (needsQuotes) {
            return "\"" + raw.replace("\"", "\"\"") + "\"";
        }
        return raw;
    }

    public static String toCsv(List<String> headers, List<List<?>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append(joinRow(headers)).append('\n');
        for (List<?> row : rows) {
            sb.append(joinRow(row)).append('\n');
        }
        return sb.toString();
    }

    private static String joinRow(List<?> cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) line.append(',');
            line.append(sanitizeCell(cells.get(i)));
        }
        return line.toString();
    }
}
