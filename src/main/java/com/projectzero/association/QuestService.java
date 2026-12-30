package com.projectzero.association;

import com.projectzero.association.board.BountyRules;
import com.projectzero.association.escort.EscortService;
import com.projectzero.association.hall.HunterMark;
import com.projectzero.association.hall.HunterRecord;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateService;
import com.projectzero.guide.GuideService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncObjectivePacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/** Bounties and contracts: what counts, what the hunter sees, and the pay. */
public final class QuestService {
    private QuestService() {}

    public static @Nullable QuestTemplate byId(String id) {
        for (QuestTemplate q : QuestTemplate.STARTERS) if (q.id().equals(id)) return q;
        return null;
    }

    /** The first moment of a contract, at the desk it was stamped on. Clients and places to visit are picked here. */
    public static void begin(ServerPlayer p, QuestTemplate q, Entity desk) {
        switch (q.type()) {
            case ESCORT -> EscortService.begin(p, q, desk);
            case SURVEY -> SurveyRoute.begin(p, q);
            case DISCOVER -> com.projectzero.worldgen.town.TownKnowledge.pointToNewTown(p);
            default -> { }
        }
        objective(p, q);
    }

    // ---- the objective line and its marker ----

    public static void syncObjective(ServerPlayer p) {
        QuestTemplate q = byId(PlayerQuests.active(p));
        if (q != null) objective(p, q);
        else ModNetwork.sendToPlayer(p, new SyncObjectivePacket(HunterMark.line(p), HunterMark.pos(p)));
    }

    public static void objective(ServerPlayer p, QuestTemplate q) {
        int prog = PlayerQuests.progress(p);
        String of = " " + prog + "/" + q.count();
        BlockPos marker = null;
        String line = switch (q.type()) {
            case HUNT -> "Hunt" + of + " " + BountyRules.prettyTarget(q.target());
            case DELIVER -> "Deliver" + of + " " + BountyRules.prettyTarget(q.target());
            case GATE_CLEAR -> {
                marker = nearestGate(p, q);
                yield "Clear " + q.target() + " Gate" + of;
            }
            case ESCORT -> {
                marker = EscortService.marker(p);
                yield EscortService.line(p, q);
            }
            case SURVEY -> {
                marker = SurveyRoute.marker(p);
                yield "Survey" + of + " places";
            }
            case DISCOVER -> {
                marker = com.projectzero.worldgen.town.TownKnowledge.lead(p);
                yield "Find a new town" + of;
            }
        };
        if (PlayerQuests.complete(p)) {
            marker = null;
            line = "Return to the Association";
        }
        ModNetwork.sendToPlayer(p, new SyncObjectivePacket(line, marker, q.id(), prog, q.count()));
    }

    private static @Nullable BlockPos nearestGate(ServerPlayer p, QuestTemplate q) {
        var dungeon = p.server.getLevel(GateService.DUNGEON);
        if (dungeon == null) return null;
        int min = gateRank(q.target());
        return DungeonSavedData.get(dungeon).records().stream()
                .filter(r -> r.built && !r.cleared && r.rank.ordinal() >= min
                        && r.originDim.equals(p.serverLevel().dimension().location()) && p.serverLevel().isLoaded(r.gateAnchor))
                .min(Comparator.comparingDouble(r -> r.gateAnchor.distToCenterSqr(p.position())))
                .map(r -> r.gateAnchor.immutable()).orElse(null);
    }

    // ---- progress ----

    /** The running, unfinished contract if it is of this type. */
    public static @Nullable QuestTemplate running(ServerPlayer p, QuestTemplate.Type type) {
        if (PlayerQuests.complete(p)) return null;
        QuestTemplate q = byId(PlayerQuests.active(p));
        return q != null && q.type() == type ? q : null;
    }

    /** Called once a second. */
    public static void tick(ServerPlayer p) {
        QuestTemplate q = byId(PlayerQuests.active(p));
        if (q == null || PlayerQuests.complete(p)) return;
        if (q.type() == QuestTemplate.Type.SURVEY) SurveyRoute.tick(p, q);
        else if (q.type() == QuestTemplate.Type.ESCORT) EscortService.tick(p, q);
    }

    public static void hunt(ServerPlayer p, EntityType<?> entity) {
        QuestTemplate q = running(p, QuestTemplate.Type.HUNT);
        if (q == null) return;
        TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(q.target()));
        if (entity.is(tag)) advance(p, q, 1);
    }

    public static void gateClear(ServerPlayer p, String rank) {
        GuideService.bump(p, HunterRecord.GATES, 1);
        QuestTemplate q = running(p, QuestTemplate.Type.GATE_CLEAR);
        if (q != null && gateRank(rank) >= gateRank(q.target())) advance(p, q, 1);
    }

    public static void townFound(ServerPlayer p) {
        QuestTemplate q = running(p, QuestTemplate.Type.DISCOVER);
        if (q != null) advance(p, q, 1);
    }

    static void advance(ServerPlayer p, QuestTemplate q, int n) {
        PlayerQuests.advance(p, n);
        if (PlayerQuests.progress(p) >= q.count()) {
            PlayerQuests.finish(p);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.quest.complete"));
        }
        objective(p, q);
    }

    /** The escort reached their destination. */
    public static void escortArrived(ServerPlayer p) {
        QuestTemplate q = running(p, QuestTemplate.Type.ESCORT);
        if (q == null) return;
        GuideService.bump(p, HunterRecord.ESCORTS, 1);
        advance(p, q, q.count());
    }

    public static boolean deliver(ServerPlayer p) {
        QuestTemplate q = running(p, QuestTemplate.Type.DELIVER);
        if (q == null) return false;
        Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(q.target()));
        if (item == null) return false;
        var inv = p.getInventory();
        int found = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) found += inv.getItem(i).getCount();
        if (found < q.count()) return false;
        int remaining = q.count();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int take = Math.min(remaining, s.getCount());
            s.shrink(take);
            remaining -= take;
        }
        advance(p, q, q.count());
        return true;
    }

    public static boolean turnIn(ServerPlayer p) {
        QuestTemplate q = byId(PlayerQuests.active(p));
        if (q == null || !PlayerQuests.complete(p)) return false;
        double guildBonus = com.projectzero.guilds.GuildService.bountyMarksMultiplier(p);
        long marks = Math.max(1L, Math.round(q.rewardMarks() * (1.0 + guildBonus)));
        WalletService.pay(p, marks);
        LevelingService.grantXp(p, q.rewardXp());
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.quest.paid", marks));
        PlayerQuests.clear(p);
        GuideService.bump(p, HunterRecord.CONTRACTS, 1);
        syncObjective(p);
        com.projectzero.standing.StandingService.addStanding(p, com.projectzero.standing.StandingService.FACTION_ASSOCIATION,
                com.projectzero.standing.StandingRules.bountyStandingReward(q.minimumRank()));
        com.projectzero.guilds.GuildService.onBountyCompleted(p);
        com.projectzero.story.StoryService.onBountyComplete(p, q.minimumRank());
        return true;
    }

    private static int gateRank(String r) {
        try {
            return HunterRank.valueOf(r).ordinal();
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }
}
