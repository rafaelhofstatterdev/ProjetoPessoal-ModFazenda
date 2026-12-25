package dev.rafaelhofstatter.passatempos

import java.io.File
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SeasonsTest {
    @Test fun boundariesAndYearWrap() {
        for (day in 0..112) {
            assertEquals(day % 56, Seasons.day(day * 24000L))
            assertEquals(day % 56, Seasons.day(day * 24000L + 23999))
        }
        assertEquals(55, Seasons.day(-1))
    }

    @Test fun wheatPausesInSummerAndWinter() {
        assertTrue(Seasons.favorable(0, Seasons.day(14 * 24000L - 1) / Seasons.DAYS))
        assertFalse(Seasons.favorable(0, Seasons.day(14 * 24000L) / Seasons.DAYS))
        assertTrue(Seasons.favorable(0, Seasons.day(28 * 24000L) / Seasons.DAYS))
        assertFalse(Seasons.favorable(0, Seasons.day(42 * 24000L) / Seasons.DAYS))
    }

    @Test fun bothGuidesMatchTheCalendar() {
        val root = File(System.getProperty("passatempos.resources", "src/main/resources"))
            .resolve("assets/passatempos/guides/passatempos/guide")
        val crops = ("wheat beetroot carrot potato corn tomato onion lettuce bell_pepper rice " +
            "soybean bean cucumber strawberry eggplant cabbage pumpkin cotton coffee hops cane").split(" ")
        assertEquals(crops.size, Seasons.WINDOWS.size)
        assertTrue(Seasons.WINDOWS.all { it in 1..14 })
        for (dir in listOf(root, root.resolve("_pt_br"))) {
            val sections = dir.resolve("wall_calendar.md").readText().split("\n## ").drop(1)
                .filter { section -> crops.any { crop -> "($crop.md)" in section } }
            assertEquals(4, sections.size)
            for ((season, section) in sections.withIndex()) {
                val active = crops.indices.filter { Seasons.favorable(it, season) }
                assertTrue(active.size in 1..12)
                for ((index, crop) in crops.withIndex()) {
                    assertEquals(index in active, "($crop.md)" in section, "$crop / $season")
                    val window = dir.resolve("$crop.md").readText().substringAfter("**").substringBefore("**")
                    assertEquals(index in active, section.substringBefore("\n") in window, "$crop / $season")
                }
            }
        }
    }
}
