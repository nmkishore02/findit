package com.kishore.findit;

import com.kishore.findit.exception.TooManyAttemptsException;
import com.kishore.findit.security.LoginAttemptService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test: tests ONE class on its own, with no Spring, no database and no
 * HTTP. A fake clock lets the test "wait" 15 minutes instantly.
 */
class LoginAttemptServiceTest {

    private static final String EMAIL = "asha@example.com";

    private MutableClock clock;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T10:00:00Z"));
        service = new LoginAttemptService(5, Duration.ofMinutes(15), clock);
    }

    private void fail(int times) {
        for (int attempt = 0; attempt < times; attempt++) {
            service.recordFailure(EMAIL);
        }
    }

    @Test
    @DisplayName("TC-LOCK-05 The lock ends after 15 minutes")
    void lockExpires() {
        fail(5);
        assertThatThrownBy(() -> service.assertNotLocked(EMAIL))
                .isInstanceOf(TooManyAttemptsException.class);

        clock.advance(Duration.ofMinutes(14).plusSeconds(59));
        assertThatThrownBy(() -> service.assertNotLocked(EMAIL))
                .isInstanceOf(TooManyAttemptsException.class);

        clock.advance(Duration.ofSeconds(2));
        assertThatCode(() -> service.assertNotLocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("TC-LOCK-06 Old failures are forgotten after 15 minutes")
    void oldFailuresAreForgotten() {
        fail(4);
        clock.advance(Duration.ofMinutes(16));
        fail(4);

        assertThatCode(() -> service.assertNotLocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("TC-LOCK-07 The email is compared without regard to upper/lower case")
    void emailIsCaseInsensitive() {
        fail(4);
        service.recordFailure("ASHA@EXAMPLE.COM");

        assertThatThrownBy(() -> service.assertNotLocked(" Asha@Example.com "))
                .isInstanceOf(TooManyAttemptsException.class)
                .hasMessageContaining("15 minutes");
    }

    /** A clock whose time only changes when the test says so. */
    private static final class MutableClock extends Clock {
        private Instant now;

        private MutableClock(Instant start) {
            this.now = start;
        }

        private void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
