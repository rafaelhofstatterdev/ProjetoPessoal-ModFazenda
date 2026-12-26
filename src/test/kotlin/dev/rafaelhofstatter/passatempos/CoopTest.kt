package dev.rafaelhofstatter.passatempos

import java.util.UUID
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CoopTest {
    private fun bind(vararg items: net.minecraft.world.item.Item) = items.forEach {
        BuiltInRegistries.ITEM.getOrThrow(BuiltInRegistries.ITEM.getResourceKey(it).orElseThrow())
            .bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
    }

    @Test fun alpinePorchAndHatchFitElevenByNineInEveryDirection() {
        for (dir in Direction.Plane.HORIZONTAL) {
            val site = CoopLayout(BlockPos.ZERO,dir)
            val parts = CoopLayout.parts(dir)
            val at = parts.associateBy { site.at(it.x(),it.y(),it.z()) }
            assertEquals(parts.size,at.size)
            assertTrue(parts.all { it.x() in -6..6 && it.z() in -1..12 })
            assertTrue(at.getValue(site.control()).state().`is`(SeedShop.COOP.get()))
            assertTrue(at.getValue(site.feeder()).state().`is`(SeedShop.FEED.get()))
            assertTrue(at.getValue(site.basket()).state().`is`(SeedShop.EGGS.get()))
            assertEquals(6,(0..5).map { site.nest(it) }.distinct().size)
            for (i in 0..5) assertTrue(at.getValue(site.nest(i)).state().`is`(SeedShop.NEST.get()))
            assertTrue(at.getValue(site.at(0,0,6)).state().getValue(SlidingDoor.RIGHT))
            assertTrue(at.getValue(site.at(0,1,0)).state().getValue(SlidingDoor.TOP))
            assertEquals(site,CoopLayout.from(site.control(),at.getValue(site.control()).state()))
            assertEquals(parts.size-1,CoopStorage.order(dir).size)
        }
        assertEquals(CoopLayout.parts(Direction.NORTH).size,CoopLayout.bill().values.sum())
        assertEquals(listOf(186,109,3,1,16,1,6,1,1),CoopLayout.bill().values.toList())
        assertEquals(6,CoopLayout.bill()[SeedShop.NEST.get().asItem()])
    }

    @Test fun coopDeskReturnsExactlyTheSevenListedMaterials() {
        val bill = Blueprint.required(true)
        bind(*bill.keys.toTypedArray(), Items.PAPER, Items.INK_SAC, SeedShop.COOP_PLAN.get())
        val desk = net.minecraft.world.SimpleContainer(DeskMenu.SIZE)
        val inventory = net.minecraft.world.SimpleContainer(36)
        inventory.setItem(0, ItemStack(Items.PAPER, 4))
        inventory.setItem(1, ItemStack(Items.INK_SAC))
        for ((item, count) in bill) {
            assertTrue(DeskMenu.accepts(ItemStack(item)))
            for (offset in 0 until count step 64)
                assertTrue(desk.addItem(ItemStack(item, minOf(64, count-offset))).isEmpty)
        }
        assertEquals("done", DeskMenu.assemble(inventory.items, desk, true))
        assertTrue(desk.isEmpty)
        assertEquals(1, inventory.countItem(SeedShop.COOP_PLAN.get()))
        for ((item, count) in bill) assertEquals(count, inventory.countItem(item))
    }

    @Test fun registrationIsLimitedToMembersAndFreeNests() {
        val owner = FarmRegistry.Person(UUID.randomUUID(),"Lua")
        val friend = FarmRegistry.Person(UUID.randomUUID(),"Sol")
        val farms = FarmRegistry(emptyList())
        farms.apply(owner,FarmRegistry.Action.CREATE,null,null,"Lua",0)
        val farm = farms.current(owner.id())!!.id()
        farms.apply(owner,FarmRegistry.Action.INVITE,farm,friend,"",0)
        farms.apply(friend,FarmRegistry.Action.ACCEPT,farm,null,"",0)
        fun roost(hen: UUID, keeper: FarmRegistry.Person, slot: Int) =
            FarmRegistry.Roost(hen,keeper,farm,"minecraft:overworld",BlockPos.ZERO,slot)
        val hen = UUID.randomUUID()
        assertTrue(farms.assign(roost(hen,friend,0)))
        assertFalse(farms.assign(roost(hen,friend,1)))
        assertFalse(farms.assign(roost(UUID.randomUUID(),owner,0)))
        assertFalse(farms.assign(roost(UUID.randomUUID(),FarmRegistry.Person(UUID.randomUUID(),"Rio"),2)))
        farms.apply(owner,FarmRegistry.Action.REMOVE,farm,friend,"",0)
        assertNull(farms.home(hen))
    }

    @Test fun feederSpendsGraySeedsFirstAndBasketKeepsQualities() {
        bind(Items.WHEAT_SEEDS,Items.EGG,Items.STONE)
        val feeder = CoopStorage(BlockPos.ZERO,SeedShop.FEED.get().defaultBlockState())
        fun quality(stack: ItemStack, value: SeedQuality) = stack.apply { set(Passatempos.seedQuality.get(),value) }
        feeder.setItem(0,quality(ItemStack(Items.WHEAT_SEEDS,3),SeedQuality.PURPLE))
        feeder.setItem(4,ItemStack(Items.WHEAT_SEEDS,2))
        assertEquals(4,feeder.seed())
        assertFalse(feeder.canPlaceItem(1,ItemStack(Items.STONE)))
        val basket = CoopStorage(BlockPos.ZERO,SeedShop.EGGS.get().defaultBlockState())
        assertFalse(basket.canPlaceItemThroughFace(0,ItemStack(Items.EGG),Direction.UP))
        assertTrue(basket.canTakeItemThroughFace(0,ItemStack(Items.EGG),Direction.DOWN))
        assertTrue(basket.deposit(ItemStack(Items.EGG)))
        assertTrue(basket.deposit(quality(ItemStack(Items.EGG),SeedQuality.YELLOW)))
        assertTrue(basket.deposit(ItemStack(Items.EGG)))
        assertEquals(2,basket.getItem(0).count)
        assertEquals(1,basket.getItem(1).count)
        for (i in 0..8) basket.setItem(i,ItemStack(Items.EGG,ItemStack(Items.EGG).maxStackSize))
        assertFalse(basket.deposit(ItemStack(Items.EGG)))
    }
}
