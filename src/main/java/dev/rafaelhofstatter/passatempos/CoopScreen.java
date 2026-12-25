package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class CoopScreen extends SeedScreens.Panel<CoopMenu> {
    private static final int ROW = 27, TOP = 48;

    CoopScreen(CoopMenu menu, Inventory inv, Component title) {
        super(menu,inv,title,360,238);
    }

    private void send(CoopMenu.Action action,int slot) {
        ClientPacketDistributor.sendToServer(new CoopMenu.Request(menu.containerId,action,slot));
    }

    @Override protected void init() {
        super.init();
        var view=menu.view;
        if (!view.registered()) {
            var link=addRenderableWidget(Button.builder(Coop.text("link"),b -> send(CoopMenu.Action.LINK,0))
                .bounds(leftPos+100,topPos+112,160,20).build());
            link.active=!view.farm().isEmpty() && view.missing().isEmpty();
        } else if (view.nest()>=0 && view.candidate()!=null) {
            var add=addRenderableWidget(Button.builder(Coop.text("confirm"),b -> send(CoopMenu.Action.ADD,view.nest()))
                .bounds(leftPos+100,topPos+178,160,20).build());
            add.active=view.member() && view.at(view.nest())==null && view.missing().isEmpty();
        } else if (view.member()) {
            for (var hen : view.hens()) if (hen.mine())
                addRenderableWidget(Button.builder(Coop.text("remove"),b -> send(CoopMenu.Action.REMOVE,hen.slot()))
                    .bounds(leftPos+294,topPos+TOP+hen.slot()*ROW+4,56,18).build());
        }
        addRenderableWidget(Button.builder(Coop.text("refresh"),b -> send(CoopMenu.Action.REFRESH,0))
            .bounds(leftPos+290,topPos+214,60,18).build());
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
        g.centeredText(font,title,imageWidth/2,9,CREAM);
        var view=menu.view;
        var head=!view.registered() ? Coop.text("unlinked") : view.member() ? Coop.text("farm",view.farm()) : Coop.text("otherfarm");
        centered(g,head,28,LEAF);
        if (!view.missing().isEmpty()) centered(g,Coop.text("incomplete",view.missing()),38,0xff963d21);
        if (!view.registered()) {
            centered(g,Coop.text(view.farm().isEmpty() ? "nofarm" : "linkhint"),96,INK);
        } else if (view.nest()>=0 && view.candidate()!=null) {
            var hen=view.candidate();
            centered(g,Coop.text("add",view.nest()+1),56,INK);
            portrait(g,hen.entity(),152,60,208,124,52,mx,my);
            centered(g,Coop.name(view.nest()+1,hen.name()),130,INK);
            centered(g,Component.literal(hearts(hen.points())+"  "+hen.points()+"/1000"),142,0xff973e37);
            centered(g,Coop.text(view.at(view.nest())==null ? "shared" : "occupied"),158,INK);
        } else if (view.member()) {
            for (int i=0;i<6;i++) row(g,i,view.at(i),mx,my);
        }
        if (!view.message().isEmpty()) g.text(font,Coop.text("result."+view.message()),12,219,INK,false);
    }

    private void row(GuiGraphicsExtractor g,int slot,CoopMenu.Hen hen,int mx,int my) {
        int y=TOP+slot*ROW;
        g.fill(10,y,350,y+ROW-2,slot%2==0 ? 0x30ffffff : 0x18000000);
        if (hen==null) {
            g.text(font,Coop.text("free",slot+1),42,y+9,0xff7d6648,false);
            return;
        }
        portrait(g,hen.entity(),11,y,39,y+ROW-2,24,mx,my);
        g.text(font,font.plainSubstrByWidth(Coop.name(slot+1,hen.name()).getString(),92),42,y+3,INK,false);
        g.text(font,font.plainSubstrByWidth(Coop.text("keeper",hen.keeper()).getString(),92),42,y+14,0xff7d6648,false);
        if (hen.points()>=0) {
            g.text(font,hearts(hen.points()),138,y+3,0xff973e37,false);
            g.text(font,Coop.text("care",mark(hen.pet()),mark(hen.fed())),138,y+14,INK,false);
        }
        g.text(font,font.plainSubstrByWidth(Coop.text("status."+hen.status()).getString(),hen.mine() ? 50 : 102),
            240,y+9,hen.status().equals("ready")||hen.status().equals("sleep") ? LEAF : 0xff963d21,false);
    }

    // InventoryScreen clips to the rectangle in screen space, while labels are drawn relative to the panel.
    private void portrait(GuiGraphicsExtractor g,int id,int x0,int y0,int x1,int y1,int size,int mx,int my) {
        if (id>=0 && minecraft.level.getEntity(id) instanceof LivingEntity entity) {
            g.pose().pushMatrix();
            g.pose().translate(-leftPos,-topPos);
            InventoryScreen.extractEntityInInventoryFollowsMouse(g,leftPos+x0,topPos+y0,leftPos+x1,topPos+y1,
                size,.1f,mx,my,entity);
            g.pose().popMatrix();
        } else g.item(Items.EGG.getDefaultInstance(),(x0+x1)/2-8,(y0+y1)/2-8);
    }

    private static String hearts(int points) {
        int count=points/100;
        return "♥".repeat(count)+"♡".repeat(10-count);
    }
    private static String mark(boolean done) { return done ? "✓" : "–"; }
}
