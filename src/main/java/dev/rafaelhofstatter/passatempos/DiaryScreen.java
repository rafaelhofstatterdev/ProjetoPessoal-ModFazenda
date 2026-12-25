package dev.rafaelhofstatter.passatempos;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class DiaryScreen extends SeedScreens.Panel<FoodDiary.Menu> {
    static final int ROWS = 6;
    private static final int PAPER = 0xffffedc6, COPPER = 0xffae653f, RED = 0xff943e32;
    private static final String[] FILTERS = {"all", "tried", "missing"};
    private int spread, filter, direction;
    private long started;

    DiaryScreen(FoodDiary.Menu menu, Inventory inv, Component title) {
        super(menu, inv, title, 312, 224);
    }

    // Leaf zero is the summary. Each later leaf continues the same list.
    static int lastSpread(int size) { return (size + ROWS - 1) / (2 * ROWS); }
    static int index(int leaf, int row) { return (leaf - 1) * ROWS + row; }

    private Component label(String key, Object... args) {
        return Component.translatable("diary.passatempos." + key, args);
    }
    private List<String> tasted() { return minecraft.player.getData(FoodDiary.TASTED.get()); }
    private List<Item> visibleFoods() {
        var known = tasted();
        return FoodDiary.foods().stream().filter(item -> filter == 0 ||
            known.contains(FoodDiary.key(item)) == (filter == 1)).toList();
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        int x = mx-leftPos, y = my-topPos;
        var foods = visibleFoods();
        int last = lastSpread(foods.size());
        spread = Math.min(spread, last);
        centered(g, title, 9, CREAM);
        g.fill(5,23,307,219,0xff67412c);
        for (int i=0; i<3; i++) {
            int a = 12+97*i;
            boolean hover = x>=a && x<a+94 && y>=26 && y<43;
            g.fill(a,26,a+94,43,filter==i ? LEAF : hover ? COPPER : 0xff906346);
            caption(g,label(FILTERS[i]),a+47,30,CREAM);
        }
        float elapsed = (System.nanoTime()-started)/300_000_000f;
        if (elapsed >= 1) direction = 0;
        int previous = spread-direction;
        int left = 2*(direction>0 ? previous : spread);
        int right = 2*(direction<0 ? previous : spread)+1;
        leaf(g,foods,left,10,x,y);
        leaf(g,foods,right,160,x,y);
        if (direction != 0) {
            // The outgoing side folds to the spine, then reveals the reverse.
            float scale = direction * (float)Math.cos(Math.PI*elapsed);
            if (Math.abs(scale) > .02f) {
                int moving = elapsed < .5f ? previous*2+(direction>0 ? 1:0) : spread*2+(direction<0 ? 1:0);
                g.pose().pushMatrix();
                g.pose().translate(scale>0 ? 160 : 152+142*scale,0);
                g.pose().scale(Math.abs(scale),1);
                leaf(g,foods,moving,0,-1,-1);
                g.pose().popMatrix();
            }
        }
        for (int h=55;h<194;h+=27) {
            g.fill(149,h,163,h+4,INK);
            g.fill(149,h,163,h+2,0xffdfa669);
        }
        for (int i=0;i<2;i++) {
            int a = i==0 ? 11 : 270;
            boolean enabled = i==0 ? spread>0 : spread<last;
            g.fill(a,200,a+31,216,enabled ? (x>=a && x<a+31 && y>=200 ? COPPER : LEAF) : 0xff79543d);
            g.centeredText(font,i==0 ? "◀" : "▶",a+15,204,enabled ? CREAM : 0xffb7956a);
        }
        for (int start : new int[]{48,184}) {
            for (int col=0;col<20;col++) for (int row=0;row<3;row++) {
                int tint = (col+row)%2==1 ? 0xffd48c6a : row%2==0 ? RED : CREAM;
                int u=start+col*4, v=202+row*4;
                g.fill(u,v,u+4,v+4,tint);
            }
        }
        centered(g,Component.literal((spread+1)+" / "+(last+1)),204,CREAM);
    }

    private void leaf(GuiGraphicsExtractor g, List<Item> foods, int leaf, int x, int mx, int my) {
        g.fill(x,45,x+142,198,0xffcb9d66);
        g.fill(x,45,x+142,196,PAPER);
        int seam = x + (leaf%2==0 ? 138 : 0);
        g.fill(seam,45,seam+4,196,0xffe8c28c);
        if (leaf==0) {
            summary(g,x);
            return;
        }
        if (foods.isEmpty()) caption(g,label("empty"),x+71,115,INK);
        for (int row=0;row<ROWS;row++) {
            int i=index(leaf,row);
            if (i>=foods.size()) break;
            int y=49+row*24;
            Item food=foods.get(i);
            var stack=new ItemStack(food);
            boolean seen=tasted().contains(FoodDiary.key(food));
            boolean hover=mx>=x+5 && mx<x+137 && my>=y && my<y+23 && direction==0;
            g.fill(x+5,y,x+137,y+23,hover ? 0xffffd595 : row%2==0 ? 0xfff5dfb2 : PAPER);
            g.item(stack,x+7,y+3);
            var name=stack.getHoverName();
            float scale=Math.min(1f,94f/Math.max(1,font.width(name)));
            g.pose().pushMatrix();
            g.pose().translate(x+26,y+11-4*scale);
            g.pose().scale(scale,scale);
            g.text(font,name,0,0,INK,false);
            g.pose().popMatrix();
            if (seen) {
                g.fill(x+121,y+5,x+135,y+18,LEAF);
                g.fill(x+122,y+6,x+134,y+17,0xffdaebba);
                g.text(font,"✓",x+124,y+7,LEAF,false);
            }
            if (hover) g.setTooltipForNextFrame(font,stack,mx+leftPos,my+topPos);
        }
    }

    private void caption(GuiGraphicsExtractor g, Component text, int mid, int y, int color) {
        g.text(font,text,mid-font.width(text)/2,y,color,false);
    }

    private void summary(GuiGraphicsExtractor g, int x) {
        int count=tasted().size(), total=FoodDiary.foods().size(), bonus=FoodDiary.points(count);
        int mid=x+71;
        caption(g,label("summary"),mid,56,RED);
        g.fill(x+13,70,x+129,71,COPPER);
        caption(g,label("count",count,total),mid,81,INK);
        g.fill(x+15,96,x+127,103,0xffd4af76);
        g.fill(x+15,96,x+15+112*Math.min(count,total)/Math.max(1,total),103,LEAF);
        String hearts=bonus==1 ? "½" : bonus/2+(bonus%2==1 ? "½" : "");
        caption(g,label("hearts",hearts),mid,114,RED);
        caption(g,label("trio"),mid,137,INK);
        for(int i=0;i<3;i++) {
            int a=mid-29+i*21;
            g.fill(a,152,a+16,164,COPPER);
            g.fill(a+1,153,a+15,163,i<count%3 ? LEAF : CREAM);
        }
        caption(g,label("left",FoodDiary.remaining(count)),mid,176,LEAF);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button()!=0) return super.mouseClicked(e,twice);
        int x=(int)e.x()-leftPos, y=(int)e.y()-topPos;
        if (direction!=0) return true;
        if (y>=26 && y<43 && x>=12 && x<303 && (x-12)%97<94) {
            filter=(x-12)/97;
            spread=0;
            return true;
        }
        var foods=visibleFoods();
        if (y>=200 && y<216) {
            int step=x>=11 && x<42 ? -1 : x>=270 && x<301 ? 1 : 0;
            if (step!=0 && spread+step>=0 && spread+step<=lastSpread(foods.size())) {
                direction=step;
                spread+=step;
                started=System.nanoTime();
            }
            return true;
        }
        int side=x>=160 ? 1 : 0;
        int local=x-10-side*150;
        if (local>=5 && local<137 && y>=49 && y<193 && (y-49)%24<23) {
            int i=index(spread*2+side,(y-49)/24);
            if (i>=0 && i<foods.size() && !DiaryGuide.open(this,foods.get(i)))
                minecraft.player.sendOverlayMessage(label("unavailable"));
            return true;
        }
        return super.mouseClicked(e,twice);
    }
}
