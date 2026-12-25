package dev.rafaelhofstatter.passatempos;

import dev.rafaelhofstatter.passatempos.FarmRegistry.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import static dev.rafaelhofstatter.passatempos.FarmDesk.text;

final class FarmScreen extends SeedScreens.Panel<FarmDesk.Menu> {
    private static final int[] COLORS = {0xff446241,0xff973e37,0xff48658a,0xff915533,0xff6e4e76,0xff38766d};
    private final Farm farm;
    private EditBox name, player;
    private int crest, row;
    private Action confirm;

    FarmScreen(FarmDesk.Menu menu, Inventory inv, Component title) {
        super(menu, inv, title, 304, 226);
        farm = menu.joined ? menu.view.getFirst() : null;
        crest = farm == null ? 0 : farm.crest();
    }
    private int size() {
        return farm == null ? menu.view.size() : farm.members().size()+farm.invited().size();
    }
    private boolean pending() { return farm!=null && row>=farm.members().size(); }
    private int index() { return pending() ? row-farm.members().size() : row; }
    private void send(Action action) {
        String value = action==Action.INVITE ? player.getValue() : name==null ? "" : name.getValue();
        ClientPacketDistributor.sendToServer(new FarmDesk.Request(menu.containerId,action,index(),value,crest));
    }
    private void button(int x,int y,int width,String key,Runnable click) {
        var label=key.length()==1 ? Component.literal(key) : text(key);
        addRenderableWidget(Button.builder(label,b -> click.run()).bounds(leftPos+x,topPos+y,width,18).build());
    }
    private EditBox field(int x,int y,int width,int max,String hint) {
        var box=addRenderableWidget(new EditBox(font,leftPos+x,topPos+y,width,16,text(hint)));
        box.setMaxLength(max);
        box.setHint(text(hint));
        return box;
    }
    private void ask(Action action) { confirm=action; rebuildWidgets(); }

    @Override protected void init() {
        super.init();
        if (confirm!=null) {
            button(35,148,110,"cancel",()->ask(null));
            button(159,148,110,"confirm",()->send(confirm));
            return;
        }
        if (!menu.joined || menu.owner) {
            name=field(90,38,200,24,"name");
            if (farm!=null) name.setValue(farm.name());
            button(90,60,22,"<",()->crest=Math.floorMod(crest-1,FarmRegistry.CRESTS));
            button(164,60,22,">",()->crest=(crest+1)%FarmRegistry.CRESTS);
            button(190,60,101,menu.joined?"save":"create",()->send(menu.joined?Action.EDIT:Action.CREATE));
        }
        if (menu.owner) {
            player=field(15,104,172,16,"player");
            button(191,103,99,"invite",()->send(Action.INVITE));
        }
        if (size()>1) {
            button(12,141,20,"<",()->move(-1));
            button(272,141,20,">",()->move(1));
        }
        if (size()>0 && !menu.joined) {
            button(12,164,137,"accept",()->send(Action.ACCEPT));
            button(155,164,137,"decline",()->send(Action.DECLINE));
        } else if (size()>0 && menu.owner) {
            if (pending()) button(12,164,280,"revoke",()->ask(Action.REVOKE));
            else {
                button(12,164,137,"remove",()->ask(Action.REMOVE));
                button(155,164,137,"transfer",()->ask(Action.TRANSFER));
            }
        }
        button(12,192,90,"refresh",()->send(Action.REFRESH));
        if (menu.joined && (!menu.owner || farm.members().isEmpty()))
            button(175,192,117,menu.owner?"close":"leave",()->ask(menu.owner?Action.CLOSE:Action.LEAVE));
    }
    private void move(int delta) {
        String draft=name==null?"":name.getValue(), target=player==null?"":player.getValue();
        row=Math.floorMod(row+delta,size());
        rebuildWidgets();
        if (name!=null) name.setValue(draft);
        if (player!=null) player.setValue(target);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (getFocused() instanceof EditBox box && box.isFocused() && e.key()!=256)
            return box.keyPressed(e) || minecraft.options.keyInventory.matches(e);
        return super.keyPressed(e);
    }
    private void line(GuiGraphicsExtractor g, Component caption, int mid,int y,int width,int color) {
        float scale=Math.min(1f,width/(float)Math.max(1,font.width(caption)));
        g.pose().pushMatrix();
        g.pose().translate(mid-font.width(caption)*scale/2,y);
        g.pose().scale(scale,scale);
        g.text(font,caption,0,0,color,false);
        g.pose().popMatrix();
    }
    private void shield(GuiGraphicsExtractor g) {
        int tint=COLORS[crest];
        for(int y=0;y<53;y++) {
            int inset=Math.max(0,y-32);
            g.fill(20+inset,31+y,73-inset,32+y,0xffaa6338);
            if(y>2 && y<50) g.fill(23+inset,31+y,70-inset,32+y,tint);
        }
        var icon=switch(crest) {
            case 1 -> Items.APPLE;
            case 2 -> Items.FEATHER;
            case 3 -> Items.HONEYCOMB;
            case 4 -> Items.ALLIUM;
            case 5 -> Items.OAK_SAPLING;
            default -> Items.WHEAT;
        };
        g.pose().pushMatrix();
        g.pose().translate(30,39);
        g.pose().scale(2,2);
        g.item(icon.getDefaultInstance(),0,0);
        g.pose().popMatrix();
    }
    private String selected() {
        if (farm==null) {
            var offer=menu.view.get(row);
            return offer.name()+" · "+offer.founder().name();
        }
        return (pending()?farm.invited():farm.members()).get(index()).name();
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
        centered(g,title,9,CREAM);
        if (confirm!=null) {
            centered(g,text("ask_"+confirm.name().toLowerCase(java.util.Locale.ROOT)),58,INK);
            line(g,Component.literal(confirm==Action.CLOSE || confirm==Action.LEAVE ? farm.name() : selected()),152,83,266,LEAF);
            centered(g,text("personal"),115,INK);
            return;
        }
        shield(g);
        if (!menu.joined || menu.owner) {
            g.text(font,text(menu.joined?"founder":"register"),89,26,LEAF,false);
            line(g,Component.literal((crest+1)+" / "+FarmRegistry.CRESTS),138,65,48,INK);
        } else {
            line(g,Component.literal(farm.name()),189,42,200,LEAF);
            line(g,text("member"),189,63,180,INK);
        }
        g.fill(11,85,293,99,0xfff9e6bf);
        line(g,menu.message.isEmpty() ? (farm==null ? text("one") : text("roster",farm.founder().name(),1+farm.members().size()))
            : text(menu.message),152,88,274,menu.message.isEmpty() || menu.message.equals("ok") ? LEAF : 0xff9d3427);
        if (!menu.owner) centered(g,text(menu.joined?"team":"offers"),109,INK);
        g.fill(11,125,293,139,LEAF);
        int count = farm==null ? size() : pending() ? farm.invited().size() : farm.members().size();
        line(g,text(farm==null?"invites":size()>0 && pending()?"waiting":"members",count==0?0:index()+1,count),152,128,270,CREAM);
        line(g,size()==0 ? text(menu.joined?"alone":"none") : Component.literal(selected()),152,146,230,INK);
        if (menu.joined && !menu.owner) centered(g,text("personal"),168,INK);
    }
}
