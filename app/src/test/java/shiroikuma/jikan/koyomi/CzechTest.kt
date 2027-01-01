package shiroikuma.jikan.koyomi

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

// Checked against a printed „Pracovní kalendář na rok 2027“ (Editment s.r.o., obj. č. 27010).
class CzechTest {
    @Test fun easter() {
        assertEquals(LocalDate.of(2027, 3, 28), Czech.easter(2027))
        assertEquals(LocalDate.of(2026, 4, 5), Czech.easter(2026))
        assertEquals(LocalDate.of(2025, 4, 20), Czech.easter(2025))
        assertEquals(LocalDate.of(2038, 4, 25), Czech.easter(2038))
    }

    @Test fun holidays2027() {
        assertEquals(listOf("2027-01-01", "2027-03-26", "2027-03-29", "2027-05-01", "2027-05-08", "2027-07-05", "2027-07-06", "2027-09-28", "2027-10-28", "2027-11-17", "2027-12-24", "2027-12-25", "2027-12-26"),
            Czech.holidays(2027).keys.sorted().map { it.toString() })
        assertNull(Czech.holidays(2015)[Czech.easter(2015).minusDays(2)])
        assertNotNull(Czech.holidays(2016)[Czech.easter(2016).minusDays(2)])
    }

    // Zákon č. 223/2016 Sb. § 1 odst. 1 a 2, in force since 2016-10-01 (e-Sbírka, the version of 2019-11-21), and the
    // releases of the Česká obchodní inspekce of 2025 and 2026, which name Velký pátek, 1 May and 17 November as open.
    @Test fun shops() {
        fun on(year: Int) = (0 until 366).map { LocalDate.of(year, 1, 1).plusDays(it.toLong()) }.filter { it.year == year }
        assertEquals(listOf("2027-01-01", "2027-03-29", "2027-05-08", "2027-09-28", "2027-10-28", "2027-12-25", "2027-12-26"),
            on(2027).filter { Czech.shops(it) == Czech.Shops.CLOSED }.map { it.toString() })
        assertEquals(listOf("2027-12-24"), on(2027).filter { Czech.shops(it) == Czech.Shops.FROM_NOON }.map { it.toString() })
        // days off on which the shops may open
        listOf("2027-03-26", "2027-05-01", "2027-07-05", "2027-07-06", "2027-11-17").forEach { assertNull(it, Czech.shops(LocalDate.parse(it))) }
        // Easter Monday moves
        assertEquals(Czech.Shops.CLOSED, Czech.shops(LocalDate.of(2028, 4, 17)))
        assertNull(Czech.shops(LocalDate.of(2028, 4, 14)))
        // the law took effect on 1 October 2016
        assertNull(Czech.shops(LocalDate.of(2016, 9, 28)))
        assertEquals(Czech.Shops.CLOSED, Czech.shops(LocalDate.of(2016, 10, 28)))
        assertNull(Czech.shops(LocalDate.of(2015, 12, 25)))
        // every day the law names is a holiday
        on(2027).filter { Czech.shops(it) != null }.forEach { assertNotNull(Czech.holiday(it)) }
    }

    @Test fun months2027() {
        val days = (1..12).map { Czech.month(YearMonth.of(2027, it)) }
        assertEquals(listOf(20, 20, 21, 22, 21, 22, 20, 22, 21, 20, 21, 22), days.map { it.days })
        assertEquals(listOf(1, 0, 2, 0, 0, 0, 2, 0, 1, 1, 1, 1), days.map { it.paid })
        assertEquals(160.0, days[0].hours(8.0), 0.0); assertEquals(168.0, days[0].hours(8.0, true), 0.0)
        assertEquals(150.0, days[0].hours(7.5), 0.0); assertEquals(157.5, days[0].hours(7.5, true), 0.0)
    }

    @Test fun quartersAndYear2027() {
        assertEquals(listOf(61, 65, 63, 63), (1..4).map { Czech.quarter(2027, it).days })
        assertEquals(listOf(3, 0, 3, 3), (1..4).map { Czech.quarter(2027, it).paid })
        assertEquals(listOf(488.0, 520.0, 504.0, 504.0), (1..4).map { Czech.quarter(2027, it).hours(8.0) })
        assertEquals(listOf(512.0, 520.0, 528.0, 528.0), (1..4).map { Czech.quarter(2027, it).hours(8.0, true) })
        assertEquals(listOf(457.5, 487.5, 472.5, 472.5), (1..4).map { Czech.quarter(2027, it).hours(7.5) })
        val year = Czech.year(2027)
        assertEquals(252, year.days)
        assertEquals(2016.0, year.hours(8.0), 0.0); assertEquals(1890.0, year.hours(7.5), 0.0)
        assertEquals(2088.0, year.hours(8.0, true), 0.0); assertEquals(1957.5, year.hours(7.5, true), 0.0)
    }

    @Test fun weeksAndDecades2027() {
        val january = Czech.weeks(YearMonth.of(2027, 1))
        assertEquals(listOf(53, 1, 2, 3, 4), january.map { it.number })
        assertEquals(listOf(0, 5, 5, 5, 5), january.map { it.working })
        val march = Czech.weeks(YearMonth.of(2027, 3))
        assertEquals(listOf(9, 10, 11, 12, 13), march.map { it.number })
        assertEquals(listOf(5, 5, 5, 4, 2), march.map { it.working })
        assertEquals(listOf(48, 49, 50, 51, 52), Czech.weeks(YearMonth.of(2027, 12)).map { it.number })
        assertEquals(listOf(3, 5, 5, 4, 5), Czech.weeks(YearMonth.of(2027, 12)).map { it.working })
        assertEquals(listOf(1 to 5, 2 to 8, 3 to 7), Czech.decades(YearMonth.of(2027, 1)).map { it.first to it.second.days })
        assertEquals(listOf(7 to 8, 8 to 7, 9 to 6), Czech.decades(YearMonth.of(2027, 3)).map { it.first to it.second.days })
        assertEquals(listOf(19 to 5, 20 to 7, 21 to 8), Czech.decades(YearMonth.of(2027, 7)).map { it.first to it.second.days })
        assertEquals(listOf(34 to 8, 35 to 6, 36 to 8), Czech.decades(YearMonth.of(2027, 12)).map { it.first to it.second.days })
    }

    @Test fun names() {
        assertEquals("Lucie", Czech.names(LocalDate.of(2026, 12, 13)))
        assertEquals("Adam a Eva", Czech.names(LocalDate.of(2026, 12, 24)))
        assertEquals("Horymír", Czech.names(LocalDate.of(2028, 2, 29)))
        assertEquals("Josef", Czech.names(LocalDate.of(2027, 3, 19)))
        assertEquals(366, CZECH_NAMES.sumOf { it.size })
    }

    // Zákon č. 245/2000 Sb., § 4, with the day each významný den came into force.
    @Test fun significantDays() {
        assertEquals(20, Czech.significantDays(2027).size)
        assertEquals(17, Czech.significantDays(2024).size)
        assertEquals("Den památky Jana Palacha", Czech.significant(LocalDate.of(2027, 1, 16))!!.name)
        assertNull(Czech.significant(LocalDate.of(2026, 3, 30)))
        assertNotNull(Czech.significant(LocalDate.of(2027, 3, 30)))
        assertNotNull(Czech.significant(LocalDate.of(2027, 5, 1)))
        assertNotNull(Czech.holiday(LocalDate.of(2027, 5, 1)))
        assertNull(Czech.holiday(LocalDate.of(2027, 1, 16)))
    }
}
