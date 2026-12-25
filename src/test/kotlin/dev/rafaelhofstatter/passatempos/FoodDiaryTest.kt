package dev.rafaelhofstatter.passatempos

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class FoodDiaryTest {
    @Test fun albumPagesCoverEachFilteredCollectionOnce() {
        for (size in 0..100) {
            val last = DiaryScreen.lastSpread(size)
            val indices = (1..(last*2+1)).flatMap { leaf ->
                (0 until DiaryScreen.ROWS).map { row -> DiaryScreen.index(leaf, row) }
            }
            assertEquals((0 until size).toList(), indices.filter { it < size })
            if (last > 0) assertTrue(DiaryScreen.index(last*2, 0) < size)
        }
    }

    @Test fun everyThirdFoodAwardsOneHealthPoint() {
        assertEquals(listOf(0,0,0,1,1,1,2), (0..6).map { FoodDiary.points(it) })
        assertEquals(listOf(3,2,1,3), (0..3).map { FoodDiary.remaining(it) })
        assertEquals(11, FoodDiary.points(33))
        assertEquals(100, FoodDiary.points(300))
    }

    @Test fun jarsNeedGlassAndSeparateRecipes() {
        val sweet = listOf("sugar", "strawberry")
        val savory = listOf("onion", "cucumber")
        for (recipe in listOf(sweet, savory)) assertNull(Kitchen.match(recipe, true))
        assertEquals("strawberry_jam", Kitchen.match(sweet + "glass_bottle", true).food().id.path)
        assertEquals("pickles", Kitchen.match(savory + "glass_bottle", true).food().id.path)
        assertNull(Kitchen.match(listOf("sugar", "cucumber", "glass_bottle"), true))
    }
}
