package shiroikuma.jikan.alarm

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmTest {
    private val prague = ZoneId.of("Europe/Prague")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, prague)

    @Test fun onceLaterToday() = assertEquals(at(2026, 12, 12, 7, 0), Alarm(1, 7, 0).next(at(2026, 12, 12, 6, 59)))

    @Test fun onceTomorrowWhenTheTimeHasPassed() = assertEquals(at(2026, 12, 13, 7, 0), Alarm(1, 7, 0).next(at(2026, 12, 12, 7, 0)))

    // 2026-12-12 is a Saturday; Monday to Friday is bits 0 to 4.
    @Test fun weekdaysSkipTheWeekend() = assertEquals(at(2026, 12, 14, 6, 30), Alarm(1, 6, 30, days = 31).next(at(2026, 12, 12, 5, 0)))

    @Test fun oneDayAWeekComesBackAfterSevenDays() = assertEquals(at(2026, 12, 19, 6, 30), Alarm(1, 6, 30, days = 32).next(at(2026, 12, 12, 6, 30)))

    // The clocks go forward on 2027-03-28 at 02:00: 02:30 does not exist that night and rings at 03:30.
    @Test fun aTimeTheClockSkips() = assertEquals(at(2027, 3, 28, 3, 30), Alarm(1, 2, 30).next(at(2027, 3, 27, 12, 0)))
}
