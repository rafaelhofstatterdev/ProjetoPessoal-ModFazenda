package dev.rafaelhofstatter.passatempos;

import java.util.List;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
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
    public static final List<DeferredBlock<? extends Block>> ALL = List.of(SIGN, CRATE, CROW, FENCE, PATH);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Sample>> TYPE =
        TYPES.register("farm_display", () -> new BlockEntityType<>(Sample::new, SIGN.get(), CRATE.get()));

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties p) {
        return p.strength(1.5f).sound(SoundType.WOOD).noOcclusion();
    }

    public static void register(IEventBus bus) {
        ALL.forEach(ITEMS::registerSimpleBlockItem);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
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

    static final class Display extends Facing implements EntityBlock {
        final boolean crate;
        Display(Properties p, boolean crate) { super(p); this.crate = crate; }
        @Override public Sample newBlockEntity(BlockPos pos, BlockState state) { return new Sample(pos, state); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
            if (crate) return Block.box(0,0,0,16,10,16);
            return s.getValue(HORIZONTAL_FACING).getAxis() == Direction.Axis.Z
                ? Block.box(1,0,5,15,16,10) : Block.box(5,0,1,10,16,15);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            Item product = crop(stack.getItem(), !crate);
            if (product == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Sample sample) {
                if (crate && !sample.item.isEmpty()) return InteractionResult.CONSUME;
                sample.set(crate ? stack.copyWithCount(1) : new ItemStack(product));
                if (crate) stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Sample sample && !sample.item.isEmpty()) {
                ItemStack item = sample.item;
                sample.set(ItemStack.EMPTY);
                if (crate) player.getInventory().placeItemBackInInventory(item);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static final class Sample extends BlockEntity {
        ItemStack item = ItemStack.EMPTY;
        Sample(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }

        void set(ItemStack value) {
            item = value;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            item = input.read("sample", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            if (!item.isEmpty()) output.store("sample", ItemStack.CODEC, item);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }
        @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            if (state.is(CRATE.get()) && !item.isEmpty()) Block.popResource(level, pos, item);
            super.preRemoveSideEffects(pos, state);
        }
    }
}
