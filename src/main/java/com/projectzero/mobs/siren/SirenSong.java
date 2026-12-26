package com.projectzero.mobs.siren;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The sirens' song (DESIGN-DOCUMENT §36p). The server reckons how far it has taken hold of each listener and tells their
 * game by the strength of an effect; the game of whoever holds the wheel then turns it ({@link #wheel}), since a ship is
 * steered there. Sense keeps it off, beeswax stops it, and a blow breaks it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SirenSong {
    private SirenSong() {}

    private static final class Listener {
        /** What reaches the ear in this step, and how far the song has taken hold. */
        float heard, hold;
        long deafUntil;
        boolean warned;
    }

    private static final Map<UUID, Listener> LISTENERS = new HashMap<>();

    /** One siren sings for a step: every player in reach hears her, fainter with distance. */
    static void sing(ServerLevel level, SirenEntity siren) {
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isCreative() || p.isSpectator()) continue;
            double d = p.distanceTo(siren);
            if (d > SirenRules.SONG_RANGE) continue;
            Listener l = LISTENERS.computeIfAbsent(p.getUUID(), id -> new Listener());
            l.heard += (float) (1 - 0.65 * d / SirenRules.SONG_RANGE);
        }
    }

    /** 1 for someone without Sense, half at {@link SirenRules#SENSE_HALF} points. */
    static float open(ServerPlayer player) {
        double sense = Math.max(0, StatEffects.effectiveBonus(player, LevelingService.get(player), Stat.SENSE));
        return (float) (SirenRules.SENSE_HALF / (SirenRules.SENSE_HALF + sense));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p) || p.tickCount % SirenRules.SONG_STEP != 0) return;
        Listener l = LISTENERS.get(p.getUUID());
        if (l == null) return;
        long now = p.level().getGameTime();
        boolean deaf = now < l.deafUntil || p.hasEffect(SirenEffects.WAXED.getHolder().orElseThrow());
        // two sisters are more than one, but three are not three times as much
        float most = deaf ? 0 : Math.min(1F, (float) Math.sqrt(l.heard) * 0.72F) * open(p);
        l.heard = 0;
        l.hold = l.hold < most ? Math.min(most, l.hold + SirenRules.HOLD_GAIN * most) : Math.max(most, l.hold - SirenRules.HOLD_LOSS);
        if (l.hold <= 0.02F && most <= 0) {
            if (!deaf || now >= l.deafUntil) LISTENERS.remove(p.getUUID());
            p.removeEffect(SirenEffects.CALL.getHolder().orElseThrow());
            return;
        }
        int strength = Mth.clamp((int) (l.hold * SirenRules.STRENGTHS), 0, SirenRules.STRENGTHS - 1);
        var call = SirenEffects.CALL.getHolder().orElseThrow();
        MobEffectInstance has = p.getEffect(call);
        // an effect only ever grows by itself: a weaker one has to replace it
        if (has != null && has.getAmplifier() > strength) p.removeEffect(call);
        p.addEffect(new MobEffectInstance(call, SirenRules.SONG_STEP * 3, strength, false, false, true));
        if (!l.warned && l.hold > 0.15F) {
            l.warned = true;
            p.displayClientMessage(Component.translatable(p.getVehicle() instanceof com.projectzero.sea.ship.ShipEntity ? "message.projectzero.siren.wheel" : "message.projectzero.siren.feet"), true);
        }
    }

    /** Pain wakes. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getAmount() <= 0) return;
        Listener l = LISTENERS.get(p.getUUID());
        if (l == null) return;
        l.hold = 0;
        l.deafUntil = p.level().getGameTime() + SirenRules.WAKE_TICKS;
        p.removeEffect(SirenEffects.CALL.getHolder().orElseThrow());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { LISTENERS.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { LISTENERS.clear(); }

    // ------------------------------------------------------------------ in the listener's own game

    /** How hard the song pulls at {@code who}, 0 to 1. */
    public static float hold(LivingEntity who) {
        MobEffectInstance e = who.getEffect(SirenEffects.CALL.getHolder().orElseThrow());
        return e == null ? 0 : (e.getAmplifier() + 1F) / SirenRules.STRENGTHS;
    }

    /** The singer nearest to {@code at}, or null. */
    public static @Nullable SirenEntity singer(Level level, Vec3 at) {
        SirenEntity best = null;
        double least = SirenRules.SONG_RANGE * SirenRules.SONG_RANGE * 1.3;
        for (SirenEntity s : level.getEntitiesOfClass(SirenEntity.class, net.minecraft.world.phys.AABB.ofSize(at, 200, 120, 200), SirenEntity::isSinging)) {
            double d = s.distanceToSqr(at);
            if (d < least) {
                least = d;
                best = s;
            }
        }
        return best;
    }

    /** Degrees from the way {@code yaw} points to {@code to}; + is to the right. */
    public static float off(Vec3 from, float yaw, Vec3 to) {
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)) - yaw);
    }

    /** What the rudder does when the helmsman wants {@code turn} (+ is to the left) and hears the song. */
    public static float wheel(LivingEntity helmsman, Vec3 ship, float yaw, float turn) {
        float hold = hold(helmsman);
        SirenEntity s = hold <= 0 ? null : singer(helmsman.level(), ship);
        if (s == null) return turn;
        float want = Mth.clamp(-off(ship, yaw, s.position()) / 22F, -1F, 1F);
        return Mth.lerp(hold * (1 - SirenRules.LEFT_TO_YOU), turn, want);
    }
}
