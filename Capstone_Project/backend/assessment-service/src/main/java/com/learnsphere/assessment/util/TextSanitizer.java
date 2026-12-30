package com.learnsphere.assessment.util;

import org.springframework.util.StringUtils;

public final class TextSanitizer {

    private TextSanitizer() {
    }

    public static String sanitizePlainText(String input) {
        if (!StringUtils.hasText(input)) {
            return null;
        }
        String cleaned = input
                .replaceAll("(?is)<script.*?>.*?</script>", "")
                .replaceAll("(?is)<style.*?>.*?</style>", "")
                .replaceAll("<[^>]+>", "")
                .replace('\0', ' ')
                .trim();
        return cleaned.isEmpty() ? null : cleaned;
    }
}
