package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.neoforged.neoforge.registries.DeferredItem;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

/** A complete barn tops up nearby troughs and coop feeders once per world day. */
final class Supply {
    static final int STOCK = 16, HEIGHT = 16, PERIOD = 200;
    private static final int[] RANGE = {32, 48, 64};
    static final int MAX_LEVEL = RANGE.length - 1;
    static final DeferredItem<Item> PULLEY = Rural.ITEMS.registerItem("supply_pulley", Item::new);

    /** Loads the item registration above. */
    static void init() {}

    static int range(int level) { return RANGE[Math.clamp(level, 0, MAX_LEVEL)]; }

    /** Produce that hens eat besides seeds. */
    static boolean grain(ItemStack s) {
        return s.is(Garden.variety("corn").produce().get()) || s.is(Garden.variety("rice").produce().get())
            || s.is(Garden.variety("soybean").produce().get());
    }

    static boolean reaches(BlockPos barn, BlockPos target, int level) {
        return Math.max(Math.abs(barn.getX()-target.getX()), Math.abs(barn.getZ()-target.getZ())) <= range(level)
            && Math.abs(barn.getY()-target.getY()) <= HEIGHT;
    }

    // Only loaded chunks take part, so a barn never keeps distant land awake.
    static List<BaseContainerBlockEntity> targets(ServerLevel level, CoopStorage barn) {
        var found = new ArrayList<BaseContainerBlockEntity>();
        var center = barn.getBlockPos();
        int r = range(barn.reach);
        for (int x = center.getX()-r >> 4; x <= center.getX()+r >> 4; x++) for (int z = center.getZ()-r >> 4; z <= center.getZ()+r >> 4; z++) {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (var be : chunk.getBlockEntities().values())
                if ((be.getBlockState().is(TROUGH.get()) || be.getBlockState().is(FEED.get())) && !be.isRemoved()
                    && be instanceof BaseContainerBlockEntity box && reaches(center, be.getBlockPos(), barn.reach)) found.add(box);
        }
        found.sort(Comparator.comparingDouble(b -> b.getBlockPos().distSqr(center)));
        return found;
    }

    /** Silos give any suitable harvest. Crates only give soy feed, so stored seeds stay untouched. */
    private static List<HallInventory> stores(ServerLevel level, CoopStorage barn) {
        var site = Coop.layout(barn);
        var crates = new ArrayList<HallInventory>();
        var silos = new ArrayList<HallInventory>();
        for (var part : HallLayout.parts(Blueprint.Project.BARN, site.inward())) {
            boolean silo = part.state().is(SILO.get());
            if ((silo || part.state().is(CRATE.get())) && level.getBlockEntity(site.at(part.x(), part.y(), part.z())) instanceof HallInventory box)
                (silo ? silos : crates).add(box);
        }
        crates.addAll(silos);
        return crates;
    }

    static int count(BaseContainerBlockEntity box) {
        int total = 0;
        for (int i = 0; i < box.getContainerSize(); i++) total += box.getItem(i).getCount();
        return total;
    }

    /** Moves food until the target holds {@link #STOCK} units. Returns the amount moved. */
    static int fill(BaseContainerBlockEntity target, List<HallInventory> stores) {
        int moved = 0, wanted = STOCK - count(target);
        for (var store : stores) for (int i = 0; i < store.getContainerSize() && moved < wanted; i++) {
            var stack = store.getItem(i);
            if (stack.isEmpty() || !store.getBlockState().is(SILO.get()) && !stack.is(Garden.FEED.get())) continue;
            var parcel = stack.copyWithCount(Math.min(stack.getCount(), wanted - moved));
            int size = parcel.getCount();
            int accepted = target instanceof HallInventory trough ? trough.deposit(parcel)
                : target instanceof CoopStorage feeder && feeder.canPlaceItem(0, parcel) && feeder.deposit(parcel) ? size : 0;
            if (accepted > 0) {
                store.removeItem(i, accepted);
                moved += accepted;
            }
        }
        return moved;
    }

    static void update(ServerLevel level, CoopStorage barn) {
        long today = Math.floorDiv(level.getOverworldClockTime(), 24000L);
        var hungry = targets(level, barn);
        hungry.removeIf(t -> day(t) == today || count(t) >= STOCK);
        if (hungry.isEmpty() || HallLayout.missing(level, barn) != null) return;
        var stores = stores(level, barn);
        for (var target : hungry) {
            if (fill(target, stores) == 0) continue;
            if (target instanceof HallInventory trough) trough.supplied = today;
            if (target instanceof CoopStorage feeder) feeder.supplied = today;
            target.setChanged();
            var pos = target.getBlockPos();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX()+.5, pos.getY()+.9, pos.getZ()+.5, 6, .3, .15, .3, 0);
        }
    }
    private static long day(BaseContainerBlockEntity target) {
        return target instanceof HallInventory trough ? trough.supplied : ((CoopStorage) target).supplied;
    }
}
