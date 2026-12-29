package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.*;

public final class Livestock {
    private static final DeferredRegister<AttachmentType<?>> DATA = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, PassatemposKt.MOD_ID);
    static final int MEAL=15, RICH_MEAL=25;
    record Bond(UUID owner, boolean farm, int points, long pet, long fed) {
        static final Bond NONE = new Bond(new UUID(0,0),false,0,Long.MIN_VALUE,Long.MIN_VALUE);
        static final Codec<Bond> CODEC = RecordCodecBuilder.create(b -> b.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Bond::owner),
            Codec.BOOL.fieldOf("farm").forGetter(Bond::farm),
            Codec.intRange(0,1000).fieldOf("points").forGetter(Bond::points),
            Codec.LONG.fieldOf("pet").forGetter(Bond::pet),
            Codec.LONG.fieldOf("fed").forGetter(Bond::fed)).apply(b,Bond::new));
        SeedQuality quality() {
            return points>=800 ? SeedQuality.PURPLE : points>=400 ? SeedQuality.YELLOW : SeedQuality.GRAY;
        }
        Bond care(long day, boolean food) { return care(day,food,food ? MEAL : 10); }
        Bond care(long day, boolean food, int gain) {
            if ((food ? fed : pet) == day) return this;
            return new Bond(owner,farm,Math.min(1000,points+gain),food?pet:day,food?day:fed);
        }
        Bond feed(long day, ItemStack meal) { return care(day,true,meal.is(Garden.FEED.get()) ? RICH_MEAL : MEAL); }
        Bond bind(UUID player, FarmRegistry data) {
            if (!equals(NONE) && (!farm || data.exists(owner))) return this;
            return new Bond(player,false,points,pet,fed);
        }
        Bond keptBy(UUID player) { return new Bond(player,false,points,pet,fed); }
        boolean allows(UUID player, FarmRegistry data) {
            if (!farm) return owner.equals(player);
            var group=data.current(player);
            return group!=null && owner.equals(group.id());
        }
    }
    static final DeferredHolder<AttachmentType<?>,AttachmentType<Bond>> BOND = DATA.register("friendship", () ->
        AttachmentType.builder(() -> Bond.NONE).serialize(Bond.CODEC.fieldOf("bond"))
            .sync(ByteBufCodecs.fromCodec(Bond.CODEC)).build());

    public static void register(IEventBus bus) {
        DATA.register(bus);
        NeoForge.EVENT_BUS.addListener(Livestock::pet);
    }

    public static boolean supported(Entity e) {
        var type=e.getType();
        return type==EntityType.CHICKEN || type==EntityType.COW || type==EntityType.SHEEP || type==EntityType.GOAT;
    }
    static long day(Entity animal) { return Math.floorDiv(animal.level().getOverworldClockTime(),24000L); }

    private static void pet(PlayerInteractEvent.EntityInteract event) {
        var player=event.getEntity();
        if (event.getHand()!=InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() ||
            !player.isShiftKeyDown() || player.isSpectator() || !supported(event.getTarget())) return;
        if (player instanceof ServerPlayer server) care(event.getTarget(),server,ItemStack.EMPTY);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
    public static void care(Entity animal, ServerPlayer player, ItemStack meal) {
        boolean food=!meal.isEmpty();
        if (!supported(animal) || !animal.isAlive() || player.isSpectator()) return;
        var data=FarmDesk.registry(player);
        Bond old=animal.getData(BOND.get());
        Bond bound=old.bind(player.getUUID(),data);
        var home = data.home(animal.getUUID());
        var group = data.current(player.getUUID());
        if (home == null ? !bound.allows(player.getUUID(),data) : group==null || !home.farm().equals(group.id())) {
            player.sendOverlayMessage(Component.translatable("animal.passatempos.other"));
            return;
        }
        Bond next=food ? bound.feed(day(animal),meal) : bound.care(day(animal),false);
        if (!old.equals(next)) animal.setData(BOND.get(),next);
        if (bound==next) {
            player.sendOverlayMessage(Component.translatable("animal.passatempos.done"));
            return;
        }
        if (!food) player.level().sendParticles(ParticleTypes.HEART,animal.getX(),animal.getY()+animal.getBbHeight(),animal.getZ(),3,.2,.1,.2,.01);
        player.sendOverlayMessage(Component.translatable("animal.passatempos.progress",next.points(),next.points()-old.points()));
    }

    public static boolean product(Item item) {
        return item==Items.MILK_BUCKET || item==Items.EGG || item==Items.BLUE_EGG || item==Items.BROWN_EGG ||
            item.builtInRegistryHolder().is(ItemTags.WOOL);
    }
    public static List<Item> products() {
        var products=new ArrayList<Item>(List.of(Items.MILK_BUCKET,Items.EGG,Items.BLUE_EGG,Items.BROWN_EGG));
        for (var color : DyeColor.values()) products.add(BuiltInRegistries.ITEM.getValue(
            net.minecraft.resources.Identifier.withDefaultNamespace(color.getName()+"_wool")));
        return products;
    }
    public static ItemStack grade(Entity animal, ItemStack product) {
        if (supported(animal) && product(product.getItem())) {
            var quality=animal.getData(BOND.get()).quality();
            if (quality!=SeedQuality.GRAY) product.set(Passatempos.Companion.getSeedQuality().get(),quality);
        }
        return product;
    }
    static int units(SeedQuality quality) { return 10/quality.getMultiplier(); }

    public static List<Component> details(Entity animal) {
        if (!supported(animal)) return List.of();
        Bond bond=animal.getData(BOND.get());
        int count=bond.points()/100;
        var quality=bond.quality();
        long today=day(animal);
        return List.of(Component.literal("♥".repeat(count)).withColor(0xff7777)
                .append(Component.literal("♡".repeat(10-count)).withColor(0xddd4bf))
                .append(Component.literal(" "+bond.points()+"/1000").withColor(0xffecbd)),
            Component.translatable("passatempos.quality."+quality.getSerializedName()).withColor(quality.getColor()),
            Component.translatable("animal.passatempos.daily",mark(bond.pet()==today),mark(bond.fed()==today)));
    }
    private static Component mark(boolean done) {
        return Component.literal(done?"✓":"–").withColor(done?0x93e792:0xe7bd83);
    }
}
