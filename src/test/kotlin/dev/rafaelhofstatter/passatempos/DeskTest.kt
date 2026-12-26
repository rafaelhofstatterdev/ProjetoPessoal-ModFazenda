package dev.rafaelhofstatter.passatempos

import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DeskTest {
    @Test
    fun blueprintRequiresMaterialsAndRoomBeforeCharging() {
        val bill = Blueprint.required()
        val registry = BuiltInRegistries.ITEM
        for (item in bill.keys + listOf(Items.PAPER, Items.INK_SAC, Greenhouse.PLAN.get())) {
            registry.getOrThrow(registry.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
        val desk = SimpleContainer(DeskMenu.SIZE)
        val inventory = SimpleContainer(36)
        assertEquals("parts", DeskMenu.assemble(inventory.items, desk))
        for ((item, amount) in bill) {
            var left = amount
            while (left > 0) {
                assertTrue(desk.addItem(ItemStack(item, minOf(64, left))).isEmpty)
                left -= 64
            }
        }
        val glass = Greenhouse.PANEL.get().asItem()
        desk.addItem(ItemStack(glass, 3))
        inventory.setItem(0, ItemStack(Items.PAPER, 4))
        assertEquals("cost", DeskMenu.assemble(inventory.items, desk))
        assertEquals(4, inventory.countItem(Items.PAPER))
        inventory.setItem(1, ItemStack(Items.INK_SAC))
        for (i in 2..35) inventory.setItem(i, ItemStack(Items.PAPER, 64))
        assertEquals("space", DeskMenu.assemble(inventory.items, desk))
        assertEquals(1, inventory.countItem(Items.INK_SAC))
        assertEquals(353, desk.countItem(glass))
        for (i in 2..35) inventory.removeItemNoUpdate(i)
        assertEquals("done", DeskMenu.assemble(inventory.items, desk))
        assertEquals(1, inventory.countItem(Greenhouse.PLAN.get()))
        for ((item, amount) in bill) assertEquals(amount, inventory.countItem(item))
        assertEquals(3, desk.countItem(glass))
        assertEquals(0, inventory.countItem(Items.PAPER))
        assertEquals(0, inventory.countItem(Items.INK_SAC))
        assertEquals("parts", DeskMenu.assemble(inventory.items, desk))
    }
}
