package com.projectzero.network;

import com.projectzero.association.AssociationService;
import com.projectzero.economy.WalletService;
import com.projectzero.materials.MaterialRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public record AssociationActionPacket(BlockPos desk,int action,int slot,int count) {
    public static void encode(AssociationActionPacket p,RegistryFriendlyByteBuf b){b.writeBlockPos(p.desk);b.writeVarInt(p.action);b.writeVarInt(p.slot);b.writeVarInt(p.count);}
    public static AssociationActionPacket decode(RegistryFriendlyByteBuf b){return new AssociationActionPacket(b.readBlockPos(),b.readVarInt(),b.readVarInt(),b.readVarInt());}
    public static void handle(AssociationActionPacket p,net.minecraftforge.event.network.CustomPayloadEvent.Context c){c.enqueueWork(()->run(p,c.getSender()));c.setPacketHandled(true);}
    private static void run(AssociationActionPacket a,ServerPlayer p){
        if(p==null||a.action<0||a.action>5||!p.serverLevel().getBlockState(a.desk).is(ModBlocks.ASSOCIATION_DESK.get())||p.distanceToSqr(a.desk.getX()+.5,a.desk.getY()+.5,a.desk.getZ()+.5)>64)return;
        if(a.action==0){if(!AssociationService.registered(p)) AssociationService.register(p); else if(!AssociationService.hasLicense(p)) AssociationService.reissue(p); AssociationService.sync(p);return;}
        if(!AssociationService.hasLicense(p))return;
        if(a.action==1){ long total=sell(p,a.slot,a.count); if(total>0)WalletService.pay(p,total); }
        if(a.action==2){ long total=0; for(int i=0;i<p.getInventory().getContainerSize();i++) total+=sell(p,i,64); if(total>0)WalletService.pay(p,total); }
        if(a.action==3){com.projectzero.association.QuestService.accept(p,a.slot);}
        if(a.action==4){com.projectzero.association.QuestService.deliver(p);}
        if(a.action==5){com.projectzero.association.QuestService.turnIn(p);}
    }
    private static long sell(ServerPlayer p,int slot,int count){if(slot<0||slot>=p.getInventory().getContainerSize())return 0;ItemStack stack=p.getInventory().getItem(slot);int base=MaterialRules.sellValue(stack.getItem());if(base<=0)return 0;int n=Math.min(Math.max(1,count),stack.getCount());int price=com.projectzero.association.AssociationRules.sellPrice(base,com.projectzero.association.AssociationService.rank(p));long total=(long)price*n;if(total>0)stack.shrink(n);return total;}
}
