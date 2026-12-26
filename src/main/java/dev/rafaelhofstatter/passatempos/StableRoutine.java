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
    static void interact(ServerPlayer p,CoopStorage box) {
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
        if (box.herd.remove(animal.getUUID())) {
            tag.remove(HOME);
            animal.getNavigation().stop();
            p.sendOverlayMessage(text("removed",box.herd.size()));
        } else {
            if (box.herd.size()>=8) { p.sendOverlayMessage(text("full")); return; }
            if (tag.contains(HOME)) {
                var previous=BlockPos.of(tag.getLongOr(HOME,0));
                if (!level.hasChunkAt(previous) || level.getBlockEntity(previous) instanceof CoopStorage old && old.herd.contains(animal.getUUID())) {
                    p.sendOverlayMessage(text("other")); return;
                }
            }
            box.herd.add(animal.getUUID());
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
        if (!(level.getBlockEntity(site.at(-3,0,2)) instanceof HallInventory feed)) return;
        boolean yard=!level.isDarkOutside() && !level.isRaining();
        var inside=new AABB(site.at(-4,0,1)).minmax(new AABB(site.at(4,3,9)));
        var outside=new AABB(site.at(-4,0,11)).minmax(new AABB(site.at(4,3,17)));
        for (int i=0;i<box.herd.size();i++) {
            if (!(level.getEntity(box.herd.get(i)) instanceof Animal a) || !a.isAlive() || a.isLeashed() || a.isPassenger()) continue;
            var bond=a.getData(Livestock.BOND.get());
            long day=Livestock.day(a);
            if (bond.fed()!=day && !feed.isEmpty() && (inside.contains(a.position()) || outside.contains(a.position()))) {
                if (!feed.take(1).isEmpty()) a.setData(Livestock.BOND.get(),bond.care(day,true));
            }
            if ((yard ? outside : inside).contains(a.position())) continue;
            var target=site.at((i%4)*2-3,0,(yard ? 13 : 4)+i/4*2);
            a.getNavigation().moveTo(target.getX()+.5,target.getY(),target.getZ()+.5,1.1);
        }
    }
    static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof Animal a && supported(a) && a.level() instanceof ServerLevel level) {
            var tag=a.getPersistentData();
            if (tag.contains(HOME) && level.getBlockEntity(BlockPos.of(tag.getLongOr(HOME,0))) instanceof CoopStorage box
                    && box.herd.remove(a.getUUID())) box.setChanged();
        }
    }
}
