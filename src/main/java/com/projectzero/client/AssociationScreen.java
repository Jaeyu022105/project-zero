package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.materials.MaterialRules;
import com.projectzero.network.AssociationActionPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;

public class AssociationScreen extends Screen {
    private final BlockPos desk; private int tab;
    private static final int W=360,H=220;
    public AssociationScreen(BlockPos desk){super(Component.literal("Hunter Association"));this.desk=desk;}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float pt){super.renderBackground(g,mx,my,pt);int x=(width-W)/2,y=(height-H)/2;g.fill(x-2,y-2,x+W+2,y+H+2,0xff3fd0ff);g.fill(x,y,x+W,y+H,0xff071321);g.renderOutline(x,y,W,H,0xff3fd0ff);}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        super.render(g,mx,my,pt); int x=(width-W)/2,y=(height-H)/2;
        g.drawCenteredString(font,"HUNTER ASSOCIATION",width/2,y+12,0xffe7f8ff);
        g.drawString(font,"REGISTER",x+20,y+36,tab==0?0xff3fd0ff:0xff9bb0c0);g.drawString(font,"SELL",x+112,y+36,tab==1?0xff3fd0ff:0xff9bb0c0);g.drawString(font,"QUESTS",x+180,y+36,tab==2?0xff3fd0ff:0xff9bb0c0);
        g.fill(x+12,y+52,x+W-12,y+53,0xff24506a);
        if(tab==0){
            g.drawString(font,"Hunter rank: "+(ClientAssociationCache.registered()?ClientAssociationCache.rank():"Unregistered"),x+20,y+68,0xffd8efff);
            g.drawString(font,"Rank is based on your level.",x+20,y+86,0xff8fa9ba);
            button(g,x+20,y+112,170,25,!ClientAssociationCache.registered()?"REGISTER — FREE":ClientAssociationCache.hasLicense()?"LICENSE ACTIVE":"REISSUE (250 MARKS)");
        } else if(tab==1){
            g.drawString(font,"Select an inventory row to sell one item. Shift-click sells its stack.",x+20,y+60,0xff8fa9ba);
            button(g,x+232,y+54,108,22,"SELL ALL");
            var p=minecraft.player;
            if(p!=null) for(int i=0;i<Math.min(36,p.getInventory().getContainerSize());i++){
                ItemStack st=p.getInventory().getItem(i);int row=i/9,col=i%9;int sx=x+18+col*36,sy=y+82+row*29;
                g.fill(sx,sy,sx+32,sy+25,0xff102437);g.renderItem(st,sx+3,sy+4);
                int price=MaterialRules.sellValue(st.getItem()); if(price>0){g.drawString(font,"$"+price,sx+2,sy+26,0xff68e6ff); if(mx>=sx&&mx<sx+32&&my>=sy&&my<sy+25)g.renderTooltip(font,st,mx,my);}
            }
        } else {
            var p=minecraft.player;
            if(p!=null){var rank=com.projectzero.association.HunterRank.valueOf(ClientAssociationCache.rank());var eligible=com.projectzero.association.QuestTemplate.STARTERS.stream().filter(q->q.minimumRank().ordinal()<=rank.ordinal()).toList();int day=(int)(p.level().getGameTime()/24000L);int start=eligible.isEmpty()?0:Math.floorMod(day*3+p.getUUID().hashCode(),eligible.size());
                for(int i=0;i<Math.min(3,eligible.size());i++){var q=eligible.get((start+i)%eligible.size());int yy=y+62+i*34;g.drawString(font,q.type()+"  "+q.id().replace('_',' ')+"  "+q.count()+" · "+q.rewardMarks()+" Marks",x+20,yy,0xffd8efff);button(g,x+278,yy-5,60,20,"TAKE "+(i+1));}
            }
            g.drawString(font,"One active quest. Offers refresh each Minecraft day.",x+20,y+169,0xff8fa9ba);
            button(g,x+20,y+184,144,22,"DELIVER ACTIVE");button(g,x+176,y+184,164,22,"CLAIM COMPLETED");
        }
        g.drawString(font,"MARKS: "+ClientWalletCache.balance(),x+20,y+H-20,0xff64ddff);
    }
    private void button(GuiGraphics g,int x,int y,int w,int h,String label){g.fill(x,y,x+w,y+h,0xff10283b);g.renderOutline(x,y,w,h,0xff3fd0ff);g.drawCenteredString(font,label,x+w/2,y+8,0xffe7f8ff);}
    @Override public boolean mouseClicked(double mx,double my,int button){if(button!=0)return super.mouseClicked(mx,my,button);int x=(width-W)/2,y=(height-H)/2;
        if(my>=y+28&&my<y+50){if(mx<x+105)tab=0;else if(mx<x+170)tab=1;else tab=2;return true;}
        if(tab==0&&mx>=x+20&&mx<x+170&&my>=y+112&&my<y+140){ModNetwork.sendToServer(new AssociationActionPacket(desk,0,0,0));return true;}
        if(tab==1&&mx>=x+232&&mx<x+340&&my>=y+54&&my<y+76){ModNetwork.sendToServer(new AssociationActionPacket(desk,2,0,64));return true;}
        if(tab==1){int col=(int)((mx-(x+18))/36),row=(int)((my-(y+82))/29);if(col>=0&&col<9&&row>=0&&row<4){int slot=row*9+col;ModNetwork.sendToServer(new AssociationActionPacket(desk,1,slot,hasShiftDown()?64:1));return true;}}
        if(tab==2&&my>=y+57&&my<y+160&&mx>=x+278&&mx<x+340){int index=(int)((my-(y+62))/34);ModNetwork.sendToServer(new AssociationActionPacket(desk,3,index,0));return true;}
        if(tab==2&&my>=y+184&&my<y+207){ModNetwork.sendToServer(new AssociationActionPacket(desk,mx<x+170?4:5,0,0));return true;}
        return super.mouseClicked(mx,my,button);}
    @Override public boolean isPauseScreen(){return false;}
}
