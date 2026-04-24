package com.geo.agent.util;

import java.time.LocalDateTime;

/**
 * Shared date-time helpers.
 */
public final class DateUtils {

    private DateUtils() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }
}
