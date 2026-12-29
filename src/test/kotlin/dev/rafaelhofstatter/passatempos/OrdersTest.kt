package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import java.util.UUID
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class OrdersTest {
    private val owner = UUID(7, 9)

    @BeforeEach fun bind() {
        val registry = BuiltInRegistries.ITEM
        for (item in listOf(Items.EGG, Items.BLUE_EGG, Items.MILK_BUCKET, Items.WHEAT))
            registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }
    private fun starred(item: Item, count: Int, quality: SeedQuality) = ItemStack(item, count).apply { set(Passatempos.seedQuality.get(), quality) }

    @Test fun everyWeekAsksForThingsOfItsSeason() {
        for (season in 0..3) {
            assertTrue(Orders.crops(season).size >= 3)
            assertFalse(Orders.crops(season).contains(null))
            assertTrue(Orders.dishes(season).size >= 2, "season $season")
        }
        for (week in -8L..80L) for (level in 0..5) {
            val season = Orders.season(week)
            assertEquals(Seasons.day(week * 7 * 24000) / Seasons.DAYS, season)
            assertEquals(season, Seasons.day((week * 7 + 6) * 24000) / Seasons.DAYS)
            val (crop, dish, animal) = Orders.draw(1234, week, level)
            assertTrue(crop.item() in Orders.crops(season))
            assertTrue(dish.item() in Orders.dishes(season))
            assertTrue(animal.item() in Livestock.products())
            assertTrue(crop.need() in 16..64 && dish.need() in 2..4 && animal.need() in 2..16)
        }
        assertEquals(Orders.draw(5, 3, 1), Orders.draw(5, 3, 1))
        assertTrue((0L..30L).map { Orders.draw(5, it, 0) }.toSet().size > 20)
    }

    @Test fun deliveryNeedsTheWholeOrderAndSpendsBestStarsFirst() {
        val order = Orders.Order(Items.EGG, 6, false)
        val stacks = listOf(ItemStack(Items.EGG, 4), ItemStack(Items.WHEAT, 9), starred(Items.BLUE_EGG, 1, SeedQuality.PURPLE))
        assertEquals(-1, Orders.take(order, stacks))
        assertEquals(listOf(4, 9, 1), stacks.map { it.count })
        val more = stacks + starred(Items.EGG, 3, SeedQuality.YELLOW)
        assertEquals(5 + 3 * 2 + 2, Orders.take(order, more))
        assertEquals(listOf(2, 9, 0, 0), more.map { it.count })
        assertFalse(Orders.Order(Items.WHITE_WOOL, 1, false).accepts(ItemStack(Items.EGG)))
        assertFalse(Orders.Order(Items.WHITE_WOOL, 1, false).accepts(ItemStack(Items.MILK_BUCKET)))
    }

    @Test fun starsRaiseOnlyAnimalRewards() {
        assertEquals(listOf(2, 3, 5), listOf(6, 12, 30).map { Orders.reward(Orders.ANIMAL, 6, it) })
        assertEquals(2, Orders.reward(Orders.ANIMAL, 6, 11))
        assertEquals(2, Orders.reward(Orders.CROP, 16, 80))
        assertEquals(3, Orders.reward(Orders.DISH, 2, 2))
    }

    @Test fun reputationUnlocksAndSealsPay() {
        val data = Orders(listOf(Orders.Ledger(owner, 4, listOf(Orders.Order(Items.WHEAT, 16, false)), 3, 3)))
        assertFalse(data.buy(owner, 0))
        assertEquals(0, data.deliver(owner, 0, listOf(ItemStack(Items.WHEAT, 15))))
        val bag = listOf(ItemStack(Items.WHEAT, 20))
        assertEquals(2, data.deliver(owner, 0, bag))
        assertEquals(0, data.deliver(owner, 0, bag))
        assertEquals(4, bag[0].count)
        assertFalse(data.buy(owner, 1))
        assertTrue(data.buy(owner, 0))
        assertFalse(data.buy(owner, 0))
        val ledger = data.ledger(owner, 1, 4)
        assertEquals(5 to 2, ledger.reputation() to ledger.seals())
        val saved = Orders.CODEC.encodeStart(JsonOps.INSTANCE, data).orThrow
        assertEquals(ledger, Orders.CODEC.parse(JsonOps.INSTANCE, saved).orThrow.ledger(owner, 1, 4))
        // A new week replaces the orders and keeps everything earned.
        val next = data.ledger(owner, 1, 5)
        assertEquals(3, next.orders().count { !it.done() })
        assertEquals(5 to 2, next.reputation() to next.seals())
        assertEquals(listOf(0, 0, 1, 2, 5), listOf(0, 4, 5, 12, 99).map(Orders::level))
        assertEquals(Orders.prizes(), Prize.ALL.size)
    }
}
