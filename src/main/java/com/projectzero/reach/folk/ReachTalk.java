package com.projectzero.reach.folk;

import com.projectzero.association.shop.ShopStockData;
import com.projectzero.economy.WalletService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.reach.ReachItems;
import com.projectzero.reach.ReachPacts;
import com.projectzero.reach.ReachProgress;
import com.projectzero.reach.ReachTowers;
import com.projectzero.reach.Realm;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import com.projectzero.transport.Takeover;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What the people of {@link ReachRole} say and do. The airport's four each know one piece of the way to the hidden realms and
 * none of them knows that it is a way (§16f): the pilot saw a light, the mechanic has a key, the cleaner finds things, the
 * traveller waits for a plane that never landed. The pieces unlock each other, so all four have to be talked to.
 */
public final class ReachTalk {
    private ReachTalk() {}

    /** Flags in {@link ReachProgress}. */
    public static final String CLUE_LIGHT = "clue_light", CLUE_HOLD = "clue_hold", CLUE_HATCH = "clue_hatch", CLUE_KEY = "clue_key";
    public static final int QUEST_KILLS = 12, QUEST_GOODS = 8, QUEST_STANDING = 45, QUEST_PAY = 1800, CHAT = 6;

    static @Nullable DialogueView open(ReachFolkEntity npc, ServerPlayer p) {
        ReachRole r = npc.role();
        if (r.realm != null) {
            if (StandingService.standing(p, r.realm.faction) <= -100) return view(npc, line(r.realm.id + ".hostile"), DialogueMood.ANGRY, List.of(bye()));
            StandingService.markMet(p, r.realm.faction);
        }
        String first = "met_" + r.key();
        boolean met = ReachProgress.flag(p, first);
        ReachProgress.flag(p, first, true);
        String greet = r.looks > 1 ? r.realm.id + ".chat." + npc.getRandom().nextInt(CHAT) : r.key() + (met ? ".again" : ".first");
        return home(npc, p, line(greet));
    }

    private static DialogueView home(ReachFolkEntity npc, ServerPlayer p, Component said) {
        ReachRole r = npc.role();
        List<DialogueOption> l = new ArrayList<>();
        switch (r) {
            case RETIRED_PILOT -> {
                l.add(ask("pilot_years", OptionKind.TALK));
                if (ReachProgress.count(p, "flights") > 0 || ReachProgress.flag(p, CLUE_LIGHT)) l.add(ask("pilot_light", OptionKind.TALK));
                if (ReachProgress.flag(p, CLUE_LIGHT)) l.add(ask("pilot_captain", OptionKind.TALK));
            }
            case MECHANIC -> {
                l.add(ask("mechanic_plane", OptionKind.TALK));
                l.add(ask("mechanic_door", OptionKind.TALK));
                if (ReachProgress.flag(p, CLUE_LIGHT) && ReachProgress.flag(p, CLUE_HOLD)) l.add(ask("mechanic_key", OptionKind.ACTION));
            }
            case CLEANER -> {
                l.add(ask("cleaner_work", OptionKind.TALK));
                if (ReachProgress.count(p, "flights") > 0 || ReachProgress.flag(p, CLUE_LIGHT)) l.add(ask("cleaner_hold", OptionKind.TALK));
                if (ReachProgress.flag(p, CLUE_HATCH)) l.add(ask("cleaner_handle", OptionKind.TALK));
            }
            case TRAVELLER -> {
                l.add(ask("traveller_wait", OptionKind.TALK));
                if (ReachProgress.flag(p, CLUE_HOLD)) l.add(ask("traveller_flight", OptionKind.TALK));
            }
            case CAPTAIN, FIRST_OFFICER -> {
                if (npc.seated()) {
                    if (ReachProgress.flag(p, CLUE_LIGHT)) l.add(ask("captain_light", OptionKind.ACTION));
                    l.add(ask("captain_force", OptionKind.ACTION));
                }
            }
            default -> realm(npc, p, r, l);
        }
        l.add(bye());
        return view(npc, said, DialogueMood.NEUTRAL, l);
    }

    private static void realm(ReachFolkEntity npc, ServerPlayer p, ReachRole r, List<DialogueOption> l) {
        Realm at = r.realm;
        if (r.elder()) {
            CompoundTag q = ReachProgress.data(p).getCompound("quest_" + at.id);
            if (q.isEmpty()) {
                l.add(ask("quest_hunt", OptionKind.ACTION));
                l.add(ask("quest_goods", OptionKind.ACTION));
            } else l.add(ask("quest_done", OptionKind.ACTION));
            l.add(ask(at.id + "_people", OptionKind.TALK));
            l.add(ask(at.id + "_others", OptionKind.TALK));
            if (StandingService.band(p, at.faction).atLeast(StandingBand.EXALTED) && ReachPacts.of(p) != at) l.add(ask("pact", OptionKind.ACTION));
        } else if (r.trader()) {
            l.add(ask("trade", OptionKind.TRADE));
            l.add(ask(at.id + "_wares", OptionKind.TALK));
        } else if (r.keeper()) {
            l.add(ask(at.id + "_tower", OptionKind.TALK));
            l.add(ask(at.id + "_home", OptionKind.TALK));
            l.add(ask("keeper_walk", OptionKind.ACTION));
        } else l.add(ask("more", OptionKind.TALK));
    }

    static @Nullable DialogueView choose(ReachFolkEntity npc, ServerPlayer p, String option) {
        ReachRole r = npc.role();
        // Only what is on offer right now counts; the client may send anything.
        if (home(npc, p, Component.empty()).options().stream().noneMatch(o -> o.id().equals(option)) && !option.equals("pact_yes")) return null;
        npc.playTimedAnim(NpcAnimId.TALK_OPEN_HAND, 30);
        switch (option) {
            case "pilot_light" -> {
                ReachProgress.flag(p, CLUE_LIGHT, true);
                return home(npc, p, line(option));
            }
            case "cleaner_hold" -> {
                boolean first = !ReachProgress.flag(p, CLUE_HOLD);
                ReachProgress.flag(p, CLUE_HOLD, true);
                if (first) {
                    give(p, new ItemStack(ReachItems.PALE_FEATHER.get()));
                    give(p, new ItemStack(ReachItems.WARM_ASH.get()));
                }
                return home(npc, p, line(first ? option : option + "_again"));
            }
            case "traveller_flight" -> {
                ReachProgress.flag(p, CLUE_HATCH, true);
                return home(npc, p, line(option));
            }
            case "mechanic_key" -> {
                if (has(p, ReachItems.COCKPIT_KEY.get())) return home(npc, p, line("mechanic_key_has"));
                boolean again = ReachProgress.flag(p, CLUE_KEY);
                if (again && !WalletService.charge(p, 300)) return home(npc, p, line("mechanic_key_poor"));
                ReachProgress.flag(p, CLUE_KEY, true);
                give(p, new ItemStack(ReachItems.COCKPIT_KEY.get()));
                return home(npc, p, line(again ? "mechanic_key_again" : option));
            }
            case "captain_light" -> { return Takeover.captainYields(npc, p, false) ? view(npc, line(option), DialogueMood.WORRIED, List.of(bye())) : null; }
            case "captain_force" -> {
                if (!Takeover.strongEnough(p)) return view(npc, line("captain_unmoved"), DialogueMood.ANGRY, List.of(bye()));
                return Takeover.captainYields(npc, p, true) ? view(npc, line(option), DialogueMood.WORRIED, List.of(bye())) : null;
            }
            case "trade" -> {
                var offers = StandingService.adjustShopOffers(p, r.realm.faction, ReachShop.offers(r.realm));
                ModNetwork.sendToPlayer(p, new OpenTradePacket(npc.getId(), ReachShop.id(r.realm), offers, ShopStockData.remaining(p, ReachShop.id(r.realm), offers)));
                return null;
            }
            case "quest_hunt", "quest_goods" -> {
                CompoundTag q = new CompoundTag();
                q.putString("Kind", option);
                ReachProgress.data(p).put("quest_" + r.realm.id, q);
                return home(npc, p, option.equals("quest_hunt") ? line(r.realm.id + ".hunt", QUEST_KILLS)
                        : line(r.realm.id + ".goods", QUEST_GOODS, goods(r.realm).getDescription()));
            }
            case "quest_done" -> { return home(npc, p, finish(p, r.realm)); }
            case "keeper_walk" -> {
                ReachTowers.toFoot(p, r.realm);
                return null;
            }
            case "pact" -> {
                return view(npc, line(r.realm.id + ".pact"), DialogueMood.NEUTRAL, List.of(ask("pact_yes", OptionKind.ACTION), bye()));
            }
            case "pact_yes" -> {
                if (!r.elder() || !StandingService.band(p, r.realm.faction).atLeast(StandingBand.EXALTED)) return null;
                ReachPacts.make(p, r.realm);
                return home(npc, p, line(r.realm.id + ".pact_made"));
            }
            case "more" -> { return home(npc, p, line(r.realm.id + ".chat." + npc.getRandom().nextInt(CHAT))); }
            case "bye" -> { return null; }
            default -> { return home(npc, p, line(option)); }
        }
    }

    // ------------------------------------------------------------------ errands

    public static Item goods(Realm r) { return r == Realm.UPPER ? ReachItems.VIGIL_FEATHER.get() : ReachItems.CINDER_LINK.get(); }

    /** Counts a kill toward the errand of that realm. */
    public static void onKill(ServerPlayer p, Realm r) {
        CompoundTag q = ReachProgress.data(p).getCompound("quest_" + r.id);
        if (!q.getString("Kind").equals("quest_hunt") || q.getInt("Have") >= QUEST_KILLS) return;
        q.putInt("Have", q.getInt("Have") + 1);
        p.displayClientMessage(Component.translatable("message.projectzero.reach.hunt", q.getInt("Have"), QUEST_KILLS), true);
    }

    private static Component finish(ServerPlayer p, Realm r) {
        CompoundTag q = ReachProgress.data(p).getCompound("quest_" + r.id);
        if (q.getString("Kind").equals("quest_hunt")) {
            if (q.getInt("Have") < QUEST_KILLS) return line(r.id + ".hunt_more", QUEST_KILLS - q.getInt("Have"));
        } else {
            int have = p.getInventory().countItem(goods(r));
            if (have < QUEST_GOODS) return line(r.id + ".goods_more", QUEST_GOODS - have);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(goods(r)), QUEST_GOODS, p.inventoryMenu.getCraftSlots());
        }
        ReachProgress.data(p).remove("quest_" + r.id);
        StandingService.addStanding(p, r.faction, QUEST_STANDING);
        WalletService.pay(p, QUEST_PAY);
        return line(r.id + ".thanks");
    }

    // ------------------------------------------------------------------ small things

    private static boolean has(ServerPlayer p, Item i) { return p.getInventory().countItem(i) > 0; }

    private static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    private static Component line(String id, Object... args) { return Component.translatable("dialogue.projectzero.reach." + id, args); }

    private static DialogueOption ask(String id, OptionKind kind) {
        return new DialogueOption(id, Component.translatable("dialogue.projectzero.reach.option." + id), kind);
    }

    private static DialogueOption bye() { return new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE); }

    private static DialogueView view(ReachFolkEntity npc, Component line, DialogueMood mood, List<DialogueOption> options) {
        return new DialogueView(npc.getId(), npc.name(), Component.translatable("folk.projectzero.title." + npc.role().key()), line, options, mood);
    }
}
