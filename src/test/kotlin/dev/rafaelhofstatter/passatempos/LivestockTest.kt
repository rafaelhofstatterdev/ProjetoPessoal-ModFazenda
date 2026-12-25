package dev.rafaelhofstatter.passatempos

import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.*
import java.util.UUID
import org.junit.jupiter.api.Test

class LivestockTest {
    @Test fun dailyCareAndMilestones() {
        var bond = Livestock.Bond.NONE
        for (day in 1L..41L) {
            bond = bond.care(day,false).care(day,true)
            assertEquals(bond,bond.care(day,true).care(day,false))
            assertEquals(minOf(1000,day.toInt()*25),bond.points())
            assertEquals(when {
                day < 16 -> SeedQuality.GRAY
                day < 32 -> SeedQuality.YELLOW
                else -> SeedQuality.PURPLE
            },bond.quality())
        }
        assertEquals(1000,bond.care(100,false).points())
    }

    @Test fun personalBondSurvivesJoiningFarm() {
        val player = FarmRegistry.Person(UUID.randomUUID(),"Lua")
        val farms = FarmRegistry(emptyList())
        val personal = Livestock.Bond.NONE.bind(player.id(),farms)
        farms.apply(player,FarmRegistry.Action.CREATE,null,null,"Lua",0)
        assertEquals(personal,personal.bind(player.id(),farms))
        // First care stays personal even for farm members; sharing needs a coop registration.
        val member = Livestock.Bond.NONE.bind(player.id(),farms)
        assertFalse(member.farm())
        assertTrue(member.allows(player.id(),farms))
        assertFalse(member.allows(UUID.randomUUID(),farms))
    }

    @Test fun separateLotsAndReturnMilkBuckets() {
        val items = BuiltInRegistries.ITEM
        for (item in listOf(Items.EGG,Items.MILK_BUCKET,Items.BUCKET,Items.EMERALD)) {
            items.getOrThrow(items.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
        val box = SalesBoxEntity(BlockPos.ZERO,SeedShop.BOX.get().defaultBlockState())
        box.setItem(0,ItemStack(Items.EGG,9))
        box.setItem(1,ItemStack(Items.EGG,5).apply { set(Passatempos.seedQuality.get(),SeedQuality.YELLOW) })
        for (i in 2..3) box.setItem(i,ItemStack(Items.MILK_BUCKET).apply { set(Passatempos.seedQuality.get(),SeedQuality.PURPLE) })
        box.sell()
        assertEquals(9,box.getItem(0).count)
        assertTrue(box.getItem(1).isEmpty)
        for (i in 2..3) assertEquals(Items.BUCKET,box.getItem(i).item)
        assertEquals(2,box.getItem(SalesBoxEntity.PAY).count)
    }
}
