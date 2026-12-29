package dev.rafaelhofstatter.passatempos

import com.google.gson.JsonParser
import java.util.Random
import java.util.UUID
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GnomeGiftTest {
    @BeforeEach fun bind() {
        val registry = BuiltInRegistries.ITEM
        for (item in registry) registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).let { if (!it.areComponentsBound()) it.bindComponents(DataComponents.COMMON_ITEM_COMPONENTS) }
    }
    private fun draws(sample: ItemStack, season: Int = 0, found: Int = 0) = (0 until 4000L).map { GnomeGift.draw(Random(it * 7919), season, sample, found, 4) }

    @Test fun oneVisitPerWeekOnASecretNight() {
        val player = UUID(12, 34)
        val nights = (0 until 600L).map { GnomeGift.night(99, player, it) }
        assertEquals((0 until GnomeGift.NIGHTS).toSet(), nights.toSet())
        for (n in 0 until GnomeGift.NIGHTS) assertTrue(nights.count { it == n } in 60..140, "night $n")
        assertNotEquals(nights, (0 until 600L).map { GnomeGift.night(99, UUID(12, 35), it) })
        var visits = GnomeGift.Visits(Long.MIN_VALUE, 0)
        val days = (0 until 70L).filter { day ->
            val week = day / 7
            GnomeGift.due(day, GnomeGift.night(99, player, week), visits).also { if (it) visits = GnomeGift.Visits(week, 0) }
        }
        assertEquals((0 until 10L).toList(), days.map { it / 7 })
        assertEquals(days.map { (it % 7).toInt() }, nights.take(10))
    }

    @Test fun missedNightIsMadeUpInTheSameWeek() {
        val before = GnomeGift.Visits(3, 0)
        assertFalse(GnomeGift.due(28, 2, before))
        assertTrue(GnomeGift.due(30, 2, before))
        assertTrue(GnomeGift.due(34, 2, before))
        assertFalse(GnomeGift.due(34, 2, GnomeGift.Visits(4, 0)))
    }

    @Test fun presentsFollowTheSeasonAndTheMine() {
        for (season in 0..3) for (gift in draws(ItemStack(Items.COPPER_INGOT), season)) {
            assertTrue(gift.note() in 0 until GnomeGift.NOTES && gift.gnome() in 0..3)
            val stack = gift.stacks().first()
            when (gift.kind()!!) {
                GnomeGift.Kind.SEEDS -> assertTrue(Seasons.favorable(SeedShop.seeds().indexOf(stack.item), season) && stack.count in 1..2)
                GnomeGift.Kind.FLOWERS -> assertEquals(3, gift.stacks().map { it.item }.toSet().size)
                GnomeGift.Kind.ORE -> assertTrue(stack.item == Items.RAW_COPPER && stack.count == 6)
                GnomeGift.Kind.KEEPSAKE -> assertTrue(GnomeGift.KEEPSAKES.any { it.asItem() == stack.item })
            }
        }
        val copper = draws(ItemStack(Items.COPPER_INGOT))
        val share = GnomeGift.Kind.entries.associateWith { k -> copper.count { it.kind() == k } / 40 }
        assertTrue(share[GnomeGift.Kind.SEEDS]!! in 32..38 && share[GnomeGift.Kind.KEEPSAKE]!! in 17..23, "$share")
        val stars = copper.filter { it.kind() == GnomeGift.Kind.SEEDS }.map { Orders.quality(it.stacks().first()) }
        assertTrue(SeedQuality.entries.all { it in stars })
        assertTrue(stars.count { it == SeedQuality.GRAY } > stars.size / 2)
    }

    @Test fun rareGemsAreNeverGivenAway() {
        for (sample in listOf(ItemStack(Items.DIAMOND), ItemStack(Items.EMERALD), ItemStack.EMPTY))
            assertTrue(draws(sample).none { it.kind() == GnomeGift.Kind.ORE })
    }

    @Test fun keepsakesDoNotRepeatWhileOneIsMissing() {
        var found = 0
        for (step in 1..3) {
            val gift = draws(ItemStack.EMPTY, found = found).first { it.kind() == GnomeGift.Kind.KEEPSAKE }
            val next = GnomeGift.found(found, gift)
            assertEquals(step, Integer.bitCount(next))
            found = next
        }
        assertEquals(3, draws(ItemStack.EMPTY, found = found).filter { it.kind() == GnomeGift.Kind.KEEPSAKE }.map { it.stacks().first().item }.toSet().size)
    }

    @Test fun everyNoteIsWrittenInBothLanguages() {
        for (lang in listOf("pt_br", "en_us")) {
            val keys = JsonParser.parseReader(javaClass.getResourceAsStream("/assets/passatempos/lang/$lang.json")!!.reader()).asJsonObject
            for (kind in GnomeGift.Kind.entries.indices) for (note in 0 until GnomeGift.NOTES) assertTrue(keys.has("gift.passatempos.note.$kind.$note"))
            for (gnome in 0 until GnomeMine.MAX_GNOMES) assertTrue(keys.has("gift.passatempos.gnome.$gnome"))
        }
    }
}
