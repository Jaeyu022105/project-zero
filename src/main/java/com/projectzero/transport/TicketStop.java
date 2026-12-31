package com.projectzero.transport;

import com.projectzero.economy.WalletService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainFadePacket;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.registry.ModSounds;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stopped without a ticket (DESIGN-DOCUMENT §16f, owner 2026-12-30): the guard or border officer blows a whistle, walks over
 * and talks to you. You may buy a ticket there and then, own up and be shown out, or run for it and be chased. The player
 * is never frozen: walking out again also settles it. Only someone who can't be reached, or won't leave, is taken out by a
 * short fade. Server only; the talk is the ordinary dialogue window.
 */
final class TicketStop implements DialogueSpeaker {
    /** Whistle and first steps, in ticks after the staff notice. */
    private static final int WHISTLE_AT = 8, WALK_AT = 24;
    /** The chase is given up, and the way out no longer waited for, after this long. */
    private static final int CHASE_TICKS = 20 * 20, ESCORT_TICKS = 20 * 15, ALONE_TICKS = 20 * 6;
    private static final int WHISTLE_AGAIN = 70, FADE_BLACK = 28, HEAD_START = 45, STUCK_TICKS = 40, HOME_TICKS = 20 * 10;
    private static final double REACH = 2.5, WALK = 1.35, RUN = 2.2, CALL_OUT = 8.0;
    /** From the second time on a ticket bought here costs half as much again, and running away costs a fine. */
    private static final double REPEAT_PRICE = 1.5;
    private static final long FINE = 50L;

    /** The short lines that are shouted; the others would not fit the screen in large letters. */
    private static final Set<String> SHOUTED = Set.of("shout", "shout_again", "chase", "run");

    private enum Phase {NOTICE, CHASE, TALK, ESCORT, FADE, HOME}

    private enum Outcome {NONE, LEAVE, RUN, PAID, CLEARED}

    private static final Map<UUID, TicketStop> STOPS = new HashMap<>();
    /** How often each player was stopped while the server runs: the staff remember. */
    private static final Map<UUID, Integer> OFFENCES = new HashMap<>();

    private final Checkpoint place;
    private final UUID player;
    private final @Nullable TownsfolkEntity staff;
    private final boolean repeat;
    private Phase phase = Phase.NOTICE;
    private Outcome outcome = Outcome.NONE;
    private int t, lastWhistle, outsideFor, stuckFor;
    private Vec3 lastSpot = Vec3.ZERO;
    private boolean ran, fined, toldLost;

    private TicketStop(Checkpoint place, ServerPlayer player, @Nullable TownsfolkEntity staff, boolean repeat) {
        this.place = place;
        this.player = player.getUUID();
        this.staff = staff;
        this.repeat = repeat;
    }

    static boolean stopping(ServerPlayer player) {
        return STOPS.containsKey(player.getUUID());
    }

    /** True while this guard or officer is busy with somebody, so their day's routine leaves them alone. */
    static boolean onDuty(TownsfolkEntity npc) {
        if (STOPS.isEmpty()) return false;
        for (TicketStop s : STOPS.values()) if (s.staff == npc) return true;
        return false;
    }

    static void clear() {
        STOPS.clear();
        OFFENCES.clear();
    }

    static void onLogout(ServerPlayer player) {
        STOPS.remove(player.getUUID());
    }

    /** Somebody is where they may not be. Does nothing while the staff are busy with another or this player is stopped already. */
    static void start(ServerPlayer player, Checkpoint place) {
        if (stopping(player)) return;
        TownsfolkEntity staff = place.staff();
        if (staff != null && (onDuty(staff) || DialogueService.isEntityTalking(staff))) return;
        if (player.isPassenger()) player.stopRiding();
        int times = OFFENCES.merge(player.getUUID(), 1, Integer::sum);
        TicketStop s = new TicketStop(place, player, staff, times > 1);
        STOPS.put(player.getUUID(), s);
        if (staff == null) {
            s.go(Phase.ESCORT);
            s.say(player, "nobody");
            return;
        }
        if (staff.isSleeping()) staff.stopSleeping();
        staff.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);      // free hands; the day's routine gives the sword or papers back
        staff.getNavigation().stop();
        staff.getLookControl().setLookAt(player, 60.0F, 40.0F);
    }

    static void tickAll(ServerLevel level) {
        if (STOPS.isEmpty()) return;
        for (Iterator<TicketStop> it = STOPS.values().iterator(); it.hasNext(); ) {
            TicketStop s = it.next();
            if (s.place.level() != level) continue;
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(s.player);
            if (p == null || !p.isAlive() || p.level() != level || p.isSpectator() || s.staff != null && !s.staff.isAlive() || s.tick(p) && !s.goHome()) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ the scene

    private void go(Phase next) {
        phase = next;
        t = 0;
        outsideFor = 0;
        lastWhistle = 0;
    }

    /** True when it is over. */
    private boolean tick(ServerPlayer p) {
        t++;
        outsideFor = place.inside(p) ? 0 : outsideFor + 1;
        if (staff != null && phase != Phase.FADE) staff.getLookControl().setLookAt(p, 30.0F, 30.0F);
        return switch (phase) {
            case NOTICE -> notice(p);
            case CHASE -> chase(p);
            case TALK -> talk(p);
            case ESCORT -> escort(p);
            case FADE -> fade(p);
            case HOME -> home();
        };
    }

    private boolean notice(ServerPlayer p) {
        face(p);
        if (t == WHISTLE_AT) {
            whistle();
            say(p, repeat ? "shout_again" : "shout");
        }
        if (t >= WALK_AT) {
            place.openWay();
            go(Phase.CHASE);
        }
        return false;
    }

    private boolean chase(ServerPlayer p) {
        if (outsideFor > 20) {
            // they went back out by themselves
            say(p, "left");
            StaffGestures.NOD.play(staff);
            return true;
        }
        if (p.isPassenger() && t % 10 == 0) p.stopRiding();
        if (ran && t < HEAD_START) return false;        // caught flat-footed: they stood within reach a moment ago
        double d = staff.distanceTo(p);
        // Something is in the way (a seat row, a crate): then they talk from where they are.
        if (staff.position().distanceToSqr(lastSpot) > 0.6 || t == 1) {
            lastSpot = staff.position();
            stuckFor = 0;
        } else {
            stuckFor++;
        }
        if (d <= (stuckFor > STUCK_TICKS ? CALL_OUT : REACH) && Math.abs(staff.getY() - p.getY()) < 1.6 && staff.hasLineOfSight(p)) {
            staff.getNavigation().stop();
            face(p);
            StaffGestures.HALT.play(staff);
            if (!DialogueService.openWithSpeaker(staff, this, p)) return false;     // tried again next tick
            lookAtStaff(p);
            outcome = Outcome.NONE;
            go(Phase.TALK);
            return false;
        }
        if (t > CHASE_TICKS) {
            startFade(p);
            return false;
        }
        boolean fleeing = ran || d > 12 || p.isSprinting();
        walk(place.way(staff, p), fleeing ? RUN : WALK);
        if (t % 60 == 0) place.openWay();        // the gate shuts by itself
        if (d > 5 && t - lastWhistle > WHISTLE_AGAIN) {
            lastWhistle = t;
            whistle();
            if (fleeing) say(p, "chase");
        }
        return false;
    }

    private boolean talk(ServerPlayer p) {
        if (DialogueService.isInDialogue(p)) return false;
        switch (outcome) {
            case PAID -> {
                say(p, "sold");
                StaffGestures.NOD.play(staff);
                return true;
            }
            case CLEARED -> {
                say(p, "cleared");
                StaffGestures.STAMP.play(staff);
                return true;
            }
            case RUN -> {
                ran = true;
                OFFENCES.merge(player, 1, Integer::sum);
                say(p, "run");
                whistle();
                go(Phase.CHASE);
            }
            default -> {
                // owned up, or closed the window without a word
                if (ran && !fined) fine(p);
                place.openWay();
                say(p, outcome == Outcome.LEAVE ? "show_out" : "silent");
                StaffGestures.POINT_OUT.play(staff);
                go(Phase.ESCORT);
            }
        }
        return false;
    }

    private boolean escort(ServerPlayer p) {
        if (outsideFor > 6) {
            if (staff != null) {
                say(p, "end");
                StaffGestures.NOD.play(staff);
            }
            return true;
        }
        if (place.cleared(p)) return true;
        if (staff == null) {
            if (t > ALONE_TICKS) startFade(p);
            return false;
        }
        if (t > ESCORT_TICKS) {
            startFade(p);
            return false;
        }
        if (t % 60 == 0) {
            place.openWay();
            StaffGestures.POINT_OUT.play(staff);
        }
        // a step behind them all the way out
        if (t > 30) {
            if (staff.distanceTo(p) > 3.0) walk(place.way(staff, p), WALK);
            else staff.getNavigation().stop();
        }
        return false;
    }

    private void startFade(ServerPlayer p) {
        DialogueService.close(p, true);
        ModNetwork.sendToPlayer(p, new TrainFadePacket(place.outsideName(), "Shown out", TrainRules.FADE_TICKS));
        go(Phase.FADE);
    }

    private boolean fade(ServerPlayer p) {
        if (t < FADE_BLACK) return false;
        if (p.isPassenger()) p.stopRiding();
        BlockPos out = place.outside();
        p.teleportTo(place.level(), out.getX() + 0.5, out.getY(), out.getZ() + 0.5, place.outsideYaw(), 0.0F);
        p.setYHeadRot(place.outsideYaw());
        // While it is dark whoever showed them out came along, instead of being left behind at the far end.
        BlockPos by = staff == null || staff.distanceToSqr(Vec3.atBottomCenterOf(out)) < 64.0 ? null
                : NpcFooting.nearestStandable(place.level(), out.relative(Direction.fromYRot(place.outsideYaw()).getClockWise(), 2), 1);
        if (by != null) {
            staff.getNavigation().stop();
            staff.teleportTo(by.getX() + 0.5, by.getY(), by.getZ() + 0.5);
        }
        SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.train.turned_back"));
        return true;
    }

    private void fine(ServerPlayer p) {
        fined = true;
        long due = Math.min(FINE, WalletService.balance(p));
        if (due > 0 && WalletService.charge(p, due)) {
            SystemNotices.system(p, NoticeType.WARNING, Component.translatable("notice.projectzero.stop.fine", due));
        }
    }

    // ------------------------------------------------------------------ the talk

    @Override
    public DialogueView open(ServerPlayer p) {
        return view(p, place.cleared(p) ? "ask" : ran ? "caught" : repeat ? "ask_again" : "ask", ran ? DialogueMood.ANGRY : DialogueMood.NEUTRAL);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer p, String id) {
        switch (id) {
            case "show" -> outcome = place.cleared(p) ? Outcome.CLEARED : Outcome.LEAVE;
            case "leave" -> outcome = Outcome.LEAVE;
            case "run" -> outcome = Outcome.RUN;
            case "lost" -> {
                toldLost = true;
                return view(p, place.offers(p).isEmpty() ? "barred" : "lost", DialogueMood.WORRIED);
            }
            default -> {
                for (Checkpoint.Offer o : place.offers(p)) {
                    if (!o.id().equals(id)) continue;
                    if (!WalletService.charge(p, price(o))) return view(p, "poor", DialogueMood.WORRIED);
                    place.give(p, id);
                    outcome = Outcome.PAID;
                }
            }
        }
        return null;
    }

    private long price(Checkpoint.Offer o) {
        return repeat || ran ? Math.round(o.price() * REPEAT_PRICE) : o.price();
    }

    private DialogueView view(ServerPlayer p, String line, DialogueMood mood) {
        List<DialogueOption> l = new ArrayList<>();
        if (place.cleared(p)) {
            l.add(option("show", OptionKind.ACTION));
        } else {
            for (Checkpoint.Offer o : place.offers(p)) {
                l.add(new DialogueOption(o.id(), Component.translatable(price(o) > o.price() ? "dialogue.projectzero.stop.option.buy_dear"
                        : "dialogue.projectzero.stop.option.buy", o.label(), price(o)), OptionKind.TRADE));
            }
            // at the airport it is a boarding pass that went missing
            if (!toldLost) l.add(option("lost", place.lines().equals("border") ? "lost_pass" : "lost", OptionKind.TALK));
            if (!ran) l.add(option("run", OptionKind.ACTION));
        }
        l.add(option("leave", OptionKind.LEAVE));
        return new DialogueView(staff.getId(), Component.literal(staff.folkName()), Component.literal(staff.job().displayName()),
                line(line), l, mood);
    }

    private static DialogueOption option(String id, OptionKind kind) {
        return option(id, id, kind);
    }

    private static DialogueOption option(String id, String label, OptionKind kind) {
        return new DialogueOption(id, Component.translatable("dialogue.projectzero.stop.option." + label), kind);
    }

    // ------------------------------------------------------------------ helpers

    private Component line(String id) {
        return Component.translatable("dialogue.projectzero.stop." + place.lines() + "." + id, place.place());
    }

    /** One line in chat, and on the screen too: what is shouted in large letters, what is said (longer) above the hotbar. */
    private void say(ServerPlayer p, String id) {
        speak(p, staff, line(id));
        Component name = Component.literal(staff == null ? "" : staff.folkName() + ": ").withStyle(ChatFormatting.AQUA);
        if (!SHOUTED.contains(id)) {
            p.displayClientMessage(name.copy().append(line(id).copy().withStyle(ChatFormatting.WHITE)), true);
            return;
        }
        p.connection.send(new ClientboundSetTitlesAnimationPacket(4, 44, 8));
        p.connection.send(new ClientboundSetSubtitleTextPacket(name.copy().append(line(id).copy().withStyle(ChatFormatting.WHITE))));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
    }

    static void speak(ServerPlayer p, @Nullable TownsfolkEntity staff, Component line) {
        String who = staff == null ? "[Notice] " : "[" + staff.folkName() + " — " + staff.job().displayName() + "] ";
        p.sendSystemMessage(Component.literal(who).withStyle(ChatFormatting.AQUA).append(line.copy().withStyle(ChatFormatting.YELLOW)));
    }

    private void whistle() {
        StaffGestures.WHISTLE.play(staff);
        place.level().playSound(null, staff.getX(), staff.getEyeY(), staff.getZ(), ModSounds.GUARD_WHISTLE.get(), SoundSource.NEUTRAL,
                1.0F, 0.96F + staff.getRandom().nextFloat() * 0.08F);
    }

    /** Caught from behind, the player turns round to whoever is talking to them. */
    private void lookAtStaff(ServerPlayer p) {
        Vec3 d = staff.getEyePosition().subtract(p.getEyePosition());
        if (d.normalize().dot(p.getLookAngle()) > 0.7) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    /** Called every tick: a new path now and then, and the last block straight on, which a path would count as arrived. */
    private void walk(Vec3 to, double speed) {
        double dx = to.x - staff.getX(), dz = to.z - staff.getZ();
        if (dx * dx + dz * dz < 2.0 && Math.abs(to.y - staff.getY()) < 0.6) {
            staff.getNavigation().stop();
            staff.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        } else if (t % 8 == 1) {
            staff.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }
    }

    /** True while the staff still have to be led out of a cramped place, like a plane. */
    private boolean goHome() {
        if (staff == null || phase == Phase.HOME || place.homeward(staff) == null) return false;
        go(Phase.HOME);
        return true;
    }

    private boolean home() {
        Vec3 to = place.homeward(staff);
        if (to == null || t > HOME_TICKS) return true;
        walk(to, WALK);
        return false;
    }

    private void face(ServerPlayer p) {
        Vec3 d = p.position().subtract(staff.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        staff.setYRot(net.minecraft.util.Mth.approachDegrees(staff.getYRot(), yaw, 24.0F));
        staff.setYBodyRot(staff.getYRot());
    }
}
