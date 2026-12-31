package com.projectzero.association.reading;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import com.projectzero.economy.WalletService;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateRank;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueRules;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.standing.StandingService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Association's mana reading (DESIGN-DOCUMENT.md §51e): the Receptionist asks a hunter to stand still, circles rise round them for
 * as long as their mana lets them, and the figure is read out. The first reading at each rank pays; the first S is told to everybody.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ManaReading {
    private ManaReading() {}

    public static final String KEY = ProjectZero.MOD_ID + ":mana_reading";
    private static final String OPTION = "__pz_reading:start";
    private static final int STEP = 16, LAST = 24;

    private static final class Run {
        final Vec3 at;
        int ticks;
        Run(Vec3 at) { this.at = at; }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    public static boolean isOption(String option) { return OPTION.equals(option); }

    public static DialogueView onOpen(ServerPlayer p, DialogueSpeaker speaker, DialogueView view) {
        if (!"association_receptionist".equals(speaker.storyId()) || !AssociationService.registered(p) || view.options().size() >= DialogueRules.MAX_OPTIONS
                || view.options().stream().noneMatch(o -> o.id().equals("rank"))) return view;
        List<DialogueOption> options = new ArrayList<>(view.options());
        options.add(options.size() - 1, new DialogueOption(OPTION, Component.translatable("reading.projectzero.option"), DialogueOption.OptionKind.ACTION));
        return new DialogueView(view.entityId(), view.speakerName(), view.speakerTitle(), view.line(), options, view.mood());
    }

    public static DialogueView choose(ServerPlayer p, Entity entity, DialogueSpeaker speaker) {
        start(p);
        return null;
    }

    public static void start(ServerPlayer p) {
        RUNS.put(p.getUUID(), new Run(p.position()));
        p.displayClientMessage(Component.translatable("reading.projectzero.still"), true);
    }

    /** The figure read out. It says how strong a hunter is and decides nothing. */
    static int figure(ServerPlayer p) {
        var s = LevelingService.get(p);
        return s.level() * s.level() + s.level() * 12 + s.get(Stat.INTELLIGENCE) * 25;
    }

    private static int colour(HunterRank rank) {
        GateRank g = GateRank.byName(rank.name());
        return (g == null ? 0xFF4CA8FF : g.argb()) & 0xFFFFFF;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p)) return;
        Run r = RUNS.get(p.getUUID());
        if (r == null) return;
        ServerLevel level = p.serverLevel();
        if (!p.isAlive() || p.position().distanceToSqr(r.at) > 1) {
            RUNS.remove(p.getUUID());
            p.displayClientMessage(Component.translatable("reading.projectzero.moved").withStyle(ChatFormatting.RED), true);
            return;
        }
        HunterRank rank = AssociationService.rank(p);
        int rings = rank.ordinal() + 1, rgb = colour(rank), all = rings * STEP + LAST;
        if (r.ticks < rings * STEP && r.ticks % STEP == 0) {
            int n = r.ticks / STEP;
            EnemyGlyphs.onFloor(level, new EnemyGlyphs.Look("ledger", 0xF0FCFF, rgb), r.at.add(0, 0.05 + n * 0.42, 0), 1.0 + n * 0.22, all - r.ticks);
            level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.7F + n * 0.18F);
        }
        double a = r.ticks * 0.4, high = Math.min(rings * 0.42 + 0.4, r.ticks * 0.03);
        for (int i = 0; i < 2; i++) level.sendParticles(Fx.mote(rgb, 1), r.at.x + Math.cos(a + i * Math.PI) * 1.1, r.at.y + high, r.at.z + Math.sin(a + i * Math.PI) * 1.1, 1, 0, 0, 0, 0.01);
        p.displayClientMessage(Component.translatable("reading.projectzero.counting", figure(p) * Math.min(r.ticks, all - LAST) / Math.max(1, all - LAST)).withStyle(ChatFormatting.AQUA), true);
        if (++r.ticks < all) return;
        RUNS.remove(p.getUUID());
        done(p, rank, rgb);
    }

    private static void done(ServerPlayer p, HunterRank rank, int rgb) {
        ServerLevel level = p.serverLevel();
        level.sendParticles(Fx.shard(rgb, 1.3F), p.getX(), p.getY() + 1.2, p.getZ(), 40, 0.5, 0.8, 0.5, 0.2);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.9F);
        AssociationService.updateLicenseRank(p);
        Component body = Component.translatable("reading.projectzero.result", figure(p), rank.name());
        SystemNotices.system(p, NoticeType.TITLE, Component.translatable("notice.projectzero.reading"), body, body);
        int best = p.getPersistentData().contains(KEY) ? p.getPersistentData().getInt(KEY) : -1;
        if (rank.ordinal() <= best) return;
        p.getPersistentData().putInt(KEY, rank.ordinal());
        long marks = 50L * (rank.ordinal() + 1) * (rank.ordinal() + 1);
        WalletService.pay(p, marks);
        StandingService.addStanding(p, StandingService.FACTION_ASSOCIATION, 5);
        SystemNotices.system(p, NoticeType.ITEM, Component.translatable("reading.projectzero.reward", marks));
        if (rank == HunterRank.S) p.server.getPlayerList().broadcastSystemMessage(Component.translatable("reading.projectzero.s_rank", p.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) { RUNS.remove(event.getEntity().getUUID()); }
    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { RUNS.clear(); }
}
