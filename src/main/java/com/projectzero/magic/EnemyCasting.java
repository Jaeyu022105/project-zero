package com.projectzero.magic;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.network.CastStatePacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enemy casters (MAGIC-COMBAT-PLAN §8a). A {@code "type": "spell"} enemy attack opens a casting
 * circle on the caster during its wind-up and signal: the circle is the body tell (no warning
 * overlay), its size tells the spell's size and its color the element. That window is the
 * Counterseal window; a counter cancels the spell, Backlashes and staggers the caster.
 */
public final class EnemyCasting {
    private EnemyCasting() {}

    /** A spell an enemy is casting right now. */
    static final class Open {
        final Mob mob;
        final EnemyAttack attack;
        final MagicElement element;
        int countersLanded;

        Open(Mob mob, EnemyAttack attack, MagicElement element) {
            this.mob = mob;
            this.attack = attack;
            this.element = element;
        }
    }

    private static final Map<Integer, Open> OPEN = new ConcurrentHashMap<>();

    /** Called by the enemy attack controller on every phase start. */
    public static void onPhase(Mob mob, EnemyAttack atk, EnemyAttackPhase phase) {
        if (!atk.isSpell() || mob.level().isClientSide()) return;
        EnemyAttack.SpellCast spell = atk.spell();
        MagicElement el = MagicElement.byName(spell.element());
        if (el == null) el = MagicElement.ARCANE;
        switch (phase) {
            case WINDUP -> {
                OPEN.put(mob.getId(), new Open(mob, atk, el));
                send(mob, CastStatePacket.PHASE_OPENING, el, spell.circle(), atk.windup() + atk.signal());
            }
            case STRIKE -> {
                if (OPEN.remove(mob.getId()) != null) send(mob, CastStatePacket.PHASE_RELEASE, el, spell.circle(), 1);
            }
            default -> {}
        }
    }

    /** The caster was staggered, reset or went idle before the spell went off: the circle fades. */
    public static void interrupted(Mob mob) {
        Open o = OPEN.remove(mob.getId());
        if (o != null) send(mob, CastStatePacket.PHASE_CANCEL, o.element, o.attack.spell().circle(), 1);
    }

    public static void clear(Mob mob) {
        interrupted(mob);
    }

    public static void clearAll() {
        OPEN.clear();
    }

    public static boolean isCasting(Mob mob) {
        return OPEN.containsKey(mob.getId());
    }

    /**
     * The casting enemy the player is aiming at: inside {@code range}, within the aim cone, in sight.
     * Best alignment wins.
     */
    public static @Nullable Mob castingTarget(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Mob best = null;
        double bestDot = MagicRules.COUNTER_AIM_COS;
        AABB box = p.getBoundingBox().inflate(range);
        for (Open o : OPEN.values()) {
            Mob m = o.mob;
            if (!m.isAlive() || m.level() != p.level() || !box.intersects(m.getBoundingBox())) continue;
            Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 1.0E-3) continue;
            double dot = to.scale(1.0 / dist).dot(look);
            if (dot > bestDot && p.hasLineOfSight(m)) {
                bestDot = dot;
                best = m;
            }
        }
        return best;
    }

    /**
     * Lands one counter on {@code mob}'s spell. Returns true when the spell is cancelled (enough
     * counters landed): the caster Backlashes and is staggered.
     */
    public static boolean counter(Mob mob, ServerPlayer by) {
        Open o = OPEN.get(mob.getId());
        if (o == null) return false;
        o.countersLanded++;
        MageProgress.analyse(by, mob, o.attack, MagicRules.ANALYSIS_COUNTER);
        if (o.countersLanded < o.attack.spell().counters()) return false;
        OPEN.remove(mob.getId());
        send(mob, CastStatePacket.PHASE_BACKLASH, o.element, o.attack.spell().circle(), 1);
        // A full poise break routes through the normal stagger, which also cancels the attack.
        PoiseService.damagePoise(mob, PoiseService.currentPoise(mob) + 1.0, by);
        return true;
    }

    /** A scripted cast outside the attack framework (the trial examiner's ward-test bolts): open the circle. */
    public static void showCircle(Mob mob, MagicElement el, float circle, int windup) {
        send(mob, CastStatePacket.PHASE_OPENING, el, circle, windup);
    }

    /** The scripted cast went off: the circle releases. */
    public static void releaseCircle(Mob mob, MagicElement el, float circle) {
        send(mob, CastStatePacket.PHASE_RELEASE, el, circle, 1);
    }

    private static void send(Mob mob, int phase, MagicElement el, float circle, int windup) {
        ModNetwork.sendToTrackingEntity(mob, new CastStatePacket(mob.getId(), phase, el.ordinal(), CastType.SNAP.ordinal(),
                0, 0, Math.max(1, windup), circle, 0, CastStatePacket.FLAG_ENEMY));
    }
}
