package com.projectzero.magic.tower;

import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.economy.WalletService;
import com.projectzero.magic.CircleRank;
import com.projectzero.magic.MageProgress;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicLessons;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.SpellSpec;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * What the Azure Spire's mages say and do (MAGIC-COMBAT-PLAN §10c): the examiner runs trials, the
 * element specialty and the standing ledger; the tailor sells robes; the archivist teaches spells
 * (three lessons a day, ultimates for Magisters), runs the magic store and a daily commission.
 */
public final class SpireDialogue {
    private SpireDialogue() {}

    private static final String[] SPECIALTIES = {"sun", "frost", "storm", "hex", "soul", "blight"};
    /** Commission parts: the same monster parts the school runes are made from. */
    private static final String[] COMMISSION_PARTS = {
            "minecraft:amethyst_shard", "projectzero:sulfur_core", "projectzero:rime_slimeball", "projectzero:cloudstep_fur",
            "projectzero:hexers_charm", "projectzero:bonecaller_fetish", "projectzero:bog_ooze", "projectzero:pillarstone_plate"};

    private static DialogueView view(SpireMageEntity npc, Component line, List<DialogueOption> options) {
        return new DialogueView(npc.getId(), Component.translatable(npc.role().titleKey()),
                Component.translatable("magic.projectzero.spire.name"), line, options);
    }

    private static DialogueOption opt(String id, String key, OptionKind kind, Object... args) {
        return new DialogueOption(id, Component.translatable(key, args), kind);
    }

    private static List<DialogueOption> backBye() {
        return List.of(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK),
                opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
    }

    private static DialogueView reply(SpireMageEntity npc, Component line) {
        return view(npc, line, backBye());
    }

    public static @Nullable DialogueView open(SpireMageEntity npc, ServerPlayer p) {
        return switch (npc.role()) {
            case EXAMINER -> openExaminer(npc, p);
            case TAILOR -> view(npc, Component.translatable("dialogue.projectzero.spire.tailor.greet"), List.of(
                    opt("shop", "dialogue.projectzero.spire.opt.shop", OptionKind.TRADE),
                    opt("robes", "dialogue.projectzero.spire.tailor.opt.robes", OptionKind.TALK),
                    opt("loom", "dialogue.projectzero.spire.tailor.opt.loom", OptionKind.TALK),
                    opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)));
            case ARCHIVIST -> openArchivist(npc, p);
            default -> null;
        };
    }

    public static @Nullable DialogueView choose(SpireMageEntity npc, ServerPlayer p, String id) {
        if ("bye".equals(id)) return null;
        if ("back".equals(id)) return open(npc, p);
        if ("shop".equals(id)) {
            String shop = SpireShop.shopFor(npc.role());
            List<ShopOffer> offers = SpireShop.offers(shop);
            ModNetwork.sendToPlayer(p, new OpenTradePacket(npc.getId(), shop, offers, ShopStockData.remaining(p, shop, offers)));
            return null;
        }
        return switch (npc.role()) {
            case EXAMINER -> chooseExaminer(npc, p, id);
            case TAILOR -> reply(npc, Component.translatable("dialogue.projectzero.spire.tailor." + ("loom".equals(id) ? "loom" : "robes")));
            case ARCHIVIST -> chooseArchivist(npc, p, id);
            default -> null;
        };
    }

    // ---- examiner ----

    private static DialogueView openExaminer(SpireMageEntity npc, ServerPlayer p) {
        int circle = CircleRank.of(p);
        List<DialogueOption> o = new ArrayList<>();
        if (circle < CircleRank.MAX) {
            o.add(opt("trial", "dialogue.projectzero.spire.examiner.opt.trial", OptionKind.ACTION,
                    SkillService.roman(circle + 1), MagicRules.TRIAL_FEE[circle + 1]));
        }
        o.add(opt("about", "dialogue.projectzero.spire.examiner.opt.about", OptionKind.TALK));
        if (circle >= MagicRules.SPECIALTY_CIRCLE && MageProgress.jobElement(p) == null) {
            o.add(opt("specialty", "dialogue.projectzero.spire.examiner.opt.specialty", OptionKind.TALK));
        }
        o.add(opt("standing", "dialogue.projectzero.spire.opt.standing", OptionKind.TALK));
        o.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
        return view(npc, Component.translatable("dialogue.projectzero.spire.examiner.greet", SkillService.roman(circle),
                SpireStanding.rankName(SpireStanding.rank(p))), o);
    }

    private static @Nullable DialogueView chooseExaminer(SpireMageEntity npc, ServerPlayer p, String id) {
        switch (id) {
            case "trial" -> {
                Component block = CircleTrialService.blocker(p);
                if (block != null) return reply(npc, block);
                int next = CircleRank.of(p) + 1;
                return view(npc, Component.translatable("dialogue.projectzero.spire.examiner.confirm", SkillService.roman(next),
                        CircleTrialService.stagesFor(next).size(), MagicRules.TRIAL_FEE[next]), List.of(
                        opt("trial_go", "dialogue.projectzero.spire.examiner.opt.begin", OptionKind.ACTION),
                        opt("back", "dialogue.projectzero.choice.never_mind", OptionKind.TALK)));
            }
            case "trial_go" -> {
                Component err = CircleTrialService.start(p, npc);
                return err == null ? null : reply(npc, err);
            }
            case "about" -> {
                return reply(npc, Component.translatable("dialogue.projectzero.spire.examiner.about"));
            }
            case "standing" -> {
                return reply(npc, standingLine(p));
            }
            case "specialty" -> {
                List<DialogueOption> o = new ArrayList<>();
                for (String el : SPECIALTIES) {
                    o.add(new DialogueOption("spec_" + el, Component.translatable("magic.projectzero.element." + el), OptionKind.ACTION));
                }
                MagicElement cur = MageProgress.specialty(p);
                return view(npc, Component.translatable("dialogue.projectzero.spire.examiner.specialty",
                        cur == null ? Component.translatable("magic.projectzero.element.none")
                                : Component.translatable("magic.projectzero.element." + cur.id())), o);
            }
            default -> {
                if (id.startsWith("spec_")) {
                    MagicElement el = MagicElement.byName(id.substring(5));
                    if (el == null) return null;
                    String err = MageProgress.setSpecialty(p, el);
                    if (err != null) return reply(npc, Component.literal(err));
                    MageProgress.grantRitual(p);
                    return reply(npc, Component.translatable("dialogue.projectzero.spire.examiner.specialty_set",
                            Component.translatable("magic.projectzero.element." + el.id())));
                }
                return null;
            }
        }
    }

    private static Component standingLine(ServerPlayer p) {
        int rank = SpireStanding.rank(p);
        int s = SpireStanding.standing(p);
        if (rank + 1 >= MagicRules.STANDING_RANKS.length) {
            return Component.translatable("dialogue.projectzero.spire.standing_max", SpireStanding.rankName(rank), s);
        }
        return Component.translatable("dialogue.projectzero.spire.standing", SpireStanding.rankName(rank), s,
                SpireStanding.rankName(rank + 1), MagicRules.STANDING_RANKS[rank + 1]);
    }

    // ---- archivist ----

    private static DialogueView openArchivist(SpireMageEntity npc, ServerPlayer p) {
        List<DialogueOption> o = new ArrayList<>();
        o.add(opt("lessons", "dialogue.projectzero.spire.archivist.opt.lessons", OptionKind.TALK));
        if (CircleRank.of(p) >= 6) o.add(opt("ultimates", "dialogue.projectzero.spire.archivist.opt.ultimates", OptionKind.TALK));
        o.add(opt("shop", "dialogue.projectzero.spire.opt.shop", OptionKind.TRADE));
        o.add(opt("commission", "dialogue.projectzero.spire.archivist.opt.commission", OptionKind.TALK));
        o.add(opt("standing", "dialogue.projectzero.spire.opt.standing", OptionKind.TALK));
        o.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
        return view(npc, Component.translatable("dialogue.projectzero.spire.archivist.greet"), o);
    }

    private static long day(ServerPlayer p) {
        return p.serverLevel().getDayTime() / 24000L;
    }

    private static @Nullable DialogueView chooseArchivist(SpireMageEntity npc, ServerPlayer p, String id) {
        switch (id) {
            case "standing" -> {
                return reply(npc, standingLine(p));
            }
            case "lessons" -> {
                List<Skill> list = lessons(p);
                if (list.isEmpty()) return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.no_lessons"));
                List<DialogueOption> o = new ArrayList<>();
                for (Skill s : list) {
                    o.add(new DialogueOption("learn:" + s.id(), Component.translatable("dialogue.projectzero.spire.archivist.lesson",
                            s.displayName(), SkillService.roman(s.spell().tier()), MagicRules.LESSON_PRICE[s.spell().tier()]), OptionKind.ACTION));
                }
                o.add(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
                return view(npc, Component.translatable("dialogue.projectzero.spire.archivist.lessons"), o);
            }
            case "ultimates" -> {
                if (SpireStanding.rank(p) < MagicRules.ULTIMATE_STANDING_RANK) {
                    return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.ultimate_standing",
                            SpireStanding.rankName(MagicRules.ULTIMATE_STANDING_RANK)));
                }
                List<Skill> list = ultimates(p);
                if (list.isEmpty()) return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.no_ultimates"));
                List<DialogueOption> o = new ArrayList<>();
                for (Skill s : list.subList(0, Math.min(5, list.size()))) {
                    o.add(new DialogueOption("learn:" + s.id(), Component.translatable("dialogue.projectzero.spire.archivist.lesson",
                            s.displayName(), SkillService.roman(s.spell().tier()), MagicRules.LESSON_PRICE[s.spell().tier()]), OptionKind.ACTION));
                }
                o.add(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
                return view(npc, Component.translatable("dialogue.projectzero.spire.archivist.ultimates"), o);
            }
            case "commission" -> {
                Item part = commissionPart(p);
                if (SpireStanding.data(p).getLong("commission_day") == day(p) + 1) {
                    return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.commission_done"));
                }
                Component name = new ItemStack(part).getHoverName();
                boolean has = count(p, part) >= MagicRules.COMMISSION_COUNT;
                List<DialogueOption> o = new ArrayList<>();
                if (has) o.add(opt("deliver", "dialogue.projectzero.spire.archivist.opt.deliver", OptionKind.ACTION,
                        MagicRules.COMMISSION_COUNT, name));
                o.add(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
                return view(npc, Component.translatable("dialogue.projectzero.spire.archivist.commission", MagicRules.COMMISSION_COUNT,
                        name, MagicRules.COMMISSION_MARKS, MagicRules.COMMISSION_STANDING), o);
            }
            case "deliver" -> {
                Item part = commissionPart(p);
                if (SpireStanding.data(p).getLong("commission_day") == day(p) + 1 || count(p, part) < MagicRules.COMMISSION_COUNT) {
                    return open(npc, p);
                }
                take(p, part, MagicRules.COMMISSION_COUNT);
                var t = SpireStanding.data(p);
                t.putLong("commission_day", day(p) + 1);
                SpireStanding.save(p, t);
                WalletService.pay(p, MagicRules.COMMISSION_MARKS);
                SpireStanding.add(p, MagicRules.COMMISSION_STANDING);
                p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.0F);
                return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.delivered",
                        MagicRules.COMMISSION_MARKS, MagicRules.COMMISSION_STANDING));
            }
            default -> {
                if (!id.startsWith("learn:")) return null;
                Skill s = SkillRegistry.get(ResourceLocation.parse(id.substring(6)));
                if (s == null || !s.isSpell()) return null;
                boolean ultimate = s.spell().role() == SpellSpec.Role.ULTIMATE;
                if (!(ultimate ? ultimates(p) : lessons(p)).contains(s)) return open(npc, p);
                long price = MagicRules.LESSON_PRICE[s.spell().tier()];
                if (!p.getAbilities().instabuild && !WalletService.charge(p, price)) {
                    return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.no_funds", price));
                }
                SkillService.learn(p, s, true);
                p.level().playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
                return reply(npc, Component.translatable("dialogue.projectzero.spire.archivist.taught", s.displayName()));
            }
        }
    }

    /** Three spells a day the player can cast but hasn't learned (tier III and up need Initiate standing). */
    static List<Skill> lessons(ServerPlayer p) {
        var learned = SkillService.get(p).learned();
        List<Skill> pool = new ArrayList<>();
        for (Skill s : SkillRegistry.all()) {
            if (!s.isSpell() || learned.contains(s.id())) continue;
            if (!MagicLessons.droppable(s, MageProgress.tierCap(p, s.spell()))) continue;
            if (s.spell().tier() >= 3 && SpireStanding.rank(p) < 1) continue;
            pool.add(s);
        }
        pool.sort(Comparator.comparing(s -> s.id().toString()));
        Collections.shuffle(pool, new Random(day(p) * 31L + p.getUUID().hashCode()));
        return pool.subList(0, Math.min(MagicRules.LESSONS_PER_DAY, pool.size()));
    }

    /** Ultimates up to the player's Circle, not yet learned. */
    static List<Skill> ultimates(ServerPlayer p) {
        var learned = SkillService.get(p).learned();
        List<Skill> out = new ArrayList<>();
        for (Skill s : SkillRegistry.all()) {
            if (s.isSpell() && s.spell().role() == SpellSpec.Role.ULTIMATE && s.spell().tier() <= CircleRank.of(p)
                    && !learned.contains(s.id())) out.add(s);
        }
        out.sort(Comparator.comparing(s -> s.id().toString()));
        return out;
    }

    private static Item commissionPart(ServerPlayer p) {
        String id = COMMISSION_PARTS[(int) Math.floorMod(day(p), (long) COMMISSION_PARTS.length)];
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(id));
        return it == null ? net.minecraft.world.item.Items.AMETHYST_SHARD : it;
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(item)) n += s.getCount();
        return n;
    }

    private static void take(ServerPlayer p, Item item, int amount) {
        for (ItemStack s : p.getInventory().items) {
            if (amount <= 0) break;
            if (!s.is(item)) continue;
            int t = Math.min(amount, s.getCount());
            s.shrink(t);
            amount -= t;
        }
        p.inventoryMenu.broadcastChanges();
    }
}
