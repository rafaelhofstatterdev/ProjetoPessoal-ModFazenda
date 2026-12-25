package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class CompostBin extends Block {
    private static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PassatemposKt.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PassatemposKt.MOD_ID);
    public static final DeferredBlock<CompostBin> BIN = BLOCKS.registerBlock("compost_bin", CompostBin::new);
    public static final DeferredItem<Fertilizer> GROWTH = fertilizer(Dressing.GROWTH);
    public static final DeferredItem<Fertilizer> YIELD = fertilizer(Dressing.YIELD);
    public static final DeferredItem<Fertilizer> EVOLUTION = fertilizer(Dressing.EVOLUTION);

    private static DeferredItem<Fertilizer> fertilizer(Dressing kind) {
        return ITEMS.registerItem(kind.getSerializedName() + "_fertilizer", p -> new Fertilizer(p, kind));
    }

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(BIN);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    CompostBin(Properties properties) { super(properties.strength(2).sound(SoundType.WOOD)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL);
    }

    static boolean accepts(ItemStack stack) {
        if (Livestock.product(stack.getItem())) return false;
        return stack.is(Items.POISONOUS_POTATO) || (SalesBoxEntity.price(stack) > 0 &&
            (!SeedShop.seeds().contains(stack.getItem()) || SeedBag.quality(stack) == 0));
    }

    private static Item result(ItemStack stack) {
        if (stack.is(Items.BONE_MEAL)) return GROWTH.get();
        if (stack.is(Items.SUGAR)) return YIELD.get();
        if (stack.is(Items.AMETHYST_SHARD)) return EVOLUTION.get();
        return null;
    }

    private static void hint(Player player, int fill) {
        player.sendOverlayMessage(Component.translatable(fill == 4 ? "compost.passatempos.ready" : "compost.passatempos.fill", fill));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!level.isClientSide()) hint(player, state.getValue(FILL));
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int fill = state.getValue(FILL);
        Item output = result(stack);
        if (fill == 4 ? output == null : !accepts(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            int next = fill == 4 ? 0 : fill + 1;
            level.setBlockAndUpdate(pos, state.setValue(FILL, next));
            stack.consume(1, player);
            if (fill == 4) player.getInventory().placeItemBackInInventory(new ItemStack(output, 4));
            else hint(player, next);
        }
        return InteractionResult.SUCCESS;
    }
}
