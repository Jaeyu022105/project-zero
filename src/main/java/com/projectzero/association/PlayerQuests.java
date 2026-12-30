package com.projectzero.association;
import net.minecraft.nbt.CompoundTag;
public final class PlayerQuests {
 private PlayerQuests(){}
 public static final String KEY="projectzero:quests";
 public static String active(net.minecraft.world.entity.player.Player p){return p.getPersistentData().getCompound(KEY).getString("active");}
 public static int progress(net.minecraft.world.entity.player.Player p){return p.getPersistentData().getCompound(KEY).getInt("progress");}
 public static boolean complete(net.minecraft.world.entity.player.Player p){return p.getPersistentData().getCompound(KEY).getBoolean("complete");}
 public static boolean fromSlip(net.minecraft.world.entity.player.Player p){return p.getPersistentData().getCompound(KEY).getBoolean("fromSlip");}
 public static void start(net.minecraft.world.entity.player.Player p,String id){start(p,id,false);}
 public static void startFromSlip(net.minecraft.world.entity.player.Player p,String id){start(p,id,true);}
 private static void start(net.minecraft.world.entity.player.Player p,String id,boolean slip){CompoundTag t=new CompoundTag();t.putString("active",id);t.putInt("progress",0);t.putBoolean("complete",false);t.putBoolean("fromSlip",slip);t.putLong("day",p.level().getDayTime()/24000L);p.getPersistentData().put(KEY,t);}
 public static void advance(net.minecraft.world.entity.player.Player p,int n){CompoundTag t=p.getPersistentData().getCompound(KEY);t.putInt("progress",Math.min(9999,t.getInt("progress")+n));p.getPersistentData().put(KEY,t);}
 public static void finish(net.minecraft.world.entity.player.Player p){CompoundTag t=p.getPersistentData().getCompound(KEY);t.putBoolean("complete",true);p.getPersistentData().put(KEY,t);}
 /** Where an escort or survey is up to; kept with the contract and gone with it. */
 public static CompoundTag extra(net.minecraft.world.entity.player.Player p){return p.getPersistentData().getCompound(KEY).getCompound("extra");}
 public static void setExtra(net.minecraft.world.entity.player.Player p,CompoundTag extra){CompoundTag t=p.getPersistentData().getCompound(KEY);t.put("extra",extra);p.getPersistentData().put(KEY,t);}
 public static void clear(net.minecraft.world.entity.player.Player p){p.getPersistentData().remove(KEY);}
 public static void copy(net.minecraft.world.entity.player.Player from,net.minecraft.world.entity.player.Player to){if(from.getPersistentData().contains(KEY))to.getPersistentData().put(KEY,from.getPersistentData().getCompound(KEY).copy());}
}
