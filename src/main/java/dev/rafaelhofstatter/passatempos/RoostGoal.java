package dev.rafaelhofstatter.passatempos;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

final class RoostGoal extends Goal {
    private final Chicken hen;
    private final ServerLevel level;
    private BlockPos target;
    private CoopStorage controller;
    private boolean sleep;
    private long check;
    private int pecks;

    static void join(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel l && e.getEntity() instanceof Chicken hen)
            hen.goalSelector.addGoal(2,new RoostGoal(hen,l));
    }
    RoostGoal(Chicken hen,ServerLevel l) {
        this.hen=hen;
        level=l;
        setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));
    }
    private boolean status(String key) {
        controller.status.put(hen.getUUID(),key);
        return false;
    }
    @Override public boolean canUse() {
        if (level.getGameTime()<check) return target!=null;
        check=level.getGameTime()+20;
        target=null;
        var home=Coop.registry(level).home(hen.getUUID());
        if (home==null || !home.dimension().equals(Coop.dim(level))) return false;
        controller=Coop.control(level,home.controller());
        if (controller==null || !home.farm().equals(controller.farm)) return false;
        var site=Coop.layout(controller);
        if (site.missing(level)!=null) return status("paused");
        if (hen.isLeashed() || hen.isPassenger() || hen.isInLove()) return status("busy");
        sleep=level.isDarkOutside();
        if (!sleep) {
            if (hen.getData(Livestock.BOND.get()).fed()==Livestock.day(hen)) return status("ready");
            if (!(level.getBlockEntity(site.feeder()) instanceof CoopStorage feeder) || feeder.seed()<0) return status("empty");
        }
        var dest=sleep?site.nest(home.slot()):site.feeder();
        if (!dest.closerToCenterThan(hen.position(),16)) return status("far");
        // Open before computing a route. Otherwise a closed door makes the nest unreachable.
        if (!site.interior().contains(hen.position())) controller.entryUntil = level.getGameTime() + 40;
        target=dest;
        // A hen behind the house is within 16 blocks but has to walk around to the doorway.
        hen.getNavigation().setRequiredPathLength(48);
        return true;
    }
    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public void stop() {
        target=null;
        pecks=0;
        hen.getNavigation().stop();
    }
    @Override public void tick() {
        if (target==null || controller.isRemoved()) return;
        var center=Vec3.atCenterOf(target);
        var path=hen.getNavigation();
        if (hen.distanceToSqr(center)>(sleep?.49:1.7)) {
            if (path.isDone() || hen.tickCount%20==0) {
                // Full-width blocks count as solid, so the game aims one block above them.
                // Reach 1 ends on the nest; reach 2 ends beside the taller feeder.
                var site = Coop.layout(controller);
                boolean entering = !site.interior().contains(hen.position());
                var route = entering ? path.createPath(site.at(1,0,1),0) : path.createPath(target,sleep?1:2);
                // No path is computed mid-flutter; try again on the next tick.
                if (route==null && !hen.onGround()) return;
                if (route==null || !route.canReach()) {
                    status("blocked");
                    stop();
                } else {
                    path.moveTo(route,1.15);
                    status("walking");
                }
            }
            return;
        }
        path.stop();
        if (sleep) {
            status("sleep");
            hen.getLookControl().setLookAt(hen.getX(),hen.getY()-.3,hen.getZ()+.1);
            if (level.getGameTime()%40<2) level.sendParticles(ParticleTypes.CLOUD,hen.getX(),hen.getY()+.65,hen.getZ(),1,0,0,0,.005);
            return;
        }
        hen.getLookControl().setLookAt(center.x,center.y+(pecks%4<2?-.4:.35),center.z,60,75);
        if (++pecks<10) return;
        var home=Coop.registry(level).home(hen.getUUID());
        var bond=hen.getData(Livestock.BOND.get());
        if (home!=null && home.controller().equals(controller.getBlockPos()) && home.farm().equals(controller.farm)
            && Coop.layout(controller).missing(level)==null && level.getBlockEntity(target) instanceof CoopStorage feed
            && bond.fed()!=Livestock.day(hen) && feed.seed()>=0) {
            feed.removeItem(feed.seed(),1);
            feed.setChanged();
            hen.setData(Livestock.BOND.get(),bond.care(Livestock.day(hen),true));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,center.x,center.y+.25,center.z,4,.1,.1,.1,.01);
            status("ready");
        }
        stop();
    }
}
