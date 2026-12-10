package com.projectzero.association;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncAssociationPacket;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class AssociationService {
    private AssociationService() {}
    public static final String DATA_KEY = ProjectZero.MOD_ID + ":association";
    public static boolean registered(ServerPlayer p) { return p.getPersistentData().getCompound(DATA_KEY).getBoolean("registered"); }
    public static void copy(net.minecraft.world.entity.player.Player from,net.minecraft.world.entity.player.Player to){if(from.getPersistentData().contains(DATA_KEY))to.getPersistentData().put(DATA_KEY,from.getPersistentData().getCompound(DATA_KEY).copy());}
    public static HunterRank rank(ServerPlayer p) { return HunterRank.rankFor(LevelingService.get(p).level()); }
    public static void sync(ServerPlayer p) { ModNetwork.sendToPlayer(p, new SyncAssociationPacket(registered(p), hasLicense(p), rank(p).name())); }
    public static void updateLicenseRank(ServerPlayer p) {
        String r=rank(p).name(); for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack s=p.getInventory().getItem(i);if(s.is(ModItems.HUNTER_LICENSE.get())&&p.getUUID().toString().equals(s.get(ModDataComponents.LICENSE_OWNER.get())))s.set(ModDataComponents.LICENSE_RANK.get(),r);}
        sync(p);
    }
    public static void register(ServerPlayer p) {
        CompoundTag d=p.getPersistentData().getCompound(DATA_KEY); d.putBoolean("registered",true); d.putLong("day",p.serverLevel().getDayTime()/24000L); p.getPersistentData().put(DATA_KEY,d);
        giveLicense(p); sync(p);
        com.projectzero.story.StoryService.setFlag(p, "hunter_registered");
    }
    public static boolean reissue(ServerPlayer p) {
        if (!registered(p) || !WalletService.charge(p, AssociationRules.LICENSE_REISSUE_FEE)) return false;
        giveLicense(p); return true;
    }
    public static boolean hasLicense(ServerPlayer p) {
        for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack s=p.getInventory().getItem(i);if(s.is(ModItems.HUNTER_LICENSE.get())&&p.getUUID().toString().equals(s.get(ModDataComponents.LICENSE_OWNER.get())))return true;}
        return false;
    }
    private static void giveLicense(ServerPlayer p) {
        ItemStack stack=new ItemStack(ModItems.HUNTER_LICENSE.get());
        stack.set(ModDataComponents.LICENSE_OWNER.get(),p.getUUID().toString()); stack.set(ModDataComponents.LICENSE_NAME.get(),p.getGameProfile().getName());
        stack.set(ModDataComponents.LICENSE_RANK.get(),rank(p).name()); stack.set(ModDataComponents.LICENSE_DAY.get(),p.getPersistentData().getCompound(DATA_KEY).getLong("day"));
        if (!p.getInventory().add(stack)) p.drop(stack,false);
    }
}
