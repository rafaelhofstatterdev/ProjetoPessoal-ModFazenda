package dev.rafaelhofstatter.passatempos

import com.google.gson.JsonParser
import java.io.File
import java.util.Random
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class GnomeDinnerTest {
    private fun dish(name: String) = Kitchen.MENU.map { it.food().get() }.first { it.toString() == "passatempos:$name" }

    @Test fun dishesAreEatenButCropsAndDrinksStay() {
        assertTrue(Kitchen.MENU.all { GnomeDinner.dish(it.food().get()) })
        for (item in listOf(Garden.ROASTED.get(), Garden.SALAD.get(), Items.BREAD, Items.RABBIT_STEW)) assertTrue(GnomeDinner.dish(item))
        for (item in listOf(Items.CARROT, Items.WHEAT, Garden.BEER.get(), Garden.LATTE.get(), GnomeDinner.LETTER.get()) + Garden.CROPS.map { it.produce().get() })
            assertFalse(GnomeDinner.dish(item), item.toString())
    }

    @Test fun residentsLookForTheirFavoriteFirst() {
        val pie = dish("berry_pie"); val pizza = dish("farm_pizza"); val omelet = dish("omelet")
        assertEquals(-1, GnomeDinner.choose(listOf(), 4))
        assertEquals(-1, GnomeDinner.choose(listOf(Items.CARROT), 4))
        assertEquals(1, GnomeDinner.choose(listOf(Items.CARROT, omelet, pie), 1))
        assertEquals(2, GnomeDinner.choose(listOf(Items.CARROT, omelet, pie), 3))
        assertEquals(1, GnomeDinner.choose(listOf(omelet, pizza), 1))
    }

    @Test fun theFanSignsTheNote() {
        val random = Random(5)
        for ((gnome, item) in GnomeDinner.favorites().withIndex()) {
            assertTrue(GnomeDinner.dish(item))
            repeat(20) { GnomeDinner.thank(item, 4, random).let { assertEquals(gnome, it.gnome()); assertTrue(it.favorite()) } }
        }
        // Before Sunflower moves in, someone else eats the cornbread without the special note.
        repeat(50) { GnomeDinner.thank(dish("cornbread"), 2, random).let { assertTrue(it.gnome() < 2 && !it.favorite()) } }
        val others = (0 until 200).map { GnomeDinner.thank(dish("omelet"), 4, random) }
        assertEquals((0..3).toSet(), others.map { it.gnome() }.toSet())
        assertEquals((0 until GnomeDinner.LINES).toSet(), others.map { it.line() }.toSet())
    }

    @Test fun dinnerIsAtMidnightEvenWhenSlept() {
        assertEquals(GnomeDinner.night(0), GnomeDinner.night(17999))
        assertEquals(GnomeDinner.night(0) + 1, GnomeDinner.night(18000))
        assertEquals(GnomeDinner.night(18000), GnomeDinner.night(24000))
    }

    @Test fun theGuideKeepsTheSecret() {
        assertEquals(0, GnomeDinner.THANKED and ((1 shl GnomeGift.KEEPSAKES.size) - 1))
        for ((lang, dir) in listOf("pt_br" to "_pt_br/", "en_us" to "")) {
            val keys = JsonParser.parseReader(javaClass.getResourceAsStream("/assets/passatempos/lang/$lang.json")!!.reader()).asJsonObject
            for (i in 0 until GnomeDinner.LINES) assertTrue(keys.has("gift.passatempos.thanks.$i") && keys.has("gift.passatempos.favorite.$i"))
            val name = keys["block.passatempos.gnome_table"].asString
            val guide = File(System.getProperty("passatempos.resources", "src/main/resources")).resolve("assets/passatempos/guides/passatempos/guide/$dir")
            assertTrue(guide.listFiles()!!.filter { it.extension == "md" }.none { name in it.readText() })
        }
    }
}
