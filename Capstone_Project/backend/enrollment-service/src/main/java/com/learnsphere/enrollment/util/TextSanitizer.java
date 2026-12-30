package com.learnsphere.enrollment.util;

import java.util.regex.Pattern;

public final class TextSanitizer {

    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]*>");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");

    private TextSanitizer() {
    }

    /** Strips HTML tags and control characters from user-submitted review/reply text. */
    public static String sanitizePlainText(String input) {
        if (input == null) {
            return null;
        }
        String stripped = HTML_TAG_PATTERN.matcher(input).replaceAll("");
        stripped = CONTROL_CHARS.matcher(stripped).replaceAll("");
        String trimmed = stripped.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
