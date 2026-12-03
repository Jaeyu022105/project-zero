package com.projectzero.association;

import com.projectzero.economy.WalletService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncObjectivePacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerPlayer;

public final class QuestService {
 private QuestService(){}
 public static java.util.List<QuestTemplate> offers(ServerPlayer p){int day=(int)(p.serverLevel().getDayTime()/24000L);var eligible=QuestTemplate.STARTERS.stream().filter(q->q.minimumRank().ordinal()<=AssociationService.rank(p).ordinal()).toList();if(eligible.isEmpty())return java.util.List.of();int start=Math.floorMod(day*3+p.getUUID().hashCode(),eligible.size());java.util.ArrayList<QuestTemplate> out=new java.util.ArrayList<>();for(int i=0;i<Math.min(3,eligible.size());i++)out.add(eligible.get((start+i)%eligible.size()));return out;}
 public static QuestTemplate byId(String id){return QuestTemplate.STARTERS.stream().filter(q->q.id().equals(id)).findFirst().orElse(null);}
 public static void syncObjective(ServerPlayer p){QuestTemplate q=byId(PlayerQuests.active(p));if(q==null){ModNetwork.sendToPlayer(p,new SyncObjectivePacket("",null));return;}objective(p,q);}
 public static boolean accept(ServerPlayer p,int index){if(!AssociationService.registered(p)||!AssociationService.hasLicense(p)||!PlayerQuests.active(p).isEmpty())return false;var list=offers(p);if(index<0||index>=list.size())return false;var q=list.get(index);PlayerQuests.start(p,q.id());objective(p,q);return true;}
 public static void objective(ServerPlayer p,QuestTemplate q){String target=q.target().substring(q.target().indexOf(':')+1).replace('_',' ');target=java.util.Arrays.stream(target.split(" ")).map(w->w.isEmpty()?w:Character.toUpperCase(w.charAt(0))+w.substring(1)).collect(java.util.stream.Collectors.joining(" "));net.minecraft.core.BlockPos marker=q.type()==QuestTemplate.Type.GATE_CLEAR?nearestGate(p,q):null;String line=switch(q.type()){case HUNT->"Hunt "+PlayerQuests.progress(p)+"/"+q.count()+" "+target;case DELIVER->"Deliver "+PlayerQuests.progress(p)+"/"+q.count()+" "+target;case GATE_CLEAR->"Clear "+q.target()+" Gate "+PlayerQuests.progress(p)+"/"+q.count();};ModNetwork.sendToPlayer(p,new SyncObjectivePacket(line,marker));}
 private static net.minecraft.core.BlockPos nearestGate(ServerPlayer p,QuestTemplate q){var dungeon=p.server.getLevel(com.projectzero.gates.GateService.DUNGEON);if(dungeon==null)return null;int min=gateRank(q.target());return com.projectzero.gates.DungeonSavedData.get(dungeon).records().stream().filter(r->r.built&&!r.cleared&&r.rank.ordinal()>=min&&r.originDim.equals(p.serverLevel().dimension().location())&&p.serverLevel().isLoaded(r.gateAnchor)).min(java.util.Comparator.comparingDouble(r->r.gateAnchor.distToCenterSqr(p.position()))).map(r->r.gateAnchor.immutable()).orElse(null);}
 public static void hunt(ServerPlayer p,EntityType<?> entity){if(PlayerQuests.complete(p))return;QuestTemplate q=byId(PlayerQuests.active(p));if(q==null||q.type()!=QuestTemplate.Type.HUNT)return;ResourceLocation id=ResourceLocation.parse(q.target());TagKey<EntityType<?>> tag=TagKey.create(Registries.ENTITY_TYPE,id);if(!entity.builtInRegistryHolder().is(tag))return;advance(p,q,1);}
 private static void advance(ServerPlayer p,QuestTemplate q,int n){PlayerQuests.advance(p,n);if(PlayerQuests.progress(p)>=q.count()){PlayerQuests.finish(p);SystemNotices.system(p,NoticeType.QUEST,net.minecraft.network.chat.Component.literal("Quest complete — return to the Association."));}objective(p,q);}
 public static boolean deliver(ServerPlayer p){QuestTemplate q=byId(PlayerQuests.active(p));if(q==null||q.type()!=QuestTemplate.Type.DELIVER||PlayerQuests.complete(p))return false;Item item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(q.target()));if(item==null)return false;int found=0;for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(s.is(item))found+=s.getCount();}if(found<q.count())return false;int remaining=q.count();for(int i=0;i<p.getInventory().getContainerSize()&&remaining>0;i++){var s=p.getInventory().getItem(i);if(s.is(item)){int take=Math.min(remaining,s.getCount());s.shrink(take);remaining-=take;}}advance(p,q,q.count());return true;}
 public static boolean turnIn(ServerPlayer p){QuestTemplate q=byId(PlayerQuests.active(p));if(q==null||!PlayerQuests.complete(p))return false;WalletService.pay(p,q.rewardMarks());LevelingService.grantXp(p,q.rewardXp());SystemNotices.system(p,NoticeType.QUEST,net.minecraft.network.chat.Component.literal("Reward claimed: "+q.rewardMarks()+" Marks"));PlayerQuests.clear(p);ModNetwork.sendToPlayer(p,new SyncObjectivePacket("",null));return true;}
 public static void gateClear(ServerPlayer p,String rank){if(PlayerQuests.complete(p))return;QuestTemplate q=byId(PlayerQuests.active(p));if(q!=null&&q.type()==QuestTemplate.Type.GATE_CLEAR&&gateRank(rank)>=gateRank(q.target()))advance(p,q,1);}
 private static int gateRank(String r){return switch(r){case "E"->0;case "D"->1;case "C"->2;case "B"->3;case "A"->4;case "S"->5;default->-1;};}
}
