package dev.rafaelhofstatter.passatempos

import java.util.Random
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MarketTraderTest {
    @BeforeEach fun bind() {
        val registry = BuiltInRegistries.ITEM
        for (item in registry) registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).let { if (!it.areComponentsBound()) it.bindComponents(DataComponents.COMMON_ITEM_COMPONENTS) }
    }
    private val goods get() = MarketTrader.GOODS.map { it.asItem() }

    @Test fun decorationsFollowTheSeason() {
        for (season in 0..3) for (seed in 0 until 500L) {
            val pieces = MarketTrader.stock(Random(seed * 7919), season).filter { it.item() in goods }
            assertEquals(3, pieces.map { it.item() }.toSet().size)
            for (i in 0..1) assertTrue(pieces[i].item() == goods[season * 2 + i] && pieces[i].price() == MarketTrader.PRICES[season * 2 + i])
            val other = goods.indexOf(pieces[2].item())
            assertTrue(other / 2 != season && pieces[2].price() == MarketTrader.PRICES[other] * 3 / 2 && pieces[2].uses() == 1)
        }
    }

    @Test fun seedsFitTheSeasonAndPurpleIsRare() {
        for (season in 0..3) {
            val visits = (0 until 4000L).map { MarketTrader.stock(Random(it * 7919), season) }
            for (stock in visits) {
                val seeds = stock.filter { it.star() != null }
                assertEquals(2, seeds.count { it.star() == SeedQuality.YELLOW })
                assertEquals(seeds.size, seeds.map { it.item() }.toSet().size)
                assertTrue(seeds.all { Seasons.favorable(SeedShop.seeds().indexOf(it.item()), season) })
                assertEquals(2, stock.count { it.star() == null && it.item() !in goods })
                assertTrue(stock.all { it.price() in 1..64 && it.count() in 1..64 })
            }
            assertTrue(visits.count { v -> v.any { it.star() == SeedQuality.PURPLE } } in 900..1100)
        }
    }

    @Test fun visitsAreRare() {
        val gaps = mutableListOf<Long>()
        for (seed in 0 until 40L) {
            var visit = -MarketTrader.REST / 2L
            for (day in 0 until 2000L) if (MarketTrader.arrives(seed * 99991, day, visit)) {
                gaps += day - visit
                assertTrue(day >= 7)
                visit = day
            }
        }
        assertTrue(gaps.min() >= MarketTrader.REST)
        assertTrue(gaps.average() in 25.0..30.0, "average ${gaps.average()}")
    }

    @Test fun staysUntilNightfall() {
        assertEquals(13000, MarketTrader.dusk(600))
        assertEquals(24000 * 5 + 13000, MarketTrader.dusk(24000 * 5 + 4000))
        // Summoned at night, the trader still gets a whole day.
        assertEquals(24000 + 13000, MarketTrader.dusk(15000))
    }

    @Test fun cartFollowsAtTheShafts() {
        val trader = Vec3(10.0, 64.0, 10.0)
        fun far(v: Vec3) = Math.hypot(v.x - trader.x, v.z - trader.z)
        assertEquals(MarketTrader.LONG, far(MarketTrader.tow(trader, Vec3(10.0, 64.0, 15.0), 0f)), 1e-6)
        assertEquals(MarketTrader.SHORT, far(MarketTrader.tow(trader, Vec3(10.2, 64.0, 10.0), 0f)), 1e-6)
        val resting = Vec3(10.0, 64.0, 11.6)
        assertEquals(0.0, MarketTrader.tow(trader, resting, 90f).distanceTo(resting), 1e-9)
        // Facing south, a new cart starts to the north.
        assertTrue(MarketTrader.tow(trader, trader, 0f).z < trader.z)
    }
}
