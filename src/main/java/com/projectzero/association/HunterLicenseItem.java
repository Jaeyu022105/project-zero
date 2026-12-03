package com.projectzero.association;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import java.util.List;
public class HunterLicenseItem extends Item {
 public HunterLicenseItem(Properties p){super(p);}
 @Override public void appendHoverText(ItemStack s,TooltipContext l,List<Component> out,TooltipFlag f){super.appendHoverText(s,l,out,f);String owner=s.get(ModDataComponents.LICENSE_NAME.get());String rank=s.get(ModDataComponents.LICENSE_RANK.get());if(owner!=null)out.add(Component.translatable("item.projectzero.hunter_license.owner",owner));if(rank!=null)out.add(Component.translatable("item.projectzero.hunter_license.rank",rank));out.add(Component.translatable("item.projectzero.hunter_license.day",s.getOrDefault(ModDataComponents.LICENSE_DAY.get(),0L)));}
}
