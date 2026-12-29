package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.*;
import static dev.rafaelhofstatter.passatempos.HallBlock.text;

final class StableRoutine {
    private static final String HOME="passatempos_stable";
    static boolean supported(Animal animal) {
        return Livestock.supported(animal) && animal.getType()!=EntityType.CHICKEN;
    }
    static void select(ServerPlayer p, BlockPos pos) {
        if (!p.isShiftKeyDown()) { p.sendOverlayMessage(text("select")); return; }
        var level=p.level();
        for (var dir : Direction.Plane.HORIZONTAL) for (int slot=0;slot<8;slot++) {
            var offset=HallLayout.bed(new CoopLayout(BlockPos.ZERO,dir),slot);
            var site=new CoopLayout(pos.subtract(offset),dir);
            if (!level.hasChunkAt(site.control()) || !(level.getBlockEntity(site.control()) instanceof CoopStorage box)
                || !box.getBlockState().is(SeedShop.STABLE.get()) || Coop.layout(box).inward()!=dir) continue;
            var missing=HallLayout.missing(level,box);
            if (missing!=null) p.sendOverlayMessage(text("missing",missing.toShortString()));
            else interact(p,box,slot);
            return;
        }
        p.sendOverlayMessage(Coop.text("structure"));
    }
    static void interact(ServerPlayer p,CoopStorage box,int slot) {
        var level=p.level();
        var led=level.getEntitiesOfClass(Animal.class,p.getBoundingBox().inflate(9),
            a -> supported(a) && a.getLeashHolder()==p);
        if (led.isEmpty()) {
            p.sendOverlayMessage(text("herd",box.herd.size()));
            return;
        }
        if (led.size()!=1) { p.sendOverlayMessage(text("one")); return; }
        var animal=led.getFirst();
        var data=Coop.registry(level);
        var bond=animal.getData(Livestock.BOND.get()).bind(p.getUUID(),data);
        if (!bond.allows(p.getUUID(),data)) { p.sendOverlayMessage(text("owner")); return; }
        var tag=animal.getPersistentData();
        if (box.herd.remove(slot,animal.getUUID())) {
            tag.remove(HOME);
            animal.getNavigation().stop();
            p.sendOverlayMessage(text("removed",box.herd.size()));
        } else {
            if (box.herd.containsKey(slot)) { p.sendOverlayMessage(text("occupied")); return; }
            if (box.herd.size()>=8) { p.sendOverlayMessage(text("full")); return; }
            if (tag.contains(HOME)) {
                var previous=BlockPos.of(tag.getLongOr(HOME,0));
                if (!level.hasChunkAt(previous) || level.getBlockEntity(previous) instanceof CoopStorage old && old.herd.containsValue(animal.getUUID())) {
                    p.sendOverlayMessage(text("other")); return;
                }
            }
            box.herd.put(slot,animal.getUUID());
            tag.putLong(HOME,box.getBlockPos().asLong());
            animal.setData(Livestock.BOND.get(),bond);
            animal.dropLeash();
            p.sendOverlayMessage(text("added",box.herd.size()));
        }
        box.setChanged();
    }

    static void update(ServerLevel level,CoopStorage box) {
        if (HallLayout.missing(level,box)!=null) return;
        var site=Coop.layout(box);
        if (!(level.getBlockEntity(site.at(-3,0,1)) instanceof HallInventory feed)) return;
        boolean yard=!level.isDarkOutside() && !level.isRaining();
        var inside=new AABB(site.at(-4,0,1)).minmax(new AABB(site.at(4,3,9)));
        var outside=new AABB(site.at(-4,0,11)).minmax(new AABB(site.at(4,3,17)));
        for (int i=0;i<8;i++) {
            var id=box.herd.get(i);
            var bed=HallLayout.bed(site,i);
            var animal=id==null ? null : level.getEntity(id);
            if (level.getBlockEntity(bed) instanceof CoopStorage plate) {
                if (id==null) plate.plate(0,"");
                else if (animal!=null) plate.plate(i+1,animal.getName().getString());
            }
            if (!(animal instanceof Animal a) || !a.isAlive() || a.isLeashed() || a.isPassenger() || !site.at(0,0,5).closerToCenterThan(a.position(),16)) continue;
            var bond=a.getData(Livestock.BOND.get());
            long day=Livestock.day(a);
            if (bond.fed()!=day && !feed.isEmpty() && (inside.contains(a.position()) || outside.contains(a.position()))) {
                var meal=feed.take(1);
                if (!meal.isEmpty()) a.setData(Livestock.BOND.get(),bond.feed(day,meal));
            }
            if (yard ? outside.contains(a.position()) : bed.closerToCenterThan(a.position(),1.15)) continue;
            var target=yard ? site.at((i%4)*2-3,0,13+i/4*2) : bed;
            a.getNavigation().moveTo(target.getX()+.5,target.getY(),target.getZ()+.5,1.1);
        }
    }
    static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof Animal a && supported(a) && a.level() instanceof ServerLevel level) {
            var tag=a.getPersistentData();
            if (tag.contains(HOME) && level.getBlockEntity(BlockPos.of(tag.getLongOr(HOME,0))) instanceof CoopStorage box
                    && box.herd.values().remove(a.getUUID())) box.setChanged();
        }
    }
}
