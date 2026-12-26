package com.projectzero.combat.sound;

import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.hit.HitShape;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.skills.HitJuice.Weight;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The sound of a blow: what struck times what it met, never the same twice in a row (DESIGN-DOCUMENT.md §41).
 *
 * <p>Repeating one recording makes a flurry sound like a machine gun. Every sound here has {@link #TAKES} recordings,
 * dealt like a shuffled hand of cards so none comes twice in a row, each at its own pitch and volume.
 * The recordings are made by {@code tools/sounds/hits.py}. Server thread only.
 */
public final class HitSounds {
    private HitSounds() {}

    /** Recordings per sound; the same number as in tools/sounds/hits.py. */
    public static final int TAKES = 4;
    /** How far pitch and volume wander, each way. */
    static final float PITCH_SPREAD = 0.08F, VOLUME_SPREAD = 0.12F;
    /** Two plays in a row are at least this far apart in pitch. */
    static final float PITCH_STEP = 0.035F;
    /** One swing through a crowd: the first body is loud, the rest are behind it, past the last nothing is added. */
    private static final float[] CROWD = {1.0F, 0.6F, 0.45F, 0.35F};

    private static final Map<String, Deck> DECKS = new HashMap<>();
    private static final Map<UUID, long[]> BLOWS = new HashMap<>();
    private static final Map<UUID, Long> GUARDED = new HashMap<>();

    /** Set while a blow is being dealt: what it is struck with, for whoever hears it land inside {@code hurt}. */
    private static @Nullable Strike striking;
    private static boolean ownImpact;
    /** {@code /pz sounds log}. */
    static boolean log;

    /** Call around {@code target.hurt(...)}, with {@link #end} in a finally block. */
    public static void begin(Strike strike) {
        striking = strike;
    }

    /** A monster's attack from its file. One with a special impact sound (glass, fire) keeps it instead of ours. */
    public static void begin(LivingEntity mob, EnemyAttack attack) {
        striking = Strike.of(mob, attack);
        ownImpact = hasOwnImpact(attack);
    }

    /** Whether {@code attack} names a special impact sound (glass, fire, a bell) rather than a plain blow. */
    public static boolean hasOwnImpact(EnemyAttack attack) {
        return !HitSoundEvents.isPlainImpact(attack.sounds().impact());
    }

    public static void end() {
        striking = null;
        ownImpact = false;
    }

    static boolean attackHasOwnImpact() {
        return ownImpact;
    }

    /** What the blow behind {@code source} was struck with. */
    static Strike strikeOf(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof AbstractArrow) return Strike.PIERCE;
        if (striking != null) return striking;
        if (direct instanceof ServerPlayer p) return Strike.of(MoveRunner.strikeClass(p), MoveRunner.strikeWeapon(p), null);
        return direct instanceof LivingEntity mob ? Strike.of(mob, null) : Strike.BLUNT;
    }

    // ---------------------------------------------------------------- blows

    /** A blow on a body (or the armour it wears). */
    public static void body(ServerLevel level, @Nullable Entity attacker, LivingEntity target, Strike strike, Weight weight,
                            SoundSource source, float volume) {
        if (guardedThisTick(target)) return;
        // Big bodies answer deeper: a hare is a slap, a colossus a boom.
        float size = Mth.clamp(1.0F - 0.09F * (float) (Math.log(Math.max(0.2, target.getBbHeight()) / 1.8) / Math.log(2)), 0.8F, 1.15F);
        hit(level, attacker, target.position().add(0, target.getBbHeight() * 0.55, 0), strike,
                Surface.of(target, level.random), weight, source, volume, size);
    }

    /** A blow caught on {@code guard}'s shield or weapon. */
    public static void guarded(ServerLevel level, @Nullable Entity attacker, LivingEntity guard, Strike strike, Weight weight,
                               SoundSource source, float volume) {
        guarded(level, attacker, guard, strike, Surface.ofGuard(guard), weight, source, volume);
    }

    /** For creatures with a guard of their own: {@code surface} is what they hold up. */
    public static void guard(LivingEntity guard, DamageSource source, Surface surface) {
        if (!(guard.level() instanceof ServerLevel level)) return;
        SoundSource channel = guard instanceof ServerPlayer || source.getDirectEntity() instanceof ServerPlayer
                ? SoundSource.PLAYERS : SoundSource.HOSTILE;
        guarded(level, source.getDirectEntity(), guard, strikeOf(source), surface, Weight.LIGHT, channel, 1.0F);
    }

    private static void guarded(ServerLevel level, @Nullable Entity attacker, LivingEntity guard, Strike strike, Surface surface,
                                Weight weight, SoundSource source, float volume) {
        if (guardedThisTick(guard)) return;
        GUARDED.put(guard.getUUID(), level.getGameTime());
        Vec3 front = guard.getLookAngle().multiply(1, 0, 1).scale(0.5);
        hit(level, attacker, guard.position().add(front.x, guard.getBbHeight() * 0.65, front.z), strike,
                surface, weight, source, volume, 1.0F);
    }

    /** One blow on a guard sounds once, however many parts of the code notice it. */
    static boolean guardedThisTick(LivingEntity guard) {
        Long tick = GUARDED.get(guard.getUUID());
        return tick != null && tick == guard.level().getGameTime();
    }

    public static void hit(ServerLevel level, @Nullable Entity attacker, Vec3 at, Strike strike, Surface surface, Weight weight,
                           SoundSource source, float volume, float pitch) {
        int nth = attacker == null ? 0 : nthThisTick(level, attacker);
        if (nth >= CROWD.length) return;
        volume *= CROWD[nth] * (0.75F + 0.12F * weight.ordinal());
        pitch *= 1.04F - 0.08F * weight.ordinal();
        play(level, at, strike.id + "." + surface.id, source, volume, pitch);
        if (nth == 0 && weight != Weight.LIGHT && strike != Strike.LASH) {
            play(level, at, "weight", source, volume * (weight == Weight.HEAVY ? 0.5F : 0.8F), 1.0F);
        }
    }

    /** A blow turned aside by a parry: the same bright ring every time, so the ear learns it. */
    public static void parry(ServerLevel level, Vec3 at) {
        play(level, at, "parry", SoundSource.PLAYERS, 0.85F, 1.0F);
    }

    // ---------------------------------------------------------------- swings

    /** The weapon through the air. {@code heft} 0..1 is how heavy the move is. */
    public static void swing(ServerLevel level, Vec3 at, WeaponClass wc, @Nullable MoveDef move, float heft, float pitch) {
        boolean line = move != null && move.shape() != null && move.shape().kind() == HitShape.Kind.LINE;
        String kind = switch (wc) {
            case FIST, GAUNTLET -> "fist";
            case WHIP -> "lash";
            case GREATSWORD, GREAT_AXE, HAMMER, SCYTHE, AXE, MACE -> "heavy";
            case DAGGER, TWIN_DAGGERS, WAND, IMPROVISED, TOOL, STAFF -> line ? "thrust" : "light";
            default -> line ? "thrust" : WeaponClassRules.isHeavyBlade(wc) ? "heavy" : "blade";
        };
        play(level, at, "swing." + kind, SoundSource.PLAYERS, 0.5F + heft * 0.25F, pitch * (1.06F - heft * 0.16F));
    }

    // ---------------------------------------------------------------- dealing the takes

    static void play(ServerLevel level, Vec3 at, String key, SoundSource source, float volume, float pitch) {
        RandomSource random = level.random;
        Deck deck = DECKS.computeIfAbsent(key, k -> new Deck(k));
        Holder<SoundEvent> take = deck.takes[deck.deal(random)];
        pitch *= deck.pitch(random);
        volume *= 1.0F + (random.nextFloat() * 2.0F - 1.0F) * VOLUME_SPREAD;
        if (level.getFluidState(net.minecraft.core.BlockPos.containing(at)).is(net.minecraft.tags.FluidTags.WATER)) {
            pitch *= 0.78F;
            volume *= 0.7F;
        }
        level.playSound(null, at.x, at.y, at.z, take, source, volume, Mth.clamp(pitch, 0.5F, 2.0F));
        note(level, take.value().getLocation().getPath(), pitch, volume);
    }

    /** One line in the server log and the chat while {@code /pz sounds log} is on. */
    static void note(ServerLevel level, String sound, float pitch, float volume) {
        if (!log) return;
        Component line = Component.literal(String.format(java.util.Locale.ROOT, "[Sound] %s pitch %.2f volume %.2f", sound, pitch, volume));
        level.getServer().sendSystemMessage(line);
        for (ServerPlayer p : level.players()) p.sendSystemMessage(line);
    }

    /** How many bodies {@code attacker} already struck this tick. */
    private static int nthThisTick(ServerLevel level, Entity attacker) {
        long now = level.getGameTime();
        long[] seen = BLOWS.computeIfAbsent(attacker.getUUID(), k -> new long[]{-1, 0});
        if (seen[0] != now) {
            seen[0] = now;
            seen[1] = 0;
        }
        return (int) seen[1]++;
    }

    static void forget(UUID entity) {
        BLOWS.remove(entity);
        GUARDED.remove(entity);
    }

    static void clearAll() {
        DECKS.clear();
        BLOWS.clear();
        GUARDED.clear();
        end();
        log = false;
    }

    /** A random step within +-{@code spread}, never closer than {@link #PITCH_STEP} to {@code last}. */
    static float wander(RandomSource random, float last, float spread) {
        float p = (random.nextFloat() * 2.0F - 1.0F) * spread;
        return Math.abs(p - last) >= PITCH_STEP ? p : last + (last > 0 ? -PITCH_STEP : PITCH_STEP) * 1.5F;
    }

    /** The recordings of one sound in shuffled order. */
    static final class Deck {
        final Holder<SoundEvent>[] takes;
        private final int[] order = new int[TAKES];
        private int next = TAKES;
        private float lastPitch;

        @SuppressWarnings("unchecked")
        Deck(String key) {
            takes = new Holder[TAKES];
            for (int i = 0; i < TAKES; i++) {
                // Sent by name, so hundreds of recordings need no registry entries. "sounds.json" maps the name to the file.
                takes[i] = Holder.direct(SoundEvent.createVariableRangeEvent(ProjectZero.id("combat." + key + "." + (i + 1))));
                order[i] = i;
            }
        }

        /** The next take: all of them once in random order, then again, never the same across the seam. */
        int deal(RandomSource random) {
            if (next == TAKES) {
                int last = order[TAKES - 1];
                for (int i = TAKES - 1; i > 0; i--) swap(i, random.nextInt(i + 1));
                if (order[0] == last) swap(0, 1 + random.nextInt(TAKES - 1));
                next = 0;
            }
            return order[next++];
        }

        private void swap(int a, int b) {
            int t = order[a];
            order[a] = order[b];
            order[b] = t;
        }

        /** A pitch factor near 1, clearly off the one before it. */
        float pitch(RandomSource random) {
            lastPitch = wander(random, lastPitch, PITCH_SPREAD);
            return 1.0F + lastPitch;
        }
    }
}
