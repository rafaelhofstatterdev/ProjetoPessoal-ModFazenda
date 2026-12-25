package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.EmptyBlockGetter
import net.minecraft.core.RegistryAccess
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@org.junit.jupiter.api.TestInstance(org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS)
class SeedQualityTest {
    @org.junit.jupiter.api.BeforeAll
    fun prepareItems() {
        val items = BuiltInRegistries.ITEM
        for (item in Passatempos.seeds + Garden.CROPS.map { it.produce().get() } + listOf(Items.WHEAT, Items.POTATO, Items.CARROT, Items.BEETROOT, Items.POISONOUS_POTATO, Items.PUMPKIN, Items.EMERALD, Garden.ROASTED.get(), Garden.SALAD.get())) {
            items.getOrThrow(items.getResourceKey(item).orElseThrow()).bindComponents(DataComponents.COMMON_ITEM_COMPONENTS)
        }
    }

    @Test
    fun newCropsParticipateInTradeAndReflower() {
        assertEquals(21, SeedShop.seeds().distinct().size)
        val recurring = mutableSetOf<String>()
        for (crop in Garden.CROPS) {
            assertEquals(16, SalesBoxEntity.price(ItemStack(crop.produce().get())))
            assertTrue(CompostBin.accepts(ItemStack(crop.seed().get())))
            assertTrue(CompostBin.accepts(ItemStack(crop.produce().get())))
            val plant = crop.crop().get()
            assertTrue(!Garden.recurring(plant.getStateForAge(6)))
            if (Garden.recurring(plant.getStateForAge(7))) recurring.add(plant.descriptionId)
        }
        assertEquals(setOf("block.passatempos.cucumber_crop", "block.passatempos.eggplant_crop",
            "block.passatempos.strawberry_crop", "block.passatempos.hops_crop",
            "block.passatempos.cane_crop", "block.passatempos.coffee_crop"), recurring)
        assertEquals(16, SalesBoxEntity.price(ItemStack(Items.PUMPKIN)))
        assertTrue(CompostBin.accepts(ItemStack(Items.PUMPKIN_SEEDS)))
    }

    @Test
    fun growthAttemptsRespectQualityAndSoilPosition() {
        val soil = Blocks.FARMLAND.defaultBlockState().setValue(Dressing.SOIL, Dressing.GROWTH)
        val level = object : BlockGetter by EmptyBlockGetter.INSTANCE {
            override fun getBlockState(pos: BlockPos) =
                if (pos == BlockPos.ZERO) soil else Blocks.AIR.defaultBlockState()
        }
        val random = RandomSource.create(42L)
        val crop = BlockPos.ZERO.above()
        for (quality in SeedQuality.entries) {
            val base = quality.multiplier
            val total = (1..10000).sumOf { Dressing.growth(base, level, crop, random) }
            assertEquals(base * 1.5, total / 10000.0, 0.025)
            assertEquals(base, Dressing.growth(base, level, crop.east(), random))
        }
    }

    @Test
    fun fertilizerSurvivesSavingAndWatering() {
        val soil = Blocks.FARMLAND.defaultBlockState()
        assertEquals(Dressing.NONE, soil.getValue(Dressing.SOIL))
        for (kind in Dressing.entries) {
            val saved = BlockState.CODEC.encodeStart(JsonOps.INSTANCE, soil.setValue(Dressing.SOIL, kind)).orThrow
            val loaded = BlockState.CODEC.parse(JsonOps.INSTANCE, saved).orThrow
            assertEquals(kind, Irrigation.hydrate(loaded).getValue(Dressing.SOIL))
        }
    }

    @Test
    fun yieldBonusRoundsFairlyAndOnlyMultipliesFood() {
        for (quality in SeedQuality.entries) {
            val wheat = (Blocks.WHEAT as CropBlock).getStateForAge(7).setValue(CropQuality.PROPERTY, quality)
            val total = listOf(99, 100).sumOf { ticket ->
                val drops = mutableListOf(ItemStack(Items.WHEAT), ItemStack(Items.WHEAT_SEEDS, 3))
                CropQuality.harvest(wheat, drops, false, Dressing.YIELD) { ticket }
                assertEquals(3, drops[1].count)
                drops.first().count
            }
            assertEquals(quality.multiplier * 3, total)
        }
    }

    @Test
    fun evolutionDoublesTicketsAndCompostingProtectsRareSeeds() {
        for (quality in SeedQuality.entries) {
            val wheat = (Blocks.WHEAT as CropBlock).getStateForAge(7).setValue(CropQuality.PROPERTY, quality)
            var ticket = 0
            val drops = mutableListOf(ItemStack(Items.WHEAT_SEEDS, 32))
            CropQuality.harvest(wheat, drops, false, Dressing.EVOLUTION) { ticket++ }
            assertEquals(32 - quality.upgradeTickets * 2, drops.first().count)
            assertEquals(quality == SeedQuality.GRAY, CompostBin.accepts(drops.first()))
            assertEquals(32, drops.sumOf { it.count })
        }
    }

    @Test
    fun salesKeepQualitiesSeparateAndWaitForPaymentSpace() {
        val box = SalesBoxEntity(net.minecraft.core.BlockPos.ZERO, SeedShop.BOX.get().defaultBlockState())
        fun seed(count: Int, quality: SeedQuality) = ItemStack(Items.WHEAT_SEEDS, count).apply {
            set(Passatempos.seedQuality.get(), quality)
        }
        box.setItem(0, seed(31, SeedQuality.GRAY))
        box.setItem(1, seed(7, SeedQuality.YELLOW))
        box.setItem(2, seed(1, SeedQuality.PURPLE))
        box.sell()
        assertTrue(box.getItem(27).isEmpty)
        box.setItem(27, ItemStack(Items.EMERALD, 63))
        SeedQuality.entries.forEachIndexed { i, quality -> box.setItem(i + 3, seed(1, quality)) }
        box.sell()
        assertEquals(64, box.getItem(27).count)
        assertEquals(7, box.getItem(1).count)
        box.removeItem(27, 64)
        box.sell()
        assertEquals(2, box.getItem(27).count)
        assertTrue((0..5).all { box.getItem(it).isEmpty })
        assertEquals(0, SalesBoxEntity.price(ItemStack(Items.POISONOUS_POTATO)))
        assertEquals(2, SalesBoxEntity.price(ItemStack(Garden.SALAD.get())))
        assertEquals(8, SalesBoxEntity.price(ItemStack(Garden.ROASTED.get())))
    }

    @Test
    fun onlySeedsInheritQualityAfterWorldReload() {
        val wheat = Blocks.WHEAT.defaultBlockState()
        assertEquals(SeedQuality.GRAY, wheat.getValue(CropQuality.PROPERTY))
        assertTrue(!Blocks.TORCHFLOWER_CROP.defaultBlockState().hasProperty(CropQuality.PROPERTY))
        for (quality in SeedQuality.entries) {
            val component = Passatempos.seedQuality.get()
            val seed = ItemStack(Items.WHEAT_SEEDS)
            if (quality != SeedQuality.GRAY) seed.set(component, quality)
            val planted = CropQuality.plant(wheat, seed)
            val saved = BlockState.CODEC.encodeStart(JsonOps.INSTANCE, planted).orThrow
            val loaded = BlockState.CODEC.parse(JsonOps.INSTANCE, saved).orThrow
            assertEquals(quality, loaded.getValue(CropQuality.PROPERTY))
            for (age in 0..7) {
                val crop = loaded.setValue(CropBlock.AGE, age)
                val seeds = ItemStack(Items.WHEAT_SEEDS, 3)
                val grain = ItemStack(Items.WHEAT)
                CropQuality.harvest(crop, mutableListOf(seeds, grain), false) { 99 }
                assertEquals(3, seeds.count)
                assertTrue(ItemStack.isSameItemSameComponents(seed, seeds))
                assertTrue(ItemStack.isSameItemSameComponents(ItemStack(Items.WHEAT), grain))
            }
        }
    }

    @Test
    fun seedStacksKeepTheirQualityAcrossSaveAndLoad() {
        // The headless test loader stops before the normal world data reload.
        val registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        val ops = registries.createSerializationContext(JsonOps.INSTANCE)
        val stacks = SeedQuality.entries.map { quality ->
            ItemStack(Items.WHEAT_SEEDS, 8).apply {
                if (quality != SeedQuality.GRAY) set(Passatempos.seedQuality.get(), quality)
            }
        }

        for (stack in stacks) {
            val saved = ItemStack.CODEC.encodeStart(ops, stack).orThrow
            val loaded = ItemStack.CODEC.parse(ops, saved).orThrow
            assertEquals(8, loaded.count)
            assertTrue(ItemStack.isSameItemSameComponents(stack, loaded))
            assertEquals(1, stacks.count { ItemStack.isSameItemSameComponents(it, loaded) })
        }
    }

    @Test
    fun oneRollPerSeedWithExactThresholdsAndNoDoublePromotion() {
        val component = Passatempos.seedQuality.get()
        for ((quality, expected) in listOf(SeedQuality.GRAY to 10, SeedQuality.YELLOW to 1)) {
            val state = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7)
                .setValue(CropQuality.PROPERTY, quality)
            val grain = ItemStack(Items.WHEAT)
            val drops = mutableListOf(ItemStack(Items.WHEAT_SEEDS, 1), grain,
                ItemStack(Items.WHEAT_SEEDS, 50), ItemStack(Items.WHEAT_SEEDS, 49),
                ItemStack(Items.WHEAT_SEEDS, 50), ItemStack(Items.WHEAT_SEEDS, 50))
            var rolls = 0
            CropQuality.harvest(state, drops, false) { rolls++ }
            assertEquals(200, rolls)
            assertTrue(drops.none { it.isEmpty })
            assertTrue(ItemStack.isSameItemSameComponents(ItemStack(Items.WHEAT), grain))
            val totals = drops.filter { it.item == Items.WHEAT_SEEDS }
                .groupBy { it.get(component) ?: SeedQuality.GRAY }
                .mapValues { (_, stacks) -> stacks.sumOf { it.count } }
            assertEquals(mapOf(quality to 200 - expected, SeedQuality.entries[quality.ordinal + 1] to expected), totals)
        }
    }

    @Test
    fun onlyMatureNonCreativeWheatGetsExtraGrain() {
        assertEquals(200, CropQuality.ROLL_BOUND)
        for ((quality, multiplier) in SeedQuality.entries.zip(listOf(1, 2, 5))) {
            for (age in 0..7) for (creative in listOf(false, true)) {
                val crop = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age)
                    .setValue(CropQuality.PROPERTY, quality)
                val drops = mutableListOf(ItemStack(Items.WHEAT, 20), ItemStack(Items.WHEAT_SEEDS, 4))
                CropQuality.harvest(crop, drops, creative) { 199 }
                val grain = drops.filter { it.item == Items.WHEAT }
                assertEquals(20 * (if (age == 7 && !creative) multiplier else 1), grain.sumOf { it.count })
                assertTrue(grain.all { it.count <= it.maxStackSize && !it.has(Passatempos.seedQuality.get()) })
                assertEquals(4, drops.filter { it.item == Items.WHEAT_SEEDS }.sumOf { it.count })
            }
        }
    }

    @Test
    fun noRollForCreativeImmatureOrPurpleCrops() {
        for (quality in SeedQuality.entries) {
            for (age in 0..7) {
                val state = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age)
                    .setValue(CropQuality.PROPERTY, quality)
                for (creative in listOf(false, true)) {
                    if (age == 7 && quality != SeedQuality.PURPLE && !creative) continue
                    val seeds = ItemStack(Items.WHEAT_SEEDS, 4)
                    CropQuality.harvest(state, mutableListOf(seeds), creative) { error("Unexpected roll") }
                    assertEquals(quality, seeds.get(Passatempos.seedQuality.get()) ?: SeedQuality.GRAY)
                    assertEquals(4, seeds.count)
                }
            }
        }
    }

    @Test
    fun vegetablesSeparateFoodFromSeedsAndPreserveQuality() {
        val component = Passatempos.seedQuality.get()
        val ops = JsonOps.INSTANCE
        for ((block, food) in listOf(Blocks.CARROTS to Items.CARROT, Blocks.POTATOES to Items.POTATO,
            Blocks.BEETROOTS to Items.BEETROOT, Garden.PUMPKIN.get() to Items.PUMPKIN) + Garden.CROPS.map { it.crop().get() to it.produce().get() }) {
            val crop = block as CropBlock
            val seed = CropQuality.seedFor(block.defaultBlockState())
            val root = food == Items.CARROT || food == Items.POTATO
            for (quality in SeedQuality.entries) {
                val stack = ItemStack(seed)
                if (quality != SeedQuality.GRAY) stack.set(component, quality)
                val planted = CropQuality.plant(block.defaultBlockState(), stack)
                val saved = BlockState.CODEC.encodeStart(ops, planted).orThrow
                val loaded = BlockState.CODEC.parse(ops, saved).orThrow
                assertEquals(quality, loaded.getValue(CropQuality.PROPERTY))
                val early = mutableListOf(ItemStack(if (root) food else seed))
                CropQuality.harvest(loaded, early, false) { error("Immature crop") }
                assertTrue(ItemStack.isSameItemSameComponents(stack, early.single()))

                val mature = crop.getStateForAge(crop.maxAge).setValue(CropQuality.PROPERTY, quality)
                val drops = mutableListOf(ItemStack(food))
                if (food == Items.POTATO) drops.add(ItemStack(Items.POISONOUS_POTATO))
                drops.add(ItemStack(if (root) food else seed, 3))
                var rolls = 0
                CropQuality.harvest(mature, drops, false) { if (rolls++ == 0) 0 else 199 }
                val seeds = drops.filter { it.item == seed }
                assertEquals(3, seeds.sumOf { it.count })
                assertEquals(if (quality == SeedQuality.PURPLE) 0 else 3, rolls)
                assertEquals(if (rolls == 0) 3 else 2, seeds.single {
                    ItemStack.isSameItemSameComponents(it, stack)
                }.count)
                if (rolls > 0) assertEquals(1, seeds.single {
                    it.get(component) == SeedQuality.entries[quality.ordinal + 1]
                }.count)
                assertEquals((if (root) 4 else 1) * quality.multiplier,
                    drops.filter { it.item == food }.sumOf { it.count })
                assertTrue(drops.filter { it.item != seed }.none { it.has(component) })
                if (food == Items.POTATO) assertEquals(1, drops.single { it.item == Items.POISONOUS_POTATO }.count)
                assertEquals(2, CropOverlay.details(mature).size)
            }
        }
    }
}
