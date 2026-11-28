package io.github.albertpec.greencharge.common.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DateTimeUtilTest {

    @Test
    void formatsDateTimeAsUtcIsoString() {
        LocalDateTime date = LocalDateTime.of(2016, 8, 25, 12, 35);

        assertEquals("2016-08-25T12:35Z", DateTimeUtil.toUtcIsoString(date));
    }

    @Test
    void formatsMidnightOnTheSameDay() {
        LocalDateTime midnight = LocalDateTime.of(2016, 3, 10, 0, 0);

        assertEquals("2016-03-10T00:00Z", DateTimeUtil.toUtcIsoString(midnight));
    }

    @Test
    void omitsSecondsAndNanoseconds() {
        LocalDateTime date = LocalDateTime.of(2016, 3, 10, 15, 42, 10, 123_000_000);

        assertEquals("2016-03-10T15:42Z", DateTimeUtil.toUtcIsoString(date));
    }
}
