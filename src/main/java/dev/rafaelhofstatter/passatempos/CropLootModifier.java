package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class CropLootModifier extends LootModifier {
    private static final MapCodec<CropLootModifier> CODEC =
        RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, CropLootModifier::new));

    public static void register(IEventBus bus) {
        var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PassatemposKt.MOD_ID);
        modifiers.register("wheat_quality", () -> CODEC);
        modifiers.register(bus);
    }

    private CropLootModifier(LootItemCondition[] conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    public MapCodec<CropLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        var state = context.getOptionalParameter(LootContextParams.BLOCK_STATE);
        if (state == null) return loot;
        var breaker = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
        boolean creative = breaker instanceof Player player && player.isCreative();
        if (state.getBlock() == Blocks.SHORT_GRASS || state.getBlock() == Blocks.TALL_GRASS) {
            var tool = context.getOptionalParameter(LootContextParams.TOOL);
            if (!creative && (tool == null || !tool.is(Items.SHEARS))) {
                var seeds = Passatempos.Companion;
                switch (context.getRandom().nextInt(16)) {
                    case 0 -> loot.add(new ItemStack(seeds.getCarrotSeeds().get()));
                    case 1 -> loot.add(new ItemStack(seeds.getPotatoSeeds().get()));
                }
            }
        } else if (state.hasProperty(CropQuality.PROPERTY)) {
            CropQuality.harvest(state, loot, creative, () -> context.getRandom().nextInt(CropQuality.ROLL_BOUND));
        }
        return loot;
    }
}
