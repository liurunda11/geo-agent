package com.geo.agent.util;

import java.util.List;

/**
 * String helper methods for business rules.
 */
public final class StringUtils {

    private StringUtils() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static boolean notBlank(String value) {
        return !isBlank(value);
    }

    public static boolean containsAnyIgnoreCase(String input, List<String> markers) {
        if (isBlank(input) || markers == null || markers.isEmpty()) {
            return false;
        }
        String lower = input.toLowerCase();
        return markers.stream().anyMatch(marker -> marker != null && lower.contains(marker.toLowerCase()));
    }
}
