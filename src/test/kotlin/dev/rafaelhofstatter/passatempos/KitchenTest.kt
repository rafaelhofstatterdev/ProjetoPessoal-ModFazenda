package dev.rafaelhofstatter.passatempos

import net.minecraft.world.level.block.state.properties.BlockStateProperties
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class KitchenTest {
    @Test fun allDishesCanBePreparedInReverseOrder() {
        assertEquals(10, Kitchen.MENU.size)
        for (dish in Kitchen.MENU) {
            val ingredients = dish.ingredients().reversed()
            assertTrue(ingredients.size in 1..4)
            for (size in 1 until ingredients.size) {
                assertNotNull(Kitchen.match(ingredients.take(size), false))
                assertNull(Kitchen.match(ingredients.take(size), true))
            }
            assertSame(dish, Kitchen.match(ingredients, true))
            assertNull(Kitchen.match(ingredients + "egg", false))
        }
    }

    @Test fun counterTimingAndStoveSounds() {
        assertEquals(20, Kitchen.CUT_TICKS)
        val registry = net.minecraft.core.registries.BuiltInRegistries.ITEM
        for (dish in Kitchen.MENU) {
            registry.getOrThrow(registry.getResourceKey(dish.prep().get()).orElseThrow())
                .bindComponents(net.minecraft.core.component.DataComponents.COMMON_ITEM_COMPONENTS)
        }
        val simmer = Kitchen.MENU.filter { Kitchen.boils(net.minecraft.world.item.ItemStack(it.prep().get())) }
        assertEquals(setOf("garden_soup", "rice_beans", "cabbage_soup"), simmer.map { it.food().id.path }.toSet())
    }

    @Test fun eggplantAndCabbageHaveDishes() {
        val used = Kitchen.MENU.flatMap { it.ingredients() }
        for (crop in listOf("eggplant", "cabbage")) assertTrue(crop in used)
        // Both start like other recipes and are told apart by the last ingredient.
        assertEquals("garden_soup", Kitchen.match(listOf("carrot", "potato", "tomato"), true).food().id.path)
        assertEquals("cabbage_soup", Kitchen.match(listOf("carrot", "potato", "onion", "cabbage"), true).food().id.path)
        assertTrue(Kitchen.MENU.first { it.food().id.path == "cabbage_soup" }.food().get() in Orders.dishes(3))
    }

    @Test fun omeletNeedsTwoEggsAndStoveStartsCold() {
        assertNotNull(Kitchen.match(listOf("egg","onion","egg"), true))
        assertNull(Kitchen.match(listOf("egg","onion"), true))
        assertNull(Kitchen.match(listOf("egg","egg","egg"), false))
        assertFalse(Rural.STOVE.get().defaultBlockState().getValue(BlockStateProperties.LIT))
    }
}
