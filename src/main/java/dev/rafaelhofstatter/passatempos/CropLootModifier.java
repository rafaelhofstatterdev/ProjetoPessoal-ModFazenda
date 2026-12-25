package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.bus.api.EventPriority;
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

    private record Regrowth(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos,
                            net.minecraft.world.level.block.state.BlockState flower) {}
    private static final java.util.List<Regrowth> pending = new java.util.ArrayList<>();

    // Some harvesters collect loot before removing the plant. Wait for the end of that tick.
    private static void reflower(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        for (var entry : pending) {
            var level = entry.level();
            var pos = entry.pos();
            if (level.isEmptyBlock(pos) && entry.flower().canSurvive(level, pos)
                    && (!(entry.flower().getBlock() instanceof CornBlock) || level.isEmptyBlock(pos.above()))) {
                level.setBlockAndUpdate(pos, entry.flower());
                if (entry.flower().getBlock() instanceof CornBlock tall) tall.finish(level, pos);
            }
        }
        pending.clear();
    }

    public static void register(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(CropLootModifier::reflower);
        var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PassatemposKt.MOD_ID);
        modifiers.register("wheat_quality", () -> CODEC);
        modifiers.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CropLootModifier::afterHarvest);
    }

    // Loot queries can be previews. Only consume after the actual drops have been captured.
    private static void afterHarvest(BlockDropsEvent event) {
        var crop = event.getState();
        if (!crop.hasProperty(CropQuality.PROPERTY) || !((CropBlock) crop.getBlock()).isMaxAge(crop)) return;
        if (event.getBreaker() instanceof Player player && player.isCreative()) return;
        var level = event.getLevel();
        if (Garden.recurring(crop) && level instanceof net.minecraft.server.level.ServerLevel server)
            pending.add(new Regrowth(server, event.getPos().immutable(), crop.setValue(CropBlock.AGE, 4)));
        var pos = event.getPos().below();
        var soil = level.getBlockState(pos);
        if (soil.getValueOrElse(Dressing.SOIL, Dressing.NONE) != Dressing.NONE) {
            level.setBlock(pos, soil.setValue(Dressing.SOIL, Dressing.NONE), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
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
        if (state == null) {
            var source = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
            var table = context.getQueriedLootTableId().getPath();
            if (source != null && (table.equals("gameplay/chicken_lay") || table.startsWith("shearing/sheep")))
                loot.removeIf(stack -> Coop.collect(source, Livestock.grade(source, stack)));
        }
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
            var origin = context.getOptionalParameter(LootContextParams.ORIGIN);
            var soil = origin == null ? null : net.minecraft.core.BlockPos.containing(origin).below();
            var level = context.getLevel();
            var dressing = soil == null ? Dressing.NONE : Dressing.at(level, soil);
            CropQuality.harvest(state, loot, creative, dressing, () -> context.getRandom().nextInt(CropQuality.ROLL_BOUND));
        }
        return loot;
    }
}
