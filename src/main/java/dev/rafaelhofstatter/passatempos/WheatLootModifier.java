package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class WheatLootModifier extends LootModifier {
    private static final MapCodec<WheatLootModifier> CODEC =
        RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, WheatLootModifier::new));

    public static void register(IEventBus bus) {
        var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PassatemposKt.MOD_ID);
        modifiers.register("wheat_quality", () -> CODEC);
        modifiers.register(bus);
    }

    private WheatLootModifier(LootItemCondition[] conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    public MapCodec<WheatLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        var state = context.getOptionalParameter(LootContextParams.BLOCK_STATE);
        if (state != null && state.hasProperty(WheatQuality.PROPERTY)) {
            var breaker = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
            boolean creative = breaker instanceof Player player && player.isCreative();
            WheatQuality.harvest(state, loot, creative, () -> context.getRandom().nextInt(WheatQuality.ROLL_BOUND));
        }
        return loot;
    }
}
