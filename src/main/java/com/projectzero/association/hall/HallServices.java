package com.projectzero.association.hall;

import com.projectzero.association.AssociationRankingData;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.association.board.BountyRules;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.association.shop.AssociationShopRegistry;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.mastery.WeaponMasteryRank;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.economy.EconomyRules;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateService;
import com.projectzero.guide.PlayerGuide;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.registry.ModItems;
import com.projectzero.standing.StandingService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the staff of the bigger halls say and do (DESIGN-DOCUMENT.md §16c): the store, the material exchange, the
 * butchery, the training hall, the briefing room, the records and the Association Master.
 */
public final class HallServices {
    private HallServices() {}

    private static final String K = "dialogue.projectzero.hall.";

    private static DialogueOption opt(String id, String key, OptionKind kind, Object... args) {
        return AssociationStaffEntity.opt(id, K + key, kind, args);
    }

    private static DialogueOption bye() {
        return AssociationStaffEntity.opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE);
    }

    private static Component line(String key, Object... args) {
        return Component.translatable(K + key, args);
    }

    public static DialogueView open(ServerPlayer player, AssociationStaffEntity staff) {
        StaffRole role = staff.role();
        if (!AssociationService.hasLicense(player)) {
            return staff.view(line(role.id + ".no_license"), List.of(bye()));
        }
        HunterRank rank = AssociationService.rank(player);
        List<DialogueOption> opts = new ArrayList<>();
        Component hello = line(role.id + ".greeting");
        switch (role) {
            case STOREKEEPER -> opts.add(opt("trade", "choice.browse", OptionKind.TRADE));
            case EXCHANGE_CLERK -> {
                opts.add(opt("trade", "choice.exchange", OptionKind.TRADE));
                opts.add(opt("demand", "choice.demand", OptionKind.TALK));
            }
            case BUTCHER -> {
                int n = Butchery.carried(player);
                if (n > 0) {
                    hello = line("butcher.greeting_carcass", n);
                    opts.add(opt("cut_fee", "choice.cut_fee", OptionKind.ACTION, Butchery.fee(player)));
                    opts.add(opt("cut_share", "choice.cut_share", OptionKind.ACTION, Math.round(HallRules.BUTCHER_SHARE * 100)));
                }
                opts.add(opt("sling", "choice.sling", OptionKind.ACTION, HallRules.SLING_PRICE));
                opts.add(opt("how_butcher", "choice.how_butcher", OptionKind.TALK));
            }
            case TRAINER -> {
                if (HunterDrills.running(player)) {
                    hello = line("trainer.running");
                } else if (!HunterDrills.doneToday(player)) {
                    opts.add(opt("drill_strike", "choice.drill_strike", OptionKind.ACTION));
                    opts.add(opt("drill_guard", "choice.drill_guard", OptionKind.ACTION));
                } else {
                    hello = line("trainer.done_today");
                }
                opts.add(opt("weapon", "choice.weapon", OptionKind.TALK));
                opts.add(opt("tip", "choice.tip", OptionKind.TALK));
            }
            case BRIEFING_OFFICER -> {
                opts.add(opt("gates", "choice.gates", OptionKind.TALK));
                if (HunterMark.pos(player) != null) opts.add(opt("unmark", "choice.unmark", OptionKind.ACTION));
            }
            case ARCHIVIST -> {
                opts.add(opt("record", "choice.record", OptionKind.TALK));
                opts.add(opt("ranking", "choice.ranking", OptionKind.TALK));
            }
            case MASTER -> {
                if (rank.ordinal() < HallRules.MASTER_MIN_RANK.ordinal()) {
                    hello = line("master.greeting_low", rank.name(), HallRules.MASTER_MIN_RANK.name());
                } else {
                    hello = line("master.greeting_" + rank.name().toLowerCase(java.util.Locale.ROOT), player.getGameProfile().getName());
                    if (finished(player)) opts.add(opt("master_turnin", "choice.master_turnin", OptionKind.ACTION));
                    else opts.add(opt("contract", "choice.contract", OptionKind.TALK));
                }
                opts.add(opt("advice", "choice.advice", OptionKind.TALK));
            }
            default -> { }
        }
        opts.add(bye());
        return staff.view(hello, opts);
    }

    private static boolean finished(ServerPlayer player) {
        QuestTemplate q = QuestService.byId(PlayerQuests.active(player));
        return q != null && q.contract() && PlayerQuests.complete(player);
    }

    public static @Nullable DialogueView choose(ServerPlayer player, AssociationStaffEntity staff, String id) {
        if (!AssociationService.hasLicense(player)) return open(player, staff);
        if (staff.role() == StaffRole.BRIEFING_OFFICER && id.startsWith("mark_")) return mark(player, staff, id);
        return switch (staff.role().id + ":" + id) {
            case "storekeeper:trade", "exchange_clerk:trade" -> {
                trade(player, staff);
                yield null;
            }
            case "exchange_clerk:demand" -> {
                MutableComponent names = Component.empty();
                for (var item : MaterialExchange.demand(staff.hallTier(), player.level())) {
                    if (!names.getSiblings().isEmpty()) names.append(", ");
                    names.append(item.getDescription());
                }
                yield staff.view(line("exchange_clerk.demand", names, Math.round((HallRules.DEMAND_BONUS - 1) * 100)), staff.backAndBye());
            }
            case "butcher:cut_fee" -> cut(player, staff, false);
            case "butcher:cut_share" -> cut(player, staff, true);
            case "butcher:sling" -> {
                if (!WalletService.charge(player, HallRules.SLING_PRICE)) {
                    yield staff.view(line("no_funds", HallRules.SLING_PRICE), staff.backAndBye());
                }
                ItemStack sling = new ItemStack(ModItems.CARCASS_SLING.get());
                if (!player.getInventory().add(sling)) player.drop(sling, false);
                player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8F, 0.9F);
                yield staff.view(line("butcher.sling_sold"), staff.backAndBye());
            }
            case "butcher:how_butcher" -> staff.view(line("butcher.how"), staff.backAndBye());
            case "trainer:drill_strike" -> drill(player, staff, HunterDrills.Kind.STRIKE);
            case "trainer:drill_guard" -> drill(player, staff, HunterDrills.Kind.GUARD);
            case "trainer:weapon" -> weapon(player, staff);
            case "trainer:tip" -> staff.view(line("trainer.tip_" + player.getRandom().nextInt(6)), staff.backAndBye());
            case "briefing_officer:gates" -> gates(player, staff);
            case "briefing_officer:unmark" -> {
                HunterMark.clear(player);
                yield staff.view(line("briefing_officer.unmarked"), staff.backAndBye());
            }
            case "archivist:record" -> record(player, staff);
            case "archivist:ranking" -> ranking(player, staff);
            case "master:contract" -> contract(player, staff);
            case "master:accept" -> accept(player, staff);
            case "master:master_turnin" -> {
                if (!finished(player) || !QuestService.turnIn(player)) yield open(player, staff);
                staff.playTimedAnim(NpcAnimId.GREET_NOD, 30);
                yield staff.view(line("master.turned_in"), staff.backAndBye());
            }
            case "master:advice" -> staff.view(line("master.advice_" + player.getRandom().nextInt(4)), staff.backAndBye());
            default -> null;
        };
    }

    private static void trade(ServerPlayer player, AssociationStaffEntity staff) {
        AssociationService.sync(player);
        String shopId = staff.shopId();
        List<ShopOffer> offers = AssociationShopRegistry.offers(shopId);
        List<ShopOffer> adjusted = EconomyRules.adjustShopOffersForNpc(player, staff,
                StandingService.adjustShopOffers(player, StandingService.FACTION_ASSOCIATION, offers));
        ModNetwork.sendToPlayer(player, new OpenTradePacket(staff.getId(), shopId, adjusted, ShopStockData.remaining(player, shopId, offers)));
    }

    // ---- butchery ----

    private static DialogueView cut(ServerPlayer player, AssociationStaffEntity staff, boolean share) {
        if (Butchery.carried(player) == 0) return open(player, staff);
        long fee = share ? 0 : Butchery.fee(player);
        Butchery.Result r = Butchery.open(player, share);
        if (r == null) return staff.view(line("no_funds", fee), staff.backAndBye());
        staff.playTimedAnim(NpcAnimId.WORK_TANNER_SCRAPE, 60);
        ServerLevel level = player.serverLevel();
        level.playSound(null, staff.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.NEUTRAL, 0.9F, 0.7F);
        level.playSound(null, staff.blockPosition(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.NEUTRAL, 0.7F, 0.6F);
        var front = staff.position().add(staff.getLookAngle().multiply(0.8, 0, 0.8));
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(com.projectzero.registry.ModMaterials.RAW_BEAST_MEAT.get())),
                front.x, front.y + 1.1, front.z, 14, 0.25, 0.1, 0.25, 0.06);
        return staff.view(line(share ? "butcher.cut_share" : "butcher.cut_fee", r.carcasses(), r.parts()), staff.backAndBye());
    }

    // ---- training hall ----

    private static @Nullable DialogueView drill(ServerPlayer player, AssociationStaffEntity staff, HunterDrills.Kind kind) {
        if (HunterDrills.doneToday(player) || HunterDrills.running(player)) return open(player, staff);
        if (HunterDrills.weapon(player) == null) return staff.view(line("trainer.no_weapon"), staff.backAndBye());
        HunterDrills.start(player, kind, staff.hallTier(), staff);
        staff.playTimedAnim(NpcAnimId.COMBAT_ATTACK_SWORD, 16);
        return null;
    }

    private static DialogueView weapon(ServerPlayer player, AssociationStaffEntity staff) {
        WeaponClass wc = HunterDrills.weapon(player);
        if (wc == null) return staff.view(line("trainer.no_weapon"), staff.backAndBye());
        WeaponMasteryRank rank = WeaponMasteryService.rank(player, wc);
        int practice = WeaponMasteryService.practice(player, wc);
        Component text = rank == WeaponMasteryRank.MASTER
                ? line("trainer.weapon_master", WeaponMasteryService.familyName(wc))
                : line("trainer.weapon", WeaponMasteryService.familyName(wc), rank.displayName, WeaponMasteryRank.percent(practice),
                        WeaponMasteryRank.values()[rank.ordinal() + 1].displayName);
        return staff.view(text, staff.backAndBye());
    }

    // ---- briefing room ----

    /** Open gates the scouts know of, nearest first. Records only: no far chunk is touched. */
    private static List<DungeonSavedData.DungeonRecord> openGates(ServerPlayer player, int hallTier) {
        ServerLevel dungeon = player.server.getLevel(GateService.DUNGEON);
        if (dungeon == null) return List.of();
        double range = HallRules.briefingRange(hallTier);
        var here = player.level().dimension().location();
        return DungeonSavedData.get(dungeon).records().stream()
                .filter(r -> !r.cleared && !r.hidden && !r.proving && r.storyOwner == null && r.originDim.equals(here))
                .filter(r -> distance(player, r.gateAnchor) <= range)
                .sorted(Comparator.comparingDouble(r -> distance(player, r.gateAnchor)))
                .limit(HallRules.BRIEFING_GATES).toList();
    }

    private static double distance(ServerPlayer p, BlockPos to) {
        return Math.hypot(to.getX() + 0.5 - p.getX(), to.getZ() + 0.5 - p.getZ());
    }

    private static DialogueView gates(ServerPlayer player, AssociationStaffEntity staff) {
        var gates = openGates(player, staff.hallTier());
        if (gates.isEmpty()) {
            return staff.view(line("briefing_officer.none", HallRules.briefingRange(staff.hallTier())), staff.backAndBye());
        }
        List<DialogueOption> opts = new ArrayList<>();
        for (var r : gates) {
            opts.add(opt("mark_" + r.slot, r.broken ? "choice.mark_broken" : "choice.mark", OptionKind.ACTION, r.rank.name(),
                    Math.round(distance(player, r.gateAnchor) / 10) * 10, compass(player, r.gateAnchor)));
        }
        opts.add(AssociationStaffEntity.opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
        opts.add(bye());
        return staff.view(line("briefing_officer.gates", gates.size()), opts);
    }

    private static Component compass(ServerPlayer p, BlockPos to) {
        double a = Math.toDegrees(Math.atan2(to.getX() + 0.5 - p.getX(), p.getZ() - to.getZ() - 0.5));
        String[] names = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        return Component.translatable("compass.projectzero." + names[Math.floorMod((int) Math.round(a / 45.0), 8)]);
    }

    private static DialogueView mark(ServerPlayer player, AssociationStaffEntity staff, String id) {
        for (var r : openGates(player, staff.hallTier())) {
            if (!id.equals("mark_" + r.slot)) continue;
            HunterMark.set(player, r.rank.name() + "-rank gate", r.gateAnchor);
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.0F);
            boolean busy = !PlayerQuests.active(player).isEmpty();
            boolean above = r.rank.ordinal() > AssociationService.rank(player).ordinal();
            return staff.view(line(above ? "briefing_officer.marked_above" : busy ? "briefing_officer.marked_later" : "briefing_officer.marked",
                    r.rank.name()), staff.backAndBye());
        }
        return staff.view(line("briefing_officer.gone"), staff.backAndBye());
    }

    // ---- records ----

    private static DialogueView record(ServerPlayer player, AssociationStaffEntity staff) {
        PlayerGuide g = PlayerGuide.get(player);
        HunterRank rank = AssociationService.rank(player);
        return staff.view(line("archivist.record", player.getGameProfile().getName(), rank.name(),
                g.counter(HunterRecord.CONTRACTS), g.counter(HunterRecord.GATES), g.counter(HunterRecord.ESCORTS), g.counter(HunterRecord.TOWNS)),
                staff.backAndBye());
    }

    private static DialogueView ranking(ServerPlayer player, AssociationStaffEntity staff) {
        var all = AssociationRankingData.get(player.server).sortedAll();
        int place = 0;
        MutableComponent top = Component.empty();
        for (int i = 0; i < all.size(); i++) {
            var e = all.get(i);
            if (e.id().equals(player.getUUID())) place = i + 1;
            if (i >= HallRules.RANKING_LINES) continue;
            if (i > 0) top.append(", ");
            top.append(Component.literal((i + 1) + ". " + e.name() + " (" + e.rank() + ")"));
        }
        return staff.view(line("archivist.ranking", all.size(), place, top), staff.backAndBye());
    }

    // ---- the Association Master ----

    private static DialogueView contract(ServerPlayer player, AssociationStaffEntity staff) {
        QuestTemplate q = MasterContracts.today(player);
        if (q == null) return open(player, staff);
        if (!PlayerQuests.active(player).isEmpty()) return staff.view(line("master.busy"), staff.backAndBye());
        if (MasterContracts.takenToday(player)) return staff.view(line("master.taken_today"), staff.backAndBye());
        return staff.view(line("master.offer", BountyRules.formatSummary(q), q.rewardMarks(), q.rewardXp()), List.of(
                opt("accept", "choice.accept", OptionKind.ACTION),
                AssociationStaffEntity.opt("back", "dialogue.projectzero.choice.never_mind", OptionKind.TALK)));
    }

    private static DialogueView accept(ServerPlayer player, AssociationStaffEntity staff) {
        QuestTemplate q = MasterContracts.today(player);
        if (q == null || !PlayerQuests.active(player).isEmpty() || MasterContracts.takenToday(player)) return contract(player, staff);
        MasterContracts.take(player);
        PlayerQuests.start(player, q.id());
        QuestService.begin(player, q, staff);
        staff.playTimedAnim(NpcAnimId.WORK_RECEPTION_STAMP, 34);
        player.level().playSound(null, staff.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.9F, 0.8F);
        return staff.view(line("master.accepted"), staff.backAndBye());
    }
}
