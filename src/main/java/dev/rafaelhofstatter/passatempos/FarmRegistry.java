package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.*;

final class FarmRegistry extends SavedData {
    static final int CRESTS = 6;
    record Person(UUID id, String name) {
        static final Codec<Person> CODEC = RecordCodecBuilder.create(b -> b.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Person::id),
            Codec.STRING.fieldOf("name").forGetter(Person::name)).apply(b, Person::new));
    }
    record Farm(UUID id, String name, int crest, Person founder, List<Person> members, List<Person> invited) {
        static final Codec<Farm> CODEC = RecordCodecBuilder.create(b -> b.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Farm::id),
            Codec.STRING.fieldOf("name").forGetter(Farm::name),
            Codec.intRange(0, CRESTS-1).fieldOf("crest").forGetter(Farm::crest),
            Person.CODEC.fieldOf("founder").forGetter(Farm::founder),
            Person.CODEC.listOf().fieldOf("members").forGetter(Farm::members),
            Person.CODEC.listOf().fieldOf("invited").forGetter(Farm::invited)).apply(b, Farm::new));
        Farm {
            members = List.copyOf(members);
            invited = List.copyOf(invited);
        }
        boolean owns(UUID player) { return founder.id.equals(player); }
        boolean has(UUID player) { return owns(player) || contains(members, player); }
        boolean offers(UUID player) { return contains(invited, player); }
        private boolean contains(List<Person> list, UUID player) {
            return list.stream().anyMatch(p -> p.id.equals(player));
        }
        Farm roster(List<Person> group, List<Person> pending) {
            return new Farm(id, name, crest, founder, group, pending);
        }
    }
    static final Codec<FarmRegistry> CODEC = RecordCodecBuilder.create(b -> b.group(
        Farm.CODEC.listOf().fieldOf("farms").forGetter(r -> r.farms),
        Roost.CODEC.listOf().optionalFieldOf("roosts",List.of()).forGetter(r -> List.copyOf(r.roosts.values()))
    ).apply(b,FarmRegistry::new));

    // Membership is separate from the permanent personal bond, even for unloaded hens.
    record Roost(UUID hen, Person keeper, UUID farm, String dimension, net.minecraft.core.BlockPos controller, int slot) {
        static final Codec<Roost> CODEC = RecordCodecBuilder.create(b -> b.group(
            UUIDUtil.CODEC.fieldOf("hen").forGetter(Roost::hen),
            Person.CODEC.fieldOf("keeper").forGetter(Roost::keeper),
            UUIDUtil.CODEC.fieldOf("farm").forGetter(Roost::farm),
            Codec.STRING.fieldOf("dimension").forGetter(Roost::dimension),
            net.minecraft.core.BlockPos.CODEC.fieldOf("controller").forGetter(Roost::controller),
            Codec.intRange(0,5).fieldOf("slot").forGetter(Roost::slot)).apply(b,Roost::new));
    }
    private final Map<UUID,Roost> roosts = new HashMap<>();
    FarmRegistry(List<Farm> farms, List<Roost> homes) {
        this(farms);
        homes.forEach(h -> roosts.put(h.hen,h));
    }
    Roost home(UUID hen) { return roosts.get(hen); }
    List<Roost> flock(String dim, net.minecraft.core.BlockPos pos) {
        return roosts.values().stream().filter(h -> h.dimension.equals(dim) && h.controller.equals(pos)).toList();
    }
    boolean assign(Roost h) {
        var farm = current(h.keeper.id);
        if (farm == null || !farm.id.equals(h.farm) || home(h.hen)!=null ||
            flock(h.dimension,h.controller).stream().anyMatch(r -> r.slot==h.slot)) return false;
        roosts.put(h.hen,h);
        setDirty();
        return true;
    }
    void release(UUID hen) {
        if (roosts.remove(hen)!=null) setDirty();
    }
    static final SavedDataType<FarmRegistry> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID, "farms"), () -> new FarmRegistry(List.of()), CODEC);

    private final List<Farm> farms;
    FarmRegistry(List<Farm> entries) { farms = new ArrayList<>(entries); }
    boolean exists(UUID id) { return farms.stream().anyMatch(f -> f.id.equals(id)); }
    Farm current(UUID player) {
        return farms.stream().filter(f -> f.has(player)).findFirst().orElse(null);
    }
    List<Farm> invitations(UUID player) { return farms.stream().filter(f -> f.offers(player)).toList(); }

    private static List<Person> without(List<Person> list, UUID player) {
        return list.stream().filter(p -> !p.id.equals(player)).toList();
    }
    private void clearOffers(UUID player) {
        farms.replaceAll(f -> f.offers(player) ? f.roster(f.members, without(f.invited, player)) : f);
    }
    enum Action { CREATE, EDIT, INVITE, ACCEPT, DECLINE, REVOKE, REMOVE, TRANSFER, LEAVE, CLOSE, REFRESH }

    // The caller identifies the actor from the connection. Never trust a client role or list index.
    String apply(Person actor, Action action, UUID farmId, Person target, String input, int crest) {
        Farm mine = current(actor.id);
        if (action == Action.REFRESH) return "";
        if (action == Action.CREATE || action == Action.EDIT) {
            if (action == Action.CREATE && mine != null) return "joined";
            if (action == Action.EDIT && (mine == null || !mine.id.equals(farmId) || !mine.owns(actor.id))) return "denied";
            String name = input.strip().replaceAll(" +", " ");
            if (name.isEmpty() || name.length()>24 || name.indexOf('§')>=0 ||
                name.codePoints().anyMatch(c -> Character.isISOControl(c) || Character.getType(c)==Character.FORMAT)
                || crest<0 || crest>=CRESTS) return "invalid";
            if (farms.stream().anyMatch(f -> f != mine && f.name.equalsIgnoreCase(name))) return "taken";
            if (mine == null) {
                clearOffers(actor.id);
                farms.add(new Farm(UUID.randomUUID(), name, crest, actor, List.of(), List.of()));
            } else farms.set(farms.indexOf(mine), new Farm(mine.id,name,crest,actor,mine.members,mine.invited));
        } else if (action == Action.ACCEPT || action == Action.DECLINE) {
            Farm offer = invitations(actor.id).stream().filter(f -> f.id.equals(farmId)).findFirst().orElse(null);
            if (offer == null || mine != null) return "expired";
            var members = new ArrayList<>(offer.members);
            if (action == Action.ACCEPT) members.add(actor);
            farms.set(farms.indexOf(offer), offer.roster(members, without(offer.invited,actor.id)));
            if (action == Action.ACCEPT) clearOffers(actor.id);
        } else {
            if (mine == null || !mine.id.equals(farmId)) return "expired";
            if (action == Action.LEAVE && !mine.owns(actor.id)) {
                farms.set(farms.indexOf(mine), mine.roster(without(mine.members,actor.id),mine.invited));
            } else {
                if (!mine.owns(actor.id)) return "denied";
                int index = farms.indexOf(mine);
                switch (action) {
                    case INVITE -> {
                        if (target == null) return "offline";
                        if (current(target.id) != null) return "joined";
                        if (mine.offers(target.id)) return "pending";
                        var pending = new ArrayList<>(mine.invited);
                        pending.add(target);
                        farms.set(index,mine.roster(mine.members,pending));
                    }
                    case REVOKE -> {
                        if (target == null || !mine.offers(target.id)) return "expired";
                        farms.set(index,mine.roster(mine.members,without(mine.invited,target.id)));
                    }
                    case REMOVE, TRANSFER -> {
                        if (target == null || !mine.has(target.id) || mine.owns(target.id)) return "expired";
                        var members = new ArrayList<>(without(mine.members,target.id));
                        if (action == Action.TRANSFER) {
                            members.add(actor);
                            farms.set(index,new Farm(mine.id,mine.name,mine.crest,target,members,mine.invited));
                        } else farms.set(index,mine.roster(members,mine.invited));
                    }
                    case CLOSE -> {
                        if (!mine.members.isEmpty()) return "occupied";
                        farms.remove(index);
                    }
                    default -> { return "denied"; }
                }
            }
        }
        roosts.values().removeIf(h -> {
            var group = current(h.keeper.id);
            return group==null || !group.id.equals(h.farm);
        });
        setDirty();
        return "";
    }
}
