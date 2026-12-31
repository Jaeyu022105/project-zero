package com.projectzero.peoples;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.forged.ForgedWeaponItem;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.grandmaster.GrandmasterRules;
import com.projectzero.grandmaster.GrandmasterService;
import com.projectzero.grandmaster.PlayerGrandmaster;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.registry.ModEntities;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import com.projectzero.titles.MilestoneTracker;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Grandmaster paths of the elves and the dwarves (DESIGN-DOCUMENT.md §48; the rules every path shares are §22i).
 *
 * <p>Elves: listen to the tree for five nights, carry a seed of light from its crown to its roots without striking a
 * blow, answer the elder, and stand against the bladesinger while the roots bloom underfoot. Gives Spirit Affinity.
 * Dwarves: keep time at the great anvil on seven days, hold a line against orcs, bring the thane a weapon worth the
 * name, and stand against the thane while the forge vents open. Gives Anvil Heart.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FolkTrials {
    private FolkTrials() {}

    private static final String ELVES = GrandmasterRules.PATH_ELVES, DWARVES = GrandmasterRules.PATH_DWARVES;

    /** A trial somebody is in the middle of. Nothing of it is saved: whoever leaves starts it again. */
    private abstract static class Session {
        final long start;
        final UUID folk;
        final BlockPos centre;
        final List<UUID> foes = new ArrayList<>();

        Session(ServerPlayer p, FolkEntity folk, BlockPos centre) {
            this.start = p.serverLevel().getGameTime();
            this.folk = folk.getUUID();
            this.centre = centre.immutable();
        }

        long age(ServerPlayer p) { return p.serverLevel().getGameTime() - start; }

        abstract void tick(ServerPlayer p);

        /** For tests. */
        String describe(ServerPlayer p) { return "age " + age(p) + ", foes " + foesLeft(p); }

        void hurt(ServerPlayer p, LivingHurtEvent e) {}

        void struck(ServerPlayer p, LivingHurtEvent e) {}

        void end(ServerPlayer p) {
            for (UUID id : foes) if (p.serverLevel().getEntity(id) instanceof Mob m) {
                puff(p.serverLevel(), ParticleTypes.POOF, m.position().add(0, 1, 0), 8, 0.4);
                m.discard();
            }
        }

        long foesLeft(ServerPlayer p) {
            return foes.stream().filter(id -> p.serverLevel().getEntity(id) instanceof LivingEntity l && l.isAlive()).count();
        }

        void spawn(ServerPlayer p, EntityType<? extends Mob> type, double angle, double r) {
            ServerLevel level = p.serverLevel();
            BlockPos at = NpcFooting.nearestStandable(level, BlockPos.containing(p.getX() + Math.cos(angle) * r, p.getY(), p.getZ() + Math.sin(angle) * r), 6);
            Mob m = at == null ? null : type.create(level);
            if (m == null) return;
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) Math.toDegrees(angle) + 90, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            m.setTarget(p);
            level.addFreshEntity(m);
            puff(level, ParticleTypes.LARGE_SMOKE, m.position().add(0, 1, 0), 14, 0.5);
            foes.add(m.getUUID());
        }
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> QUESTION = new ConcurrentHashMap<>();
    private static final List<Question> QUESTIONS = loadQuestions();

    private record Question(String question, List<String> answers, int correct, List<String> replies) {}

    // ------------------------------------------------------------------ asking for a path

    /** What stands between a player and a people's path, or null. Called by GrandmasterService.validateStart. */
    public static @Nullable Component startRequirement(ServerPlayer player, String pathId) {
        People people = ELVES.equals(pathId) ? People.ELVES : DWARVES.equals(pathId) ? People.DWARVES : null;
        if (people == null) return null;
        if (StandingService.band(player, people.faction()) != StandingBand.EXALTED) return say("need.standing", people.displayName());
        int errands = FolkDialogue.errandsDone(people, player);
        if (errands < FolkRules.ERRANDS_FOR_PATH) return say("need.errands", errands, FolkRules.ERRANDS_FOR_PATH);
        EntityType<?> boss = people == People.ELVES ? ModEntities.NITHRAK.get() : ModEntities.ORC_WARBOSS.get();
        if (MilestoneTracker.get(player).killsOf(BuiltInRegistries.ENTITY_TYPE.getKey(boss)) <= 0) return say("need.boss", boss.getDescription());
        return null;
    }

    private static Component say(String key, Object... args) { return FolkDialogue.tr("trial." + key, args); }

    /** Why somebody may not start now, in words the player's own game translates. */
    private static Component refusal(ServerPlayer p, String path, String err) {
        Component need = startRequirement(p, path);
        return need == null ? Component.literal(err) : need;
    }

    private static String path(FolkEntity folk) { return folk.people() == People.ELVES ? ELVES : DWARVES; }

    static void options(FolkEntity folk, ServerPlayer player, List<DialogueOption> out) {
        if (!folk.role().master() && !folk.role().teacher()) return;
        PlayerGrandmaster d = GrandmasterService.get(player);
        String path = path(folk);
        if (!path.equals(d.activePathId())) {
            if (folk.role().teacher() && !path.equals(d.masteredPathId())) out.add(FolkDialogue.act("gm_ask", FolkDialogue.tr("trial.option.ask")));
            return;
        }
        int step = d.currentStep();
        if (step == 4 ? folk.role().master() : folk.role().teacher() && step >= 1 && step <= 3)
            out.add(FolkDialogue.act("gm_step", FolkDialogue.tr("trial.option." + path + "." + step)));
    }

    static @Nullable DialogueView choose(FolkEntity folk, ServerPlayer player, String id) {
        if (!folk.role().master() && !folk.role().teacher()) return null;
        String path = path(folk);
        PlayerGrandmaster d = GrandmasterService.get(player);
        if (id.equals("gm_ask")) {
            String err = GrandmasterService.validateStart(player, path);
            if (err != null) return answer(folk, refusal(player, path, err));
            List<DialogueOption> opts = new ArrayList<>();
            opts.add(FolkDialogue.act("gm_begin", FolkDialogue.tr("trial.option.begin")));
            opts.add(FolkDialogue.bye());
            return FolkDialogue.view(folk, FolkDialogue.tr("trial." + path + ".offer"), opts);
        }
        if (id.equals("gm_begin")) {
            String err = GrandmasterService.startPath(player, path, false);
            return answer(folk, err != null ? refusal(player, path, err) : FolkDialogue.tr("trial." + path + ".1.told"));
        }
        if (!path.equals(d.activePathId())) return null;
        if (id.startsWith("gm_q_")) return question(folk, player, id);
        if (!id.equals("gm_step")) return null;
        long wait = GrandmasterService.cooldownDaysRemaining(player, d);
        if (wait > 0) return answer(folk, Component.translatable("message.projectzero.grandmaster.step_cooldown", wait));
        if (SESSIONS.containsKey(player.getUUID())) return answer(folk, FolkDialogue.tr("trial.busy"));
        return begin(folk, player, path, d.currentStep());
    }

    private static DialogueView answer(FolkEntity folk, Component line) { return FolkDialogue.view(folk, line, List.of(FolkDialogue.bye())); }

    private static @Nullable DialogueView begin(FolkEntity folk, ServerPlayer p, String path, int step) {
        boolean elves = path.equals(ELVES);
        long day = p.serverLevel().getDayTime() / 24000L;
        PlayerGrandmaster d = GrandmasterService.get(p);
        switch (step) {
            case 1 -> {
                if (d.lastMorningDay() == day) return answer(folk, FolkDialogue.tr("trial." + path + ".1.today"));
                if (elves && !night(p.serverLevel())) return answer(folk, FolkDialogue.tr("trial.elves.1.by_night"));
                start(p, elves ? new Listening(p, folk) : new Heat(p, folk), path + ".1.start");
            }
            case 2 -> start(p, elves ? new Seedlight(p, folk) : new HeldLine(p, folk), path + ".2.start");
            case 3 -> {
                if (!elves) return masterwork(folk, p);
                QUESTION.put(p.getUUID(), 0);
                return ask(folk, 0, null);
            }
            case 4 -> {
                BlockPos ring = ring(folk);
                if (folk.blockPosition().distSqr(ring) > 20 * 20 || p.blockPosition().distSqr(ring) > 20 * 20) return answer(folk, FolkDialogue.tr("trial." + path + ".4.elsewhere"));
                if (SESSIONS.values().stream().anyMatch(s -> s instanceof Duel && s.folk.equals(folk.getUUID()))) return answer(folk, FolkDialogue.tr("trial.busy"));
                start(p, new Duel(p, folk, ring), path + ".4.start");
            }
            default -> {}
        }
        return null;
    }

    private static boolean night(ServerLevel level) {
        long t = Math.floorMod(level.getDayTime(), 24000L);
        return t >= 13000 && t < 23000;
    }

    /** Where a master fights: the elves' at work, the thane's away from the anvil. */
    private static BlockPos ring(FolkEntity folk) {
        BlockPos p = folk.npcPlaces().dawnSpot();
        if (p == null) p = folk.npcPlaces().workplace();
        return p == null ? folk.blockPosition() : p;
    }

    private static void start(ServerPlayer p, Session s, String key) {
        SESSIONS.put(p.getUUID(), s);
        notice(p, NoticeType.QUEST, key);
    }

    private static void notice(ServerPlayer p, NoticeType type, String key, Object... args) {
        Component msg = FolkDialogue.tr("trial." + key, args).withStyle(type == NoticeType.WARNING ? ChatFormatting.YELLOW : ChatFormatting.AQUA);
        SystemNotices.system(p, type, FolkDialogue.tr("trial.header"), msg, msg);
    }

    private static void stop(ServerPlayer p) {
        Session s = SESSIONS.remove(p.getUUID());
        if (s != null) s.end(p);
    }

    /** Lost: the trial can be tried again after the usual days. */
    private static void fail(ServerPlayer p, String key) {
        stop(p);
        GrandmasterService.failStep(p);
        notice(p, NoticeType.WARNING, key);
        p.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7F, 0.8F);
    }

    private static void pass(ServerPlayer p, String path, int step) {
        stop(p);
        if (step >= 4) GrandmasterService.complete(p, path);
        else GrandmasterService.advance(p, step + 1, "folk.projectzero.trial." + path + "." + step + ".done");
    }

    /** One of several days of a first trial is done. */
    private static void dayDone(ServerPlayer p, String path, int needed) {
        PlayerGrandmaster d = GrandmasterService.get(p);
        d.setLastMorningDay(p.serverLevel().getDayTime() / 24000L);
        d.setMorningsDone(d.morningsDone() + 1);
        if (d.morningsDone() >= needed) {
            GrandmasterService.set(p, d);
            pass(p, path, 1);
            return;
        }
        stop(p);
        GrandmasterService.set(p, d);
        notice(p, NoticeType.QUEST, path + ".1.day", d.morningsDone(), needed);
    }

    private static void bar(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(FolkDialogue.tr("trial." + key, args).withStyle(ChatFormatting.AQUA), true);
    }

    private static void puff(ServerLevel level, ParticleOptions what, Vec3 at, int n, double spread) {
        level.sendParticles(what, at.x, at.y, at.z, n, spread, spread, spread, 0.02);
    }

    private static void sound(ServerPlayer p, Vec3 at, SoundEvent s, float volume, float pitch) {
        p.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.NEUTRAL, volume, pitch);
    }

    // ------------------------------------------------------------------ elves 1: the listening

    /** Stand still at night beside the elder; lights rise in the dark one after another and want to be looked at. */
    private static final class Listening extends Session {
        private Vec3 stand, wisp;
        private int seen, left;

        Listening(ServerPlayer p, FolkEntity folk) {
            super(p, folk, folk.blockPosition());
            stand = p.position();
        }

        @Override
        String describe(ServerPlayer p) { return "seen " + seen + ", light " + (wisp == null ? "-" : wisp.x + " " + wisp.y + " " + wisp.z); }

        @Override
        void tick(ServerPlayer p) {
            if (age(p) < 60) {
                stand = p.position();      // time to find a place
                return;
            }
            if (p.position().distanceToSqr(stand) > 2.2 || p.distanceToSqr(Vec3.atCenterOf(centre)) > FolkRules.LISTEN_RADIUS * FolkRules.LISTEN_RADIUS * 4) {
                failDay(p, "elves.1.moved");
                return;
            }
            ServerLevel level = p.serverLevel();
            if (wisp == null) {
                if (p.getRandom().nextInt(25) != 0) return;
                double a = p.getRandom().nextDouble() * Math.PI * 2, r = 5 + p.getRandom().nextDouble() * 4;
                wisp = p.getEyePosition().add(Math.cos(a) * r, p.getRandom().nextDouble() * 4 - 1, Math.sin(a) * r);
                left = FolkRules.WISP_TICKS;
                sound(p, wisp, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.7F + seen * 0.1F);
            }
            wisp = wisp.add(0, Math.sin(age(p) * 0.15) * 0.03, 0);
            level.sendParticles(p, ParticleTypes.END_ROD, true, wisp.x, wisp.y, wisp.z, 2, 0.08, 0.08, 0.08, 0.005);
            level.sendParticles(p, ParticleTypes.GLOW, true, wisp.x, wisp.y, wisp.z, 1, 0.12, 0.12, 0.12, 0);
            if (p.getLookAngle().dot(wisp.subtract(p.getEyePosition()).normalize()) > 0.975) {
                seen++;
                puff(level, ParticleTypes.END_ROD, wisp, 14, 0.3);
                sound(p, wisp, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 0.8F + seen * 0.12F);
                wisp = null;
                bar(p, "elves.1.seen", seen, FolkRules.WISPS);
                if (seen >= FolkRules.WISPS) dayDone(p, ELVES, FolkRules.NIGHTS);
            } else if (--left <= 0) failDay(p, "elves.1.missed");
        }
    }

    /** A lost night or heat costs nothing but the attempt. */
    private static void failDay(ServerPlayer p, String key) {
        stop(p);
        notice(p, NoticeType.WARNING, key);
    }

    // ------------------------------------------------------------------ elves 2: the seedlight

    private static final class Seedlight extends Session {
        private int hits;
        private boolean struck;

        Seedlight(ServerPlayer p, FolkEntity folk) { super(p, folk, p.blockPosition()); }

        @Override
        void tick(ServerPlayer p) {
            long age = age(p);
            if (struck) { fail(p, "elves.2.struck"); return; }
            if (hits >= FolkRules.SEED_HITS) { fail(p, "elves.2.out"); return; }
            if (age > FolkRules.SEED_TICKS) { fail(p, "elves.2.late"); return; }
            if (p.isPassenger() || p.isFallFlying() || p.getAbilities().flying && !p.isCreative()) { fail(p, "elves.2.flew"); return; }
            // carried low and to the left, so that it lights the way and does not blind
            Vec3 ahead = Vec3.directionFromRotation(0, p.getYRot());
            Vec3 hand = p.position().add(ahead.scale(1.3)).add(ahead.yRot((float) Math.PI / 2).scale(0.7)).add(0, 0.9, 0);
            if (age % 4 == 0) puff(p.serverLevel(), hits == 0 ? ParticleTypes.END_ROD : hits == 1 ? ParticleTypes.GLOW : ParticleTypes.SMALL_FLAME, hand, 1, 0.04);
            int down = centre.getY() - p.blockPosition().getY();
            if (age % 20 == 0) bar(p, "elves.2.bar", Math.max(0, FolkRules.SEED_DEPTH - down), FolkRules.SEED_HITS - hits, (FolkRules.SEED_TICKS - age) / 20);
            if (age > 60 && age % FolkRules.SEED_FOE_EVERY == 0 && foes.size() < FolkRules.SEED_FOES)
                spawn(p, foes.size() % 3 == 2 ? ModEntities.DUSK_BLADE.get() : ModEntities.DUSK_ARCHER.get(), p.getRandom().nextDouble() * Math.PI * 2, 12);
            if (down >= FolkRules.SEED_DEPTH && p.onGround()) {
                puff(p.serverLevel(), ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 0.6, 0), 60, 1.6);
                sound(p, p.position(), SoundEvents.FLOWERING_AZALEA_PLACE, 1, 0.8F);
                pass(p, ELVES, 2);
            }
        }

        @Override
        void hurt(ServerPlayer p, LivingHurtEvent e) {
            hits++;
            sound(p, p.position(), SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent e) { struck = true; }
    }

    // ------------------------------------------------------------------ elves 3: the elder's questions

    private static DialogueView ask(FolkEntity folk, int n, @Nullable String before) {
        Question q = QUESTIONS.get(n);
        List<DialogueOption> opts = new ArrayList<>();
        for (int i = 0; i < q.answers.size(); i++) opts.add(new DialogueOption("gm_q_" + n + "_" + i, Component.literal(q.answers.get(i)), OptionKind.TALK));
        return FolkDialogue.view(folk, Component.literal(before == null ? q.question : before + " " + q.question), opts);
    }

    private static @Nullable DialogueView question(FolkEntity folk, ServerPlayer p, String id) {
        String[] part = id.split("_");
        Integer at = QUESTION.get(p.getUUID());
        if (part.length != 4 || at == null || !part[2].equals(at.toString()) || GrandmasterService.get(p).currentStep() != 3) return null;
        Question q = QUESTIONS.get(at);
        int answer = part[3].charAt(0) - '0';
        if (answer < 0 || answer >= q.answers.size()) return null;
        String reply = q.replies.get(answer);
        if (answer != q.correct) {
            QUESTION.remove(p.getUUID());
            GrandmasterService.failStep(p);
            return answer(folk, Component.literal(reply));
        }
        if (at + 1 < QUESTIONS.size()) {
            QUESTION.put(p.getUUID(), at + 1);
            return ask(folk, at + 1, reply);
        }
        QUESTION.remove(p.getUUID());
        pass(p, ELVES, 3);
        return answer(folk, Component.literal(reply));
    }

    private static List<Question> loadQuestions() {
        try (var in = FolkTrials.class.getClassLoader().getResourceAsStream("data/projectzero/grandmaster/elder_questions.json")) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<Question> out = new ArrayList<>();
            for (JsonElement el : root.getAsJsonArray("questions")) {
                JsonObject q = el.getAsJsonObject();
                List<String> answers = new ArrayList<>(), replies = new ArrayList<>();
                q.getAsJsonArray("answers").forEach(a -> answers.add(a.getAsString()));
                q.getAsJsonArray("replies").forEach(a -> replies.add(a.getAsString()));
                out.add(new Question(q.get("question").getAsString(), answers, q.get("correct").getAsInt(), replies));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("elder_questions.json", e);
        }
    }

    // ------------------------------------------------------------------ dwarves 1: seven heats

    /** The iron glows, the thane counts, and the hammer has to fall on the count. */
    private static final class Heat extends Session {
        private int blow, good;
        private long beat;
        private boolean armed = true;

        Heat(ServerPlayer p, FolkEntity folk) {
            super(p, folk, folk.blockPosition());
            beat = start + 80;
        }

        @Override
        String describe(ServerPlayer p) { return "good " + good + " of " + blow + ", next in " + (beat - p.serverLevel().getGameTime()); }

        @Override
        void tick(ServerPlayer p) {
            if (p.distanceToSqr(Vec3.atCenterOf(centre)) > FolkRules.ANVIL_RADIUS * FolkRules.ANVIL_RADIUS * 4) { failDay(p, "dwarves.1.left"); return; }
            long now = p.serverLevel().getGameTime(), to = beat - now;
            Vec3 iron = p.position().add(p.getLookAngle().multiply(1.1, 0, 1.1)).add(0, 1.0, 0);
            // a rising call before each blow, so it can be heard as well as seen
            if (to == 20 || to == 10) {
                sound(p, iron, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1, to == 20 ? 0.8F : 1.1F);
                puff(p.serverLevel(), ParticleTypes.SMALL_FLAME, iron, to == 20 ? 3 : 6, 0.12);
                p.displayClientMessage(FolkDialogue.tr(to == 20 ? "trial.dwarves.1.one" : "trial.dwarves.1.two").withStyle(ChatFormatting.GOLD), true);
            }
            if (to == 0) p.displayClientMessage(FolkDialogue.tr("trial.dwarves.1.strike").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), true);
            boolean swing = p.swinging && armed;
            armed = !p.swinging;
            if (swing && Math.abs(to) <= FolkRules.BLOW_WINDOW) {
                good++;
                next(p, iron, true);
            } else if (swing && to <= 20 || to < -FolkRules.BLOW_WINDOW) next(p, iron, false);
        }

        private void next(ServerPlayer p, Vec3 iron, boolean rang) {
            sound(p, iron, rang ? SoundEvents.ANVIL_LAND : SoundEvents.ANVIL_BREAK, 0.6F, rang ? 1.2F + good * 0.03F : 0.7F);
            puff(p.serverLevel(), rang ? ParticleTypes.LAVA : ParticleTypes.SMOKE, iron, rang ? 6 : 10, 0.15);
            blow++;
            bar(p, rang ? "dwarves.1.rang" : "dwarves.1.dull", good, blow, FolkRules.BLOWS);
            if (blow - good > FolkRules.BLOWS - FolkRules.BLOWS_NEEDED) { failDay(p, "dwarves.1.cold"); return; }
            if (blow >= FolkRules.BLOWS) { dayDone(p, DWARVES, FolkRules.HEATS); return; }
            // the count gets quicker and less even as the iron cools
            beat = p.serverLevel().getGameTime() + 46 - blow + p.getRandom().nextInt(4 + blow * 2);
        }
    }

    // ------------------------------------------------------------------ dwarves 2: the held line

    private static final class HeldLine extends Session {
        private int wave, out;

        HeldLine(ServerPlayer p, FolkEntity folk) { super(p, folk, ring(folk)); }

        @Override
        void tick(ServerPlayer p) {
            double d = Math.sqrt(p.distanceToSqr(Vec3.atBottomCenterOf(centre)));
            if (wave == 0) {
                // the fight begins once the player has walked to the ring
                if (d < FolkRules.LINE_RADIUS - 2) wave(p);
                else if (age(p) % 40 == 0) bar(p, "dwarves.2.walk", (int) d);
                if (age(p) > 20 * 120) failDay(p, "dwarves.2.late");
                return;
            }
            ServerLevel level = p.serverLevel();
            if (age(p) % 5 == 0) for (int k = 0; k < 24; k++) {
                double a = k * Math.PI / 12 + age(p) * 0.01;
                level.sendParticles(d > FolkRules.LINE_RADIUS ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                        centre.getX() + 0.5 + Math.cos(a) * FolkRules.LINE_RADIUS, centre.getY() + 0.15, centre.getZ() + 0.5 + Math.sin(a) * FolkRules.LINE_RADIUS, 1, 0, 0, 0, 0);
            }
            if (d > FolkRules.LINE_RADIUS) {
                if (out % 20 == 0) bar(p, "dwarves.2.back", (FolkRules.LINE_OUT_TICKS - out) / 20);
                if (++out > FolkRules.LINE_OUT_TICKS) fail(p, "dwarves.2.broke");
                return;
            }
            if (age(p) > FolkRules.LINE_TICKS) { fail(p, "dwarves.2.late"); return; }
            if (foesLeft(p) > 0) {
                if (age(p) % 40 == 0) bar(p, "dwarves.2.bar", wave, FolkRules.WAVES, foesLeft(p));
                return;
            }
            if (wave >= FolkRules.WAVES) pass(p, DWARVES, 2);
            else wave(p);
        }

        private void wave(ServerPlayer p) {
            wave++;
            sound(p, Vec3.atCenterOf(centre), SoundEvents.RAID_HORN.value(), 8, 0.9F);
            int n = 1 + wave;
            for (int k = 0; k < n; k++)
                spawn(p, wave == 3 && k == 0 ? ModEntities.ORC_RAVAGER.get() : k == n - 1 && wave > 1 ? ModEntities.ORC_BONECALLER.get() : ModEntities.ORC_BRUTE.get(),
                        k * Math.PI * 2 / n + wave, 7);
        }
    }

    // ------------------------------------------------------------------ dwarves 3: the masterwork

    private static final Map<Item, Integer> GIFT = Map.of(Items.NETHERITE_INGOT, 1, Items.DIAMOND, 8, Items.IRON_BLOCK, 12);

    private static DialogueView masterwork(FolkEntity folk, ServerPlayer p) {
        if (!(p.getMainHandItem().getItem() instanceof ForgedWeaponItem)) return answer(folk, FolkDialogue.tr("trial.dwarves.3.weapon"));
        for (var e : GIFT.entrySet()) if (p.getInventory().countItem(e.getKey()) < e.getValue()) return answer(folk, FolkDialogue.tr("trial.dwarves.3.metal"));
        GIFT.forEach((item, n) -> p.getInventory().clearOrCountMatchingItems(s -> s.is(item), n, p.inventoryMenu.getCraftSlots()));
        p.containerMenu.broadcastChanges();
        sound(p, folk.position(), SoundEvents.ANVIL_USE, 1, 0.8F);
        Component name = p.getMainHandItem().getHoverName();
        pass(p, DWARVES, 3);
        return answer(folk, FolkDialogue.tr("trial.dwarves.3.given", name));
    }

    // ------------------------------------------------------------------ both 4: the duel

    private static final class Duel extends Session {
        private final FloorBossController bars;
        private final String path;
        private final double hp, attack, armor;
        private @Nullable Vec3 circle;
        private int circleIn, outs;

        Duel(ServerPlayer p, FolkEntity folk, BlockPos ring) {
            super(p, folk, ring);
            path = path(folk);
            hp = folk.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
            attack = folk.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue();
            armor = folk.getAttribute(Attributes.ARMOR).getBaseValue();
            values(folk, FolkRules.DUEL_HP, FolkRules.DUEL_ATTACK, FolkRules.DUEL_ARMOR);
            p.stopRiding();
            // nobody else fights in a duel: pets sit down, summons go
            for (Entity e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(48))) {
                if (e.getPersistentData().hasUUID("OwnerUUID") && p.getUUID().equals(e.getPersistentData().getUUID("OwnerUUID"))) e.discard();
                else if (e instanceof TamableAnimal t && p.getUUID().equals(t.getOwnerUUID())) t.setOrderedToSit(true);
            }
            if (folk.isSleeping()) folk.stopSleeping();
            folk.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, weapon(folk.people()));
            folk.setDuel(true);
            folk.setTarget(p);
            p.setHealth(p.getMaxHealth());
            bars = FloorBossController.forArenaBoss(p.serverLevel(), "folk_duel_" + p.getUUID(), ring, FolkRules.DUEL_RADIUS, FolkRules.DUEL_BARS, folk);
        }

        @Override
        String describe(ServerPlayer p) {
            return "bar " + bars.currentBar() + " of " + bars.totalBars() + ", ring " + (circle == null ? "-" : circle.x + " " + circle.y + " " + circle.z + " in " + circleIn);
        }

        private static net.minecraft.world.item.ItemStack weapon(People people) {
            return new net.minecraft.world.item.ItemStack(people == People.ELVES ? com.projectzero.registry.ModItems.IRON_KATANA.get() : com.projectzero.registry.ModItems.IRON_WARHAMMER.get());
        }

        private static void values(FolkEntity f, double hp, double attack, double armor) {
            f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
            f.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attack);
            f.getAttribute(Attributes.ARMOR).setBaseValue(armor);
            f.setHealth(f.getMaxHealth());
        }

        @Override
        void tick(ServerPlayer p) {
            if (!(p.serverLevel().getEntity(folk) instanceof FolkEntity master) || !master.isAlive()) { failDay(p, "duel.gone"); return; }
            if (Math.sqrt(p.distanceToSqr(Vec3.atBottomCenterOf(centre))) > FolkRules.DUEL_RADIUS + 3 || p.getY() < centre.getY() - 3) {
                // thrown or stepped over the edge: twice the master lets it pass, the third time the duel is over
                if (++outs > FolkRules.DUEL_OUTS) { fail(p, "duel.left"); return; }
                Vec3 away = p.position().subtract(Vec3.atBottomCenterOf(centre)).multiply(1, 0, 1).normalize().scale(FolkRules.DUEL_RADIUS * 0.6);
                BlockPos back = NpcFooting.nearestStandable(p.serverLevel(), BlockPos.containing(centre.getX() + 0.5 + away.x, centre.getY(), centre.getZ() + 0.5 + away.z), 4);
                if (back == null) back = centre;
                p.setDeltaMovement(Vec3.ZERO);
                p.fallDistance = 0;
                p.teleportTo(p.serverLevel(), back.getX() + 0.5, back.getY(), back.getZ() + 0.5, p.getYRot(), p.getXRot());
                notice(p, NoticeType.WARNING, "duel.back", FolkRules.DUEL_OUTS + 1 - outs);
            }
            if (master.getY() < centre.getY() - 4) master.teleportTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5);
            if (master.getTarget() != p) master.setTarget(p);
            bars.tick(p.serverLevel(), List.of(p));
            circles(p);
        }

        /** From the second bar on the ground itself joins in: a ring is drawn under the challenger, then it goes off. */
        private void circles(ServerPlayer p) {
            if (bars.currentBar() < 2 || bars.isTransitioning()) return;
            boolean elves = path.equals(ELVES);
            ServerLevel level = p.serverLevel();
            if (circle == null) {
                if (++circleIn < FolkRules.CIRCLE_EVERY / (bars.currentBar() == 3 ? 2 : 1)) return;
                circle = new Vec3(p.getX(), p.onGround() ? p.getY() : centre.getY(), p.getZ());
                circleIn = FolkRules.CIRCLE_WARNING;
                sound(p, circle, elves ? SoundEvents.AZALEA_LEAVES_BREAK : SoundEvents.FIRECHARGE_USE, 1.2F, 0.6F);
                return;
            }
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5 + circleIn * 0.12;
                level.sendParticles(elves ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.FLAME, circle.x + Math.cos(a) * FolkRules.CIRCLE_RADIUS, circle.y + 0.1,
                        circle.z + Math.sin(a) * FolkRules.CIRCLE_RADIUS, 1, 0, 0, 0, 0);
            }
            if (--circleIn > 0) return;
            for (int k = 0; k < 5; k++) puff(level, elves ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.LAVA, circle.add(0, k * 0.5, 0), 12, FolkRules.CIRCLE_RADIUS * 0.4);
            sound(p, circle, elves ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.8F);
            if (Math.hypot(p.getX() - circle.x, p.getZ() - circle.z) < FolkRules.CIRCLE_RADIUS && Math.abs(p.getY() - circle.y) < 2.5
                    && level.getEntity(folk) instanceof FolkEntity master) {
                p.hurt(p.damageSources().indirectMagic(master, master), FolkRules.CIRCLE_DAMAGE);
                p.push(0, elves ? 0.3 : 0.4, 0);
                p.hurtMarked = true;
            }
            circle = null;
            circleIn = 0;
        }

        @Override
        void hurt(ServerPlayer p, LivingHurtEvent e) {
            float floor = Math.max(1, p.getMaxHealth() * FolkRules.DUEL_YIELD);
            if (p.getHealth() - e.getAmount() > floor) return;
            e.setCanceled(true);
            p.setHealth(floor);
            fail(p, "duel.lost");
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent e) {
            if (!(e.getEntity() instanceof FolkEntity master) || !master.getUUID().equals(folk)) return;
            if (bars.currentBar() < bars.totalBars()) {
                if (bars.interceptDamage(p.serverLevel(), master, e.getAmount())) e.setCanceled(true);
                return;
            }
            float floor = Math.max(1, master.getMaxHealth() * FolkRules.DUEL_YIELD);
            if (master.getHealth() - e.getAmount() > floor) return;
            e.setCanceled(true);
            master.setHealth(floor);
            pass(p, path, 4);
        }

        @Override
        void end(ServerPlayer p) {
            super.end(p);
            bars.clearBossBar();
            if (p.serverLevel().getEntity(folk) instanceof FolkEntity master) {
                master.setDuel(false);
                values(master, hp, attack, armor);
                master.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            }
            if (p.isAlive()) p.setHealth(p.getMaxHealth());
        }
    }

    /** Only the challenger can hurt a master in the middle of a duel. */
    static boolean duelWith(FolkEntity master, @Nullable Entity attacker) {
        return attacker != null && SESSIONS.get(attacker.getUUID()) instanceof Duel d && d.folk.equals(master.getUUID());
    }

    /** True when a click on somebody belongs to a trial and not to a talk. */
    static boolean onInteract(ServerPlayer p, FolkEntity folk) { return SESSIONS.get(p.getUUID()) instanceof Heat; }

    /** For {@code /pz folk trial}: what somebody is in the middle of. */
    static String describe(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        return s == null ? "no trial" : s.getClass().getSimpleName() + " " + s.describe(p);
    }

    // ------------------------------------------------------------------ the sixth stats

    public static int spirit(Player p) { return stat(p, ELVES); }

    public static int heart(Player p) { return stat(p, DWARVES); }

    private static int stat(Player p, String path) {
        PlayerGrandmaster d = GrandmasterService.get(p);
        return path.equals(d.masteredPathId()) ? d.specialStatValue() : 0;
    }

    private static boolean spiritMagic(@Nullable MagicElement e) { return e == MagicElement.SOUL || e == MagicElement.GEOMANCY || e == MagicElement.SUN; }

    private static boolean heavy(WeaponClass c) {
        return c == WeaponClass.HAMMER || c == WeaponClass.MACE || c == WeaponClass.AXE || c == WeaponClass.GREAT_AXE || c == WeaponClass.GREATSWORD;
    }

    private static boolean kin(Entity e) {
        EntityType<?> t = e.getType();
        return t == ModEntities.ROOTWALKER.get() || t == ModEntities.OLD_MOSSBACK.get() || t == ModEntities.THORNWALKER.get() || t == ModEntities.MIST_WRAITH.get();
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p)) return;
        Session s = SESSIONS.get(p.getUUID());
        if (s != null) s.tick(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof ServerPlayer p && victim != p) {
            if (GrandmasterService.get(p).hasMasteredPath()) {
                int spirit = spirit(p), heart = heart(p);
                if (spirit > 0 && spiritMagic(MagicDamage.activeElement())) {
                    event.setAmount((float) (event.getAmount() * (1 + spirit * FolkRules.SPIRIT_MAGIC)));
                    GrandmasterService.practice(p, ELVES, FolkRules.XP_SPIRIT_HIT);
                }
                if (heart > 0 && MagicDamage.activeElement() == null && heavy(MoveRunner.strikeClass(p))) {
                    event.setAmount((float) (event.getAmount() * (1 + heart * FolkRules.HEART_DAMAGE)));
                    GrandmasterService.practice(p, DWARVES, FolkRules.XP_HEART_HIT);
                }
            }
            Session s = SESSIONS.get(p.getUUID());
            if (s != null) s.struck(p, event);
        }
        if (event.isCanceled() || !(victim instanceof ServerPlayer p)) return;
        int heart = heart(p);
        if (heart > 0) {
            event.setAmount((float) (event.getAmount() * (1 - Math.min(FolkRules.HEART_GUARD_MAX, heart * FolkRules.HEART_GUARD))));
            GrandmasterService.practice(p, DWARVES, FolkRules.XP_HEART_BLOCK);
        }
        Session s = SESSIONS.get(p.getUUID());
        if (s != null) s.hurt(p, event);
    }

    /** Rootwalkers and the spirits of the woods do not turn on somebody the tree knows, unless struck first. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer p && kin(event.getEntity()) && event.getEntity().getLastHurtByMob() != p && spirit(p) > 0) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(SESSIONS.get(p.getUUID()) instanceof Duel)) return;
        UseAnim anim = event.getItem().getUseAnimation();
        if (anim != UseAnim.EAT && anim != UseAnim.DRINK) return;
        event.setCanceled(true);
        bar(p, "duel.no_food");
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof ServerPlayer p && SESSIONS.get(p.getUUID()) instanceof Duel) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && SESSIONS.containsKey(p.getUUID())) fail(p, "died");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        QUESTION.remove(p.getUUID());
        if (SESSIONS.get(p.getUUID()) instanceof Duel) GrandmasterService.failStep(p);
        stop(p);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) stop(p);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) { FolkDialogue.copy(event.getOriginal(), event.getEntity()); }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        SESSIONS.clear();
        QUESTION.clear();
    }
}
