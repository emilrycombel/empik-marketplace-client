package com.empik.marketplace.exception;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

class MiraklResponseErrorHandlerTest {

    private final Instant now = Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void parsesDeltaSeconds() {
        assertThat(MiraklResponseErrorHandler.parseRetryAfter("7", now)).isEqualTo(Duration.ofSeconds(7));
    }

    @Test
    void parsesHttpDate() {
        String header = DateTimeFormatter.RFC_1123_DATE_TIME.format(now.plusSeconds(30).atOffset(ZoneOffset.UTC));
        assertThat(MiraklResponseErrorHandler.parseRetryAfter(header, now)).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void pastDateMeansNoWait() {
        String header = DateTimeFormatter.RFC_1123_DATE_TIME.format(now.minusSeconds(30).atOffset(ZoneOffset.UTC));
        assertThat(MiraklResponseErrorHandler.parseRetryAfter(header, now)).isZero();
    }

    @Test
    void fallsBackToOneSecond() {
        assertThat(MiraklResponseErrorHandler.parseRetryAfter(null, now)).isEqualTo(Duration.ofSeconds(1));
        assertThat(MiraklResponseErrorHandler.parseRetryAfter("soon", now)).isEqualTo(Duration.ofSeconds(1));
    }
}
