package com.empik.marketplace.internal;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Argument checks for public entry points, so bad input fails before any request is sent.
 */
public final class Args {

    private Args() {
    }

    public static <T> T notNull(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
        return value;
    }

    public static String notBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.strip();
    }

    public static <C extends Collection<?>> C notEmpty(C values, String name) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        if (values.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return values;
    }

    public static <C extends Collection<?>> C maxSize(C values, int max, String name) {
        if (values.size() > max) {
            throw new IllegalArgumentException(name + " accepts at most " + max + " values, got " + values.size());
        }
        return values;
    }

    public static int notNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be >= 0");
        }
        return value;
    }

    public static BigDecimal notNegative(BigDecimal value, String name) {
        notNull(value, name);
        if (value.signum() < 0) {
            throw new IllegalArgumentException(name + " must be >= 0");
        }
        return value;
    }
}
