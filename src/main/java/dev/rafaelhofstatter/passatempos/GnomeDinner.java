package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.*;

/** Easter egg: a dish left on a table near the mine is gone by morning, with a thank-you note in its place. The guide only hints at it. */
final class GnomeDinner {
    /** Dinner is at midnight; sleeping through it counts. */
    static final long MIDNIGHT = 18000;
    static final int LINES = 4;
    /** Bit in {@link GnomeGift.Visits#found}, apart from the ones used by the keepsakes. */
    static final int THANKED = 1 << 16;

    static final DeferredBlock<Prize> TABLE = Rural.BLOCKS.registerBlock("gnome_table", p -> new Prize(p, Block.box(1, 0, 1, 15, 9, 15)));
    static final DeferredItem<Letter> LETTER = Rural.ITEMS.registerItem("gnome_note", Letter::new);
    static final DeferredHolder<DataComponentType<?>, DataComponentType<Thanks>> THANKS = SeedShop.DATA.registerComponentType("gnome_thanks",
        b -> b.persistent(Thanks.CODEC).networkSynchronized(Thanks.STREAM));

    static void init() {}

    private static class Menu {
        /** What each gnome loves, in the order they move in: pizza, cabbage soup, berry pie and cornbread. */
        static final List<Item> FAVORITES = Stream.of("farm_pizza", "cabbage_soup", "berry_pie", "cornbread").map(Menu::dish).toList();
        static final Set<Item> DISHES = new HashSet<>(List.of(Garden.ROASTED.get(), Garden.SALAD.get(), Items.BREAD, Items.BAKED_POTATO,
            Items.BEETROOT_SOUP, Items.RABBIT_STEW, Items.PUMPKIN_PIE, Items.COOKIE));
        static { for (var dish : Kitchen.MENU) DISHES.add(dish.food().get()); }
        private static Item dish(String name) {
            return Kitchen.MENU.stream().map(d -> (Item) d.food().get()).filter(i -> BuiltInRegistries.ITEM.getKey(i).getPath().equals(name)).findFirst().orElseThrow();
        }
    }
    static List<Item> favorites() { return Menu.FAVORITES; }
    /** Raw crops and drinks stay on the table. */
    static boolean dish(Item item) { return Menu.DISHES.contains(item); }

    record Thanks(Item dish, int gnome, int line) {
        static final Codec<Thanks> CODEC = RecordCodecBuilder.create(b -> b.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("dish").forGetter(Thanks::dish),
            Codec.intRange(0, GnomeMine.MAX_GNOMES - 1).fieldOf("gnome").forGetter(Thanks::gnome),
            Codec.intRange(0, LINES - 1).fieldOf("line").forGetter(Thanks::line)).apply(b, Thanks::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Thanks> STREAM = StreamCodec.composite(ByteBufCodecs.registry(Registries.ITEM), Thanks::dish,
            ByteBufCodecs.VAR_INT, Thanks::gnome, ByteBufCodecs.VAR_INT, Thanks::line, Thanks::new);
        boolean favorite() { return favorites().get(gnome) == dish; }
        Component message() {
            return favorite() ? GnomeGift.text("favorite." + gnome) : GnomeGift.text("thanks." + line, Component.translatable(dish.getDescriptionId()));
        }
    }

    /** Picks the dish to eat among those served and who writes back. Residents look for their favorite first. Returns the index, or -1. */
    static int choose(List<Item> served, int gnomes) {
        for (int i = 0; i < served.size(); i++) if (favorites().subList(0, gnomes).contains(served.get(i))) return i;
        for (int i = 0; i < served.size(); i++) if (dish(served.get(i))) return i;
        return -1;
    }
    static Thanks thank(Item dish, int gnomes, Random random) {
        int fan = favorites().indexOf(dish);
        return new Thanks(dish, fan >= 0 && fan < gnomes ? fan : random.nextInt(gnomes), random.nextInt(LINES));
    }
    static long night(long clock) { return Math.floorDiv(clock - MIDNIGHT, 24000L); }

    /** One dish a night for the whole mine. */
    static void update(ServerLevel level, CoopStorage mine, int gnomes) {
        long night = night(level.getOverworldClockTime());
        if (mine.dined == night) return;
        boolean moved = mine.dined != Long.MIN_VALUE;
        mine.dined = night;
        mine.setChanged();
        if (moved) serve(level, mine, gnomes);
    }
    private static void serve(ServerLevel level, CoopStorage mine, int gnomes) {
        record Place(Rural.Sample table, int slot) {}
        var places = new ArrayList<Place>();
        for (var pos : GnomeMine.garden(mine))
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Rural.TABLE.get()) && level.getBlockEntity(pos) instanceof Rural.Sample table)
                for (int i = 0; i < table.items.size(); i++) if (!table.items.get(i).isEmpty()) places.add(new Place(table, i));
        int pick = choose(places.stream().map(p -> p.table.items.get(p.slot).getItem()).toList(), gnomes);
        if (pick < 0) return;
        var place = places.get(pick);
        var note = new ItemStack(LETTER.get());
        note.set(THANKS.get(), thank(place.table.items.get(place.slot).getItem(), gnomes, new Random(level.getRandom().nextLong())));
        place.table.set(place.slot, note);
        level.playSound(null, place.table.getBlockPos(), SoundEvents.GENERIC_EAT.value(), SoundSource.BLOCKS, .5f, 1.6f);
    }

    /** Takes a note from the table and reads it. */
    static boolean collect(Player player, Rural.Sample table, int slot) {
        var note = table.items.get(slot);
        if (!note.is(LETTER.get())) return false;
        if (player instanceof ServerPlayer p) {
            table.set(slot, ItemStack.EMPTY);
            read(p, note);
        }
        return true;
    }
    /** The first note each player reads comes with the gnomes' own table. */
    private static void read(ServerPlayer p, ItemStack note) {
        var thanks = note.get(THANKS.get());
        if (thanks == null) return;
        var visits = p.getData(GnomeGift.VISITS.get());
        var present = new ArrayList<ItemStack>();
        if ((visits.found() & THANKED) == 0) {
            present.add(new ItemStack(TABLE.get()));
            p.setData(GnomeGift.VISITS.get(), new GnomeGift.Visits(visits.week(), visits.found() | THANKED));
        }
        GnomeGift.give(p, new GnomeGift.Note(thanks.message(), thanks.gnome, present));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1.1f);
    }

    /** Only in hand when the table under it was broken. */
    static final class Letter extends Item {
        Letter(Properties p) { super(p.stacksTo(1)); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p) {
                var note = p.getItemInHand(hand).split(1);
                read(p, note);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
