package dev.rafaelhofstatter.passatempos;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class Rural {
    private static final String ID = PassatemposKt.MOD_ID;
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final IntegerProperty HAT = IntegerProperty.create("hat", 0, 2);
    static final DeferredBlock<Display> SIGN = BLOCKS.registerBlock("crop_sign", p -> new Display(p, false));
    static final DeferredBlock<Display> CRATE = BLOCKS.registerBlock("produce_crate", p -> new Display(p, true));
    static final DeferredBlock<Scarecrow> CROW = BLOCKS.registerBlock("scarecrow", Scarecrow::new);
    static final DeferredBlock<FenceBlock> FENCE = BLOCKS.registerBlock("farm_fence", p -> new FenceBlock(wood(p)));
    static final DeferredBlock<Block> PATH = BLOCKS.registerBlock("farm_path", p -> new Block(wood(p)) {
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0,0,0,16,15,16);
        }
    });
    static final DeferredBlock<Kitchen> PREP = BLOCKS.registerBlock("prep_counter", Kitchen::new);
    static final DeferredBlock<Kitchen.Stove> STOVE = BLOCKS.registerBlock("farm_stove", Kitchen.Stove::new);
    static final DeferredBlock<Bench> BENCH = BLOCKS.registerBlock("farm_bench", Bench::new);
    static final DeferredBlock<FarmBarrel> BARREL = BLOCKS.registerBlock("farm_barrel", FarmBarrel::new);
    static final DeferredBlock<Display> CART = BLOCKS.registerBlock("farm_cart", p -> new Display(p, true));
    static final DeferredBlock<Linen.Table> TABLE = BLOCKS.registerBlock("farm_table", Linen.Table::new);
    static final DeferredBlock<Linen.Curtain> CURTAIN = BLOCKS.registerBlock("cotton_curtain", Linen.Curtain::new);
    static final DeferredBlock<Linen.Cushion> CUSHION = BLOCKS.registerBlock("cotton_cushion", Linen.Cushion::new);
    static final DeferredBlock<BeerBarrel> BREWERY = BLOCKS.registerBlock("beer_barrel", BeerBarrel::new);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredHolder<EntityType<?>, EntityType<Bench.Seat>> SEAT = ENTITIES.register("bench_seat", id ->
        EntityType.Builder.<Bench.Seat>of(Bench.Seat::new, MobCategory.MISC).sized(.1f,.1f).noSummon()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FarmBarrel.Storage>> BARREL_TYPE =
        TYPES.register("farm_barrel", () -> new BlockEntityType<>(FarmBarrel.Storage::new, BARREL.get()));
    public static final List<DeferredBlock<? extends Block>> ALL = List.of(SIGN, CRATE, CROW, FENCE, PATH, BENCH, BARREL, TABLE, CART, PREP, STOVE, BREWERY, CURTAIN, CUSHION);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BeerBarrel.Brew>> BREW_TYPE =
        TYPES.register("beer_barrel", () -> new BlockEntityType<>(BeerBarrel.Brew::new, BREWERY.get()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Sample>> TYPE =
        TYPES.register("farm_display", () -> new BlockEntityType<>(Sample::new, SIGN.get(), CRATE.get(), TABLE.get(), CART.get(), PREP.get(), STOVE.get()));

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties p) {
        return p.strength(1.5f).sound(SoundType.WOOD).noOcclusion();
    }

    public static void register(IEventBus bus) {
        Kitchen.registerDishes();
        Linen.init();
        Supply.init();
        Prize.init();
        GnomeMine.init();
        GnomeGift.init();
        GnomeDinner.init();
        MarketTrader.init(bus);
        MarketTrader.GOODS.forEach(ITEMS::registerSimpleBlockItem);
        ITEMS.registerSimpleBlockItem(GnomeDinner.TABLE);
        bus.addListener(GnomeGift::network);
        GnomeGift.KEEPSAKES.forEach(ITEMS::registerSimpleBlockItem);
        GnomeMine.ALL.forEach(ITEMS::registerSimpleBlockItem);
        Prize.ALL.forEach(ITEMS::registerSimpleBlockItem);
        ALL.forEach(ITEMS::registerSimpleBlockItem);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        ENTITIES.register(bus);
    }

    static Item crop(Item item, boolean seeds) {
        if (seeds) {
            if (item == Items.WHEAT_SEEDS) return Items.WHEAT;
            if (item == Items.BEETROOT_SEEDS) return Items.BEETROOT;
            if (item == Items.PUMPKIN_SEEDS) return Items.PUMPKIN;
            if (item == Passatempos.Companion.getCarrotSeeds().get()) return Items.CARROT;
            if (item == Passatempos.Companion.getPotatoSeeds().get()) return Items.POTATO;
        }
        if (item == Items.WHEAT || item == Items.BEETROOT || item == Items.CARROT ||
            item == Items.POTATO || item == Items.PUMPKIN) return item;
        for (var crop : Garden.CROPS)
            if (item == crop.produce().get() || seeds && item == crop.seed().get()) return crop.produce().get();
        return null;
    }

    static class Facing extends Block {
        Facing(Properties p) { super(wood(p)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
        }
    }

    static final class Scarecrow extends Facing {
        Scarecrow(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(HAT);
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            return Block.box(4,0,4,12,16,12);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!l.isClientSide()) l.setBlockAndUpdate(pos, s.cycle(HAT));
            return InteractionResult.SUCCESS;
        }
    }

    static class Display extends Facing implements EntityBlock {
        final boolean storesItem;
        Display(Properties p, boolean storesItem) { super(p); this.storesItem = storesItem; }
        @Override public Sample newBlockEntity(BlockPos pos, BlockState state) { return new Sample(pos, state); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            if (s.is(TABLE.get())) return Block.box(0,0,0,16,13,16);
            if (s.is(CART.get())) return Block.box(0,0,0,16,12,16);
            if (storesItem) return Block.box(0,0,0,16,10,16);
            return s.getValue(HORIZONTAL_FACING).getAxis() == Direction.Axis.Z
                ? Block.box(1,0,5,15,16,10) : Block.box(5,0,1,10,16,15);
        }
        int slot(BlockPos pos, BlockHitResult hit) {
            if (this != TABLE.get()) return 0;
            var point = hit.getLocation();
            return (point.x - pos.getX() >= .5 ? 1 : 0) + (point.z - pos.getZ() >= .5 ? 2 : 0);
        }
        private static boolean serving(ItemStack stack) {
            var consumable = stack.get(DataComponents.CONSUMABLE);
            return stack.has(DataComponents.FOOD) || consumable != null && consumable.animation() == ItemUseAnimation.DRINK;
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            int index = slot(pos, hit);
            if (level.getBlockEntity(pos) instanceof Sample sample && GnomeDinner.collect(player, sample, index)) return InteractionResult.SUCCESS;
            Item product = this == TABLE.get() ? (serving(stack) ? stack.getItem() : null) : crop(stack.getItem(), !storesItem);
            if (product == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Sample sample) {
                if (storesItem && !sample.items.get(index).isEmpty()) return InteractionResult.CONSUME;
                sample.set(index, storesItem ? stack.copyWithCount(1) : new ItemStack(product));
                if (storesItem) stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            int index = slot(pos, hit);
            if (level.getBlockEntity(pos) instanceof Sample sample && GnomeDinner.collect(player, sample, index)) return InteractionResult.SUCCESS;
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Sample sample && !sample.items.get(index).isEmpty()) {
                ItemStack item = sample.items.get(index);
                sample.set(index, ItemStack.EMPTY);
                if (storesItem) player.getInventory().placeItemBackInInventory(item);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static final class Sample extends BlockEntity {
        final NonNullList<ItemStack> items;
        long cutUntil;
        java.util.UUID cook;
        Sample(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
            items = NonNullList.withSize((state.is(TABLE.get()) || state.is(PREP.get())) ? 4 : 1, ItemStack.EMPTY);
        }

        void set(int index, ItemStack value) {
            items.set(index, value);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            cutUntil = input.getLongOr("cutUntil", 0);
            cook = input.read("cook", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            items.clear();
            if (items.size() == 1) items.set(0, input.read("sample", ItemStack.CODEC).orElse(ItemStack.EMPTY));
            else ContainerHelper.loadAllItems(input, items);
        }
        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            if (cutUntil != 0) output.putLong("cutUntil", cutUntil);
            if (cook != null) output.store("cook", net.minecraft.core.UUIDUtil.CODEC, cook);
            if (items.size() > 1) ContainerHelper.saveAllItems(output, items, true);
            else if (!items.getFirst().isEmpty()) output.store("sample", ItemStack.CODEC, items.getFirst());
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }
        @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            if (!state.is(SIGN.get())) for (var item : items) Block.popResource(level, pos, item);
            super.preRemoveSideEffects(pos, state);
        }
    }
}
