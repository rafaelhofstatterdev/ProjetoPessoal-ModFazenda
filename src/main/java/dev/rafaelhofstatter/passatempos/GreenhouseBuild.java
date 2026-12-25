package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GreenhouseBuild extends BlockEntity {
    static final int DURATION = 15 * 20;
    // The live controller anchors the reservation. The unplaced suffix is its inventory.
    static final List<Greenhouse.Cell> ORDER = Greenhouse.OAK_SHELL.stream()
        .filter(cell -> cell.part() != Greenhouse.Part.OAK_CONTROL).toList();
    private int elapsed = DURATION;
    private int placed = ORDER.size();
    private boolean paid;
    private BlockPos obstruction;

    GreenhouseBuild(BlockPos pos, BlockState state) {
        super(Greenhouse.BUILD.get(), pos, state);
    }

    static Map<Item, Integer> materials(int from) {
        Map<Item, Integer> result = new LinkedHashMap<>();
        for (int i = from; i < ORDER.size(); i++)
            result.merge(ORDER.get(i).state(Direction.NORTH).getBlock().asItem(), 1, Integer::sum);
        return result;
    }

    void begin(boolean paid) {
        this.paid = paid;
        elapsed = placed = 0;
        setChanged();
    }

    boolean building() { return elapsed < DURATION; }

    static int target(int ticks) { return ticks * ORDER.size() / DURATION; }

    Component status() {
        return obstruction == null
            ? Component.translatable("plan.passatempos.progress", elapsed * 100 / DURATION)
            : Component.translatable("plan.passatempos.paused", obstruction.toShortString());
    }

    boolean advance(ServerLevel server) {
        var state = getBlockState();
        var front = Greenhouse.facade(worldPosition, state);
        var inward = state.getValue(Greenhouse.INWARD);
        int due = target(elapsed + 1);
        while (placed < due) {
            var cell = ORDER.get(placed);
            var pos = cell.at(front, inward);
            if (!Blueprint.clear(server, pos, cell.part() == Greenhouse.Part.SLIDER && cell.y() == 0) ||
                !server.setBlock(pos, cell.state(inward), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
                obstruction = pos;
                return false;
            }
            placed++;
            setChanged();
        }
        obstruction = null;
        elapsed++;
        setChanged();
        return !building();
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server && paid && building()) {
            paid = false;
            materials(placed).forEach((item, count) -> {
                int limit = item.getDefaultInstance().getMaxStackSize();
                for (int left = count; left > 0; left -= limit)
                    Block.popResource(server, pos, new ItemStack(item, Math.min(left, limit)));
            });
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (building()) {
            out.putInt("elapsed", elapsed);
            out.putInt("placed", placed);
            out.putBoolean("paid", paid);
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        elapsed = Math.clamp(in.getIntOr("elapsed", DURATION), 0, DURATION);
        placed = Math.clamp(in.getIntOr("placed", ORDER.size()), 0, ORDER.size());
        paid = in.getBooleanOr("paid", false);
    }
}
