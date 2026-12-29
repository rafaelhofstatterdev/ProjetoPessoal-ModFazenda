package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.*;

/** A rare market trader who walks up with a covered cart in the morning and leaves at nightfall. */
final class MarketTrader extends WanderingTrader {
    /** Days without visits after one, then the odds of each morning: about one visit every two seasons. */
    static final int REST = 14, ODDS = 14;
    static final int MORNING = 500, NOON = 4000, DUSK = 13000;
    private static final int NEAR = 14, FAR = 28, STAY = 5;

    static final DeferredHolder<EntityType<?>, EntityType<MarketTrader>> TYPE = Rural.ENTITIES.register("market_trader", id ->
        EntityType.Builder.of(MarketTrader::new, MobCategory.MISC).sized(.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    // Goods, two for each season starting in spring.
    private static DeferredBlock<Prize> good(String name, int light, SoundType sound, double side, double height) {
        return Rural.BLOCKS.registerBlock(name, p -> new Prize(p.sound(sound).lightLevel(s -> light), Block.box(8 - side, 0, 8 - side, 8 + side, height, 8 + side)));
    }
    static final List<DeferredBlock<Prize>> GOODS = List.of(
        good("bird_house", 0, SoundType.WOOD, 4, 16), good("flower_barrow", 0, SoundType.WOOD, 7, 13),
        good("lemonade_tray", 0, SoundType.WOOD, 6, 10), good("market_parasol", 0, SoundType.WOOD, 3, 16),
        good("apple_basket", 0, SoundType.WOOD, 6, 11), good("mushroom_log", 6, SoundType.WOOD, 7, 10),
        good("scarf_snowman", 0, SoundType.SNOW, 5, 16), good("ice_lantern", 13, SoundType.GLASS, 4, 12));
    static final int[] PRICES = {14, 20, 16, 24, 14, 18, 16, 22};

    /** Last morning drawn and last visit, in world days. */
    record Diary(long drawn, long visit) {
        static final Codec<Diary> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.LONG.fieldOf("drawn").forGetter(Diary::drawn), Codec.LONG.fieldOf("visit").forGetter(Diary::visit)).apply(b, Diary::new));
    }
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Diary>> DIARY = FoodDiary.DATA.register("market",
        () -> AttachmentType.builder(() -> new Diary(Long.MIN_VALUE, Long.MIN_VALUE)).serialize(Diary.CODEC.fieldOf("diary")).build());

    static void init(IEventBus bus) {
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Mob.createMobAttributes().build()));
        NeoForge.EVENT_BUS.addListener(MarketTrader::morning);
        // A guest never ruins the crops.
        NeoForge.EVENT_BUS.addListener((BlockEvent.FarmlandTrampleEvent e) -> { if (e.getEntity() instanceof MarketTrader) e.setCanceled(true); });
    }

    // Stock
    record Offer(Item item, int count, int price, int uses, SeedQuality star) {}
    /** Two pieces of the season and one from another, starred seeds for the season and two kinds of supplies. */
    static List<Offer> stock(Random random, int season) {
        var offers = new ArrayList<Offer>();
        for (int i = 0; i < 2; i++) offers.add(new Offer(GOODS.get(season * 2 + i).asItem(), 1, PRICES[season * 2 + i], 2, null));
        int other = (season * 2 + 2 + random.nextInt(GOODS.size() - 2)) % GOODS.size();
        offers.add(new Offer(GOODS.get(other).asItem(), 1, PRICES[other] * 3 / 2, 1, null));
        var seeds = new ArrayList<Item>();
        for (int i = 0; i < SeedShop.seeds().size(); i++) if (Seasons.favorable(i, season)) seeds.add(SeedShop.seeds().get(i));
        Collections.shuffle(seeds, random);
        for (int i = 0; i < 2; i++) offers.add(new Offer(seeds.get(i), 1, 5, 3, SeedQuality.YELLOW));
        if (random.nextInt(4) == 0) offers.add(new Offer(seeds.get(2), 1, 48, 1, SeedQuality.PURPLE));
        var supplies = new ArrayList<>(List.of(new Offer(Items.COPPER_INGOT, 8, 5, 3, null), new Offer(Items.LEATHER, 4, 4, 3, null),
            new Offer(Items.INK_SAC, 3, 3, 3, null), new Offer(Items.WHITE_WOOL, 8, 5, 3, null)));
        Collections.shuffle(supplies, random);
        offers.addAll(supplies.subList(0, 2));
        return offers;
    }
    @Override protected void updateTrades(ServerLevel level) {
        int season = Orders.season(Orders.week(level.getOverworldClockTime()));
        for (var offer : stock(new Random(random.nextLong()), season)) {
            var result = new ItemStack(offer.item, offer.count);
            if (offer.star != null) result.set(Passatempos.Companion.getSeedQuality().get(), offer.star);
            // Prices never change with demand.
            getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, offer.price), result, offer.uses, 1, 0));
        }
    }

    // Visits
    /** The same morning always gives the same answer, so reloading the world does not draw again. */
    static boolean arrives(long seed, long day, long visit) {
        return day - visit >= REST && Math.floorMod(RandomSupport.mixStafford13(seed ^ RandomSupport.mixStafford13(day * 31 + 17)), (long) ODDS) == 0;
    }
    private static void morning(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 100 != 0) return;
        long clock = level.getOverworldClockTime(), day = Orders.day(clock), time = Math.floorMod(clock, 24000L);
        if (time < MORNING || time > NOON || !level.getGameRules().get(GameRules.SPAWN_WANDERING_TRADERS)) return;
        var diary = level.getData(DIARY.get());
        if (diary.drawn == day) return;
        // The first visit takes at least a week. Turning the clock back starts over.
        long visit = diary.visit == Long.MIN_VALUE || diary.visit > day ? day - REST / 2 : diary.visit;
        if (!arrives(level.getSeed(), day, visit)) {
            level.setData(DIARY.get(), new Diary(day, visit));
            return;
        }
        var player = level.getRandomPlayer();
        // Without a good spot the cart tries again until noon.
        if (player != null && visit(level, player) != null) level.setData(DIARY.get(), new Diary(day, day));
    }
    static MarketTrader visit(ServerLevel level, Player player) {
        var goal = player.blockPosition();
        int roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, goal.getX(), goal.getZ());
        if (roof - goal.getY() > 12) goal = goal.atY(roof);
        var random = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.TAU, far = NEAR + random.nextDouble() * (FAR - NEAR);
            int x = goal.getX() + (int) (Math.cos(angle) * far), z = goal.getZ() + (int) (Math.sin(angle) * far);
            if (!level.hasChunkAt(new BlockPos(x, goal.getY(), z))) continue;
            var pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(pos.getY() - goal.getY()) > 10 || !roomy(level, pos)) continue;
            var trader = TYPE.get().spawn(level, pos, EntitySpawnReason.EVENT);
            if (trader == null) return null;
            trader.setHomeTo(goal, STAY);
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2, 1.3f);
            for (var near : level.players()) if (near.distanceToSqr(trader) < 96 * 96) near.sendSystemMessage(Component.translatable("market.passatempos.arrived"));
            return trader;
        }
        return null;
    }
    /** Level ground for the cart, away from beds of crops and water. */
    private static boolean roomy(ServerLevel level, BlockPos pos) {
        for (var p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
            var state = level.getBlockState(p);
            if (!state.getCollisionShape(level, p).isEmpty() || !state.getFluidState().isEmpty() || state.getBlock() instanceof CropBlock) return false;
            if (p.getY() == pos.getY() && !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
        }
        return true;
    }

    // The person
    private long leaves = Long.MIN_VALUE;
    MarketTrader(EntityType<MarketTrader> type, Level level) { super(type, level); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zombie.class, 8, .5, .5));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new Arrive());
        var stroll = new WaterAvoidingRandomStrollGoal(this, .35);
        // Mostly minds the cart.
        stroll.setInterval(600);
        goalSelector.addGoal(8, stroll);
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 4, 1));
    }
    /** Walks up to the player's spot in short stretches, then stays around it. */
    private class Arrive extends Goal {
        private int next;
        Arrive() { setFlags(EnumSet.of(Flag.MOVE)); }
        private boolean away(double far) { return hasHome() && !getHomePosition().closerToCenterThan(position(), far); }
        @Override public boolean canUse() { return away(STAY + 1); }
        @Override public boolean canContinueToUse() { return away(3); }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            // A fenced spot is only tried again every other second.
            if (!getNavigation().isDone() || tickCount < next && next - tickCount <= 40) return;
            next = tickCount + 40;
            var way = Vec3.atBottomCenterOf(getHomePosition()).subtract(position());
            var stretch = position().add(way.scale(Math.min(1, 10 / way.length())));
            getNavigation().moveTo(stretch.x, stretch.y, stretch.z, .45);
        }
    }
    @Override public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }
    static long dusk(long clock) {
        long today = Math.floorDiv(clock, 24000L) * 24000 + DUSK;
        return clock < today - 2000 ? today : today + 24000;
    }
    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) return;
        long clock = level.getOverworldClockTime();
        if (leaves == Long.MIN_VALUE || leaves - clock > 48000) leaves = dusk(clock);
        if (clock < leaves || isTrading()) return;
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 16, .5, .6, .5, .02);
        level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.5f, 1.1f);
        discard();
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putLong("leaves", leaves);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        leaves = in.getLongOr("leaves", Long.MIN_VALUE);
    }

    // The cart is scenery that each client tows behind the trader.
    static final double SHORT = 1.45, LONG = 1.75;
    Vec3 cart, cartOld;
    float yaw, yawOld, roll, rollOld;
    /** Where the towed cart ends up: kept between the two shaft lengths, never moved while the trader turns on the spot. */
    static Vec3 tow(Vec3 trader, Vec3 cart, float back) {
        double x = cart.x - trader.x, z = cart.z - trader.z, far = Math.hypot(x, z);
        if (far < 1e-3) {
            x = Math.sin(back * Mth.DEG_TO_RAD);
            z = -Math.cos(back * Mth.DEG_TO_RAD);
            far = 1;
        }
        double keep = Math.clamp(far, SHORT, LONG);
        return new Vec3(trader.x + x / far * keep, cart.y, trader.z + z / far * keep);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        if (cart == null || cart.distanceToSqr(position()) > 64) {
            cart = tow(position(), position(), getYRot());
            cart = new Vec3(cart.x, ground(cart), cart.z);
            yaw = getYRot();
        }
        cartOld = cart;
        yawOld = yaw;
        rollOld = roll;
        var next = tow(position(), cart, getYRot());
        double moved = Math.hypot(next.x - cart.x, next.z - cart.z);
        cart = new Vec3(next.x, cart.y + (ground(next) - cart.y) * .35, next.z);
        if (moved > 1e-4) {
            float ahead = (float) (Mth.atan2(getZ() - cart.z, getX() - cart.x) * Mth.RAD_TO_DEG) - 90;
            yaw += Mth.wrapDegrees(ahead - yaw) * .5f;
            float turn = (float) (moved / .44 * Mth.RAD_TO_DEG);
            // Backwards when the trader pushes it.
            double facing = (next.x - cartOld.x) * (getX() - cart.x) + (next.z - cartOld.z) * (getZ() - cart.z);
            roll += facing < 0 ? -turn : turn;
        }
    }
    private double ground(Vec3 at) {
        var pos = BlockPos.containing(at.x, getY() + 1, at.z);
        for (int i = 0; i < 4; i++, pos = pos.below()) {
            var shape = level().getBlockState(pos).getCollisionShape(level(), pos);
            if (!shape.isEmpty()) return Math.min(getY() + 1.2, pos.getY() + shape.max(Direction.Axis.Y));
        }
        return getY();
    }
}
