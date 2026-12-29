package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

/** About once a week a gnome from a nearby mine leaves a parcel with a note beside the bed of whoever slept. */
final class GnomeGift {
    /** Blocks between the bed and the mine, and nights of the week that may be drawn. The last one is a spare. */
    static final int REACH = 64, NIGHTS = Orders.WEEK - 1, NOTES = 3;
    enum Kind { SEEDS, FLOWERS, ORE, KEEPSAKE }
    private static final int[] ODDS = {35, 25, 20, 20};
    private static final List<Item> FLOWERS = List.of(Items.POPPY, Items.DANDELION, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
        Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP, Items.OXEYE_DAISY, Items.CORNFLOWER, Items.LILY_OF_THE_VALLEY);

    static final DeferredBlock<Parcel> PARCEL = Rural.BLOCKS.registerBlock("gnome_parcel", p -> new Parcel(p.noCollision().noLootTable()));
    static final DeferredBlock<Prize> MUSHROOM = Rural.BLOCKS.registerBlock("painted_mushroom",
        p -> new Prize(p.lightLevel(s -> 7), Block.box(3, 0, 3, 13, 13, 13)));
    static final DeferredBlock<Prize> FIGURE = Rural.BLOCKS.registerBlock("wooden_gnome", p -> new Prize(p, Block.box(4, 0, 4, 12, 14, 12)));
    static final DeferredBlock<Prize.Wall> DOOR = Rural.BLOCKS.registerBlock("gnome_door", p -> new Prize.Wall(p, Block.box(3, 0, 13, 13, 14, 16)));
    /** Only the gnomes give these. The order is saved in {@link Visits#found}. */
    static final List<DeferredBlock<? extends Block>> KEEPSAKES = List.of(MUSHROOM, FIGURE, DOOR);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Contents>> TYPE = Rural.TYPES.register("gnome_parcel",
        () -> new BlockEntityType<>(Contents::new, PARCEL.get()));

    /** Week of the last visit and a bit for each keepsake already received. */
    record Visits(long week, int found) {
        static final Codec<Visits> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.LONG.fieldOf("week").forGetter(Visits::week), Codec.INT.fieldOf("found").forGetter(Visits::found)).apply(b, Visits::new));
    }
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Visits>> VISITS = FoodDiary.DATA.register("gnome_visits",
        () -> AttachmentType.builder(() -> new Visits(Long.MIN_VALUE, 0)).serialize(Visits.CODEC.fieldOf("visits")).copyOnDeath().build());

    static void init() { NeoForge.EVENT_BUS.addListener(GnomeGift::wake); }
    static Component text(String key, Object... args) { return Component.translatable("gift.passatempos." + key, args); }

    record Gift(Kind kind, int note, int gnome, List<ItemStack> stacks) {
        static final Codec<Gift> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.intRange(0, Kind.values().length - 1).xmap(i -> Kind.values()[i], Kind::ordinal).fieldOf("kind").forGetter(Gift::kind),
            Codec.INT.fieldOf("note").forGetter(Gift::note), Codec.INT.fieldOf("gnome").forGetter(Gift::gnome),
            ItemStack.CODEC.listOf().fieldOf("stacks").forGetter(Gift::stacks)).apply(b, Gift::new));
    }

    /** The night is secret, but fixed for each player and week. */
    static int night(long seed, UUID player, long week) {
        long mixed = RandomSupport.mixStafford13(seed ^ RandomSupport.mixStafford13(player.getLeastSignificantBits() ^ RandomSupport.mixStafford13(week)));
        return (int) Math.floorMod(mixed, (long) NIGHTS);
    }
    /** A missed night is made up for on the next one slept in the same week. */
    static boolean due(long day, int night, Visits visits) {
        return Math.floorDiv(day, (long) Orders.WEEK) != visits.week && Math.floorMod(day, (long) Orders.WEEK) >= night;
    }

    static Gift draw(Random random, int season, ItemStack sample, int found, int gnomes) {
        var kind = Kind.SEEDS;
        for (int roll = random.nextInt(100), i = 0; i < ODDS.length; i++) {
            if (roll < ODDS[i]) { kind = Kind.values()[i]; break; }
            roll -= ODDS[i];
        }
        var ore = GnomeMine.ore(sample);
        // Gems this rare are never pocket change.
        if (kind == Kind.ORE && (ore == null || ore.rate() < 8)) kind = Kind.SEEDS;
        var stacks = new ArrayList<ItemStack>();
        switch (kind) {
            case SEEDS -> {
                var seeds = new ArrayList<Item>();
                for (int i = 0; i < SeedShop.seeds().size(); i++) if (Seasons.favorable(i, season)) seeds.add(SeedShop.seeds().get(i));
                var stack = new ItemStack(seeds.get(random.nextInt(seeds.size())), 1 + random.nextInt(2));
                int star = random.nextInt(100);
                if (star < 30) stack.set(Passatempos.Companion.getSeedQuality().get(), star < 5 ? SeedQuality.PURPLE : SeedQuality.YELLOW);
                stacks.add(stack);
            }
            case FLOWERS -> {
                var flowers = new ArrayList<>(FLOWERS);
                Collections.shuffle(flowers, random);
                for (int i = 0; i < 3; i++) stacks.add(new ItemStack(flowers.get(i)));
            }
            case ORE -> stacks.add(new ItemStack(ore.product(), ore.rate() / 8));
            case KEEPSAKE -> {
                // New ones first, then repeats.
                var fresh = new ArrayList<Integer>();
                for (int i = 0; i < KEEPSAKES.size(); i++) if ((found >> i & 1) == 0) fresh.add(i);
                int pick = fresh.isEmpty() ? random.nextInt(KEEPSAKES.size()) : fresh.get(random.nextInt(fresh.size()));
                stacks.add(new ItemStack(KEEPSAKES.get(pick).get()));
            }
        }
        return new Gift(kind, random.nextInt(NOTES), random.nextInt(Math.clamp(gnomes, 1, GnomeMine.MAX_GNOMES)), List.copyOf(stacks));
    }
    static int found(int before, Gift gift) {
        for (int i = 0; i < KEEPSAKES.size(); i++) {
            var item = KEEPSAKES.get(i).asItem();
            if (gift.stacks.stream().anyMatch(s -> s.is(item))) before |= 1 << i;
        }
        return before;
    }

    private static void wake(PlayerWakeUpEvent event) {
        // Leaving the bed early does not count as a night of sleep.
        if (event.wakeImmediately() || !(event.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        p.getSleepingPos().ifPresent(bed -> visit(p, bed));
    }
    static boolean visit(ServerPlayer p, BlockPos bed) {
        var level = p.level();
        long day = Orders.day(level.getOverworldClockTime()), week = Math.floorDiv(day, (long) Orders.WEEK);
        var visits = p.getData(VISITS.get());
        if (!due(day, night(level.getSeed(), p.getUUID(), week), visits)) return false;
        var mine = mine(level, bed);
        if (mine == null) return false;
        var gift = draw(new Random(level.getRandom().nextLong()), Orders.season(week), mine.getItem(0), visits.found, mine.number);
        p.setData(VISITS.get(), new Visits(week, found(visits.found, gift)));
        var spot = spot(level, bed);
        if (spot == null) {
            // No floor left beside the bed: the gnome slips it straight into the backpack.
            give(p, gift);
            return true;
        }
        // The tag looks away from the bed, into the room.
        var facing = Direction.getApproximateNearest(spot.getX() - bed.getX(), 0, spot.getZ() - bed.getZ());
        level.setBlockAndUpdate(spot, PARCEL.get().defaultBlockState().setValue(Greenhouse.INWARD, facing));
        if (level.getBlockEntity(spot) instanceof Contents box) box.fill(gift);
        return true;
    }
    /** The closest finished mine with gnomes in it. */
    static CoopStorage mine(ServerLevel level, BlockPos bed) {
        CoopStorage best = null;
        var center = ChunkPos.containing(bed);
        int chunks = REACH / 16;
        for (int x = -chunks; x <= chunks; x++) for (int z = -chunks; z <= chunks; z++) {
            var chunk = level.getChunkSource().getChunkNow(center.x() + x, center.z() + z);
            if (chunk == null) continue;
            for (var entity : chunk.getBlockEntities().values())
                if (entity instanceof CoopStorage mine && mine.getBlockState().is(GnomeMine.MINE.get()) && mine.number > 0
                    && mine.getBlockPos().closerThan(bed, REACH) && (best == null || mine.getBlockPos().distSqr(bed) < best.getBlockPos().distSqr(bed))) best = mine;
        }
        return best;
    }
    /** Free floor or furniture beside the pillow first, then around the rest of the bed. */
    static BlockPos spot(LevelReader level, BlockPos bed) {
        var state = level.getBlockState(bed);
        var toHead = state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        var foot = bed.relative(toHead.getOpposite());
        Direction left = toHead.getCounterClockWise(), right = toHead.getClockWise();
        var around = List.of(bed.relative(right), bed.relative(left), foot.relative(right), foot.relative(left), foot.relative(toHead.getOpposite()), bed.relative(toHead));
        for (int dy : new int[]{0, 1, -1}) for (var side : around) {
            var pos = side.above(dy);
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return pos;
        }
        return null;
    }
    private static void give(ServerPlayer p, Gift gift) {
        PacketDistributor.sendToPlayer(p, new Note(gift));
        for (var stack : gift.stacks) p.getInventory().placeItemBackInInventory(stack.copy());
    }

    static final class Parcel extends Rural.Facing implements EntityBlock {
        Parcel(Properties p) { super(p); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Contents(pos, state); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) { return Block.box(3, 0, 3, 13, 11, 13); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && !p.isSpectator() && level.getBlockEntity(pos) instanceof Contents box) {
                var gift = box.gift;
                box.gift = null;
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 1, 1.1f);
                p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 8, .3, .25, .3, 0);
                if (gift != null) give(p, gift);
            }
            return InteractionResult.SUCCESS;
        }
        @Override public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(6) == 0) level.addParticle(ParticleTypes.WAX_ON, pos.getX() + .2 + random.nextDouble() * .6,
                pos.getY() + .4 + random.nextDouble() * .5, pos.getZ() + .2 + random.nextDouble() * .6, 0, .4, 0);
        }
    }
    static final class Contents extends BlockEntity {
        Gift gift;
        Contents(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }
        void fill(Gift value) {
            gift = value;
            setChanged();
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            gift = in.read("gift", Gift.CODEC).orElse(null);
        }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            if (gift != null) out.store("gift", Gift.CODEC, gift);
        }
        /** Breaking the parcel keeps the present but loses the note. */
        @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            if (gift != null && level instanceof ServerLevel server) for (var stack : gift.stacks) Block.popResource(server, pos, stack.copy());
            super.preRemoveSideEffects(pos, state);
        }
    }

    /** Opens the note on the player's screen. */
    record Note(int kind, int note, int gnome, List<ItemStack> stacks) implements CustomPacketPayload {
        static final Type<Note> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID, "gnome_note"));
        static final StreamCodec<RegistryFriendlyByteBuf, Note> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Note::kind,
            ByteBufCodecs.VAR_INT, Note::note, ByteBufCodecs.VAR_INT, Note::gnome, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), Note::stacks, Note::new);
        Note(Gift gift) { this(gift.kind.ordinal(), gift.note, gift.gnome, gift.stacks.stream().map(ItemStack::copy).toList()); }
        @Override public Type<Note> type() { return TYPE; }
        Component message() { return text("note." + kind + "." + note); }
        Component name() { return text("gnome." + gnome); }
    }
    static void network(RegisterPayloadHandlersEvent event) { event.registrar("1").playToClient(Note.TYPE, Note.CODEC); }
}
