package dev.rafaelhofstatter.passatempos

import net.minecraft.core.*
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GnomeMineTest {
    private val products = listOf(Items.RAW_COPPER, Items.COAL, Items.RAW_IRON, Items.REDSTONE, Items.LAPIS_LAZULI, Items.QUARTZ, Items.RAW_GOLD, Items.EMERALD, Items.DIAMOND)
    private fun bind(vararg items: Item) {
        val registry = BuiltInRegistries.ITEM
        for (item in items) registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }
    @BeforeEach fun bind() = bind(*products.toTypedArray(), Items.COPPER_INGOT, Items.DEEPSLATE_DIAMOND_ORE, Items.STONE)
    private fun mine(sample: Item?) = CoopStorage(GnomeMine.TYPE.get(), BlockPos.ZERO, GnomeMine.MINE.get().defaultBlockState())
        .also { if (sample != null) it.setItem(0, ItemStack(sample)) }
    private fun cart() = CoopStorage(GnomeMine.TYPE.get(), BlockPos.ZERO, GnomeMine.CART.get().defaultBlockState())
    private fun count(box: CoopStorage) = (0 until box.containerSize).sumOf { box.getItem(it).count }

    @Test fun nightlyPaceFollowsTheTable() {
        // Amounts after eight nights with one gnome and with four.
        val table = mapOf(Items.RAW_COPPER to (48 to 192), Items.COAL to (48 to 192), Items.RAW_IRON to (32 to 128), Items.REDSTONE to (24 to 96),
            Items.LAPIS_LAZULI to (24 to 96), Items.QUARTZ to (24 to 96), Items.RAW_GOLD to (16 to 64), Items.EMERALD to (2 to 8), Items.DIAMOND to (1 to 4))
        assertEquals(products.toSet(), table.keys)
        for ((item, amounts) in table) for ((gnomes, total) in listOf(1 to amounts.first, 4 to amounts.second)) {
            val mine = mine(item); val cart = cart()
            repeat(8) { GnomeMine.work(mine, cart, gnomes, 1) }
            assertEquals(total, count(cart), "$item with $gnomes")
            assertTrue(cart.getItem(0).`is`(item))
        }
    }

    @Test fun samplesNameTheProductAndAreNeverSpent() {
        assertEquals(Items.RAW_COPPER, GnomeMine.ore(ItemStack(Items.COPPER_INGOT)).product())
        assertEquals(Items.DIAMOND, GnomeMine.ore(ItemStack(Items.DEEPSLATE_DIAMOND_ORE)).product())
        assertNull(GnomeMine.ore(ItemStack(Items.STONE)))
        assertNull(GnomeMine.ore(ItemStack.EMPTY))
        val mine = mine(Items.COPPER_INGOT); val cart = cart()
        assertEquals(6, GnomeMine.work(mine, cart, 1, 1))
        assertEquals(1, mine.getItem(0).count)
        assertEquals(0, GnomeMine.work(mine(null), cart, 4, 3))
    }

    @Test fun fullCartStopsTheWorkAndOnlyTheCartFeedsHoppers() {
        val mine = mine(Items.RAW_COPPER); val cart = cart()
        repeat(40) { GnomeMine.work(mine, cart, 4, 1) }
        assertEquals(9 * 64, count(cart))
        assertEquals(0, GnomeMine.work(mine, cart, 4, 1))
        assertEquals(9, cart.getSlotsForFace(Direction.DOWN).size)
        assertTrue(cart.canTakeItemThroughFace(0, cart.getItem(0), Direction.DOWN))
        assertFalse(cart.canPlaceItem(0, ItemStack(Items.COAL)))
        assertEquals(0, mine.getSlotsForFace(Direction.DOWN).size)
    }

    @Test fun varietyBringsGnomes() {
        assertEquals(listOf(1, 1, 2, 2, 3, 4, 4), listOf(0, 3, 4, 7, 8, 12, 40).map(GnomeMine::gnomes))
    }

    @Test fun hillFitsTheDeskAndTurnsWithTheEntrance() {
        val bill = Blueprint.required(Blueprint.Project.MINE)
        assertEquals(mapOf(GnomeMine.MINE to 1, GnomeMine.ROCK to 34, GnomeMine.HOUSE to 1, GnomeMine.RAIL to 1, GnomeMine.CART to 1).mapKeys { it.key.get().asItem() }, bill)
        bind(*(bill.keys + listOf(GnomeMine.PLAN.get(), Items.PAPER, Items.INK_SAC)).toTypedArray())
        val desk = SimpleContainer(DeskMenu.SIZE); val inventory = SimpleContainer(36)
        for ((item, n) in bill) {
            assertTrue(DeskMenu.accepts(ItemStack(item)))
            assertTrue(desk.addItem(ItemStack(item, n)).isEmpty)
        }
        inventory.setItem(0, ItemStack(Items.PAPER, 4)); inventory.setItem(1, ItemStack(Items.INK_SAC))
        assertEquals("done", DeskMenu.assemble(inventory.items, desk, Blueprint.Project.MINE))
        for (dir in Direction.Plane.HORIZONTAL) {
            val front = BlockPos(5, 70, -3)
            val steps = Blueprint.steps(Blueprint.Project.MINE, front, dir)
            assertEquals(bill.values.sum(), steps.map { it.pos() }.distinct().size)
            val plaque = steps.single { it.state().`is`(GnomeMine.MINE.get()) }
            assertEquals(CoopLayout(front, dir), CoopLayout.from(plaque.pos(), plaque.state()))
            assertEquals(front.relative(dir, GnomeMine.CART_Z), steps.single { it.state().`is`(GnomeMine.CART.get()) }.pos())
            for (step in steps) if (step.state().`is`(GnomeMine.ROCK.get())) {
                val form = step.state().getValue(GnomeMine.Rock.FORM); val out = step.state().getValue(Greenhouse.INWARD)
                // Open sides face the garden and never another rock of the same terrace.
                if (form != GnomeMine.Form.CORE) assertFalse(steps.any { it.pos() == step.pos().relative(out) && it.state().`is`(GnomeMine.ROCK.get()) })
                if (form == GnomeMine.Form.CORNER) assertFalse(steps.any { it.pos() == step.pos().relative(out.clockWise) && it.state().`is`(GnomeMine.ROCK.get()) })
            }
        }
        for (p in HallLayout.parts(Blueprint.Project.MINE, Direction.NORTH)) if (p.state().`is`(GnomeMine.ROCK.get()))
            assertTrue(p.y() < GnomeMine.height(p.x().toDouble(), p.z().toDouble()))
    }

    @Test fun gnomesWalkSmoothlyAndSleepInside() {
        assertTrue(GnomeWalk.cart(0.0) >= -.001)
        assertEquals(-2.0, GnomeWalk.cart(6000.0), 1e-6)
        assertTrue(GnomeWalk.cart(13000.0) >= -.001)
        for (gnome in 0..3) {
            assertNull(GnomeWalk.pose(gnome, 100.0) { true })
            assertNull(GnomeWalk.pose(gnome, 13000.0) { true })
            assertNotNull(GnomeWalk.pose(gnome, 6000.0) { true })
            var last: GnomeWalk.Pose? = null
            for (time in 0 until 24000) {
                val pose = GnomeWalk.pose(gnome, time.toDouble()) { it.x() != 1.4 }
                if (pose != null && last != null) assertTrue(Math.hypot(pose.x() - last.x(), pose.z() - last.z()) < .12 && Math.abs(pose.y() - last.y()) < .3, "gnome $gnome at $time: $last -> $pose")
                if (pose != null) assertTrue(Math.abs(pose.x()) < 2.6 && pose.z() in -3.0..3.6)
                last = pose
            }
        }
        for (time in 600..11000 step 100) {
            val resting = (0..3).mapNotNull { GnomeWalk.pose(it, time.toDouble()) { true } }.filter { it.sway() == 0f }
            assertEquals(resting.size, resting.map { it.x() to it.z() }.distinct().size, "time $time")
        }
        // A hill boxed in by other blocks still has somewhere to stand.
        assertNotNull(GnomeWalk.pose(0, 6000.0) { false })
    }
}
