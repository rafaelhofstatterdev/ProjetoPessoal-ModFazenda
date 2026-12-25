package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class CoopMenu extends AbstractContainerMenu {
    /** points is -1 while the hen is not loaded. */
    record Hen(int slot, String name, String keeper, int points, boolean pet, boolean fed, int entity, String status, boolean mine) {}
    record View(int nest, boolean registered, boolean member, String farm, String missing, Hen candidate, String message, List<Hen> hens) {
        Hen at(int slot) { return hens.stream().filter(h -> h.slot()==slot).findFirst().orElse(null); }
        void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(nest);
            buf.writeBoolean(registered);
            buf.writeBoolean(member);
            buf.writeUtf(farm);
            buf.writeUtf(missing);
            buf.writeBoolean(candidate!=null);
            if (candidate!=null) write(buf,candidate);
            buf.writeUtf(message);
            buf.writeCollection(hens,(b,h) -> write((RegistryFriendlyByteBuf)b,h));
        }
        static View read(RegistryFriendlyByteBuf buf) {
            return new View(buf.readVarInt(),buf.readBoolean(),buf.readBoolean(),buf.readUtf(),buf.readUtf(),
                buf.readBoolean() ? hen(buf) : null,buf.readUtf(),
                buf.readList(b -> hen((RegistryFriendlyByteBuf)b)));
        }
        private static void write(RegistryFriendlyByteBuf buf,Hen h) {
            buf.writeVarInt(h.slot);
            buf.writeUtf(h.name);
            buf.writeUtf(h.keeper);
            buf.writeInt(h.points);
            buf.writeBoolean(h.pet);
            buf.writeBoolean(h.fed);
            buf.writeInt(h.entity);
            buf.writeUtf(h.status);
            buf.writeBoolean(h.mine);
        }
        private static Hen hen(RegistryFriendlyByteBuf buf) {
            return new Hen(buf.readVarInt(),buf.readUtf(),buf.readUtf(),buf.readInt(),buf.readBoolean(),
                buf.readBoolean(),buf.readInt(),buf.readUtf(),buf.readBoolean());
        }
    }

    final View view;
    private final BlockPos pos;
    private final UUID candidate;

    CoopMenu(int id, RegistryFriendlyByteBuf buf) {
        super(SeedShop.COOP_MENU.get(),id);
        view=View.read(buf);
        pos=null;
        candidate=null;
    }
    private CoopMenu(int id, BlockPos pos, View view, UUID candidate) {
        super(SeedShop.COOP_MENU.get(),id);
        this.pos=pos;
        this.view=view;
        this.candidate=candidate;
    }

    static void open(ServerPlayer p, CoopStorage box, int nest, Chicken led) {
        open(p,box,nest,led,"");
    }
    private static void open(ServerPlayer p, CoopStorage box, int nest, Chicken led, String message) {
        var view=view(p,box,nest,led,message);
        var pos=box.getBlockPos();
        var uuid=led==null ? null : led.getUUID();
        p.openMenu(new SimpleMenuProvider((id,inv,player) -> new CoopMenu(id,pos,view,uuid),
            SeedShop.COOP.get().getName()), view::write);
    }

    private static View view(ServerPlayer p, CoopStorage box, int nest, Chicken led, String message) {
        var l=p.level();
        var data=Coop.registry(l);
        var group=data.current(p.getUUID());
        boolean registered=box.farm!=null && data.exists(box.farm);
        boolean member=group!=null && registered && group.id().equals(box.farm);
        var site=Coop.layout(box);
        var missing=site.missing(l);
        var hens=new ArrayList<Hen>();
        if (member) for (var home : data.flock(Coop.dim(l),box.getBlockPos())) {
            var keeper=home.keeper().name();
            boolean mine=home.keeper().id().equals(p.getUUID());
            if (l.getEntity(home.hen()) instanceof Chicken hen) {
                var bond=hen.getData(Livestock.BOND.get());
                long day=Livestock.day(hen);
                var status=missing!=null ? "paused" : box.status.getOrDefault(home.hen(),"ready");
                hens.add(new Hen(home.slot(),Coop.custom(hen),keeper,bond.points(),bond.pet()==day,bond.fed()==day,
                    hen.getId(),status,mine));
            } else {
                var label=l.hasChunkAt(site.nest(home.slot())) &&
                    l.getBlockEntity(site.nest(home.slot())) instanceof CoopStorage plate ? plate.label : "";
                hens.add(new Hen(home.slot(),label,keeper,-1,false,false,-1,"away",mine));
            }
        }
        Hen next=null;
        if (led!=null) {
            var bond=led.getData(Livestock.BOND.get());
            long day=Livestock.day(led);
            next=new Hen(nest,Coop.custom(led),p.getGameProfile().name(),bond.points(),bond.pet()==day,bond.fed()==day,
                led.getId(),"ready",true);
        }
        return new View(nest,registered,member,group==null ? "" : group.name(),
            missing==null ? "" : missing.toShortString(),next,message,List.copyOf(hens));
    }

    enum Action { LINK, ADD, REMOVE, REFRESH }

    /** Every rule is checked again on the server; the client only names an action and a nest. */
    static String apply(ServerPlayer p, CoopStorage box, Action action, int slot, Chicken led) {
        var l=p.level();
        var data=Coop.registry(l);
        var group=data.current(p.getUUID());
        var site=Coop.layout(box);
        if (action==Action.REFRESH) return "";
        if (action==Action.REMOVE) {
            var home=data.flock(Coop.dim(l),box.getBlockPos()).stream().filter(h -> h.slot()==slot).findFirst().orElse(null);
            if (home==null) return "expired";
            if (!home.keeper().id().equals(p.getUUID())) return "keeper";
            data.release(home.hen());
            box.status.remove(home.hen());
            Coop.update(l,box);
            return "removed";
        }
        if (group==null) return "nofarm";
        if (site.missing(l)!=null) return "incomplete";
        if (action==Action.LINK) {
            if (box.farm!=null && data.exists(box.farm)) return "linked";
            box.farm=group.id();
            box.setChanged();
            return "ok";
        }
        if (box.farm==null || !box.farm.equals(group.id())) return "otherfarm";
        if (slot<0 || slot>5 || led==null || !led.isAlive() || led.getLeashHolder()!=p ||
            !site.interior().contains(led.position())) return "leash";
        if (led.isBaby()) return "baby";
        var bond=led.getData(Livestock.BOND.get());
        if (data.home(led.getUUID())!=null) return "registered";
        if (!bond.equals(Livestock.Bond.NONE) && !bond.allows(p.getUUID(),data)) return "owner";
        if (!data.assign(new FarmRegistry.Roost(led.getUUID(),FarmDesk.person(p),group.id(),Coop.dim(l),
            box.getBlockPos(),slot))) return "occupied";
        led.setData(Livestock.BOND.get(),bond.keptBy(p.getUUID()));
        led.dropLeash();
        Coop.update(l,box);
        return "added";
    }

    private CoopStorage box(ServerPlayer p) {
        if (pos==null || !stillValid(p)) return null;
        return Coop.control(p.level(),pos);
    }

    @Override public ItemStack quickMoveStack(Player player,int slot) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) {
        // Registration opens from a nest, up to the length of the house away from the controller.
        return pos==null || player.level().getBlockState(pos).is(SeedShop.COOP.get()) &&
            player.distanceToSqr(Vec3.atCenterOf(pos))<=144;
    }

    record Request(int menu, Action action, int slot) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID,"manage_coop"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of((buf,r) -> {
            buf.writeVarInt(r.menu);
            buf.writeEnum(r.action);
            buf.writeVarInt(r.slot);
        },buf -> new Request(buf.readVarInt(),buf.readEnum(Action.class),buf.readVarInt()));
        @Override public Type<Request> type() { return TYPE; }

        void handle(ServerPlayer p) {
            if (p.isSpectator() || !(p.containerMenu instanceof CoopMenu m) || m.containerId!=menu) return;
            var box=m.box(p);
            if (box==null) return;
            var led=m.candidate!=null && p.level().getEntity(m.candidate) instanceof Chicken hen ? hen : null;
            var result=apply(p,box,action,slot,led);
            boolean pending=!result.equals("added") && m.view.nest()>=0 && led!=null && led.getLeashHolder()==p;
            open(p,box,pending ? m.view.nest() : -1,pending ? led : null,result);
        }
    }
}
